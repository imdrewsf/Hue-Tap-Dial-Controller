# Hue Tap Dial Controller

Use a Hue Tap dial paired with a Philips Hue Bridge to control Hubitat devices, including lighting, speakers, window coverings, fans and thermostats. Assign rotary functions and targets to the four buttons, or use virtual devices and button events with Hubitat automations. HTDC runs alongside CoCoHue independently and requires no additional hardware beyond the Hue Bridge and Hubitat hub.

**Version 0.1.7 beta** | Andrew Peck | Namespace: `imdrewsf`

[Installation and User Guide (PDF)](docs/HTDC-v0.1.7-User-Guide.pdf) · [Release notes](CHANGELOG.md) · [MIT License](LICENSE)

## Installation using Hubitat Package Manager

1. Pair the Tap dial with the Hue Bridge using the Philips Hue app. Make sure Hubitat can reach the bridge.
2. Open Hubitat Package Manager (HPM). If it is not installed, follow the [official HPM installation instructions](https://hubitatpackagemanager.hubitatcommunity.com/installing.html).
3. In HPM, select **Package Manager Settings** > **Add a Custom Repository**. Paste and save:

   ```
   https://raw.githubusercontent.com/imdrewsf/Hue-Tap-Dial-Controller/main/hpm/repository.json
   ```

4. Return to the HPM main menu. Select **Install** > **Search by Keywords** and search for **Hue Tap Dial Controller** by **Andrew Peck**.
5. Confirm installation of the package. Both apps and all eleven drivers are required and installed together.
6. In Hubitat **Apps**, select **Add User App** > **Hue Tap Dial Controller**. Enter the local IPv4 address of the bridge, press its physical link button, and select **Authorize**. Discover the rotary devices, enable the event listener and save.
7. Create function profiles inside the controller and choose a direct or virtual output. See the [user guide](docs/HTDC-v0.1.7-User-Guide.pdf) for setup examples.

Alternatively, HPM **Install** > **From a URL** accepts the package manifest address:

```
https://raw.githubusercontent.com/imdrewsf/Hue-Tap-Dial-Controller/main/hpm/packageManifest.json
```

The custom repository and direct manifest addresses require the GitHub repository to be published and accessible to the hub. The package targets Hubitat firmware 2.3.9 or later. Live compatibility has not been verified for that minimum version.

## Moving from the earlier private beta

Version 0.1.7 changes the namespace from `lpcsoft.htdc` to `imdrewsf`. For the private beta, make a fresh installation rather than updating the earlier code in place.

1. Download a hub backup. Record existing profiles, settings, target sets and button mappings. Identify rules using HTDC devices.
2. Turn off the old controller's event listener and save. Remove its profiles and parent instance in Apps. If installed using a bundle, remove the old HTDC bundle from Bundles. Otherwise remove only the unused old HTDC app and driver code entries. If Hubitat says a component is in use, check its remaining devices or apps before proceeding.
3. Install the new package through HPM. Authorize the bridge, discover the dials and recreate profiles. Update automations to reference the newly created virtual and Rotary Input devices.

Removing the old installation does not require removing CoCoHue or unpairing the dial. Old profile values, IDs and rule references will not transfer automatically.

## Updates and repairs

Use **Update** in HPM for all later releases under the new namespace. Do not remove your installed app instances or profiles when updating. Back up the hub first and review the new release notes. Save the parent after updating and test the main functions. If a component is missing or an update fails, use **Repair** in HPM. To uninstall, remove dependent HTDC rules or change their devices, then remove the app instances before using HPM **Uninstall**.

## Shared target sets (optional)

In the parent app, find **[dial name] — shared device selection (optional)**. Set the number of target sets (0–16); 0 leaves the original behavior. Name each target and select one or more devices for it. Use the single searchable all-device picker; no device category is required. Existing selections are retained by reusing the previously selected input key (including legacy Sensor selections), not merging any old inactive selection. Universal target and template inputs likewise use a single all-device picker. Specialized fixed-target selectors retain their capability filtering. Assign any physical button and gesture (immediate press, confirmed short push, hold, double tap, or release) to each target set. Save. Optionally designate the default target, used when no valid selection exists. Target selection is independent for each dial.

Example: four groups of RGB lights, four function profiles.

| Button | Short push selects target | Long press selects function |
|---|---|---|
| 1 | Living room | Brightness |
| 2 | Dining room | Hue |
| 3 | Kitchen | Color temperature |
| 4 | Bedroom | Saturation |

In each function profile, select Direct target control (or Direct and virtual), then **Target source → Shared selected target (dynamic)**. Keep target synchronization enabled. Assign the desired button and gesture in the Function section. For Hue, leave **Set saturation with every hue change** off if saturation is to be independent. Profiles not opted in continue to use their original fixed devices. Virtual-only, scene slots, generic numeric and raw-relative profiles retain their original behavior. Existing profile duplication, mode timeout, button reporting, position/tilt and specialized virtual capabilities remain available.

One press can select both a target and a function if deliberately mapped to both: target selection runs first. Target-only gestures retain a compatible active function and do not unlock a locked dial. If the active dynamic function is incompatible with the new set, the dial is disabled until a compatible function is explicitly selected. Idle revert changes only the selected function, not the selected target. A fixed-target active profile remains fixed even if a shared target is selected. Immediate press/release can overlap longer gestures; use short push/hold/double tap for exclusive assignments. Duplicate target assignments resolve to the lowest slot ID. Duplicate function assignments resolve to the lowest **compatible** profile ID.

## Dynamic function compatibility

The parent app checks function availability before activation (button gesture, virtual device Select Function, or raw device selectFunction), on target changes, when resolving defaults and again when rotating. The profile remains installed and its assignments are retained, but it is unavailable if no device in the selected set supports the command.

* A Hue profile requires setHue (or setColor when forcing saturation); Volume requires setVolume. Compatibility comes from advertised driver commands, not the device name or category. A device that actually implements both may use both.
* A mixed set may use a function if **at least one** device supports it; only compatible members receive direct output. Other members are skipped.
* If Hue is active on an RGB light and you select a speaker, Hue is deactivated. The rotary becomes **incompatible** (disabled), waiting for a valid function selection. It does not automatically assign Volume, or resume Hue if you return to the RGB light; select the desired function.
* If you request an unavailable function while another valid function is active, the request is rejected and the valid function remains active. If locked, the dial stays locked. Physical button events still reach Rule Machine and Button Controller.
* The same gesture can be assigned to Hue and Volume: the first compatible matching profile wins. If more than one is compatible, lowest profile ID wins as before.
* Automatic default selection chooses the first compatible preferred/default profile, else the first compatible enabled profile. An explicitly chosen default that is currently incompatible will leave the rotary disabled when the default is needed, rather than silently select a different function.
* Fixed-target and virtual-only profiles remain available regardless of shared target selection. Their existing controls and mappings are unchanged.

The raw rotary device reports currently selectable profiles in `availableFunctions`, excluded profiles in `unavailableFunctions`, and the last explicit selection outcome in `functionSelectionStatus`. `dialMode` can be `incompatible` in addition to active, locked and unassigned; ignored rotation is still observable via `ignoredRotationDelta`. These attributes have no effect on physical button event reporting.

## Value and command behavior

Switching targets does not issue a new direct-control command to the new target. Each shared profile retains a value per target set (keyed by slot and device membership). With synchronization enabled, the selected set's first compatible device that reports the attribute supplies its current value. With synchronization off or a missing report, the stored value (or the profile's initial default) is used. Incompatible devices are skipped; no compatible device means the function cannot activate, no direct output and no fallback to a previous fixed device. A pending final/rate-limited command is completed against the old target before an explicit target change; stale pending work is discarded if the set changed through configuration. The virtual profile's value can emit events as it synchronizes; existing automations subscribed to it may react to these events.

Universal control uses a fixed **template device** for command discovery only when shared mode is selected. Target devices must advertise the same single-value command and parameter kind; enumerated commands must have identical ordered choices. Unverified signatures are allowed only on the verified template device. Set safe bounds for every selected device. The template is not a fallback output. Specialized functions are preferable for heterogeneous sets of known devices. Shared groups use the first compatible reporting target as reference, not the fixed profile reference selection.

## Rule Machine and diagnostics

The raw Rotary Input device still reports all four physical button capabilities. It additionally provides `activeTarget`, `activeTargetId`, `availableTargets`, and `selectTarget(name or slot ID)`; `selectFunction` is unchanged. Use separate commands to select a function and a target externally. The parent app lists the current selection; the child app lists compatible and skipped devices. `testClockwise`, `testCounterclockwise`, and the existing button commands can exercise the same route without touching the physical dial.

## Suggested test

1. Set up and test a fixed dimmer profile.
2. Make two named target sets with RGB lights at different levels (e.g. 20% and 70%). Map push 1 and push 2.
3. Create shared brightness and hue profiles; map hold 1 and hold 2. Keep saturation unchanged in the hue profile.
4. Hold 1, push 1, rotate: only target 1 should change from 20%. Push 2: no direct command to target 2 until rotation, which should start from 70%.
5. Hold 2: only the hue changes on target 2. Push 1: hue remains selected but now adjusts target 1. Repeat for saturation and color temperature.
6. Test incompatible or empty sets, external attribute updates, final-only output when changing targets, idle revert/lock and raw button events. Verify that no stale command reaches the new target and fixed profiles are unaffected.
7. Add a speaker set and a dynamic Volume profile. With Hue active, select the speaker: the raw mode should become incompatible and rotation must not change volume or hue. Press the Hue gesture: it must not activate. Select Volume, rotate, and confirm it starts from the speaker's current volume. Press Hue again: Volume remains active. Return to lights: Volume becomes unavailable unless the lights also support setVolume. Select Hue again.
8. Assign Hue and Volume to the same gesture, test on each target, and test a mixed set where only some devices support each property. Verify fixed profiles and raw button events still work. With an explicit incompatible default, verify idle revert disables output; with automatic default, verify it chooses a compatible profile. Test universal mode with compatible custom devices only after basic specialized control passes.
9. Confirm that universal template and shared target selections can be saved, reopened and used.

Validation: source and manifest checks only. HPM installation, Groovy compilation and runtime operation have not been tested on a live hub. The Hubitat Groovy sandbox, parent-owned device-wrapper calls from child apps, real event timing and physical devices were not available for live testing. Parent app must be saved after shared set changes so event subscriptions are rebuilt.

## Copyright and licensing

Copyright © 2026 Andrew Peck. Licensed under the MIT License. See [LICENSE](LICENSE). Each Groovy source file also includes the full license notice.

Hue Tap Dial Controller is an independent Hubitat integration. It is not affiliated with or endorsed by Hubitat, Inc. or Signify. Philips Hue and Hubitat names identify the products used with this integration.

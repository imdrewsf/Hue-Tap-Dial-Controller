# Hue Tap Dial Controller

<!-- SPDX-License-Identifier: MIT -->

Use a Hue Tap dial paired with a Philips Hue Bridge to control Hubitat devices, including lighting, speakers, window coverings, fans and thermostats. Assign rotary functions and targets to the four buttons, or use virtual devices and button events with Hubitat automations. HTDC runs alongside CoCoHue independently and requires no additional hardware beyond the Hue Bridge and Hubitat hub.

**Version 0.1.10 beta** | Andrew Peck | Namespace: `imdrewsf`

[Installation and User Guide (PDF)](docs/HTDC-v0.1.10-User-Guide.pdf) · [Editable user guide (Word)](docs/HTDC-v0.1.10-User-Guide.docx) · [Release notes](CHANGELOG.md) · [MIT License](LICENSE)

## Installation using Hubitat Package Manager

1. Pair the Tap dial with the Hue Bridge using the Philips Hue app. Make sure Hubitat can reach the bridge.
2. Open Hubitat Package Manager (HPM). If it is not installed, follow the [official HPM installation instructions](https://hubitatpackagemanager.hubitatcommunity.com/installing.html).
3. In HPM, select **Package Manager Settings** > **Add a Custom Repository**. Paste and save:

   ```
   https://raw.githubusercontent.com/imdrewsf/Hue-Tap-Dial-Controller/main/hpm/repository.json
   ```

4. Return to the HPM main menu. Select **Install** > **Browse by Tags**, choose **Buttons**, and select **Hue Tap Dial Controller** by **Andrew Peck**.
5. Confirm installation of the package. Both apps and all eleven drivers are required and installed together.
6. In Hubitat **Apps**, select **Add User App** > **Hue Tap Dial Controller**. Enter the local IPv4 address of the bridge, press its physical link button, and select **Authorize**. Discover the rotary devices, enable the event listener and save.
7. Create function profiles inside the controller and choose a direct or virtual output. See the [user guide](docs/HTDC-v0.1.10-User-Guide.pdf) for setup examples.

For this custom repository, use **Browse by Tags** rather than **Search by Keywords**.

Alternatively, install directly using HPM **Install** > **From a URL** and the following package manifest address:

```
https://raw.githubusercontent.com/imdrewsf/Hue-Tap-Dial-Controller/refs/heads/main/hpm/packageManifest.json
```

The custom repository and direct manifest addresses require the GitHub repository to be published and accessible to the hub. The package targets Hubitat firmware 2.3.9 or later. Live compatibility has not been verified for that minimum version.

## Output methods

- **Virtual only:** the function profile updates its virtual device for use in Hubitat automations.
- **Direct target control:** HTDC sends commands to the selected physical devices and also updates the virtual profile device. Optional synchronization lets the dial start from a compatible reference device's current value.

## Future updates and repairs

Use **Update** in HPM when a new version becomes available. Back up your hub, review the release notes, and keep your app instances and profiles installed. After updating, save the parent app and test the functions you use. If a component is missing or an update fails, use **Repair** in HPM. To uninstall, remove or revise dependent automations, remove the HTDC app instances, then use HPM **Uninstall**.

## Shared target sets (optional)

In the parent app, find **[dial name] — shared device selection (optional)**. Set the number of target sets (0–16); 0 disables shared target selection. Name each target and select one or more devices for it. Optionally choose the set’s synchronization reference from its members, or leave it on Automatic (first compatible device). Use the single searchable all-device picker; no device category is required. Universal target and template inputs likewise use a single all-device picker. Specialized fixed-target selectors retain their capability filtering. Assign any physical button and gesture (immediate press, confirmed short push, hold, double tap, or release) to each target set. Save. Optionally designate the default target, used when no valid selection exists. Target selection is independent for each dial.

Example: four groups of RGB lights, four function profiles.

| Button | Short push selects target | Long press selects function |
|---|---|---|
| 1 | Living room | Dimmer (brightness) |
| 2 | Dining room | Hue |
| 3 | Kitchen | Color temperature |
| 4 | Bedroom | Saturation |

In each function profile, select Direct target control, then **Target source → Shared selected target (dynamic)**. Keep target synchronization enabled. Assign the desired button and gesture in the Function section. For Hue, leave **Set saturation with every hue change** off if saturation is to be independent. Fixed-device profiles use their own saved devices. Scene selection uses fixed scene slots. Generic numeric and raw relative rotation are virtual-only. You can duplicate profiles, configure inactivity policies, use physical button events and choose position or tilt control for compatible blinds.

One press can select both a target and a function if deliberately mapped to both: target selection runs first. Target-only gestures retain a compatible active function and do not unlock a locked dial. If the active dynamic function is incompatible with the new set, the dial is disabled until a compatible function is explicitly selected. Idle revert changes only the selected function, not the selected target. A fixed-target active profile remains fixed even if a shared target is selected. Immediate press/release can overlap longer gestures; use short push/hold/double tap for exclusive assignments. Duplicate target assignments resolve to the lowest slot ID. Duplicate function assignments resolve to the lowest **compatible** profile ID.

## Dynamic function compatibility

The parent app checks function availability before activation (button gesture, virtual device Select Function, or raw device selectFunction), on target changes, when resolving defaults and again when rotating. The profile remains installed and its assignments are retained, but it is unavailable if no device in the selected set supports the command.

* A Hue profile requires setHue (or setColor when forcing saturation); Volume requires setVolume. Compatibility comes from advertised driver commands, not the device name or category. A device that actually implements both may use both.
* A mixed set may use a function if **at least one** device supports it; only compatible members receive direct output. Other members are skipped.
* If Hue is active on an RGB light and you select a speaker, Hue is deactivated. The rotary becomes **incompatible** (disabled), waiting for a valid function selection. It does not automatically assign Volume, or resume Hue if you return to the RGB light; select the desired function.
* If you request an unavailable function while another valid function is active, the request is rejected and the valid function remains active. If locked, the dial stays locked. Physical button events still reach Rule Machine and Button Controller.
* The same gesture can be assigned to Hue and Volume: the first compatible matching profile wins. If more than one is compatible, the lowest profile ID wins.
* Automatic default selection chooses the first compatible preferred/default profile, else the first compatible enabled profile. An explicitly chosen default that is currently incompatible will leave the rotary disabled when the default is needed, rather than silently select a different function.
* Fixed-target and virtual-only profiles remain available regardless of shared target selection. They keep their own configured controls and mappings.

The raw rotary device reports currently selectable profiles in `availableFunctions`, excluded profiles in `unavailableFunctions`, and the last explicit selection outcome in `functionSelectionStatus`. `dialMode` can be `incompatible` in addition to active, locked and unassigned; ignored rotation is still observable via `ignoredRotationDelta`. These attributes have no effect on physical button event reporting.

## Value and command behavior

Switching targets does not issue a new direct-control command to the new target. Each shared profile retains a value per target set (keyed by slot and device membership). With synchronization enabled, the selected set's preferred reference supplies its current value when it supports the function and exposes its attribute. Otherwise the first compatible device exposing that attribute is used. With synchronization off or a missing report, the stored value (or the profile's initial default) is used. Incompatible devices are skipped; no compatible device means the function cannot activate, no direct output and no fallback to a previous fixed device. A pending final/rate-limited command is completed against the old target before an explicit target change; stale pending work is discarded if the set changed through configuration. The virtual profile's value can emit events as it synchronizes; existing automations subscribed to it may react to these events.

Universal control uses a fixed **template device** for command discovery only when shared mode is selected. Target devices must advertise the same single-value command and parameter kind; enumerated commands must have identical ordered choices. Unverified signatures are allowed only on the verified template device. Set safe bounds for every selected device. The template is not a fallback output. Specialized functions are preferable for heterogeneous sets of known devices. Shared groups use their optional set-level preferred reference when compatible, or the first compatible device exposing the synchronization attribute. The fixed profile reference selection does not apply.

## Rule Machine and diagnostics

The raw Rotary Input device reports all four physical button capabilities. It also provides `activeTarget`, `activeTargetId`, `availableTargets`, and `selectTarget(name or slot ID)`, and `selectFunction(name or profile ID)`. Use separate commands to select a function and a target externally. The parent app lists the current selection; the child app lists compatible and skipped devices. `testClockwise`, `testCounterclockwise`, and the button commands can exercise the same route without touching the physical dial.

## Suggested test

1. Set up and test a fixed dimmer profile.
2. Make two named target sets with RGB lights at different levels (e.g. 20% and 70%). Map push 1 and push 2.
3. Create shared dimmer and hue profiles; map hold 1 and hold 2. Keep saturation unchanged in the hue profile.
4. Hold 1, push 1, rotate: only target 1 should change from 20%. Push 2: no direct command to target 2 until rotation, which should start from 70%.
5. Hold 2: only the hue changes on target 2. Push 1: hue remains selected but now adjusts target 1. Repeat for saturation and color temperature.
6. Test incompatible or empty sets, external attribute updates, final-only output when changing targets, idle revert/lock and raw button events. Verify that no stale command reaches the new target and fixed profiles are unaffected.
7. Add a speaker set and a dynamic Volume profile. With Hue active, select the speaker: the raw mode should become incompatible and rotation must not change volume or hue. Press the Hue gesture: it must not activate. Select Volume, rotate, and confirm it starts from the speaker's current volume. Press Hue again: Volume remains active. Return to lights: Volume becomes unavailable unless the lights also support setVolume. Select Hue again.
8. Assign Hue and Volume to the same gesture, test on each target, and test a mixed set where only some devices support each property. Verify fixed profiles and raw button events still work. With an explicit incompatible default, verify idle revert disables output; with automatic default, verify it chooses a compatible profile. Test universal mode with compatible custom devices only after basic specialized control passes.
9. Confirm that universal template and shared target selections can be saved, reopened and used.
10. For a shared set containing two dimmable lights at different levels, choose the second light as reference and select the dimmer. Confirm its reported level is used without sending a command. Test Automatic, a reference that lacks the active function or its attribute, a deleted reference, synchronization disabled, and independent dials.

Validation: source and manifest checks only. This repository package has been checked locally. HPM installation and live-hub operation of the assembled release have not been independently tested. Parent app must be saved after shared set changes so event subscriptions are rebuilt.

## Copyright and licensing

Copyright © 2026 Andrew Peck. Licensed under the MIT License. See [LICENSE](LICENSE). Each Groovy source file and the validation script include the full license notice. The Word and PDF guides contain the full MIT License. The HPM JSON files include copyright and license notices in their descriptive fields.

Hue Tap Dial Controller is an independent Hubitat integration. It is not affiliated with or endorsed by Hubitat, Inc. or Signify. Philips Hue and Hubitat names identify the products used with this integration.

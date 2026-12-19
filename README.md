**HUBITAT / PHILIPS HUE**

# Hue Tap Dial Controller

### Installation and user guide

Version 0.1.11 beta · December 2026 · Revision 2026121803

Copyright © 2026 Andrew Peck. Licensed under the MIT License.

Hue Tap Dial Controller is an independent Hubitat integration. It is not affiliated with or endorsed by Hubitat, Inc. or Signify.

---

## Contents

**Getting started**

- [Equipment and connection](#equipment-and-connection)
- [Install with Hubitat Package Manager](#install-with-hubitat-package-manager)
- [Connect the Hue Bridge](#connect-the-hue-bridge)

**Function profiles**

- [Function profiles](#function-profiles)
- [Function profile types](#function-profile-types)
- [Fixed profile example](#fixed-profile-example)
- [Shared profile example](#shared-profile-example)
- [Mixed fixed and shared profile example](#mixed-fixed-and-shared-profile-example)
- [Dimmer (brightness)](#dimmer-brightness)
- [Example: Create a dimmer](#example-create-a-dimmer)
- [Color wheel (hue)](#color-wheel-hue)
- [Saturation](#saturation)
- [Color temperature](#color-temperature)
- [Volume](#volume)
- [Blinds / shade position](#blinds--shade-position)
- [Fan speed](#fan-speed)
- [Heating setpoint](#heating-setpoint)
- [Cooling setpoint](#cooling-setpoint)
- [Scene selection](#scene-selection)
- [Generic numeric value](#generic-numeric-value)
- [Raw relative rotation](#raw-relative-rotation)
- [Universal device control](#universal-device-control)

**Dynamic control**

- [Create shared target sets](#create-shared-target-sets)
- [Create profile sets](#create-profile-sets)
- [Example: switch controls for one device](#example-switch-controls-for-one-device)
- [Compatibility and context-sensitive buttons](#compatibility-and-context-sensitive-buttons)
- [Synchronization and remembered values](#synchronization-and-remembered-values)

**Dial behavior and automations**

- [Button gestures](#button-gestures)
- [Default functions and inactivity](#default-functions-and-inactivity)
- [Adjust rotation behavior](#adjust-rotation-behavior)
- [Rule Machine and Button Controller](#rule-machine-and-button-controller)

**Reference**

- [Copyright and license](#copyright-and-license)

---

## Equipment and connection

The Hue Bridge receives the physical dial’s button and rotation reports. HTDC listens for those reports and controls devices in Hubitat.

| 1. Hue Tap dial | 2. Hue Bridge | 3. HTDC on Hubitat |
| --- | --- | --- |
| Physical buttons and rotary ring | Receives the dial reports | Selects a profile and changes a value |

| Direct control | Virtual control |
| --- | --- |
| Hubitat sends a command to the selected device. | A Hubitat virtual device supplies a value for your rules. |

### Before you begin

- A Hue Tap dial switch already paired to a compatible Hue Bridge.
- Hubitat Package Manager (HPM) installed on your hub.
- A Hubitat Elevation hub that can reach the Hue Bridge, with the devices you intend to control available in Hubitat.

HTDC can coexist with other Hue integrations, including CoCoHue.

HTDC also works with Rule Machine and Button Controller automations.

[↑ Back to contents](#contents)

## Install with Hubitat Package Manager

Hubitat Package Manager (HPM) installs both HTDC apps and all eleven drivers together. It also manages future code updates.

### Prepare your hub

1. Open the hub’s web interface. In **Settings &gt; Backup and Restore**, create and download a local backup.
2. Open **Hubitat Package Manager** under Apps. If HPM is not installed, follow the [official HPM installation instructions](https://hubitatpackagemanager.hubitatcommunity.com/installing.html).

### A. Install using a custom repository

1. In HPM, choose Package Manager Settings (or Settings), then Add a Custom Repository.
2. Paste the repository address below. Save and return to the HPM main menu.

   <https://raw.githubusercontent.com/imdrewsf/Hue-Tap-Dial-Controller/main/hpm/repository.json>

3. Choose Install, then Search by Tags. Select Buttons and find Hue Tap Dial Controller.
4. Select the package and confirm the installation. All 13 components are required.

### B. Alternatively, install directly from a URL

1. In HPM, choose Install, then From a URL.
2. Paste the package manifest address below and follow the prompts to confirm installation.

   <https://raw.githubusercontent.com/imdrewsf/Hue-Tap-Dial-Controller/refs/heads/main/hpm/packageManifest.json>

### Add the parent app

1. Go to **Apps** and choose **Add User App** (or Add App, depending on the hub version).
2. Select **Hue Tap Dial Controller**. Create function profiles inside the controller rather than adding Hue Tap Dial Function separately.

[↑ Back to contents](#contents)

## Connect the Hue Bridge

Set up one parent controller app for each bridge. A parent can discover and manage more than one dial on that bridge.

### Authorize and discover

1. Open **Hue Tap Dial Controller** in Apps.
2. Enter your bridge’s local network address in Hue Bridge IPv4 address. You can usually find it in your router’s connected-device list.
3. Press the physical link button on top of your Hue Bridge, then promptly select **Authorize** in the controller app. You should see an authorization confirmation.
4. Select **Discover / refresh rotary devices**. The app lists the detected dials and the number discovered.
5. Leave **Enable event listener** on. Keep **Log incoming rotary and button reports** off for normal use.
6. Give the bridge instance a useful name under Diagnostics, if desired, and select **Done**. Reopen the controller app.

| On the controller page | Expected result |
| --- | --- |
| **Authorization** | Authorized. Discovery can proceed. |
| **Discovered rotary devices** | Your dial name appears in the list. |
| **Event stream** | Connected after the app is saved and the event connection opens. |
| **Devices** | A bridge listener and one Rotary input device per discovered dial. |

### Confirm communication

In Hubitat **Devices**, open the device named for your dial followed by Rotary input. Turn the dial and check the current states for rotationDelta or rotationSteps. Press a button and check lastButton or the button events. The controller can receive button events even before you create a function profile.

[↑ Back to contents](#contents)

## Function profiles

A function profile determines which property the dial adjusts, how it behaves, and where its output goes. You can set up multiple profiles for the same function type, then select them with a button gesture or an automation.

### Supported function types

<table>
  <tbody>
    <tr><td><a href="#dimmer-brightness">Dimmer (brightness)</a></td><td><a href="#fan-speed">Fan speed</a></td></tr>
    <tr><td><a href="#saturation">Saturation</a></td><td><a href="#heating-setpoint">Heating setpoint</a></td></tr>
    <tr><td><a href="#color-wheel-hue">Color wheel (hue)</a></td><td><a href="#cooling-setpoint">Cooling setpoint</a></td></tr>
    <tr><td><a href="#color-temperature">Color temperature</a></td><td><a href="#generic-numeric-value">Generic numeric value</a></td></tr>
    <tr><td><a href="#scene-selection">Scene selection</a></td><td><a href="#raw-relative-rotation">Raw relative rotation</a></td></tr>
    <tr><td><a href="#volume">Volume</a></td><td><a href="#universal-device-control">Universal device control</a></td></tr>
    <tr><td><a href="#blinds--shade-position">Blinds / shade position</a></td><td></td></tr>
  </tbody>
</table>

### Output methods

Every function profile creates a virtual device to report dial activity and provide an interface for Hubitat automations. Most profiles can also send direct commands to one or more physical devices.

| Setting | Behavior |
| --- | --- |
| **Virtual only** | Function output is sent to a virtual device for use by other rules or automation. |
| Direct target control | HTDC sends commands to the selected physical devices and also updates the virtual device. When enabled, synchronization uses a compatible device as a reference. |

[↑ Back to contents](#contents)

## Function profile types

A fixed function profile sends output to the same device or group of devices whenever it is active. For example, a dimmer profile could control a specific light. A shared (dynamic) profile can instead follow whichever configured device set is currently selected.

| Fixed devices | Shared selected target (dynamic) |
| --- | --- |
| The same saved device or group every time. | Use the current set selected for this dial. |

### Fixed profile example

|  | Button 1 push | Button 2 push | Button 3 push | Button 4 push |
| --- | --- | --- | --- | --- |
| **Dial function** | Dimmer | Hue | Dimmer | Blinds / Tilt |
| **Devices controlled** | Bedroom Lamp | Bedroom Lamp | Kitchen Light<br>Front Hall Lights<br>Mud Room Lights | Bedroom Blinds<br>Office Blinds |

Create four fixed function profiles with the devices shown. Assign Single push (short press) to the corresponding button in each profile.

### Example usage

| Goal | Steps |
| --- | --- |
| **Dim the bedroom lamp** | 1. Push button 1.<br>2. Turn the dial. |
| **Change the bedroom lamp color** | 1. Push button 2.<br>2. Turn the dial. |
| **Dim the kitchen, front hall and mud room lights** | 1. Push button 3.<br>2. Turn the dial. |
| **Open or close the slats of the bedroom and office blinds** | 1. Push button 4.<br>2. Turn the dial. |

[↑ Back to contents](#contents)

## Shared profile example

Use a short push to select a lighting function and a long press (hold) to select the device set. Release the button after the hold, then push the function button. The same four profiles can control any set.

|  | Button 1 push | Button 2 push | Button 3 push | Button 4 push |
| --- | --- | --- | --- | --- |
| **Dial function** | Dimmer | Hue | Saturation | Color temperature |

|  | Button 1 hold | Button 2 hold | Button 3 hold | Button 4 hold |
| --- | --- | --- | --- | --- |
| **Devices selected** | Bedroom Lamp<br>Bedroom Overhead | Living Room Lamps<br>Living Room Spots | Office Lamps | Kitchen Lights<br>Hallway Lights<br>Mud Room Lights |

Create the four shared device sets and assign their hold gestures. Create four direct function profiles using Shared selected target (dynamic) and assign their push gestures.

### Example usage

| Goal | Steps |
| --- | --- |
| **Dim the bedroom lamp and overhead light** | 1. Hold button 1.<br>2. Push button 1.<br>3. Turn the dial. |
| **Change the color of the bedroom lamp and overhead light** | 1. Hold button 1.<br>2. Push button 2.<br>3. Turn the dial. |
| **Adjust the color temperature of the office lamps** | 1. Hold button 3.<br>2. Push button 4.<br>3. Turn the dial. |
| **Dim the kitchen, hallway and mud room lights** | 1. Hold button 4.<br>2. Push button 1.<br>3. Turn the dial. |

Without a linked profile-set change, a target-only gesture retains the current shared function if compatible. Fixed and virtual-only profiles remain available when the shared set changes. Scene selection uses fixed scene slots. Generic numeric and raw relative rotation are virtual-only. Universal device control always includes direct control.

[↑ Back to contents](#contents)

## Mixed fixed and shared profile example

Combine shared lighting functions with fixed profiles for blinds and speaker volume. Push a button to choose a function or hold it to select a lighting set.

|  | Button 1 push | Button 2 push | Button 3 push | Button 4 push |
| --- | --- | --- | --- | --- |
| **Profile type** | Shared | Shared | Fixed | Fixed |
| **Dial function** | Dimmer | Hue | Blinds | Volume |
| **Devices controlled** | Selected device set | Selected device set | Bedroom Blinds<br>Office Blinds | Living Room Speakers |

|  | Button 1 hold | Button 2 hold | Button 3 hold | Button 4 hold |
| --- | --- | --- | --- | --- |
| **Devices selected** | Bedroom Lamps | Living Room Lamp<br>Living Room Spots | Office Lamps | Kitchen Lights<br>Hallway Lights<br>Mud Room Lights |

### Example usage

| Goal | Steps |
| --- | --- |
| **Dim the living room lights** | 1. Hold button 2.<br>2. Push button 1.<br>3. Turn the dial. |
| **After dimming the living room lights, change their color** | 1. Push button 2.<br>2. Turn the dial. |
| **Adjust the bedroom and office blinds** | 1. Push button 3.<br>2. Turn the dial. |
| **Change the living room speaker volume** | 1. Push button 4.<br>2. Turn the dial. |

The fixed profiles always control their assigned devices, while the shared profiles follow the selected lighting group. This allows frequently used devices to remain immediately accessible without sacrificing the flexibility of shared profiles.

[↑ Back to contents](#contents)

## Dimmer (brightness)

Turn the ring to dim a lamp or a group of lights. The level can also be used in Hubitat automations.

### Configure the dimmer

1. Create a function profile, name it for the light or room, select the dial and choose Dimmer (brightness).
2. Choose **Direct target control** if HTDC will control the lights itself. Under Target source, choose **Fixed devices (this profile)** and select one or more dimmable lights in **Devices to control**. Choose Shared selected target (dynamic) instead if the lights will change with the selected target set.
3. Keep **Synchronize to a reference target** enabled. For a fixed group, choose which light should supply the starting brightness level, or leave the reference selection at its default.
4. Assign the desired button gesture and save the profile. Use Virtual only instead if a Hubitat rule should act on the level.

### Default initial settings

| Setting | Starting value or recommendation |
| --- | --- |
| **Minimum / Maximum** | 0 / 100 percent |
| **Output increment** | 1 |
| **Value change per Hue rotation step** | 0.5 |
| **Wrap maximum back to minimum** | Off |
| **Direct target command timing** | Live, rate limited |

### Try it with two lights

| Starting levels | Reference device | Turn clockwise |
| --- | --- | --- |
| Lamp A: 30%<br>Lamp B: 70% | Lamp A, current level 30% | Both lights receive the new level |

The first adjustment starts from the reference light’s level. Both lights receive the same new level, rather than maintaining the difference between them. Turn counterclockwise to lower the level. Reaching zero sends an off command to the target lights.

> [!NOTE]
> **Virtual dimmer** The profile creates an HTDC Dimmer device that reports its current level and can be used to select this function. It remains available even when direct control is enabled.

[↑ Back to contents](#contents)

## Example: Create a dimmer

1. Open **Hue Tap Dial Controller** under Apps. In **Function profiles**, select **Add function profile**.
2. Enter a **Function / device name**, such as Living Room Dimmer. Select your Tap dial under **Rotary device**.
3. Set **Function type** to Dimmer (brightness).
4. Under **Optional button to select this function**, pick Button 1. Set its gesture to **Single push (short press)**. Turn on **Preferred default function** if you want Dimmer to be the default.
5. In **Output**, choose **Direct target control**, then set **Target source** to **Fixed devices (this profile)**. Select one or more dimmable lights under **Devices to control**.
6. Leave **Synchronize to a reference target** on. If the list contains more than one light, choose the device whose brightness should serve as the reference.
7. Start with the default rotation values below. Select **Done**. Return to the parent and select Done if prompted.

| Rotation setting | Starting value |
| --- | --- |
| **Minimum / Maximum** | 0 / 100 |
| **Output increment** | 1 |
| **Value change per Hue rotation step** | 0.5 |
| **Wrap / Reverse / Acceleration** | Off |
| **Direct target command timing** | Live, rate limited |
| **Minimum interval / Rotation stop timeout** | 250 ms / 700 ms |

> [!NOTE]
> **Virtual device** The Living Room Dimmer device created by the profile shows the current value and has a Select Function command. It is available under Devices even when direct control is used.

[↑ Back to contents](#contents)

## Color wheel (hue)

Move around the color spectrum by turning the ring. Use this profile for color selection rather than brightness or the intensity of the color.

### Configure the color wheel

1. Create a profile with **Color wheel (hue)** as its function type. Select the dial and give the profile a name such as Living Room Hue.
2. Choose a direct output and select the color lights, or choose Shared selected target to follow the current device group.
3. Keep **Set saturation with every hue change** off to change hue without explicitly sending a new saturation value. Turn it on only if you want every adjustment to use a chosen saturation from 1 to 100%. The target must support the combined color command.
4. Enable synchronization to start from the current hue. Assign a button gesture and save.

### Default initial settings

| Setting | Starting value or recommendation |
| --- | --- |
| **Minimum / Maximum** | 0 / 100, Hubitat hue scale |
| **Output increment** | 1 |
| **Value change per Hue rotation step** | 0.5 |
| **Wrap maximum back to minimum** | On |
| **Direct target command timing** | Live, rate limited |

### A continuous color wheel

| Hue near 0 | Hue near 33 | Hue near 67 | Hue near 100 |
| --- | --- | --- | --- |
| Red | Green | Blue | Returns to red |

*Color names are approximate. Hubitat uses 0 to 100 around the color wheel rather than degrees. Actual shades depend on the light.*

> [!NOTE]
> **Independent color controls** Create a separate Saturation profile to adjust color intensity. A hue-only command does not explicitly set brightness or saturation, although a light’s own driver may change its color mode.

[↑ Back to contents](#contents)

## Saturation

Adjust the richness of a color from nearly white to vivid, without explicitly changing the selected hue.

### Configure saturation

1. Create a profile and choose **Saturation** as its function type.
2. Select a direct output and one or more compatible color lights, or use Shared selected target. Leave Virtual only selected if a rule will use the reported value instead.
3. Enable **Synchronize to a reference target** if the dial should begin at the light’s current saturation.
4. Assign a gesture different from the hue profile, then save.

### Default initial settings

| Setting | Starting value or recommendation |
| --- | --- |
| **Minimum / Maximum** | 0 / 100 percent |
| **Output increment** | 1 |
| **Value change per Hue rotation step** | 0.5 |
| **Wrap maximum back to minimum** | Off |
| **Direct target command timing** | Live, rate limited |

### Color intensity

| 0% | 50% | 100% |
| --- | --- | --- |
| No color saturation | Moderately saturated | Fully saturated |

Saturation is not the same as brightness. A dim light can still have a vivid color, and a bright light can have a pale color.

> [!NOTE]
> **Use with the color wheel** To adjust hue and saturation independently, leave Set saturation with every hue change off in the hue profile. If it is on, later turns of the hue profile will send its chosen saturation again.

[↑ Back to contents](#contents)

## Color temperature

Adjust the appearance of white light from warm to cool. The dial changes the white color temperature in Kelvin (K).

### Configure white light

1. Add a **Color temperature** function profile and select the dial.
2. Choose a direct output and compatible tunable-white or color lights, or select a shared target set containing those lights.
3. Enable synchronization so the next adjustment starts from the device’s current color temperature.
4. Set the minimum and maximum to match the range supported by your lights. Assign a button gesture and save.

### Default initial settings

| Setting | Starting value or recommendation |
| --- | --- |
| **Minimum / Maximum** | 2200 / 6500 K |
| **Output increment** | 50 K |
| **Value change per Hue rotation step** | 20 K |
| **Wrap maximum back to minimum** | Off |
| **Direct target command timing** | Live, rate limited |

### White light examples

| 2200 K | 3500 K | 6500 K |
| --- | --- | --- |
| Very warm white | Neutral to warm white | Cool daylight white |

*These are approximate appearances. Some lights support a narrower range than the defaults.*

> [!NOTE]
> **Color mode** A color-capable light may switch to white mode when it receives a color-temperature command. Its driver determines the exact behavior. Use the hue profile to select a color again.

[↑ Back to contents](#contents)

## Volume

Adjust a speaker or another Hubitat audio device without using a lighting dimmer.

### Configure audio volume

1. Create a function profile and select **Volume**.
2. Choose **Direct target control** and select your speaker or audio device in Devices to control. Use Shared selected target if one volume profile should follow different speakers.
3. Enable synchronization so the dial begins at the reported volume. When using multiple fixed speakers, choose a reference device if desired.
4. Set an appropriate maximum volume for the device and assign a button gesture. Save the profile.

### Default initial settings

| Setting | Starting value or recommendation |
| --- | --- |
| **Minimum / Maximum** | 0 / 100 percent, or a lower maximum |
| **Output increment** | 1 |
| **Value change per Hue rotation step** | 0.5 |
| **Wrap maximum back to minimum** | Off |
| **Direct target command timing** | Live, rate limited |

If a speaker does not report its actual volume, or synchronization is turned off, the profile uses its remembered value. Set the rotation sensitivity low enough to make small adjustments comfortably.

### Volume in automations

Use Virtual only if a rule will send the audio commands. The HTDC Volume virtual device also offers volume up/down and mute/unmute commands. Its mute command sets the profile value to zero, and unmute returns to its last nonzero level or its fallback value.

> [!NOTE]
> **Different device types** If the volume profile follows a shared target set, it is available only when a compatible audio device is in the selected set.

[↑ Back to contents](#contents)

## Blinds / shade position

Control the height of a shade or the angle of a blind’s slats. One profile adjusts one property, so create separate profiles if the blind supports both.

### Choose the property

| Property to control | Movement | Required physical command |
| --- | --- | --- |
| **Position (raise/lower)** | Raise or lower the blind. | Set Position |
| **Tilt (slat angle)** | Change the slat angle. | Set Tilt Level or Set Tilt |

### Configure a position profile

1. Create a **Blinds / shade position** profile, give it a name and choose a direct output.
2. Under **Property to control**, select **Position (raise/lower)**. Choose the blind under Devices to control, or use a shared target set.
3. Keep synchronization enabled if the device reports its position. Save the profile, select it and test a small movement.

### Configure a separate tilt profile

1. Create another Blinds / shade position profile. Choose direct output and **Tilt (slat angle)**.
2. For a fixed target, choose **Window Blind (standard)** or **Window Shade (custom tilt drivers)** under Target device capability to find the device.
3. Check the app’s status notes for the supported command and property. Assign a distinct name and gesture. Save and test the slat angle.

### Default initial settings

| Setting | Starting value or recommendation |
| --- | --- |
| **Minimum / Maximum** | 0 / 100 percent for either property |
| **Output increment / sensitivity** | 1 / 0.5 |
| **Direct target command timing** | When rotation stops |

> [!NOTE]
> **Tilt display** The virtual shade reports the adjusted property as position, even in Tilt mode. A missing tilt or position report prevents synchronization but may still allow direct control. If a command is missing, try the Universal device control profile.

*Check the real blind’s direction and limits. The virtual Stop Position Change command attempts to stop direct position movement if supported. It does not stop tilt.*

[↑ Back to contents](#contents)

## Fan speed

Step through the speed choices of a compatible fan rather than percentage values.

### Configure fan speeds

1. Add a **Fan speed** function profile. Choose direct output and the fan, or choose Shared selected target.
2. Under **Supported speeds (fixed order)**, select only the speeds the fan accepts. Available choices are off, low, medium-low, medium, medium-high, high and auto.
3. Enable synchronization so the dial starts from the fan’s reported speed when that speed is in the selected list.
4. Assign a gesture and save. Choose Virtual only if you want a rule to use the selected speed.

### Default speed choices

| Dial position | Speed |
| --- | --- |
| **0** | off |
| **1** | low |
| **2** | medium |
| **3** | high |

The numeric positions begin at zero. They change automatically if you choose a different set of speeds. The order of the speed choices is fixed.

### Default initial settings

| Setting | Starting value or recommendation |
| --- | --- |
| **Output increment** | 1, one speed at a time |
| **Value change per Hue rotation step** | 0.1 |
| **Wrap maximum back to minimum** | Off |
| **Direct target command timing** | Live, rate limited |

> [!NOTE]
> **Virtual fan** The virtual fan device reports the selected speed and its numeric position. Enable wrapping only if you want the final choice to cycle back to the first.

[↑ Back to contents](#contents)

## Heating setpoint

Adjust the desired heating temperature of a compatible thermostat. The dial changes the heating setpoint, not the thermostat’s operating mode.

### Configure the heating control

1. Create a **Heating setpoint** function profile and select the dial.
2. Choose a direct output and a thermostat that supports the heating setpoint, or use a shared target set containing a compatible thermostat.
3. Keep synchronization enabled to start at the thermostat’s reported heating setpoint.
4. Set appropriate temperature bounds and assign a gesture. Save the profile.

### Default temperature settings

| Setting | Fahrenheit | Celsius |
| --- | --- | --- |
| **Minimum** | 60 °F | 15 °C |
| **Maximum** | 80 °F | 27 °C |
| **Output increment** | 1 °F | 0.5 °C |

HTDC uses the hub’s configured temperature scale. Adjust the defaults to the safe range supported by your thermostat and heating system.

### Default initial settings

| Setting | Starting value or recommendation |
| --- | --- |
| **Value change per Hue rotation step** | 0.1 in the hub’s temperature scale |
| **Wrap maximum back to minimum** | Off |
| **Direct target command timing** | Live, rate limited |

[↑ Back to contents](#contents)

## Cooling setpoint

Adjust the desired cooling temperature independently of the heating setpoint.

### Configure the cooling control

1. Create a **Cooling setpoint** function profile with a distinct name, such as Living Room Cooling.
2. Choose direct output and a thermostat that accepts a cooling setpoint, or configure a shared target set with a compatible thermostat.
3. Enable synchronization so the dial starts at the reported cooling setpoint instead of the previous value of another function.
4. Set temperature bounds appropriate for your equipment. Assign a gesture and save.

### Default temperature settings

| Setting | Fahrenheit | Celsius |
| --- | --- | --- |
| **Minimum** | 65 °F | 18 °C |
| **Maximum** | 85 °F | 30 °C |
| **Output increment** | 1 °F | 0.5 °C |

The hub’s configured temperature scale determines which defaults are used. Leave wrapping off, so the dial stays at the endpoint rather than jumping to the opposite temperature limit.

### Default initial settings

| Setting | Starting value or recommendation |
| --- | --- |
| **Value change per Hue rotation step** | 0.1 in the hub’s temperature scale |
| **Wrap maximum back to minimum** | Off |
| **Direct target command timing** | Live, rate limited |

[↑ Back to contents](#contents)

## Scene selection

Use the rotary ring to choose a scene or another preset represented by a numbered slot.

### Configure scene slots

1. Create a **Scene selection** profile. Enter **Number of scene slots (1–20)**.
2. Choose a direct output and assign a switch-like Hubitat scene activator to each slot. When a slot is selected by rotation, HTDC sends an on command to that slot’s switch.
3. Use **When rotation stops** to avoid activating every intermediate scene during a turn. Leave wrapping enabled if you want the list to cycle.
4. Assign a gesture and save.

### Example: four living room scenes

| Slot | Scene switch |
| --- | --- |
| **1** | Relax |
| **2** | Reading |
| **3** | Movie |
| **4** | All lights bright |

### Default initial settings

| Setting | Starting value or recommendation |
| --- | --- |
| **Number of scene slots** | 3 by default, up to 20 |
| **Output increment** | 1, one slot at a time |
| **Value change per Hue rotation step** | 0.1 |
| **Wrap maximum back to minimum** | On |
| **Direct target command timing** | When rotation stops |

> [!NOTE]
> **Use a rule instead** With Virtual only selected, a Rule Machine rule can watch the numeric value and activate the corresponding scene or other preset. Scene slots stay fixed and do not follow shared target sets.

[↑ Back to contents](#contents)

## Generic numeric value

Produce a number that can represent a preset, a custom setting or a value consumed by a Hubitat automation.

### Configure a numeric profile

1. Create a profile and choose **Generic numeric value**.
2. In Rotation behavior, set the minimum, maximum and increment to match your intended use. For preset selection, a range of 0 to 10 with an increment of 1 gives eleven choices.
3. Choose a sensitivity and decide whether the value should wrap. Assign a gesture and save.
4. In Rule Machine or another app, select the profile’s HTDC Numeric virtual device and use its value attribute.

### Default initial settings

| Setting | Starting value or recommendation |
| --- | --- |
| **Minimum / Maximum** | 0 / 100 by default |
| **Output increment** | 1 |
| **Value change per Hue rotation step** | 0.5 |
| **Wrap maximum back to minimum** | Off |
| **Output** | Virtual only |

### Example: select three presets

| Numeric value | Rule action |
| --- | --- |
| **0** | Select preset A |
| **1** | Select preset B |
| **2** | Select preset C |

For this example, set the range to 0 through 2, use increment 1 and choose a suitable sensitivity. A rule can react to a change in the value and run the matching action.

> [!NOTE]
> **Remembered value** This profile retains its numeric value. It does not read a real device or follow a shared target set. Use Raw relative rotation instead when an automation needs the direction and size of each individual report.

[↑ Back to contents](#contents)

## Raw relative rotation

Report signed movement from each rotation report instead of keeping a dial position or setting a target value.

### Configure raw rotation

1. Create a function profile and select **Raw relative rotation**.
2. Leave **Reverse signed movement** off for the usual direction, or turn it on if you want the signs reversed.
3. Assign a button gesture to select the function, then save.
4. In Rule Machine or another automation app, select the profile’s HTDC Numeric virtual device and use its value events.

### Reading rotation events

| Example report | Virtual value | Interpretation |
| --- | --- | --- |
| **Clockwise, 5 steps** | 5 | Move in the positive direction |
| **Counterclockwise, 3 steps** | -3 | Move in the negative direction |
| **Clockwise, 5 steps again** | 5 | Another separate movement event |

The value represents the signed movement in a single Hue rotation report. Consecutive reports produce events even when their values are identical. The sizes shown above are illustrative.

> [!NOTE]
> **No absolute position** Raw relative rotation is virtual-only and has no shared target selector, range or sensitivity settings. It differs from Generic numeric value, which maintains a bounded current value.

[↑ Back to contents](#contents)

## Universal device control

Universal mode lets you select a device first and then choose a property or command that the device exposes.

1. Create a **Universal device control** profile and select either Fixed devices or Shared selected target.
2. For fixed control, choose the **Target device** using the all-device selector. For shared control, choose a **Template device (for command discovery)** that provides the command you want to use.
3. Open **Property to control / device command**. Select a listed numeric command or a command that has a defined list of choices. For example, a custom blind driver might expose Set Tilt Level.
4. Leave **Synchronize with the device’s current value** on when possible. Set **Synchronization attribute** to Automatic, or explicitly choose the reported value that matches the command. If no suitable value is reported, select No synchronization attribute.
5. For numeric commands, set the minimum, maximum, increment and sensitivity in the device’s own units. For listed choices, the dial moves through their displayed order. Save and test at low or safe values.

| Example | Command selection | Expected value |
| --- | --- | --- |
| **Speaker** | setVolume | 0 to 100 (if that driver uses percent) |
| **Custom shade tilt** | setTiltLevel or setTilt | 0 to 100 if supported |
| **Thermostat fan mode** | setThermostatFanMode | Ordered choices, if advertised |

### Finding the right command

The device’s Hubitat page lists available commands and current states. Try the intended command on that page first. Universal mode only offers commands with a supported single-value input. Some older drivers provide incomplete descriptions.

> [!WARNING]
> **Advanced option** Show custom setters with missing parameter metadata is intended for users who can verify the command independently. Confirm that the command accepts a single number before enabling it. Do not guess a command’s range.

In shared mode the template is not automatically controlled. Other targets must expose a matching command and value type. For choice lists, the choices must also match in the same order. Unverified commands are restricted to the verified template device.

[↑ Back to contents](#contents)

## Create shared target sets

A shared target set is a saved selection of one or more devices. Switching sets changes where dynamic profiles send their commands.

### Configure device sets in the parent app

1. Open **Hue Tap Dial Controller**. Find the section named for your dial followed by **shared device selection (optional)**.
2. Set **Number of selectable target sets (0–16)** to the number of device groups you need. A value of 0 disables shared target selection.
3. Name each target set and choose one or more Hubitat devices from the searchable list.
4. Optionally choose a **synchronization reference** from the set. Leave Automatic (first compatible device) selected to use automatic reference selection.
5. Select **Button to select \[target name\]** and **Target selection gesture**. A short push is useful for selecting a target while a hold selects a function.
6. Under **Default target set**, choose the set to use when no valid set is selected. If no default is chosen, the first valid set is used.
7. Select **Done** in the parent app. Reopen it and check **Selected target**. Saving rebuilds the target event subscriptions.

| Set name | Devices | Button and gesture |
| --- | --- | --- |
| **Living Room** | Living Room color lights | Button 1, Single push |
| **Kitchen** | Kitchen color lights | Button 2, Single push |
| **Speaker** | Living Room speaker | Button 3, Single push |
| **Blinds** | Living Room blind | Button 4, Single push |

### Link profiles to the shared selection

In a compatible direct function profile, set Target source to Shared selected target (dynamic). Enable synchronization in each profile that should use the set’s reference. Fixed profiles need no changes.

> [!NOTE]
> **Selection is per dial** Different Tap dials can have independent shared targets, active functions, and default settings, even when they use the same Hue Bridge.

[↑ Back to contents](#contents)

## Create profile sets

Device sets determine which devices are controlled. Profile sets determine which function each button and gesture selects. Either can change independently.

### Configure profile sets

1. Create the function profiles you want to use. Leave Optional button to select this function at None if the profile should only be mapped within a profile set.
2. Open the parent app. Under your dial’s profile sets (optional), enter the number of sets (0–16) and name each one.
3. Set the number of button mappings (0–20) for each set. For each mapping, select a button, a gesture and an existing function profile.
4. Optionally assign a button and gesture to select the entire set. Choose its default function and activation behavior.
5. In shared device selection, choose Profile set to activate with \[target name\]. Select Keep current profile set if the target should not change the mapping. Select Global assignments to return to ordinary mappings.
6. Choose a Default profile set for use when no valid set is selected, then select Done.

### When a different profile set becomes active

| Activation setting | Result |
| --- | --- |
| **Keep current mapped function if compatible, otherwise select default** | Retain a compatible function mapped in the new set. Otherwise select its default. |
| **Select default function** | Select the set’s default each time a different set is activated. |
| **Disable rotation until a function is selected** | Wait for an explicit function selection before accepting rotation. |

Choose a specific mapped default, Automatic (preferred or first compatible mapped profile), or None. If no compatible default is available, the dial waits for a function. A set change never unlocks a dial locked by inactivity. Selecting an already-active set does not reset its function.

Global mappings remain available for gestures not assigned in the selected set. An explicit set mapping that is unavailable is rejected, not replaced by a global action. With zero profile sets, existing button assignments work as before.

[↑ Back to contents](#contents)

## Example: switch controls for one device

Select a music player and its Playback set with a hold, then switch to Audio Adjustment with a double tap. The selected player does not change.

### Set up the gestures

| Gesture | Selection |
| --- | --- |
| **Hold button 1** | Lights device set + Lighting profile set |
| **Hold button 2** | Music player device set + Playback profile set |
| **Double tap button 1** | Playback profile set only |
| **Double tap button 2** | Audio Adjustment profile set only |

### Map functions within each profile set

| Short push | Lighting | Playback | Audio Adjustment |
| --- | --- | --- | --- |
| **Button 1** | Dimmer | Volume | Volume |
| **Button 2** | Hue | Tuning | Bass |
| **Button 3** | Saturation | Seek | Treble |
| **Button 4** | Color temperature | Track skip | Balance |

### Example usage

| Goal | Steps |
| --- | --- |
| **Dim the lights** | Hold 1, release, push 1, turn the dial. |
| **Adjust the music player’s volume** | Hold 2, release, push 1, turn the dial. |
| **Change the same player’s bass** | Double tap 2, push 2, turn the dial. |
| **Return to playback and skip tracks** | Double tap 1, push 4, turn the dial. |

*Audio functions depend on the commands provided by the music player’s driver. Use Universal device control for compatible single-value commands. For track skipping, use a Raw relative rotation profile with a rule that sends next or previous track commands. Profile sets can map virtual-only profiles without relying on driver compatibility. Configure rules to act only on the intended profile and target.*

Rule Machine can call selectProfileSet by name or slot number and read activeProfileSet, activeProfileSetId or availableProfileSets on the Rotary Input device. Select the target first, then the profile set, then a function if needed. Global assignments can be selected by name or the ID `__global__`.

[↑ Back to contents](#contents)

## Compatibility and context-sensitive buttons

HTDC checks whether the current target advertises the command required by a dynamic profile before activating it. The device’s name or category does not determine compatibility.

| Dynamic function | Color light | Speaker | Blind |
| --- | --- | --- | --- |
| **Dimmer** | Yes | No | No |
| **Hue / Saturation** | Yes | No | No |
| **Color temperature** | If supported | No | No |
| **Volume** | No | Yes | No |
| **Position / Tilt** | No | No | If supported |

### If you switch to an incompatible target

Without a linked profile-set change, suppose Hue is active on a color light, then you select a speaker. Hue is deactivated, the rotary becomes unavailable, and no old hue command is redirected to the speaker. Select a compatible function, such as Volume, to enable the dial again. Returning to the light alone does not restore the previous hue mode.

Pressing an incompatible function button while a valid function is active rejects the request and retains that valid function. A locked dial stays locked. Button events are still reported to Hubitat.

### Reuse a gesture for different targets

| Same gesture | Color light selected | Speaker selected | Blind selected |
| --- | --- | --- | --- |
| **Hold button 1** | Dimmer | Volume | Position |
| **Hold button 2** | Hue | No assignment | Tilt |

Create a separate dynamic profile for each function, assigning the same hold gesture where appropriate. For global assignments, the first compatible mapped profile is chosen. If multiple matching profiles are compatible, the earliest numbered profile is selected. If a single gesture selects both a set and a function, the set is selected first.

> [!NOTE]
> **Mixed device sets** A function is available if at least one member of the set supports it. Commands go only to compatible members. A group of lights and speakers may have more than one compatible function, so use distinct gestures if you need to control them separately.

[↑ Back to contents](#contents)

## Synchronization and remembered values

Synchronization lets the dial begin from a device’s actual setting, even if that setting was changed by something else.

### Switching between targets

| Living room | Kitchen | Turn clockwise |
| --- | --- | --- |
| Current level: 75% | Current level: 30% | Kitchen increases from 30% |

Selecting the kitchen updates the displayed profile value to 30% when the reference device reports it. Merely changing targets does not send 75% to the kitchen. Each profile synchronizes its own property independently.

### With synchronization enabled

- For specialized profiles, turn on **Synchronize to a reference target**. For Universal profiles, turn on **Synchronize with the device’s current value** and select a useful attribute.
- HTDC reads the reference when selecting a target or function, follows reported changes while idle, and checks again at the beginning of a rotary adjustment when feedback is not being suppressed.
- While turning and for about 1.5 seconds after a direct command, incoming feedback may be ignored to avoid fighting the dial. Devices that report slowly can take longer to reflect changes.

### When there is more than one device

| Target type | Source of the starting value |
| --- | --- |
| **Fixed group** | Choose a reference device in the profile. Otherwise, the first selected device is normally used. |
| **Shared target set** | Choose a preferred device for each shared set in the parent app. If it does not support the active function or its reported property, HTDC uses the first compatible device that exposes the property. Automatic uses that same rule. |

The next adjusted value is applied to all compatible group members. The dial does not preserve differences or calculate an average. If the reference does not report a usable value, HTDC uses its stored value instead.

### With synchronization off

> [!NOTE]
> Each dynamic profile remembers its last value by target-set slot and device membership. Returning to the same set restores its remembered value. A new set or changed membership may start at the profile’s initial value. Fixed profiles keep their own value as well.
>
> **Automation events** A virtual device can report a value on synchronization even without a rotary turn. Pending final commands are intended to finish against the old target before an explicit set change.

[↑ Back to contents](#contents)

## Button gestures

All four buttons can select a function, choose a target, or act as Hubitat buttons for an automation.

| Gesture | When it occurs | Typical use |
| --- | --- | --- |
| **Immediate press** | As soon as the button is pressed. | Quick mode selection, but also fires at the start of longer gestures. |
| **Single push** | A short press and release, confirmed after the double-tap window. | Select a target or trigger a standard button action. |
| **Long press / hold** | When a hold is recognized. | Select a different function without changing the target. |
| **Double tap** | Two short taps within the recognition window. | Additional shortcuts. |
| **Release** | When the button is released, short or long. | End an action or report release. |

### Choose a gesture for a profile

1. Open the function profile. Select Button 1, 2, 3 or 4 under **Optional button to select this function**.
2. Choose the **Button gesture that selects this function**.
3. Select Done. The parent app lists the mappings and warns about duplicates. Open the parent and save if you make changes to its settings.

### Tune the double-tap window

Under the dial’s **dial mode and buttons** settings, choose **Double-tap recognition window (ms)**. The default is 750 ms. The supported range is 200 to 2000 ms. A short push normally waits for this window before it is confirmed. If you release the button and then turn the dial, the pending short push is committed immediately.

> [!NOTE]
> **Avoid overlapping assignments** Single push, long press and double tap are mutually exclusive for an individual gesture. Immediate press and release can still occur during a hold or double tap. Use the confirmed gestures when sharing a button between target and function selection.

[↑ Back to contents](#contents)

## Default functions and inactivity

Decide whether the dial keeps the last selected function, returns to a home function, or becomes disabled when it is not being used.

| After rotary inactivity | Result |
| --- | --- |
| **Keep current function** | Retains the currently selected mode. A default is used if no function is active, except when waiting for a compatible selection. |
| **Return to default function** | After the inactivity timeout, the dial selects the resolved default profile. The shared target is not changed. |
| **Disable rotary until a function is selected** | Starts locked when the policy is first applied. A compatible function selection unlocks it. After the timeout, rotary reports no longer adjust a profile. |

### Set the default

1. On the parent page, locate **\[dial name\], dial mode and buttons**.
2. Select the desired **After rotary inactivity** option. Where applicable, set **Inactivity timeout (seconds)**. The default is 15 seconds. The setting accepts 1 to 86,400 seconds.
3. Choose **Default profile (specific device/function)**. Pick a specific configured profile, including any duplicate profile, or select the automatic choice.
4. For automatic selection, mark the preferred profile using **Preferred default function** in that profile’s Function section. Save the parent.

The active profile set’s default takes priority over the global default. Automatic selection prefers a compatible profile marked as default, then the first compatible profile in scope. An explicitly selected default that is incompatible with the current target does not switch to an unrelated function. The dial waits for you to select a compatible one.

### The timer in daily use

| Select a function | Turn the ring | Stop turning |
| --- | --- | --- |
| Timer begins. | Each accepted rotation restarts it. | Default or lock takes effect at timeout. |

A target-only button without a profile-set change does not restart the timer or unlock the dial. A mode-selection gesture or Select Function command can unlock it, provided the profile is compatible. Physical button reports remain available in every mode.

> [!NOTE]
> **Example** For a hallway dial, choose Return to default function with 10 seconds and set Hallway Dimmer as the default. For a bedside dial, choose Disable rotary until a function is selected to avoid accidental adjustments.

[↑ Back to contents](#contents)

## Adjust rotation behavior

The defaults give a useful starting point. Tune a profile gradually so the dial feels natural for the property you are changing.

| Setting | Effect and suggested adjustment |
| --- | --- |
| **Minimum / Maximum** | Allowed range. Match the actual device. Percentage profiles use whole numbers from 0 to 100. |
| **Output increment** | Smallest published change. Use 1 for most percentages, 50 K for color temperature, or the device’s accepted increment. |
| **Value change per Hue rotation step** | Controls sensitivity. Larger values increase movement for the same turn. For example, 0.5 changes the unrounded value by half a unit per reported step. |
| **Apply additional speed-based acceleration** | Off by default. Makes quick turns adjust values farther. Default threshold is 60 steps/sec and maximum multiplier is 3. |
| **Wrap maximum back to minimum** | On by default for hue and scenes. Use it to cycle through values. Leave it off for volume, blinds and thermostats. |
| **Reverse direction** | Changes which way increases or decreases the value. |
| **Direct target command timing** | Live, rate limited sends updates during rotation. When rotation stops sends the final pending value. |
| **Minimum interval between direct commands** | Default 250 ms. Range 100 to 5000 ms. Increase if the device struggles with frequent updates. |
| **Rotation stop timeout** | Default 700 ms. Range 300 to 5000 ms. Controls how long a pause counts as stopping. |

### Tune by device

| Device | Try this first |
| --- | --- |
| **Light / speaker** | Live, rate limited. Lower sensitivity for fine control. |
| **Blind / scene** | When rotation stops. Avoid sending numerous intermediate commands. |
| **Color wheel** | Wrap on. Adjust sensitivity for a full spectrum sweep. |

*The rotation-stop timeout controls command delivery. It is separate from the parent app’s seconds-based inactivity timeout for mode changes.*

[↑ Back to contents](#contents)

## Rule Machine and Button Controller

Each discovered dial creates a raw Rotary input device. Each profile creates its own virtual device. They can be used in Hubitat rules without changing HTDC.

### Physical buttons in Button Controller

1. Open Button Controller in Hubitat. Create or edit a button controller and choose your dial’s **Rotary input** device.
2. Select a physical button number (1 to 4) and an available button action, such as pushed, held, double tapped or released.
3. Choose the actions to perform, such as turning off a light or triggering a scene. Save and test. The same gesture can also select a function in HTDC.

### Use a profile value in Rule Machine

1. Create a rule with a trigger for the virtual profile device’s relevant attribute, such as level, hue, volume or its numeric value.
2. For a generic numeric profile, use the custom value attribute. Add conditions or actions that act on its number. For example, value 1 selects Reading, value 2 selects Relax.
3. Use Virtual only output for rules that perform all control themselves. Remember that synchronization in direct profiles may also generate virtual value events.

### Select a mode from a rule

| Device and command | Use |
| --- | --- |
| **Rotary input: selectTarget** | Select a named shared set or slot number. A linked profile set may also change. |
| **Rotary input: selectFunction** | Select a unique profile name or its numeric profile ID. Use selectProfileSet to select a named set or slot number first. |
| **Profile: Select Function** | Make that specific profile the active one. No name parameter required. |
| **Profile: Set Value** | Set a value on the profile. Direct profiles send it to the configured or currently shared target, even if that profile is not the active dial mode. |

> [!NOTE]
> **Order matters in rules** Select the target first, then the desired function. A function selection does not itself send a new setting to the target. Avoid loops by not routing a profile’s value back to that same profile or selecting HTDC-generated virtual devices as direct targets.

[↑ Back to contents](#contents)

## Copyright and license

Hue Tap Dial Controller is distributed under the MIT License.

### MIT License

Copyright (c) 2026 Andrew Peck

Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.

### Project information

Hue Tap Dial Controller is an independent Hubitat integration. It is not affiliated with or endorsed by Hubitat, Inc. or Signify. Philips Hue and Hubitat names identify the products used with this integration.

Project and source code: [Hue Tap Dial Controller on GitHub](https://github.com/imdrewsf/Hue-Tap-Dial-Controller)

AI tools were used to support various stages of software development, testing and documentation.

[↑ Back to contents](#contents)

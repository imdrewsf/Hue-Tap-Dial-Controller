**HUBITAT  /  PHILIPS HUE**

# Hue Tap Dial Controller

### Installation and user guide

Version 0.3.16 beta  ·  December 2026  ·  Build 16

Copyright © 2026 Andrew Peck. Licensed under the MIT License.

Hue Tap Dial Controller is an independent Hubitat integration. It is not affiliated with or endorsed by Hubitat, Inc. or Signify.

## Contents

**Getting started**

- [Equipment and connection](#equipment-and-connection)
- [Install with Hubitat Package Manager](#install-with-hubitat-package-manager)
- [Connect the Hue Bridge](#connect-the-hue-bridge)
- [Choose your starting setup](#choose-your-starting-setup)
- [How the configuration fits together](#how-the-configuration-fits-together)

**Function profiles and examples**

- [Function profiles](#function-profiles)
- [Create and duplicate function profiles](#create-and-duplicate-function-profiles)
- [Function profile types](#function-profile-types)
- [Fixed device profile example](#fixed-device-profile-example)
- [Dynamic device profile example](#dynamic-device-profile-example)
- [Mixed fixed and dynamic device profile example](#mixed-fixed-and-dynamic-device-profile-example)
- [Dimmer (brightness)](#dimmer-brightness)
- [Example: Create a dimmer](#example-create-a-dimmer)
- [Color wheel (hue)](#color-wheel-hue)
- [Saturation](#saturation)
- [Color temperature](#color-temperature)
- [Volume](#volume)
- [Blinds / shade position](#blinds--shade-position)
- [Configure a separate blind tilt profile](#configure-a-separate-blind-tilt-profile)
- [Fan speed](#fan-speed)
- [Heating setpoint](#heating-setpoint)
- [Cooling setpoint](#cooling-setpoint)
- [Scene selection](#scene-selection)
- [Generic numeric value](#generic-numeric-value)
- [Raw relative rotation](#raw-relative-rotation)
- [Universal device control](#universal-device-control)

**Dynamic devices and button layouts**

- [Create dial-controlled device sets](#create-dial-controlled-device-sets)
- [Create button layouts](#create-button-layouts)
- [Link devices and layouts](#link-devices-and-layouts)
- [Set defaults for each layout](#set-defaults-for-each-layout)
- [Review assignments and possible overlaps](#review-assignments-and-possible-overlaps)
- [When a layout changes mid-interaction](#when-a-layout-changes-mid-interaction)
- [Example: switch controls for one device](#example-switch-controls-for-one-device)
- [Build the lighting and playback example](#build-the-lighting-and-playback-example)
- [Compatibility and context-sensitive buttons](#compatibility-and-context-sensitive-buttons)
- [Context-sensitive button interactions](#context-sensitive-button-interactions)
- [Synchronization and remembered values](#synchronization-and-remembered-values)
- [Synchronizing groups of devices](#synchronizing-groups-of-devices)

**Dial behavior and automations**

- [Button interactions](#button-interactions)
- [Default functions and inactivity](#default-functions-and-inactivity)
- [The inactivity timer in daily use](#the-inactivity-timer-in-daily-use)
- [Adjust rotation behavior](#adjust-rotation-behavior)
- [Rule Machine and Button Controller](#rule-machine-and-button-controller)
- [Rule Machine selection commands](#rule-machine-selection-commands)
- [Automation examples](#automation-examples)

**Reference**

- [Maintenance and troubleshooting](#maintenance-and-troubleshooting)
- [Copyright and license](#copyright-and-license)

## Equipment and connection

The Hue Bridge receives the physical dial’s button and rotation reports. HTDC listens for those reports and controls devices in Hubitat.

| 1. Hue Tap Dial | 2. Hue Bridge | 3. HTDC on Hubitat |
| --- | --- | --- |
| Physical buttons and rotary ring | Receives the dial reports | Selects a profile and changes a value |

| Direct control | Virtual control |
| --- | --- |
| Hubitat sends a command to the selected device. | A Hubitat virtual device supplies a value for your rules. |

### Before you begin

- A Hue Tap Dial switch already paired to a compatible Hue Bridge.
- Hubitat Package Manager (HPM) installed on your hub.
- A Hubitat Elevation hub that can reach the Hue Bridge, with the devices you intend to control available in Hubitat.

HTDC can coexist with other Hue integrations, including CoCoHue. It has its own bridge authorization. No virtual Hue bulb or additional hardware is required.

HTDC also works with Rule Machine and Button Controller automations.

[↑ Back to contents](#contents)

---

## Install with Hubitat Package Manager

Hubitat Package Manager (HPM) installs both HTDC apps and all eleven drivers together. It also manages future code updates.

### Prepare your hub

1. Open the hub’s web interface. In **Settings > Backup and Restore**, create and download a local backup.
2. Open **Hubitat Package Manager** under Apps. If HPM is not installed, follow the [official HPM installation instructions](https://hubitatpackagemanager.hubitatcommunity.com/installing.html).

### A.  Install using a custom repository

1. In HPM, choose Package Manager Settings (or Settings), then Add a Custom Repository.

2. Paste the repository address below. Save and return to the HPM main menu.

[https://raw.githubusercontent.com/imdrewsf/Hue-Tap-Dial-Controller/main/hpm/repository.json](https://raw.githubusercontent.com/imdrewsf/Hue-Tap-Dial-Controller/main/hpm/repository.json)

3. Choose Install, then Browse by Tags. Select Buttons and find Hue Tap Dial Controller. Use tags rather than keyword search.

4. Select the package and confirm the installation. All 13 components are required.

### B.  Alternatively, install directly from a URL

1. In HPM, choose Install, then From a URL.

2. Paste the package manifest address below and follow the prompts to confirm installation.

[https://raw.githubusercontent.com/imdrewsf/Hue-Tap-Dial-Controller/refs/heads/main/hpm/packageManifest.json](https://raw.githubusercontent.com/imdrewsf/Hue-Tap-Dial-Controller/refs/heads/main/hpm/packageManifest.json)

### Add the parent app

1. Go to **Apps** and choose **Add User App** (or Add App, depending on the hub version).
2. Select Hue Tap Dial Controller. Create function profiles inside the controller rather than adding Hue Tap Dial Function separately. Check the version displayed by HPM. The manifest targets hub firmware 2.3.9 or newer.

[↑ Back to contents](#contents)

---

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

### Rotary input devices

Each discovered dial has a Rotary Input device in Hubitat Devices. It reports rotation and button events even before function profiles are created. Each dial has independent configurations and selections.

[↑ Back to contents](#contents)

---

## Choose your starting setup

Open the controller and select the Tap Dial by name. A new dial opens its setup guide. Choose the starting point that resembles your intended use.

| Setup option | Suggested order |
| --- | --- |
| **Control specific devices or trigger automations** | Create fixed device or virtual profiles, assign interactions in Main, review assignments. |
| **Reuse the same functions across different devices or rooms** | Create dynamic device profiles, create dial-controlled device sets, assign both functions and device selection in Main. |
| **Change button layouts when switching devices** | Create profiles and device sets, create named layouts, link sets to layouts, assign navigation in Main, review. |
| **Advanced setup (show all configuration)** | Open the full workspace immediately. Choose any combination of profiles, sets and layouts. |

> **No restrictions**  The initial choice determines only which instructions appear. It does not configure the dial or lock you into a setup type. You can mix fixed device, dynamic device and virtual profiles at any time.

### Continue from the dial workspace

After creating an item, the workspace shows three configuration stages. Return to Setup guide or advanced setup whenever you need the guided instructions. For each dial, the Current selection table shows its selected device set, active button layout and dial function.

| Define the controls | Assign the buttons | Optional settings |
| --- | --- | --- |
| **Function profiles<br>Dial-controlled device sets** | Button layouts<br>Review button actions | Dial behavior and defaults |

Select Done in the parent controller after completing configuration. Reopen the dial’s page to change or add controls.

[↑ Back to contents](#contents)

---

## How the configuration fits together

A Tap Dial has three independent selections: the dial function, the devices controlled by dynamic device profiles, and the active layout of button actions. You do not need to create all three kinds of configuration for every setup.

| Configuration area | Defines | Example |
| --- | --- | --- |
| **Function profile** | The rotary function and its individual settings. | Bedroom dimmer, gentle speaker volume, fast kitchen dimmer. |
| **Dial-controlled device set** | The device or group used by dynamic device profiles only. | Kitchen lighting or living room speaker. |
| **Button layout** | A preset of actions for every button interaction. | Lighting, Music, Main. |

### How a selection reaches a device

| Start | Next | Result |
| --- | --- | --- |
| **Push Button 1** | Main layout selects a fixed device profile named Bedroom Dimmer | Turn the ring to adjust the bedroom lamp. |
| **Hold Button 2** | Main layout selects Living Room lighting | Dynamic device profiles now use those lights. A fixed device profile still uses its own devices. |
| **Push Button 1** | A dynamic device profile for Dimmer is selected | Turn the ring to adjust the selected lighting group. |
| **Hold Button 3** | Select Music devices and load Music layout | The same four buttons now select audio functions. |

> **Start simple**  For a dimmer with fixed devices, create one fixed device profile and one Main layout action. You can add device sets and named layouts later without rebuilding that fixed device profile.

[↑ Back to contents](#contents)

---

## Function profiles

A function profile is a distinct combination of a rotary function and its settings. Create several profiles of the same function type, for example a gentle dimmer and a faster dimmer, each with independent range, sensitivity and acceleration. Select profiles in a button layout or from an automation.

### Supported function types

| Function | Function |
| --- | --- |
| [Dimmer (brightness)](#dimmer-brightness) | [Fan speed](#fan-speed) |
| **[Saturation](#saturation)** | [Heating setpoint](#heating-setpoint) |
| **[Color wheel (hue)](#color-wheel-hue)** | [Cooling setpoint](#cooling-setpoint) |
| **[Color temperature](#color-temperature)** | [Generic numeric value](#generic-numeric-value) |
| **[Scene selection](#scene-selection)** | [Raw relative rotation](#raw-relative-rotation) |
| **[Volume](#volume)** | [Universal device control](#universal-device-control) |
| **[Blinds / shade position](#blinds--shade-position)** |  |

### Direct and virtual output

Every function profile creates a companion virtual device for dial activity and automations. A fixed or dynamic device profile also sends direct commands to compatible devices. A virtual profile leaves all device commands to your rules.

| Setting | Behavior |
| --- | --- |
| **Virtual profile** | Function output is sent to a virtual device for use by other rules or automation. |
| **Fixed or dynamic device profiles** | HTDC sends commands to the selected physical devices and also updates the virtual device. When enabled, synchronization uses a compatible device as a reference. |

[↑ Back to contents](#contents)

---

## Create and duplicate function profiles

Select a profile type before choosing its function. This keeps unrelated settings out of the profile editor and avoids selecting devices in more than one place.

1. Open the controller, select your Tap Dial, then open Function profiles under Define the controls.
2. Select Add fixed device profile, Add dynamic device profile or Add virtual profile in the appropriate section. Open the new profile in its list.
3. Enter a descriptive Profile name and choose Function type. The selected dial and profile type are shown. Choose the function’s devices or settings as appropriate.
4. Review Rotation behavior. Select Done. To assign a button, open Button layouts and select the profile as an action in Main or another layout.

### Supported functions by profile type

| Function types | Available profile types |
| --- | --- |
| **Dimmer, Color wheel, Saturation, Color temperature, Volume, Blinds / shade position, Fan speed, Heating and Cooling setpoints** | Fixed device profile, dynamic device profile or virtual profile |
| **Scene selection** | Fixed device profile or virtual profile |
| **Generic numeric value, Raw relative rotation** | Virtual profile |
| **Universal device control** | Fixed device profile or dynamic device profile |

### Copy an existing profile

1. Under Duplicate a profile, choose a configured Profile to copy and select Duplicate selected profile.
2. Open the copy, give it a distinct name, check devices and settings, turn off Pause this profile and select Done.
3. Assign the copy in Button layouts. Its settings are independent of the original.

> **A profile is not a layout**  Create a new profile to change a configured profile’s function or type. Pause profiles you are not using. Button mappings are maintained separately.

[↑ Back to contents](#contents)

---

## Function profile types

Choose the profile type when you create it. A fixed device profile always controls its assigned devices. A dynamic device profile follows the selected dial-controlled device set. A virtual profile reports a value or relative movement for automations. All three types can be mixed in a single button layout.

| Fixed device profile | Dynamic device profile |
| --- | --- |
| Always control the same assigned device or group. | Control compatible devices in the currently selected dial-controlled device set. |

### Fixed device profile example

|  | Button 1 push | Button 2 push | Button 3 push | Button 4 push |
| --- | --- | --- | --- | --- |
| **Dial function** | Dimmer | Hue | Dimmer | Blinds / Tilt |
| **Devices controlled** | Bedroom Lamp | Bedroom Lamp | Kitchen Light<br>Front Hall Lights<br>Mud Room Lights | Bedroom Blinds<br>Office Blinds |

Create four fixed device profiles with the devices shown. In Main button layout, choose Edit Single push and select the corresponding function for each button.

### Example usage

| Goal | Steps |
| --- | --- |
| **Dim the bedroom lamp** | 1. Push button 1.<br>2. Turn the dial. |
| **Change the bedroom lamp color** | 1. Push button 2.<br>2. Turn the dial. |
| **Dim the kitchen, front hall and mud room lights** | 1. Push button 3.<br>2. Turn the dial. |
| **Open or close the slats of the bedroom and office blinds** | 1. Push button 4.<br>2. Turn the dial. |

[↑ Back to contents](#contents)

---

## Dynamic device profile example

Use a short push to select a lighting function and a long press (hold) to select the device set. Release the button after the hold, then push the function button. The same four profiles can control any set.

|  | Button 1 push | Button 2 push | Button 3 push | Button 4 push |
| --- | --- | --- | --- | --- |
| **Dial function** | Dimmer | Hue | Saturation | Color temperature |

|  | Button 1 hold | Button 2 hold | Button 3 hold | Button 4 hold |
| --- | --- | --- | --- | --- |
| **Devices selected** | Bedroom Lamp<br>Bedroom Overhead | Living Room Lamps<br>Living Room Spots | Office Lamps | Kitchen Lights<br>Hallway Lights<br>Mud Room Lights |

Create four dial-controlled device sets and four dynamic device profiles for lighting. In the Main button layout, assign each hold to Select devices and each single push to its matching function.

### Example usage

| Goal | Steps |
| --- | --- |
| **Dim the bedroom lamp and overhead light** | 1. Hold button 1.<br>2. Push button 1.<br>3. Turn the dial. |
| **Change the color of the bedroom lamp and overhead light** | 1. Hold button 1.<br>2. Push button 2.<br>3. Turn the dial. |
| **Adjust the color temperature of the office lamps** | 1. Hold button 3.<br>2. Push button 4.<br>3. Turn the dial. |
| **Dim the kitchen, hallway and mud room lights** | 1. Hold button 4.<br>2. Push button 1.<br>3. Turn the dial. |

Without a linked layout change, selecting different devices retains a compatible active dynamic device profile. Fixed device profiles and virtual profiles remain available. Scene selection uses fixed scene slots or virtual output. Generic numeric and raw relative rotation use virtual profiles only. Universal device control is available as a fixed or dynamic device profile.

[↑ Back to contents](#contents)

---

## Mixed fixed and dynamic device profile example

Combine dynamic device profiles for lighting with fixed device profiles for blinds and speaker volume. Push a button to choose a function or hold it to select a lighting set.

|  | Button 1 push | Button 2 push | Button 3 push | Button 4 push |
| --- | --- | --- | --- | --- |
| **Profile type** | Dynamic device profile | Dynamic device profile | Fixed device profile | Fixed device profile |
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

The fixed device profiles always control their assigned devices, while dynamic device profiles follow the selected lighting group. To configure this example, create two dynamic device profiles for lighting and two fixed device profiles, then create the four lighting sets. Assign all eight interactions in Main. You do not need additional layouts.

[↑ Back to contents](#contents)

---

## Dimmer (brightness)

Turn the ring to dim a lamp or a group of lights. The level can also be used in Hubitat automations.

### Configure the dimmer

1. Open Function profiles for your dial. Select Add fixed device profile, Add dynamic device profile or Add virtual profile, open it, name it for the light or room, and choose Dimmer (brightness).
2. For a fixed device profile, select one or more dimmable lights under Devices to control. For a dynamic device profile, select devices separately under Dial-controlled device sets. For virtual output, use the virtual profile type.
3. Keep Start adjustments from the device’s current value enabled for direct control. For a fixed group, choose its reference light or use the default.
4. Save the profile. In Button layouts, choose an interaction and assign Function: [your profile name]. Save the parent controller.

### Default initial settings

| Setting | Starting value or recommendation |
| --- | --- |
| **Minimum / Maximum** | 0 / 100 percent |
| **Output increment** | 1 |
| **Value change per Hue rotation step** | 0.5 |
| **Wrap maximum back to minimum** | Off |
| **When to update devices** | While turning (rate limited) |

### Example: Two lights with different levels

| Starting levels | Reference device | Turn clockwise |
| --- | --- | --- |
| Lamp A: 30%<br>Lamp B: 70% | Lamp A, current level 30% | Both lights receive the new level |

The first adjustment starts from the reference light’s level. Both lights receive the same new level, rather than maintaining the difference between them. Turn counterclockwise to lower the level. Reaching zero sends an off command to the target lights.

[↑ Back to contents](#contents)

---

## Example: Create a dimmer

1. Open Hue Tap Dial Controller under Apps. Select your dial. In Function profiles, select Add fixed device profile and open the new profile.
2. Enter Profile name such as Living Room Dimmer. The selected Tap Dial and Fixed device profile are shown.
3. Set Function type to Dimmer (brightness).
4. Under Devices to control, select one or more dimmable lights. Leave Start adjustments from the device’s current value on.
5. Choose Reference device (defaults to first selected target) if you have multiple lights. Set the rotation values below.
6. Select Done. Open Button layouts, then Main button layout and Edit Single push. For Button 1, choose Function: Living Room Dimmer.
7. Return to the controller and select Done. Button 1 now selects Living Room Dimmer. Set it as the default in Dial behavior and defaults if desired.

| Rotation setting | Starting value |
| --- | --- |
| **Minimum / Maximum** | 0 / 100 |
| **Output increment** | 1 |
| **Value change per Hue rotation step** | 0.5 |
| **Wrap / Reverse / Acceleration** | Off |
| **When to update devices** | While turning (rate limited) |
| **Minimum interval / Rotation stop timeout** | 250 ms / 700 ms |

> **Virtual device**  The Living Room Dimmer device created by the profile shows the current value and has a Select Function command. It is available under Devices even when direct control is used.

[↑ Back to contents](#contents)

---

## Color wheel (hue)

Move around the color spectrum by turning the ring. Use this profile for color selection rather than brightness or the intensity of the color.

### Configure the color wheel

1. Create a fixed device, dynamic device or virtual profile with Color wheel (hue) as its function type. Name it, for example Living Room Hue.
2. For a fixed device profile, choose the color lights. For a dynamic device profile, choose compatible devices in a dial-controlled device set. Virtual profiles provide a hue value for rules.
3. Set saturation with every hue change is available for direct control. Leave it off to change hue without explicitly changing saturation. Turn it on only to send a chosen saturation from 1 to 100%. The device must support the combined color command.
4. Enable Start adjustments from the device’s current value for direct control. Save and assign the profile in Button layouts.

### Default initial settings

| Setting | Starting value or recommendation |
| --- | --- |
| **Minimum / Maximum** | 0 / 100, Hubitat hue scale |
| **Output increment** | 1 |
| **Value change per Hue rotation step** | 0.5 |
| **Wrap maximum back to minimum** | On |
| **When to update devices** | While turning (rate limited) |

### A continuous color wheel

| Hue near 0 | Hue near 33 | Hue near 67 | Hue near 100 |
| --- | --- | --- | --- |
| Red | Green | Blue | Returns to red |

Color names are approximate. Hubitat uses 0 to 100 around the color wheel rather than degrees. Actual shades depend on the light.

> **Independent color controls**  Create a separate Saturation profile to adjust color intensity. A hue-only command does not explicitly set brightness or saturation, although a light’s own driver may change its color mode.

[↑ Back to contents](#contents)

---

## Saturation

Adjust the richness of a color from nearly white to vivid, without explicitly changing the selected hue.

### Configure saturation

1. Create a fixed device, dynamic device or virtual profile and choose Saturation as its function type.
2. For a fixed device profile, choose compatible color lights. For a dynamic device profile, create or select the dial-controlled device set. Use a virtual profile if a rule sends the commands.
3. Enable Start adjustments from the device’s current value for direct control if the dial should begin at the light’s current saturation.
4. Save, then assign a different button interaction from the hue profile in Button layouts.

### Default initial settings

| Setting | Starting value or recommendation |
| --- | --- |
| **Minimum / Maximum** | 0 / 100 percent |
| **Output increment** | 1 |
| **Value change per Hue rotation step** | 0.5 |
| **Wrap maximum back to minimum** | Off |
| **When to update devices** | While turning (rate limited) |

### Color intensity

| 0% | 50% | 100% |
| --- | --- | --- |
| No color saturation | Moderately saturated | Fully saturated |

Saturation is not the same as brightness. A dim light can still have a vivid color, and a bright light can have a pale color.

> **Use with the color wheel**  To adjust hue and saturation independently, leave Set saturation with every hue change off in the hue profile. If it is on, later turns of the hue profile will send its chosen saturation again.

[↑ Back to contents](#contents)

---

## Color temperature

Adjust the appearance of white light from warm to cool. The dial changes the white color temperature in Kelvin (K).

### Configure white light

1. Add a fixed device, dynamic device or virtual profile and choose Color temperature.
2. For a fixed device profile, select compatible tunable-white or color lights. For a dynamic device profile, use a dial-controlled device set containing those lights.
3. Enable synchronization so the next adjustment starts from the device’s current color temperature.
4. Set minimum and maximum to match the range supported by your lights. Save, then assign the profile in Button layouts.

### Default initial settings

| Setting | Starting value or recommendation |
| --- | --- |
| **Minimum / Maximum** | 2200 / 6500 K |
| **Output increment** | 50 K |
| **Value change per Hue rotation step** | 20 K |
| **Wrap maximum back to minimum** | Off |
| **When to update devices** | While turning (rate limited) |

### White light examples

| 2200 K | 3500 K | 6500 K |
| --- | --- | --- |
| Very warm white | Neutral to warm white | Cool daylight white |

These are approximate appearances. Some lights support a narrower range than the defaults.

> **Color mode**  A color-capable light may switch to white mode when it receives a color-temperature command. Its driver determines the exact behavior. Use the hue profile to select a color again.

[↑ Back to contents](#contents)

---

## Volume

Adjust a speaker or another Hubitat audio device without using a lighting dimmer.

### Configure audio volume

1. Create a fixed device, dynamic device or virtual profile and select Volume.
2. For a fixed device profile, choose your speaker or audio device in Devices to control. For a dynamic device profile, use dial-controlled device sets to switch speakers.
3. Enable synchronization so the dial begins at the reported volume. When a fixed device profile controls multiple speakers, choose a reference device if desired.
4. Set an appropriate maximum volume and save. Assign a button interaction in Button layouts.

### Default initial settings

| Setting | Starting value or recommendation |
| --- | --- |
| **Minimum / Maximum** | 0 / 100 percent, or a lower maximum |
| **Output increment** | 1 |
| **Value change per Hue rotation step** | 0.5 |
| **Wrap maximum back to minimum** | Off |
| **When to update devices** | While turning (rate limited) |

If a speaker does not report its actual volume, or synchronization is turned off, the profile uses its remembered value. Set the rotation sensitivity low enough to make small adjustments comfortably.

### Volume in automations

Use a virtual profile if a rule sends the audio commands. The HTDC Volume virtual device also offers volume up/down and mute/unmute commands. Mute sets the profile value to zero, and unmute restores its last nonzero level or fallback.

> **Different device types**  If the volume profile follows a dial-controlled device set, it is available only when a compatible audio device is in the selected set.

[↑ Back to contents](#contents)

---

## Blinds / shade position

Control the height of a shade or the angle of a blind’s slats. One profile adjusts one property, so create separate profiles if the blind supports both.

### Choose the property

| Property to control | Movement | Required physical command |
| --- | --- | --- |
| **Position (raise/lower)** | Raise or lower the blind. | Set Position |
| **Tilt (slat angle)** | Change the slat angle. | Set Tilt Level or Set Tilt |

### Configure a position profile

1. Create a fixed or dynamic device profile. Choose Blinds / shade position and give it a descriptive name.
2. Under Property to control, select Position (raise/lower). For a fixed device profile, select the blind under Devices to control. For a dynamic device profile, use a dial-controlled device set.
3. Keep synchronization enabled if the device reports its position. Save the profile and assign a button interaction in Button layouts.

### Configure a separate blind tilt profile

1. Create another fixed or dynamic device profile for Blinds / shade position. Choose Tilt (slat angle).
2. For a fixed device profile, choose **Window Blind (standard)** or **Window Shade (custom tilt drivers)** under Target device capability to find the device.
3. Save the distinctly named profile and assign its own interaction in Button layouts. The selected property and supported commands determine which movement is controlled.

### Default initial settings

| Setting | Starting value or recommendation |
| --- | --- |
| **Minimum / Maximum** | 0 / 100 percent for either property |
| **Output increment / sensitivity** | 1 / 0.5 |
| **When to update devices** | When rotation stops |

> **Tilt display**  The virtual shade reports the adjusted property as position, even in Tilt mode. A missing tilt or position report prevents synchronization but may still allow direct control. Universal device control can be used when the driver exposes another suitable command.

The virtual Stop Position Change command attempts to stop direct position movement if supported. It does not stop tilt.

[↑ Back to contents](#contents)

---

## Fan speed

Step through the speed choices of a compatible fan rather than percentage values.

### Configure fan speeds

1. Add a fixed device, dynamic device or virtual profile and choose Fan speed. For a fixed device profile select the fan. For a dynamic device profile use a dial-controlled device set.
2. Under **Supported speeds (fixed order)**, select only the speeds the fan accepts. Available choices are off, low, medium-low, medium, medium-high, high and auto.
3. Enable synchronization so the dial starts from the fan’s reported speed when that speed is in the selected list.
4. Save and assign the profile in Button layouts. Use a virtual profile if a rule should act on the selected speed.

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
| **When to update devices** | While turning (rate limited) |

> **Virtual fan**  The virtual fan device reports the selected speed and its numeric position. Enable wrapping only if you want the final choice to cycle back to the first.

[↑ Back to contents](#contents)

---

## Heating setpoint

Adjust the desired heating temperature of a compatible thermostat. The dial changes the heating setpoint, not the thermostat’s operating mode.

### Configure the heating control

1. Create a fixed device, dynamic device or virtual profile and choose Heating setpoint.
2. For a fixed device profile, choose a thermostat that supports the heating setpoint. For a dynamic device profile, use a dial-controlled device set containing a compatible thermostat.
3. Keep synchronization enabled to start at the thermostat’s reported heating setpoint.
4. Set appropriate temperature bounds, save and assign the profile in Button layouts.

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
| **When to update devices** | While turning (rate limited) |

[↑ Back to contents](#contents)

---

## Cooling setpoint

Adjust the desired cooling temperature independently of the heating setpoint.

### Configure the cooling control

1. Create a fixed device, dynamic device or virtual profile for Cooling setpoint with a distinct name, such as Living Room Cooling.
2. For a fixed device profile, choose a thermostat that accepts a cooling setpoint. For a dynamic device profile, use a device set containing a compatible thermostat.
3. Enable synchronization so the dial starts at the reported cooling setpoint instead of the previous value of another function.
4. Set temperature bounds appropriate for your equipment. Save and assign the profile in Button layouts.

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
| **When to update devices** | While turning (rate limited) |

[↑ Back to contents](#contents)

---

## Scene selection

Use the rotary ring to choose a scene or another preset represented by a numbered slot.

### Configure scene slots

1. Create a fixed device or virtual profile and choose Scene selection. Enter Number of scene slots (1–20).
2. For a fixed device profile, assign a switch-like Hubitat scene activator to each slot. Rotation sends an on command to the selected slot’s switch.
3. Use **When rotation stops** to avoid activating every intermediate scene during a turn. Leave wrapping enabled if you want the list to cycle.
4. Save and assign the profile in Button layouts.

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
| **When to update devices** | When rotation stops |

> **Use a rule instead**  With Virtual profile selected, a Rule Machine rule can watch the numeric value and activate the corresponding scene or other preset. Scene slots stay fixed and do not follow dial-controlled device sets.

[↑ Back to contents](#contents)

---

## Generic numeric value

Produce a number that can represent a preset, a custom setting or a value consumed by a Hubitat automation. The profile remembers its own value and does not follow a device set. Raw relative rotation reports individual movements instead.

### Configure a numeric profile

1. Create a virtual profile and choose Generic numeric value.
2. In Rotation behavior, set the minimum, maximum and increment to match your intended use. For preset selection, a range of 0 to 10 with an increment of 1 gives eleven choices.
3. Choose a sensitivity and decide whether the value should wrap. Save and assign the profile in Button layouts.
4. In Rule Machine or another app, select the profile’s HTDC Numeric virtual device and use its value attribute.

### Default initial settings

| Setting | Starting value or recommendation |
| --- | --- |
| **Minimum / Maximum** | 0 / 100 by default |
| **Output increment** | 1 |
| **Value change per Hue rotation step** | 0.5 |
| **Wrap maximum back to minimum** | Off |
| **Output** | Virtual profile |

### Example: select three presets

| Numeric value | Rule action |
| --- | --- |
| **0** | Select preset A |
| **1** | Select preset B |
| **2** | Select preset C |

For this example, set the range to 0 through 2, use increment 1 and choose a suitable sensitivity. A rule can react to a change in the value and run the matching action.

[↑ Back to contents](#contents)

---

## Raw relative rotation

Report signed movement from each rotation report instead of keeping a dial position or setting a target value.

### Configure raw rotation

1. Create a virtual profile and select Raw relative rotation.
2. Leave **Reverse signed movement** off for the usual direction, or turn it on if you want the signs reversed.
3. Save and assign an interaction in Button layouts.
4. In Rule Machine or another automation app, select the profile’s HTDC Numeric virtual device and use its value events.

### Reading rotation events

| Example report | Virtual value | Interpretation |
| --- | --- | --- |
| **Clockwise, 5 steps** | 5 | Move in the positive direction |
| **Counterclockwise, 3 steps** | -3 | Move in the negative direction |
| **Clockwise, 5 steps again** | 5 | Another separate movement event |

The value represents the signed movement in a single Hue rotation report. Consecutive reports produce events even when their values are identical. The sizes shown above are illustrative.

> **No absolute position**  Raw relative rotation uses a virtual profile only and has no device set selector, range or sensitivity settings. It differs from Generic numeric value, which maintains a bounded current value.

[↑ Back to contents](#contents)

---

## Universal device control

Universal mode lets you select a device first and then choose a property or command that the device exposes.

1. Create a fixed or dynamic device profile and choose Universal device control.
2. For a fixed device profile, choose Device to control. For a dynamic device profile, choose Example device (choose a compatible command) to discover its available commands.
3. Open **Property to control / device command**. Select a listed numeric command or a command that has a defined list of choices. For example, a custom blind driver might expose Set Tilt Level.
4. Leave **Synchronize with the device’s current value** on when possible. Set **Synchronization attribute** to Automatic, or explicitly choose the reported value that matches the command. If no suitable value is reported, select No synchronization attribute.
5. For numeric commands, set the minimum, maximum, increment and sensitivity in the device’s own units. For listed choices, the dial moves through their displayed order. Select Done to save the profile.

| Example | Command selection | Expected value |
| --- | --- | --- |
| **Speaker** | setVolume | 0 to 100 (if that driver uses percent) |
| **Custom shade tilt** | setTiltLevel or setTilt | 0 to 100 if supported |
| **Thermostat fan mode** | setThermostatFanMode | Ordered choices, if advertised |

### Finding the right command

The device’s Hubitat page lists available commands and current states. Universal mode offers commands with a supported single-value input. Some drivers provide incomplete command descriptions.

> **Advanced option**  Show custom setters with missing parameter metadata is intended for commands known to accept a single numeric value. Do not guess a command’s range.

With a dynamic device profile the example device is not automatically controlled. Other targets must expose a matching command and value type. For choice lists, the choices must also match in the same order. Unverified commands are restricted to the verified example device.

[↑ Back to contents](#contents)

---

## Create dial-controlled device sets

Each dial-controlled device set is a saved selection of one or more Hubitat devices. Selecting a set changes where all compatible dynamic device profiles send commands. It never changes the devices assigned to a fixed device profile.

### Configure device sets in the parent app

1. Open Hue Tap Dial Controller, select your dial, and open Dial-controlled device sets under Define the controls.
2. Select Add device set. Open the new set. Create as many as required, up to 16.
3. Enter Device set name and choose one or more devices under Devices controlled by dynamic device profiles.
4. Choose Synchronization reference if desired. Automatic (first compatible device) uses a suitable member for each selected function.
5. Under When this device set is selected, load, choose Keep current button layout unless you want selection to switch the button actions.
6. In Button layouts, assign Select devices: [set name] to a button interaction. Repeat for each set. Choose Default device set in Dial behavior and defaults if desired.
7. Return to the parent and select Done. The Current selection panel displays the active device set.

| Set name | Devices | Example Main layout action |
| --- | --- | --- |
| **Living Room** | Living Room color lights | Button 1 push: Select devices |
| **Kitchen** | Kitchen color lights | Button 2 push: Select devices |
| **Speaker** | Living Room speaker | Button 3 push: Select devices |
| **Blinds** | Living Room blind | Button 4 push: Select devices |

### Link dynamic device profiles to device selection

Create a dynamic device profile for a compatible function. Enable Start adjustments from the device’s current value to use the selected set’s reference. Fixed device profiles need no changes.

> **Selection is per dial**  Different Tap Dials can have independent selected device sets, active functions, and default settings, even when they use the same Hue Bridge.

[↑ Back to contents](#contents)

---

## Create button layouts

A button layout is a preset of button actions. Every dial has a Main button layout. Additional layouts are optional and can reuse or replace individual Main actions.

### Configure the Main layout

1. Create the required function profiles and any dial-controlled device sets before assigning actions.
2. Open Button layouts and select Main button layout. The matrix shows four buttons and five interactions.
3. Choose Edit Single push, Edit Long press / hold, Edit Double tap, Edit Immediate press or Edit Release.
4. Review the existing assignment for each button. Choose its new action from the Action selector. This replaces the assignment in the current layout.
5. Return to the matrix. Repeat for each interaction and select Done in the parent controller.
6. To add more layouts, open Button layouts and select Add button layout. Open the new layout and enter Button layout name.

### Available actions

| Action | Result |
| --- | --- |
| **Function: profile name** | Select the named profile. Its own settings determine what turning the dial does. |
| **Function: first compatible from a list** | Choose candidate profiles. The first compatible profile in profile ID order is selected. |
| **Select devices: set name** | Select the device set, optionally loading its linked layout. |
| **Load layout: layout name** | Load a layout, optionally selecting its assigned device set. |
| **Use Main layout action** | In a named layout, reuse the action from Main. |
| **No action** | Leave the selection unchanged. Button events still reach Hubitat. |

A layout is not a set of profiles that must be assigned to every device. Reuse it with any compatible set of devices. All layouts use the function profiles created for that dial.

New named layouts begin by using Main actions. Change any individual cell, or choose No action to block inheritance. Main is not an additional action that runs before or after a named layout.

[↑ Back to contents](#contents)

---

## Link devices and layouts

Choose whether selecting a device set also changes the button layout. You may also choose whether loading a layout directly selects a device set. Neither link is required.

### Device selection loads a layout

1. Create Lighting and Playback button layouts.
2. Open Dial-controlled device sets. Edit the set for the lights. In When this device set is selected, load, choose Lighting.
3. Edit the speaker’s device set and choose Playback. In Main, assign a hold interaction to each Select devices action.

| Button action | Device set | Linked layout |
| --- | --- | --- |
| **Button 1 hold** | Living Room lights | Lighting |
| **Button 2 hold** | Music player | Playback |

### Layout selection changes devices

1. Open a named layout. Under Optional: select devices when loading this layout, choose a set in When loaded directly, select.
2. Assign a button action Load layout: [name], or use the Rotary Input selectProfileSet command in Rule Machine.
3. Choose Keep current device set if a layout should only change the button actions, such as switching from Playback to Audio Adjustment.

| Selection | Result |
| --- | --- |
| **Select Kitchen (linked to Lighting)** | Kitchen is selected and Lighting loads, even if Lighting has its own direct-load device set. |
| **Load Playback directly (selects Music player)** | Playback stays selected, even if the Music player set links to another layout. |
| **Load Audio Adjustment (keep current devices)** | Only button actions change. The player stays selected. |

> **Links do not loop**  The explicitly selected set or layout takes priority. Loading a new layout does not run the same button interaction again.

[↑ Back to contents](#contents)

---

## Set defaults for each layout

Each named layout can determine which dial function is active when the layout loads. It can keep a compatible mapped function, select a default or wait for a function selection.

| When this layout becomes active | Result |
| --- | --- |
| **Keep current mapped function if compatible, otherwise select default** | Retains a compatible mapped function, otherwise chooses the layout’s resolved default. |
| **Select default function** | Selects the resolved default when a different layout becomes active. |
| **Disable rotation until a function is selected** | Waits for an explicit compatible function selection before adjusting devices. |

### Select the default

1. Open the named layout and find Function after loading this layout.
2. Choose When this layout becomes active. For the first two options, choose Default function.
3. Choose one of the mapped profiles, Automatic (preferred or first compatible mapped profile), or None (wait for function selection).

A named layout’s default takes priority over the Main default. If no compatible default is available, the dial waits for a function. A layout change does not clear an inactivity lock. Selecting the already-active layout does not reset its function.

> **Navigation that follows you**  Assign your usual navigation actions in Main, then keep Use Main layout action in additional layouts for those interactions. Override the other cells independently. Leave an explicit way to return to Main.

[↑ Back to contents](#contents)

---

## Review assignments and possible overlaps

The editor shows the action already associated with a button before you choose a replacement. It distinguishes active assignments, inherited actions and alternatives in other layouts.

| Editor indication | Meaning |
| --- | --- |
| **Assigned in this layout** | A new action replaces the existing assignment in this layout. |
| **Inherited from Main** | The Main action is reused. Changing Main affects this cell unless you override it here. |
| **No action** | No HTDC selection occurs for this interaction, even if Main assigns something. |
| **Also assigned in other layouts (not conflicts)** | Other layouts can have different actions for the same interaction. Only the starting layout handles a recognized event. |
| **Loads another layout** | Shows the destination and its next mapping. It is not processed again for the same interaction. |
| **Possible timing overlap** | Separate events from one physical press, hold or double tap could run more than one action. |

### Preview without changing the dial

1. From the dial workspace, open Review button actions.
2. Choose Current button layout or a named layout. Inspect its matrix and any button timing notices.
3. Select Edit [layout name] to make changes.

The review only predicts configured HTDC actions in usual button-event sequences. It cannot predict every bridge report, device compatibility or actions in Rule Machine and Button Controller.

[↑ Back to contents](#contents)

---

## When a layout changes mid-interaction

Different layouts are not conflicts by themselves. An immediate press or release can overlap the recognized single push, hold or double tap.

### Normal layout-dependent assignment

| Interaction | Lighting | Playback |
| --- | --- | --- |
| **Button 1 push** | Dimmer | Volume |
| **Button 2 hold** | Select Music player | Select Music player |

| Starting layout | Recognized action | Next action |
| --- | --- | --- |
| **Lighting** | Button 2 hold selects Music player, loads Playback | Button 1 push selects Volume |

The Button 2 hold does not run a second time in Playback. Lighting’s Button 1 Dimmer and Playback’s Button 1 Volume are alternatives, not conflicting assignments.

### Possible overlap across a transition

| Event | Layout at that point | Assigned action |
| --- | --- | --- |
| **Immediate press, Button 1** | Lighting | Load Playback |
| **Release, Button 1** | Playback | Select Volume |
| **Confirmed single push, Button 1** | Playback | Another action, if assigned |

These events may come from the same physical interaction. The review follows the layout change after the immediate press and identifies the later actions as possible overlap. It does not mark different layout mappings as conflicts automatically.

> **Avoid unintended double actions**  Use confirmed single push, long press / hold or double tap for normal selections. Reserve immediate press and release for deliberate uses. An existing action can always be replaced with No action.

[↑ Back to contents](#contents)

---

## Example: switch controls for one device

Select a music player and load Playback with a hold, then switch to Audio Adjustment with a double tap. The selected player does not change.

### Assign navigation in Main

| Button interaction | Selection |
| --- | --- |
| **Hold button 1** | Select lights device set (loads Lighting) |
| **Hold button 2** | Select Music player set (loads Playback) |
| **Double tap button 1** | Load Playback layout (keep devices) |
| **Double tap button 2** | Load Audio Adjustment layout (keep devices) |

### Assign single pushes in each layout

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

[↑ Back to contents](#contents)

---

## Build the lighting and playback example

This walkthrough creates the example on the preceding page. Begin with a dial and physical lighting and audio devices already available in Hubitat.

Audio functions depend on the player’s driver. Use Universal device control for compatible single-value commands, or Raw relative rotation with a rule that sends next or previous track commands. Virtual profiles do not depend on target compatibility. Configure rules to act only on the intended profile and target.

1. In Function profiles, create dynamic device profiles for Dimmer, Color wheel, Saturation, Color temperature and Volume. Create additional universal or virtual profiles for Tuning, Seek, Track skip, Bass, Treble and Balance where your driver or rules support them.
2. In Dial-controlled device sets, create Lights and Music player. Choose their devices and synchronization references if desired.
3. In Button layouts, create Lighting, Playback and Audio Adjustment. Give each layout a name. Map its single pushes to the functions listed in the example.
4. Edit Lights and choose Lighting under When this device set is selected, load. Edit Music player and choose Playback.
5. In each named layout, leave When loaded directly, select at Keep current device set for layout-only changes. If you want Playback to always select the player when directly loaded, select Music player instead.
6. In Main, assign Button 1 hold to Select devices: Lights and Button 2 hold to Select devices: Music player. Assign Button 1 double tap to Load layout: Playback and Button 2 double tap to Load layout: Audio Adjustment.
7. In all three named layouts, retain Use Main layout action for navigation. Add Button 4 double tap to Load layout: Main button layout in Main and retain it in the other layouts.
8. In each named layout, choose its default and activation behavior. Save the parent controller.

> **Try a second room**  Create another lighting device set and link it to Lighting. Assign a free Main interaction to select that set. All four lighting functions now work with either room, without duplicating the Lighting layout.

[↑ Back to contents](#contents)

---

## Compatibility and context-sensitive buttons

HTDC checks whether the current target advertises the command required by a dynamic device profile before activating it. The device’s name or category does not determine compatibility.

| Dynamic device profile | Color light | Speaker | Blind |
| --- | --- | --- | --- |
| **Dimmer** | Yes | No | No |
| **Hue / Saturation** | Yes | No | No |
| **Color temperature** | If supported | No | No |
| **Volume** | No | Yes | No |
| **Position / Tilt** | No | No | If supported |

### If you switch to an incompatible target

Without a linked layout change, suppose Hue is active on a color light, then you select a speaker. Hue is deactivated, the rotary becomes unavailable, and no old hue command is redirected to the speaker. Select a compatible function, such as Volume, to enable the dial again. Returning to the light alone does not restore the previous hue mode.

Pressing an incompatible function button while a valid function is active rejects the request and retains that valid function. A locked dial stays locked. Button events are still reported to Hubitat.

### Context-sensitive button interactions

| Same interaction | Color light selected | Speaker selected | Blind selected |
| --- | --- | --- | --- |
| **Hold button 1** | Dimmer | Volume | Position |
| **Hold button 2** | Hue | No assignment | Tilt |

Create a dynamic device profile for each function. In the same layout cell, choose Function: first compatible from a list and select the possible profiles. HTDC picks the compatible profile with the lowest profile ID. If a set contains more than one compatible device type, use separate interactions when you need to choose each function independently.

> **Mixed device sets**  A function is available if at least one member of the set supports it. Commands go only to compatible members. A group of lights and speakers may have more than one compatible function, so use distinct interactions if you need to control them separately.

[↑ Back to contents](#contents)

---

## Synchronization and remembered values

Synchronization lets the dial begin from a device’s actual setting, even if that setting was changed by something else.

### Switching between targets

| Living room | Kitchen | Turn clockwise |
| --- | --- | --- |
| Current level: 75% | Current level: 30% | Kitchen increases from 30% |

Selecting the kitchen updates the displayed profile value to 30% when the reference device reports it. Merely changing targets does not send 75% to the kitchen. Each profile synchronizes its own property independently.

### With synchronization enabled

- For specialized direct profiles, turn on Start adjustments from the device’s current value. For Universal profiles, turn on Synchronize with the device’s current value and choose a useful attribute.
- HTDC reads the reference when selecting a target or function, follows reported changes while idle, and checks again at the beginning of a rotary adjustment when feedback is not being suppressed.
- While turning and for about 1.5 seconds after a direct command, incoming feedback may be ignored to avoid fighting the dial. Devices that report slowly can take longer to reflect changes.

### Synchronizing groups of devices

| Target type | Source of the starting value |
| --- | --- |
| **Fixed device profile** | Choose a reference device in the profile. Otherwise, the first selected device is normally used. |
| **Dial-controlled device set** | Choose a preferred reference in the device set. If it cannot report the active function’s property, HTDC uses the first compatible device that reports it. Automatic does the same without a preferred reference. |

The next adjusted value is applied to all compatible group members. The dial does not preserve differences or calculate an average. If the reference does not report a usable value, HTDC uses its stored value instead.

### With synchronization off

> Each dynamic device profile remembers its last value by target-set slot and device membership. Returning to the same set restores its remembered value. A new set or changed membership may start at the profile’s initial value. Fixed device profiles keep their own value as well.
> **Automation events**  A virtual device can report a value on synchronization even without a rotary turn. Pending final commands are intended to finish against the old target before an explicit set change.

[↑ Back to contents](#contents)

---

## Button interactions

All four buttons can select a function, choose a dial-controlled device set, load a layout or act as Hubitat buttons for an automation.

| Interaction | When it occurs | Typical use |
| --- | --- | --- |
| **Immediate press** | As soon as the button is pressed, including a hold or double tap. | Immediate action, but can overlap other interactions. |
| **Single push** | A short press and release, confirmed after the double-tap window. | Select a target or trigger a standard button action. |
| **Long press / hold** | When a hold is recognized. | Select a different function without changing the target. |
| **Double tap** | Two short taps within the recognition window. | Additional shortcuts. |
| **Release** | When the button is released, short or long. | End an action or report release. |

### Assign an interaction to a function

1. Open Button layouts and select Main or a named layout.
2. Select Edit Single push, Edit Long press / hold, Edit Double tap, Edit Immediate press or Edit Release, then choose the function for the desired button.
3. Return to the matrix, check the assignment review and select Done in the parent controller.

### Tune the double-tap window

Under Dial behavior and defaults, choose Double-tap recognition window (ms). The default is 750 ms and the range is 200 to 2000 ms. A short push normally waits for the window before confirmation. If you release the button and turn the dial, the pending short push is committed immediately.

> **Avoid overlapping assignments**  Single push, long press and double tap are mutually exclusive for an individual physical interaction. Immediate press and release can still occur during a hold or double tap. Use the confirmed interactions when sharing a button between target and function selection.

[↑ Back to contents](#contents)

---

## Default functions and inactivity

Decide whether the dial keeps the last selected function, returns to a home function, or becomes disabled when it is not being used.

| After rotary inactivity | Result |
| --- | --- |
| **Keep current function** | Retains the currently selected mode. A default is used if no function is active, except when waiting for a compatible selection. |
| **Return to default function** | After the inactivity timeout, the dial selects the resolved default profile. The selected device set and layout do not change. |
| **Disable rotary until a function is selected** | Starts locked when the policy is first applied. A compatible function selection unlocks it. After the timeout, rotary reports no longer adjust a profile. |

### Set the default

1. On your dial’s page, open Dial behavior and defaults.
2. Select the desired **After rotary inactivity** option. Where applicable, set **Inactivity timeout (seconds)**. The default is 15 seconds. The setting accepts 1 to 86,400 seconds.
3. Choose Default function in the Main layout when shown. Select the specific profile or automatic selection. Choose Default device set and Starting button layout, if needed.
4. For automatic selection, turn on Prefer this profile when automatic function selection is used in the profile. Named layouts have their own defaults. Save the parent.

The active named layout’s default takes priority over the Main default. Automatic selection prefers a compatible profile marked as preferred, then the first compatible enabled profile in scope. An explicitly selected incompatible default does not switch to an unrelated function. The dial waits for a compatible selection.

### The inactivity timer in daily use

| Select a function | Turn the ring | Stop turning |
| --- | --- | --- |
| Timer begins. | Each accepted rotation restarts it. | Default or lock takes effect at timeout. |

Selecting devices alone without a layout change does not restart the timer or unlock the dial. Changing a layout alone does not clear an inactivity lock. Explicitly select a compatible function to unlock the dial. Physical button reports remain available in every mode.

> **Example**  For a hallway dial, choose Return to default function with 10 seconds and set Hallway Dimmer as the default. For a bedside dial, choose Disable rotary until a function is selected to avoid accidental adjustments.

[↑ Back to contents](#contents)

---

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
| **When to update devices** | While turning (rate limited) sends updates during rotation. When rotation stops sends the final pending value. |
| **Minimum interval between direct commands** | Default 250 ms. Range 100 to 5000 ms. Increase if the device struggles with frequent updates. |
| **Rotation stop timeout** | Default 700 ms. Range 300 to 5000 ms. Controls how long a pause counts as stopping. |

### Tune by device

| Device | Recommended settings |
| --- | --- |
| **Light / speaker** | While turning (rate limited). Lower sensitivity for fine control. |
| **Blind / scene** | When rotation stops. Avoid sending numerous intermediate commands. |
| **Color wheel** | Wrap on. Adjust sensitivity for a full spectrum sweep. |

The rotation-stop timeout controls command delivery. It is separate from the parent app’s seconds-based inactivity timeout for mode changes.

[↑ Back to contents](#contents)

---

## Rule Machine and Button Controller

Each discovered dial creates a raw Rotary input device. Each profile creates its own virtual device. They can be used in Hubitat rules without changing HTDC.

### Physical buttons in Button Controller

1. Open Button Controller in Hubitat. Create or edit a button controller and choose your dial’s **Rotary input** device.
2. Select a physical button number (1 to 4) and an available button action, such as pushed, held, double tapped or released.
3. Choose actions to perform, such as turning off a light or triggering a scene. Save the rule. The same interaction can also select a function in HTDC. Choose No action in the layout if only Hubitat should respond.

### Use a profile value in Rule Machine

1. Create a rule with a trigger for the virtual profile device’s relevant attribute, such as level, hue, volume or its numeric value.
2. For a generic numeric profile, use the custom value attribute. Add conditions or actions that act on its number. For example, value 1 selects Reading, value 2 selects Relax.
3. Use a virtual profile for rules that perform all device control themselves. Synchronization in direct profiles can also generate virtual value events.

### Rule Machine selection commands

| Device and command | Use |
| --- | --- |
| **Rotary input: selectTarget** | Select a named dial-controlled device set or ID. Its linked button layout may also load. |
| **Rotary input: selectProfileSet** | Load a named button layout or its ID. It may select its assigned device set when loaded directly. |
| **Rotary input: selectFunction** | Select a unique profile name or numeric profile ID. Select the desired devices and layout first when needed. |
| **Profile: Select Function** | Make that specific profile the active one. No name parameter required. |
| **Profile: Set Value** | Set a value on the profile. Direct profiles send it to the configured or currently selected dynamic devices, even if that profile is not the active dial mode. |

> **Order matters in rules**  Select the device set or layout first, then the desired function. A function selection does not itself send a new setting to the target. Avoid loops by not routing a profile’s value back to that same profile or selecting HTDC-generated virtual devices as direct targets.

[↑ Back to contents](#contents)

---

## Automation examples

Use the Rotary Input device to receive physical button events and change selections. Use companion profile devices to trigger rules from the dial’s values.

### Select an audio layout when the television turns on

1. Create Playback and its volume profile. In Playback, select the music device set under When loaded directly, select, if you want the layout to select that player.
2. In Rule Machine, create a rule triggered by the television turning on. Add a custom action on the Rotary Input device that calls selectProfileSet with Playback.
3. Add an action to call selectFunction with the unique name of the volume profile. When the television turns off, use a separate rule to load Main and select the intended lighting profile.

### Skip tracks by turning the dial

1. Create a virtual Raw relative rotation profile named Track skip and assign it to its intended Playback interaction.
2. In Rule Machine, use the profile’s value event as a trigger. If value is positive, call the player’s next-track command. If negative, call its previous-track command. Choose sensible command frequency limits for your player.
3. Save the rule. The Track skip profile produces movement events while selected, even when successive reported values match.

### Keep physical button actions independent

Assign Button 4 double tap to No action in a layout if you want Button Controller to handle it exclusively. Use that button action in Button Controller to turn off room lights. HTDC does not suppress physical events just because an interaction has an assigned action.

> **Rule Machine commands and attributes**  selectTarget selects devices, selectProfileSet selects a button layout, and selectFunction selects a profile. activeTarget, activeProfileSet, activeFunction and dialMode report the current selections. In automations, Main can also be identified by the ID `__global__`.

[↑ Back to contents](#contents)

---

## Maintenance and troubleshooting

Hubitat Package Manager manages installation, future updates and removal. HPM Repair can restore a missing component.

| Symptom | Check |
| --- | --- |
| **Dial not discovered** | Pair in Hue, verify bridge address, authorize and discover. |
| **Dial turns but devices do not respond** | Check selected function, current device set, compatibility, inactivity lock and layout wait state. |
| **Starts from an unexpected value** | Review reference selection, reported attribute, synchronization and limits. |
| **Button appears to do two things** | Review possible timing overlaps and other Hubitat automations. |
| **Cannot leave a named layout** | Assign Load layout: Main button layout or inherit a Main navigation action. |
| **HPM cannot find package** | Browse by Tags > Buttons or use the direct manifest URL from installation. Check the version is published. |

To uninstall HTDC, remove or revise dependent rules, remove the HTDC app instances, then use HPM Uninstall.

[↑ Back to contents](#contents)

---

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

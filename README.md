# Hue Tap Dial Controller (HTDC)

<!-- SPDX-License-Identifier: MIT -->

**v0.3.16 Beta** | Andrew Peck | Namespace: `imdrewsf`

Turn a Hue Tap Dial into a configurable Hubitat controller for lighting, audio, shades, fans, thermostats and other devices. The Tap Dial stays paired with its Hue Bridge. HTDC listens independently of CoCoHue and other Hue integrations. Multiple Tap Dials can be configured independently.

[User guide (PDF)](docs/HTDC-v0.3.16-User-Guide.pdf) · [Online guide](docs/HTDC-v0.3.16-User-Guide.md) · [Editable guide (Word)](docs/HTDC-v0.3.16-User-Guide.docx) · [Forum announcement (Markdown)](docs/HTDC-v0.3.16-Hubitat-Forum-Announcement.md) · [Word](docs/HTDC-v0.3.16-Hubitat-Forum-Announcement.docx) · [PDF](docs/HTDC-v0.3.16-Hubitat-Forum-Announcement.pdf) · [Release notes](CHANGELOG.md)

## Install through Hubitat Package Manager

1. Pair the Tap Dial to the Hue Bridge using the Hue app. Make sure Hubitat can reach the bridge.
2. Install [Hubitat Package Manager](https://hubitatpackagemanager.hubitatcommunity.com/installing.html) if needed. Back up the hub.
3. In HPM, select **Package Manager Settings > Add a Custom Repository** and paste:

   ```
   https://raw.githubusercontent.com/imdrewsf/Hue-Tap-Dial-Controller/main/hpm/repository.json
   ```

4. Return to HPM and choose **Install > Browse by Tags > Buttons**. Select Hue Tap Dial Controller by Andrew Peck. Use tags rather than keyword search.
5. Alternatively, choose **Install > From a URL** and paste:

   ```
   https://raw.githubusercontent.com/imdrewsf/Hue-Tap-Dial-Controller/refs/heads/main/hpm/packageManifest.json
   ```

6. Install both apps and all eleven drivers. In Hubitat **Apps > Add User App**, choose Hue Tap Dial Controller. Enter the bridge IPv4 address, press its link button, authorize, discover and save. Reopen the controller and select your Tap Dial.

The URLs serve the files currently published on GitHub. The new version must be published before HPM can install it. Minimum firmware in the manifest is 2.3.9 (not independently verified on that minimum).

## Configure a dial

- **Function profiles:** choose what the rotary dial does and its individual settings. Fixed device profiles control their assigned devices. Dynamic device profiles control the current dial-controlled device set. Virtual profiles produce values for automations.
- **Dial-controlled device sets:** optional groups of one or more devices for dynamic device profiles, with an optional synchronization reference and linked button layout.
- **Button layouts:** assign functions, select devices, load another layout, inherit the Main action or select No action. Optional layout-to-device links can change both a layout and its devices. Each new action runs once in its starting layout. The assignment review shows alternatives and possible timing overlaps across layout transitions.
- **Dial behavior:** adjust defaults, inactivity and double-tap timing. Each function has its own sensitivity, acceleration, direction, command timing and other settings.

See the [user guide](docs/HTDC-v0.3.16-User-Guide.pdf) for setup examples, function-specific instructions and Rule Machine commands.

## Updating and publishing

Hubitat Package Manager handles installation and future updates. Use HPM Repair if a component is missing.

The repository includes the full package, documentation, and publishing instructions. See [PUBLISHING.md](PUBLISHING.md). Tools are workstation-only, not Hubitat Apps Code. The last version number is the sequential build number and must increment even when the feature-version numbers change.

The package has undergone static validation. Live Hubitat installation, compilation and operation have not been independently verified.

## Copyright and licensing

Copyright (c) 2026 Andrew Peck. Licensed under the [MIT License](LICENSE). HTDC is independent of Hubitat, Inc. and Signify. AI tools supported development and documentation.

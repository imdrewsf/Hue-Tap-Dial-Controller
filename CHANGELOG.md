# Release notes

<!-- SPDX-License-Identifier: MIT -->

## 0.1.9 beta (2026-12-17)

Initial public beta of Hue Tap Dial Controller.

- Use a Hue Tap dial on a Hue Bridge to control Hubitat devices without modifying CoCoHue or requiring additional hardware.
- Configure 13 function types: Dimmer (brightness), Color wheel (hue), Saturation, Color temperature, Volume, Blinds / shade position, Fan speed, Heating setpoint, Cooling setpoint, Scene selection, Generic numeric value, Raw relative rotation and Universal device control.
- Create multiple or duplicate function profiles with fixed devices or dynamically selected shared target sets.
- Assign physical button gestures to select a function or target. Compatible functions are available according to the selected devices' supported commands.
- Synchronize with a reference device or remember separate values for shared target sets. Configure rotary sensitivity, range, direction, wrapping and command timing.
- Choose Virtual only or Direct target control. Direct target control also updates the virtual profile device.
- Configure default functions and rotary inactivity behavior, including locking until a compatible function is selected.
- Use the Rotary Input and profile devices with Rule Machine and Button Controller.
- Install both applications and all eleven drivers together through Hubitat Package Manager.
- Includes the revised installation and user guide in Word and PDF formats.

This is a beta release. The HPM manifest uses numeric version 0.1.9.

Copyright (c) 2026 Andrew Peck. Licensed under the MIT License. See [LICENSE](LICENSE).

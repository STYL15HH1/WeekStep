# Treadmill compatibility

**WeekStep is not an emergency stop mechanism. Keep the physical remote, stop mechanism or power control within reach.**

| Hardware | Evidence | Scope |
| --- | --- | --- |
| PitPat-T01 / BA04 | Physically verified by the owner | Firmware 27, Samsung Galaxy S23 Ultra, Android 16 / One UI 8.5, maximum tested device speed 6.0 km/h |
| Other PitPat or SupeRun models | Unverified | Similar names or cases do not establish compatibility |
| Other BLE treadmills | Unverified | A compatible driver and device tests are required |
| Any treadmill | Manual entry | Record a walk or run without Bluetooth |

The verified BLE name was **PitPat-T01**. Owner testing covered discovery and connection, live distance, duration, actual and target speed, Start, Pause, Resume, Stop, direct speed adjustments, presets, automatic recording, weekly dashboard totals and widget updates.

This evidence comes from development testing. The public build was tested separately on an emulator. Firmware revisions can change packet formats and control behavior even within one model. WeekStep supports additional drivers in its architecture. It cannot infer safe compatibility from an advertised name alone.

Use the treadmill support issue template to share the model, firmware and sanitized characteristic UUIDs. Do not share Bluetooth addresses, personal activity records or raw captures.

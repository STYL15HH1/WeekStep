[Polski](README_PL.md) · [Download v1.2.0](https://github.com/STYL15HH1/WeekStep/releases/download/v1.2.0/WeekStep-1.2.0.apk) · [Compatibility](docs/COMPATIBILITY.md)

<img src="docs/screenshots/release/icon.png" width="72" alt="WeekStep orange runner">

# WeekStep

Weekly Distance Tracker & BLE Treadmill Controller for Android

Set a weekly distance goal, record walks and runs, and follow your progress from a responsive Android home-screen widget. WeekStep works offline without an account or cloud backend.

| Home | Treadmill controls | Weekly statistics |
| --- | --- | --- |
| ![Dashboard](docs/screenshots/release/home.png) | ![Treadmill controls](docs/screenshots/release/controls.png) | ![Weekly progress](docs/screenshots/release/week.png) |

## Get started

Install the [signed APK](https://github.com/STYL15HH1/WeekStep/releases/tag/v1.2.0) on Android 8.0 or later. Set your weekly goal in Settings. Add activities manually or connect a supported treadmill. Long-press the home screen and choose Widgets → WeekStep.

**Upgrading from a debug beta?** Export and verify a JSON backup outside the app before uninstalling. The public certificate differs. [Upgrade instructions](docs/BUILDING.md)

## Treadmill support

The owner verified **PitPat-T01 / BA04 with firmware 27** on a Galaxy S23 Ultra. See live distance, speed and duration, start, pause, resume, stop or adjust speed, then review the automatically recorded activity. Other models remain unverified. Manual entry works with any treadmill.

**WeekStep is not an emergency stop mechanism. Keep your physical remote, stop mechanism or power control within reach.**

## Your activity history

Compare this week with the last eight weeks or explore calendar months and historical ISO weekly goals. Optional duration and calories stay unknown when omitted. Export plaintext JSON to a location you choose. Preview additions and conflicts before merging or restoring a [backup](docs/BACKUP-SCHEMA.md).

| Add activity | History | Eight weeks |
| --- | --- | --- |
| ![Manual activity](docs/screenshots/release/add.png) | ![History](docs/screenshots/release/history.png) | ![Eight weeks](docs/screenshots/release/eight.png) |

| Calendar year | ISO weekly goals | Settings and backup |
| --- | --- | --- |
| ![Months](docs/screenshots/release/year.png) | ![Goal grid](docs/screenshots/release/grid.png) | ![Backup](docs/screenshots/release/backup.png) |

<img src="docs/screenshots/release/widget.png" width="360" alt="Android home-screen widget">

Screens show the Android app and widget with sample data. Available in English, Polish, Spanish, German, Portuguese, Italian, Korean and Japanese.

[Build and test](docs/BUILDING.md) · [Contribute](CONTRIBUTING.md) · [Privacy](PRIVACY.md) · [Security](SECURITY.md) · [MIT](LICENSE) · [Third-party notices](THIRD_PARTY_NOTICES.md)

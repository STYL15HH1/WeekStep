# Privacy

WeekStep has no Internet permission, account, analytics, ads or cloud backend. Activities, optional measurements, historical goals and preferences stay in private app storage. Automatic Android backup and device transfer are disabled. The widget shows totals on the launcher.

For a selected treadmill, the app remembers the Bluetooth address, name and service identifiers locally. Local session records include the device identifier, profile, timestamps and cumulative measurements. Finalized session records remain after activity deletion to prevent duplicate recording. Uninstalling removes private app storage.

Nearby Devices permission supports BLE scanning and connection on Android 12 and later. Earlier Android versions require location permission for scanning. WeekStep does not collect GPS coordinates. A connected-device foreground service keeps the user-requested connection active. The author link opens an external browser.

A user-selected [JSON backup](docs/BACKUP-SCHEMA.md) is **unencrypted**. It contains saved activity and source identifiers, measurements, goals and portable preferences. It excludes Bluetooth addresses, pairing, credentials, permissions, raw packets and live sessions. The selected document provider may synchronize files elsewhere. Keep exports private and delete unwanted copies separately. Import preserves local pairing and does not connect to a treadmill.

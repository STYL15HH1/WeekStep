# WeekStep portable JSON schema v1

UTF-8 JSON object. Maximum 10 MiB, 50,000 activities and 10,000 goal changes. Unknown keys, duplicate keys, non-integral numeric tokens, unsupported versions, invalid types/ranges and truncated or trailing content are rejected before mutation. Export time is an ISO-8601 UTC instant; file names use the local export date. JSON is plaintext, not encrypted.

Top-level fields (all required):
- `schemaVersion`: integer `1`.
- `appVersion`: nonempty string, at most 80 characters; informational, not the format version.
- `exportedAt`: UTC instant string.
- `activities`: array of records below.
- `goals`: array of effective goal changes below.
- `preferences`: object below.

## Activities

`id` is a stable portable random UUID (36-character UUID or 32 hexadecimal characters), never a Room numeric primary key. Migration 3→4 assigns independent random 128-bit identities to existing rows. New records generate UUIDs; editing retains identity. Import assigns new local numeric keys. Independently created manual activities have distinct identities even if their measured values coincide.

Required keys: `id`, `type` (WALKING/RUNNING), `date` (ISO local calendar date, 1900-01-01 through today), `distanceMeters` (integer 1..1,000,000), `source` (MANUAL/TREADMILL), `deviceProfile`, `sourceSessionId`, `durationMillis`, `caloriesKcal`, `startedAtMillis`, `endedAtMillis`.

The last six fields are nullable and must remain JSON null when unknown. Treadmill source requires a profile and session identifier; manual source requires both null. Profile identifiers contain 1..64 ASCII letters/digits/underscore/hyphen; session identifiers allow the same characters up to 128. Device addresses are not serialized. Duration is 0..3,599,999,000 milliseconds (zero can be recorded by device telemetry), calories 0..9,999,999. Start/end timestamps are epoch milliseconds 0..253402300799999; when both exist, end cannot precede start. No inferred calories or durations.

## Goals

Each record contains `weekStart` (ISO Monday date) and `targetMeters` (1..1,000,000). The Monday is its portable identity. A row becomes effective on that Monday until the next row, preserving historical overrides and scheduled goals. Goal dates range from 1900-01-01 to ten years after import. Duplicate Mondays are rejected. Absence of an earlier documented goal remains unknown in historical charts; Home retains its existing default target behavior.

## Preferences

`language`: SYSTEM/ENGLISH/POLISH/SPANISH/GERMAN/PORTUGUESE/ITALIAN/KOREAN/JAPANESE.
`widgetFields`: unique array of REMAINING/PREVIOUS/COMPARISON/STREAK/DAILY.
`suggestions`: legacy boolean retained for portability.
`dismissedGoalWeek`: nullable ISO Monday date identifying a dismissed proposal target week.

Portable preferences use a Room overlay. Existing DataStore values remain defaults until an overlay is written; pairing keys remain exclusively local. Restore commits the overlay in the same database transaction as activities/goals, so a crash cannot leave imported records with half-restored preferences.

## Import policy

Merge matches stable ID OR non-null BLE sourceSessionId. Equal content is skipped; differing content or ambiguous matches are conflicts and keep the local version. Matching content with a different portable ID but the same BLE session is skipped. Existing goal Mondays retain their local target, including future targets. Merge retains local preferences. Restore explicitly replaces portable activities, goals and preferences after a second confirmation recommending a current export.

Preview never mutates data. A fingerprint of the library and portable-preference overlay is checked again before commit; changed data requires a fresh preview. Import requires a disconnected treadmill and no unfinished local session. Transactions serialize against session saves. Existing local session rows/tombstones and device pairing are never deleted or imported. Only saved activity rows are exported; live/unfinalized workouts, raw packets, credentials, MAC addresses, permissions and pairing state are excluded. Import never connects or sends motor commands.

Successful commits invalidate Room observers (Home, History, Statistics) and request the existing widget refresh. Picker cancellation is a no-op. File access or parsing failures leave the library unchanged. Failed export may leave an incomplete file selected by the user; delete it and export again.

## Statistics period definitions

Annual monthly totals/metric tiles use calendar-year activity dates, with recorded duration/calorie sums and null when no measurements exist. The annual best-week value groups only those calendar-year entries by Monday. The goal grid instead spans the selected ISO week-year, Monday of the week containing January 4 through the next ISO year. It contains 52 or 53 cells (2026: 53), and may include dates outside the calendar year. Labels explicitly distinguish both periods. Current, future and untracked weeks are excluded from the achieved/eligible denominator; documented zero-activity completed weeks count as missed goals.


Historical streaks and recommendation success counts also require a documented effective goal. Weeks without one do not become artificial 20 km successes. Current Home target fallback remains 20 km. Portable UUID matching normalizes case and hyphens; duplicate normalized identities are rejected. Concurrent portable-preference changes use transactional read/modify/write.

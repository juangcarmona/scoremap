# Compact console: physical tablet delivery

The owner requested implementation and installation of the accepted compact
console, a principal-key selector and removal of History navigation, preserving
the installed library. The source change is on `codex/compact-console`, based
on `18ee17f0921026438c3e81796220f776bfa59784`, with a dirty working tree during
execution. This is a local delivery record, not a release or merge receipt.

## Authored coverage

The native adapter retains compact selected controls, all six preferences,
contextual close and Android Back, sets and their artwork, single-row piano
consultation, independent split scrolling and collapsible sections. Principal
key labels follow notation preferences while stored pitches remain unchanged.
History has no native destination; storage recovery records remain retained.

Room schema 8 matches the installed identity
`7fcad268adcf36ca6e2e6953fbe41dce`. Existing schema-8 content needs no conversion.
Registered older-schema migrations retain a recovery copy; unsupported future
schemas are refused before writes. SQLite storage and versioned JSON transfer
remain distinct compatibility boundaries.

## Actual execution

- Android `verifyHost` passed: 58 declared suites, 310 cases, Debug and Release
  assembly, lint, formatting and static/convention checks. The generated receipt
  records the base revision and dirty working tree.
- Six targeted instrumented cases passed on the USB-connected Samsung SM-X200,
  Android 13/API 33: populated migration and reopen, failed migration rollback,
  schema-99 refusal without file mutation, set artwork retention, principal-key
  persistence, notation/settings and protected mode. These are four migration
  cases and two console cases, not six separate suites.
- Synthetic captures cover details, protected mode, light/dark settings, normal
  sheet and split sheet at 1920 × 1200, density 240. The device's existing Samsung
  blue-light filter remained enabled; it warms screenshots, including system bars.
- Product validation passed with zero errors/warnings across 129 artifacts;
  OpenSpec validation passed 27 items; citation validation reported no stale,
  tampered, unresolved or erroneous bindings.

## Independent review

A fresh general agent substituted for the unavailable dedicated Impeccable
reviewer. Its tablet-only full review requested one material correction:
played-note text lacked contrast in Dark appearance with octave colors off.
The label now uses `onPrimaryContainer` with that fill. Recaptures in normal and
split mode were scored **resolved**, with disposition **ship** for this fix and
no visible regressions from it. That verdict does not qualify every native
device, interaction or release gate. No native HTML/CSS detector was run.

## Installation and preservation

The matching signing identity allowed an in-place `adb install -r`; no uninstall
or application-data clear was used. The final installed APK was pulled back and
its SHA-256 matched the locally built APK:
`f0164438041c09a642ac9097a672da65ab8b56bc1611ed6336caf1cc869998c8`.

Complete before/after SQLite row comparison passed for every table: 3 songs,
8 sections, 1 set, 3 set-member rows, 151 revisions, 687 revision-section rows and
156 command receipts. Room identity and global application settings also match.
Android's generated `files/profileInstalled` optimization marker is excluded
from user-file equality; it changes when the APK is updated.

The default library and an existing song sheet opened successfully; the piano
and middle-C boundary were observed. The final app process had no fatal
exception in its captured log. The app was left open on that existing sheet.

Private database archives, prior and installed APKs, settings, actual-song
captures and detailed audit receipts stay in the local ScoreMap backup directory
outside Git. Review captures contain synthetic data only. Phone qualification,
200% text, TalkBack, the complete managed-device suite, GitHub CI and musician
acceptance are not established by this execution.

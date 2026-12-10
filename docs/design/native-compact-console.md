# Native compact console

The owner accepted the compact interactive console on 2026-12-07 and requested
its implementation on the connected Android tablet. This native adaptation
keeps Material semantics, scalable text and 48dp targets while reducing repeated
containers and spacing. Control faces are smaller than their touch areas.

Blue indicates selection, amber indicates editing and red marks contextual
close. A quiet readout carries the real song title and declared principal key.
Settings group screen preferences and musical reading preferences. Sets use
the available workspace; their recovery records and logos remain stored.

The authoritative color adapter is `ScoreMapTheme.kt`, using Material roles.
The [native token contract](../../src/android/DESIGN.md) and its scoped
`.impeccable/design.json` document the actual Compose values without replacing
the web Lighthouse authority.
`ActionButton` distinguishes actions from selected destinations and toggles.
`PrincipalKeySelector` stores the existing canonical key representation; its
labels follow notation preferences. Selecting a key never transposes notes.

## Direction contract

THESIS: Give the musician more space for the song through a compact operating
surface with one keyboard row for both hands and fewer nested containers.

OWN-WORLD: Graphite or cool silver surfaces, neutral control faces, blue selected
states, amber editing and a red contextual close. Preserve Android semantics.

STORY: Choose Songs or Sets, open a song, prepare its music, then consult a sheet
whose sections collapse and whose keyboards scroll together or in split mode.

FIRST VIEWPORT: A compact top control row, a 196dp library rail where space
permits, and the remaining width for the selected song. Settings use two banks
on the tablet. The sheet uses the full width below the shared header.

FORM: Code-led implementation of the owner's accepted interactive console.
The owner requested: “Implementa este diseño compacto en la app, con el selector
de tonalidad principal y sin histórico”. The accepted sketch fixes this iteration's
composition; no new concept selection or generated comp is required.

FINISH: unreviewed and undocumented is unfinished; this build ends with the
finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance.
The [native design contract](android-design.md) owns the role table. The web
Lighthouse contract remains its existing authority. No raster assets were added.

## Compatibility boundary

SQLite schema versions are independent of application presentation versions.
`LIBRARY_SCHEMA_VERSION` binds Room and preflight checks to schema 8. This update
does not convert an existing schema-8 database. Registered migrations support
earlier schemas and retain a recovery copy before activation. A newer schema
is rejected before writes; there is no destructive fallback.

Removing History is a navigation change. Existing revisions and command receipts
remain available to the storage and recovery mechanisms and are not purged.
JSON transfer versioning is separate and retains its explicit decoding rules.

For subsequent releases, increment the Room schema only when storage changes,
retain exported schemas, register a migration from every supported predecessor
and prove preservation with populated fixtures before installation. UI-only
releases keep the schema version. Unknown future schemas are refused, so an
older app cannot silently reset a library created by a newer app.

## Evidence boundary

Physical screenshots and synthetic UI/migration execution are native evidence.
The interactive browser proposal is a design reference, not device evidence.
The musician's database, previous APK and before/after audits stay in the local
ScoreMap backup directory outside Git. Product apply, executed tests, independent
review and installation are recorded as separate delivery facts.

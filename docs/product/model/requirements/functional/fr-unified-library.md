---
id: FR-UNIFIED-LIBRARY
type: functional-requirement
title: Find music and open chord sheets in the unified native library
status: draft
derived-from: [UC-CONSULT, UC-SONGS, UC-REPERTOIRES, BR-EDIT-GUARD, BR-DURABILITY]
verification:
  - scenario: Switch between sets and find a song by title or set. Open it directly to the chord sheet. Close and native Back return to the originating list and position.
  - scenario: With two sets that share one song, search globally and verify that the song appears once. In each set, verify its stored order. In the unassigned scope, show only songs without active membership.
  - scenario: Rotate with a set or song open. Keep the current context and the chord symbols readable.
  - scenario: Open a song with named chords and no authored performed pitches. Read the chords without enabling an editor.
uses-terms: [TERM-SONG, TERM-REPERTOIRE]
---

## Requirement

The native library MUST expose all songs, active sets and songs without a set
in one workspace. This navigation replaces the separate Songs and Sets
destinations described in FR-NATIVE-CONSOLE. Sets remain directly accessible
in a side rail on expanded screens and a compact strip on narrow screens.

The full catalog and global search MUST deduplicate by song identity.
The selected set MUST follow its stored performance order. Selecting a song
MUST open its protected sheet and display authored chord symbols independently
of authored performed notes. Closing MUST return to the originating list and
scroll position. Editing MUST be scoped to an explicit song, set or creation
action. Application settings are reachable from the library.

## Rationale

The musician needs predictable access to the intended song and its chords
while rehearsing or performing.

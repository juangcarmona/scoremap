---
id: FR-CONSOLE-READOUT
type: functional-requirement
title: Read the principal signature and operate the native console
status: draft
derived-from: [UC-CONSULT, BR-EDIT-GUARD, BR-DURABILITY]
verification:
  - scenario: Open a saved song and its sheet. Use the same current song and show a single loading status for work that is still pending. Toggling keyboards does not reload the library.
  - scenario: Open a song in E-flat major. Show three flats at their treble staff positions in the order B-flat, E-flat and A-flat, with labels that follow the selected notation.
  - scenario: Choose a major or minor key, including a key with no accidentals. Preview the signature and save the selection through the existing guarded flow.
  - scenario: Inspect navigation and performance controls. Selected controls are distinguishable by shape and accessible state, and the original PNG compass and clef identifies ScoreMap.
---

## Requirement

Native consultation MUST present the acknowledged current song without showing separate loading indicators for the same navigation. Changing display controls MUST retain the current song.

The principal key readout and selector MUST display the declared signature on a compact treble staff. Accidentals MUST follow their standard order and staff positions, with accessible names in the chosen notation. A key with zero accidentals MUST be distinguishable from an unspecified key. Consultation MUST NOT modify the declared spelling or transpose authored music.

Native console buttons MUST preserve touch targets and announce their selected state. Use the original PNG compass and clef for ScoreMap branding.

## Rationale

At rehearsal the musician needs to recognize the tonal context and current controls without interrupting playing.

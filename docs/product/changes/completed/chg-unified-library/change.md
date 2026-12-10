---
id: CHG-UNIFIED-LIBRARY
type: product-change
title: 'Unified native library and direct access to chord sheets'
status: applied
base-revision: '18ee17f0921026438c3e81796220f776bfa59784'
operations:
  add: [FR-UNIFIED-LIBRARY]
  modify: []
  remove: []
---

## Problem

Songs and Sets are separate destinations behind a shared mode toolbar. Sets
are expanded into one long list. Selecting a set member opens preparation
first, so the musician must take another step to see the playable sketch.

## Intended Product Outcome

The native library gives simultaneous access to all songs, sets and songs
without memberships. Song selection immediately opens the protected sketch.
Editing and creation are explicit actions in the appropriate context.

## Rationale

The owner approved the interactive library proposal and requested
implementation on December 8, 2026.

## Affected Product Areas

Native library navigation, song and set preparation, and protected reading.

## Open Questions

None.

## Product Acceptance

From the library, select either set in one step and a song in one more. Its
stored chords are legible, and closing returns to the originating list and
position. Rotation keeps the selected context. A song appearing in multiple
sets is still one song in the library and in search results.

## Out of Scope

Web navigation, storage format changes, and deriving performed notes from chord
symbols are outside this change.

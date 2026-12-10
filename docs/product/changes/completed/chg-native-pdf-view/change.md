---
id: CHG-NATIVE-PDF-VIEW
type: product-change
title: 'Native PDF fitting, zoom and rotation'
status: applied
base-revision: '18ee17f0921026438c3e81796220f776bfa59784'
operations:
  add: [FR-NATIVE-PDF-VIEW]
  modify: []
  remove: []
---

## Problem

Fitting a score to the width of a landscape tablet can crop the top and bottom. Rotating the native workspace can also lose the musician's active view.

## Intended Product Outcome

The musician can see the full page in either orientation, zoom into the score, pan, and return to the full page. Native workspace navigation survives rotation.

## Rationale

Requested by the owner after rehearsal consultation on the physical tablet on 2026-12-08.

## Affected Product Areas

Native PDF consultation, song and set navigation, and rehearsal reading.

## Open Questions

None.

## Product Acceptance

Open the attached Conga score in landscape, inspect the entire page, zoom and pan. Rotate in both directions while the page is open. Leave the score and rotate again while consulting the song. The active view remains available and the existing songs and sets are retained on update.

## Out of Scope

PDF editing, changes to PDF ownership or storage, and changes to the web viewer.

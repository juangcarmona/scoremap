---
id: CHG-COMPACT-CONSOLE
type: product-change
title: 'Compact native console and principal key selection'
status: applied
base-revision: '18ee17f0921026438c3e81796220f776bfa59784'
operations:
  add: [FR-NATIVE-CONSOLE]
  modify: []
  remove: []
---

## Problem

The native workspace spends playing space on repeated borders and padding,
accepts free-text keys and exposes a revision browser the owner does not want.

## Intended Product Outcome

The approved compact console preserves musical reading space, uses a principal
key selector and removes History from standalone native navigation. Existing
stored recovery data, songs, sets, artwork and settings remain intact.

## Rationale

The owner approved the interactive console and explicitly requested its native
implementation and installation on 2026-12-07, preserving the existing library.

## Affected Product Areas

Native consultation, preparation, application preferences and version upgrades.

## Open Questions

None.

## Product Acceptance

The owner can consult complete chord rows, operate clearly selected controls,
choose the principal key and find no History destination. Updating the app
does not recreate or empty the existing library.

## Out of Scope

Automatic transposition, modulation editing, private-service history and removal
of retained recovery data are outside this change. This product apply does not
claim implementation, test execution or installation.

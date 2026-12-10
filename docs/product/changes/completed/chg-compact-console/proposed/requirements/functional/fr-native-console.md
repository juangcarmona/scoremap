---
id: FR-NATIVE-CONSOLE
type: functional-requirement
title: Consult and prepare music through a compact native console
status: draft
derived-from: [UC-CONSULT, UC-PERSIST, BR-EDIT-GUARD, BR-DURABILITY]
verification:
  - scenario: In the native workspace, switch Songs, Sets, song tasks and Settings; selected controls remain clear, close stays above the content and native Back preserves context.
  - scenario: In edit mode, select and save a principal key, restart and switch note notation; retain the spelled key and all authored pitches while the displayed label follows the notation.
  - scenario: In protected consultation, request a principal-key mutation; refuse without changing musical data.
  - scenario: Update an existing native library; retain complete songs, ordered sets, artwork, setup notes and preferences, while no History destination appears.
  - scenario: Open a supported older schema or an unsupported newer schema; migrate the former with a retained recovery copy and refuse the latter without resetting or modifying its database.
uses-terms: [TERM-SONG, TERM-REPERTOIRE]
---

## Requirement

The standalone native interface MUST use the owner-approved compact console
direction: grouped controls, thin boundaries, restrained selected illumination
and at least 48dp touch targets. Music and played keyboards MUST retain the
available working space. Appearance, notation, hand order, keyboard reference,
octave colors and middle-C orientation remain application preferences.

The song's principal key MUST be a selector supporting common spelled major
and minor keys and an unknown value. The selected notation MUST govern labels
without changing stored spelling, authored pitches or chord identity. An
existing valid uncommon key MUST remain representable. Saving requires edit
mode and acknowledged storage; changing the principal key MUST NOT transpose.
Modulation editing is outside this increment.

History MUST NOT appear as a native navigation destination. This narrows the
user-facing native history consultation surface of FR-PERSIST; it MUST NOT
purge existing revisions, recovery information, songs or sets. Private-service
history and existing atomic durability rules remain unchanged.

Application updates MUST preserve complete acknowledged native content and
settings. Schema identity MUST be versioned separately from presentation.
Supported migrations MUST retain a pre-upgrade recovery copy. A newer,
unsupported database MUST be refused without destructive fallback or a reset.

## Rationale

The musician needs predictable preparation and fast protected consultation.
Reducing navigation noise must not change musical meaning or discard durable
content while application releases evolve.

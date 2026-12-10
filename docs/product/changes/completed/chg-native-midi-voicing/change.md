---
id: CHG-NATIVE-MIDI-VOICING
type: product-change
title: 'Native USB-MIDI voicing capture prototype'
status: applied
base-revision: '96631bb3ba359dfc43a499a6a37376e6f61bac0f'
operations:
  add: [CON-NATIVE-MIDI-PROTOTYPE, FR-NATIVE-MIDI-VOICING]
  modify: []
  remove: []
unaffected:
  - id: BC-SKETCH
    cause: CON-NATIVE-MIDI-PROTOTYPE
    relationship: applies-to
    digest: sha256:b22f7b77f262d51838dfcf3917347c5637b393f114d2fa2a0bd17618bb21707d
    cause-digest: sha256:56d5390e58a4db7d942a350fd90c51529eaa7d01c0319210c4c88ea5dc6fb964
    reason: Entering played pitches via MIDI preserves the song form, author intent and existing save boundary.
---
## Problem

Musicians must reproduce keyboard voicings one note at a time on the tablet. Notes spread across several octaves are hard to review together in the enlarged view.

## Intended Product Outcome

The native voicing editor can capture exact pitches from a connected USB-MIDI keyboard for either hand, and can fit all 88 keys or enlarge a horizontally scrollable range. The center C is a visual reference. Musicians can continue by touch when the keyboard disconnects.

## Rationale

The owner's request on 2026-12-10 approves a separate-branch prototype and a tablet trial with the CK88. Apply records the proposed prototype scope on the branch.

## Affected Product Areas

Native voicing editing, local draft review and USB-MIDI availability.

## Open Questions

Physical compatibility with the CK88 and the trial tablet remains to be verified.

## Product Acceptance

Capture a chord by hand from a USB-MIDI keyboard with both hands below middle C, unplug after capture, adjust a note by touch, save, and reopen to verify exact pitches and hands. Review the same chord on the fitted 88-key view and at an enlarged scale.

## Out of Scope

MIDI output, playback, timing transcription, chord identification, Bluetooth, sound control, Web MIDI and store release.

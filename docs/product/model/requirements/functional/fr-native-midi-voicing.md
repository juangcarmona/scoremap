---
id: FR-NATIVE-MIDI-VOICING
type: functional-requirement
title: Capture exact native voicings by hand from USB MIDI
status: draft
derived-from: [UC-CHORDS, BR-CHORDS, BR-EDIT-GUARD, BR-DURABILITY, CON-NATIVE-MIDI-PROTOTYPE]
verification:
  - scenario: Open a voicing with no MIDI source, edit by touch, fit the 88 keys, then zoom and scroll to an extreme without losing a selection.
  - scenario: Attach a USB-MIDI source, capture and confirm the left hand and right hand separately even when both are below middle C, then save and reopen the same pitches and hands.
  - scenario: Disconnect during capture, continue the local draft by touch, and cancel without modifying the saved voicing.
uses-terms: [TERM-VOICING]
---

## Requirement

In native edit mode, a connected USB-MIDI source MUST make explicit pitch capture available for the selected hand. Capture MUST collect each played pitch once per hand until confirmed. Releasing a key MUST leave its captured pitch visible. Hand assignment MUST use the chosen hand independently of register or MIDI channel. Disconnecting MUST retain the draft and restore touch interaction. Saving MUST use the existing guarded voicing commit.

The voicing editor MUST let the musician fit the entire 88-key instrument and zoom into a horizontally scrollable view. Middle C is a visual reference. The view and input source MUST preserve exact pitches and hand associations.

## Rationale

Playing one hand at a time on the instrument is a quick way to record a rehearsal voicing. Touch and the full-keyboard reference let the musician review and correct the draft in the same editor.

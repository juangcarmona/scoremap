<!-- pdac-scope: cited -->
<!-- pdac:cite id="FR-NATIVE-MIDI-VOICING" digest="sha256:f98b3ed468546c6746cadd2dd9512cc220e305f01c74f788eabf62ee868c9d7f" -->

## ADDED Requirements

### Requirement: USB-MIDI voicing capture

The native voicing editor SHALL expose capture when a USB-MIDI pitch source is available and SHALL let the musician confirm the pitches for each selected hand independently of register.

#### Scenario: Capture exact notes below middle C

- **GIVEN** a USB-MIDI keyboard and an editable voicing
- **WHEN** the musician captures both hands below middle C and saves
- **THEN** the reopened voicing retains both hands and their exact octaves

#### Scenario: Disconnect during capture

- **GIVEN** a USB-MIDI capture with pitches in the current draft
- **WHEN** the keyboard disconnects
- **THEN** the musician can keep editing the draft by touch and save explicitly

### Requirement: Full-keyboard zoom and scroll

The voicing editor SHALL show all 88 keys in its fitted view and allow horizontal scrolling through the full range in its enlarged view. Middle C SHALL serve as a visual reference.

#### Scenario: Review an extreme voicing

- **GIVEN** selected pitches at opposite ends of the keyboard
- **WHEN** the musician fits the keyboard and then zooms and scrolls
- **THEN** the exact pitches and hand assignments remain the same

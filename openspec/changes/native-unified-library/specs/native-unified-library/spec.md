<!-- pdac-scope: cited -->
<!-- pdac:cite id="FR-UNIFIED-LIBRARY" digest="sha256:3e9bd3c032e06707ff33665b62825a7a635897ecd910b16e36b4e85b4f01a0e4" -->

## ADDED Requirements

### Requirement: Unified native library

The native library SHALL offer all songs, sets and unassigned songs in one
workspace, with a rail at expanded width and a strip at narrow width.

#### Scenario: Browse ordered sets and search globally

- **WHEN** a musician selects a set
- **THEN** its songs appear in stored order
- **AND** other sets remain available directly
- **WHEN** the musician searches the library
- **THEN** a song shared by sets appears once

### Requirement: Direct protected chord reading

Selecting a song SHALL open its protected sheet and display stored chord
symbols independently of performed pitches. Editing SHALL require an explicit
contextual action.

#### Scenario: Open and return from a chord-only song

- **WHEN** a musician taps a song with chords and no performed notes
- **THEN** its sheet and chord symbols are visible
- **AND** the close control and native Back return to the originating list
  and position

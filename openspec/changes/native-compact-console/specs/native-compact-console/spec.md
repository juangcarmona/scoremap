<!-- pdac-scope: cited -->
<!-- pdac:cite id="FR-NATIVE-CONSOLE" digest="sha256:930300fe07b20508e0aa16b4d30924c86631e634e76eadaab8517bd18d8078d3" -->

## ADDED Requirements

### Requirement: Compact native console

The native interface SHALL use compact grouped controls, readable selected
states and contextual close while retaining minimum 48dp touch targets.

#### Scenario: Consult and prepare a song

- **WHEN** a musician switches Songs, Sets, song tasks and Settings
- **THEN** the destination and current mode remain clear
- **AND** History is absent from the native navigation
- **AND** the close control and native Back return through the current context

### Requirement: Principal key selection

The native song details SHALL offer a notation-aware principal-key selector.

#### Scenario: Save a key without transposing

- **WHEN** an editing musician selects and saves a spelled major or minor key
- **THEN** the acknowledged selection survives restart
- **AND** changing note notation changes its label rather than its identity
- **AND** authored pitches, chords and section identities remain unchanged

#### Scenario: Protected consultation

- **WHEN** the current mode is protected consultation
- **THEN** the selector cannot mutate musical content

### Requirement: Preserve installed content across application versions

Application updates SHALL preserve complete acknowledged native data and SHALL
refuse unsupported newer schemas without destructive fallback.

#### Scenario: Supported upgrade

- **WHEN** a supported older database is opened
- **THEN** a recovery copy is retained before the atomic migration
- **AND** complete songs, ordered sets and owned content survive reopening

#### Scenario: Existing or newer schema

- **WHEN** the installed database is already schema 8
- **THEN** this presentation update opens it without a schema conversion
- **WHEN** a database needs a newer unsupported schema
- **THEN** opening is refused without modifying or recreating its file

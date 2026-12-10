---
name: ScoreMap Android compact console
description: Native Compose tokens for the approved compact music workspace.
colors:
  action-light: "#135EAB"
  slate-light: "#D5DADD"
  night: "#181B1E"
  slate: "#26344B"
  ice: "#E1E5E6"
  day-surface: "#EEF0F0"
  control-outline: "#647188"
  negative-light: "#AC303B"
  negative-surface-light: "#FCE8E5"
  action-dark: "#7CBAFF"
  text-muted-dark: "#AFBDCC"
  navy: "#24282B"
  dark-control: "#353B3F"
  display-light: "#D8E1D7"
  display-text-light: "#264B30"
  display-dark: "#101A14"
  display-text-dark: "#CFEDAC"
  negative-dark: "#FFB1B8"
  negative-surface-dark: "#492825"
  caution-surface-dark: "#473612"
  caution-dark: "#F8CF79"
  caution-surface-light: "#FFF2D7"
  caution-light: "#765211"
  positive-surface-dark: "#173E2B"
  positive-dark: "#96E4AD"
  positive-surface-light: "#E3F3E9"
  positive-light: "#195C40"
  white: "#FFFFFF"
  black: "#000000"
  key-border: "#444444"
typography:
  title-large:
    fontFamily: "sans-serif"
  title-medium:
    fontFamily: "sans-serif"
  title-small:
    fontFamily: "sans-serif"
  body-large:
    fontFamily: "sans-serif"
  label-large:
    fontFamily: "sans-serif"
  label-small:
    fontFamily: "sans-serif"
rounded:
  extraSmall: "2dp"
  small: "3dp"
  medium: "4dp"
  large: "4dp"
  extraLarge: "4dp"
spacing:
  content-gap: "4dp"
  control-gap: "6dp"
  outer-inset: "8dp"
  entry-gap: "12dp"
  settings-bank-gap: "16dp"
components:
  action-secondary-light:
    backgroundColor: "{colors.slate-light}"
    textColor: "{colors.night}"
    typography: "{typography.label-large}"
    rounded: "{rounded.extraSmall}"
    padding: "4dp 8dp"
  action-primary-light:
    backgroundColor: "{colors.slate-light}"
    textColor: "{colors.action-light}"
    typography: "{typography.label-large}"
    rounded: "{rounded.extraSmall}"
    padding: "4dp 8dp"
  action-selected-light:
    backgroundColor: "{colors.action-light}"
    textColor: "{colors.white}"
    typography: "{typography.label-large}"
    rounded: "{rounded.extraSmall}"
    padding: "4dp 8dp"
  action-edit-selected-light:
    backgroundColor: "{colors.caution-light}"
    textColor: "{colors.white}"
    typography: "{typography.label-large}"
    rounded: "{rounded.extraSmall}"
    padding: "4dp 8dp"
  action-destructive-light:
    backgroundColor: "{colors.slate-light}"
    textColor: "{colors.negative-light}"
    typography: "{typography.label-large}"
    rounded: "{rounded.extraSmall}"
    padding: "4dp 8dp"
  keyboard-colors-off-light:
    backgroundColor: "{colors.slate-light}"
    textColor: "{colors.night}"
  action-secondary-dark:
    backgroundColor: "{colors.dark-control}"
    textColor: "{colors.ice}"
    typography: "{typography.label-large}"
    rounded: "{rounded.extraSmall}"
    padding: "4dp 8dp"
  action-primary-dark:
    backgroundColor: "{colors.dark-control}"
    textColor: "{colors.action-dark}"
    typography: "{typography.label-large}"
    rounded: "{rounded.extraSmall}"
    padding: "4dp 8dp"
  action-selected-dark:
    backgroundColor: "{colors.action-dark}"
    textColor: "{colors.night}"
    typography: "{typography.label-large}"
    rounded: "{rounded.extraSmall}"
    padding: "4dp 8dp"
  action-edit-selected-dark:
    backgroundColor: "{colors.caution-dark}"
    textColor: "{colors.night}"
    typography: "{typography.label-large}"
    rounded: "{rounded.extraSmall}"
    padding: "4dp 8dp"
  action-destructive-dark:
    backgroundColor: "{colors.dark-control}"
    textColor: "{colors.negative-dark}"
    typography: "{typography.label-large}"
    rounded: "{rounded.extraSmall}"
    padding: "4dp 8dp"
  keyboard-colors-off-dark:
    backgroundColor: "{colors.slate}"
    textColor: "{colors.ice}"
---

# Design System: ScoreMap Android

## Overview

**Creative North Star: "Native compact console"**

Give the musician more space for the song through a compact operating surface. Graphite or cool silver surfaces, neutral control faces, blue selection, amber editing and a quiet song readout express the approved native direction.

Scope: `src/android` only. The [native role and layout contract](../../docs/design/android-design.md) and [approved direction and storage boundary](../../docs/design/native-compact-console.md) own detailed guidance. The [Lighthouse web canon](../../docs/design/DESIGN.md) remains unchanged. [PRODUCT.md](../../PRODUCT.md) supplies durable product and accessibility constraints; its web platform label does not describe this Android scope.

**Key Characteristics:**

- Compact faces inside accessible touch targets.
- Material semantics and scalable Android text.
- Musical geometry and register colors remain distinct from application controls.

## Colors

Frontmatter colors are extracted from [ScoreMapTheme.kt](feature/library/src/main/kotlin/scoremap/feature/library/ScoreMapTheme.kt); black, white and the key border also appear in [PianoKeyboard.kt](feature/library/src/main/kotlin/scoremap/feature/library/PianoKeyboard.kt). Use Compose roles at call sites rather than copying these values into new controls.

Primary uses `action-light` / `action-dark` for selection and action emphasis. Secondary readout roles use the `display-*` pairs. Tertiary uses `caution-*` for editing. Neutral canvas, surface, control and outline roles follow the linked native role table; `negative-*` and `positive-*` carry labelled outcomes. System appearance is the default, with explicit light/dark preferences and no wallpaper substitution.

Source discrepancy: the role table still lists dark muted text as `#aab6c9`; current `TEXT_MUTED_DARK` is the frontmatter `text-muted-dark`. Also, `feedbackColors()` selects positive/caution pairs with `isSystemInDarkTheme()`, whereas `ScoreMapTheme()` honors the app appearance override. These documentation/code differences are recorded here without repairing either source.

## Typography

[ScoreMapTheme.kt](feature/library/src/main/kotlin/scoremap/feature/library/ScoreMapTheme.kt) installs Material `Typography()` without custom metrics or a bundled font. Frontmatter records only the system sans family for sampled roles; sizes, weights, tracking and line heights remain inherited Material defaults in sp. Do not invent a separate numeric type scale. Settings use title roles, actions use `labelLarge`, and piano labels use `labelSmall` or `bodyLarge` according to density.

## Layout

Follow the [native composition contract](../../docs/design/android-design.md#composition-and-behavior). [LibraryScreen.kt](feature/library/src/main/kotlin/scoremap/feature/library/LibraryScreen.kt) uses a bounded rail (196dp) at expanded width (840dp), an outer horizontal inset (8dp) and a vertical content gap (4dp). Sets and the performance sheet take the available workspace. History is absent from navigation; recovery remains stored.

[SettingsScreen.kt](feature/library/src/main/kotlin/scoremap/feature/library/SettingsScreen.kt) separates Screen and Musical reading into two banks from 640dp. [Controls.kt](feature/library/src/main/kotlin/scoremap/feature/library/Controls.kt) keeps entry and action inline only at 480dp or wider with font scale at most 1.3; otherwise they stack. Action targets remain at least 48dp in both dimensions, with a smaller face inset horizontally (2dp) and vertically (6dp).

Native tokens retain dp/sp semantics. The sidecar's self-contained HTML/CSS previews translate dp to CSS pixels only for panel illustration; they do not establish web tokens or prove native geometry, interaction or accessibility. Breakpoint values in the sidecar remain dp.

## Elevation & Depth

Tonal surfaces and thin boundaries provide most separation. `ActionButton` gives an unselected face native shadow elevation (1dp), and a selected face none (0dp). No CSS shadow equivalence or custom motion curve is declared; native Material behavior and system animation settings remain authoritative.

## Shapes

Use the extracted Compose `Shapes` mapping: restrained corners, with `extraSmall` for action faces. Outlined fields retain their Material shape defaults from this theme. Preserve the piano's rectangular black/white geometry rather than applying control corner styling to keys.

## Components

Use `ActionButton` for neutral, primary-outline, selected, editing and destructive states. A primary action has a neutral face with blue text and border; selected destinations and preferences have filled accent faces and an explicit state marker. Destructive actions retain a cancellable confirmation. `NameEntry` and `SheetEntry` use native outlined fields; saved-value edits identify unsaved changes.

[PrincipalKeySelector.kt](feature/library/src/main/kotlin/scoremap/feature/library/PrincipalKeySelector.kt) exposes a notation-aware, edit-gated dropdown with save/discard behavior. The [direction contract](../../docs/design/native-compact-console.md) owns its canonical storage and non-transposition rule.

Piano keys preserve black/white identity; selected notes use the musical octave palette or `primaryContainer` when octave colors are off. The sampled source pairs that container with `onPrimaryContainer`. Geometry scales with system font size, and keyboards scroll within bounded width. The compact read-only overview must not be presented as an editable touch target.

The sidecar documents eight existing patterns through illustrative, self-contained previews. Synthesized tonal ramps are panel metadata, not additional native palette tokens. No images or raster assets are added. This extraction records source facts; delivery evidence belongs to the parent audit.

## Do's and Don'ts

- Do preserve 48dp essential touch targets and text scaling.
- Do use semantic Compose roles and explicit selected or toggle state.
- Do follow the linked native contracts for layout, storage and principal-key behavior.
- Don't add a History destination or purge recovery records as part of this presentation change.
- Don't transpose notes when the principal key changes.
- Don't use panel previews as device, contrast or owner-acceptance evidence.

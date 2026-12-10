# ScoreMap Android design contract

Issue: #133. Authorities: [Lighthouse](DESIGN.md), [ScoreMap design process](scoremap-design-process.md), [compact console](native-compact-console.md), [performance direction](ideal-performance-view.md), [octave palette](piano-octave-colors.md), and QR-READABILITY. This adapter preserves Lighthouse semantic roles in Compose, with the owner's compact console treatment approved on 2026-12-07. It does not replace the product model.

## Semantic mapping

| Lighthouse role | Compose role | Light / dark |
| --- | --- | --- |
| canvas | background | cool silver `#e1e5e6` / graphite `#181b1e` |
| surface | surface | `#eef0f0` / `#24282b` |
| surface-muted, action-soft | surfaceVariant, primaryContainer | slate-light `#d5dadd` / slate `#26344b` |
| text | onSurface, onBackground | night / ice |
| text-muted | onSurfaceVariant | slate / muted `#afbdcc` |
| action, on-action | primary, onPrimary | blue `#135eab` + white / blue `#7cbaff` + graphite |
| control face | surfaceContainerHigh | `#d5dadd` / `#353b3f` |
| song readout | secondaryContainer, onSecondaryContainer | `#d8e1d7`, `#264b30` / `#101a14`, `#cfedac` |
| editing | tertiary | amber `#765211` / `#f8cf79` |
| border | outlineVariant | slate-light / slate |
| border-strong | outline | contrast-adjusted `#647188` / muted |
| focus | focused Material control state | primary; preserve visible keyboard focus |
| positive, positive-surface | acknowledged result banner | `#195c40`, `#e3f3e9` / `#96e4ad`, `#173e2b` |
| caution, caution-surface | mode refusal banner | `#765211`, `#fff2d7` / `#f8cf79`, `#473612` |
| negative, negative-surface | error, errorContainer | `#ac303b`, `#fce8e5` / `#ffb1b8`, `#492825` |
| font-sans | Material type scale / Android system sans | sp, respects system text size |
| font-mono | lyric/chord alignment only | no decorative technical styling |
| spacing / radii | dp rhythm / Shapes | 4dp content gaps, 8dp outer inset, 2/3/4dp corners |

Material behavior supplies Android interaction semantics. Colors are confined to `ScoreMapTheme.kt`; the music palette remains in the musical model. System light/dark is the default appearance choice. Wallpaper colors must not replace the declared palette. Staff paper remains white with black notation in both appearances. Keyboard surfaces remain recognizably black/white with the owner's octave colors for played notes. Musical colors communicate register, never hand or ownership alone.

## Composition and behavior

The library is a bounded 196dp navigation column at expanded widths (840dp and above). The selected song takes the remaining width; compact windows show the selected song alone. Songs and sets are explicit destinations; sets use the full workspace. Each song has Music, Parts, PDFs and Song details task destinations. History has no navigation destination; recovery records remain stored. Music opens with lyrics, cues and chord summaries; section forms open on request. The performance sheet omits the library rail and gives piano positions the available width. A shared compact header retains navigation, editing state, settings and a contextual red close at the upper right. System Back exits the current sub-editor before the song workspace. Insets include status/navigation bars and the IME.

Use a clear type hierarchy, thin boundaries and quiet surfaces. Controls have compact neutral faces inside 48dp touch targets. Blue indicates selection and amber indicates editing; create/save actions use blue text and outlines. Fields and actions wrap at narrow widths and enlarged text rather than shrinking touch targets. Selection, refusal, save acknowledgement and unknown musical data must have text. Transient acknowledgement is announced through a polite live region. Principal key is a notation-aware selector; changing it does not transpose the arrangement.

Every essential interactive target is at least 48dp. Musical visualizations are not silently represented as touch controls; editable keys preserve geometry and bounded scrolling. Preserve local atomic storage outcomes, edit-mode admission and recovery. A confirmation must identify the content affected and retain a cancel path. Motion must respect system animation settings; no decorative motion is introduced.

## Evidence and acceptance

Use synthetic content and actual installed APKs. Retain source revision, APK digest, display dimensions, density, orientation, font scale and appearance with screenshots. Compare phone/tablet, light/dark and 200% text, exercise navigation, musical edits, refusal/cancel and storage results. Automated tests supplement actual visual inspection. TalkBack, external-keyboard operation, contrast measurements, physical-tablet musician readability and owner visual acceptance each require their own recorded evidence; a screenshot alone does not prove them.

Text scaling enlarges the key geometry and staff spacing with system font scale. The 88-key overview is a labelled, read-only orientation diagram. Save and Cancel remain outside the musical editor scroll area.

The native launch theme reuses ScoreMap's existing icon asset. Application preferences use selected buttons with explicit state; general application controls and containers have restrained, nearly square corners.

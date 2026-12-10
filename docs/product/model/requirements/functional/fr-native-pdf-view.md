---
id: FR-NATIVE-PDF-VIEW
type: functional-requirement
title: Read a complete PDF and retain the native workspace on rotation
status: draft
derived-from: [UC-PDF, UC-CONSULT, BR-PDF]
verification:
  - scenario: Open a portrait score on a native tablet in landscape and see all four edges of the page. Zoom, pan and restore the whole page.
  - scenario: Swipe horizontally at fit to turn pages, then swipe while zoomed to pan within the current page. Page controls remain reachable in either state.
  - scenario: Rotate the native app with a song or PDF open. Keep the active view and page, and lay out the content within the new window.
---

## Requirement

The native PDF viewer MUST fit the entire current page in the available viewport on open. The musician MUST be able to zoom in, pan inside the page, and return to a whole-page view. Page navigation controls MUST remain available when zoomed. Horizontal swipe turns pages at fit and pans the current page while zoomed.

The native workspace MUST retain the active view across device rotation. A PDF MUST retain its current page and adjust to the new viewport. Song and set content retain their existing storage and ownership semantics.

## Rationale

Musicians need to see the form at a glance and inspect notation without losing their place when they turn the tablet.

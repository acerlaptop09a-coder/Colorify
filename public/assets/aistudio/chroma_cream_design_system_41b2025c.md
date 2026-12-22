---
name: "Chroma Cream"
description: "Warm, tactile cream-grounded design system for a minimalist color swatch and palette studio app."
---

## Overview

Chroma Cream is a calm, tactile mobile color studio built around a clear cream canvas, puffy pure-white clay swatch surfaces, and warm espresso ink. Designed for designers and creators collecting and inspecting color codes, the interface strips away visual noise so each swatch and its technical code read with sculpted, gallery-like clarity.

The aesthetic is **Claymorphism** on a warm cream ground: soft, inflated 3D matte-clay surfaces, generous pillowy corner radii, dual inner highlights and underside shadows, and floating pill-shaped navigation.

## Colors

The palette pairs a clear warm cream ground (`surface`) with elevated pure-white swatch cards (`surface-container-lowest`) and deep espresso-brown ink (`on-surface`, `primary`).

- **Primary:** Warm espresso (`#443627` in light mode) used for active clay navigation pills, primary interactive states, and high-emphasis labels.
- **Surfaces:** Clear cream (`#FEF8F5`) forms the app background; `surface-container` (`#F3EDEA`) grounds outer clay cards, while `surface-container-lowest` (`#FFFFFF`) provides a neutral, true-white clay canvas for blank or active color swatches.
- **Outlines:** Soft clay lighting replaces harsh hairline borders; subtle `outline-variant` (`#D0C5BA`) is reserved for quiet internal dividers.

```yaml
colors:
  light:
    primary: "#443627"
    on-primary: "#FFFFFF"
    primary-container: "#5C4D3C"
    on-primary-container: "#D3BEA9"
    secondary: "#665D54"
    on-secondary: "#FFFFFF"
    secondary-container: "#EDE0D5"
    on-secondary-container: "#6C635A"
    tertiary: "#323944"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#49505B"
    on-tertiary-container: "#BBC2CF"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FEF8F5"
    on-background: "#1D1B1A"
    surface: "#FEF8F5"
    surface-dim: "#DFD9D6"
    surface-bright: "#FEF8F5"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F8F2EF"
    surface-container: "#F3EDEA"
    surface-container-high: "#EDE7E4"
    surface-container-highest: "#E7E1DE"
    on-surface: "#1D1B1A"
    surface-variant: "#EDE0D6"
    on-surface-variant: "#4D453E"
    outline: "#7F756D"
    outline-variant: "#D0C5BA"
    inverse-surface: "#32302E"
    inverse-on-surface: "#F6EFEC"
    inverse-primary: "#D8C3AD"
  dark:
    primary: "#D8C3AD"
    on-primary: "#3B2E1F"
    primary-container: "#5C4D3C"
    on-primary-container: "#D3BEA9"
    secondary: "#D0C4BA"
    on-secondary: "#362F28"
    secondary-container: "#4D453D"
    on-secondary-container: "#BFB3A9"
    tertiary: "#C0C7D4"
    on-tertiary: "#2A313B"
    tertiary-container: "#49505B"
    on-tertiary-container: "#BBC2CF"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#151312"
    on-background: "#E7E1DE"
    surface: "#151312"
    surface-dim: "#151312"
    surface-bright: "#3B3937"
    surface-container-lowest: "#0F0E0C"
    surface-container-low: "#1D1B1A"
    surface-container: "#211F1E"
    surface-container-high: "#2C2A28"
    surface-container-highest: "#373432"
    on-surface: "#E7E1DE"
    surface-variant: "#4D453E"
    on-surface-variant: "#D0C5BA"
    outline: "#998F86"
    outline-variant: "#4D453E"
    inverse-surface: "#E7E1DE"
    inverse-on-surface: "#32302E"
    inverse-primary: "#6C5C4A"
```

## Typography

Chroma Cream uses a three-role editorial pairing: **Bitter** for calm, grounded headlines, **Poppins** for clean UI labels and body copy, and **Spline Sans Mono** for exact color codes (`#FFFFFF`, `RGB`, `HSL`) with tabular alignment.

```yaml
typography:
  display-lg:
    fontFamily: "Bitter"
    fontSize: 40px
    fontWeight: 600
    lineHeight: 48px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Bitter"
    fontSize: 28px
    fontWeight: 600
    lineHeight: 34px
    letterSpacing: -0.25px
  headline-md:
    fontFamily: "Bitter"
    fontSize: 22px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: -0.2px
  title-md:
    fontFamily: "Poppins"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Poppins"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Poppins"
    fontSize: 14px
    fontWeight: 500
    lineHeight: 20px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Poppins"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.2px
  mono-md:
    fontFamily: "Spline Sans Mono"
    fontSize: 15px
    fontWeight: 500
    lineHeight: 22px
    letterSpacing: 0.4px
  mono-sm:
    fontFamily: "Spline Sans Mono"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0.3px
```

## Layout & Spacing

A mobile-first single-column layout anchored on a 4px base grid. Generous outer page margins (`20px`–`24px`) frame the main swatch card in the lower-middle viewport, leaving calm negative space above and a clear floating pill navigation dock at the bottom.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 16px
  gutter-lg: 24px
  gutter-xl: 32px
  section: 40px
  page-margin: 20px
```

## Elevation & Depth

Hierarchy is conveyed through **claymorphism**: soft, sculpted 3D matte surfaces with three-layer lighting instead of flat borders. Every clay card and pill combines a warm, diffused outer drop shadow (`0 18px 36px -10px rgba(68, 54, 39, 0.14)`), a bright top-left inner highlight (`inset 6px 6px 12px rgba(255, 255, 255, 0.85)`), and a warm bottom-right inner shadow (`inset -6px -6px 14px rgba(208, 197, 186, 0.55)`). Active espresso pills invert the inner highlight to a soft specular rim (`rgba(255, 255, 255, 0.22)`) over a deeper underside shadow.

## Shapes

Plump, pillowy clay geometry throughout. Outer clay cards use generous `32px` (`xl`) corners, nested inner white swatch cards step down to `24px` (`lg`) corners so radii stay concentric, and navigation docks and active tabs use full pill (`9999px`) rounding.

```yaml
rounded:
  sm: 12px
  DEFAULT: 16px
  md: 16px
  lg: 24px
  xl: 32px
  full: 9999px
```

## Motion & Micro-interaction

Motion is quiet and tactile. Tab switches in the bottom pill navigation and swatch updates respond within `150ms` using `ease-out` curves. Nothing loops or bounces unnecessarily.

```yaml
motion:
  state-change:
    duration: 150ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 240ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

Copy is minimal, factual, and quiet. Labels use sentence case or crisp single words (`Home`, `Saved`, `blank`). Color codes are always uppercase hex (`#FFFFFF`) in monospace, paired with concise format labels (`HEX`, `RGB`) without decorative filler.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Tabs** → `@components/tabs.html` — `tabs-horizontal`, `tabs-with-icon`
- **Typography** → `@components/typography.html` — `typography-display`, `typography-body`, `typography-label`

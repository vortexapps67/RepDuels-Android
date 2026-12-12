---
name: "RepDuels — Fine Art Athletic Gallery"
description: "Artistic gallery-grade athletic design system for RepDuels, pairing warm alabaster limestone (#F2EDE4), espresso charcoal (#171412), and terracotta vermilion (#B8401F) with Cormorant Garamond serif typography and a floating frosted-glass dock."
---

## Overview

RepDuels is styled as a **Fine Art Athletic Gallery**: a tactile, museum-monograph aesthetic that treats bodyweight discipline as kinetic sculpture. Warm alabaster and travertine surfaces, expressive **Cormorant Garamond** serif headlines, sculptural chiaroscuro photography, and a **floating frosted-glass bottom dock** replace generic dark-mode tech tropes.

- **Brand Personality:** Sculptural, poised, tactile, unhurried authority.
- **Target Audience:** Athletes who appreciate craft, discipline, and timeless editorial form.
- **Navigation Dock:** Destination screens use a floating frosted-glass pill dock (`backdrop-blur-xl`, translucent alabaster glass) anchored above the bottom edge.

## Colors

Warm **Alabaster** (`#F2EDE4`) and **Travertine** (`#E7E2D9`) stone grounds pair with **Espresso Charcoal** (`#171412`) ink and **Terracotta Vermilion** (`#B8401F`) primary actions, accented by **Stone Muted** (`#615E57`) and **Burnished Ochre** (`#9A6F28`).

```yaml
colors:
  primary: "#D9350B"
  on-primary: "#FFFFFF"
  primary-pressed: "#A82403"
  alabaster: "#F2EDE4"
  on-alabaster: "#171412"
  travertine: "#E7E2D9"
  espresso: "#171412"
  on-espresso: "#F2EDE4"
  espresso-surface: "#231F1C"
  espresso-border: "#3A342F"
  stone-muted: "#615E57"
  stone-border: "#D5CEC2"
  ochre: "#9A6F28"
  success: "#1F6B45"
  on-success: "#F7F3EC"
  error: "#BA1A1A"
  on-error: "#FFFFFF"
```

## Typography

An expressive, artistic editorial trio from Google Fonts: **Cormorant Garamond** (serif) for sculptural display headlines and rep counters, **Lato** for clean humanist body copy, and **Spline Sans Mono** with `tabular-nums` for ELO ratings, timers, and biometric readouts.

```yaml
typography:
  display-poster:
    fontFamily: "Cormorant Garamond"
    fontSize: 56px
    fontWeight: 700
    lineHeight: 54px
    letterSpacing: -1px
  display-poster-mobile:
    fontFamily: "Cormorant Garamond"
    fontSize: 32px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.5px
  display-lg:
    fontFamily: "Cormorant Garamond"
    fontSize: 44px
    fontWeight: 700
    lineHeight: 46px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Cormorant Garamond"
    fontSize: 30px
    fontWeight: 700
    lineHeight: 32px
    letterSpacing: -0.25px
  headline-lg:
    fontFamily: "Cormorant Garamond"
    fontSize: 36px
    fontWeight: 700
    lineHeight: 38px
    letterSpacing: -0.25px
  headline-lg-mobile:
    fontFamily: "Cormorant Garamond"
    fontSize: 26px
    fontWeight: 700
    lineHeight: 28px
    letterSpacing: 0px
  headline-md:
    fontFamily: "Cormorant Garamond"
    fontSize: 22px
    fontWeight: 700
    lineHeight: 26px
    letterSpacing: 0px
  title-lg:
    fontFamily: "Lato"
    fontSize: 18px
    fontWeight: 700
    lineHeight: 24px
    letterSpacing: -0.1px
  title-md:
    fontFamily: "Lato"
    fontSize: 15px
    fontWeight: 700
    lineHeight: 20px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Lato"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Lato"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  body-sm:
    fontFamily: "Lato"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0.1px
  mono-lg:
    fontFamily: "Spline Sans Mono"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0.25px
  mono-md:
    fontFamily: "Spline Sans Mono"
    fontSize: 13px
    fontWeight: 500
    lineHeight: 18px
    letterSpacing: 0.25px
  mono-sm:
    fontFamily: "Spline Sans Mono"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.5px
  label-lg:
    fontFamily: "Lato"
    fontSize: 14px
    fontWeight: 700
    lineHeight: 18px
    letterSpacing: 0.5px
  label-md:
    fontFamily: "Lato"
    fontSize: 12px
    fontWeight: 700
    lineHeight: 16px
    letterSpacing: 0.5px
  label-sm:
    fontFamily: "Spline Sans Mono"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.5px
```

## Layout & Spacing

Mobile-first `390px` gallery layout with generous `20px` margins, `16px`–`24px` breathing room, and bottom clearance for the floating frosted-glass dock.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 32px
  page-margin: 20px
```

## Elevation & Depth

Tactile gallery layering: warm alabaster paper ground (`#F2EDE4`) paired with travertine cards (`#E7E2D9`), fine `1px` stone borders (`#D5CEC2`), and frosted glass (`backdrop-blur-xl`) on floating navigation docks and HUD overlays.

## Shapes

Soft sculptural curves: `16px` (`DEFAULT`) and `24px` (`lg`) rounded gallery cards, `12px` (`sm`) inputs, and `9999px` (`full`) pill CTAs and glass dock.

```yaml
rounded:
  none: 0px
  sm: 12px
  DEFAULT: 16px
  md: 16px
  lg: 24px
  full: 9999px
```

## Motion & Micro-interaction

Poised, fluid transitions (`180ms` ease-out) on glass dock tabs, sculptural cards, and pill buttons.

```yaml
motion:
  snap:
    duration: 180ms
    delay: 0ms
    timingFunction: ease-out
  panel-enter:
    duration: 260ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

- **Tone of Voice:** Editorial, composed, athletic.
- **Numbers & Stats:** Always use `tabular-nums` in `Spline Sans Mono`.

## Components

- [badge](components/badge.html)
- [button](components/button.html)
- [card](components/card.html)
- [input-field](components/input-field.html)
- [typography](components/typography.html)

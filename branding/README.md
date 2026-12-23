# VeryPlace Brand Guide

## The Idea

The symbol is a **V** whose right arm is a seat. The ball rests in that seat, which is shaped exactly for it, and completes the letter.

The V is VeryPlace. The ball is anything that matters to you, in its very place.

**Tagline:** The very place for everything.

Write the name as **VeryPlace** in text. Only the wordmark is lowercase.

## Which File to Use

| Need | File |
|---|---|
| Website header, documents | `logo/logo-*` |
| Square or narrow spaces | `logo/logo-stacked-*` |
| Name without the symbol | `logo/wordmark-*` |
| Symbol without the name | `logo/icon-*` |
| App icon | `app-icon/app-icon.svg` or PNG (192, 512, 1024) |
| Android maskable icon | `app-icon/app-icon-maskable-512.png` |
| iOS home screen | `app-icon/apple-touch-icon.png` |
| Browser tab | `app-icon/favicon.svg`, `app-icon/favicon.ico` |
| Repository banner | `social/banner-light`, `social/banner-dark` |
| Link and repository previews | `social/social-preview.png` (1280 x 640) |
| Social profiles | `social/profile-avatar.png`, `social/profile-cover.png` |

Logo endings: `on-light` for light backgrounds, `on-dark` for dark backgrounds, `mono-black` and `mono-white` for one-color use. Prefer SVG. Use PNG where SVG is not supported.

## Color

| Name | Hex | Use |
|---|---|---|
| Cobalt | `#2438E0` | Primary: the V on light, buttons, links on light |
| Coral | `#FF7A59` | Accent: the ball, highlights, links on dark |
| Midnight | `#101642` | App icon and banner background, dark theme background, text on light and on Coral |
| Cloud | `#F4F5FF` | Light theme background, text on dark or Cobalt |
| Ice | `#DFE3FF` | Muted surfaces in the light theme |
| Deep | `#1C2560` | Surfaces in the dark theme |
| Indigo | `#252F72` | Muted surfaces in the dark theme |
| Slate | `#4A5180` | Secondary text on light |
| Haze | `#B4BCF0` | Secondary text on dark |

- Use Coral sparingly, for the one thing that matters most on a screen.
- Never put Coral text on a light background or on Cobalt, or white text on Coral. The contrast is too low.
- The brand has no gradients. Flat color keeps the symbol clear at every size.

`tokens.css` holds these colors with light and dark themes. The text and link pairs it defines meet WCAG AA contrast.

## Typography

| Role | Font | Weight |
|---|---|---|
| Headings | Bricolage Grotesque | 700 |
| Subheadings | Bricolage Grotesque | 500 |
| Body and interface | Figtree | 400, 500, 600 |

Both are free under the SIL Open Font License. Text in the logo files is converted to shapes, so no font is needed to view them.

Suggested sizes in px: 48, 36, 28, 22, 18, 16, 14. Set headings slightly tight (`-0.02em`) and body text at normal spacing.

## Logo Rules

- **Clear space:** keep at least the ball's width free on every side.
- **Minimum size:** 90 px wide for the full logo, 16 px for the favicon.
- In the horizontal logo, the symbol stands on the text baseline and matches the height of the letter "l".
- Do not recolor, rotate, stretch or outline the logo, or add shadows.
- Do not move the ball or take it out of its seat.

## Visual Language

- **Icons:** Lucide outlines, with rounded ends and one stroke width.
- **Large graphics:** the symbol, enlarged and cropped at an edge, is the only decoration needed.
- **Motion:** the ball may settle into its seat once, such as on first load or when something is saved.

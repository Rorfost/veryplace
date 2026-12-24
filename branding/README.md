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

The brand has four colors. They never change.

| Name | Hex | Use |
|---|---|---|
| Cobalt | `#2438E0` | Primary: the V, and on light also buttons and links |
| Coral | `#FF7A59` | Accent: the ball |
| Midnight | `#101642` | The name in the logo on light, app icon and banner background, text on Coral |
| Cloud | `#F4F5FF` | The V and the name on dark |

- Use Coral sparingly, for the one thing that matters most on a screen.
- Never put Coral text on a light background or on Cobalt, or white text on Coral. The contrast is too low.
- The brand has no gradients. Flat color keeps the symbol clear at every size.

### Themes

The app has a light and a dark theme. The user changes it with one button. Until then, the app uses the theme of the device. Around the brand colors, both use calm blue-gray tones, so the user's own content stands out.

| Use | Token | Light | Dark |
|---|---|---|---|
| Page | `--vp-bg` | `#FAFBFD` | `#0E101B` |
| Inputs and surfaces on the page | `--vp-surface` | `#FFFFFF` | `#161926` |
| Quiet buttons and areas | `--vp-surface-muted` | `#EFF1F7` | `#212534` |
| Dialogs and toasts | `--vp-overlay` | `#FFFFFF` | `#1A1D2B` |
| Text | `--vp-text` | `#12152B` | `#ECEEF6` |
| Second text | `--vp-text-muted` | `#565C78` | `#A2A8C0` |
| Links and focus | `--vp-link`, `--vp-focus` | Cobalt | `#9DABFF` |
| Lines between parts | `--vp-line` | `#DFE2EC` | `#2B3042` |
| Border of an input | `--vp-field` | `#858BA6` | `#6B7290` |
| Main button | `--vp-primary` | Cobalt | `#485CEE` |
| Button that deletes | `--vp-danger` | `#B91C35` | `#D0304A` |
| Error | `--vp-error` | `#B91C35` | `#FF8F9D` |
| Success | `--vp-success` | `#0B6B3C` | `#66D99A` |
| Warning | `--vp-warning` | `#854D00` | `#F2BD55` |
| Information | `--vp-info` | `#1F4FBF` | `#8AB8FF` |

- Cobalt is too dark for buttons in the dark theme, so they use a lighter shade of it.
- Each message color also has a `-soft` color, for the background of the message.
- Never use only a color to say something. Add an icon or words.

### Blocks

A block is a large flat area in one color, such as a tile or a whole part of the home page. Blocks are for the home page and the account pages. The app itself stays calm, so the user's own content stands out. There, only tiles and the full menu on a phone are blocks.

| Block | Token | Light | Dark |
|---|---|---|---|
| Cobalt | `--vp-cobalt` | Cobalt | Cobalt |
| Ink | `--vp-ink` | Midnight | `#1B2258` |
| Sky | `--vp-sky` | `#CBD4FF` | `#2C3787` |
| Mist | `--vp-mist` | `#E8EBFA` | `#181C33` |
| Peach | `--vp-peach` | `#FFD5C8` | `#4A2A3A` |
| Coral | `--vp-accent` | Coral | Coral |

- Use Coral for at most one block on a screen, for the thing that matters most.
- Every block has its own text color, such as `--vp-on-sky`.

`tokens.css` holds all colors. A frontend test checks that text has a contrast of at least 4.5:1, and that buttons, inputs and focus lines have at least 3:1 (WCAG AA).

## Typography

| Role | Font | Weight |
|---|---|---|
| Headings | Bricolage Grotesque | 700 |
| Subheadings | Bricolage Grotesque | 500 |
| Body and interface | Figtree | 400, 500, 600 |

Both are free under the SIL Open Font License. Text in the logo files is converted to shapes, so no font is needed to view them.

Sizes in px: 48, 36, 28, 22, 18, 16, 14. The large words on the home page and the account pages grow with the window. Load Bricolage Grotesque with its optical size (`opsz`), which makes large letters narrower. Set headings slightly tight (`-0.02em`) and body text at normal spacing.

## Logo Rules

- **Clear space:** keep at least the ball's width free on every side.
- **Minimum size:** 90 px wide for the full logo, 16 px for the favicon.
- In the horizontal logo, the symbol stands on the text baseline and matches the height of the letter "l".
- Do not recolor, rotate, stretch or outline the logo, or add shadows.
- Do not move the ball or take it out of its seat.

## Visual Language

- **Icons:** Lucide outlines, with rounded ends and one stroke width.
- **Tiles:** squares without a gap between them, each with one simple drawing. A tile shows one kind of thing, such as a note, a task or a link.
- **Full stop:** the ball of the logo ends a large heading. It is Coral, and Cobalt on a Coral block.
- **"You are here":** the ball also marks the open page in every menu. On a desktop it is the full stop after the word. On a tablet and a phone it lies on the line of the menu. Next to the name of the user, "Profile" always has it after the word. Use no other mark for this.
- **Motion:** the ball may drop into its place once, when the heading appears. A drawing on a tile moves only to show what it does, such as a lock that opens. Nothing moves for users who want less motion.
- **Shape:** corners are 8 px for buttons and inputs, and 12 px for dialogs and toasts. Tiles and blocks have no round corners. Only switches and progress bars are fully round.
- **Shadow:** only for things that float above the page. No blur or glass effects.

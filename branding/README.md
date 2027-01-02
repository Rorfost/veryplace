# VeryPlace Brand Guide

## The Idea

Notes, tasks, links and files are the leaves of one fan, and each leaf is a sheet of paper. One point holds them all, and that point is the **very place**. When the fan is open, everything is easy to reach, and the leaves make the V of VeryPlace.

The leaf at the front has a folded corner and two lines of text, so people see at once that these are sheets.

**Tagline:** The very place for everything.

Write the name as **VeryPlace** in text. Only the wordmark is lowercase.

## Which File to Use

| Need | File |
|---|---|
| Website header, documents | `logo/logo-*` |
| Symbol without the name | `logo/symbol-*` |
| Name without the symbol | `logo/wordmark-*` |
| App icon | `app-icon/app-icon.svg` or PNG (192, 512, 1024) |
| Android maskable icon | `app-icon/app-icon-maskable-512.png` |
| iOS home screen | `app-icon/apple-touch-icon.png` |
| Browser tab | `app-icon/favicon.svg`, `app-icon/favicon.ico` |
| Repository banner | `social/banner-light`, `social/banner-dark` |
| Link and repository previews | `social/social-preview.png` (1280 x 640) |
| Social profiles | `social/profile-avatar.png`, `social/profile-cover.png` |

`on-light` is for light backgrounds. `on-dark` is for dark backgrounds. Prefer SVG. Use PNG where SVG is not supported.

## Logo Rules

- The leaves have two sets of colors: `on-light` and `on-dark`. The light set has Ink at the back and Ultramarine at the front. The dark set has Paper at the front. The folded corner is `#AAB6FF` in both. Use no other colors.
- **Clear space:** keep at least half the height of the symbol free on every side.
- **Minimum size:** 90 px wide for the full logo, 16 px for the favicon.
- The app icon shows the fan on Navy. The favicon has no lines of text and no shades, because they are not clear at that size.
- Do not rotate, stretch or outline the logo. Do not add shadows or gradients, and do not change the number of leaves.
- Do not put anything else on the leaves of the logo. In the interface, the large fan may have icons (see [Visual Language](#visual-language)).

## Color

Cool blues from deep navy to light ice. One color is for actions, one marks a thing, and one light tint is for large areas.

| Name | Hex | Use |
|---|---|---|
| Navy | `#1A2360` | The app icon and the QR codes. Never an area of a page |
| Sky | `#D9E2FF` | Large areas in the light theme: the menu, next to a login, the top of the home page |
| Ink | `#141B41` | Text on light, text on Ice |
| Ultramarine | `#3048DC` | The color for actions: main button, links, focus |
| Periwinkle | `#6F83FF` | A leaf of the logo. Not for text |
| Ice | `#8FDCF5` | The marker: words that a search found, the tile of a user without a photo |
| Paper | `#F4F6FF` | Text and the open page of the menu in the dark theme |

- Use Ice like a real marker: for one or two things on a screen, never for large areas or for text on a light background.
- Every kind of thing (note, task, file, ...) has its own **icon**, not its own color. So the look stays calm, also with many kinds of things.
- The colors of the leaves give rhythm, but they have no meaning.
- The brand has no gradients.

### Themes

The app has a light and a dark theme. The user changes it with one button. Until then, the app uses the theme of the device. The light theme is bright and airy: white, with one light tint, Sky. The dark theme is almost black, with a small cool tint. Blue is only for actions, links and the leaves there, never for an area. Both follow the same rule: one color for the page, one tint of it for large areas, and blue for what somebody can do. Both have the same leaves, so both are clearly VeryPlace.

| Use | Token | Light | Dark |
|---|---|---|---|
| Page | `--vp-bg` | `#F5F7FD` | `#0D0F14` |
| Inputs and surfaces on the page | `--vp-surface` | `#FFFFFF` | `#15181F` |
| Quiet buttons and areas | `--vp-surface-muted` | `#E8ECFA` | `#1E222B` |
| Menus, dialogs and toasts | `--vp-overlay` | `#FFFFFF` | `#1A1D25` |
| Large areas | `--vp-sky` | `#D9E2FF` | `#12151C` |
| Text | `--vp-text` | Ink | `#ECEEF4` |
| Second text | `--vp-text-muted` | `#525B80` | `#A6ACBB` |
| Links | `--vp-link` | `#2A3FC9` | `#A9B6FF` |
| Lines between parts | `--vp-line` | `#D5DCF1` | `#272B36` |
| Border of an input | `--vp-field` | `#7781A8` | `#747C8F` |
| Focus | `--vp-focus` | Ultramarine | Ice |
| Main button | `--vp-primary` | Ultramarine | `#5468F0` |
| Something that is chosen, place behind an icon | `--vp-soft` | `#DBE2FF` | `#262C44` |
| Button that deletes | `--vp-danger` | `#BD2440` | `#D0405B` |
| Error | `--vp-error` | `#B3203B` | `#FF9DAE` |
| Success | `--vp-success` | `#0F6A55` | `#7CDCC2` |
| Warning | `--vp-warning` | `#7C4C00` | `#F2C374` |
| Information | `--vp-info` | `#1C5A8F` | `#93CDF5` |

- Each message color also has a `-soft` color, for the background of the message.
- Never use only a color to say something. Add an icon or words.

### Large areas

A tinted area is the frame of the product: the menu of the app, the side of the account pages, and parts of the home page. The content of the user is never on it. The tint is Sky in the light theme. In the dark theme, it is only a little lighter than the page.

Give the area `data-field="brand"`. Then every color name inside it has the right value, in both themes. Buttons, inputs and links need no change. The logo is `on-light` in the light theme and `on-dark` in the dark theme, also in these areas.

`tokens.css` holds all colors. A frontend test checks both themes, also in large areas: text has a contrast of at least 4.5:1, and buttons, inputs and focus lines have at least 3:1 (WCAG AA).

## Typography

| Role | Font | Weight |
|---|---|---|
| Headings and large words | Familjen Grotesk | 700 |
| Text, labels, buttons, menus | Atkinson Hyperlegible Next | 400, 500, 600 |

Familjen Grotesk has wide, open letters and gives the brand its voice. Atkinson Hyperlegible Next was made to be easy to read. In it, `l`, `1`, `I`, `0` and `O` never look the same. This helps with links, codes, usernames and passwords.

Both are free under the SIL Open Font License. Text in the logo files is converted to shapes, so no font is needed to view them.

The home page and the pages around the login have larger words, because they say hello. They have `data-roomy`. All other pages are for work.

| Class | Home and login | All other pages | Use |
|---|---|---|---|
| `text-6xl` | 44 to 78 px | the same | First words of the home page |
| `text-5xl` | 38 to 64 px | 30 to 44 px | Titles of its parts, a message in place of a page |
| `text-4xl`, `text-3xl` | 48, 36 px | 30, 26 px | Title of a page |
| `text-2xl`, `text-xl` | 28, 22 px | 22, 18 px | Title of a part, a dialog or a group |
| `text-lg` | 18 px | 17 px | First paragraph |
| `text-base` | 16 px | 15 px, on a phone 16 px | Text, labels, buttons and inputs |
| `text-sm` | 14 px | 13 px, on a phone 14 px | Help text and details. Only a code, a key or the name of an icon may be smaller |

- Headings are slightly tight (`tracking-tight`) and never in capital letters only.
- Lines of text have at most 65 to 75 letters.
- Write numbers that change or stand below each other with `tabular-nums`.

## Visual Language

The leaves of the logo have a meaning everywhere:

| What you see | What it says | Component |
|---|---|---|
| The large fan | Everything is in one place. Next to a form, it opens a little more with every part that is right, and the leaf of the field in use stands out | `Fan` |
| A leaf stands on a line. Like every single leaf, it has a folded corner | It is here: saved, turned on | `Shelf`, `Leaf` |
| A gray leaf looks out from behind the line | There is nothing here yet | `Leaf` with `position="low"` |
| A leaf lies on its side | Something is broken | `Leaf` with `position="fallen"`, `Message` with `isBroken` |
| One item in a menu has the color of the front leaf | You are here | `bg-leaf-4` |

- **The large fan** is for the first and the last part of the home page and for the account pages. One screen never has two of them. It has an icon or a letter on every leaf. It is never narrower than the logo, and only a little wider when everything in the form is right. On a phone, it looks out from behind the form.
- **The account pages** have a few large words next to the form, up to 18 letters, so they stay on one line. The forms to log in and to sign up fit on a small laptop and on a phone without scrolling.
- **The large logo** is at the end of the home page, as wide as the page. Its leaves open once, when the visitor gets there.
- **The large sheet** comes up after a login and becomes the next page. Use it only when a new part of the product opens.
- **On a phone,** a small Ultramarine mark at the edge of the bar shows the open page. In the app, menus come up as a sheet from the bottom (`PhoneSheet`): the pages as tiles, and the account as rows in groups.
- **Icons:** Lucide outlines with one stroke width. In a list, use `IconBox`. The icons for notes, tasks and the other things are in `components/item-kinds.ts`.
- **Shape:** corners are 8 px for buttons and inputs, and 12 px for areas, menus and dialogs. Only switches and progress bars are fully round.
- **Calm controls:** a page for work has one main button. The others are `outline` or `ghost`. A filter above a list has no box (`ChoiceGroup` with `look="quiet"`, `FilterMenu`), and the order of a list is one menu at the end of the row. A search is filled and has no line. Only the input of a form has a clear line.
- **Space before boxes:** separate parts with space and one thin line. Use a box with a border only for something that is one unit, such as a form or a preview.
- **Shadow:** only for things that float above the page, and for the product preview. No blur or glass effects.
- **Motion:** 150 to 300 ms for the answer to a click. The fan opens once, and leans a little to the mouse. A leaf comes up when its thing is saved. In the row of leaves on the home page, the one under the mouse stands up and the others make way. Nothing moves without a reason, and nothing moves for users who want less motion.

## QR Codes

The backend draws our QR codes (`sharing/internal/qrcodes`). They look the same in both themes, because readers need dark squares on white.

- The squares are Navy and melt together. The three eyes are Navy with an Ultramarine center. The small app icon is in the middle.
- Keep the white border. Never put the code on Navy without it, and never change its colors.
- Print it at least 2.5 cm wide. Use the SVG for printing.
- The backend has its own copy of the leaves from `app-icon/favicon.svg`. When the logo changes, change `AppIcon.java` too.

## When VeryPlace Grows

New parts must fit in without a new design. These rules make that possible:

- **A new page:** one line in `menu-pages.ts` puts it into every menu, with an icon and one word. The menu on the left scrolls. The bar on a phone always shows the first 4 pages, and "Menu" has all of them.
- **More than about 8 pages:** put them into groups with a small title in the menu on the left, such as "Your things" and "Sharing". Do not add a second menu.
- **A new kind of thing:** add its icon in `components/item-kinds.ts`. Do not give it a color.
- **A list:** rows with an `IconBox`, a title, one line of details and a thin line between them. The date or the size is on the right.
- **An empty page:** a line with a low leaf, one sentence, and the button that adds the first thing.
- **Charts:** use the main button color and other shades of it for the data, and Ice only for the one value that matters. Always write the numbers too.
- **The admin pages:** the same parts and the same colors. Say "Admin" in words in the menu.

Turn on developer mode (7 taps on the version in the settings) and open `/developers/design` to see all parts in both themes.

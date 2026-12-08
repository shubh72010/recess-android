# Design notes

## References studied

| Source | URL | What was taken |
|---|---|---|
| Dribbble — school canteen / food ordering tags | https://dribbble.com/tags/food-ordering-app | Category chips above a card list, price as the boldest element on an item row, per-item quick add |
| Swiggy / Uber Eats ordering flow (product patterns) | https://www.swiggy.com , https://www.ubereats.com | Bottom tab order (browse → orders → cart → profile), a persistent cart affordance with count, checkout as a review screen with one primary CTA |
| Material 3 Expressive guidance | https://m3.material.io | Type scale and weights, filled/tonal containers for status, switches for availability, 48dp+ touch targets |
| Awwwards editorial sites (typography/spacing style) | https://www.awwwards.com | Tight negative tracking on large headings, generous whitespace, paper-warm background instead of pure white |

Not copied: no layouts, assets, illustrations or brand colours were reproduced. The screens are
native Compose built from Material 3 primitives. Dribbble/Framer were used as pattern references
only (Framer template galleries were checked for layout ideas; nothing was embedded or cloned).

## Visual direction

Warm paper + deep canteen green + burnt saffron. Flat surfaces, 1px outlines on token cards,
no gradients, no glass, no oversized radii.

**Colour (light / dark)**

| Token | Light | Dark |
|---|---|---|
| primary | `#17604A` | `#7CD6B2` |
| primaryContainer | `#CBEBDC` | `#1B4B39` |
| secondary (accent) | `#9A5A12` | `#F0BE76` |
| secondaryContainer | `#F7E3C4` | `#5A3B12` |
| background | `#FAF6EF` | `#101312` |
| surface | `#FFFDF9` | `#151917` |
| surfaceVariant | `#EFE9DE` | `#232825` |
| outline | `#D5CEC0` | `#3C4340` |
| error | `#A3372E` | `#F2B8B2` |

**Typography** — platform sans-serif (Roboto on device), no font files shipped.
Display 32sp/600 with -0.6sp tracking, headline 26sp/600, title 16–19sp/600,
body 14–16sp/400, labels 11–12sp/600 with slight positive tracking. Monospace only for
collection codes, so a code reads as a code.

**Components**
- Item detail: size chips (6 per row) for sized items; the primary CTA stays disabled as
  "Choose a size" until one is picked, then shows the priced "Add" action.
- Food and uniform rows: 58dp category tile with a tinted background and a category glyph, name in
  title weight, two-line description, price bold. The tile replaces photography: offline, instant,
  consistent. Quick add is hidden for sized items so a size is never guessed.
- Availability: pill in primary container, or error container when sold out.
- Order status: pill colour-coded by stage (placed = tertiary, preparing = saffron,
  ready = green, collected = neutral, cancelled = error).
- Collection code: bordered `surfaceVariant` card, monospace, letter-spaced.
- Buttons: 52dp primary CTAs at the bottom of the screen, 48dp outlined destructive actions.
- Empty, loading and error states exist on every list/booked flow.

## Navigation

Single activity, per-role `NavHost`, role-specific `NavigationBar`:

- Student: Home · Menu · Orders · Profile
- Parent: Menu · Orders · Cart · Profile
- Staff: Dashboard · Orders · Menu · Reports · Profile

Pushed screens (item, order, cart, checkout, confirmation, availability, edit item) hide the bar
and carry a back arrow, so the primary action always gets the full height.

## Motion

No decorative animation. Only Material defaults (ripple, switch, chip, nav indicator, progress
spinner) plus the payment button's inline progress state. The design is static by intent: a
cafeteria app used while queueing benefits from predictable, instant feedback.

## Deliberate decisions

- Uniforms live in the same catalogue as food, with a per-item size list and a distinct glyph,
  instead of a second store flow: one cart, one checkout, one collection-code path.
- No hero photography and no image loading library: the app must work entirely offline and the
  seed has no licensed photos.
- Categories use chips rather than a horizontal image carousel — faster to scan at a counter.
- Staff availability is inline switches on the menu list *and* a dedicated availability board,
  because both are useful at different moments.

# UI design system

How the screens get the look of the UI design guidelines (D-083). Golden rule: every screen
should feel like part of the same aquarium game. The aquarium itself (water, fish, food,
bubbles, dirt) and the art of the games' sea scenes are artwork and keep their own colors.

## Where things live

| What | Class | Use it for |
|---|---|---|
| Design tokens | `core/ui/UiTheme` | every color, text size, radius and animation time |
| Widget styles | `core/ui/UiSkin` | labels, buttons, text fields, toast; `rounded`, `card`, `panel` drawables |
| Rounded shapes | `core/ui/RoundedShapes` | anti-aliased nine-patches drawn in code (used by `UiSkin`) |
| Typeface | `core/ui/UiFonts` | Nunito Sans when baked, else Poppins Bold (see below) |
| Big / sized text | `core/ui/SharpFont` | numbers, card titles, games texts at any pixel size |
| Reduce motion | `core/ui/UiMotion` | `-Dakvaryum.reducedMotion=true` skips decorative animations |

A screen never writes its own hex value for something the tokens name.

## Colors

| Token | Hex | Meaning |
|---|---|---|
| `PRIMARY` | `#299FD8` | primary buttons, selection |
| `PRIMARY_DARK` | `#176B9C` | pressed buttons, top bars, secondary button text |
| `BACKGROUND` | `#EAF7FC` | ground of every screen outside the aquarium |
| `ACCENT` | `#FFAA65` | coral: toggle "on", energy, the one action that must stand out |
| `REWARD` | `#FFD46F` | presents, coins, "Collect", reward chips |
| `SUCCESS` | `#68C99A` | right answers, approved tasks |
| `TEXT` | `#24465D` | all text on light ground |

Derived tokens (`TEXT_SOFT`, `BORDER`, `SURFACE`, `WARNING`, `SUCCESS_TEXT`, `REWARD_TEXT`,
`SCRIM`, `GLASS`, ...) are documented in `UiTheme`. Text tokens reach at least 4.5:1 on white and
on `BACKGROUND`.

## Buttons

`BaseScreen.button(text, style, action)` with one of:

| Style | Look | When |
|---|---|---|
| `"default"` | ocean blue, white text | the main action of a screen (one per screen) |
| `UiSkin.SECONDARY` | white, blue border | Back, Cancel, Skip, Show, digit keys, Quit |
| `UiSkin.REWARD` | yellow | collecting a reward; "Trophies" while presents wait |
| `UiSkin.ACCENT` | coral | a confirmation that must stand out (Delete forever, Yes, sign out) |
| `UiSkin.TOGGLE` | white, coral while on | Feed, Remember me |

Every style has hover, pressed (darker, label moves down 2 px), disabled and keyboard-focus
looks. Disable with `button.setDisabled(true)`; do not fade the button with its alpha.

## Text

- Label styles: `"default"` (body, navy), `UiSkin.TITLE`, `UiSkin.HEADING`, `UiSkin.SOFT` (hints),
  `UiSkin.LIGHT` / `UiSkin.TITLE_LIGHT` (white).
- libGDX **multiplies** `label.setColor(...)` with the style color. A label that gets its own color
  must use `UiSkin.LIGHT` (white) as its style, otherwise the color comes out dark.
- `label.setFontScale` is **absolute** in libGDX. Never pass a number; use
  `UiSkin.bodyScale(skin, UiTheme.TEXT_SMALL)` or `SharpFont.scaleFor(skin, px)`.
- Sizes: `TEXT_SMALL` 19, `TEXT_BODY` 24, `TEXT_HEADING` 30, `TEXT_TITLE` 42. Nothing smaller.

## Cards and panels

- `UiSkin.card(skin)`: white, radius 24, soft shadow, padding included. For forms, lists, modals.
- `UiSkin.rounded(skin, color[, radius])`: flat rounded box: chips, list rows, tiles.
- Modals: a full-screen table with `UiTheme.SCRIM`, a `card` in the middle (see `SignInScreen`).
- Over the aquarium or a picture: `UiTheme.GLASS` (light) for status, `PRIMARY_DARK` at 88 % for titles.

## Nunito Sans

The guidelines ask for Nunito Sans. The game uses baked bitmap fonts, so the font files are made
once:

```
python tools/bake_font.py NunitoSans-Regular.ttf assets/fonts/nunito-sans-regular
python tools/bake_font.py NunitoSans-Bold.ttf    assets/fonts/nunito-sans-bold
```

Download the font from Google Fonts (free, OFL). For the variable font file add `--weight 400`
and `--weight 700`. Needs Python 3 and Pillow. `UiFonts` uses the files as soon as they exist
(regular for body text, bold for headings and buttons); until then Poppins Bold is used for all
text.

## Checking a change

Start the game and look at the main screen, Tasks, Profile, the parent area and one game in a
1280 x 720 window and in a 4:3 window. New screens extend `BaseScreen` and get the light
background, toast and button styles without extra code.

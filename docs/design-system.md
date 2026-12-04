# Color Link Design System — Neon Glass, Matured

## Design direction

Color Link uses the **Neon Glass, Matured** design language:

- Deep space background (`Ground` `#060A18`) with a multi-layered ambient aurora (Violet, Cyan, Pink)
- Real backdrop blur glass surfaces (`GlassSurface` powered by Haze)
- Vivid glowing neon paths and gem dots
- Typography powered by **Space Grotesk** (headings and numbers) and **Inter** (body and labels)

## Color tokens

| Token | Hex / Value | Usage |
|---|---:|---|
| `Ground` | `#060A18` | Deep screen background under aurora |
| `TextStrong` | `#FFFFFF` | Primary high-emphasis text |
| `Text` | `#E8ECFA` | Regular body copy |
| `TextMuted` | `#A3ACC9` | Secondary text, captions, subtitles |
| `TextFaint` | `#8E97B5` | Inactive labels, disabled hints |
| `AccentTop` | `#8FB2FF` | Primary button top gradient stop |
| `AccentBottom` | `#4D7CFF` | Primary button bottom gradient stop |
| `AccentGlow` | `rgba(77, 124, 255, 0.45)` | Primary button glow shadow |
| `Lavender` | `#CDB8FF` | Pack name overlines, NEW badges |
| `Positive` | `#8FEA9A` | High scores, Link IQ gains, completed ticks |
| `Gold` | `#FEDC34` | Coins, stars |
| `WellColor` | `rgba(3, 6, 20, 0.55)` | Grid cell wells |

## Gameplay color tokens

| Gameplay color | Hex | Glow |
|---|---:|---|
| Red | `#FD1E16` | `rgba(253, 30, 22, 0.55)` |
| Blue | `#5172FA` | `rgba(81, 114, 250, 0.55)` |
| Cyan | `#50DFFC` | `rgba(80, 223, 252, 0.55)` |
| Purple | `#B57CE7` | `rgba(181, 124, 231, 0.55)` |
| Green | `#70CC75` | `rgba(112, 204, 117, 0.55)` |
| Yellow | `#FEDC34` | `rgba(254, 220, 52, 0.55)` |
| Orange | `#FC982C` | `rgba(252, 152, 44, 0.55)` |
| Pink | `#F952B5` | `rgba(249, 82, 181, 0.55)` |
| White | `#F2F3F7` | `rgba(242, 243, 247, 0.55)` |
| Brown | `#9B765B` | `rgba(155, 118, 91, 0.55)` |

## Typography

- **Space Grotesk** (500, 600, 700): Headings, display titles, card titles, and tabular numbers (`tnum`).
- **Inter** (400, 500, 600, 700): Body copy, buttons, badges, and uppercase labels.

| Style | Font | Size | Line height | Weight | Usage |
|---|---|---:|---:|---:|---|
| `displayLg` | Space Grotesk | 36sp | 40sp | 700 | Big title, splash |
| `headlineLg` | Space Grotesk | 26sp | 30sp | 700 | Section title |
| `headlineMd` | Space Grotesk | 21sp | 26sp | 700 | Card title |
| `titleMd` | Space Grotesk | 17sp | 22sp | 700 | Medium title |
| `bodyLg` | Inter | 15sp | 22sp | 500 | Body text |
| `bodyMd` | Inter | 13.5sp | 19sp | 400 | Secondary body |
| `labelLg` | Inter | 13sp | 17sp | 600 | Buttons |
| `labelSm` | Inter | 11sp | 14sp | 600 | Uppercase label (+1.4 tracking) |
| `number` | Space Grotesk | - | - | 700 | Tabular numbers (`tnum`) |

## Core Glass Components

### `AuroraBackground`

Living space background featuring 3 blurred radial gradient orbs (Violet, Cyan, Pink) and a fading dot matrix grid at the top. Provides `LocalHazeState` and applies `hazeSource`.

### `GlassSurface`

Universal frosted glass building block. Layers:
1. Ambient/Spot shadow (`rgba(2, 5, 18, 0.75)`)
2. Haze backdrop blur (24dp blur radius, 4% noise)
3. Sheen gradient fill (160° angle, white α 0.11 → 0.05 → 0.03)
4. Vertical gradient border (white α 0.28 → α 0.08)
5. Interactive press scaling (0.98x)

### `PrimaryGlowButton`

Primary action button (58px height, 20px radius). Uses `AccentGradient` with a 1px top inner highlight line and a blue glow shadow (`#4D7CFF` α 0.45).

### `GlassButton` & `GlassIconButton`

Secondary action buttons built on `GlassSurface`. `GlassButton` is 50px height with 18px radius; `GlassIconButton` is 44×44px with 15px radius.

### `CurrencyPill`

Glass pill for displaying coin and hint counts (34px height, full pill shape). Features a custom two-ring gold `CoinIcon` and cyan bulb hint icon.

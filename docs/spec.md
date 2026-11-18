# Fandia — spec and design guide

Status: draft v1, 2026-11-17. This is the source of truth; change it before changing direction in code.

## 1. Product

Fandia is a personal practice companion for the Georgian panduri (ფანდური). Its first user is a former professional player coming back to the instrument, so it favours quick refreshers over slow lessons.

Principles:
- Learn by playing: every screen ends in something you play.
- Four tabs, no clutter. A feature that doesn't help you play this week waits.
- Works fully offline. No account, no server, no ads, no analytics.
- Georgian heritage through craft (materials, proportion, script), never folk costume.

## 2. Instrument model

| Item | Value |
|---|---|
| Strings | 3, numbered as the player holds the instrument: 1 = bottom, 2 = middle, 3 = top. Diagrams draw them the same way (string 3 on top). |
| Default tuning | string 1 = E, string 2 = C#, string 3 = A (an A major triad) |
| Reference | A = 440 Hz (A4) |
| Pitches | string 1 (bottom) E4 330 Hz · string 2 (middle) C#4 277 Hz · string 3 (top) A3 220 Hz. Checked on the user's panduri on 2026-11-18: middle read C#4; the bottom string at E3 was slack and sounded bad; the top string at F4 was near its limit. Equal-gauge strings keep the three within a fifth. Sources give note names only, no octaves. |
| Sources | "Classic three-string, from below E–C#–A" ([hangebi.ge](https://www.hangebi.ge/geo/panduri.html), [dzeglebi.ge](https://www.dzeglebi.ge/statiebi/xelovneba/fanduri.html)); folk tuning G–A–C ([polyphony.ge](https://polyphony.ge/en/georgia/georgian-traditional-music/musical-instruments/)). Chromatic frets date from K. Vashakidze, 1934. Three equal nylon strings: ლარი, ძალი, ალკა. Tune by ear with the 12th-fret octave. |
| Frets | ~16, chromatic (1 fret = 1 semitone); diagrams show frets 0–7 |

Notes are stored as MIDI numbers, so tuning is just three numbers and can become a setting later.

## 3. Features (v1)

Bottom navigation, in this order: **Learn · Chords · Songs · Tune**. Learn opens first.

### Learn: refresher path
A short sequence of units. Each unit is a few steps, and each step ends in a playable exercise.
1. Tune up (links to Tune)
2. Chord shapes: the core chords, tap to hear
3. Changes: switch between chord pairs in time with the metronome
4. Strum patterns: the main patterns, animated, with metronome
5. First songs: the easy song list

- A "next step" card is always on top.
- Any step can be marked **"I remember this"** to skip ahead.
- Progress is saved on the device.

### Chords
- A grid of chords. Open one to see a large diagram with fingering.
- Tapping plays it, as a strum or one string at a time.
- Shows practice pairs: the chords it's most often changed with. These are derived from the songs, so they arrive with M3.
- Each chord stores `verified`. Unverified shapes show a small "not checked" mark until the user confirms them.

### Songs
- A list of songs, with Georgian title first.
- The song screen shows lyrics with chords above the words, and the strum pattern and tempo at the top.
- Auto-scroll with an adjustable speed, plus a metronome toggle.
- Tapping a chord name plays it.

### Tune
- A microphone tuner showing the note, cents off (−50…+50) and a needle.
- Shows which of the three strings is closest.
- A reference tone for each string, for tuning by ear.

### Shared: strum lane and metronome
- The strum lane is a row of beats with down/up strokes. The active beat lights up.
- The metronome covers 40–200 bpm, with an accented first beat.
- Both are used inside Learn and Songs; neither is a separate tab.

### Out of scope for v1
Accounts, sync, cloud, social, streaks/gamification, video, play-along scoring, AI feedback, song editor UI, monetization.

## 4. Content

Bundled JSON in `app/src/main/assets/content/`. Adding a song means editing data, not code.

```jsonc
// chords.json
{ "id": "d", "name": "D", "shapes": [[5, 5, 5], [2, 1, 0]], "verified": false }
// shapes: fret triples for strings 1..3 (0 = open); the first is the main shape, the rest are shown as "another way".
// Shapes follow the hangebi.ge chord charts (https://www.hangebi.ge/geo/panduri_chords.html), which draw A on top and E at the bottom:
//   major = one finger across all strings at the root's fret on the A string (B 2, C 3, D 5, E 7, F 8, G 10, A 12);
//   minor = the same with the middle string one fret lower (e.g. Bm [2,1,2]);
//   plus the chart's other inversions and its "frequently used" shapes (D [2,1,0], G [3,1,2], Dm [1,1,0]).
// Chords taken from the charts count as verified; E7 [0,1,2] is not on the site and stays unverified.

// patterns.json
{ "id": "basic-68", "meter": "6/8", "bpm": 72, "strokes": "D.DDUD" }
// D = down, U = up, . = rest; one character per beat subdivision.

// songs/<id>.json
{
  "id": "tsintskaro",
  "title": { "ka": "წინწყარო", "en": "Tsintskaro" },
  "pattern": "basic-68",
  "bpm": 72,
  "lines": ["[A]Lyric text with [E]chords in brackets"]
}
// Chord markers use ChordPro-style brackets.

// lessons.json: units → steps → { type: "chord" | "change" | "pattern" | "song", ref, goalBpm? }
```

**Song candidates** (to confirm by the user): წინწყარო, სულიკო, ნანა, გაფრინდი შავო მერცხალო, plus anything the user knows well.
- Only traditional or public-domain songs.
- Chord charts come from or are checked by the user. None are made up.

## 5. Architecture

| Concern | Choice |
|---|---|
| Language / UI | Kotlin, Jetpack Compose, Material 3 with a fully custom theme |
| Structure | Single module, single activity, Navigation Compose |
| Packages | `ui/theme`, `ui/components`, `learn`, `chords`, `songs`, `tune`, `audio`, `content` |
| State | One ViewModel per screen; no DI framework (a small `AppContainer` object) |
| Content | Bundled JSON, parsed with kotlinx.serialization, cached in memory |
| Progress and settings | DataStore (Preferences) |
| Sound | Karplus–Strong pluck synthesized to PCM; played via `AudioTrack`; a strum = three plucks ~15 ms apart (reversed for an up-stroke) |
| Metronome | Synthesized click on the same audio engine, scheduled by sample position (not timers) so it doesn't drift |
| Tuner | `AudioRecord` 44.1 kHz mono → YIN pitch detection → note + cents; needs `RECORD_AUDIO` |
| Language | Georgian strings in `values/` (default), English in `values-en/`; in-app switch via `AppCompatDelegate.setApplicationLocales` |
| Min / target / compile SDK | 26 / 36 / 37 (current AndroidX needs compile 37) |
| Build | Gradle 9.7.1 wrapper, AGP 9.5.1 (built-in Kotlin), Kotlin 2.4.21, Compose BOM 2026.09.00; Kotlin DSL with a version catalog |

Tests, kept small and targeted:
- unit tests for YIN on synthetic sine waves;
- the ChordPro line parser;
- note/fret math.

## 6. Design guide

### Direction
Direction A, "Ink", in the **Amethyst** palette:
- dark-first;
- a serif voice for headings;
- gold used sparingly;
- the three-string motif everywhere.

### Colour tokens (dark, the default)

| Token | Hex | Use |
|---|---|---|
| `bg` | `#13111C` | App background |
| `card` | `#1D1A2A` | Cards, sheets |
| `line` | `#2C2840` | Hairlines, fret lines, inactive beats |
| `text` | `#EEE7F4` | Primary text, strings in diagrams |
| `muted` | `#8F88A6` | Secondary text, labels |
| `accent` | `#9B6BE8` | Primary actions, finger dots, active state |
| `accentSoft` | `#2B2145` | Active-beat fill, selected backgrounds |
| `gold` | `#D4B06A` | Nut, play icons, logo lines; at most one gold element per card |

Contrast (WCAG):
- text on bg/card: 14–15:1
- muted: ≥5.1:1
- accent on card: 4.6:1
- gold on card: 8.3:1

**Rule:** text on an accent fill uses `bg` (5.0:1), never white (3.7:1 fails).

### Colour tokens (light, follows the system setting)

| Token | Hex |
|---|---|
| `bg` | `#F7F4FA` |
| `card` | `#FFFFFF` |
| `line` | `#E2DAEE` |
| `text` | `#1E1A2B` |
| `muted` | `#6A6382` |
| `accent` | `#6E45C9` |
| `accentSoft` | `#ECE4FB` |
| `gold` | `#94712E` |

Contrast (WCAG):
- text on bg/card: 15.6 / 17.0
- muted: ≥ 5.2
- accent on card: 6.3; on accentSoft: 5.1
- gold on card: 4.5
- `bg` on accent: 5.7. Filled accent buttons keep the dark-theme rule of using `bg` for text.

### Typography
- Headings: Noto Serif Georgian.
- Body/UI: Noto Sans Georgian.
- The Google Fonts builds of both include Latin, so one file per role covers both scripts.
- Bundled as variable fonts in `res/font`; licences in `docs/licenses/`.
- Scale: display 28, title 20, heading 17, body 15, label 11. Two weights: 400 and 500.
- In English mode, show the Georgian song title as a small muted caption, and the other way round.

### Motifs
- **Three strings:**
  - The wordmark has three shortening gold lines under it.
  - Chord diagrams are horizontal, as seen when holding the panduri: string 3 on top, string 1 at the bottom, nut on the left in gold.
  - Progress bars are split into segments.
- **Rosette:** the panduri soundhole (one hole ringed by 12) is the app icon and the logo mark. It can also serve as a loading or "listening" indicator in Tune, with the small holes lighting up in sequence.

### Components
- next-step card
- chord diagram
- strum lane
- song sheet (chords above lyrics)
- tuner gauge
- metronome pill
- bottom nav

### Motion
- Plucked strings briefly vibrate in the diagram.
- The active beat pulses.
- Nothing else animates.

### Corners and spacing
- Cards: 16 dp radius.
- Screen padding: 20 dp; gap between cards: 12 dp.
- Hairlines: 1 dp in `line`.

## 7. Assets (the user provides these via an AI tool; briefs are written when each is needed)

| Asset | Needed for | Status |
|---|---|---|
| App icon / logo mark (soundhole rosette, gold on `bg`) | Milestone 0 | Brief to write |
| 3–4 Learn illustrations (hand on neck, strumming hand, posture) | Milestone 4 | Later |
| Sounds | — | Not needed (synthesized) |

## 8. Milestones

Each milestone ends with a working app on the user's phone.

| # | Delivers |
|---|---|
| M0 | Project skeleton, theme and fonts, 4 empty tabs, icon |
| M1 | Audio engine (pluck + strum) and the Chords tab |
| M2 | Tune tab (YIN) |
| M3 | Metronome, strum lane, Songs tab with 2–3 confirmed songs |
| M4 | Learn refresher path with progress |
| M5 | English toggle, light theme, polish |

## 9. Open items
1. ~~Confirm the tuning~~ Done 2026-11-18: the user tuned to classical E4–C#4–A3 with the app and it sounds right.
2. Exact fret count (photo suggests ~16, chromatic).
3. Core chord shapes for E–C#–A tuning (user to verify).
4. Final song list and their chords.

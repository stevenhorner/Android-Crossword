# Android-Crossword

A crossword puzzle app for Android, built with Kotlin and Jetpack Compose.

<p align="center">
  <img src="docs/screenshots/list.png" width="200" alt="Puzzle list with a progress ring, puzzles grouped by difficulty, and star ratings">
  <img src="docs/screenshots/playing.png" width="200" alt="Solving a 5×5 puzzle: the current word is highlighted, with its clue shown above the keyboard">
  <img src="docs/screenshots/celebration.png" width="200" alt="The celebration after a perfect solve, with confetti, three stars and the solve time">
  <img src="docs/screenshots/dark.png" width="200" alt="A 7×7 puzzle in dark mode">
</p>

## Features

- 25 built-in puzzles (19 quick 5×5 minis and 6 bigger 7×7 grids), plus more downloaded from a puzzle feed, grouped into Easy, Medium and Hard
- Tap a square to select it; tap it again (or the clue bar) to switch between Across and Down
- Clue bar with previous/next arrows, plus full Across and Down clue lists (tap a clue to jump to it)
- On-screen keyboard; hardware keyboards work too (letters, Backspace, Tab/Enter for next clue, Space to switch direction)
- Typing skips filled squares and moves to the next unfinished word
- Check or reveal a letter, word or the whole puzzle; wrong letters are marked in red with a corner dot
- Timer that pauses when the app is in the background
- A celebration when you finish: the grid ripples green, then confetti, a star rating (3 stars with no reveals) and your stats, with a button straight to the next puzzle
- Progress saves automatically; the puzzle list shows a progress ring, a thumbnail of each grid, and your stars
- Light and dark themes

## Building

Requires JDK 17+ and the Android SDK (compile SDK 35). Min SDK is 26 (Android 8.0).

```bash
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. To install it on a connected device:

```bash
./gradlew installDebug
```

Run the unit tests (game rules, plus a check that every puzzle is valid and fully clued):

```bash
./gradlew testDebugUnitTest
```

## Adding puzzles

**The easy way: the puzzle feed.** Add puzzles to [`puzzles/feed.json`](puzzles/feed.json) and they
reach players without a new app build. See [`puzzles/README.md`](puzzles/README.md) for the format,
the grid generator, and the checks that run on every pull request.

**Built-in puzzles** ship inside the app and work offline from the first launch.

They live in `app/src/main/java/com/stevenhorner/crossword/data/Puzzles.kt`. Each one is a grid of
rows (`#` for a black square) and a map from each answer word to its clue. Numbering and entries are
worked out from the grid, and `PuzzlesTest` fails if any answer is missing a clue or a clue goes unused.

```kotlin
Puzzle(
    id = "mini-11", title = "My Puzzle", difficulty = Difficulty.EASY,
    rows = listOf("CAT", "A#O", "BEE"),
    clues = mapOf("CAT" to "...", "BEE" to "...", "CAB" to "...", "TOE" to "..."),
)
```

## Project layout

| Path | What it holds |
| --- | --- |
| `model/Puzzle.kt` | Puzzle definition, `Layout` (numbering and entries) |
| `game/CrosswordGame.kt` | Pure game rules: selection, typing, check, reveal |
| `data/Puzzles.kt` | Built-in puzzles |
| `data/FeedParser.kt`, `data/PuzzleRepository.kt` | Downloads, checks and caches the puzzle feed |
| `model/PuzzleValidator.kt` | Checks a puzzle is playable |
| `data/ProgressStore.kt` | Saves progress in SharedPreferences |
| `puzzles/feed.json` | The puzzle feed |
| `tools/gridgen/` | Grid generator for new puzzles |
| `ui/` | Compose screens and the ViewModel |

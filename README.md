# Android-Crossword

A crossword puzzle app for Android, built with Kotlin and Jetpack Compose.

## Features

- 10 built-in 5×5 mini crosswords (Easy, Medium and Hard)
- Tap a square to select it; tap it again (or the clue bar) to switch between Across and Down
- Clue bar with previous/next arrows, plus full Across and Down clue lists (tap a clue to jump to it)
- On-screen keyboard; hardware keyboards work too (letters, Backspace, Tab/Enter for next clue, Space to switch direction)
- Typing skips filled squares and moves to the next unfinished word
- Check or reveal a letter, word or the whole puzzle; wrong letters are marked in red with a corner dot
- Timer that pauses when the app is in the background
- Progress saves automatically; the puzzle list shows what's in progress or solved
- Material 3 theme with dynamic color (Android 12+) and dark mode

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

Puzzles live in `app/src/main/java/com/stevenhorner/crossword/data/Puzzles.kt`. Each one is a grid of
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
| `data/ProgressStore.kt` | Saves progress in SharedPreferences |
| `ui/` | Compose screens and the ViewModel |

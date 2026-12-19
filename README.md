# Android-Crossword

A crossword puzzle app for Android, built with Kotlin and Jetpack Compose.

<p align="center">
  <img src="docs/screenshots/home.png" width="200" alt="Home screen: today's puzzle at the top, then big Easy, Medium and Hard buttons showing how many are done">
  <img src="docs/screenshots/how-to-play.png" width="200" alt="The How to play card shown the first time the app opens, with four short illustrated steps">
  <img src="docs/screenshots/playing.png" width="200" alt="Solving a 5×5 puzzle after tapping Check: wrong letters are red and a message says how many">
  <img src="docs/screenshots/dark.png" width="200" alt="A 7×7 puzzle in dark mode">
</p>

Designed to be simple and clear for anyone, including people who don't use many apps.

## Features

- **Simple home screen:** one "Today's puzzle" button, then big Easy, Medium and Hard buttons. Each
  opens the next unfinished puzzle at that level, so there's no long list to scroll through. A puzzle
  you've started is waiting for you next time. "See all puzzles" is there for anyone who wants to replay one.
- **Today's puzzle:** a new puzzle each day, picked from ones you haven't started
- **How to play:** a short illustrated guide the first time the app opens, available again from Help
- **Check:** marks wrong letters in red and says in plain words how many there are, without giving
  answers away
- **Help:** show a letter, an answer or the whole puzzle, or start again. Each asks first, so a stray
  tap never spoils a puzzle.
- **Settings:** a "Larger text" switch (on top of the phone's own text size), and an optional timer,
  off by default
- Big keys with high contrast, and a short buzz on each tap
- 25 built-in puzzles plus more from an online puzzle feed, checked for quietly whenever the app
  opens. New puzzles simply appear in the counts.
- Tap a square to select it; tap it again (or the clue) to switch between Across and Down
- Typing skips filled squares and moves to the next unfinished word; hardware keyboards work too
- A celebration when you finish: the grid ripples green, then confetti and a star rating
  (3 stars with no letters shown), with a button straight to the next puzzle at the same level
- Progress saves automatically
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

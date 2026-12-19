# Puzzle feed

The app downloads `feed.json` from this folder on the `main` branch each time it opens, and adds
those puzzles to the ones built into the app. **Adding a puzzle here needs no new app build.**

- The app checks for new puzzles quietly whenever it's opened (at most every 15 minutes), and new
  puzzles simply appear in the level counts. GitHub caches the file for about 5 minutes, so allow a
  few minutes after merging.
- On the "All puzzles" screen, puzzles added in the last 14 days show a **NEW** badge until the
  player starts them.
- The app keeps the last downloaded feed, so feed puzzles still work offline.
- If a puzzle in the feed is broken, the app skips just that puzzle. If the whole file is broken,
  the app keeps using the last good copy.

## Adding a puzzle

1. Add an entry to the `puzzles` list in `feed.json` (see the format below). The grid generator
   can make one for you, ready to paste:

   ```bash
   pip install wordfreq
   python3 tools/gridgen/gridgen.py --shape mini-corners --id feed-0005 --title "My Puzzle"
   ```

   Shapes: `mini-corners`, `mini-diagonal`, `mini-cross` (5×5) and `big-plus` (7×7), or your own
   like `"#..../...../...../...../....#"`. Run it again for a different fill. Read the words before
   using them, and pass `--avoid word1,word2` to leave out any you don't like.
2. Write a clue for every answer, replacing each `TODO`. Use British spelling and wording
   ("colour", "mum", "petrol").
3. Open a pull request. The **Tests** check validates every puzzle and tells you exactly what's
   wrong if anything is. Merge it once the check passes.

You can do all of this in the GitHub website: open `feed.json`, click the pencil icon, edit, and
choose "Create a new branch and start a pull request".

## Format

```json
{
  "version": 1,
  "puzzles": [
    {
      "id": "feed-0001",
      "title": "Table for Two",
      "difficulty": "easy",
      "added": "2026-12-18",
      "rows": ["##TOO", "#MENU", "DEALT", "ARMY#", "YES##"],
      "clues": {
        "TOO": "Also",
        "MENU": "Restaurant list",
        "...": "one clue per answer, across and down"
      }
    }
  ]
}
```

| Field | Rules |
| --- | --- |
| `id` | Unique and **never changed**: players' progress is saved against it. Use the next `feed-NNNN`. |
| `title` | Shown on the puzzle list. |
| `difficulty` | `easy`, `medium` or `hard`. |
| `added` | The date you publish it (`YYYY-MM-DD`). Drives the NEW badge on the "All puzzles" screen. |
| `rows` | The solution grid, one string per row, all the same length (3 to 15). Letters `A`–`Z`, `#` for black squares. Every white square must be part of a word of 2+ letters. |
| `clues` | One entry per answer, keyed by the answer word. Each answer may appear only once in a puzzle. |

Numbering and the across/down lists are worked out from the grid automatically.

**Fixing a puzzle:** you can safely change a title, clue or difficulty. Don't change the grid of a
puzzle people may have started: their saved letters would no longer match. Publish a new puzzle
with a new `id` instead.

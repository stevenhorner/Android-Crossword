#!/usr/bin/env python3
"""Fill a crossword grid shape with common English words.

Prints a puzzle entry for puzzles/feed.json with "TODO" clues for you to write.

    pip install wordfreq
    python3 tools/gridgen/gridgen.py --shape "#..../...../...../...../....#" --id feed-0005 --title "My Puzzle"

Shapes are rows separated by "/", with "#" for black squares and "." for letters.
Try a few --seed values and pick a fill you like. Always read the words before
publishing: common-word lists still contain the odd name, abbreviation or word
you wouldn't want in a puzzle. Add any of those to --avoid.
"""
import argparse
import datetime
import json
import os
import random
import sys
import time

try:
    import wordfreq
except ImportError:
    sys.exit("This needs the wordfreq package: pip install wordfreq")

HERE = os.path.dirname(os.path.abspath(__file__))

SHAPES = {
    "mini-corners": "#..../...../...../...../....#",
    "mini-diagonal": "##.../#..../...../....#/...##",
    "mini-cross": "#...#/...../...../...../#...#",
    "big-plus": "...#.../...#.../......./###.###/......./...#.../...#...",
}


def load_words(top, avoid):
    with open(os.path.join(HERE, "three_letter_words.txt")) as f:
        three = set(f.read().split())
    words = []
    for w in wordfreq.top_n_list("en", top):
        if not (w.isascii() and w.isalpha() and 3 <= len(w) <= 15) or w in avoid:
            continue
        if len(w) == 3 and w not in three:
            continue  # short words are where junk hides, so they come from a curated list
        words.append(w.upper())
    return words


def slots(shape):
    rows, cols = len(shape), len(shape[0])
    found = []
    for r in range(rows):
        c = 0
        while c < cols:
            if shape[r][c] == "#":
                c += 1
                continue
            start = c
            while c < cols and shape[r][c] != "#":
                c += 1
            if c - start > 1:
                found.append([(r, x) for x in range(start, c)])
    for c in range(cols):
        r = 0
        while r < rows:
            if shape[r][c] == "#":
                r += 1
                continue
            start = r
            while r < rows and shape[r][c] != "#":
                r += 1
            if r - start > 1:
                found.append([(x, c) for x in range(start, r)])
    return found


class Timeout(Exception):
    pass


def fill(shape, words, seed, max_tries=40, time_limit=10.0):
    by_len = {}
    # index[(length, position, letter)] -> words of that length with that letter there
    index = {}
    for w in words:
        by_len.setdefault(len(w), set()).add(w)
        for i, ch in enumerate(w):
            index.setdefault((len(w), i, ch), set()).add(w)
    word_set = set(words)
    all_slots = slots(shape)
    grid, used = {}, set()
    rng = random.Random(seed)
    deadline = time.monotonic() + time_limit

    def candidates(slot):
        n = len(slot)
        pool = None
        for i, p in enumerate(slot):
            ch = grid.get(p)
            if ch is None:
                continue
            ws = index.get((n, i, ch), set())
            pool = ws if pool is None else pool & ws
            if not pool:
                return []
        if pool is None:
            pool = by_len.get(n, set())
        return sorted(pool - used)

    def complete_slots_ok():
        for s in all_slots:
            if all(p in grid for p in s):
                word = "".join(grid[p] for p in s)
                if word not in word_set:
                    return False
        return True

    def solve():
        if time.monotonic() > deadline:
            raise Timeout()
        open_slots = [s for s in all_slots if any(p not in grid for p in s)]
        if not open_slots:
            # Words formed only by crossings must not repeat either.
            words_in_grid = ["".join(grid[p] for p in s) for s in all_slots]
            return len(words_in_grid) == len(set(words_in_grid))
        best = min(open_slots, key=lambda s: len(candidates(s)))
        options = candidates(best)
        rng.shuffle(options)
        for w in options[:max_tries]:
            added = [p for p in best if p not in grid]
            for i, p in enumerate(best):
                grid[p] = w[i]
            used.add(w)
            if complete_slots_ok() and solve():
                return True
            used.discard(w)
            for p in added:
                del grid[p]
        return False

    try:
        if not solve():
            return None
    except Timeout:
        return None
    return ["".join("#" if ch == "#" else grid[(r, c)] for c, ch in enumerate(row)) for r, row in enumerate(shape)]


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--shape", default="mini-corners",
                    help="a grid like '#..../...../...../...../....#', or one of: " + ", ".join(SHAPES))
    ap.add_argument("--seed", type=int, default=None, help="different seeds give different fills")
    ap.add_argument("--top", type=int, default=8000, help="how many of the most common English words to use")
    ap.add_argument("--avoid", default="", help="comma-separated words to leave out")
    ap.add_argument("--id", default="feed-XXXX")
    ap.add_argument("--title", default="Untitled")
    ap.add_argument("--difficulty", default="easy", choices=["easy", "medium", "hard"])
    args = ap.parse_args()

    shape = SHAPES.get(args.shape, args.shape).split("/")
    if len({len(r) for r in shape}) != 1 or any(set(r) - {"#", "."} for r in shape):
        sys.exit("Shape rows must all be the same length and use only '#' and '.'")
    avoid = {w.strip().lower() for w in args.avoid.split(",") if w.strip()}
    seed = args.seed if args.seed is not None else random.randrange(1_000_000)

    words = load_words(args.top, avoid)
    rows = None
    for attempt in range(1 if args.seed is not None else 8):
        rows = fill(shape, words, seed)
        if rows is not None:
            break
        seed = random.randrange(1_000_000)
    if rows is None:
        sys.exit("No fill found. Try another --seed, a larger --top, or a shape with more black squares.")

    answers = []
    for s in slots(shape):
        answers.append("".join(rows[r][c] for r, c in s))
    entry = {
        "id": args.id,
        "title": args.title,
        "difficulty": args.difficulty,
        "added": datetime.date.today().isoformat(),
        "rows": rows,
        "clues": {a: "TODO" for a in answers},
    }
    print(f"# seed {seed}", file=sys.stderr)
    print("\n".join("#   " + r for r in rows), file=sys.stderr)
    print(json.dumps(entry, indent=2))


if __name__ == "__main__":
    main()

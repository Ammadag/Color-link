"""
Color Link — level generator PROTOTYPE (reference only, Python 3, no dependencies).

Written 2026-12-02 while designing F13 in docs/game-improvement-plan.md.
The real tool is Kotlin (:tools:levelgen). Port the algorithm, not the code style.

Algorithm:
  1. Random Hamiltonian path over the grid (boustrophedon start + "backbite" moves).
  2. Cut it into tiny segments (length 2-3).
  3. Randomly merge segments whose endpoints touch, but only if the merged path is
     SHORTCUT-FREE (no two non-consecutive cells of the same path are orthogonally adjacent).
     Shortcut-free paths are the key: without this rule almost every candidate had 2+ solutions.
  4. Reject if pair count != target or any path is shorter than min_len.
  5. Count solutions (stop at 2) with a DFS solver + time limit. Keep only exactly 1.

Prototype results (this Python solver, 4 levels per row; Kotlin will be much faster):
  5x5  4-5 pairs   unique: always, ~2-4 candidates per level
  6x6  5-7 pairs   unique: always, ~2-8 candidates
  7x7  7-9 pairs   unique: always, ~5-6 candidates   (6 pairs: ~30 candidates)
  8x8  9-10 pairs  unique: always, ~11-40 candidates (8 pairs: ~130 candidates, slow)
  Solver timeouts start at 8x8 in Python -> the Kotlin solver needs the pruning listed in F13.
"""
import random
import time

DIRS = [(1, 0), (-1, 0), (0, 1), (0, -1)]


def neighbours(rows, cols, r, c):
    for dr, dc in DIRS:
        rr, cc = r + dr, c + dc
        if 0 <= rr < rows and 0 <= cc < cols:
            yield rr, cc


def adjacent(a, b):
    return abs(a[0] - b[0]) + abs(a[1] - b[1]) == 1


def hamiltonian_path(rows, cols, rng, moves):
    """Boustrophedon start, then `moves` backbite steps -> random Hamiltonian path."""
    path = []
    for r in range(rows):
        row = [(r, c) for c in range(cols)]
        path += row if r % 2 == 0 else row[::-1]
    for _ in range(moves):
        if rng.random() < 0.5:
            path.reverse()
        end = path[-1]
        q = rng.choice(list(neighbours(rows, cols, *end)))
        i = path.index(q)
        if i == len(path) - 2:      # q is already the previous cell
            continue
        path = path[:i + 1] + path[i + 1:][::-1]
    return path


def has_shortcut(seg):
    index = {cell: i for i, cell in enumerate(seg)}
    for i, (r, c) in enumerate(seg):
        for dr, dc in DIRS:
            j = index.get((r + dr, c + dc))
            if j is not None and abs(j - i) > 1:
                return True
    return False


def build_candidate(rows, cols, target_pairs, rng, max_stuck=400):
    path = hamiltonian_path(rows, cols, rng, rows * cols * 20)
    segs, i = [], 0
    while i < len(path):
        n = rng.choice([2, 3])
        segs.append(path[i:i + n])
        i += n
    if len(segs[-1]) == 1:
        segs[-2] += segs[-1]
        segs.pop()
    stuck = 0
    while len(segs) > target_pairs and stuck < max_stuck:
        a, b = rng.sample(range(len(segs)), 2)
        joined = None
        for x in (segs[a], segs[a][::-1]):
            for y in (segs[b], segs[b][::-1]):
                if adjacent(x[-1], y[0]):
                    joined = x + y
                    break
            if joined:
                break
        if joined is None or has_shortcut(joined):
            stuck += 1
            continue
        stuck = 0
        segs = [s for j, s in enumerate(segs) if j not in (a, b)] + [joined]
    return segs


def count_solutions(rows, cols, pairs, limit=2, time_limit=3.0):
    """Returns (solutions found up to `limit`, timed_out, nodes). Simple DFS, colour by colour."""
    grid = [[-1] * cols for _ in range(rows)]
    for k, (a, b) in enumerate(pairs):
        grid[a[0]][a[1]] = k
        grid[b[0]][b[1]] = k
    n = len(pairs)
    found, nodes, t0 = [0], [0], time.time()
    timed_out = [False]

    def feasible(k, head):
        open_ends = {head, pairs[k][1]}
        for j in range(k + 1, n):
            open_ends |= {pairs[j][0], pairs[j][1]}
        for r in range(rows):
            for c in range(cols):
                if grid[r][c] == -1:
                    free = sum(1 for q in neighbours(rows, cols, r, c)
                               if grid[q[0]][q[1]] == -1 or q in open_ends)
                    if free < 2:
                        return False
        return True

    def dfs(k, head):
        nodes[0] += 1
        if found[0] >= limit:
            return
        if time.time() - t0 > time_limit:
            timed_out[0] = True
            return
        for q in neighbours(rows, cols, *head):
            if q == pairs[k][1]:
                if k + 1 == n:
                    if all(grid[r][c] != -1 for r in range(rows) for c in range(cols)):
                        found[0] += 1
                elif feasible(k + 1, pairs[k + 1][0]):
                    dfs(k + 1, pairs[k + 1][0])
            elif grid[q[0]][q[1]] == -1:
                grid[q[0]][q[1]] = k
                if feasible(k, q):
                    dfs(k, q)
                grid[q[0]][q[1]] = -1

    dfs(0, pairs[0][0])
    return found[0], timed_out[0], nodes[0]


def generate(rows, cols, pairs_target, rng, min_len=4, tries=500):
    for _ in range(tries):
        segs = build_candidate(rows, cols, pairs_target, rng)
        if len(segs) != pairs_target or min(map(len, segs)) < min_len:
            continue
        segs.sort(key=len)                      # short paths first helps the solver
        pairs = [(s[0], s[-1]) for s in segs]
        sols, timed_out, nodes = count_solutions(rows, cols, pairs)
        if sols == 1 and not timed_out:
            return segs, nodes
    return None, 0


if __name__ == "__main__":
    rng = random.Random(11)
    segs, nodes = generate(7, 7, 8, rng)
    letters = "ABCDEFGHIJ"
    grid = [["."] * 7 for _ in range(7)]
    for i, s in enumerate(segs):
        for j, (r, c) in enumerate(s):
            grid[r][c] = letters[i] if j in (0, len(s) - 1) else letters[i].lower()
    print(f"7x7, 8 pairs, solver nodes={nodes}")
    for row in grid:
        print(" ".join(row))

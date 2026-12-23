"""Pixel-art motifs for the cauldron textures, as grids of 0/1 (1 = line)."""


def square_spiral(n):
    """A square spiral (Chinese 'thunder' pattern) n x n, 1 px line, 1 px gap, entering from the left."""
    g = [[0] * n for _ in range(n)]
    left, top, right, bottom = 0, 0, n - 1, n - 1
    start = 0
    while left <= right and top <= bottom:
        for x in range(start, right + 1):
            g[top][x] = 1
        for y in range(top, bottom + 1):
            g[y][right] = 1
        if bottom - top < 2:
            break
        for x in range(left, right + 1):
            g[bottom][x] = 1
        if right - left < 2:
            break
        for y in range(top + 2, bottom + 1):
            g[y][left] = 1
        start = left
        left += 2
        top += 2
        right -= 2
        bottom -= 2
        if left > right or top > bottom:
            break
        # the next turn starts where the left side stopped (row `top`), from `start`
        for x in range(start, left):
            g[top][x] = 1
    return g


# Running meander (greek key), 8 px period, 5 px high: joins the next tile through the baseline
MEANDER = [".XXXXX..",
           ".X...X..",
           ".X.XXX..",
           ".X.X....",
           "XX.XXXXX"]

# Fish scales, 8 x 6 px
SCALES = ["..hh....",
          ".h..h...",
          "........",
          "......hh",
          "h....h..",
          "........"]


def show(g):
    return "\n".join("".join("#" if v in (1, "X", "h") else "." for v in row) for row in g)


if __name__ == "__main__":
    print(show(square_spiral(11)))
    print()
    print(show([[c for c in r] * 3 for r in MEANDER]))

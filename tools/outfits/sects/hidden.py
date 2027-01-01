"""
Finds the faces that nobody can ever see, because other boxes of the same piece cover all of them: the game would draw them for nothing.
Only boxes that always move together can hide each other.
"""
import math

# how far from a face, and how close to each other, the places are where something may cover it, in pixels
NEAR, STEP = 0.02, 0.25
# corners are rounded in the files
ROUNDED = 0.01


def is_full(box):
    return box.under_ink is None and all(box.paint(i + 0.5, j + 0.5, w, h, side) is not None for side, _, (w, h) in box.faces() for j in range(max(1, round(h))) for i in range(max(1, round(w))))


def on_cape(corners, part, cape):
    """As OutfitCape.java does."""
    return cape is not None and part == "body" and all(c[2] >= cape - ROUNDED for c in corners)


def moves_with(box, cape):
    """What its whole volume follows, or None if it is not one thing."""
    behind = {on_cape(corners, box.part, cape) for _, corners, _ in box.faces() if box.floats is None}
    if len(behind) > 1:
        return None
    return box.part, box.floats, behind == {True}


def places(corners):
    """Spread over a face, a hair in front of it."""
    a, b, c, d = corners
    across, down = (max(2, math.ceil(max(math.dist(*one), math.dist(*other)) / STEP)) for one, other in (((a, b), (d, c)), ((a, d), (b, c))))
    p, q = (tuple(x - y for x, y in zip(*way)) for way in ((c, a), (b, d)))
    n = (p[1] * q[2] - p[2] * q[1], p[2] * q[0] - p[0] * q[2], p[0] * q[1] - p[1] * q[0])
    size = math.hypot(*n)
    if size == 0:
        return
    middle = tuple(sum(v) / 4 for v in zip(*corners))
    for i in range(across + 1):
        for j in range(down + 1):
            x, y = i / across, j / down
            at = [(a[k] * (1 - x) + b[k] * x) * (1 - y) + (d[k] * (1 - x) + c[k] * x) * y for k in range(3)]
            far = math.dist(at, middle) or 1
            yield tuple(at[k] + n[k] / size * NEAR + (middle[k] - at[k]) / far * NEAR / 2 for k in range(3))


def outwards(box, corners):
    """The corners in the order whose normal leaves the box."""
    at = next(places(corners), None)
    return corners[::-1] if at is not None and box.holds(at) else corners


def hide(boxes, cape=None):
    """Tells each box of a piece which of its faces to leave out. @param cape how far behind it starts, if there is one. Answers how many."""
    full = [(box, moves_with(box, cape)) for box in boxes if is_full(box)]
    count = 0
    for box in boxes:
        box.hidden = set()
        for i, (side, corners, _) in enumerate(box.faces()):
            way = (box.part, box.floats, box.floats is None and on_cape(corners, box.part, cape))
            others = [other for other, its in full if other is not box and its == way]
            if all(any(other.holds(at) for other in others) for at in places(outwards(box, corners))) and next(places(corners), None):
                box.hidden.add(i)
        count += len(box.hidden)
    return count

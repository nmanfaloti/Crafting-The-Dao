"""Shapes of the formation blocks, in Minecraft pixels (x east, y up, z south): (from, to, texture)."""

CORE = [
    ((0, 0, 0), (16, 2, 16), 'stone'),
    ((1, 2, 1), (15, 3, 15), 'gold'),
    ((2, 3, 2), (14, 9, 14), 'stone_light'),
    ((4, 4, 1.5), (12, 8, 14.5), 'jade'),
    ((1.5, 4, 4), (14.5, 8, 12), 'jade'),
    ((1, 9, 1), (15, 10, 15), 'gold'),
    ((0, 10, 0), (16, 12, 16), 'stone'),
] + [((x, 2, z), (x + 3, 10, z + 3), 'wood') for x in (.5, 12.5) for z in (.5, 12.5)] \
  + [((x, 12, z), (x + 2, 13, z + 2), 'gold') for x in (0, 14) for z in (0, 14)]

FLAG = [
    ((4, 0, 4), (12, 2, 12), 'stone'),
    ((5, 2, 5), (11, 3, 11), 'gold'),
    ((7, 3, 7), (9, 14, 9), 'wood'),
    ((6.5, 14, 6.5), (9.5, 15, 9.5), 'gold'),
    ((7, 15, 7), (9, 26, 9), 'wood'),
    ((6.5, 26, 6.5), (9.5, 27, 9.5), 'gold'),
    ((7, 27, 7), (9, 29, 9), 'jade'),
    ((7.5, 29, 7.5), (8.5, 30, 8.5), 'gold'),
]

# Standing on its tip, the way it is held
BRUSH = [
    ((7.6, 0, 7.6), (8.4, 1.4, 8.4), 'ink'),
    ((7.1, 1.4, 7.1), (8.9, 3.6, 8.9), 'ink'),
    ((6.75, 3.6, 6.75), (9.25, 7.6, 9.25), 'bristle'),
    ((7, 7.6, 7), (9, 9.1, 9), 'gold'),
    ((7.25, 9.1, 7.25), (8.75, 21.6, 8.75), 'wood'),
    ((7, 13.6, 7), (9, 14.2, 9), 'jade'),
    ((7, 21.6, 7), (9, 22.6, 9), 'gold'),
    ((7.5, 22.6, 7.5), (8.5, 24, 8.5), 'jade'),
]

# Flat pictures laid on the core: side in pixels, height in pixels
TAIJI_SIZE, TAIJI_HEIGHT = 13, 12.3
RING_SIZE, RING_HEIGHT = 48, 8

# Pennant, from the pole: start and end along x, bottom and top along y
CLOTH_X, CLOTH_Y = (9, 27), (14.5, 26.5)
# The picture of the pennant fills this part of its texture (sizes of textures are powers of two)
CLOTH_PICTURE, CLOTH_TEXTURE = (36, 24), (64, 32)

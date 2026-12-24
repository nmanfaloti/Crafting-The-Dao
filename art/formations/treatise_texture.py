"""Paints the Treatise on Formations: a red book with a golden square and its seal. Needs Pillow."""
from eye_textures import pixel_art

COLORS = {'.': (0, 0, 0, 0), 'O': (50, 8, 12, 255), 'r': (150, 26, 32, 255), 'R': (190, 44, 44, 255),
          'd': (104, 16, 24, 255), 'g': (232, 188, 82, 255), 'y': (255, 236, 150, 255), 'b': (150, 104, 36, 255),
          'p': (240, 228, 196, 255), 'q': (196, 178, 138, 255)}
TREATISE = ('................',
            '..OOOOOOOOOOO...',
            '.OdRRRRRRRRRrO..',
            '.OdRgggggggrrO..',
            '.OdRgrrrrrgrrO..',
            '.OdRgrrgrrgrrO..',
            '.OdRgrgygrgrrO..',
            '.OdRggyyyggrrO..',
            '.OdRgrgygrgrrO..',
            '.OdRgrrgrrgrrO..',
            '.OdRgrrrrrgrrO..',
            '.OdRgggggggrrO..',
            '.OdrrrrrrrrrrO..',
            '.ObppppppppppO..',
            '.OOqqqqqqqqqqO..',
            '..OOOOOOOOOOOO..')

if __name__ == '__main__':
    pixel_art(TREATISE, COLORS, 'item', 'formation_treatise.png')

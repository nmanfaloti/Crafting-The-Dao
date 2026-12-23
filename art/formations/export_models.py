"""Writes the Minecraft models of the formation blocks from design.py."""
import json
import os

from design import BRUSH, CLOTH_PICTURE, CLOTH_TEXTURE, CLOTH_X, CLOTH_Y, CORE, FLAG, TAIJI_HEIGHT, TAIJI_SIZE

MODELS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/ctdmod/models')
TEXTURES = 'ctdmod:block/formation/'


def fit(low, high):
    """Moves a range of texture coordinates into 0-16, where Minecraft wants it."""
    shift = max(0, -low) - max(0, high - 16)
    return low + shift, high + shift


def face(texture, u, v):
    (u0, u1), (v0, v1) = fit(*u), fit(*v)
    return {'uv': [u0, v0, u1, v1], 'texture': '#' + texture}


def box(start, end, texture):
    (x0, y0, z0), (x1, y1, z1) = start, end
    height = (16 - y1, 16 - y0)
    return {'from': start, 'to': end, 'faces': {
        'north': face(texture, (16 - x1, 16 - x0), height),
        'south': face(texture, (x0, x1), height),
        'west': face(texture, (z0, z1), height),
        'east': face(texture, (16 - z1, 16 - z0), height),
        'up': face(texture, (x0, x1), (z0, z1)),
        'down': face(texture, (x0, x1), (16 - z1, 16 - z0))}}


def taiji():
    low, high = 8 - TAIJI_SIZE / 2, 8 + TAIJI_SIZE / 2
    return {'from': [low, TAIJI_HEIGHT, low], 'to': [high, TAIJI_HEIGHT, high],
            'faces': {'up': {'uv': [0, 0, 16, 16], 'texture': '#taiji_off'}}}


def cloth():
    u, v = (16 * CLOTH_PICTURE[i] / CLOTH_TEXTURE[i] for i in (0, 1))
    return {'from': [CLOTH_X[0], CLOTH_Y[0], 8], 'to': [CLOTH_X[1], CLOTH_Y[1], 8], 'faces': {
        'south': {'uv': [0, 0, u, v], 'texture': '#cloth'},
        'north': {'uv': [u, 0, 0, v], 'texture': '#cloth'}}}


def write(path, elements, **options):
    names = sorted({f['texture'][1:] for e in elements for f in e['faces'].values()})
    model = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout',
             'textures': {'particle': TEXTURES + 'stone', **{n: TEXTURES + n for n in names}}}
    model.update(options)
    model['elements'] = elements
    with open(f'{MODELS}/{path}.json', 'w', encoding='utf-8', newline='\n') as file:
        json.dump(model, file, indent=2)
        file.write('\n')


def pose(scale, translation, rotation=(0, 0, 0)):
    return {'rotation': rotation, 'translation': translation, 'scale': [scale] * 3}


core = [box(*part) for part in CORE]
flag = [box(*part) for part in FLAG]
write('block/formation_core', core + [taiji()])
write('block/formation_core_on', core)       # the renderer draws the lit taiji
# The renderer draws the moving pennant. Ambient occlusion turns black what stands higher than the block.
write('item/rune_brush', [box(*part) for part in BRUSH], gui_light='front', display={
    'gui': pose(.62, (-2.2, -2.2, 0), (0, 0, -45)),
    'fixed': pose(.62, (-2.2, -2.2, 0), (0, 0, -45)),
    'ground': pose(.4, (0, 1, 0)),
    'thirdperson_righthand': pose(.6, (0, 4, 1), (0, 0, 180)),
    'thirdperson_lefthand': pose(.6, (0, 4, 1), (0, 0, 180)),
    'firstperson_righthand': pose(.45, (0, 4.5, 0), (15, 0, 160)),
    'firstperson_lefthand': pose(.45, (0, 4.5, 0), (15, 0, 160))})
write('block/formation_flag', flag, ambientocclusion=False)
write('item/formation_flag', flag + [cloth()], gui_light='front', display={
    'gui': pose(.5, (-3.5, -3.5, 0)),
    'fixed': pose(.5, (-3.5, -3.5, 0)),
    'ground': pose(.3, (0, 2, 0)),
    'thirdperson_righthand': pose(.45, (0, 3, 1), (0, 90, 0)),
    'thirdperson_lefthand': pose(.45, (0, 3, 1), (0, 90, 0)),
    'firstperson_righthand': pose(.4, (0, 1, 0), (0, 20, 0)),
    'firstperson_lefthand': pose(.4, (0, 1, 0), (0, 20, 0))})

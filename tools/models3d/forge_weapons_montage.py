"""
Film and boards of the weapons, from the pictures of forge_weapons.py. Plain Python, needs numpy, Pillow and ffmpeg.

    python tools/models3d/forge_weapons_montage.py <folder of the pictures> <output folder> [weapon ...]

The divine powers break the picture itself: one frame is cut in shards that move apart over the void, as the game can do
with one copy of the screen drawn on a hundred polygons.
"""
import os
import subprocess
import sys

import numpy as np
from PIL import Image, ImageChops, ImageDraw, ImageEnhance, ImageFilter, ImageFont

RATE, W, H = 24, 1280, 720
CLIPS = ((0, 2, 58), (58, 3, 168), (168, 4, 312))                   # first frame, grade, end
BREAK, MEND = 168 + 56, 168 + 118
GRADES = ("Mortel", "Terrestre", "Céleste", "Divin")
TINTS = ((190, 190, 198), (110, 220, 120), (110, 180, 255), (255, 210, 90))
# name, colour, powers of the last three grades, line of the break on the screen (None: a point), its middle
WEAPONS = {
    "jian": ("Épée du Phénix · Feu", (255, 120, 30), ("Croissant de flammes", "Météorite", "Le ciel tranché"), 28),
    "spear": ("Lance du Dragon · Eau", (50, 150, 255), ("Jet en spirale", "Dragon des mers", "Le ciel percé"), None),
    "sabre": ("Sabre de l'Orage · Foudre", (160, 90, 255), ("Lame d'éclairs", "Pilier de foudre", "L'orage hors du monde"), 40),
    "axe": ("Hache de la Montagne · Terre", (255, 170, 50), ("Faille", "Chute d'une montagne", "Le monde fendu"), 80),
    "bow": ("Arc des Mille Vents · Vent", (70, 240, 140), ("Triple flèche", "Pluie de mille flèches", "La flèche hors du temps"), None),
    "gloves": ("Gants du Titan · Métal", (255, 210, 110), ("Poing spirituel", "Poing du Titan", "Le vide frappé"), None),
    "dagger": ("Dague de l'Éclipse · Ombre", (255, 40, 70), ("Cinq entailles", "Éclipse de sang", "La réalité lacérée"), -35),
    "fan": ("Éventail des Mille Fleurs · Bois", (255, 110, 180), ("Rafale de pétales", "Tornade de pétales", "Le rêve brisé"), 12),
    "scythe": ("Faux de l'Hiver · Glace", (130, 225, 255), ("Vague de givre", "Comète de glace", "Le temps gelé"), -20),
}


def font(size):
    return ImageFont.truetype("C:/Windows/Fonts/segoeuib.ttf", size)


def bloom(im, much=0.85):
    """Light spills around what is bright and coloured."""
    small = im.resize((W // 4, H // 4))
    lit = small.point(lambda v: max(0, v - 150) * 2)
    wide = ImageChops.add(lit.filter(ImageFilter.GaussianBlur(4)), lit.filter(ImageFilter.GaussianBlur(16)))
    out = ImageChops.screen(im, ImageEnhance.Brightness(wide.resize((W, H), Image.BILINEAR)).enhance(much))
    return ImageEnhance.Contrast(out).enhance(1.12)


def noise(rng, octaves=5):
    out = np.zeros((H, W), np.float32)
    for k in range(octaves):
        g = rng.random((3 * 2 ** k + 1, 5 * 2 ** k + 1)).astype(np.float32)
        out += np.asarray(Image.fromarray(g).resize((W, H), Image.BICUBIC)) / 2 ** k
    return (out - out.min()) / (out.max() - out.min())


def void(rgb, rng):
    """What lies behind: a dark sky with clouds of the element and stars."""
    a, b = noise(rng), noise(rng)
    cloud = np.clip(a * 1.5 - 0.55, 0, 1)[..., None] ** 1.4 * np.array(rgb) * 0.75 + np.clip(b * 1.4 - 0.75, 0, 1)[..., None] * np.array((150, 140, 230)) * 0.6
    star = Image.new("L", (W, H))
    d = ImageDraw.Draw(star)
    for x, y, s in zip(rng.random(520) * W, rng.random(520) * H, rng.random(520) ** 6):
        r = 0.6 + 2.2 * s
        d.ellipse((x - r, y - r, x + r, y + r), fill=int(110 + 145 * s))
    return Image.fromarray(np.clip(cloud + 6 + np.asarray(star)[..., None], 0, 255).astype(np.uint8))


class Broken:
    """A frame cut in pieces round a point, or along a line for a slash."""

    def __init__(self, frame, line, rgb, rng):
        self.rgb = rgb
        self.middle = np.array((780.0, 400.0))
        n = 130
        way = np.array((1.0, 0)) if line is None else np.array((np.cos(np.radians(line)), np.sin(np.radians(line))))
        side = np.array((-way[1], way[0]))
        if line is None:                                            # small pieces near the blow
            a, r = rng.random(n) * 2 * np.pi, 900 * rng.random(n) ** 1.5 + 8
            seeds = self.middle + np.stack((np.cos(a) * r, np.sin(a) * r), 1)
        else:
            seeds = self.middle + way * rng.uniform(-900, 900, (n, 1)) + side * (rng.choice((-1, 1), n) * (560 * rng.random(n) ** 1.7 + 14))[:, None]
        y, x = np.mgrid[0:H, 0:W]
        near, label = np.full((H, W), 1e9, np.float32), np.zeros((H, W), np.int16)
        for i, (sx, sy) in enumerate(seeds):
            d = (x - sx) ** 2 + (y - sy) ** 2
            label = np.where(d < near, i, label)
            near = np.minimum(near, d)
        edge = np.zeros((H, W), bool)
        edge[:, 1:] |= label[:, 1:] != label[:, :-1]
        edge[1:] |= label[1:] != label[:-1]
        self.edge = Image.fromarray((edge * 255).astype(np.uint8)).filter(ImageFilter.MaxFilter(3))
        self.reach = np.hypot(x - self.middle[0], y - self.middle[1]) if line is None else np.abs((x - self.middle[0]) * side[0] + (y - self.middle[1]) * side[1]) * 1.6 + np.abs((x - self.middle[0]) * way[0] + (y - self.middle[1]) * way[1]) * 0.45
        lit = Image.composite(Image.new("RGB", (W, H), tuple(int(c + (255 - c) * 0.6) for c in rgb)), frame, self.edge)
        self.frame, self.pieces = frame, []
        for i in range(n):
            mask = label == i
            if mask.any():
                ys, xs = np.where(mask)
                box = (xs.min(), ys.min(), xs.max() + 1, ys.max() + 1)
                piece = lit.crop(box).convert("RGBA")
                piece.putalpha(Image.fromarray((mask[box[1]:box[3], box[0]:box[2]] * 255).astype(np.uint8)))
                c = np.array(((box[0] + box[2]) / 2, (box[1] + box[3]) / 2))
                off = c - self.middle
                push = off / (np.linalg.norm(off) + 30) if line is None else side * np.sign(off @ side) + 0.25 * way * np.sign(off @ way)
                far = np.linalg.norm(off) if line is None else abs(off @ side) * 1.6
                self.pieces.append((far, piece, c, push * (170 + 0.42 * far), rng.uniform(-70, 70), rng.uniform(0.35, 0.75)))
        self.pieces.sort(key=lambda p: -p[0])

    def cracks(self, u):
        """Lines of light run over the picture, u from 0 to 1."""
        shown = Image.fromarray(((self.reach < 1300 * u) * 255).astype(np.uint8))
        line = ImageChops.multiply(self.edge, shown)
        glow = ImageChops.add(line.filter(ImageFilter.GaussianBlur(5)).point(lambda v: min(255, v * 3)), line)
        return ImageChops.screen(self.frame, Image.merge("RGB", [glow.point(lambda v, c=c: int(v * (c + (255 - c) * 0.4) / 255)) for c in self.rgb]))

    def apart(self, back, u, drift):
        """Pieces open over the void, u from 0 (whole) to 1, and go on drifting."""
        out = back.copy()
        for far, piece, c, push, turn, small in self.pieces:
            v = np.clip(u * 1.7 - far / 1400, 0, 1)
            v = 1 - (1 - v) ** 2.2
            q = piece
            if v > 0:
                s = 1 - v * small * 0.8
                q = piece.resize((max(1, int(piece.width * s * (1 - 0.35 * v))), max(1, int(piece.height * s)))).rotate(turn * v * (1 + 0.6 * drift), expand=True, resample=Image.BILINEAR)
            x, y = c + push * v * (1 + 0.3 * drift) - (q.width / 2, q.height / 2)
            out.paste(q, (int(round(x)), int(round(y))), q)
        return out


def divine(src, name, rgb, line):
    """Frames where reality is broken: cracks, shards, the true weapon in the void, then all closes in a flash."""
    rng = np.random.default_rng(11)
    frame = Image.open(f"{src}/{name}/{BREAK - 1:04}.png").convert("RGB")
    broken, back = Broken(bloom(frame), line, rgb, rng), void(rgb, rng)
    arm = Image.open(f"{src}/{name}_divine.png")
    arm = arm.crop(arm.getbbox())
    n = MEND - BREAK
    for i in range(n):
        t = i / RATE
        if t < 0.42:                                                # time stops, cracks spread by jerks
            im = broken.cracks((0.12, 0.3, 0.62, 1.0)[min(3, int(t / 0.105))])
            jerk = (6, -9, 12, -4)[min(3, int(t / 0.105))] if i % 3 == 0 else 0
            im = ImageChops.offset(im, jerk, 0)
        else:
            u = (t - 0.42) / (n / RATE - 0.42)
            behind = back.resize((int(W * (1.05 + 0.25 * u)), int(H * (1.05 + 0.25 * u)))).crop((0, 0, W, H))
            tall = (0.62 + 0.25 * u) * H
            size = min(tall / arm.height, 0.72 * W / arm.width)
            weapon = arm.resize((int(arm.width * size), int(arm.height * size))).rotate(-14 + 20 * u, expand=True, resample=Image.BICUBIC)
            seen = min(1, max(0, (u - 0.08) * 5))
            weapon.putalpha(weapon.getchannel("A").point(lambda v: int(v * seen)))
            at = (int(690 - weapon.width / 2), int(H / 2 - weapon.height / 2))
            aura = Image.new("L", (W, H))
            aura.paste(weapon.getchannel("A"), at)
            wide = aura.resize((W // 4, H // 4)).filter(ImageFilter.GaussianBlur(12)).resize((W, H))
            behind = ImageChops.add(behind, Image.merge("RGB", [wide.point(lambda v, c=c: int(v * c / 255 * 0.9)) for c in rgb]))
            behind.paste(weapon, at, weapon)
            open_ = min(1, u / 0.45) if u < 0.82 else max(0, 1 - (u - 0.82) / 0.18) ** 0.5
            im = bloom(broken.apart(behind, open_, u), 0.55)
            flash = max(0, 1 - (u / 0.07)) + max(0, (u - 0.93) / 0.07)
            if flash:
                im = Image.blend(im, Image.new("RGB", (W, H), "white"), min(1, flash * 0.9))
        yield im


def label(im, title, grade, power):
    d = ImageDraw.Draw(im)
    for dx, dy, shade in ((2, 2, True), (0, 0, False)):
        d.text((40 + dx, 28 + dy), title, font=font(30), fill=(0, 0, 0) if shade else "white")
        d.text((40 + dx, 68 + dy), f"{GRADES[grade - 1]} : {power}", font=font(34), fill=(0, 0, 0) if shade else TINTS[grade - 1])
    return im


def frames(src, name):
    title, rgb, powers, line = WEAPONS[name]
    card = board(src, name)
    page = Image.new("RGB", (W, H), card.getpixel((3, 3)))
    page.paste(card.resize((960, 720)), (160, 0))
    for _ in range(40):
        yield page
    for (first, grade, end), power in zip(CLIPS, powers):
        for f in range(first, end):
            if f == BREAK:
                for im in divine(src, name, rgb, line):
                    yield label(im, title, grade, power)
            if not BREAK <= f < MEND:
                im = bloom(Image.open(f"{src}/{name}/{f:04}.png").convert("RGB"))
                if MEND <= f < MEND + 5:
                    im = Image.blend(im, Image.new("RGB", (W, H), "white"), 0.8 * (1 - (f - MEND) / 5))
                yield label(im, title, grade, power)


def board(src, name):
    """The four grades with their names."""
    title, rgb, *_ = WEAPONS[name]
    art = Image.open(f"{src}/{name}.png")
    y, x = np.mgrid[0:900, 0:1200]
    lit = np.clip(1 - np.hypot((x - 600) / 800, (y - 430) / 620), 0, 1)[..., None]
    im = Image.fromarray((np.array((17, 19, 28)) + lit * (np.array((34, 38, 54)) + np.array(rgb) * 0.09)).astype(np.uint8))
    glow = art.resize((300, 225)).convert("RGB").point(lambda v: max(0, v - 130) * 2).filter(ImageFilter.GaussianBlur(5)).resize((1200, 900))
    im = ImageChops.screen(im, glow)
    im.paste(art, (0, 0), art)
    d = ImageDraw.Draw(im)
    d.text((600, 42), title, font=font(42), fill="white", anchor="mm")
    for g in range(4):
        d.text((600 + (g - 1.5) * 1200 / 4.75, 866), GRADES[g], font=font(28), fill=TINTS[g], anchor="mm")
    return im


if __name__ == "__main__":
    src, out, *names = sys.argv[1:]
    for name in names or WEAPONS:
        pipe = subprocess.Popen(["ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "rgb24", "-s", f"{W}x{H}", "-r", str(RATE), "-i", "-",
                                 "-c:v", "libx264", "-crf", "21", "-pix_fmt", "yuv420p", "-movflags", "+faststart", os.path.join(out, f"{name}.mp4")], stdin=subprocess.PIPE)
        for im in frames(src, name):
            pipe.stdin.write(im.tobytes())
        pipe.stdin.close()
        assert pipe.wait() == 0, name
        board(src, name).save(os.path.join(out, f"{name}.png"))

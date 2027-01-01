"""Construit les quatre sectes des familles en vrais blocs, à partir des maquettes de sectes.py.

    py -3.12 batir.py peng [dossier]     -> datapack « peng_v1 » ; puis /function peng_v1:poser
"""
import heapq, json, math, shutil, struct, sys, time, gzip
from collections import Counter
from pathlib import Path
import numpy as np
ICI = Path(__file__).parent; sys.path[:0] = [str(ICI), str(ICI.parent / "mont_hua")]
import maquette, sectes
from maquette import COUL, m, bruit
from lib import World, is_full, _t, tag, DATA_VERSION
MOD = "ctdmod:"; T0 = time.time(); dit = lambda *a: print(f"[{time.time()-T0:.0f}s]", *a, flush=True)
SL = {"type": "bottom", "waterlogged": "false"}; F4 = {"s": (0, 1), "n": (0, -1), "e": (1, 0), "o": (-1, 0)}; NOMF = {(0, 1): "south", (0, -1): "north", (1, 0): "east", (-1, 0): "west"}

# ---- matières de la maquette -> blocs, mélangés pour que rien ne soit uni
MIX = {"herbe": "grass_block 9 moss_block 2 podzol 1", "herbe2": "grass_block 10 moss_block 1", "mousse": "moss_block", "terre": "dirt 4 coarse_dirt 1", "roche": "stone 6 andesite 3 tuff 1", "roche2": "andesite 4 cobblestone 2 tuff 3", "roche3": "diorite 2 andesite 2 stone 3 calcite 1", "sable": "smooth_sandstone 5 sandstone 2",
    "chemin": "packed_mud 3 coarse_dirt 2 stone_bricks 2", "dalle": "stone_bricks 9 polished_andesite 1 cracked_stone_bricks 1", "dalle2": "stone_bricks 4 cobblestone 2 cracked_stone_bricks 2 mossy_stone_bricks 1", "eau": "water", "ecume": "water", "bain": "water", "traver": "calcite 4 smooth_quartz 2 diorite 1", "bois": "dark_oak_planks", "bois2": "spruce_planks", "bois3": "stripped_dark_oak_log",
    "rouge": "mangrove_planks", "rouge2": "stripped_mangrove_log", "blanc": "calcite", "or": "bamboo_mosaic", "papier": "yellow_wool", "treillis": "dark_oak_fence", "ardoise": "deepslate_tiles", "ardoiseb": "deepslate_bricks", "noir": "polished_blackstone_bricks", "brique": "waxed_cut_copper", "briqueb": "waxed_exposed_cut_copper", "jade": "waxed_oxidized_cut_copper", "jadeb": "waxed_weathered_cut_copper",
    "ambre": "bamboo_mosaic 3 bamboo_planks 1", "ambreb": "bamboo_planks", "pourpre": "red_nether_bricks", "pourpreb": "red_nether_bricks 5 nether_bricks 1", "azur": "dark_prismarine", "azurb": "prismarine_bricks", "azurc": "blue_concrete 3 lapis_block 1", "feu": "ochre_froglight", "lampion": "ctdmod:palace_lantern", "esprit": "sea_lantern", "foudre": "pearlescent_froglight", "oeil": "shroomlight", "braise": "campfire", "porte": None, "etoffe": "red_wool", "etoffe_n": "black_wool", "etoffe_j": "yellow_wool", "etoffe_o": "orange_wool", "etoffe_b": "white_wool", "parasol": "acacia_leaves 6 oak_leaves 1", "ecorce": "acacia_wood", "bouillon": "bubble_column", "ame": "soul_sand", "dore": "gold_block", "mousse2": "moss_block 2 rooted_dirt 1",
    "bambou": "bamboo_block", "feuille": "oak_leaves", "feuille2": "azalea_leaves", "erable": "orange_wool 3 orange_terracotta 1", "erable2": "orange_wool 2 yellow_terracotta 1 honeycomb_block 1", "erable3": "red_wool 2 nether_wart_block 2", "prunier": "cherry_leaves", "prunier2": "cherry_leaves 4 pink_wool 1", "pin": "spruce_leaves", "pin2": "dark_oak_leaves",
    "acier": "iron_block", "acier2": "light_gray_concrete", "acier3": "iron_block 6 smooth_quartz 1", "cuivre": "waxed_copper_block", "bronze": "waxed_exposed_copper 3 waxed_weathered_copper 1", "pierre": "smooth_sandstone 4 sandstone 1", "pierre2": "cut_sandstone 2 sandstone 2", "tigre": "orange_terracotta", "tigre2": "terracotta", "raie": "blackstone 3 polished_blackstone 1", "creme": "smooth_sandstone 3 bone_block 1", "langue": "red_terracotta",
    "ocre": "terracotta 3 red_sandstone 2", "ocre2": "red_sandstone 1 smooth_red_sandstone 1 white_terracotta 1", "ocre3": "red_terracotta 3 brown_terracotta 1", "danxia": "red_terracotta 3 terracotta 2", "danxia2": "terracotta 3 granite 2", "danxia3": "red_terracotta 2 brown_terracotta 2", "danxia4": "white_terracotta 3 terracotta 1", "banniere": "red_wool", "culture": "moss_block",
    "lame": "white_concrete", "lame2": "clay", "lamef": "cyan_terracotta", "tranchant": "smooth_quartz", "tuile": "lapis_block", "tuileb": "blue_concrete", "rune": "light_blue_concrete", "pave": "polished_diorite 5 calcite 2 smooth_stone 2", "faille": "cobbled_deepslate 2 tuff 3", "dorure": "yellow_terracotta", "muret": "calcite", "fenetre": "ctdmod:court_lattice", "arete": "ctdmod:black_roof_tiles[facing=north]", **{"b" + f[0]: f"ctdmod:black_roof_slope[facing={f},half=bottom,shape=straight,waterlogged=false]" for f in ("north", "south", "east", "west")}, "faitex": "ctdmod:black_roof_ridge[axis=x]", "faitez": "ctdmod:black_roof_ridge[axis=z]", **{"p" + c + h: f"ctdmod:black_gentle_roof_slope[facing={f},half={v},shape=straight,waterlogged=false]" for c, f in (("n", "north"), ("s", "south"), ("e", "east"), ("w", "west")) for h, v in (("b", "bottom"), ("t", "top"))}}
def lu(a):
    """« nom[a=b,c=d] » -> nom, propriétés."""
    n, _, p = a.partition("["); return n, dict(x.split("=") for x in p[:-1].split(",")) if p else None
TOITS = {"ardoise": "deepslate_tile", "ardoiseb": "deepslate_tile", "noir": "polished_blackstone_brick", "brique": "waxed_cut_copper", "briqueb": "waxed_cut_copper", "jade": "waxed_oxidized_cut_copper", "jadeb": "waxed_oxidized_cut_copper", "ambre": "bamboo_mosaic", "ambreb": "bamboo_mosaic", "pourpre": "red_nether_brick", "pourpreb": "red_nether_brick", "azur": "dark_prismarine", "azurb": "dark_prismarine", "or": "bamboo_mosaic"}
SOLT = ("herbe", "herbe2", "mousse", "terre", "roche", "roche2", "roche3", "sable", "chemin", "ocre", "ocre2", "ocre3", "danxia", "danxia2", "danxia3", "danxia4", "faille")      # ce qu'un chemin a le droit d'entailler
MOUS = ("bambou", "feuille", "feuille2", "erable", "erable2", "erable3", "prunier", "prunier2", "pin", "pin2", "mousse", "parasol"); AXE = ("bois3", "rouge2", "bambou")

SECTE = {
 "peng": dict(marge=(74, 74, 60, 14), pente=1.9, bois=1600, essence=None, pave=("dalle", "stone_brick"), depart="s", roles={}, arene=None),
 "namgung": dict(marge=(50, 50, 40, 40), pente=1.1, bois=170, essence=(("pin", "pin2"), 9, 16, 4, "sapin"), pave=("pave", "polished_diorite"), depart="s", roles={}, arene=None, marche="ctdmod:murim_stairs", toits={"ardoise": "ctdmod:black_roof", "ardoiseb": "ctdmod:black_roof", "noir": "ctdmod:black_roof"},
  mix={"blanc": "ctdmod:white_plaster", "ardoise": "ctdmod:black_roof_tiles[facing=north]", "ardoiseb": "ctdmod:black_roof_tiles[facing=north]", "noir": "ctdmod:black_roof_tiles[facing=north]", "bois2": "ctdmod:murim_planks", "bois3": "ctdmod:murim_beam[axis=y]", "treillis": "ctdmod:murim_balustrade"}),
 "yang": dict(marge=(84, 84, 80, 90), pente=2.3, bois=420, essence=(("erable", "erable2"), 8, 13, 5, "rond"), chute=.62, prairie=40, couches=("danxia", "danxia2", "danxia", "danxia3", "danxia4"), pave=("dalle", "stone_brick"), depart="s", roles={(200, 112): ("chef", "Tour de Tianbo"), (244, 128): ("maitre", "Logis du général en second"), (244, 96): ("conseil", "Salle des cartes"), (272, 128): ("the", "Pavillon de thé"), (270, 97): ("ancetres", "Salle des ancêtres"), (156, 128): ("maitre", "Logis de la générale"), (156, 96): ("etude", "Salle des stratégies"), (128, 128): ("armes", "Armurerie du pont"), (130, 97): ("maitre", "Logis des officiers"), (112, 112): ("garde", "Porte ouest"), (288, 112): ("garde", "Porte est"), (40, 112): ("dortoir", "Caserne des lanciers"), (40, 78): ("refectoire", "Mess de l'armée"), (22, 54): ("reserve", "Écurie"), (58, 44): ("forge", "Forge des lances"), (360, 112): ("famille", "Grande maison Yang"), (366, 80): ("famille", "Maison de l'est"), (340, 56): ("cuisine", "Cuisines"), (374, 50): ("reserve", "Grenier"), (364, 150): ("famille", "Maison des cousins"), (340, 176): ("famille", "Maison du jardin"), (372, 186): ("marche", "Marché"), (112, 214): ("dortoir", "Caserne de la berge"), (136, 228): ("garde", "Maison du passeur"), (94, 236): ("dortoir", "Caserne des recrues"), (104, 56): ("dortoir", "Caserne du nord"), (292, 52): ("famille", "Maison des pêcheurs"), (318, 222): ("soins", "Maison des bains")},
   arene=(200, 112, 3, 60, 34, "lance")),
 "taoistes": dict(marge=(84, 84, 80, 84), pente=2.3, bois=420, essence=(("prunier", "prunier2"), 7, 11, 4, "rond"), chute=.3, couches=("danxia", "danxia3", "danxia2", "danxia3", "danxia4"), pave=("dalle", "stone_brick"), depart="s", roles={(142, 77): ("chef", "Grand hall des Maîtres"), (206, 44): ("priere", "Autel du Tonnerre")}, cycle=["chef", "talismans", "etude", "dortoir", "cuisine", "maitre", "dortoir", "dortoir", "refectoire", "the", "alchimie", "soins", "dortoir", "dortoir", "dortoir", "priere", "famille", "famille", "famille", "famille", "famille", "marche", "famille", "reserve"],
   arene=(206, 34, 6, 44, 26, "eclair"))}
NOMS = {"famille": "Maison familiale", "marche": "Échoppe", "garde": "Corps de garde", "cuisine": "Cuisine", "refectoire": "Réfectoire", "reserve": "Réserve", "dortoir": "Dortoir des disciples", "armes": "Salle d'armes", "etude": "Salle d'étude", "maitre": "Logis d'un maître", "soins": "Maison de soins", "ancetres": "Salle des ancêtres", "forge": "Forge", "the": "Maison de thé", "alchimie": "Salle des pilules", "conseil": "Salle du conseil", "chef": "Grand hall", "priere": "Salle de prière", "talismans": "Salle des talismans"}
TITRE = {"peng": "Famille Peng", "namgung": "Famille Namgung", "yang": "Famille Yang", "taoistes": "Maîtres célestes"}
# (contre les murs, au milieu, lits par étage)
THEME = {"dortoir": (["chest", "barrel", "scroll_rack", "sword_rack", "chest"], ["tea_table"], 10), "famille": (["chest", "barrel", "lotus_vase", "herb_rack", "barrel", ":smoker"], ["tea_table"], 5), "maitre": (["sword_rack", "scroll_rack", "penjing", "chest", "ink_scroll"], ["guqin_table"], 2), "chef": (["temple_banner", "sword_rack", "scroll_rack", "incense_burner", "penjing", "lotus_vase"], ["trone"], 1),
 "conseil": (["scroll_rack", "temple_banner", "ink_scroll", "lotus_vase"], ["conseil"], 0), "ancetres": (["ancestor_tablet", "incense_burner", "ancestor_tablet", "lotus_vase"], ["autel"], 0), "refectoire": (["barrel", "lotus_vase", "barrel", "herb_rack"], ["tables"], 0), "cuisine": (["barrel", ":smoker", "herb_rack", "barrel", ":furnace"], ["tables"], 0), "reserve": (["barrel", "barrel", "chest", "barrel", ":hay_block"], [":hay_block"], 0),
 "garde": (["sword_rack", "barrel", "war_drum", "chest"], ["war_table"], 3), "marche": (["barrel", "chest", "herb_rack", "barrel", "lotus_vase"], ["tables"], 2), "soins": (["apothecary_cabinet", "pill_shelf", "herb_rack", "barrel"], ["tea_table"], 6), "armes": (["sword_rack", "sword_rack", "war_drum", "smith_rack"], ["cercle"], 0), "forge": (["smith_rack", "quenching_trough", "sword_rack", "barrel", "smith_rack"], ["spirit_anvil", "forge_hearth"], 0),
 "etude": (["scroll_rack", ":bookshelf", "ink_scroll", ":bookshelf", "scroll_rack"], ["tables"], 0), "the": (["lotus_vase", "penjing", "tea_table", "barrel"], ["tables"], 0), "alchimie": (["pill_shelf", "apothecary_cabinet", "herb_rack", "barrel"], ["alchemy_cauldron"], 0), "priere": (["incense_burner", "ancestor_tablet", "scroll_rack", "lotus_vase"], ["autel"], 0), "talismans": (["scroll_rack", "ink_scroll", "incense_burner", ":bookshelf", "scroll_rack"], ["tables"], 0)}


def capture(nom):
    """Rejoue la maquette sans la dessiner."""
    pris = {}
    def faux(q, *a, **k): pris.update(q=q, lieux=a[8] if len(a) > 8 else [])
    sectes.planche, sectes.OUT = faux, None; {"peng": sectes.peng, "namgung": sectes.namgung, "yang": sectes.yang, "taoistes": sectes.tao}[nom](); return pris["q"]

def flou(a, r):
    """Moyenne sur un carré de côté 2r+1."""
    for ax in (0, 1): p = np.pad(a, [(r + 1, r) if k == ax else (0, 0) for k in (0, 1)], mode="edge").cumsum(ax); n = a.shape[ax]; a = (np.take(p, range(2 * r + 1, n + 2 * r + 1), ax) - np.take(p, range(0, n), ax)) / (2 * r + 1)
    return a
def gros(a, r):
    """Plus grand voisin à r cases."""
    for _ in range(r): a = np.maximum.reduce([a, np.roll(a, 1, 0), np.roll(a, -1, 0), np.roll(a, 1, 1), np.roll(a, -1, 1)])
    return a
def talus(v, C):
    """Prolonge le relief jusqu'à la plaine : contour irrégulier, falaises en gradins, lacs et cascade."""
    W, E, N, S = C["marge"]; pente = C["pente"]; nx, ny, nz = v.shape; out = np.zeros((nx + W + E, ny, nz + N + S), np.uint8); out[W:W + nx, :, N:N + nz] = v; sh = out.shape[::2]
    ok = np.isin(v, [m(t) for t in SOLT]); eau = v == m("eau"); ht = np.cumprod(ok | eau, 1).sum(1); X, Z = np.meshgrid(np.arange(sh[0]), np.arange(sh[1]), indexing="ij"); px, pz = np.clip(X - W, 0, nx - 1), np.clip(Z - N, 0, nz - 1); d = np.hypot(X - W - px, Z - N - pz); hb = ht[px, pz].astype(float); dehors = d > 0
    mouille = eau[np.arange(nx)[:, None], np.maximum(0, ht - 1), np.arange(nz)[None]][px, pz] & dehors; b1, b2, b3 = bruit(*sh, 34, 21), bruit(*sh, 11, 22), bruit(*sh, 5, 23); lim = np.minimum.reduce([X, sh[0] - 1 - X, Z, sh[1] - 1 - Z]); place = d + lim
    h = hb.copy()                                                        # plus on s'éloigne, moins on suit le bord : pas de longues rayures
    for r in (3, 8, 18, 32): t = np.clip((d - r * .5) / r, 0, 1); h = h * (1 - t) + flou(hb, r) * t
    e = np.minimum(place * .42, 3 + 30 * np.clip(b1 * 1.5 - .3, 0, 1) + 7 * b2); x = np.maximum(0, d - e); h = h - np.minimum(d, e) * .12 - x * pente * (.75 + .9 * b2) + (b3 - .5) * 2.4 * np.minimum(1, d / 5)
    g = 9 + 7 * b1; f = h / g; k = f - np.floor(f); marche = g * (np.floor(f) + np.clip(k * 2.4 - .7, 0, 1)); h = np.where(h > 10, h * .35 + marche * .65, h); h = np.minimum(h, lim * (1.2 + b2))
    niv = np.where(mouille, hb, 0); rive = np.minimum(place * .5, 7 + 24 * b1 + 5 * b2); lac = mouille & (d < rive); bord = gros(np.where(lac, niv, 0), 4) * ~lac; H = np.where(bord > 0, np.maximum(h, bord + 1 + (b3 > .6)), h); loin = mouille & ~lac; H = np.where(loin, np.maximum(H, np.minimum(niv + 1, niv + 1 - (d - rive - 4) * (.55 + .5 * b2))), H); H = np.where(lac, niv, np.where(hb < 1, 0, H))
    chute = None
    if C.get("chute"):                                                   # le trop-plein du lac tombe dans un bassin, au sud
        col = np.nonzero(mouille[W:W + nx, sh[1] - S + 1])[0] + W; xc = int(np.quantile(col, C["chute"])); z0 = sh[1] - S; zc = z0 + int(rive[xc, z0 + 2:].min()) + 6; L = int(hb[xc, z0 + 1]); u = np.abs(X - xc) - 2 * b3; canal = (u < 5) & (Z >= z0) & (Z <= zc); H[canal] = L; lac |= canal; niv[canal] = L; H = np.where((u < 9) & (Z >= z0) & (Z <= zc) & ~lac, np.maximum(H, L + 1), H)
        bas = (np.hypot((X - xc) / 17, (Z - zc - 12) / 13) + .25 * (b2 - .5) < 1) & (Z > zc) & (Z < sh[1] - 3); berge = (gros(bas * 1., 3) > 0) & ~bas & (Z > zc); H[bas] = 3; H[berge] = np.where(np.abs(X - xc) < 12, 4, np.clip(H, 4, 6))[berge]; tombe = (u < 5) & (Z == zc + 1); chute = (bas, tombe, L)
    H = np.round(np.clip(H, 0, ny - 1)).astype(int); H[~dehors] = ht[px, pz][~dehors]; gx, gz = np.gradient(H.astype(float)); plat = np.hypot(gx, gz) < 1.25; dur = [m(t) for t in SOLT if t not in ("herbe", "herbe2", "sable", "terre", "mousse", "chemin")]; haut = v[px, np.maximum(0, ht[px, pz] - 1), pz]; haut = np.where(np.isin(haut, [m("sable"), m("herbe2")]) & (d < e + 4 + 10 * b3), haut, m("herbe")); hr = C.get("couches", ("roche", "roche2", "roche3"))
    vire = np.round((b2 - .5) * 6 + (b1 - .5) * 8).astype(int)
    for y in range(ny):
        k = dehors & (y < H)
        if not k.any(): break
        roc = np.array([m(t) for t in hr])[((y + vire[k]) // 4 * 7 // 3) % len(hr)]; out[:, y, :][k] = np.where((y == H[k] - 1) & plat[k], haut[k], np.where((y > H[k] - 4) & plat[k], m("terre"), roc))
        k2 = k & lac & (y >= np.maximum(1, niv - 14)); out[:, y, :][k2] = m("eau")
    if chute:
        bas, tombe, L = chute; out[:, 1:3, :][np.broadcast_to(bas[:, None], (sh[0], 2, sh[1]))] = m("eau"); out[:, 3:, :][np.broadcast_to(bas[:, None], (sh[0], ny - 3, sh[1]))] = 0; out[:, 3:L, :][np.broadcast_to(tombe[:, None], (sh[0], L - 3, sh[1]))] = m("ecume")
    q = maquette.Maquette(sh[0], ny, sh[1], 31); q.v = out; R = q.R; libre = dehors & plat & ~lac & (H > 1) & (gros(lac * 1., 3) == 0) & (lim > 6)
    if chute: libre &= ~(gros(chute[0] * 1., 4) > 0)
    for x, z in zip(R.integers(8, sh[0] - 8, C["bois"]), R.integers(8, sh[1] - 8, C["bois"])):
        if libre[x, z] and b1[x, z] * .6 + b2[x, z] * .6 > .5: t = C["essence"]; q.bambou(x, z) if t is None else q.arbre(x, z, int(R.integers(t[1], t[2])), t[0], t[3], genre=t[4])
    if C.get("prairie"):                                                 # le plateau de sable n'est pas nu : plaques d'herbe sèche
        n = bruit(*sh, 15, 41) + .35 * bruit(*sh, 4, 42); s_ = out == m("sable"); s_[:, :-1] &= out[:, 1:] == 0; k = s_ & (np.arange(ny)[None, :, None] > C["prairie"]) & (n[:, None] > .74); out[k] = m("herbe"); k = s_ & (np.arange(ny)[None, :, None] > C["prairie"]) & (n[:, None] > .66) & ~k; out[k] = m("chemin")
    return out

def faux_mur(s, x0, y0, z0, x1, y1, z1, griffes=()):
    """Les blocs qui bouchent le passage, vus de loin : copie en miroir de la paroi d'à côté, mêmes taches, mêmes matières, avec des blocs en retrait."""
    A, nm = s.A, s.nm; B = A[x0:x1 + 1, y0:y1 + 1, z0:z1 + 1]; F = np.zeros_like(B); creux = bruit(F.shape[0], F.shape[1], 1.4, 77); cx = (x0 + x1) // 2; manque = 0
    for i, j, k in np.argwhere(s.Flib[B]).tolist():
        if k == F.shape[2] - 1 and creux[i, j] < .36: continue
        x, y, z = x0 + i, y0 + j, z0 + k
        if (x, y, z) in griffes: F[i, j, k] = s.id("blackstone"); continue
        sg = 1 if x > cx else -1; bord = x1 if sg > 0 else x0
        for d in range(1, 12):
            n = nm[A[2 * bord - x + sg * d, y, z]]
            if n in ("stone", "andesite", "tuff", "cobblestone", "cobbled_deepslate", "deepslate", "diorite", "mossy_cobblestone"): F[i, j, k] = A[2 * bord - x + sg * d, y, z]; break
        else: F[i, j, k] = s.id("stone"); manque += 1
    dit("faux mur", Counter(nm[v] for v in F[F > 0].tolist()).most_common(), "sans modèle", manque); return F

class Chantier:
    def __init__(s, nom):
        s.nom, s.C = nom, SECTE[nom]; q = s.q = capture(nom); W, E, N, S = s.C["marge"]; s.dx, s.dz = W, N; v = talus(q.v, s.C); nx, ny, nz = v.shape; ny += 6; s.v = np.zeros((nx, ny, nz), np.uint8); s.v[:, :ny - 6] = v; s.w = World(0, 0, 0, nx - 1, ny - 1, nz - 1); s.A = s.w.a; s.R = np.random.default_rng(8); s.DATA, s.LIEUX, s.lits = {}, [], 0; s.reserve = np.zeros((nx, nz), bool); dit(nom, "volume", v.shape, "bâtiments", len(q.bats)); s.convertir()
    def id(s, n, **p): return s.w.id(n, p.items()) if n else 0
    def convertir(s):
        v, A, w = s.v, s.A, s.w; X, Y, Z = np.indices(v.shape, np.int32); g = ((X * 73856093 ^ Y * 19349663 ^ Z * 83492791) & 0xffff) % 1000; fl = (bruit(v.shape[0], v.shape[2], 6, 4) * 1000).astype(int)[:, None, :]
        for n, (i, _) in COUL.items():
            k = v == i
            if not k.any(): continue
            t = s.C.get("mix", {}).get(n, MIX[n])
            if t is None: continue
            p = t.split(); ids, pds = [], []
            for a, b in zip(p[::2], p[1::2] or ["1"]):
                a, exact = lu(a); pr = exact if exact is not None else {"axis": "y"} if a.endswith(("_log", "_wood", "bone_block", "bamboo_block")) else {"snowy": "false"} if a in ("grass_block", "podzol") else {"level": "0"} if a == "water" else {"persistent": "true", "distance": "1", "waterlogged": "false"} if a.endswith("leaves") else {"facing": "south"} if a.startswith(MOD) and not a.endswith(("_plaster", "_planks", "_balustrade", "_lattice")) else {"lit": "true", "facing": "south", "signal_fire": "false", "waterlogged": "false"} if a == "campfire" else {"drag": "false"} if a == "bubble_column" else {}
                if n == "ecume": pr = {"level": "8"}
                ids.append(w.id(a, pr.items())); pds.append(int(b))
            c = np.cumsum(pds) / sum(pds) * 1000; r = (g[k] if n not in ("herbe", "roche", "roche2", "roche3") else ((g + np.broadcast_to(fl, v.shape)) // 2)[k]); A[k] = np.array(ids)[np.minimum(np.searchsorted(c, r, "right"), len(ids) - 1)]
        del X, Y, Z
        e = v == m("eau"); w_ = e | (v == m("ecume")); au = np.zeros_like(e); au[:, :-1] = w_[:, 1:]; vide = v == 0; co = np.roll(vide, 1, 0) | np.roll(vide, -1, 0) | np.roll(vide, 1, 2) | np.roll(vide, -1, 2); co[:, 1:] |= vide[:, :-1]; A[e & au & co] = w.id("water", {"level": "8"}.items())
        ha = np.zeros_like(v, bool); ha[:, :-1] = v[:, 1:] == 0; ha[:, -1] = True; plein = v > 0; D = {(1, 0): np.roll(plein, -1, 0), (-1, 0): np.roll(plein, 1, 0), (0, 1): np.roll(plein, -1, 2), (0, -1): np.roll(plein, 1, 2)}
        for n, t in {**TOITS, **s.C.get("toits", {})}.items():              # bord de tuiles -> escaliers tournés vers le faîte
            k = (v == m(n)) & ha
            for (a, b), f in NOMF.items(): e = k & ~D[-a, -b] & D[a, b]; A[e] = w.id(t + "_stairs", {"facing": f, "half": "bottom"}.items()); k &= ~e
        bas = np.zeros_like(plein); bas[:, 1:] = plein[:, :-1]
        for n, t in (("dalle", "stone_brick_stairs"), ("dalle2", "stone_brick_stairs"), ("bois2", s.C.get("marche", "spruce_stairs")), ("pave", "polished_diorite_stairs")):        # une vraie marche là où le sol monte d'un bloc
            k = (v == m(n)) & ha
            for (a, b), f in NOMF.items(): sous = np.roll(np.roll(bas, a, 0), b, 2); e = k & ~D[-a, -b] & D[a, b] & sous; A[e] = w.id(t, {"facing": f, "half": "bottom"}.items()); k &= ~e
        # lampions posés au sol : lampadaire ; lanterne sans rien au-dessus : lampadaire ou rien
        k = np.argwhere(v == m("lampion"))
        for x, y, z in k.tolist():
            if not plein[x, y + 1, z]: A[x, y, z] = 0 if not (y and plein[x, y - 1, z]) else s.id(MOD + "stone_lantern", lit="true") if s.nom == "namgung" and v[x, y - 1, z] not in (m("bois2"), m("bois3"), m("treillis")) else s.id(MOD + "floor_lamp", facing="south")
        bb = np.argwhere((v == m("feu")) & ha)
        s.toits = np.isin(v, [m(n) for n in TOITS]); dit("converti", len(w.palette), "blocs différents")
    # ---- classes de blocs
    def classes(s):
        nm = [p[0] if p else "" for p in s.w.palette]; pr = [dict(p[1]) if p else {} for p in s.w.palette]; s.nm = nm
        f = lambda g: np.array([g(n, p) for n, p in zip(nm, pr)]); terre = {x for t in SOLT for x in MIX[t].split()[::2]}; mou = {x for t in MOUS for x in MIX[t].split()[::2]}
        s.Flib = f(lambda n, p: not n or n in ("light", "lily_pad", "sugar_cane", "short_grass", "fern") or n.endswith("carpet")); s.Fdur = f(lambda n, p: bool(n) and n not in terre and n not in mou and n != "water" and n not in ("light",)); s.Fhaut = f(lambda n, p: n.endswith(("_wall", "_fence", "_balustrade"))); s.Feau = f(lambda n, p: n in ("water", "bubble_column")); s.Fmou = f(lambda n, p: n in mou and n != "moss_block"); s.Fopa = f(lambda n, p: bool(n) and is_full(n, p) and not n.endswith("leaves") and "froglight" not in n and n not in ("sea_lantern", "shroomlight"))
        src = {MOD + "palace_lantern": 15, MOD + "floor_lamp": 15, MOD + "stone_lantern": 14, "sea_lantern": 15, "ochre_froglight": 15, "pearlescent_froglight": 15, "shroomlight": 15, "campfire": 15}; s.Femi = np.array([int(p.get("level", 0)) if n == "light" else src.get(n, 0) for n, p in zip(nm, pr)], np.uint8)
    def marchable(s):
        s.classes(); A = s.A; Fr = s.Flib[A]; b = np.zeros(A.shape, bool); b[:, 1:-1] = Fr[:, 1:-1] & Fr[:, 2:] & ~(Fr | (s.Fhaut | s.Feau | s.Fmou)[A])[:, :-2]; s.Fr, s.S = Fr, b; return b
    def local(s, b):
        """Recalcule les cases marchables dans une boîte seulement."""
        s.classes(); g = tuple(slice(max(0, c.start - 1), c.stop + 2) for c in b); A = s.A[g]; Fr = s.Flib[A]; n = np.zeros(A.shape, bool); n[:, 1:-1] = Fr[:, 1:-1] & Fr[:, 2:] & ~(Fr | (s.Fhaut | s.Feau | s.Fmou)[A])[:, :-2]; i = tuple(slice(c.start - d.start, c.stop - d.start) for c, d in zip(b, g)); s.Fr[b] = Fr[i]; s.S[b] = n[i]
    def parcourt(s, dep, vu=None):
        """Toutes les cases où un joueur arrive à pied (montée 1, descente 3)."""
        S, Fr = s.S, s.Fr; nx, ny, nz = S.shape; vu = np.zeros(S.shape, bool) if vu is None else vu; f = np.array([p for p in dep if S[tuple(p)]], int).reshape(-1, 3); vu[tuple(f.T)] = True
        while len(f):
            N = []
            for a, b in NOMF:
                for d in (0, 1, -1, -2, -3):
                    p = f + (a, d, b); o = (p[:, 0] >= 0) & (p[:, 0] < nx) & (p[:, 2] >= 0) & (p[:, 2] < nz) & (p[:, 1] > 0) & (p[:, 1] < ny - 3); p, g = p[o], f[o]; t = tuple(p.T); o = S[t] & ~vu[t]
                    if d == 1: o &= Fr[g[:, 0], g[:, 1] + 2, g[:, 2]]
                    if d < 0: o &= Fr[p[:, 0], g[:, 1] + 1, p[:, 2]] & Fr[p[:, 0], g[:, 1], p[:, 2]]
                    p = p[o]; vu[tuple(p.T)] = True; N.append(p)
            f = np.unique(np.concatenate(N), axis=0)
        return vu
    # ---- intérieurs
    def put(s, x, y, z, n, **p): s.w.put(int(x), int(y), int(z), n, **p)
    def vide(s, x0, y0, z0, x1, y1, z1, n=None, **p): s.w.fill(int(x0), int(y0), int(z0), int(x1), int(y1), int(z1), n, **p)
    def libre(s, x, y, z): return s.w.get(x, y, z) is None
    def colimacon(s, x, z, y0, y1, r, pas, nu=True):
        """Demi-marches en rond : y0 = premier sol où l'on pose le pied, y1 = sol d'arrivée."""
        for dx in range(-r, r + 1):
            for dz in range(-r, r + 1):
                d = math.hypot(dx, dz)
                if d > r + .42 or (r == 1 and False): continue
                for y in range(y0, y1 + (4 if nu else 0)): s.put(x + dx, y, z + dz, None)
        for y in range(y0 - 0, y1 + 1): s.put(x, y, z, "stripped_dark_oak_log", axis="y")
        haut = 2 * (y1 - y0); tours = (y1 - y0) / pas; k = {}
        for i in range(int(tours * 360) + (110 if r > 1 else 50)):                            # après la dernière marche, un palier d'un quart de tour pour sortir
            h = min(i / 360 * pas * 2, haut - 1)                                      # en demi-blocs
            for d in np.arange(1, r + .45, .34): dx, dz = round(d * math.cos(math.radians(i))), round(d * math.sin(math.radians(i))); (dx or dz) and k.setdefault((dx, dz), {}).setdefault(int(i // 360), int(h))
        for (dx, dz), t in k.items():
            for h in t.values():
                h += 1
                if h > haut: continue
                y = y0 + (h - 1) // 2; s.put(x + dx, y, z + dz, "spruce_slab" if r < 4 else "stone_brick_slab", type="bottom" if h % 2 else "top" if r < 4 else "double", waterlogged="false")
    def objet(s, x, y, z, n, f):
        if not s.libre(x, y, z) or s.libre(x, y - 1, z) or s.garde.get((x, z)): return False
        if n == "barrel": s.put(x, y, z, n, facing="up", open="false")
        elif n == "chest": s.put(x, y, z, n, facing=f, type="single", waterlogged="false")
        elif n in (":smoker", ":furnace"): s.put(x, y, z, n[1:], facing=f, lit="true")
        elif n == ":hay_block": s.put(x, y, z, "hay_block", axis="y")
        elif n[0] == ":": s.put(x, y, z, n[1:])
        else: s.put(x, y, z, MOD + n, facing=f)
        return True
    def panneau(s, x, y, z, rot, texte):
        if not s.libre(x, y, z) or s.libre(x, y - 1, z): return
        l, c = [""], texte.split()
        for t in c: l = l[:-1] + [(l[-1] + " " + t).strip()] if len(l[-1] + t) < 14 else l + [t]
        l = ([""] if len(l) < 3 else []) + l + ["", "", ""]; s.put(x, y, z, "dark_oak_sign", rotation=str(rot), waterlogged="false"); q = {"messages": ['"' + t + '"' for t in l[:4]], "color": "yellow", "has_glowing_text": True}; s.DATA[x, y, z] = {"id": "minecraft:sign", "is_waxed": True, "front_text": q, "back_text": q}
    def interieurs(s):
        C = s.C; cyc = iter(C.get("cycle", [])); s.garde = {}; cpt = Counter()
        for B in s.q.bats:
            cle = (B["x"], B["z"]); r = (B["role"], B["nom"]) if "role" in B else C["roles"].get(cle) or next((v for k, v in C["roles"].items() if abs(k[0] - cle[0]) + abs(k[1] - cle[1]) < 7), None); role = r[0] if r else next(cyc, "famille"); cpt[role] += 1; B["role"] = role; B["nom"] = r[1] if r else NOMS[role] + (f" {cpt[role]}" if cpt[role] > 1 else "")
        for B in s.q.bats: s.maison(B)
        s.murs = np.zeros(s.A.shape, bool)
        for B in s.q.bats:
            x, z, a, c = B["x"] + s.dx, B["z"] + s.dz, B["l"] // 2, B["p"] // 2; y0, y1 = B["etages"][0][2], B["etages"][-1][2] + B["etages"][-1][3] + 5; s.murs[x - a - 1:x + a + 2, y0 - 1:y1, z - c - 1:z + c + 2] = True
        for x, z, y0, y1, R, t, pas in getattr(s.q, "helices", []): s.colimacon(x + s.dx, z + s.dz, y0, y1, R, pas); s.murs[x + s.dx - R:x + s.dx + R + 1, y0:y1, z + s.dz - R:z + s.dz + R + 1] = True
        for x, y, z, n, f in getattr(s.q, "objets", []): x += s.dx; z += s.dz; s.mannequin(x, y, z) if n == "mannequin" else s.put(x, y, z, MOD + lu(n)[0], facing=f, **(lu(n)[1] or {})) if s.libre(x, y, z) else dit("   objet gêné", n, x - s.dx, y, z - s.dz)
        dit("meublé", "lits", s.lits, dict(cpt))
    def mannequin(s, x, y, z):
        """Homme de bois : poteau, trois bras, tête de paille."""
        for h in range(2): s.put(x, y + h, z, "stripped_spruce_log", axis="y")
        for a in (-1, 1): s.put(x + a, y + 1, z, "dark_oak_fence", east="true" if a < 0 else "false", west="true" if a > 0 else "false", north="false", south="false", waterlogged="false")
        s.put(x, y + 2, z, "hay_block", axis="y")
    def puits(s):
        """Escalier d'honneur en demi-marches autour d'un vide, 5 de large, un palier à chaque demi-tour ; puis une volée droite."""
        P = getattr(s.q, "puits", None)
        if not P: return
        x, z, r, y0 = P["x"] + s.dx, P["z"] + s.dz, P["r"], P["y0"]; H = 2 * (P["y1"] - y0); D = P["tours"] * 2; pas = H / D; fin = P["tours"] * 360
        for dx in range(-r - 1, r + 2):
            for dz in range(-r - 1, r + 2):
                d = math.hypot(dx, dz)
                if not 3.7 <= d <= r + .45: continue
                a = (math.degrees(math.atan2(dz, dx)) - P["a0"]) % 360
                while a <= fin + P.get("deborde", 8):
                    k, t = divmod(min(a, fin), 180); h = H if a >= fin else min(H, int(pas * (k + min(1, max(0, (t - 26) / 150))))); y = y0 + h // 2; a += 360
                    if h % 2: s.put(x + dx, y, z + dz, "stone_brick_slab", **SL)
                    if h: s.put(x + dx, y - 1, z + dz, "stone_bricks"); s.put(x + dx, y - 2, z + dz, "polished_andesite") if y - 2 >= y0 else None
                    if d < 4.6 and h > 1: s.put(x + dx, y + h % 2, z + dz, "stone_brick_wall")
                    elif abs(d - 7) < .5 and (a + 40) % 120 < 7 and y - 3 > y0 + 5: s.put(x + dx, y - 3, z + dz, MOD + "palace_lantern", facing="south")
        for y in range(y0 + 7, P["y1"] + (11 if P.get("ouvert") else 9)): s.put(x, y, z, "chain", axis="y") if (y - y0) % 12 else s.put(x, y, z, "shroomlight")
        n = P["sortie"] - P["y1"]
        for i in range(-2, n + 1):
            X, y = x + r + 1 + i, P["y1"] + max(0, i)
            for Z in range(z - 2, z + 2):
                for h in range(6): s.put(X, y + (i >= 0) * (i < n) + h, Z, None)
                if 0 <= i < n: s.put(X, y, Z, "stone_brick_stairs", facing="east", half="bottom", shape="straight", waterlogged="false"); s.put(X, y - 1, Z, "stone_bricks"); s.put(X, y - 2, Z, "stone_bricks")
                elif i < 0: s.put(X, y - 1, Z, "stone_bricks")
        if P.get("ouvert"): return
        # en haut : garde-corps et paravents, le trou ne se voit pas depuis la salle
        y = P["sortie"]; X0 = x + r + 1 + n - 7
        for X in range(X0 - 1, x + r + 1 + n): s.put(X, y, z + 2, "dark_oak_fence", east="true", west="true", north="false", south="false", waterlogged="false")
        for X in range(X0 - 2, x + r + n + 3): s.libre(X, y, z + 4) and s.put(X, y, z + 4, MOD + "folding_screen", facing="south")
    def voile(s):
        """Formation ancienne de Dissimulation : de loin, tout le monde voit un mur plein à la place du passage."""
        V = getattr(s.q, "voile", None)
        if not V: return
        (cx, cy, cz), r = V["coeur"], V["rayon"]; cx += s.dx; cz += s.dz; x0, y0, z0, x1, y1, z1 = V["boite"]; x0 += s.dx; x1 += s.dx; z0 += s.dz; z1 += s.dz; s.classes()
        for a in (-r, r):
            for b in (-r, r): assert s.Fdur[s.A[cx + a, cy, cz + b]] or not s.Flib[s.A[cx + a, cy, cz + b]], ("drapeau à l'air", a, b); s.put(cx + a, cy, cz + b, MOD + "formation_flag", lit="true")
        F = faux_mur(s, x0, y0, z0, x1, y1, z1, {(a + s.dx, b, c + s.dz) for a, b, c in V["griffes"]})
        s.ferme = F; s.coeur = (cx, cy, cz); s.put(cx, cy, cz, MOD + "formation_core", lit="true")
        s.DATA[s.coeur] = {"id": MOD + "formation_core", "Ancient": True, "OwnerName": "", "OwnerXp": 2700, "Radius": r, "Height": 32,  # avec des drapeaux, il faut au moins le niveau avancé
                           "Zone": "round", "CornerLost": ("long", -1), "Breached": False, "EffectData": {"Disguise": {"Template": f"{s.nom}_v1:voile", "X": x0 - cx, "Y": y0 - cy, "Z": z0 - cz}},
            "Inventory": {"Size": 2, "Items": [{"Slot": 0, "id": MOD + "formation_plan", "count": 1, "components": {MOD + "formation": MOD + "concealment"}}]}}
    def maison(s, B):
        x, z = B["x"] + s.dx, B["z"] + s.dz; hui = B.get("hui"); E = B["etages"]; u = F4[B["face"]]; sol = {"famille": "spruce_planks", "chef": "dark_oak_planks"}.get(B["role"], "oak_planks" if B["mur"] == "blanc" else "dark_oak_planks"); hel_ = [h for h in getattr(s.q, "helices", []) if abs(h[0] - B["x"]) < B["l"] // 2 and abs(h[1] - B["z"]) < B["p"] // 2]; hel = [(h[0] + s.dx, h[1] + s.dz, h[4]) for h in hel_]; monte = any(h[2] < E[0][2] + E[0][3] < h[3] for h in hel_)
        ok = [e for e, (a, c, y, hm) in enumerate(E) if min(a, c) - 1 >= (3 if e else 2)]; ok = [e for i, e in enumerate(ok) if e == i]
        if not ok: return
        a, c = E[ok[-1]][:2]; esc = []                                        # une volée sur deux dans l'autre coin : sinon la suivante bouche la sortie
        if len(ok) > 1 and not monte: r = 2 if min(a, c) - 1 >= 5 else 1; sx, sz = -u[0] or -1, -u[1] or -1; esc = [(x + (sx * g if u[1] else sx) * (a - 1 - r), z + (sz * g if u[0] else sz) * (c - 1 - r), r) for g in (1, -1)]
        s.garde = {}
        for cx, cz, r in hel + [(x_ + s.dx, z_ + s.dz, r_) for x_, z_, r_ in B.get("reserve", [])] + (esc[:max(1, min(2, len(ok) - 1))] if esc else []):
            for i in range(-r - 2, r + 3):
                for j in range(-r - 2, r + 3):
                    if max(abs(i), abs(j)) <= r + (1 if r < 4 else 2): s.garde[cx + i, cz + j] = True
        for e in ok:
            a, c, y, hm = E[e]; i, j = a - 1, c - 1; s.vide(x - i, y, z - j, x + i, y + hm - 2, z + j); s.vide(x - i, y - 1, z - j, x + i, y - 1, z + j, sol); s.vide(x - i, y + hm - 1, z - j, x + i, y + hm - 1, z + j, "spruce_planks")
            if not e:                                                     # la porte : 3 de large, 4 de haut, montants de bois, et le passage devant
                d = c if u[1] else a; t = (abs(u[1]), abs(u[0]))
                for k in range(-2, 3):
                    for h in range(hm - 1): X, Z = x + u[0] * d + t[0] * k, z + u[1] * d + t[1] * k; s.put(X, y + h, Z, None) if abs(k) < 2 and h < 4 else s.put(X, y + h, Z, "stripped_dark_oak_log", axis="y")
                    for g in range(1, 5 if not hui else 3):
                        for h in range(4):
                            X, Z = x + u[0] * (d + g) + t[0] * k, z + u[1] * (d + g) + t[1] * k
                            if abs(k) < 2 and s.w.name(X, y + h, Z) not in (None, MOD + "palace_lantern"): s.put(X, y + h, Z, None)
                s.LIEUX.append((B["nom"], x + u[0] * (d - 2), y, z + u[1] * (d - 2)))
                X, Z = x + u[0] * (d + 1) + t[0] * 3, z + u[1] * (d + 1) + t[1] * 3; s.panneau(X, y, Z, {"s": 0, "n": 8, "e": 12, "o": 4}[B["face"]], B["nom"])
            else: s.LIEUX.append((B["nom"] + f", étage {e}", x, y, z))
            if min(i, j) >= 8:                                            # grandes salles : deux rangs de colonnes
                for X in range(-i + 4, i - 3, 6):
                    for Z in (-j + 4, j - 4):
                        if not s.garde.get((x + X, z + Z)): s.vide(x + X, y, z + Z, x + X, y + hm - 2, z + Z, "stripped_mangrove_log", axis="y")
            for X in range(-i + 2, i - 1, 5):
                for Z in range(-j + 2, j - 1, 5): s.put(x + X, y + hm - 2, z + Z, MOD + "palace_lantern", facing="south") if s.libre(x + X, y + hm - 2, z + Z) and not s.garde.get((x + X, z + Z)) else None
        for e, f in zip(ok, ok[1:]):
            if esc: q = esc[e % 2]; s.colimacon(q[0], q[1], E[e][2], E[f][2], q[2], 5 if q[2] == 1 else 7, nu=True)
        for e in ok: s.meubler(B, e, x, z, u)
        s.garde = {}
    def meubler(s, B, e, x, z, u):
        a, c, y, hm = B["etages"][e]; i, j = a - 2, c - 2; murs, mil, nl = THEME[B["role"]]; R = s.R; oc = s.garde
        if s.nom == "taoistes" and e and B["role"] not in ("chef", "priere"): murs, mil, nl = THEME["dortoir"]
        if B["role"] == "chef" and e: murs, mil, nl = THEME["maitre" if e == 1 else "dortoir" if s.nom == "taoistes" else "etude"]
        t = (abs(u[1]), abs(u[0])); prof, larg = (j, i) if u[1] else (i, j); P = lambda l, p: (x + t[0] * l - u[0] * p, z + t[1] * l - u[1] * p)      # l = de côté, p = vers le fond
        for l in (-1, 0, 1):                                              # l'allée de la porte reste libre
            for p in range(-prof - 1, prof): oc.setdefault(P(l, p), l == 0 or p < -prof + 2) 
        pose = 0; dir_ = NOMF[(-u[0], -u[1])]; rang = [(sg * (larg - k), p) for p in range(prof - 1, -prof + 1, -3) for k in range(0, larg - 1, 2) for sg in (-1, 1)]
        for l, p in rang if nl else []:
            if pose >= nl or abs(l) < 2: continue
            A_, B_ = P(l, p), P(l, p + 1)
            if any(oc.get(q) or not s.libre(q[0], y, q[1]) or not s.libre(q[0], y + 1, q[1]) for q in (A_, B_)) or (A_[0] // 48, A_[1] // 48) != (B_[0] // 48, B_[1] // 48): continue
            k = {"maitre": "blue", "chef": "yellow", "soins": "white"}.get(B["role"], "red" if s.nom in ("peng", "yang") else "light_gray"); s.put(A_[0], y, A_[1], k + "_bed", facing=dir_, part="foot", occupied="false"); s.put(B_[0], y, B_[1], k + "_bed", facing=dir_, part="head", occupied="false"); pose += 1
            if B["role"] in ("dortoir", "garde", "famille", "soins") and hm >= 5 and all(s.libre(q[0], y + h, q[1]) for q in (A_, B_) for h in (2, 3)) and y // 48 == (y + 2) // 48:
                for q, pt in ((A_, "foot"), (B_, "head")): s.put(q[0], y + 1, q[1], "spruce_slab", type="top", waterlogged="false"); s.put(q[0], y + 2, q[1], k + "_bed", facing=dir_, part=pt, occupied="false")
                s.lits += 1
        if nl and prof <= 2 and pose < nl:                                # pièce peu profonde : lits couchés le long du fond
            k = "red" if s.nom in ("peng", "yang") else "light_gray"; cote = NOMF[t]; l = -larg
            while l < larg and pose < nl:
                A_, B_ = P(l, prof + 0), P(l + 1, prof + 0); Y = (0,)
                if any(s.garde.get(q) is True or not s.libre(q[0], y + h, q[1]) for q in (A_, B_) for h in (0, 1)) or (A_[0] // 48, A_[1] // 48) != (B_[0] // 48, B_[1] // 48): l += 1; continue
                if hm >= 5 and all(s.libre(q[0], y + h, q[1]) for q in (A_, B_) for h in (2, 3)) and y // 48 == (y + 2) // 48: Y = (0, 2)
                for h in Y:
                    for q, pt in ((A_, "foot"), (B_, "head")): h and s.put(q[0], y + 1, q[1], "spruce_slab", type="top", waterlogged="false"); s.put(q[0], y + h, q[1], k + "_bed", facing=cote, part=pt, occupied="false")
                s.lits += len(Y) - 1; pose += 1; l += 3
        s.lits += pose; ix = int(R.integers(5)); devant = NOMF[u]
        for l, p, f in [(l, prof, devant) for l in range(-larg + 1, larg, 2)] + [(sg * larg, p, NOMF[(-sg * t[0], -sg * t[1])]) for sg in (-1, 1) for p in range(-prof + 1, prof, 2)]:
            X, Z = P(l, p)
            if R.random() < .85 and s.objet(X, y, Z, murs[ix % len(murs)], f): ix += 1
        for n in mil:
            if n == "tables":
                for p in range(-prof + 3, prof - 1, 4):
                    for l in range(-larg + 2, larg - 1):
                        X, Z = P(l, p)
                        if abs(l) < 2 or not s.libre(X, y, Z) or oc.get((X, Z)): continue
                        s.put(X, y, Z, "dark_oak_slab", type="top", waterlogged="false")
                        for g in (-1, 1): X2, Z2 = P(l, p + g); l % 2 and s.objet(X2, y, Z2, "meditation_cushion", NOMF[(u[0] * g, u[1] * g)])
                        if l % 4 == 1: s.put(X, y + 1, Z, MOD + "fruit_offering", facing="north")
            elif n == "conseil":
                for l in range(-min(4, larg - 2), min(4, larg - 2) + 1):
                    X, Z = P(l, 1)
                    if s.libre(X, y, Z): s.put(X, y, Z, "dark_oak_slab", type="top", waterlogged="false"); [s.objet(*P(l, 1 + g)[:1], y, P(l, 1 + g)[1], "meditation_cushion", NOMF[(u[0] * g, u[1] * g)]) for g in (-1, 1) if l % 2 == 0]
            elif n == "trone":
                for l in range(-3, 4):
                    for p in (prof - 2, prof - 1, prof): X, Z = P(l, p); (s.libre(X, y, Z) or s.w.name(X, y, Z).startswith(MOD) or s.w.name(X, y, Z) in ("chest", "barrel")) and not oc.get((X, Z), False) and s.put(X, y, Z, "polished_andesite")
                X, Z = P(0, prof - 1); s.put(X, y, Z, "polished_andesite"); s.put(X, y + 1, Z, "dark_oak_stairs", facing=NOMF[(-u[0], -u[1])], half="bottom"); [s.put(*[(P(g, prof - 1)[0]), y + 1, P(g, prof - 1)[1]], MOD + "incense_burner", facing=devant) for g in (-2, 2)]
                for p in range(-prof + 3, prof - 4, 3):                    # les anciens s'assoient de part et d'autre du tapis
                    for l in range(4, larg - 2, 4):
                        for g in (-1, 1):
                            X, Z = P(g * l, p)
                            if s.libre(X, y, Z) and not oc.get((X, Z)): s.put(X, y, Z, MOD + "tea_table", facing=devant); [s.objet(*q[:1], y, q[1], "meditation_cushion", NOMF[(-t[0] * g, -t[1] * g)]) for q in (P(g * (l + 1), p),)]
                for p in range(-prof, prof - 2): X, Z = P(0, p); s.libre(X, y, Z) and not any(math.hypot(X - h[0], Z - h[1]) < h[2] + .5 for h in [(q[0] + s.dx, q[1] + s.dz, q[4]) for q in getattr(s.q, "helices", [])]) and s.put(X, y, Z, "red_carpet")
            elif n == "autel": s.objet(*P(0, prof - 1)[:1], y, P(0, prof - 1)[1], "ancestor_tablet", devant); [s.objet(P(g, prof - 1)[0], y, P(g, prof - 1)[1], "incense_burner", devant) for g in (-1, 1)]; [s.objet(P(l, p)[0], y, P(l, p)[1], "prayer_cushion", dir_) for l in (-3, -2, 2, 3) for p in range(-prof + 2, prof - 2, 2)]
            elif n == "cercle":
                for X in range(-5, 6):
                    for Z in range(-5, 6):
                        r = math.hypot(X, Z)
                        if r < 4.5 and abs(X) <= i and abs(Z) <= j and not oc.get((x + X, z + Z), False) and s.w.name(x + X, y - 1, z + Z): s.put(x + X, y - 1, z + Z, "polished_andesite" if 3.4 < r or r < 1 else "smooth_sandstone")
            else: X, Z = P(0 if len(mil) == 1 else -3 if n == mil[0] else 3, 2); oc.pop((X, Z), None) if not s.garde.get((X, Z)) is True or True else None; s.objet(X, y, Z, n, devant)

    # ---- chemins : du seuil au réseau déjà accessible, en pente douce, taillés ou portés sur pieux
    def chemin(s, dep, vu, l=1, mx=450000):
        A = s.A; murs = s.murs; nx, ny, nz = A.shape; dur, lib, eau = s.Fdur, s.Flib, s.Feau; file, cout, de = [(0, dep)], {dep: 0}, {}; it = 0
        V = np.argwhere(vu)[:: max(1, int(vu.sum()) // 30000)]; x, y, z = dep; V = V[(np.abs(V[:, 0] - x) < 170) & (np.abs(V[:, 2] - z) < 170)]; gx_, gz_ = np.meshgrid(np.arange(0, nx, 4), np.arange(0, nz, 4), indexing="ij"); pd, py = np.full(gx_.shape, 1e9), np.zeros(gx_.shape)      # estimation : le réseau le plus proche, hauteur comprise
        V = V[np.argsort(np.hypot(V[:, 0] - x, V[:, 2] - z) + 2.2 * np.abs(V[:, 1] - y))[:4000:4]]
        for a, b, c in V: e = np.maximum(np.abs(gx_ - a), np.abs(gz_ - c)) + .4 * np.minimum(np.abs(gx_ - a), np.abs(gz_ - c)); t = e + 1.5 * abs(b - y); k = t < pd; pd[k] = t[k]; py[k] = b
        def est(p): i, j = p[0] // 4, p[2] // 4; g = abs(p[1] - py[i, j]); return 1.15 * (max(0, pd[i, j] - 1.5 * abs(py[i, j] - y)) + 1.9 * g)
        file = [(est(dep), 0, dep)]
        while file:
            _, c, p = heapq.heappop(file)
            if c > cout[p]: continue
            if vu[p] and p != dep: break
            it += 1
            if it > mx: return None
            x, y, z = p; col_ = {}; q = p                                  # un chemin ne repasse pas juste au-dessus de lui-même
            for _ in range(30):
                col_[q[0], q[2]] = q[1]; q = de.get(q)
                if q is None: break
            for a, b in NOMF:
                for d in (0, 1, -1):
                    X, Y, Z = x + a, y + d, z + b
                    if not (2 <= X < nx - 2 and 1 <= Y < ny - 8 and 2 <= Z < nz - 2): continue
                    if abs(col_.get((X, Z), 99999) - Y) < 6: continue
                    if not vu[X, Y, Z] and (vu[X, Y + 1:Y + 6, Z].any() or vu[X, max(0, Y - 4):Y, Z].any()): continue      # ne coupe pas un chemin déjà fait
                    col = A[X, Y - 1:Y + 5, Z]; k = dur[col]
                    if k[1:5].any() and (k[1:5] & murs[X, Y:Y + 4, Z]).any() or d == 1 and dur[A[x, y + 4, z]] and murs[x, y + 4, z]: continue
                    lc = lib[col]; n = c + 1 + 2.5 * int(k[1:5].sum()) + (0 if d == 0 else 1.6) + .55 * (4 - int(lc[1:5].sum())) + (4 if eau[col[1]] else 0)
                    if lc[0] or eau[col[0]]:
                        g = 1
                        while g < 14 and Y - 1 - g > 0 and lib[A[X, Y - 1 - g, Z]]: g += 1
                        n += .9 + .22 * g
                    q = (X, Y, Z)
                    if n < cout.get(q, 1e9): cout[q] = n; de[q] = p; heapq.heappush(file, (n + est(q), n, q))
        else: return None
        pts = [p]
        while pts[-1] != dep: pts.append(de[pts[-1]])
        return pts[::-1]
    def trace(s, pts, l=1):
        A, w = s.A, s.w; faits = {}; rn = s.R; vu = s.vu
        for r2 in range(0, 2 * l * l + 1):
            for x, y, z in pts:
                for a in range(-l, l + 1):
                    for b in range(-l, l + 1):
                        if a * a + b * b == r2: faits.setdefault((x + a, z + b), y) if r2 == 0 or not any(abs(faits.get((x + a + i, z + b + j), y) - y) > 6 for i, j in NOMF) else None
        ids = [s.id("stone_bricks"), s.id("polished_andesite"), s.id("andesite"), s.id("mossy_stone_bricks")]; pont = s.id("spruce_planks"); centre = {(x, z): y for x, y, z in pts}
        for (x, z), y in faits.items():
            if not (1 <= x < A.shape[0] - 1 and 1 <= z < A.shape[2] - 1): continue
            sol = A[x, y - 1, z]; vrai = (x, z) in centre
            if not vrai and (s.Fdur[A[x, y:y + 3, z]].any() or vu[x, y + 1:y + 7, z].any() or vu[x, max(0, y - 4):y, z].any()): continue
            for h in range(y, y + 5):
                if not s.Fdur[A[x, h, z]] or vrai and h < y + 4 and not s.murs[x, h, z]: A[x, h, z] = 0
            if s.Fdur[sol] and not s.nm[sol].endswith(("_fence", "_wall")): continue
            air = s.Flib[A[x, y - 2, z]] if y > 1 else False; A[x, y - 1, z] = pont if air or s.Feau[sol] else ids[int(rn.choice(4, p=[.5, .25, .15, .1]))]
            if air and vrai and (x + z) % 6 == 0:
                for h in range(y - 2, max(0, y - 16), -1):
                    if not (s.Flib[A[x, h, z]] or s.Fmou[A[x, h, z]]) or vu[x, h - 3:h + 1, z].any(): break
                    A[x, h, z] = s.id("stripped_dark_oak_log", axis="y")
        for (x, z), y in faits.items():
            for (a, b), f in NOMF.items():
                if faits.get((x - a, z - b)) == y - 1 and not s.Fdur[A[x, y, z]] and s.nm[A[x, y - 1, z]] in ("stone_bricks", "polished_andesite", "andesite", "mossy_stone_bricks", "spruce_planks") and faits.get((x + a, z + b), y) >= y: A[x, y - 1, z] = s.id("spruce_stairs" if A[x, y - 1, z] == pont else "stone_brick_stairs", facing=f, half="bottom"); break
            for a, b in NOMF:
                X, Z = x + a, z + b
                if (X, Z) not in faits and 0 < X < A.shape[0] - 1 and 0 < Z < A.shape[2] - 1 and s.Flib[A[X, y - 1, Z]] and s.Flib[A[X, y - 2, Z]] and s.Flib[A[X, y - 3, Z]] and s.Flib[A[X, y, Z]] and y > 3 and not vu[X, max(0, y - 3):y + 2, Z].any(): A[X, y - 1, Z] = s.id("dark_oak_planks"); A[X, y, Z] = s.id("dark_oak_fence")
        s.classes()
        for i, (x, y, z) in enumerate(pts[6::14]):                         # une lampe tous les quatorze pas
            for a, b in NOMF:
                X, Z = x + a * (l + 1), z + b * (l + 1)
                if (X, Z) in faits or vu[X, y - 2:y + 3, Z].any(): continue
                h = next((h for h in range(y + 1, y - 3, -1) if s.Flib[A[X, h, Z]] and not s.Flib[A[X, h - 1, Z]] and not s.Fmou[A[X, h - 1, Z]] and not s.Feau[A[X, h - 1, Z]] and s.Flib[A[X, h + 1, Z]]), None)
                if h and not s.nm[A[X, h - 1, Z]].endswith("_fence"): A[X, h, Z] = s.id(MOD + "floor_lamp", facing="south"); break
    def relier(s):
        """Chaque seuil rejoint le départ ; les chemins déjà faits servent aux suivants."""
        nx, ny, nz = s.A.shape; s.A[:, 0, :] = np.where(s.A[:, 0, :] == 0, s.id("grass_block", snowy="false"), s.A[:, 0, :]); s.marchable(); dep = next((x, 1, nz - 2) for k in range(0, 200) for x in (s.dx + s.q.n[0] // 2 + k, s.dx + s.q.n[0] // 2 - k) if s.S[x, 1, nz - 2]); s.depart = dep; vu = s.parcourt([dep])
        buts = [(l, l[1:]) for l in s.LIEUX if ", étage" not in l[0]] + [(("repère", *r), (r[0] + s.dx, r[1], r[2] + s.dz)) for r in getattr(s.q, "reperes", [])] + [(l, l[1:]) for l in getattr(s, "EXTRA", []) if "ecret" not in l[0] or not getattr(s.q, "reseau", 0)]; faits = 0
        ordre = sorted(buts, key=lambda b: (b[1][1], b[1][0]))
        for l, (x, y, z) in ordre + [o for o in ordre if o[0][0] != "repère"]:      # second passage : un chemin tardif a pu en couper un autre
            if s.pres(vu, x, y, z): continue
            p = next(((x + a, y + d, z + b) for r in range(4) for a in range(-r, r + 1) for b in range(-r, r + 1) for d in (0, 1, -1) if s.S[x + a, y + d, z + b]), None)
            if p is None: dit("   seuil bouché", l); continue
            t1 = time.time()
            s.vu = vu; pts = s.chemin(p, vu)
            if pts is None: dit("   sans issue", l); continue
            av = {q[0]: s.pres(vu, *q[1]) for q in buts}; dit("   ajouté", l[0], (p[0] - s.dx, p[1], p[2] - s.dz), "vers", (pts[-1][0] - s.dx, pts[-1][1], pts[-1][2] - s.dz)); s.trace(pts); faits += 1; P = np.array(pts); lo, hi = np.maximum(P.min(0) - 6, 0), P.max(0) + 7; b_ = tuple(slice(a, c) for a, c in zip(lo, hi)); s.local(b_); vu = s.parcourt([dep])
            if not s.pres(vu, x, y, z): k = next((q for q in pts[::-1] if not vu[q]), None); dit("   casse", l, "en", k, [s.nm[i] for i in s.A[k[0], k[1] - 2:k[1] + 4, k[2]]] if k else "")
            co = [q[0][0] for q in buts if av[q[0]] and not s.pres(vu, *q[1])]; co and dit("   coupe", len(co), co[:5], "par", l, pts[0], pts[-1])
            if time.time() - t1 > 8: dit("   long", l, round(time.time() - t1))
        s.marchable(); s.vu = vu = s.parcourt([dep]); rate = [l for l in s.LIEUX + getattr(s, "EXTRA", []) if not s.pres(vu, *l[1:])]; dit("chemins ajoutés", faits, "| lieux", len(s.LIEUX) + len(getattr(s, "EXTRA", [])), "| inaccessibles", len(rate), rate[:12])
    def pres(s, vu, x, y, z): return bool(vu[x - 2:x + 3, max(0, y - 1):y + 2, z - 2:z + 3].any())
    # ---- l'arène secrète
    def arene(s):
        s.EXTRA = getattr(s, "EXTRA", []) + [(n, x + s.dx, y, z + s.dz) for n, x, y, z in getattr(s.q, "secrets", [])]
        if not s.C["arene"]: return
        cx, cz, y, rx, rz, th = s.C["arene"]; cx += s.dx; cz += s.dz; A = s.A; X, Z = np.meshgrid(np.arange(A.shape[0]), np.arange(A.shape[2]), indexing="ij"); k = np.hypot((X - cx) / rx, (Z - cz) / rz); pal = {"tigre": ("polished_blackstone", "waxed_cut_copper", "smooth_sandstone"), "epee": ("polished_andesite", "blue_concrete", "smooth_quartz"), "lance": ("red_nether_bricks", "polished_granite", "smooth_sandstone"), "eclair": ("polished_deepslate", "waxed_copper_block", "calcite")}[th]; s.classes()
        k = np.where(k < 1.02, k, 9); k = np.where(s.Flib[A[:, y, :]], k, 9); an = np.degrees(np.arctan2((Z - cz) / rz, (X - cx) / rx))
        sol = np.where((k > .70) & (k < .74) | (k > .3) & (k < .34), s.id(pal[1]), np.where((k < .7) & ((np.abs((an + 15) % 30 - 15) < 1.3) & (k > .34)), s.id(pal[1]), np.where(k < .7, s.id(pal[2]), s.id(pal[0])))); A[:, y - 1, :][k < 9] = sol[k < 9]
        for n, r in enumerate((.82, .91)):                                 # deux gradins, coupés devant les entrées
            e = (k > r) & (k < 9) & s.Flib[A[:, y + n, :]]; A[:, y + n, :][e] = s.id(pal[0])
        for i in range(8):
            a = math.radians(22.5 + 45 * i); x, z = round(cx + .76 * rx * math.cos(a)), round(cz + .76 * rz * math.sin(a)); s.vide(x, y, z, x, y + 2, z, "polished_blackstone_brick_wall" if th != "eclair" else "waxed_copper_block"); s.put(x, y + 3, z, "ochre_froglight"); s.put(x, y + 4, z, "waxed_cut_copper_slab", **SL)
        for i in range(4): a = math.radians(45 * i * 2); x, z = round(cx + .78 * rx * math.cos(a)), round(cz + .78 * rz * math.sin(a)); s.libre(x, y, z) and s.put(x, y, z, MOD + "war_drum", facing="south")
        s.EXTRA = getattr(s, "EXTRA", []) + [("Arène secrète", cx + 4, y, cz + 4)]
    # ---- lumière, herbes, miettes
    def lumiere(s, ciel=None):
        A = s.A; L = s.Femi[A]; L = L if ciel is None else np.where(ciel, np.uint8(15), L); op = s.Fopa[A] & (L == 0)
        for _ in range(13):
            n = L.copy()
            for ax in range(3): a = np.moveaxis(L, ax, 0); d = np.moveaxis(n, ax, 0); np.maximum(d[1:], np.where(a[:-1] > 0, a[:-1] - 1, 0), out=d[1:]); np.maximum(d[:-1], np.where(a[1:] > 0, a[1:] - 1, 0), out=d[:-1])
            n[op] = 0; L = n
        return L
    def finir(s):
        A, w = s.A, s.w; fl = [s.id(n) for n in ("short_grass", "fern", "azure_bluet", "oxeye_daisy")]; herbe = np.isin(A, [i for i, n in enumerate(s.nm) if n == "grass_block"]); k = np.zeros(A.shape, bool); k[:, 2:] = herbe[:, 1:-1] & (A[:, 2:] == 0) ; r = s.R.random(k.shape, np.float32); g = np.argwhere(k & (r < .2)); A[tuple(g.T)] = np.array(fl)[s.R.choice(4, len(g), p=[.7, .2, .06, .04])]
        s.marchable()
        for t in range(4):
            L = s.lumiere(); pts = np.argwhere(s.vu & s.S & (L < 4)); dit("cases sombres", len(pts))
            if len(pts) < 3: break
            lid, pris = s.id("light", level="14", waterlogged="false"), set()
            for x, y, z in pts[s.R.permutation(len(pts))].tolist():
                c = (x // 7, y // 5, z // 7)
                if c not in pris and A[x, y + 1, z] == 0: pris.add(c); A[x, y + 1, z] = lid
            s.marchable()
        # dehors, sous les îles et dans la faille : l'ombre totale faisait des murs noirs
        for t in range(2):
            s.classes(); op = A > 0; ciel = ~np.maximum.accumulate((op & ~np.isin(A, [i for i, n in enumerate(s.nm) if n == "light"]))[:, ::-1], 1)[:, ::-1]; L = s.lumiere(ciel); air = A == 0; pr = np.zeros(A.shape, bool); pr[1:-1, 1:-1, 1:-1] = op[2:, 1:-1, 1:-1] | op[:-2, 1:-1, 1:-1] | op[1:-1, 1:-1, 2:] | op[1:-1, 1:-1, :-2] | op[1:-1, :-2, 1:-1] | op[1:-1, 2:, 1:-1]; p = np.argwhere(air & pr & (L < 6)); cle = np.unique(p // 6 @ np.array([1000000, 1000, 1]), return_index=True)[1]; p = p[cle]; A[tuple(p.T)] = s.id("light", level="13", waterlogged="false"); dit("ombres éclairées", len(p))
        s.classes(); plein = A > 0; lie = np.cumprod(plein, 1).astype(bool); p = np.pad(lie, 1); v6 = lambda q: q[2:, 1:-1, 1:-1] | q[:-2, 1:-1, 1:-1] | q[1:-1, 1:-1, 2:] | q[1:-1, 1:-1, :-2] | q[1:-1, 2:, 1:-1] | q[1:-1, :-2, 1:-1]; f = np.argwhere(plein & ~lie & v6(p)); lie[tuple(f.T)] = True; del p; vois = np.array([(a, b, c) for a in (-1, 0, 1) for b in (-1, 0, 1) for c in (-1, 0, 1) if a or b or c])
        while len(f):
            q = (f[:, None] + vois[None]).reshape(-1, 3); q = q[((q >= 0) & (q < A.shape)).all(1)]; t = tuple(q.T); q = q[plein[t] & ~lie[t]]; q = np.unique(q, axis=0); lie[tuple(q.T)] = True; f = q
        for M in getattr(s.q, "mobiles", []):
            for p in M["parts"]: lie[tuple((p[5] + (s.dx, 0, s.dz)).T)] = True
        fl_ = plein & ~lie & ~np.isin(A, [i for i, n in enumerate(s.nm) if n == "light"]); dit("blocs flottants retirés", int(fl_.sum()), Counter(s.nm[i] for i in A[fl_].tolist()).most_common(4), (np.argwhere(fl_)[::max(1, int(fl_.sum()) // 6)] - (s.dx, 0, s.dz)).tolist()); A[fl_] = 0
        for a in s.DATA.copy(): s.DATA.pop(a) if not s.nm[A[a]].endswith(("sign", "formation_core")) else None
        src = np.argwhere(np.isin(A, [s.id("water", level="0")])); fu = []
        Fr = s.Flib[A]
        for a, b, c in ((0, -1, 0), (1, 0, 0), (-1, 0, 0), (0, 0, 1), (0, 0, -1)):
            q = src + (a, b, c); ok = ((q >= 0) & (q < A.shape)).all(1); q = q[ok]; fu.append(q[Fr[tuple(q.T)]])
        fu = np.unique(np.concatenate(fu), axis=0); chute = np.zeros(A.shape[::2], bool); t = np.argwhere(A == s.id("water", level="8")); chute[t[:, 0], t[:, 2]] = True; chute = sum(np.roll(np.roll(chute, a, 0), b, 1) for a in (-2, -1, 0, 1, 2) for b in (-2, -1, 0, 1, 2)) > 0
        reb = fu[~chute[fu[:, 0], fu[:, 2]]]; A[tuple(reb.T)] = s.id("mossy_stone_bricks"); fu = fu[chute[fu[:, 0], fu[:, 2]]]; dit("rebords ajoutés", len(reb)); dit("eau ouverte", len(fu), (fu[:5] - (s.dx, 0, s.dz)).tolist()); s.fuites = fu
        dit("lits", s.lits, "blocs", int((A > 0).sum()), "hauteur", int(np.nonzero((A > 0).any((0, 2)))[0].max()))
    def exporte(s, out):
        NS = f"{s.nom}_v1"; out = Path(out); shutil.rmtree(out, ignore_errors=True); d = out / "data" / NS; fn = d / "function"; (fn / "etape").mkdir(parents=True); (d / "structure").mkdir(); A = s.A; nx, ny, nz = A.shape; ox, oz = -nx // 2, 2; parts = []; s.w.connect(); A = s.A = s.w.a; s.w.palette = [p and (p[0].replace("black_roof_stairs", "black_roof_slope"), p[1]) for p in s.w.palette];      # tuiles lisses plutôt qu'en marches
        s.anime(); coeur = getattr(s, "coeur", None); plan = A.copy()
        if coeur: ecrit(d / "structure" / "voile.nbt", s.ferme, s.w.palette, {}); ecrit(d / "structure" / "coeur.nbt", A[tuple(slice(c, c + 1) for c in coeur)], s.w.palette, {(0, 0, 0): s.DATA.pop(coeur)}); A[coeur] = s.id("polished_blackstone")      # posé en dernier : sans ses drapeaux, il s'éteint
        (out / "pack.mcmeta").write_text(json.dumps({"pack": {"pack_format": 48, "description": TITRE[s.nom] + " v1"}}), encoding="utf8")
        for i in range(0, nx, 48):
            for j in range(0, ny, 48):
                for k in range(0, nz, 48):
                    c = A[i:i + 48, j:j + 48, k:k + 48]
                    if c.any(): n = f"p_{i//48}_{j//48}_{k//48}"; ecrit(d / "structure" / f"{n}.nbt", c, s.w.palette, {(x - i, y - j, z - k): q for (x, y, z), q in s.DATA.items() if i <= x < i + 48 and j <= y < j + 48 and k <= z < k + 48}); parts.append((n, i, j, k))
        parts.sort(key=lambda p: (p[2], p[3], p[1])); t = lambda v: f"~{v}" if v else "~"; M = f"@e[type=marker,tag={NS},limit=1]"; ec = lambda n, c: (fn / f"{n}.mcfunction").write_text(c, encoding="utf8"); bandes = [(a, min(a + 48, nz - 1)) for a in range(0, nz, 49)]; fo = lambda v: "".join((f"execute at {M} run " if v == "add" else "") + f"forceload {v} {t(ox)} {t(a + oz)} {t(ox + nx)} {t(b + oz)}\n" for a, b in bandes)
        ec("poser", f"# Le milieu du bord nord arrive sous toi ; il faut {nx} blocs de large et {nz} vers le sud. L'entrée est au sud.\nkill @e[type=marker,tag={NS}]\nforceload add ~ ~\nsummon marker ~ ~ ~ {{Tags:[\"{NS}\"]}}\nscoreboard objectives add {NS} dummy\nschedule function {NS}:charger 5t\ntellraw @a \"{TITRE[s.nom]} arrive, environ une minute.\"\n"); ec("charger", fo("add") + f"schedule function {NS}:attendre 40t\n")
        ec("attendre", f"# Rien n'est posé tant que tout le terrain n'est pas chargé.\nscoreboard players set manque {NS} 1\nexecute at {M} run scoreboard players set manque {NS} 0\n" + "".join(f"execute at {M} unless loaded {t(x + ox)} ~ {t(z + oz)} run scoreboard players set manque {NS} 1\n" for x in [*range(0, nx, 16), nx - 1] for z in [*range(0, nz, 16), nz - 1]) + f"execute if score manque {NS} matches 1 run function {NS}:charger\nexecute if score manque {NS} matches 0 run function {NS}:suite\n")
        ec("suite", "".join(f"schedule function {NS}:etape/{i} {1 + 3 * i}t\n" for i in range(len(parts))) + f"schedule function {NS}:fin {3 * len(parts) + 20}t\n"); [ec(f"etape/{n}", f"execute at {M} align xyz run place template {NS}:{p} {t(i + ox)} {t(j - 1)} {t(k + oz)}\n") for n, (p, i, j, k) in enumerate(parts)]
        ec("fin", (f"execute at {M} align xyz run place template {NS}:coeur {t(coeur[0] + ox)} {t(coeur[1] - 1)} {t(coeur[2] + oz)}\n" if coeur else "") + f"execute at {M} run function {NS}:nettoyer\n"); ec("nettoyer", f"kill @e[type=marker,tag={NS}]\nforceload remove ~ ~\n" + fo("remove") + f"tellraw @a \"{TITRE[s.nom]} est en place.\"\n"); dit("morceaux", len(parts), out)
        np.savez_compressed(out / "plan.npz", A=plan); (out / "infos.json").write_text(json.dumps(dict(palette=s.w.palette, dx=s.dx, dz=s.dz, ox=ox, oz=oz, depart=s.depart, lieux=[[l[0], *map(int, l[1:])] for l in s.LIEUX + getattr(s, "EXTRA", [])], lits=s.lits), ensure_ascii=False), encoding="utf8")

def anime(s):
    """Blocs qui bougent, dessinés par ctdmod:living_build : leurs cases sont vidées."""
    A = s.A; etat = lambda p: {"Name": p[0] if ":" in p[0] else "minecraft:" + p[0], **({"Properties": {k: str(v) for k, v in p[1]}} if p[1] else {})}
    for M in getattr(s.q, "mobiles", []):
        parts, pal, num, ancre = [], [], {}, tuple(int(c) for c in np.add(M["ancre"], (s.dx, 0, s.dz)))
        assert A[ancre], ("ancre à découvert", M["ancre"])
        for mv, piv, axe, ret, force, cases in M["parts"]:
            c = np.asarray(cases, int) + (s.dx, 0, s.dz); c = c[A[tuple(c.T)] > 0]; ids = A[tuple(c.T)].tolist()
            for i in ids: num.setdefault(i, len(num))
            rel = c - ancre + 512; assert (rel >= 0).all() and (rel < 1024).all(); parts.append({"Motion": mv, "Pivot": [float(p + o + .5 - a) for p, o, a in zip(piv, (s.dx, 0, s.dz), ancre)], "Axis": [float(a) for a in axe], "Delay": float(ret), "Strength": float(force), "Places": rel[:, 0] << 20 | rel[:, 1] << 10 | rel[:, 2], "States": np.array([num[i] for i in ids])}); A[tuple(c.T)] = 0
        pal = [etat(s.w.palette[i]) for i in num]; assert A[ancre]; s.w.put(*ancre, MOD + "living_build"); s.DATA[ancre] = {"id": MOD + "living_build", "Palette": pal, "Parts": parts, "Drips": np.array([], int), "Heard": M.get("son", False)}; dit("animé", M["nom"], [len(p["Places"]) for p in parts])
Chantier.anime = anime
def ecrit(path, c, palette, data):
    """Structure Minecraft ; les blocs sans données sont écrits d'un coup avec numpy."""
    used = [int(i) for i in np.unique(c) if i]; loc = np.zeros(len(palette), ">i4"); loc[used] = np.arange(len(used)); pal = b""
    for g in used:
        n, pr = palette[g]; e = b"\x08" + _t("Name") + _t(n if ":" in n else "minecraft:" + n)
        if pr: e += b"\x0a" + _t("Properties") + b"".join(b"\x08" + _t(k) + _t(str(v)) for k, v in pr) + b"\0"
        pal += e + b"\0"
    xs, ys, zs = np.nonzero(c); o = np.lexsort((zs, xs, ys)); xs, ys, zs = xs[o], ys[o], zs[o]; hp, hs = b"\x09" + _t("pos") + b"\x03" + struct.pack(">i", 3), b"\x03" + _t("state"); dt = np.dtype([("a", f"V{len(hp)}"), ("p", ">i4", 3), ("b", f"V{len(hs)}"), ("s", ">i4"), ("z", "u1")]); r = np.zeros(len(xs), dt); r["a"] = np.void(hp); r["b"] = np.void(hs); r["p"] = np.stack([xs, ys, zs], 1); r["s"] = loc[c[xs, ys, zs]]
    spe = [(i, data[p]) for i, p in enumerate(zip(xs.tolist(), ys.tolist(), zs.tolist())) if p in data] if data else []; out, d = bytearray(), 0
    for i, v in spe: out += r[d:i].tobytes() + r[i:i + 1].tobytes()[:-1] + b"\x0a" + _t("nbt") + tag(v)[1] + b"\0"; d = i + 1
    out += r[d:].tobytes(); ints = lambda v: b"\x03" + struct.pack(">i", len(v)) + struct.pack(f">{len(v)}i", *v)
    path.write_bytes(gzip.compress(b"\x0a" + _t("") + b"\x03" + _t("DataVersion") + struct.pack(">i", DATA_VERSION) + b"\x09" + _t("size") + ints(c.shape) + b"\x09" + _t("palette") + b"\x0a" + struct.pack(">i", len(used)) + pal + b"\x09" + _t("blocks") + b"\x0a" + struct.pack(">i", len(r)) + bytes(out) + b"\x09" + _t("entities") + b"\x00" + struct.pack(">i", 0) + b"\0", 4, mtime=0))

def construit(nom, out):
    s = Chantier(nom); s.interieurs(); s.arene(); getattr(sys.modules[__name__], "special_" + nom, lambda s: None)(s); s.relier(); s.finir(); s.voile(); s.exporte(out); dit("fini", nom); return s
SOL_GROTTE = 34
def special_namgung(s):
    """La porte du palais, et de la lumière au ras de la lame : sous la garde, l'acier virait au brun."""
    special_peng(s); v, A = s.v, s.A; E = np.zeros(A.shape[::2], bool); W, _, Nz, _ = s.C["marge"]; E[W:W + s.q.n[0], Nz:Nz + s.q.n[2]] = s.q.etang; r = s.R.random(E.shape)      # étangs : nénuphars, joncs sur la rive
    for x, z in np.argwhere(gros(E * 1, 1) > 0).tolist():
        if s.w.name(x, 5, z) == "water" and s.libre(x, 6, z) and r[x, z] < .07: s.put(x, 6, z, "lily_pad")
        elif not E[x, z] and s.w.name(x, 5, z) == "grass_block" and r[x, z] < .3 and any(s.w.get(x + a, 5, z + b) == ("water", (("level", "0"),)) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            for j in range(1 + int(r[x, z] * 10)): s.libre(x, 6 + j, z) and s.put(x, 6 + j, z, "sugar_cane", age="0")
    for x, y, z in s.q.grotte:                                               # la grotte vit : stalactites, racines, mousse au sol
        x += W; z += Nz; t = s.R.random()
        if not s.libre(x, y, z): continue
        if not s.libre(x, y + 1, z) and s.w.name(x, y + 1, z) != "water" and s.libre(x, y - 1, z): t < .2 and s.put(x, y, z, "pointed_dripstone", vertical_direction="down", thickness="tip", waterlogged="false"); .2 < t < .32 and s.put(x, y, z, "hanging_roots", waterlogged="false")
        elif y == SOL_GROTTE and s.w.name(x, y - 1, z) not in (None, "water"): t < .12 and s.put(x, y, z, "pointed_dripstone", vertical_direction="up", thickness="tip", waterlogged="false"); .12 < t < .34 and s.put(x, y, z, "moss_carpet")
    X = W + s.q.n[0] // 2                                                     # porte du nord : l'allée descend jusqu'à la plaine
    pas = lambda i: max(1, 5 - max(0, i - 3) // 4)
    for i, z in enumerate(range(Nz + 9, -1, -1)):
        y = pas(i); s.vide(X - 2, y, z, X + 2, y + 14, z); s.vide(X - 2, max(0, y - 3), z, X + 2, y - 1, z, "polished_diorite")
        if pas(i + 1) < y: s.vide(X - 2, y - 1, z, X + 2, y - 1, z, "polished_diorite_stairs", facing="south", half="bottom")
        for d in range(3, 9):                                                # talus en pente douce, herbe dessus
            for g in (-1, 1):
                t = y + d - 3
                if i > 5 and not s.libre(X + g * d, t, z): s.vide(X + g * d, t, z, X + g * d, t + 14, z); s.put(X + g * d, t - 1, z, "grass_block", snowy="false")
    k = np.isin(v, [m(t) for t in ("lame", "lame2", "lamef", "tranchant", "rune")]); haut = v == m("ambre"); X, Y, Z = np.indices(v.shape, np.int16); g = (X % 4 == 0) & (Y % 4 == 0) & (Y > 36); p = np.zeros_like(k); p[:, :, 2:] |= k[:, :, :-2]; p[:, :, :-2] |= k[:, :, 2:]; p &= g; p[:, :-1] |= haut[:, 1:] & (X % 5 == 0)[:, 1:] & (Z % 5 == 0)[:, 1:]; p &= A == 0; A[p] = s.id("light", level="15", waterlogged="false"); dit("lumières de la lame", int(p.sum()))
def special_peng(s):
    """La grande porte du donjon : sept de large, six de haut, battants cloutés ; puis le puits et le voile."""
    s.puits(); B = next(b for b in s.q.bats if b["role"] == "chef"); x, y, a, c = B["x"] + s.dx, B["etages"][0][2], *B["etages"][0][:2]; z = B["z"] + s.dz + c
    for p in [p for p in s.DATA if abs(p[0] - x) < 9 and 0 <= p[2] - z < 9 and p[1] == y]: s.DATA.pop(p); s.put(*p, None)
    s.vide(x - 3, y, z, x + 3, y + 5, z + 4); s.vide(x - 3, y - 1, z, x + 3, y - 1, z, "polished_blackstone"); s.vide(x - 1, y, z - 2, x + 1, y, z + 6, "red_carpet")
    for g in (-1, 1):
        s.vide(x + g * 4, y, z, x + g * 4, y + 6, z + 1, "stripped_dark_oak_log", axis="y"); s.vide(x + g * 3, y, z + 1, x + g * 3, y + 5, z + 3, "mangrove_planks")
        for h in (1, 3, 5):
            for k in (1, 3): s.put(x + g * 2, y + h, z + k, "polished_blackstone_button", face="wall", facing="east" if g < 0 else "west", powered="false")
        s.put(x + g * 2, y + 2, z + 2, "polished_blackstone_button", face="wall", facing="east" if g < 0 else "west", powered="false")
    s.vide(x - 4, y + 6, z + 1, x + 4, y + 6, z + 1, "stripped_dark_oak_log", axis="x")
def special_yang(s):
    """Deux colimaçons dans les piles : cour haute, armurerie, arène sous la rivière."""
    for cx in (165, 235):
        x, z = cx + s.dx, 112 + s.dz; s.colimacon(x, z, 3, 113, 5, 10)
        for y in (50, 61, 72, 83, 94):
            s.vide(x - 6, y, z + 7, x + 6, y + 5, z + 26); s.vide(x - 6, y - 1, z + 7, x + 6, y - 1, z + 26, "spruce_planks"); s.vide(x - 1, y, z + 4, x + 1, y + 3, z + 7); s.EXTRA.append((f"Pile {'ouest' if cx < 200 else 'est'}, salle {y}", x, y, z + 12)); ix = y
            for k in range(z + 9, z + 26, 2): [s.put(x + g * 6, y, k, *(("barrel",) if (k + y) % 4 else (MOD + "sword_rack",)), **(dict(facing="up", open="false") if (k + y) % 4 else dict(facing="east" if g < 0 else "west"))) for g in (-1, 1)]
            for k in (z + 11, z + 18, z + 24): s.put(x, y + 5, k, MOD + "palace_lantern", facing="south")
        g = 1 if cx < 200 else -1; s.vide(x + g * 4, 3, z - 2, x + g * 14, 7, z + 2); s.vide(x + g * 4, 2, z - 2, x + g * 14, 2, z + 2, "stone_bricks")
if __name__ == "__main__": construit(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else ICI / "datapacks" / f"{sys.argv[1]}_v1")

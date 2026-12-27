# Moteur des étapes : chaque chantier retient les blocs qu'il change, l'étape suivante part de l'état précédent.
from contextlib import contextmanager
stairs_all(True); masonry(True); stairs_all(True)
CLEAN = w.a.copy()                                                       # terrain nu : ce qu'on retrouve sous un bâtiment enlevé
CH, ETATS, owner = [], [], np.zeros(w.a.shape, np.int16)
# Parcelles : nom -> (x, z, orientation, demi-taille). L'orientation 0 regarde le nord, 1 l'est, 2 le sud, 3 l'ouest.
P = dict(portail=(0, 6, 0, 5), place=(0, 104, 0, 11), hall=(0, 134, 0, 15), dortoir_a=(-20, 40, 1, 8), dortoir_b=(-20, 64, 1, 8), puits=(35, 40, 0, 4), terrain=(-36, 104, 1, 8),
         cuisine=(20, 40, 3, 8), missions=(20, 64, 3, 8), entrepot=(42, 63, 0, 6), meditation=(-84, 105, 1, 5), forge=(83, 99, 3, 8),
         maitre=(0, 177, 0, 8), ancien_o=(-29, 129, 0, 5), ancien_e=(29, 129, 0, 5), bibliotheque=(-85, 122, 1, 8), alchimie=(83, 126, 3, 8), jardin=(-76, 141, 1, 7), formations=(-78, 93, 2, 5),
         marche=(22, -3, 3, 6), tour_o=(-52, 92, 1, 4), tour_e=(52, 92, 3, 4),
         arene=(35, 103, 3, 11), ancetres=(-28, 176, 0, 8), retraite=(9, 192, 0, 6), bains=(-42, 64, 0, 6), caserne=(-42, 40, 0, 8), ecurie=(-32, 18, 1, 8), prison=(77, 141, 0, 5), pagode=(29, 176, 0, 8), dortoir_c=(32, 18, 3, 8), prunier=(1, 212, 0, 12))
LV = lambda n: T(P[n][0], P[n][1])


@contextmanager
def chantier(nom, titre, etape, box=None, rang=0):
    """box = (x0, x1, z0, z1) : zone de l'échafaudage, seulement pour un bâtiment."""
    avant = w.a.copy(); CH.append(dict(nom=nom, titre=titre, etape=etape, box=box, rang=rang)); yield
    owner[avant != w.a] = len(CH)


def nettoie(x0, x1, z0, z1, y0, y1=TOP):
    """Enlève l'ancien bâtiment ou la ruine d'une parcelle et retrouve le terrain."""
    a, b, c, d = x0 + X, x1 + X + 1, z0 - Z0, z1 - Z0 + 1; w.a[a:b, y0:y1 + 1, c:d] = CLEAN[a:b, y0:y1 + 1, c:d]


def finir():
    """Fin d'étape : raccords, herbe étouffée, et partage des changements entre les chantiers."""
    full = np.array([bool(p) and is_full(p[0], dict(p[1])) for p in w.palette]); g = w.id("grass_block", [("snowy", "false")]); m = (w.a[:, :-1] == g) & full[w.a[:, 1:]]
    w.a[:, :-1][m] = w.id("dirt")
    for b in ("short_grass", "fern", "pink_petals", "azure_bluet", "oxeye_daisy", "allium"):           # une plante ne reste pas sans terre
        k = [i for i, p in enumerate(w.palette) if p and p[0] == b]; soil = np.isin(w.a[:, :-1], [i for i, p in enumerate(w.palette) if p and p[0] in ("grass_block", "moss_block", "dirt", "coarse_dirt", "podzol", "rooted_dirt")])
        w.a[:, 1:][np.isin(w.a[:, 1:], k) & ~soil] = 0
    from scipy import ndimage                                              # feuilles restées en l'air après un chantier
    lab, _ = ndimage.label((w.a > 0) & (w.a != w.id("light", [("level", "12"), ("waterlogged", "false")])), structure=np.ones((3, 3, 3), bool)); size = np.bincount(lab.ravel()); leaf = np.isin(w.a, [i for i, p in enumerate(w.palette) if p and p[0].endswith("_leaves")])
    w.a[(size[lab] < 40) & leaf] = 0
    w.connect(); ETATS.append(w.a.copy())
    if len(ETATS) > 1:
        d = ETATS[-1] != ETATS[-2]; o = np.where(d, owner, 0)
        first = next(i for i, c in enumerate(CH) if c["etape"] == len(ETATS) - 1) + 1
        o[(o < first) & d] = 0
        for _ in range(3):                                               # un raccord appartient au chantier voisin
            miss = d & (o == 0)
            if not miss.any(): break
            for ax in (0, 1, 2):
                for q in (1, -1): n = np.roll(o, q, ax); o = np.where(miss & (o == 0), n, o)
        o[d & (o == 0)] = len(CH)
        for i in range(first, len(CH) + 1): CH[i - 1]["cells"] = np.argwhere(o == i).astype(np.int16)
    owner[:] = 0

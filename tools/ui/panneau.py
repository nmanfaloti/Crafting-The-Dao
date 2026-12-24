#!/usr/bin/env python3
"""Dessine les textures du panneau de cultivation (SVG, puis PNG avec rsvg-convert).

Usage : python3 tools/ui/panneau.py
Unité des dessins : le pixel d'interface de Minecraft. Les PNG sont quatre fois plus grands, et lissés
grâce aux .mcmeta. Elles sont utilisées par client/ui/UiSkin.java.
"""
import subprocess
from pathlib import Path

ECHELLE = 4
SORTIE = Path(__file__).resolve().parents[2] / "src/main/resources/assets/ctdmod/textures/gui/cultivation"

# Cloche douce : pente nulle au centre et au bord, donc aucune arête visible.
VOILE = "".join(f'<stop offset="{i / 16}" stop-color="#070A20" stop-opacity="{.66 * (1 - (i / 16) ** 2) ** 2:.4f}"/>' for i in range(17))

AURA = "".join(f'<stop offset="{i / 16}" stop-color="#FFF" stop-opacity="{(1 - (i / 8 - 1) ** 2) ** 2:.4f}"/>' for i in range(17))

DEFS = f"""<defs>
<radialGradient id="voile">{VOILE}</radialGradient>
<linearGradient id="rail"><stop offset="0" stop-color="#FFF" stop-opacity="0"/><stop offset=".12" stop-color="#FFF"/>
 <stop offset=".88" stop-color="#FFF"/><stop offset="1" stop-color="#FFF" stop-opacity="0"/></linearGradient>
<linearGradient id="qi"><stop offset="0" stop-color="#E0A040" stop-opacity="0"/><stop offset=".3" stop-color="#E8B04E" stop-opacity=".8"/>
 <stop offset="1" stop-color="#FFF0C4"/></linearGradient>
<linearGradient id="trait"><stop offset="0" stop-color="#FFF" stop-opacity="0"/><stop offset=".3" stop-color="#FFF" stop-opacity=".75"/>
 <stop offset="1" stop-color="#FFF"/></linearGradient>
<radialGradient id="lueur"><stop offset="0" stop-color="#FFF"/><stop offset=".14" stop-color="#FFF" stop-opacity=".8"/>
 <stop offset=".35" stop-color="#FFF" stop-opacity=".25"/><stop offset="1" stop-color="#FFF" stop-opacity="0"/></radialGradient>
<linearGradient id="aura" x1="0" y1="0" x2="0" y2="1">{AURA}</linearGradient>
</defs>"""


def voile_panneau(couleur, opacite):
    """Voile rectangulaire aux bords fondus : quatre coins en quart de cercle, quatre côtés, un centre plein."""
    fondu = "".join(f'<stop offset="{i / 8}" stop-color="{couleur}" stop-opacity="{opacite * (1 - (i / 8) ** 2 * (3 - 2 * i / 8)):.4f}"/>' for i in range(9))
    coins = "".join(f'<radialGradient id="c{x}{y}" gradientUnits="userSpaceOnUse" cx="{x}" cy="{y}" r="16">{fondu}</radialGradient>'
                    f'<rect x="{x - 16 if x == 16 else x}" y="{y - 16 if y == 16 else y}" width="16" height="16" fill="url(#c{x}{y})"/>'
                    for x in (16, 32) for y in (16, 32))
    cotes = "".join(f'<linearGradient id="l{i}" gradientUnits="userSpaceOnUse" x1="{a}" y1="{b}" x2="{c}" y2="{d}">{fondu}</linearGradient>'
                    f'<rect x="{x}" y="{y}" width="16" height="16" fill="url(#l{i})"/>'
                    for i, (a, b, c, d, x, y) in enumerate(((16, 0, 0, 0, 0, 16), (32, 0, 48, 0, 32, 16), (0, 16, 0, 0, 16, 0), (0, 32, 0, 48, 16, 32))))
    return coins + cotes + f'<rect x="16" y="16" width="16" height="16" fill="{couleur}" fill-opacity="{opacite}"/>'


# Nom : largeur, hauteur, dessin. Tout s'étire, sauf les bords des veil_*. Les textures blanches sont teintées par le code.
TEXTURES = {
    "veil": (128, 32, '<ellipse cx="64" cy="16" rx="64" ry="16" fill="url(#voile)"/>'),
    "gauge_rail": (128, 2, '<rect width="128" height="2" fill="url(#rail)" fill-opacity=".28"/>'),
    "gauge_fill": (128, 2, '<rect width="128" height="2" fill="url(#qi)"/>'),
    "line_fill": (128, 2, '<rect width="128" height="2" fill="url(#trait)"/>'),
    "glow": (16, 16, '<circle cx="8" cy="8" r="8" fill="url(#lueur)"/>'),
    "veil_panel": (48, 48, voile_panneau("#070A20", .6)),
    # Suie du chaudron.
    "veil_alchemy": (48, 48, voile_panneau("#150B06", .66)),
    # Bande lumineuse : fondue en haut et en bas, nette à gauche et à droite.
    "aura": (4, 16, '<rect width="4" height="16" fill="url(#aura)"/>'),
    # Étoile à quatre branches, plus longue en hauteur, dans son halo.
    "star": (32, 32, '<circle cx="16" cy="16" r="11" fill="url(#lueur)" opacity=".55"/>'
             '<path d="M16 0Q16.9 14 26 16Q16.9 18 16 32Q15.1 18 6 16Q15.1 14 16 0Z" fill="#FFF"/><circle cx="16" cy="16" r="2.2" fill="#FFF"/>'),
    # Alchimie. Les étapes : plante, deux essences qui se mêlent, pilule, chaudron qu'on ouvre.
    "leaf": (16, 16, '<mask id="m"><rect width="16" height="16" fill="#FFF"/><path d="M1 15L11 5M6.2 9.8V6.2M6.2 9.8H9.8" stroke="#000" stroke-width=".9" fill="none"/></mask>'
             '<path d="M3.2 12.8C1.6 6 6 1.8 14 2C14.2 10 10 14.4 3.2 12.8Z" fill="#FFF" mask="url(#m)"/><path d="M1.2 14.8L3.6 12.4" stroke="#FFF" stroke-width="1" stroke-linecap="round"/>'),
    "essences": (16, 16, '<circle cx="8" cy="8" r="6.3" fill="none" stroke="#FFF" stroke-width=".9"/>'
                 '<path d="M8 1.7A6.3 6.3 0 0 1 8 14.3A3.15 3.15 0 0 1 8 8A3.15 3.15 0 0 0 8 1.7Z" fill="#FFF"/>'
                 '<circle cx="8" cy="4.9" r="1" fill="#FFF"/>'),
    "pill": (16, 16, '<radialGradient id="p" cx=".36" cy=".32" r=".75"><stop offset="0" stop-color="#FFF"/><stop offset=".45" stop-color="#E4E4E4"/>'
             '<stop offset="1" stop-color="#8A8A8A"/></radialGradient><circle cx="8" cy="8" r="5.6" fill="url(#p)"/>'),
    "cauldron": (16, 16, '<g fill="#FFF"><path d="M2.6 7.6H13.4V8.8H12.6C12.6 11.6 11.4 13 8 13S3.4 11.6 3.4 8.8H2.6Z"/><path d="M4.6 12L4 15.4H5.4L6.4 12.6ZM11.4 12L12 15.4H10.6L9.6 12.6Z"/>'
                 '<path d="M1.6 5.4H3V7.6H1.6ZM13 5.4H14.4V7.6H13Z"/><g transform="rotate(-14 8 4)"><path d="M4 5.2C4.6 3 6.4 2.4 8 2.4S11.4 3 12 5.2Z"/><circle cx="8" cy="1.5" r="1"/></g></g>'),
    "frost": (16, 16, '<g stroke="#FFF" stroke-width="1" stroke-linecap="round" fill="none">' + "".join(
        f'<path d="M8 8V1.4M6.2 2.6L8 4.4L9.8 2.6" transform="rotate({60 * i} 8 8)"/>' for i in range(6)) + '</g>'),
    "flame": (16, 16, '<mask id="m"><rect width="16" height="16" fill="#FFF"/><path d="M8.2 9C8.6 10.4 10 11 10 12.6A2 2 0 0 1 6 12.6C6 11.2 7.6 10.6 8.2 9Z" fill="#000" fill-opacity=".6"/></mask>'
              '<path d="M8.4 .6C9 4 13 6 13 10.2A5 5 0 0 1 3 10.2C3 8 4.4 6.8 4.7 4.8C5.8 5.4 6.4 6.2 6.5 7.3C8 5.6 8.8 3.2 8.4 .6Z" fill="#FFF" mask="url(#m)"/>'),
    # Bouche d'un chaudron vue de dessus, avec ses deux anses.
    "pot": (24, 24, '<path d="M2.6 8.6H1.5A.9 .9 0 0 0 .6 9.5V14.5A.9 .9 0 0 0 1.5 15.4H2.6M21.4 8.6H22.5A.9 .9 0 0 1 23.4 9.5V14.5A.9 .9 0 0 1 22.5 15.4H21.4" fill="none" stroke="#FFF" stroke-width="1"/>'
            '<circle cx="12" cy="12" r="9.8" fill="#150B06" fill-opacity=".6" stroke="#FFF" stroke-width="1.3"/><circle cx="12" cy="12" r="8.3" fill="none" stroke="#FFF" stroke-width=".4" stroke-opacity=".6"/>'),
    "capsule": (44, 16, '<rect x=".6" y="1" width="42.8" height="14" rx="7" fill="none" stroke="#FFF" stroke-width=".7"/>'),
    "capsule_fill": (44, 16, '<rect x=".6" y="1" width="42.8" height="14" rx="7" fill="#FFF"/>'),
}

if __name__ == "__main__":
    SORTIE.mkdir(parents=True, exist_ok=True)
    for nom, (l, h, dessin) in TEXTURES.items():
        svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {l} {h}" width="{l}" height="{h}">{DEFS}{dessin}</svg>'
        subprocess.run(["rsvg-convert", "-w", str(l * ECHELLE), "-h", str(h * ECHELLE), "-o", SORTIE / f"{nom}.png"],
                       input=svg.encode(), check=True)
        (SORTIE / f"{nom}.png.mcmeta").write_text('{\n  "texture": {\n    "blur": true,\n    "clamp": true\n  }\n}\n')
        print(nom, l * ECHELLE, h * ECHELLE)

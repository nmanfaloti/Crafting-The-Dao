# Lumière, contrôles, aperçu et paquet : ceux de Wudang, avec les zones et les noms d'ici.
_f = (WUDANG / "fin.py").read_text(encoding="utf8")
def _remplace(a, b):
    global _f
    assert a in _f, a; _f = _f.replace(a, b)
_z = next(l for l in _f.splitlines() if l.startswith("zone = "))
_remplace(_z, "zone = (RR < 170) | (VD < 4) | (RR < 217) & (np.abs(ANG) < 14)")
_remplace("d0 = at(0, 1, 3)", "d0 = DEPART")
_remplace("SRC = {", "SRC = {**{MOD + 'crystal_lamp_' + k: 15 for k in ('wood', 'qi', 'fire')}, 'verdant_froglight': 15, MOD + 'viper_lily': 5, MOD + 'widow_bell': 4, MOD + 'ghost_poppy': 4, ")
_a, _b = _f.index("bouche = 0"), _f.index('print("lampes sans appui"'); _f = _f[:_a] + _f[_b:]
_remplace('"ink_lotus", 40', '"viper", 120, 220, 80), ("widow", 130, 70, 190), ("ghost", 220, 240, 235), ("bamboo", 120, 160, 60), ("mud", 142, 106, 79), ("terracotta", 170, 120, 90), ("dark_oak", 66, 43, 20), ("jungle", 70, 120, 40), ("azalea", 100, 130, 50), ("ink_lotus", 40')
_remplace('NS="wudang_v2"', "NS=NOM"); _remplace("Secte Wudang v2", "Secte Tang v4"); _remplace("Wudang", "La secte Tang"); _remplace("CENTRE.save", "CENTRES.save")
_remplace("vu[d0] = True; q = deque([d0])", "q = deque([d0, at(CH[0] + 1, CH[1], CH[2])]); [vu.__setitem__(p, True) for p in q]")   # l'île se rejoint par le cercle
_remplace("lie = np.cumprod(plein, axis=1).astype(bool);", "lie = np.cumprod(plein, axis=1).astype(bool); lie |= plein & (np.arange(A.shape[1])[None, :, None] > IT - 36 - Y0) & (RR < 62)[:, None, :];")
R_ILE, _o = 50, lambda x, y, z: f"~{x} ~{y - 1} ~{z + 2}"
ILE_FN = {
 "relier": f"# Chaque cercle retient où est l'autre : cela dépend de l'endroit de la pose.\nkill @e[type=marker,tag={NOM}_haut]\nkill @e[type=marker,tag={NOM}_bas]\nkill @e[type=marker,tag={NOM}_ile]\nexecute align xyz run summon marker {_o(*CH)} {{Tags:[\"{NOM}_haut\"]}}\nexecute align xyz run summon marker {_o(*CB)} {{Tags:[\"{NOM}_bas\"]}}\nexecute align xyz run summon marker {_o(0, IT, CZ)} {{Tags:[\"{NOM}_ile\"]}}\n"
   + "".join(f"execute align xyz store result block {_o(*ici)} EffectData.Link.other.pos[{i}] int 1 run data get entity @e[type=marker,tag={NOM}_{la},limit=1] Pos[{i}]\n" for ici, la in ((CB, "haut"), (CH, "bas")) for i in range(3)) + f"kill @e[type=marker,tag={NOM}_haut]\nkill @e[type=marker,tag={NOM}_bas]\n",
 "ile": f"execute as @e[type=marker,tag={NOM}_ile] at @s if entity @a[distance=..{R_ILE + 40}] run function {NOM}:garde\n",
 "garde": f"# Un joueur est admis s'il sort du cercle, ou s'il est Grand maître des formations ; en créatif, le serpent laisse passer.\ntag @a[distance=..{R_ILE}] add {NOM}_dans\ntag @a[tag={NOM}_admis,tag=!{NOM}_dans] remove {NOM}_admis\nexecute as @a[tag={NOM}_dans,tag=!{NOM}_admis,gamemode=!creative,gamemode=!spectator] run function {NOM}:juger\ntag @a remove {NOM}_dans\n",
 "juger": f"execute positioned ~{CH[0] + .5} ~{CH[1] - IT} ~{CH[2] - CZ + .5} if entity @s[distance=..6] run return run tag @s add {NOM}_admis\nscoreboard objectives add {NOM} dummy\nscoreboard players set xp {NOM} 0\nexecute store result score xp {NOM} run data get entity @s \"neoforge:attachments\".\"ctdmod:formation\".xp\nexecute if score xp {NOM} matches 13500.. run title @s actionbar {{\"text\":\"Le serpent s'incline devant un Grand maître.\",\"color\":\"green\"}}\nexecute if score xp {NOM} matches 13500.. run return run tag @s add {NOM}_admis\ntp @s ~{CB[0] - 3.5} ~{CB[1] - IT} ~{CB[2] - CZ + .5} -90 0\neffect give @s darkness 4 0 true\nexecute at @s run playsound entity.ender_dragon.growl hostile @s ~ ~ ~ 1 0.7\ntitle @s actionbar {{\"text\":\"L'ouroboros t'a recraché : passe par le cercle, ou deviens Grand maître.\",\"color\":\"dark_green\"}}\n",
}
_remplace('ec("nettoyer", f"kill', 'ec("nettoyer", f"function {NS}:relier\\nkill'); _remplace('    print("morceaux", len(parts), out)', '    [ec(k, v) for k, v in ILE_FN.items()]; tk = out / "data/minecraft/tags/function"; tk.mkdir(parents=True, exist_ok=True); (tk / "tick.json").write_text(json.dumps({"values": [NS + ":ile"]}), encoding="utf8")\n    print("morceaux", len(parts), out)')
_f = _f.replace("193", "81").replace("a + 192", "a + 80")
_d = next(y for y in range(0, 6) if w.get(0, y + 1, 4) is None)
_remplace('parts = w.save(d / "structure", NS, "p")', 'parts = w.save(d / "structure", NS, "p", data=PANNEAUX)')
_dx, _dz = round(cx_[14]), round(cz_[14]); _d = next(y for y in range(-1, 40) if w.get(_dx, y, _dz) is not None and w.get(_dx, y + 1, _dz) is None and w.get(_dx, y + 2, _dz) is None)
DEPART = (_dx + X, _d + 1 - Y0, _dz)
exec(compile(_f, "fin", "exec"))

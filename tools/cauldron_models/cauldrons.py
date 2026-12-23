exec(open("D:/Projets/Crafting-The-Dao/tools/cauldron_models/formed_lib.py").read())
P = {}
# ------------------------------------------------------------------ BRONZE
pal = {"main": ((0.10,0.07,0.05),(0.24,0.17,0.12),(0.42,0.32,0.24)), "dark": ((0.05,0.035,0.025),(0.12,0.09,0.06),(0.20,0.15,0.10)),
       "light": ((0.20,0.15,0.11),(0.36,0.28,0.21),(0.55,0.45,0.36)), "accent": ((0.14,0.11,0.09),(0.30,0.25,0.21),(0.52,0.46,0.40)),
       "accent2": ((0.30,0.22,0.12),(0.55,0.42,0.24),(0.80,0.66,0.42)), "inner": ((0.03,0.02,0.015),(0.07,0.05,0.035),(0.11,0.08,0.06)),
       "glow": ((0.6,0.2,0.05),(0.95,0.5,0.1),(1.0,0.85,0.4))}
body = []
body += pot([("base", -8, -6, 9, 3, "dark", False), ("bottom", -6, -3, 11.5, 4, "main", False),
             ("lower", -3, -1, 13, 4, "main", False), ("belly", -1, 6, 13.5, 5, "main", True),
             ("clouds", 6, 10, 13, 5, "accent", True), ("upper", 10, 12, 11.5, 4, "main", True),
             ("shoulder", 12, 14, 9.5, 3, "main", True), ("neck", 14, 17, 7, 2, "dark", True),
             ("lip", 17, 18, 7.5, 2, "light", True)], 2)
leg = [("mask", [-5, -9, -5], [2, -5, 2], "light"), ("shin", [-4, -14, -4], [1, -9, 1], "main"), ("paw", [-5.5, -16, -5.5], [2, -14, 2], "dark")]
body += four(leg)
z0, z1 = 6.5, 9.5
handle = [("d_low", [-7, 1, z0], [-5, 4, z1], "main"), ("d_out", [-10, 0, z0], [-7, 5, z1], "main"),
          ("d_side", [-12, 4, z0], [-9, 12, z1], "main"), ("d_up", [-11, 12, z0], [-8, 16, z1], "main"),
          ("d_back", [-8, 14, z0], [-4, 16.5, z1], "main"), ("d_bend", [-5, 12.5, z0], [-2.5, 15.5, z1], "main"),
          ("d_paw", [-4, 10.5, z0], [-1.5, 13, z1], "main"), ("d_neck", [-12, 16, z0], [-9, 19, z1], "main"),
          ("d_head", [-14, 18, 6], [-9, 22, 10], "light"), ("d_jaw", [-15.5, 18.5, 6.5], [-14, 20.5, 9.5], "light"),
          ("d_mane", [-10, 19, 6], [-8, 23, 10], "accent"), ("d_horn", [-11, 22, 7], [-9.5, 25, 9], "accent"),
          ("ring_t", [-12, -2, 7.5], [-8, -1, 8.5], "dark"), ("ring_l", [-12, -6, 7.5], [-11, -2, 8.5], "dark"),
          ("ring_r", [-9, -6, 7.5], [-8, -2, 8.5], "dark"), ("ring_b", [-12, -7, 7.5], [-8, -6, 8.5], "dark"),
          ("ring_hook", [-10.5, -1, 7.5], [-9.5, 0, 8.5], "dark")]
body += handle + mirror_x(handle)
lid = []
lid += octagon("lid_rim", 18, 20, 8, None, 3, "light")
lid += octagon("lid_cone", 20, 22, 6.5, None, 2, "main")
lid += octagon("lid_key", 22, 23, 5.5, None, 2, "accent")
lid += octagon("lid_top", 23, 25, 3.5, None, 1, "main")
lid += [("finial_a", [6.5, 25, 6.5], [9.5, 26, 9.5], "dark"), ("finial_b", [6, 26, 6], [10, 28, 10], "dark"),
        ("finial_c", [7, 28, 7], [9, 30, 9], "dark"), ("finial_d", [7.5, 30, 7.5], [8.5, 31, 8.5], "dark")]
P["bronze"] = make_cauldron("bronze_cauldron", "bronze", body, lid, pal, [0.0, -2.125, 1.0])
# ------------------------------------------------------------------ JADE
pal = {"main": ((0.05,0.20,0.13),(0.16,0.48,0.33),(0.50,0.82,0.64)), "dark": ((0.02,0.08,0.05),(0.06,0.20,0.13),(0.10,0.30,0.20)),
       "light": ((0.30,0.60,0.46),(0.55,0.84,0.70),(0.82,0.97,0.88)), "accent": ((0.70,0.74,0.70),(0.88,0.92,0.88),(1.0,1.0,0.98)),
       "accent2": ((0.45,0.32,0.06),(0.85,0.65,0.20),(1.0,0.90,0.50)), "inner": ((0.04,0.10,0.07),(0.08,0.18,0.12),(0.12,0.26,0.18)),
       "glow": ((0.55,0.90,0.75),(0.80,1.0,0.90),(1.0,1.0,1.0))}
body = []
body += pot([("bottom", -9, -5, 8, 2, "dark", False), ("lower", -5, -1, 12, 4, "main", False),
             ("belly", -1, 2, 15, 5, "main", True), ("band_low", 2, 4, 15.5, 5, "accent2", True),
             ("belly2", 4, 10, 15, 5, "main", True), ("band", 10, 12, 15.5, 5, "accent2", True),
             ("shoulder", 12, 13, 12, 4, "main", True), ("clouds", 13, 15, 12.5, 4, "accent", True),
             ("shoulder2", 15, 17, 12, 4, "main", True), ("neck", 17, 19, 7, 2, "accent2", True)], 2)
leg = [("mask", [-6, -9, -6], [1, -4, 1], "light"), ("ring", [-5.5, -11, -5.5], [0.5, -10, 0.5], "accent2"),
       ("shin", [-5, -14, -5], [0, -9, 0], "main"), ("paw", [-6.5, -16, -6.5], [1, -14, 1], "dark")]
body += four(leg)
handle = [("arm", [-11.5, 14, 6.5], [-8, 16, 9.5], "accent2"), ("arm_bend", [-9, 12, 6.5], [-7, 15, 9.5], "accent2"),
          ("arm_foot", [-8, 10.5, 6.5], [-6.5, 12.5, 9.5], "accent2"), ("up_a", [-12, 8, 5], [-10, 18, 6.5], "accent2"),
          ("up_b", [-12, 8, 9.5], [-10, 18, 11], "accent2"), ("top", [-12, 18, 5], [-10, 20, 11], "accent2"),
          ("bot", [-12, 6, 5], [-10, 8, 11], "accent2")]
body += handle + mirror_x(handle)
lid = []
lid += octagon("lid_rim", 19, 21, 8, None, 2, "light")
lid += octagon("lid_cone", 21, 22, 6, None, 2, "main")
lid += octagon("lid_band", 22, 23, 6.5, None, 2, "accent2")
lid += octagon("lid_cone2", 23, 24, 6, None, 2, "main")
lid += octagon("lid_top", 24, 26, 3.5, None, 1, "accent2")
lid += [("pearl", [6.2, 26, 6.2], [9.8, 29.5, 9.8], "glow"), ("pearl_tip", [7.2, 29.5, 7.2], [8.8, 30.5, 8.8], "glow")]
P["jade"] = make_cauldron("jade_cauldron", "jade", body, lid, pal, [0.0, -2.1875, 1.0])
# ------------------------------------------------------------------ DRAGON
pal = {"main": ((0.45,0.30,0.05),(0.85,0.62,0.16),(1.0,0.88,0.45)), "dark": ((0.07,0.06,0.07),(0.15,0.13,0.15),(0.26,0.23,0.26)),
       "light": ((0.70,0.55,0.20),(0.96,0.82,0.42),(1.0,0.96,0.75)), "accent": ((0.32,0.04,0.03),(0.62,0.10,0.07),(0.86,0.26,0.16)),
       "accent2": ((0.55,0.38,0.05),(0.96,0.76,0.24),(1.0,0.95,0.62)), "inner": ((0.12,0.03,0.02),(0.24,0.06,0.04),(0.34,0.10,0.06)),
       "glow": ((0.95,0.45,0.05),(1.0,0.72,0.20),(1.0,0.95,0.70))}
body = []
body += [("plat_n", [-32, -16, -32], [48, -12, 0], "dark"), ("plat_s", [-32, -16, 16], [48, -12, 48], "dark"),
         ("plat_w", [-32, -16, 0], [0, -12, 16], "dark"), ("plat_e", [16, -16, 0], [48, -12, 16], "dark")]
body += [("trim_n", [-32, -12, -32], [48, -11, -29], "accent2"), ("trim_s", [-32, -12, 45], [48, -11, 48], "accent2"),
         ("trim_w", [-32, -12, -29], [-29, -11, 45], "accent2"), ("trim_e", [45, -12, -29], [48, -11, 45], "accent2")]
body += pot([("base", -6, -4, 11, 4, "main", False), ("bottom", -4, -1, 15, 5, "accent", False),
             ("belly", -1, 3, 17, 6, "accent", True), ("band_mid", 3, 5, 17.5, 6, "accent2", True),
             ("belly2", 5, 8, 17, 6, "accent", True), ("upper", 8, 11, 16, 6, "accent", True),
             ("rim", 11, 13, 16.5, 6, "main", True), ("shoulder", 13, 16, 13, 5, "main", True),
             ("neck", 16, 18, 9, 3, "accent2", True)], 2.5)
leg = [("lhead", [-6, -7, -6], [1, -2, 1], "main"), ("lsnout", [-7.5, -6, -2], [-6, -4, 0], "light"),
       ("lshin", [-5, -11, -5], [0, -7, 0], "main"), ("lclaw", [-6.5, -12, -6.5], [1.5, -11, 1.5], "accent2")]
body += four(leg)
handle = [("h_neck", [-12, 9, 5.5], [-7.5, 14, 10.5], "main"), ("h_head", [-15, 10, 4], [-11, 16, 12], "main"),
          ("h_jaw", [-16, 10.5, 5.5], [-15, 13, 10.5], "light"), ("h_mane", [-13, 16, 5], [-10, 18, 11], "accent2"),
          ("h_horn_a", [-13, 18, 5], [-12, 20.5, 6.5], "accent2"), ("h_horn_b", [-13, 18, 9.5], [-12, 20.5, 11], "accent2"),
          ("h_ring", [-14.5, 6, 7], [-13.5, 10, 9], "accent2")]
body += handle + mirror_x(handle)
lid = []
lid += octagon("lid_rim", 18, 20, 10, None, 3, "main")
lid += octagon("lid_red", 20, 23, 8, None, 3, "accent")
lid += octagon("lid_gold", 23, 25, 5.5, None, 2, "main")
lid += [("horn_w", [-1, 23, 6.5], [1, 27, 9.5], "accent2"), ("horn_w2", [-2.5, 27, 6.5], [-0.5, 30, 9.5], "accent2"),
        ("horn_e", [15, 23, 6.5], [17, 27, 9.5], "accent2"), ("horn_e2", [16.5, 27, 6.5], [18.5, 30, 9.5], "accent2"),
        ("crest_body", [6, 25, 5.5], [10, 28, 10.5], "main"), ("crest_head", [6.5, 28, 4.5], [9.5, 31, 9], "light"),
        ("crest_pearl", [7, 28.5, 3], [9, 30.5, 4.5], "glow")]
P["dragon"] = make_cauldron("dragon_cauldron", "dragon", body, lid, pal, [0.0, -1.9375, 1.6], 5/3)
print(P)

# check: every model holds together (cubes touch over a face, not just an edge)
def touching(f, t, f2, t2, eps=0.05):
    gaps = [max(f[i], f2[i]) - min(t[i], t2[i]) for i in range(3)]   # <0 overlap, 0 touch, >0 apart
    return all(g <= eps for g in gaps) and sum(g < -eps for g in gaps) >= 2
for cname in ("bronze_cauldron", "bronze_cauldron_lid", "jade_cauldron", "jade_cauldron_lid", "dragon_cauldron", "dragon_cauldron_lid"):
    obs = [(o.name, list(o["mc_from"]), list(o["mc_to"])) for o in bpy.data.collections[cname].objects]
    seen, todo = {0}, [0]
    while todo:
        i = todo.pop()
        for j in range(len(obs)):
            if j not in seen and touching(obs[i][1], obs[i][2], obs[j][1], obs[j][2]):
                seen.add(j); todo.append(j)
    print(cname, "loose parts:", [obs[j][0] for j in range(len(obs)) if j not in seen])

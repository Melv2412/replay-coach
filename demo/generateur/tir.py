"""Tir en suspension, vue de côté. 7 s. Flash de la LED à 0,5 s ; lâcher du ballon à 2,30 s.

Avant le lâcher, c'est le BALLON qui suit une trajectoire (relative au cou) et les deux bras
vont le chercher par cinématique inverse. Après le lâcher, le bras qui tire passe en « col de cygne ».
"""
import math
from moteur import (AVANT_BRAS, BALLON_R, BRAS, Squelette, ik2, interp_poses, lisse)

DUREE = 7.0
X_JOUEUR = 430
T_FLASH = 0.5
T_LACHER = 2.30
T_VOL = 1.0
CIBLE = (1082, 250)
GRAVITE = 1000.0

CORPS_CLES = [
    (0.00, dict(tronc=177, cuisse=6, jambe=-3, pied=90, saut=0, ecart=-10)),
    (0.90, dict(tronc=177, cuisse=6, jambe=-3, pied=90, saut=0, ecart=-10)),
    (1.45, dict(tronc=166, cuisse=52, jambe=-22, pied=90, saut=0, ecart=-12)),   # flexion
    (1.72, dict(tronc=174, cuisse=10, jambe=0, pied=60, saut=16, ecart=-8)),     # impulsion
    (2.30, dict(tronc=178, cuisse=16, jambe=-8, pied=38, saut=80, ecart=-14)),   # sommet
    (2.85, dict(tronc=177, cuisse=10, jambe=-4, pied=55, saut=22, ecart=-10)),
    (3.05, dict(tronc=170, cuisse=34, jambe=-14, pied=90, saut=0, ecart=-10)),   # réception
    (3.50, dict(tronc=177, cuisse=8, jambe=-4, pied=90, saut=0, ecart=-10)),
    (7.00, dict(tronc=177, cuisse=8, jambe=-4, pied=90, saut=0, ecart=-10)),
]

# position du ballon par rapport au cou (dx vers l'avant, dy vers le bas)
BALLON_CLES = [
    (0.00, dict(x=46, y=58)),
    (0.90, dict(x=46, y=58)),
    (1.45, dict(x=60, y=92)),      # ballon bas pendant la flexion
    (1.95, dict(x=18, y=-62)),     # armé au-dessus du front
    (2.22, dict(x=14, y=-80)),
    (2.30, dict(x=30, y=-100)),    # lâcher
]

# après le lâcher : bras qui tire (b, a) et bras guide (gb, ga, gm)
SUITE_CLES = [
    (2.30, dict(b=155, a=172, gb=150, ga=176, gm=176)),
    (2.55, dict(b=158, a=168, gb=118, ga=140, gm=140)),   # col de cygne
    (3.40, dict(b=156, a=166, gb=50, ga=30, gm=25)),
    (4.60, dict(b=156, a=166, gb=10, ga=8, gm=5)),        # on tient le geste
    (5.60, dict(b=8, a=10, gb=10, ga=8, gm=5)),           # bras relâchés
    (7.00, dict(b=8, a=10, gb=10, ga=8, gm=5)),
]


def _ballon_tenu(s, t):
    o = interp_poses(BALLON_CLES, t)
    return s.cou[0] + o["x"], s.cou[1] + o["y"]


def _bras_ik(s, centre):
    """Main qui tire sous le ballon ; main guide sur le côté arrière."""
    tir = ik2(s.epaule, (centre[0] - 6, centre[1] + BALLON_R + 4), BRAS, AVANT_BRAS, coude_vers_bas=False)
    guide = ik2(s.epaule, (centre[0] - BALLON_R + 4, centre[1] - 4), BRAS, AVANT_BRAS, coude_vers_bas=False)
    return tir, guide


def angle_main(t, a_avant):
    """Poignet : cassé en arrière pendant l'armé, puis « flick » rapide vers l'avant au lâcher."""
    arme = lisse((t - 1.55) / 0.45)            # 0 → 1 entre 1,55 s et 2,00 s
    flick = lisse((t - (T_LACHER - 0.06)) / 0.14)
    relache = lisse((t - 4.6) / 1.0)
    pli = 20 + 55 * arme                         # poignet cassé en arrière
    pli = pli * (1 - flick) - 75 * flick         # flick vers l'avant
    pli = pli * (1 - relache) + 0 * relache
    return a_avant + pli


def etat(t):
    s = Squelette(interp_poses(CORPS_CLES, t), X_JOUEUR)
    pose = s.p
    if t <= T_LACHER:
        centre = _ballon_tenu(s, t)
        (b, a), (gb, ga) = _bras_ik(s, centre)
        bras = (b, a, angle_main(t, a))
        guide = (gb, ga, ga + 70)
        rot = 0.0
        filet_t = None
    else:
        # angles du bras au lâcher → suite du geste
        s_l = Squelette(interp_poses(CORPS_CLES, T_LACHER), X_JOUEUR)
        c_l = _ballon_tenu(s_l, T_LACHER)
        (b0, a0), (gb0, ga0) = _bras_ik(s_l, c_l)
        # même angle écrit près de la valeur suivante : pas de tour complet du bras à l'interpolation
        suite = SUITE_CLES[1][1]
        b0, a0 = _proche(b0, suite["b"]), _proche(a0, suite["a"])
        gb0, ga0 = _proche(gb0, suite["gb"]), _proche(ga0, suite["ga"])
        cles = [(T_LACHER, dict(b=b0, a=a0, gb=gb0, ga=ga0, gm=ga0 + 70))] + SUITE_CLES[1:]
        k = interp_poses(cles, t)
        bras = (k["b"], k["a"], angle_main(t, k["a"]))
        guide = (k["gb"], k["ga"], k["gm"])

        x0, y0 = c_l
        vx = (CIBLE[0] - x0) / T_VOL
        vy = (CIBLE[1] - y0 - 0.5 * GRAVITE * T_VOL ** 2) / T_VOL
        tt = t - T_LACHER
        rot = -tt * 9  # effet rétro
        if tt <= T_VOL:
            centre = (x0 + vx * tt, y0 + vy * tt + 0.5 * GRAVITE * tt * tt)
            filet_t = None
        else:
            centre, filet_t = _apres_panier(tt - T_VOL)

    coude, poignet, doigts = s.bras(*bras)
    return dict(squelette=s, bras=bras, guide=guide, ballon=centre, rotation=rot, filet_t=filet_t,
                saut=pose["saut"], poignet=poignet, avant=bras[1], main=bras[2])


def _proche(angle, reference):
    """Renvoie l'angle équivalent (±360°) le plus proche de la référence."""
    while angle - reference > 180:
        angle -= 360
    while angle - reference < -180:
        angle += 360
    return angle


def _apres_panier(t2):
    """Le ballon traverse le filet, tombe et rebondit (rebonds amortis)."""
    y_sortie = 300
    if t2 < 0.18:
        return (CIBLE[0], CIBLE[1] + (y_sortie - CIBLE[1]) * t2 / 0.18), t2
    t3 = t2 - 0.18
    sol = 640 - BALLON_R
    v0 = 120.0
    x = CIBLE[0] - 45 * t3
    y = y_sortie + v0 * t3 + 0.5 * GRAVITE * t3 * t3
    if y <= sol:
        return (x, y), t2
    t_impact = (-v0 + math.sqrt(v0 ** 2 + 2 * GRAVITE * (sol - y_sortie))) / GRAVITE
    v = (v0 + GRAVITE * t_impact) * 0.55
    t4 = t3 - t_impact
    while v >= 40:
        duree = 2 * v / GRAVITE
        if t4 < duree:
            return (x, sol - (v * t4 - 0.5 * GRAVITE * t4 * t4)), t2
        t4 -= duree
        v *= 0.55
    return (x, sol), t2

"""Moteur de dessin commun : squelette 2D en vue de côté, décor, ballon, capteur au poignet.

Convention d'angle (absolue, en degrés) : 0 = vers le bas, 90 = vers la droite, 180 = vers le haut.
Direction d'un segment d'angle a : (sin a, cos a) en coordonnées écran (y vers le bas).
"""
import math
import cairo

L, H = 1280, 720
SOL = 640

FOND = (0xf4 / 255, 0xf4 / 255, 0xf2 / 255)
SOL_COUL = (0xe9 / 255, 0xe7 / 255, 0xe1 / 255)
LIGNE = (0xde / 255, 0xdc / 255, 0xd6 / 255)
CORPS = (0x24 / 255, 0x24 / 255, 0x26 / 255)
CORPS_LOIN = (0x5c / 255, 0x5c / 255, 0x60 / 255)
ORANGE = (0xd9 / 255, 0x48 / 255, 0x0f / 255)
BALLON = (0xe8 / 255, 0x6a / 255, 0x1c / 255)
COUTURE = (0x7a / 255, 0x2a / 255, 0x08 / 255)

# longueurs (px)
TRONC, COU, TETE_R = 150, 40, 30
BRAS, AVANT_BRAS, MAIN = 74, 70, 22
CUISSE, JAMBE, PIED = 96, 94, 34
EPAIS = {"tronc": 46, "bras": 20, "avant": 17, "main": 13, "cuisse": 30, "jambe": 22, "pied": 14}
BALLON_R = 24


def direc(a):
    r = math.radians(a)
    return math.sin(r), math.cos(r)


def pt(p, a, longueur):
    dx, dy = direc(a)
    return p[0] + dx * longueur, p[1] + dy * longueur


def lisse(x):
    x = max(0.0, min(1.0, x))
    return x * x * (3 - 2 * x)


def interp_poses(cles, t):
    """cles : liste (temps, dict) triée. Interpolation lissée de chaque valeur."""
    if t <= cles[0][0]:
        return dict(cles[0][1])
    for (t0, p0), (t1, p1) in zip(cles, cles[1:]):
        if t <= t1:
            u = lisse((t - t0) / (t1 - t0))
            return {k: p0[k] + (p1[k] - p0[k]) * u for k in p0}
    return dict(cles[-1][1])


def ik2(epaule, cible, l1, l2, coude_vers_bas=True):
    """Bras à 2 segments qui atteint la cible ; renvoie (angle bras, angle avant-bras)."""
    dx, dy = cible[0] - epaule[0], cible[1] - epaule[1]
    d = max(1e-6, min(math.hypot(dx, dy), l1 + l2 - 1e-3))
    base = math.degrees(math.atan2(dx, dy))  # même convention que direc()
    cos_a = (l1 * l1 + d * d - l2 * l2) / (2 * l1 * d)
    a = math.degrees(math.acos(max(-1, min(1, cos_a))))
    a1 = base + (a if coude_vers_bas else -a)
    coude = pt(epaule, a1, l1)
    a2 = math.degrees(math.atan2(cible[0] - coude[0], cible[1] - coude[1]))
    return a1, a2


class Squelette:
    """Calcule les articulations à partir d'une pose."""

    def __init__(self, pose, x_bassin):
        self.p = pose
        h_jambe = CUISSE * direc(pose["cuisse"])[1] + JAMBE * direc(pose["jambe"])[1]
        y_bassin = SOL - 12 - h_jambe - pose.get("saut", 0.0)
        self.bassin = (x_bassin, y_bassin)
        self.cou = pt(self.bassin, pose["tronc"], TRONC)
        self.tete = pt(self.cou, pose["tronc"] - 4, COU)
        self.epaule = pt(self.bassin, pose["tronc"], TRONC - 14)
        # jambe proche / lointaine (la lointaine légèrement décalée)
        self.jambes = []
        for dec in (0.0, pose.get("ecart", 0.0)):
            genou = pt(self.bassin, pose["cuisse"] + dec, CUISSE)
            cheville = pt(genou, pose["jambe"] + dec * 0.6, JAMBE)
            orteil = pt(cheville, pose.get("pied", 90), PIED)
            self.jambes.append((genou, cheville, orteil))

    def bras(self, a_bras, a_avant, a_main):
        coude = pt(self.epaule, a_bras, BRAS)
        poignet = pt(coude, a_avant, AVANT_BRAS)
        doigts = pt(poignet, a_main, MAIN)
        return coude, poignet, doigts


def segment(c, p0, p1, epais, coul):
    c.set_source_rgb(*coul)
    c.set_line_width(epais)
    c.set_line_cap(cairo.LINE_CAP_ROUND)
    c.move_to(*p0)
    c.line_to(*p1)
    c.stroke()


def decor(c, panier=True, filet_t=None):
    c.set_source_rgb(*FOND)
    c.paint()
    c.set_source_rgb(*SOL_COUL)
    c.rectangle(0, SOL, L, H - SOL)
    c.fill()
    c.set_source_rgb(*LIGNE)
    c.set_line_width(3)
    c.move_to(0, SOL)
    c.line_to(L, SOL)
    c.stroke()
    if panier:
        # poteau, planche, cercle, filet
        c.set_source_rgb(0.62, 0.62, 0.64)
        c.rectangle(1188, 200, 14, SOL - 200)
        c.fill()
        c.move_to(1195, 214)
        c.line_to(1132, 214)
        c.set_line_width(10)
        c.stroke()
        c.set_source_rgb(1, 1, 1)
        c.rectangle(1118, 120, 14, 170)
        c.fill()
        c.set_source_rgb(0.75, 0.75, 0.77)
        c.set_line_width(2)
        c.rectangle(1118, 120, 14, 170)
        c.stroke()
        dessiner_filet(c, filet_t)
        segment(c, (1046, 262), (1118, 262), 7, ORANGE)


def dessiner_filet(c, t_passage):
    """Filet sous le cercle ; il ondule brièvement quand le ballon passe."""
    amp = 0.0
    if t_passage is not None and 0 <= t_passage < 0.6:
        amp = 7 * math.sin(t_passage * 30) * (1 - t_passage / 0.6)
    c.set_source_rgb(0.80, 0.80, 0.80)
    c.set_line_width(2)
    haut = [(1050 + i * 13.6, 264) for i in range(6)]
    bas = [(1062 + i * 9.0 + amp * (0.5 - i / 5), 318) for i in range(6)]
    for i in range(6):
        c.move_to(*haut[i])
        c.line_to(*bas[min(5, i + 1)] if i % 2 == 0 else bas[max(0, i - 1)])
        c.stroke()
        c.move_to(*haut[i])
        c.line_to(*bas[i])
        c.stroke()
    c.move_to(*bas[0])
    for b in bas[1:]:
        c.line_to(*b)
    c.stroke()


def ombre(c, x, hauteur_saut):
    rx = 70 * (1 - min(hauteur_saut, 120) / 260)
    c.save()
    c.translate(x + 10, SOL + 4)
    c.scale(rx, 7)
    c.arc(0, 0, 1, 0, 2 * math.pi)
    c.restore()
    c.set_source_rgba(0, 0, 0, 0.10)
    c.fill()


def ballon(c, centre, rotation=0.0):
    x, y = centre
    c.set_source_rgb(*BALLON)
    c.arc(x, y, BALLON_R, 0, 2 * math.pi)
    c.fill()
    c.set_source_rgb(*COUTURE)
    c.set_line_width(2)
    c.save()
    c.translate(x, y)
    c.rotate(rotation)
    c.move_to(-BALLON_R, 0)
    c.line_to(BALLON_R, 0)
    c.move_to(0, -BALLON_R)
    c.line_to(0, BALLON_R)
    c.stroke()
    c.arc(-BALLON_R * 1.15, 0, BALLON_R * 0.85, -0.9, 0.9)
    c.stroke()
    c.arc(BALLON_R * 1.15, 0, BALLON_R * 0.85, math.pi - 0.9, math.pi + 0.9)
    c.stroke()
    c.restore()


def capteur(c, poignet, a_avant, flash):
    """Boîtier noir au poignet ; la LED s'allume en blanc-jaune pendant le flash."""
    c.save()
    c.translate(*poignet)
    c.rotate(-math.radians(a_avant))
    c.translate(0, -12)
    c.set_source_rgb(0.08, 0.08, 0.09)
    c.rectangle(-11, -9, 22, 18)
    c.fill()
    if flash > 0:
        c.set_source_rgb(1.0, 0.92, 0.45)
        c.arc(0, 0, 6, 0, 2 * math.pi)
        c.fill()
        c.set_source_rgba(1.0, 0.85, 0.3, 0.55 * flash)
        c.set_line_width(3)
        c.arc(0, 0, 13 + 10 * (1 - flash), 0, 2 * math.pi)
        c.stroke()
    else:
        c.set_source_rgb(0.35, 0.12, 0.05)
        c.arc(0, 0, 3.5, 0, 2 * math.pi)
        c.fill()
    c.restore()


def personnage(c, s, bras_loin, bras_proche, flash):
    """Ordre de dessin : membres lointains, corps, membres proches, capteur."""
    # jambe lointaine
    g, ch, o = s.jambes[1]
    segment(c, s.bassin, g, EPAIS["cuisse"], CORPS_LOIN)
    segment(c, g, ch, EPAIS["jambe"], CORPS_LOIN)
    segment(c, ch, o, EPAIS["pied"], CORPS_LOIN)
    # bras lointain
    co, po, do = s.bras(*bras_loin)
    segment(c, s.epaule, co, EPAIS["bras"], CORPS_LOIN)
    segment(c, co, po, EPAIS["avant"], CORPS_LOIN)
    segment(c, po, do, EPAIS["main"], CORPS_LOIN)
    # tronc et tête
    segment(c, s.bassin, s.cou, EPAIS["tronc"], CORPS)
    c.set_source_rgb(*CORPS)
    c.arc(s.tete[0], s.tete[1], TETE_R, 0, 2 * math.pi)
    c.fill()
    # jambe proche
    g, ch, o = s.jambes[0]
    segment(c, s.bassin, g, EPAIS["cuisse"], CORPS)
    segment(c, g, ch, EPAIS["jambe"], CORPS)
    segment(c, ch, o, EPAIS["pied"], CORPS)
    # bras qui tire / dribble (orange)
    co, po, do = s.bras(*bras_proche)
    segment(c, s.epaule, co, EPAIS["bras"], ORANGE)
    segment(c, co, po, EPAIS["avant"], ORANGE)
    segment(c, po, do, EPAIS["main"], ORANGE)
    capteur(c, po, bras_proche[1], flash)
    return co, po, do


def intensite_flash(t, t_flash, duree=0.2):
    if t_flash <= t < t_flash + duree:
        return 1 - (t - t_flash) / duree * 0.6
    return 0.0

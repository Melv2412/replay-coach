"""Dribble sur place, vue de côté. 8 s. Flash de la LED à 0,5 s.

Deux rythmes : dribble haut et posé (période 0,62 s), puis à partir de 4,5 s dribble bas et rapide
(période 0,40 s), comme un changement de rythme avant une accélération. Pas de panier.
La main suit le ballon par cinématique inverse ; le poignet pousse le ballon vers le sol à chaque contact.
"""
import math
from moteur import (AVANT_BRAS, BALLON_R, BRAS, SOL, Squelette, ik2, interp_poses, lisse)

DUREE = 8.0
X_JOUEUR = 560
T_FLASH = 0.5
T_CHANGEMENT = 4.5
PANIER = False
FPS_INTEGRATION = 600

CORPS_CLES = [
    (0.0, dict(tronc=168, cuisse=30, jambe=-12, pied=90, saut=0, ecart=-16)),
    (4.3, dict(tronc=168, cuisse=30, jambe=-12, pied=90, saut=0, ecart=-16)),
    (5.0, dict(tronc=160, cuisse=50, jambe=-22, pied=90, saut=0, ecart=-22)),   # plus bas
    (8.0, dict(tronc=160, cuisse=50, jambe=-22, pied=90, saut=0, ecart=-22)),
]


def periode(t):
    u = lisse((t - T_CHANGEMENT) / 0.5)
    return 0.62 * (1 - u) + 0.40 * u


def hauteur_max(t):
    u = lisse((t - T_CHANGEMENT) / 0.5)
    return 205 * (1 - u) + 120 * u


# phase du rebond, intégrée une fois (la période change avec le temps)
_PHASES = []
_phi = 0.25  # on commence ballon dans la main
for i in range(int(DUREE * FPS_INTEGRATION) + 2):
    _PHASES.append(_phi)
    _phi += (1 / FPS_INTEGRATION) / periode(i / FPS_INTEGRATION)


def phase(t):
    return _PHASES[min(len(_PHASES) - 1, int(t * FPS_INTEGRATION))] % 1.0


def ballon_y(t):
    """Phase 0 = au sol ; 0,5 = en haut (dans la main). Parabole : rebond réaliste."""
    p = phase(t)
    h = hauteur_max(t) * (1 - (2 * p - 1) ** 2)
    return SOL - BALLON_R - h


def etat(t):
    s = Squelette(interp_poses(CORPS_CLES, t), X_JOUEUR)
    x_ballon = s.bassin[0] + 112
    y_ballon = ballon_y(t)
    p = phase(t)

    # La main accompagne le ballon autour du haut du rebond, sinon reste à hauteur de hanche.
    haut = SOL - BALLON_R - hauteur_max(t)
    contact = math.exp(-((p - 0.5) / 0.16) ** 2)          # 1 au sommet
    y_main_libre = haut + 18
    y_main = (y_ballon - BALLON_R - 2) * contact + y_main_libre * (1 - contact)
    cible = (x_ballon - 4, y_main)
    b, a = ik2(s.epaule, cible, BRAS, AVANT_BRAS, coude_vers_bas=True)
    # poignet : cassé en arrière quand le ballon remonte, poussée vers le bas après le sommet
    m = a + 35 * math.sin(2 * math.pi * (p - 0.5)) * -1
    bras = (b, a, m)
    # bras guide : devant, protège le ballon
    guide = (62, 118, 112)
    rotation = -t * 6
    coude, poignet, doigts = s.bras(*bras)
    return dict(squelette=s, bras=bras, guide=guide, ballon=(x_ballon, y_ballon), rotation=rotation,
                filet_t=None, saut=0.0, poignet=poignet, avant=a, main=m)

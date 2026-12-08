"""Fabrique une session capteur à partir du mouvement dessiné (même format que l'ESP32).

- rotation gy (°/s) = vitesse de rotation de la main (le « coup de poignet ») ;
- accélérations (m/s²) = dérivée seconde de la position du poignet, + gravité, comme un vrai accéléromètre ;
- horloge du capteur = 15 000 ms au début de la vidéo (l'ESP32 était allumé avant) ;
- F (flash) au moment où la LED s'allume dans la vidéo ; B (bouton) aux instants choisis.
"""
import math
import random

PX_PAR_METRE = 227.0      # ~1,85 m pour la hauteur du personnage
DEBUT_CAPTEUR_MS = 15000
FREQUENCE = 100


def generer(scene, boutons, sortie, graine):
    hasard = random.Random(graine)
    dt = 1.0 / FREQUENCE
    n = int(scene.DUREE * FREQUENCE)
    pos, mains = [], []
    for i in range(n + 2):
        e = scene.etat(i * dt)
        pos.append(e["poignet"])
        mains.append(e["main"])

    pos = _lisser_points(pos, 4)
    mains = _lisser(_derouler(mains), 2)

    lignes = []
    evenements = [(scene.T_FLASH, "F")] + [(t, "B") for t in boutons]
    prochain_etat = 0.0
    for i in range(1, n + 1):
        t = i * dt
        t_ms = DEBUT_CAPTEUR_MS + int(round(t * 1000))
        for (te, typ) in list(evenements):
            if te <= t:
                lignes.append(f"{typ};{DEBUT_CAPTEUR_MS + int(round(te * 1000))}")
                evenements.remove((te, typ))
        if t >= prochain_etat:
            lignes.append(f"S;{-52 - hasard.randint(0, 8)};88")
            prochain_etat += 1.0

        # vitesse de rotation de la main (dérivée centrée), bornée à la plage du gyroscope
        gy = (mains[i + 1] - mains[i - 1]) / (2 * dt)
        gy = max(-1000.0, min(1000.0, gy * 0.65)) + hasard.gauss(0, 4)  # amplitude réaliste, sans saturer
        # accélération du poignet (écran : y vers le bas → on repasse en « vers le haut »)
        ax_px = (pos[i + 1][0] - 2 * pos[i][0] + pos[i - 1][0]) / (dt * dt)
        ay_px = (pos[i + 1][1] - 2 * pos[i][1] + pos[i - 1][1]) / (dt * dt)
        ax = ax_px / PX_PAR_METRE
        ay_haut = -ay_px / PX_PAR_METRE
        # convention du simulateur : au repos, ay = -9,81
        ay = -9.81 - ay_haut
        ax = max(-60.0, min(60.0, ax)) + hasard.gauss(0, 0.15)   # plage ±8 g
        ay = max(-60.0, min(60.0, ay)) + hasard.gauss(0, 0.15)
        az = hasard.gauss(0, 0.15)
        gx = hasard.gauss(0, 3)
        gz = hasard.gauss(0, 3)
        lignes.append(f"M;{t_ms};{ax:.3f};{ay:.3f};{az:.3f};{gx:.2f};{gy:.2f};{gz:.2f}")

    with open(sortie, "w", encoding="utf-8") as f:
        f.write("\n".join(lignes) + "\n")
    return lignes


def _lisser(valeurs, rayon):
    """Moyenne glissante centrée (enlève les à-coups du calcul numérique)."""
    n = len(valeurs)
    sortie = []
    for i in range(n):
        a, b = max(0, i - rayon), min(n, i + rayon + 1)
        sortie.append(sum(valeurs[a:b]) / (b - a))
    return sortie


def _lisser_points(points, rayon):
    xs = _lisser([p[0] for p in points], rayon)
    ys = _lisser([p[1] for p in points], rayon)
    return list(zip(xs, ys))


def _derouler(angles):
    """Évite les sauts artificiels de 360° (+179° puis -179° = 2° de rotation, pas 358°)."""
    sortie = [angles[0]]
    for a in angles[1:]:
        precedent = sortie[-1]
        while a - precedent > 180:
            a -= 360
        while a - precedent < -180:
            a += 360
        sortie.append(a)
    return sortie

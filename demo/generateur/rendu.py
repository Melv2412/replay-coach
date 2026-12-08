"""Rendu d'une scène : images de contrôle ou vidéo complète (pipe vers ffmpeg)."""
import os
import subprocess
import sys

import cairo

import moteur
from moteur import L, H

FPS = 30


def dessiner(scene, t):
    surf = cairo.ImageSurface(cairo.FORMAT_RGB24, L, H)
    c = cairo.Context(surf)
    c.set_antialias(cairo.ANTIALIAS_BEST)
    e = scene.etat(t)
    moteur.decor(c, panier=getattr(scene, "PANIER", True), filet_t=e.get("filet_t"))
    moteur.ombre(c, e["squelette"].bassin[0], e["saut"])
    if getattr(scene, "BALLON_DERRIERE", False):
        moteur.ballon(c, e["ballon"], e["rotation"])
    moteur.personnage(c, e["squelette"], e["guide"], e["bras"],
                      moteur.intensite_flash(t, scene.T_FLASH))
    if not getattr(scene, "BALLON_DERRIERE", False):
        moteur.ballon(c, e["ballon"], e["rotation"])
    # le ballon passe DANS le panier : l'avant du cercle et le filet restent devant lui
    bx, by = e["ballon"]
    if getattr(scene, "PANIER", True) and 1020 < bx < 1130 and 225 < by < 340:
        moteur.dessiner_filet(c, e.get("filet_t"))
        moteur.segment(c, (1046, 262), (1118, 262), 7, moteur.ORANGE)
    return surf


def images(scene, temps, prefixe):
    for t in temps:
        dessiner(scene, t).write_to_png(f"{prefixe}_{t:.2f}.png")


def video(scene, sortie):
    tmp = sortie[:-4] + ".tmp.mp4"
    cmd = ["ffmpeg", "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "bgr0", "-s", f"{L}x{H}",
           "-r", str(FPS), "-i", "-", "-c:v", "libx264", "-preset", "veryfast", "-crf", "18",
           "-pix_fmt", "yuv420p", "-movflags", "+faststart", tmp]
    p = subprocess.Popen(cmd, stdin=subprocess.PIPE)
    n = int(round(scene.DUREE * FPS))
    for i in range(n):
        surf = dessiner(scene, i / FPS)
        surf.flush()
        p.stdin.write(bytes(surf.get_data()))
    p.stdin.close()
    if p.wait() != 0:
        sys.exit("ffmpeg a échoué")
    os.replace(tmp, sortie)

"""Régénère tout le contenu de demo/ : vidéos, images et sessions capteur.

Prérequis : Python 3, pycairo, ffmpeg.   pip install pycairo
Lancement depuis ce dossier :              python generer.py
"""
import os

import capteur
import dribble
import rendu
import tir

ICI = os.path.dirname(os.path.abspath(__file__))
DEMO = os.path.dirname(ICI)

for dossier in ("videos", "images", "capteur"):
    os.makedirs(os.path.join(DEMO, dossier), exist_ok=True)

rendu.video(tir, os.path.join(DEMO, "videos", "tir-suspension.mp4"))
rendu.video(dribble, os.path.join(DEMO, "videos", "dribble.mp4"))
for nom, t in [("1-preparation", 1.45), ("2-arme", 2.0), ("3-lacher", 2.36), ("4-col-de-cygne", 2.9)]:
    rendu.dessiner(tir, t).write_to_png(os.path.join(DEMO, "images", nom + ".png"))
capteur.generer(tir, [1.40, 2.30], os.path.join(DEMO, "capteur", "session-tir.txt"), 7)
capteur.generer(dribble, [4.50], os.path.join(DEMO, "capteur", "session-dribble.txt"), 7)
print("demo/ régénéré.")

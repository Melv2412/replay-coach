# Modèle de posture embarqué

- Fichier : `movenet-lightning.onnx` (9 413 268 octets)
- SHA-256 : `1ad4f8d6c2f776a9967db3993c9ca740bc350104f9d37c151dc183fc29a464ad`
- Modèle : MoveNet SinglePose Lightning, Google, licence Apache 2.0
- Conversion ONNX : dépôt Hugging Face `Xenova/movenet-singlepose-lightning`, fichier `onnx/model.onnx` (licence Apache 2.0)
- Entrée : `input`, int32 [1, 192, 192, 3] ; sortie : `output_0`, float [1, 1, 17, 3] (y, x, confiance)

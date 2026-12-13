package ci.esatic.projet2.ia;

import java.io.IOException;
import java.io.InputStream;
import java.nio.IntBuffer;
import java.util.EnumMap;
import java.util.Map;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import ci.esatic.projet2.core.modele.Point;

/**
 * Détection de posture avec MoveNet SinglePose Lightning (Google, licence Apache 2.0), exécuté
 * en local par ONNX Runtime. Aucune image ne quitte l'ordinateur.
 *
 * Entrée du modèle : image 192 × 192 RGB, entiers 0 à 255, format [1, 192, 192, 3].
 * Sortie : [1, 1, 17, 3], pour chaque articulation (y, x, confiance), y et x entre 0 et 1.
 * Durée : quelques dizaines de millisecondes par image sur un processeur ordinaire.
 */
public final class DetecteurMoveNet implements DetecteurPosture {

    /** Modèle embarqué dans le jar (voir NOTICE-MODELE.md). */
    public static final String RESSOURCE_MODELE = "/ia/movenet-lightning.onnx";
    static final int TAILLE = 192;

    private final OrtEnvironment environnement;
    private final OrtSession session;
    private final String nomEntree;

    private DetecteurMoveNet(byte[] modele) throws OrtException {
        environnement = OrtEnvironment.getEnvironment();
        try (OrtSession.SessionOptions options = new OrtSession.SessionOptions()) {
            session = environnement.createSession(modele, options);
        }
        nomEntree = session.getInputNames().iterator().next();
    }

    /**
     * Charge le modèle embarqué.
     *
     * @throws IllegalStateException si le modèle est absent ou illisible
     * @throws LinkageError          si la bibliothèque native d'ONNX Runtime ne peut pas être chargée sur ce système
     */
    public static DetecteurMoveNet charger() {
        try (InputStream in = DetecteurMoveNet.class.getResourceAsStream(RESSOURCE_MODELE)) {
            if (in == null) {
                throw new IllegalStateException("Modèle de posture introuvable : " + RESSOURCE_MODELE);
            }
            return new DetecteurMoveNet(in.readAllBytes());
        } catch (IOException | OrtException e) {
            throw new IllegalStateException("Impossible de charger le modèle de posture : " + e.getMessage(), e);
        }
    }

    @Override
    public Posture detecter(int[] argb, int largeur, int hauteur) {
        ImageCarree carre = new ImageCarree(largeur, hauteur);
        int[] entree = carre.versEntreeModele(argb, TAILLE);
        try (OnnxTensor tenseur = OnnxTensor.createTensor(environnement, IntBuffer.wrap(entree),
                new long[] {1, TAILLE, TAILLE, 3});
             OrtSession.Result resultat = session.run(Map.of(nomEntree, tenseur))) {
            float[][] sortie = ((float[][][][]) resultat.get(0).getValue())[0][0];
            Map<Articulation, Posture.PointCle> points = new EnumMap<>(Articulation.class);
            for (Articulation a : Articulation.values()) {
                float[] ligne = sortie[a.ordinal()];
                Point p = carre.versImage(ligne[1], ligne[0]);
                points.put(a, new Posture.PointCle(p, ligne[2]));
            }
            return new Posture(points);
        } catch (OrtException e) {
            throw new IllegalStateException("Échec de la détection de posture : " + e.getMessage(), e);
        }
    }

    @Override
    public void close() {
        try {
            session.close();
        } catch (OrtException e) {
            // fermeture en fin d'application : rien à faire de plus
        }
    }
}

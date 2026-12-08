package ci.esatic.projet2.core.modele;

/**
 * Lien entre une vidéo du module et une session enregistrée par le service IoT.
 * Les mesures restent dans le service ; ici on garde seulement l'identifiant de la session
 * et le décalage qui aligne l'horloge du capteur sur la vidéo.
 *
 * temps vidéo = temps capteur + decalageMs
 */
public record LienCapteur(long mediaId, long sessionId, long decalageMs) {

    public LienCapteur avecDecalage(long nouveauDecalage) {
        return new LienCapteur(mediaId, sessionId, nouveauDecalage);
    }
}

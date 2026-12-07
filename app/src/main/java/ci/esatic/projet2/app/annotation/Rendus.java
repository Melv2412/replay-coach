package ci.esatic.projet2.app.annotation;

import java.util.EnumMap;
import java.util.Map;

import ci.esatic.projet2.core.modele.TypeAnnotation;

/** Registre : pour chaque type d'annotation, la façon de la dessiner. */
public final class Rendus {

    private static final Map<TypeAnnotation, RenduAnnotation> REGISTRE = new EnumMap<>(TypeAnnotation.class);

    static {
        enregistrer(TypeAnnotation.COURBE, new RenduCourbe());
        enregistrer(TypeAnnotation.POINT, new RenduPoints());
    }

    private Rendus() {
    }

    public static void enregistrer(TypeAnnotation type, RenduAnnotation rendu) {
        REGISTRE.put(type, rendu);
    }

    public static RenduAnnotation pour(TypeAnnotation type) {
        RenduAnnotation r = REGISTRE.get(type);
        if (r == null) {
            throw new IllegalStateException("Aucun rendu enregistré pour le type " + type);
        }
        return r;
    }
}

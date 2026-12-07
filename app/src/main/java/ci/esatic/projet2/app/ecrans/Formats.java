package ci.esatic.projet2.app.ecrans;

import java.io.File;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import ci.esatic.projet2.core.modele.TypeMedia;

/** Petites fonctions d'affichage partagées par les écrans. */
final class Formats {

    private static final Set<String> IMAGES = Set.of("png", "jpg", "jpeg", "gif", "bmp");
    private static final Set<String> VIDEOS = Set.of("mp4", "m4v");
    private static final Set<String> SONS = Set.of("mp3", "wav", "m4a", "aac");
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH).withZone(ZoneId.systemDefault());

    private Formats() {
    }

    /** Type de média d'après l'extension, ou vide si le format n'est pas pris en charge. */
    static Optional<TypeMedia> typeDe(File f) {
        String nom = f.getName().toLowerCase(Locale.ROOT);
        String ext = nom.contains(".") ? nom.substring(nom.lastIndexOf('.') + 1) : "";
        if (IMAGES.contains(ext)) {
            return Optional.of(TypeMedia.IMAGE);
        }
        if (VIDEOS.contains(ext)) {
            return Optional.of(TypeMedia.VIDEO);
        }
        if (SONS.contains(ext)) {
            return Optional.of(TypeMedia.AUDIO);
        }
        return Optional.empty();
    }

    /** « à l'instant », « il y a 5 min », « il y a 3 h », « hier », sinon la date. */
    static String quand(Instant instant) {
        Duration d = Duration.between(instant, Instant.now());
        if (d.toMinutes() < 1) {
            return "à l'instant";
        }
        if (d.toMinutes() < 60) {
            return "il y a " + d.toMinutes() + " min";
        }
        if (d.toHours() < 24) {
            return "il y a " + d.toHours() + " h";
        }
        if (d.toDays() < 2) {
            return "hier";
        }
        return "le " + DATE.format(instant);
    }

    static String libelle(TypeMedia type) {
        return switch (type) {
            case IMAGE -> "IMAGE";
            case VIDEO -> "VIDÉO";
            case AUDIO -> "SON";
        };
    }
}

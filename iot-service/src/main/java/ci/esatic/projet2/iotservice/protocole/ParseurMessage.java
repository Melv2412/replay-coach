package ci.esatic.projet2.iotservice.protocole;

import java.util.Optional;

/**
 * Transforme une ligne texte reçue en UDP en {@link MessageCapteur}.
 * Une ligne invalide renvoie Optional.empty() : un paquet abîmé ne doit
 * jamais faire planter le service.
 */
public final class ParseurMessage {

    private ParseurMessage() {
    }

    public static Optional<MessageCapteur> parser(String ligne) {
        if (ligne == null) {
            return Optional.empty();
        }
        String[] c = ligne.trim().split(";");
        if (c.length == 0 || c[0].isEmpty()) {
            return Optional.empty();
        }
        try {
            return switch (c[0]) {
                case "M" -> c.length == 8
                        ? Optional.of(new MessageCapteur.Mesure(Long.parseLong(c[1]),
                                d(c[2]), d(c[3]), d(c[4]), d(c[5]), d(c[6]), d(c[7])))
                        : Optional.empty();
                case "B" -> c.length == 2
                        ? Optional.of(new MessageCapteur.Bouton(Long.parseLong(c[1])))
                        : Optional.empty();
                case "F" -> c.length == 2
                        ? Optional.of(new MessageCapteur.Flash(Long.parseLong(c[1])))
                        : Optional.empty();
                case "S" -> c.length == 3
                        ? Optional.of(new MessageCapteur.Etat(Integer.parseInt(c[1]), Integer.parseInt(c[2])))
                        : Optional.empty();
                default -> Optional.empty();
            };
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    /** Transforme un message en ligne texte (utilisé par le simulateur). */
    public static String formater(MessageCapteur m) {
        return switch (m) {
            case MessageCapteur.Mesure x -> String.format(java.util.Locale.ROOT,
                    "M;%d;%.3f;%.3f;%.3f;%.2f;%.2f;%.2f", x.tMs(), x.ax(), x.ay(), x.az(), x.gx(), x.gy(), x.gz());
            case MessageCapteur.Bouton x -> "B;" + x.tMs();
            case MessageCapteur.Flash x -> "F;" + x.tMs();
            case MessageCapteur.Etat x -> "S;" + x.rssiDbm() + ";" + x.batteriePourcent();
        };
    }

    private static double d(String s) {
        double v = Double.parseDouble(s);
        if (Double.isNaN(v) || Double.isInfinite(v)) {
            throw new NumberFormatException("valeur non finie : " + s);
        }
        return v;
    }
}

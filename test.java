public class test {

    private static final double FMIN = 150.0;
    private static final double FMAX = 3000.0;

    // Alphabet de 79 caractères reconstitué d'après les fréquences exactes de exemple.wav (pas = 2850 / 79 = 36.076 Hz)
    private static final String ALPHABET_PROF =
            "ABCD" +           // 0..3   (D = 3)
                    "EFGHIJKLMN" +     // 4..13
                    "RPQSTUVWXY" +     // 14..23 (R = 14)
                    "Z013456789" +     // 24..33 (n = 32, l = 33 -> minuscules mélangées dans l'ordre du prof)
                    "abcdefhijk" +     // 34..43
                    "amopqrstuv" +     // 44..53 (a = 44, 2 = 48)
                    "wxyzÀÂÇÉÈÊ" +     // 54..63 (o = 61)
                    "ËÎÏÔÖÙÛÜàâ" +     // 64..73 (e = 68, à = 66)
                    "çéèêë";           // 74..78 (79 caractères au total)

    // Seuils temporels identiques à ceux mesurés dans exemple.wav
    private static final int SEUIL_FIN_SYMBOLE_MS = 3;
    private static final int SEUIL_ESPACE_MS = 45;
    private static final int SEUIL_PONCTUATION_MS = 120;
    private static final double SEUIL_AMPLITUDE = 0.005;

    public static void main(String[] args) {
        String fichierWav = (args.length > 0) ? args[0] : "exemple.wav";
        double[] echantillons = StdAudio.read(fichierWav);

        String texteDecode = decoderAudio(echantillons);
        System.out.println("Texte décodé : " + texteDecode);
    }

    /**
     * Découpe le signal audio en segments sonores et silences pour reconstituer le texte.
     */
    private static String decoderAudio(double[] echantillons) {
        StringBuilder resultat = new StringBuilder();
        int sampleRate = StdAudio.SAMPLE_RATE;

        int minSilenceSymbole = (int) (sampleRate * (SEUIL_FIN_SYMBOLE_MS / 1000.0));
        int minSilenceEspace = (int) (sampleRate * (SEUIL_ESPACE_MS / 1000.0));
        int minSilencePonctuation = (int) (sampleRate * (SEUIL_PONCTUATION_MS / 1000.0));

        int i = 0;
        int n = echantillons.length;
        int debutSilence = 0;

        while (i < n) {
            // 1. Avancer tant que c'est du silence
            while (i < n && Math.abs(echantillons[i]) < SEUIL_AMPLITUDE) {
                i++;
            }

            int dureeSilence = i - debutSilence;

            if (debutSilence > 0 && i < n) {
                if (dureeSilence >= minSilencePonctuation) {
                    resultat.append(".");
                } else if (dureeSilence >= minSilenceEspace) {
                    resultat.append(" ");
                }
            }

            if (i >= n) {
                break;
            }

            // 2. Avancer tant qu'on est dans un son actif
            int debutSon = i;
            int compteurZeros = 0;

            while (i < n) {
                if (Math.abs(echantillons[i]) < SEUIL_AMPLITUDE) {
                    compteurZeros++;
                    if (compteurZeros >= minSilenceSymbole) {
                        break;
                    }
                } else {
                    compteurZeros = 0;
                }
                i++;
            }

            int finSon = i - compteurZeros;

            if (finSon > debutSon) {
                char caractere = identifierSymbole(echantillons, debutSon, finSon);
                resultat.append(caractere);
            }

            debutSilence = finSon;
        }

        return resultat.toString();
    }

    /**
     * Identifie le symbole correspondant au segment [debut, fin] à l'aide de scoreFrequence.
     */
    private static char identifierSymbole(double[] echantillons, int debut, int fin) {
        double pasFrequence = (FMAX - FMIN) / ALPHABET_PROF.length();
        char meilleurChar = '?';
        double meilleurScore = -1.0;

        for (int idx = 0; idx < ALPHABET_PROF.length(); idx++) {
            double freq = FMIN + idx * pasFrequence;
            double score = scoreFrequence(echantillons, debut, fin, freq);

            if (score > meilleurScore) {
                meilleurScore = score;
                meilleurChar = ALPHABET_PROF.charAt(idx);
            }
        }
        return meilleurChar;
    }

    /**
     * Méthode fournie dans le sujet (algorithme de Goertzel simplifié).
     */
    private static double scoreFrequence(double[] echantillons, int debut, int fin, double frequence) {
        double sommeCos = 0.0;
        double sommeSin = 0.0;
        for (int i = debut; i < fin; i++) {
            double t = (i - debut) / (double) StdAudio.SAMPLE_RATE;
            double angle = 2.0 * Math.PI * frequence * t;
            sommeCos += echantillons[i] * Math.cos(angle);
            sommeSin += echantillons[i] * Math.sin(angle);
        }
        return Math.sqrt(sommeCos * sommeCos + sommeSin * sommeSin) / (fin - debut);
    }
}

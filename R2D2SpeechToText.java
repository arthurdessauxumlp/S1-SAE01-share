public class R2D2SpeechToText {

    private static final double FMIN = 150.0;
    private static final double FMAX = 3000.0;
    private static final String ALPHABET = "AÀBCÇDEÉÈFGHIJKLMNOPQRSTUVWXYZaàâbcçdeéèêëfghiîïjklmnoôöpqrstuvwxyz0123456789.;?";
    private static final double FREQUENCY_STEP = (FMAX - FMIN) / ALPHABET.length();

    // Seuil d'amplitude pour distinguer un son d'un silence
    private static final double SEUIL_SILENCE = 0.02;

    public static void main(String[] args) {
        String fichierWav = (args.length > 0) ? args[0] : "exemple.wav";

        System.out.println("Analyse du fichier : " + fichierWav);
        double[] signal = StdAudio.read(fichierWav);

        String texteDecode = decoderSignal(signal);
        System.out.println("\nTexte décodé :");
        System.out.println(texteDecode);
    }

    /**
     * Segmente le signal audio en notes et silences pour reconstituer le texte
     */
    private static String decoderSignal(double[] signal) {
        StringBuilder resultat = new StringBuilder();
        int sampleRate = StdAudio.SAMPLE_RATE;

        // Taille minimale d'un son valide (~15 ms) pour filtrer le bruit parasite
        int minEchantillonsSon = (int) (0.015 * sampleRate);
        // Taille minimale d'un silence représentant un espace (~25 ms, au-delà de la pause inter-lettres de 5ms)
        int seuilEspace = (int) (0.025 * sampleRate);
        // Taille minimale d'un silence représentant une ponctuation (~110 ms)
        int seuilPonctuation = (int) (0.110 * sampleRate);

        int i = 0;
        while (i < signal.length) {
            // 1. Mesurer la durée du silence courant
            int debutSilence = i;
            while (i < signal.length && estSilencieux(signal, i, 50)) {
                i += 50;
            }
            int dureeSilence = i - debutSilence;

            // Interprétation des silences longs (si on a déjà lu au moins une lettre)
            if (resultat.length() > 0) {
                if (dureeSilence >= seuilPonctuation) {
                    resultat.append(". ");
                } else if (dureeSilence >= seuilEspace) {
                    resultat.append(" ");
                }
            }

            if (i >= signal.length) break;

            // 2. Mesurer l'intervalle d'un son actif
            int debutSon = i;
            while (i < signal.length && !estSilencieux(signal, i, 50)) {
                i += 50;
            }
            int finSon = Math.min(i, signal.length);

            // 3. Si le bloc sonore est assez long, identifier la fréquence dominante
            if (finSon - debutSon >= minEchantillonsSon) {
                // On rogne 10% au début et à la fin pour analyser le cœur de la sinusoïde
                int marge = (finSon - debutSon) / 10;
                char lettre = identifierCaractere(signal, debutSon + marge, finSon - marge);
                resultat.append(lettre);
            }
        }

        return resultat.toString().trim();
    }

    /**
     * Vérifie si une petite fenêtre autour de l'indice est sous le seuil d'amplitude
     */
    private static boolean estSilencieux(double[] signal, int index, int fenetre) {
        double maxAmp = 0.0;
        int fin = Math.min(index + fenetre, signal.length);
        for (int k = index; k < fin; k++) {
            double abs = Math.abs(signal[k]);
            if (abs > maxAmp) {
                maxAmp = abs;
            }
        }
        return maxAmp < SEUIL_SILENCE;
    }

    /**
     * Teste toutes les fréquences de l'alphabet sur l'intervalle et retourne le caractère au score maximal
     */
    private static char identifierCaractere(double[] echantillons, int debut, int fin) {
        double meilleurScore = -1.0;
        char meilleurCaractere = '?';

        for (int idx = 0; idx < ALPHABET.length(); idx++) {
            double freqCandidate = FMIN + idx * FREQUENCY_STEP;
            double score = scoreFrequence(echantillons, debut, fin, freqCandidate);

            if (score > meilleurScore) {
                meilleurScore = score;
                meilleurCaractere = ALPHABET.charAt(idx);
            }
        }
        return meilleurCaractere;
    }

    /**
     * Méthode fournie dans le sujet (algorithme de Goertzel simplifié)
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
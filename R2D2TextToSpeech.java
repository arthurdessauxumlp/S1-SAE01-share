import java.awt.Color;
import java.awt.Font;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Scanner;

public class R2D2TextToSpeech {

    private static final double FMIN = 150.0;
    private static final double FMAX = 3000.0;
    private static final String ALPHABET = "AÀBCÇDEÉÈFGHIJKLMNOPQRSTUVWXYZaàâbcçdeéèêëfghiîïjklmnoôöpqrstuvwxyz0123456789.;?";
    private static final double FREQUENCY_STEP = (FMAX - FMIN) / ALPHABET.length();
    private static final String VOYELLES = "AÀEÉÈIOUYaàâeéèiîïoôuùy";
    private static final String PONCTUATION = ",;:.?!";

    private static final int DUREE_VOYELLE_MS = 100;
    private static final int DUREE_CONSONNE_CHIFFRE_MS = 50;
    private static final int PAUSE_ENTRE_LETTRES_MS = 5;
    private static final int DUREE_ESPACE_MS = 50;
    private static final int DUREE_PONCTUATION_MS = 150;
    private static final int DUREE_SILENCE_FINAL_MS = 200;

    public static void main(String[] args) {
        String texte = "";
        String fichierSortie = "r2d2_output.wav";
        boolean modeAnimation = true;

        // Gestion simple des arguments en ligne de commande :
        // Usage : java R2D2TextToSpeech [fichier_entree.txt] [fichier_sortie.wav]
        try {
            if (args.length >= 1) {
                texte = Files.readString(Paths.get(args[0]));
            } else {
                System.out.println("Entrez le texte à faire prononcer par R2D2 (Ctrl+D ou Entrée puis fin) :");
                Scanner scanner = new Scanner(System.in);
                if (scanner.hasNextLine()) {
                    texte = scanner.nextLine();
                }
                scanner.close();
            }
            if (args.length >= 2) {
                fichierSortie = args[1];
            }
        } catch (IOException e) {
            System.err.println("Erreur de lecture du fichier : " + e.getMessage());
            return;
        }

        if (texte.isEmpty()) {
            System.out.println("Aucun texte fourni.");
            return;
        }

        // Génération et sauvegarde de la bande son complète
        double[] audioComplet = sonDuTexte(texte);
        StdAudio.save(fichierSortie, audioComplet);
        System.out.println("Fichier audio enregistré sous : " + fichierSortie);

        // Lecture avec ou sans animation graphique
        if (modeAnimation) {
            jouerAvecAnimation(texte);
        } else {
            StdAudio.play(audioComplet);
        }
    }

    /**
     * Traduit la chaîne fournie en entrée en un tableau d'échantillons représentant le signal audio
     */
    private static double[] sonDuTexte(String texte) {
        int totalMs = dureeDuTexteMs(texte);
        int totalEchantillons = (int) (totalMs * StdAudio.SAMPLE_RATE / 1000.0);
        double[] signalComplet = new double[totalEchantillons];

        int curseur = 0;
        for (int i = 0; i < texte.length(); i++) {
            char c = texte.charAt(i);
            double[] sonSymbole = sonDuSymbole(c);

            // Copie du son du symbole dans le tableau global
            for (int j = 0; j < sonSymbole.length && curseur < signalComplet.length; j++) {
                signalComplet[curseur++] = sonSymbole[j];
            }

            // Ajout de la micro-pause entre les lettres (qui vaut 0.0 par défaut dans le tableau)
            int echantillonsPause = (int) (PAUSE_ENTRE_LETTRES_MS * StdAudio.SAMPLE_RATE / 1000.0);
            curseur += echantillonsPause;
        }
        return signalComplet;
    }

    /**
     * Génère le signal audio associé à un symbole 'prononçable' (ou un silence)
     */
    private static double[] sonDuSymbole(char symbole) {
        int dureeMs = dureeSymboleMs(symbole);
        double freq = frequence(symbole);

        if (freq == 0.0) {
            // Silence (espace, ponctuation non prononcée ou caractère inconnu)
            int nbEchantillons = (int) (dureeMs * StdAudio.SAMPLE_RATE / 1000.0);
            return new double[nbEchantillons];
        } else {
            return sinus(freq, dureeMs);
        }
    }

    /**
     * Calcule la durée audio du symbole en paramètre
     */
    private static int dureeSymboleMs(char symbole) {
        if (symbole == ' ') {
            return DUREE_ESPACE_MS;
        }
        if (PONCTUATION.indexOf(symbole) != -1 && ALPHABET.indexOf(symbole) == -1) {
            return DUREE_PONCTUATION_MS;
        }
        if (VOYELLES.indexOf(symbole) != -1) {
            return DUREE_VOYELLE_MS;
        }
        if (ALPHABET.indexOf(symbole) != -1) {
            return DUREE_CONSONNE_CHIFFRE_MS;
        }
        return DUREE_ESPACE_MS; // Par défaut pour les caractères spéciaux ignorés
    }

    /**
     * Calcule la durée audio totale du texte en paramètre
     */
    private static int dureeDuTexteMs(String texte) {
        int dureeTotale = 0;
        for (int i = 0; i < texte.length(); i++) {
            dureeTotale += dureeSymboleMs(texte.charAt(i));
            dureeTotale += PAUSE_ENTRE_LETTRES_MS;
        }
        dureeTotale += DUREE_SILENCE_FINAL_MS;
        return dureeTotale;
    }

    /**
     * Calcule la fréquence de la sinusoïde associée au symbole en paramètre.
     */
    private static double frequence(char symbole) {
        int index = ALPHABET.indexOf(symbole);
        if (index == -1) {
            return 0.0;
        }
        return FMIN + index * FREQUENCY_STEP;
    }

    /**
     * Génère un signal sinusoïdal pur lissé par une fenêtre de Hanning (évite les clics)
     */
    private static double[] sinus(double frequence, int dureeMs) {
        int nbEchantillons = (int) (dureeMs * StdAudio.SAMPLE_RATE / 1000.0);
        double[] echantillons = new double[nbEchantillons];
        double amplitudeMax = 0.8; // Légère marge pour éviter la saturation

        for (int i = 0; i < nbEchantillons; i++) {
            double t = (double) i / StdAudio.SAMPLE_RATE;
            // Fenêtre de Hanning : adoucit l'attaque et la fin du son
            double hanning = 0.5 * (1.0 - Math.cos(2.0 * Math.PI * i / (nbEchantillons - 1)));
            echantillons[i] = amplitudeMax * hanning * Math.sin(2.0 * Math.PI * frequence * t);
        }
        return echantillons;
    }

    // =========================================================================
    // MÉTHODES POUR L'ANIMATION DE R2D2 (StdDraw)
    // =========================================================================

    private static void jouerAvecAnimation(String texte) {
        StdDraw.setCanvasSize(800, 500);
        StdDraw.setXscale(0, 100);
        StdDraw.setYscale(0, 100);
        StdDraw.enableDoubleBuffering();

        StringBuilder textePrononce = new StringBuilder();
        double[] silencePause = new double[(int) (PAUSE_ENTRE_LETTRES_MS * StdAudio.SAMPLE_RATE / 1000.0)];

        for (int i = 0; i < texte.length(); i++) {
            char c = texte.charAt(i);
            textePrononce.append(c);
            double freq = frequence(c);

            // Mise à jour visuelle avant de jouer la note
            dessinerR2D2(textePrononce.toString(), c, freq);

            // Lecture synchrone du symbole
            StdAudio.play(sonDuSymbole(c));
            StdAudio.play(silencePause);
        }

        // État final au repos
        dessinerR2D2(textePrononce.toString(), ' ', 0.0);
    }

    private static void dessinerR2D2(String texteActuel, char symboleActuel, double freq) {
        StdDraw.clear(new Color(15, 20, 35)); // Fond sombre spatial

        // 1. Dôme de R2D2
        StdDraw.setPenColor(new Color(220, 225, 235));
        StdDraw.filledCircle(50, 52, 22);
        StdDraw.setPenColor(new Color(15, 20, 35));
        StdDraw.filledRectangle(50, 40, 25, 12); // Coupe la base du demi-cercle

        // Bandes bleues caractéristiques
        StdDraw.setPenColor(new Color(30, 100, 200));
        StdDraw.filledRectangle(50, 55, 21.5, 2.5);
        StdDraw.filledRectangle(50, 68, 12, 2);

        // Oeil principal (caméra)
        StdDraw.setPenColor(Color.DARK_GRAY);
        StdDraw.filledCircle(50, 62, 4.5);
        StdDraw.setPenColor(Color.BLACK);
        StdDraw.filledCircle(50, 62, 2.5);

        // Voyant lumineux (Holo-projecteur) qui réagit à la fréquence
        if (freq > 0) {
            // La couleur varie du bleu au rouge selon la hauteur de la note
            float ratio = (float) ((freq - FMIN) / (FMAX - FMIN));
            StdDraw.setPenColor(new Color(Math.min(1.0f, ratio), 0.3f, Math.max(0.0f, 1.0f - ratio)));
        } else {
            StdDraw.setPenColor(new Color(100, 20, 20)); // Éteint/veille pendant les silences
        }
        StdDraw.filledCircle(58, 55, 2.2);

        // 2. Visualiseur de fréquence (barre d'onde)
        if (freq > 0) {
            double hauteurBarre = 5 + ((freq - FMIN) / (FMAX - FMIN)) * 20;
            StdDraw.setPenColor(new Color(0, 220, 255));
            StdDraw.filledRectangle(50, 35, hauteurBarre, 1.5);
        }

        // 3. Affichage du texte en cours de lecture
        StdDraw.setPenColor(Color.WHITE);
        StdDraw.setFont(new Font("Monospaced", Font.BOLD, 18));
        // Affiche les 45 derniers caractères pour éviter de déborder de l'écran
        String affichage = texteActuel.length() > 45
                ? "..." + texteActuel.substring(texteActuel.length() - 42)
                : texteActuel;
        StdDraw.text(50, 20, affichage);

        // Indication de la fréquence courante
        StdDraw.setPenColor(Color.LIGHT_GRAY);
        StdDraw.setFont(new Font("SansSerif", Font.PLAIN, 14));
        String infoFreq = (freq > 0) ? String.format("Symbole : '%c' | Fréquence : %.0f Hz", symboleActuel, freq) : "Silence";
        StdDraw.text(50, 12, infoFreq);

        StdDraw.show();
    }
}
# 🤖 SAÉ 1.01 — Synthèse & Décodage de la Langue R2D2

[![GitHub Pages](https://img.shields.io/badge/Rapport_Interactif-GitHub_Pages-2563eb?style=for-the-badge&logo=github)](https://TON-PSEUDO.github.io/TON-DEPOT/)
![Java](https://img.shields.io/badge/Java-17%2B-orange?style=for-the-badge&logo=openjdk)
![BUT Info](https://img.shields.io/badge/BUT_Informatique-Semestre_1-10b981?style=for-the-badge)

Implémentation en Java d'un système complet de **synthèse vocale (Text-To-Speech)** et de **reconnaissance audio (Speech-To-Text)** dans la langue de R2D2, réalisé dans le cadre de la **SAÉ 1.01 (Initiation au développement)** en BUT Informatique.

👉 **[Consulter le rapport technique et le simulateur interactif en ligne](https://TON-PSEUDO.github.io/TON-DEPOT/)**

---

## 📋 Fonctionnalités du projet

* **Synthèse vocale (`R2D2ttsZulu.java`) :**
  * Conversion d'une chaîne de caractères (entrée standard ou fichier texte `-f`) en un signal audio sinusoïdal discret échantillonné à **44 100 Hz** (16 bits).
  * Gestion des rythmes de parole : voyelles (`100 ms`), consonnes et chiffres (`50 ms`), pauses inter-lettres (`5 ms`), espaces (`50 ms`), ponctuation (`150 ms`) et silence final (`200 ms`).
  * Exportation au format `.wav` (`-o`) et lecture audio directe via `StdAudio`.
* **Décodage audio (`R2D2speechToText.java`) :**
  * Segmentation temporelle automatique du signal `.wav` par seuillage d'amplitude pour isoler chaque symbole et mesurer la durée des silences.
  * Identification de la fréquence dominante de chaque segment par projection trigonométrique (algorithme de Goertzel simplifié).
* **Documentation & Laboratoire interactif (`index.html`) :**
  * Page web autonome déployée sur **GitHub Pages** détaillant l'architecture du projet, l'investigation spectrale menée sur le fichier mystère `exemple.wav` et un comparateur d'alphabets interactif.

---

## 🚀 Compilation et exécution

### Prérequis
* **JDK 17** ou supérieur
* Les bibliothèques standard de Princeton (`StdAudio.java`, `StdIn.java`, `In.java`, `StdDraw.java`) présentes dans le classpath ou le dossier source.

### 1. Générer un fichier audio (TTS)
```bash
javac R2D2ttsZulu.java
java R2D2ttsZulu -o sortie.wav

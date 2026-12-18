# ColaNet Android

Version Android de ColaNet (même numéro de version que la version bureau),
écrite en Python/Kivy : scan du réseau local, carte en bulles, score de
sécurité, présence des appareils, alerte nouvel appareil, test de débit,
thèmes « Noir Blanc ».

## Obtenir l'APK

L'APK est construit automatiquement par GitHub Actions
(`.github/workflows/android.yml`) :

- à chaque release (tag `V*`), l'APK est **attaché à la release** ;
- à chaque modification du dossier `android/`, il est disponible en
  artefact dans l'onglet **Actions**.

Télécharge le fichier `.apk` sur ton téléphone et installe-le (Android
demandera d'autoriser l'installation depuis ton navigateur/fichiers, car
l'app n'est pas sur le Play Store).

## Construire soi-même

```bash
pip install buildozer
cd android
buildozer android debug
```

Usage défensif uniquement : tes propres équipements, ou avec autorisation.

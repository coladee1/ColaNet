# ColaNet iOS 0.0.3

Version iPhone/iPad (SwiftUI) de ColaNet : interface noir pur, Accueil ping
temps réel + grille Fonctions, Statistiques jauge/ping/historique, Appareils
liste + carte bulles reliées, Réglages thèmes Noir Blanc 8 couleurs, logo
canette en haut à gauche, icône canette et bannière fondue noir sans version.

Fonctions : ping, test de vitesse, IP publique, analyse du réseau local,
vérifier un site, historique.

Limites iOS (Apple) : impossible de limiter/bloquer une autre application,
pas de débit par application, Bluetooth et scan Wi-Fi des voisins limités.

## Construire l'IPA

Workflow GitHub Actions « IPA iOS » (macOS) : produit l'artefact
`ColaNet-IPA` contenant `ColaNet-0.0.3.ipa` **non signée**.

## Installer sur iPhone

- **AltStore / Sideloadly** (gratuit, sans compte développeur payant) :
  installer l'IPA avec ton identifiant Apple ; l'app expire après 7 jours
  et doit être réinstallée/rafraîchie.
- **TestFlight / App Store** : nécessite un compte développeur Apple
  (99 $/an), signature et envoi depuis Xcode ou App Store Connect.

Non testé sur iPhone réel pour la 0.0.3 : premier build à valider.

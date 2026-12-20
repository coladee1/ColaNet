![ColaNet](colanet-banner.png)

<div align="center">

# 🥤 ColaNet

### Ton réseau, en un coup d'œil.

**Qui est connecté ? Qui consomme ton Internet ? Quels ports sont ouverts ? Ton poste est-il protégé ?**

ColaNet répond à tout ça, simplement, sans ligne de commande et sans jargon — sur **PC, Android et iPhone**.

[![Version](https://img.shields.io/badge/version-1.2.0-ff2d3f?style=for-the-badge)](https://github.com/coladee1/ColaNet/releases/tag/V1.2.0)
[![PC](https://img.shields.io/badge/PC-Windows%20%7C%20Linux-111114?style=for-the-badge&logo=windows)](https://github.com/coladee1/ColaNet/releases/tag/V1.2.0)
[![Android](https://img.shields.io/badge/Android-APK%201.2.0-111114?style=for-the-badge&logo=android)](https://github.com/coladee1/ColaNet/releases/tag/V1.2.0)
[![iPhone](https://img.shields.io/badge/iPhone-IPA%200.0.2%20exp%C3%A9rimental-111114?style=for-the-badge&logo=apple)](#-iphone--ipa-002-expérimental)
[![Gratuit](https://img.shields.io/badge/Gratuit-sans%20compte-22c55e?style=for-the-badge)](https://github.com/coladee1/ColaNet)

[⬇️ **Télécharger la V1.2.0**](https://github.com/coladee1/ColaNet/releases/tag/V1.2.0) ·
[🖥️ PC](#-pc--120) · [📱 Android](#-android--120) · [🍎 iPhone](#-iphone--ipa-002-expérimental) ·
[⚖️ Comparer](#-pc-android-iphone--qui-fait-quoi) · [🔒 Sécurité](#-sécurité-et-bon-usage) · [❓ FAQ](#-questions-fréquentes)

</div>

---

## ✨ Pourquoi ColaNet ?

La plupart des outils réseau sont faits pour les professionnels : compliqués, en anglais, pleins de termes obscurs. ColaNet fait l'inverse :

- 👀 **Tout se voit** : appareils, débit, risques et état du poste, en cartes lisibles et en français
- 🚦 **Un vrai Limiteur** façon NetLimiter : voir, limiter et bloquer les applications sur PC
- 📱 **Le même esprit partout** : interface noir pur, logo canette, thèmes Noir Blanc en 8 couleurs
- 🛡️ **Défensif avant tout** : audit de **ton** réseau, aucune interception du trafic des autres
- 🆓 **Gratuit, sans compte, sans publicité**, et économe en ressources

Conçu par **cola**, codé avec **Coca** 🥤

---

## ⚖️ PC, Android, iPhone : qui fait quoi ?

| | 🖥️ PC | 📱 Android | 🍎 iPhone |
|---|---|---|---|
| **Version** | **1.2.0** | **1.2.0** | **0.0.2** 🚧 expérimental |
| **Système** | Windows / Linux | Android | iOS 16+ (iPhone / iPad) |
| **Installation** | `ColaNet.exe` ou Python | `ColaNetMobile.apk` directe | IPA à signer |
| **Audit du réseau** | ✅ Complet | ✅ Appareils + carte bulles | ✅ Analyse locale |
| **Limiteur** | ✅ Limiter / bloquer (admin) | 👀 Débit + données par app | ❌ Interdit par iOS |
| **Capture** | ✅ Sans admin (repli direct) | ✅ Intégrée, export `.pcap` | ❌ |
| **Bureau VNC** | ✅ Chiffré VeNCrypt | ❌ | ❌ |
| **Internet** | ✅ Débit, IP publique | ✅ Page Internet complète | ✅ Ping, vitesse, IP publique |
| **Rapports** | ✅ PDF magazine, CSV, JSON | ✅ Partage | 👀 Historique |
| **Thèmes** | ✅ 14 thèmes | ✅ Noir Blanc × 8 | ✅ Noir Blanc × 8 |

> Les limites sont celles des systèmes, pas des choix : Android et iOS interdisent de limiter une autre application, et iOS ne donne pas le débit par application. ColaNet le dit clairement dans l'app.

---

## 🖥️ PC — 1.2.0

### 🚦 Limiteur façon NetLimiter
- Onglets **Tableau de bord / Applications / Règles / Statistiques / Historique / Paramètres**
- 4 cartes en direct : **Téléchargement, Envoi, Total, Applications** en Mb/s, avec mini-courbes
- **Graphique du trafic** en zones remplies, de 1 minute à 7 jours
- Tableau des applications : limite, consommation, état **ACTIF / LIMITÉ / BLOQUÉ**
- Curseurs téléchargement/envoi, boutons rapides, **priorité, période et quota**
- Profils **Jeu / Travail / Tout bloquer sauf…**, alerte gros envoi, historique par jour
- **Tout enlever en 1 clic** ; limite QoS Windows et blocage pare-feu en administrateur, règles retirables proprement

### 🔍 Audit et inventaire
- Découverte des appareils : **IP, MAC, fabricant, ports ouverts**, renommage, appareils connus
- **Score de sécurité** détaillé avec raisons, risques et CVE **à titre informatif** (liens NVD)
- **Surveillance** : alerte nouvel appareil, historique de présence, analyse programmée
- 🫧 **Carte du réseau en bulles** en direct + carte de l'IP publique
- **Façade publique** : ce qui est visible depuis Internet sur ta connexion

### 🛡️ Sécurité du poste, Bluetooth, Wi-Fi
- Note de sécurité sur 100 : pare-feu, antivirus, RDP, SMBv1, UAC, BitLocker, démarrage sécurisé, comptes admin, UPnP…
- **Bluetooth** : appareils autour, classification et note de sécurité, aucune connexion établie
- **Wi-Fi alentour** : réseaux, canaux, sécurité, détection de « jumeau » suspect

### 🖥️ Bureau VNC, capture, terminal
- Client VNC intégré chiffré **VeNCrypt** (testé sur Raspberry Pi RealVNC), plein écran, presse-papiers, favoris sans mot de passe enregistré
- **Capture sans demander l'administrateur** : repli automatique en connexions en direct
- Terminal intégré, **Wake-on-LAN**, test de débit

### 🎨 Interface et rapports
- **Liquid Glass** façon Apple, affichage de près, animations fluides à ressort
- **14 thèmes** dont la série Noir Blanc en 8 couleurs, logo canette réseau, bannière fondue
- **PDF magazine** aux couleurs du thème, pour l'audit comme pour le Limiteur
- Export **CSV / JSON / PDF**, démarrage rapide et faible consommation

---

## 📱 Android — 1.2.0

Application **native**, interface **noir pur**, **logo canette en haut à gauche**, navigation **Accueil / Stats / Appareils / Réglages**. Quand tu changes de thème, **toute l'app change de couleur**, immédiatement.

### 🏠 Accueil
- **Ping en temps réel** : valeur énorme, courbe lisse, Min / Moy. / Max, fréquence Wi-Fi
- Grille **Fonctions** : Limiteur, Capture, Sécurité, Bluetooth, Internet, Appareils, avec badges d'état
- Carte « Aucune menace détectée » + analyse en 1 touche, avec **progression et message de fin**

### 📊 Stats
- **Jauge de débit actuel**, téléchargement / envoi et moyennes
- **Ping 24 h** en courbe, **consommation 7 jours** en barres Lun → Dim avec total
- Temps en ligne, appareils actifs et pic

### 🫧 Appareils
- **Carte du réseau** : les appareils reliés ensemble en bulles, toucher une bulle = sa fiche
- Liste connus / inconnus, renommage, analyse du réseau avec indication claire quand c'est terminé

### 🌐 Page Internet
Qui consomme ton Internet · **test de vitesse complet** (descendant, montant, ping, gigue, note) · ping en direct · qualité Wi-Fi et meilleur canal · IP publique et fournisseur · domaines les plus visités · alerte coupure Internet · historique de débit · appareils inconnus · vérifier un site · partage de connexion surveillé.

### 🚦 Limiteur mobile et 🎯 Capture intégrée
- Débit en direct, graphique, données par application
- **Capture intégrée sans PCAPdroid** : VPN local, domaines et connexions en direct, export `.pcap`

> Limite honnête : Android interdit de limiter/bloquer une autre application. Pas de VNC ni de terminal système sur mobile.

---

## 🍎 iPhone — IPA 0.0.2 (expérimental)

> 🚧 **En adaptation.** L'IPA est construite et vérifiée — icône canette incluse — mais ColaNet n'est **pas sur l'App Store** et pas encore testé en conditions réelles sur un iPhone signé. Elle doit être **signée avant installation**.

Application **SwiftUI native**, même interface **noir pur** que sur Android, **icône canette** sur l'écran d'accueil, **bannière fondue en haut sans numéro de version**, navigation **Accueil / Stats / Appareils / Réglages**.

### Ce qu'il y a dedans
- 🏠 **Accueil** : ping en temps réel avec courbe, grille Fonctions, état du réseau
- 📊 **Stats** : jauge de débit, ping, IP publique, historique
- 🫧 **Appareils** : analyse du réseau local, liste et carte des appareils reliés ensemble, vérifier un site
- ⚙️ **Réglages** : thèmes Noir Blanc en 8 couleurs, toute l'app change de couleur
- 🌐 **Test de vitesse** descendant/montant, **IP publique**, **historique** persistant

### Compatibilité et limites
- **iOS 16 ou plus récent**, iPhone et iPad, aucun compte ColaNet nécessaire
- ❌ **Limiter ou bloquer une autre application** : interdit par iOS
- ❌ **Débit détaillé par application** : iOS ne le fournit pas
- ⚠️ Bluetooth et scan Wi-Fi des voisins très limités par le système

### Installation (signature obligatoire)
L'IPA n'est **pas signée** : iOS refuse de l'installer telle quelle (« intégrité non vérifiée »).

1. Télécharge l'artefact **`ColaNet-IPA`** (`ColaNet-0.0.2.ipa`) depuis **Actions → IPA iOS**.
2. Signe et installe avec **Sideloadly** ou **AltStore** depuis un PC/Mac, avec ton identifiant Apple : gratuit, mais l'app **expire après 7 jours**.
3. Ou, avec un **compte développeur Apple (99 $/an)**, via **TestFlight** : installation propre, sans expiration.
4. Fais ensuite confiance au développeur dans **Réglages → Général → VPN et gestion de l'appareil**, et active le **Mode développeur** si iOS le demande.

> Un certificat importé dans une app type ESign/Scarlet ne marche que s'il est **valide et non révoqué** et si son profil couvre ton iPhone.

---

## ⬇️ Installation

### 🖥️ PC — Windows
1. Télécharge **`ColaNet.exe`** depuis la [release V1.2.0](https://github.com/coladee1/ColaNet/releases/tag/V1.2.0).
2. Lance-le. Pour limiter/bloquer dans le Limiteur, lance-le en **administrateur**.

### 🐍 PC — depuis le code
```bash
pip install customtkinter
python colanet_clean.py
```

### 📱 Android
1. Télécharge **`ColaNetMobile.apk`** depuis la [release V1.2.0](https://github.com/coladee1/ColaNet/releases/tag/V1.2.0).
2. Si une ancienne version est installée, désinstalle-la d'abord, puis installe la nouvelle.
3. Autorise l'accès à l'usage pour voir les données par application dans le Limiteur.

### 🍎 iPhone
Voir la section [iPhone — IPA 0.0.2](#-iphone--ipa-002-expérimental) : téléchargement depuis Actions, signature Sideloadly/AltStore (7 jours) ou TestFlight.

### 🔄 Mise à jour automatique (PC)
ColaNet vérifie la dernière release GitHub et télécharge le nouveau `colanet_clean.py` tout seul. Rien à faire.

---

## ❓ Questions fréquentes

**Pourquoi la capture PC ne demande pas l'administrateur ?**
Sans droits, ColaNet bascule en « connexions en direct ». La vraie capture de paquets sous Windows demande l'administrateur ou un pilote.

**Pourquoi je ne peux pas limiter une app sur téléphone ?**
Android et iOS l'interdisent à toute application. Sur mobile, ColaNet mesure et informe ; sur PC, il limite et bloque vraiment.

**L'IPA iPhone dit « intégrité non vérifiée », c'est cassé ?**
Non : elle n'est pas signée. Signe-la avec Sideloadly/AltStore ou un certificat valide, comme expliqué plus haut.

**ColaNet envoie-t-il mes données quelque part ?**
Non. Tout reste sur ton appareil : historique, favoris et réglages sont locaux. Les seuls appels réseau sont ceux que tu déclenches (IP publique, test de débit, vérification d'un site).

---

## 🔒 Sécurité et bon usage

ColaNet est un outil **défensif** : analyse uniquement **tes propres équipements** ou ceux pour lesquels tu as une **autorisation écrite**.

- Aucune interception du trafic des autres, aucune exploitation
- Les CVE sont **informatives**, avec liens vers la NVD
- Les mots de passe par défaut ne sont testés que sur **IP privées**, avec confirmation
- Les identifiants VNC ne sont **jamais enregistrés**, la connexion est chiffrée (VeNCrypt)
- Les règles du Limiteur sont nommées `ColaNet-*` et **retirables proprement**

## 📄 Licence

Projet personnel de **cola**, partagé gratuitement. Utilise-le sur ton réseau, partage-le, et dis-nous ce qui cloche : un retour avec une capture d'écran vaut mille descriptions.

---

<div align="center">

🥤 **ColaNet — Ton réseau, en un coup d'œil.**

PC 1.2.0 · Android 1.2.0 · iPhone 0.0.2 expérimental

Merci de tester, et bon audit !

</div>

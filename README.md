![ColaNet](colanet-banner.png)

<div align="center">

# 🥤 ColaNet

### Ton réseau, en un coup d'œil.

**Qui est connecté ? Qui consomme ton Internet ? Quels ports sont ouverts ? Ton poste est-il protégé ? Un site web est-il bien sécurisé ?**

ColaNet répond à tout ça, simplement, sans ligne de commande et sans jargon — sur **PC, Android et iPhone**.

[![Version](https://img.shields.io/badge/version-1.6.0-ff2d3f?style=for-the-badge)](https://github.com/coladee1/ColaNet/releases/tag/V1.6.0)
[![PC](https://img.shields.io/badge/PC-1.6.0%20Windows%20%7C%20Linux-111114?style=for-the-badge&logo=windows)](https://github.com/coladee1/ColaNet/releases/tag/V1.6.0)
[![Android](https://img.shields.io/badge/Android-APK%201.6.0-111114?style=for-the-badge&logo=android)](https://github.com/coladee1/ColaNet/releases/tag/V1.6.0)
[![iPhone](https://img.shields.io/badge/iPhone-IPA%200.0.3%20exp%C3%A9rimental-111114?style=for-the-badge&logo=apple)](#-iphone--ipa-003-expérimental)
[![Gratuit](https://img.shields.io/badge/Gratuit-sans%20compte-22c55e?style=for-the-badge)](https://github.com/coladee1/ColaNet)

[⬇️ **Télécharger la V1.6.0**](https://github.com/coladee1/ColaNet/releases/tag/V1.6.0) ·
[🖥️ PC](#-pc--150) · [📱 Android](#-android--160) · [🍎 iPhone](#-iphone--ipa-003-expérimental) ·
[⚖️ Comparer](#-pc-android-iphone--qui-fait-quoi) · [🔒 Sécurité](#-sécurité-et-bon-usage) · [❓ FAQ](#-questions-fréquentes)

</div>

---

## ✨ Pourquoi ColaNet ?

La plupart des outils réseau sont faits pour les professionnels : compliqués, en anglais, pleins de termes obscurs. ColaNet fait l'inverse :

- 👀 **Tout se voit** : appareils, débit, risques et état du poste, en cartes lisibles et en français
- 🚦 **Un vrai Limiteur** façon NetLimiter : voir, limiter et bloquer les applications sur PC
- 🌐 **Un scanner de site web** façon terminal : ports, SSL, DNS, en-têtes de sécurité et score expliqué
- 📱 **Le même esprit partout** : interface noir pur, logo canette, thèmes Noir Blanc en 8 couleurs
- 🛡️ **Défensif avant tout** : audit de **ton** réseau, aucune interception du trafic des autres
- 🆓 **Gratuit, sans compte, sans publicité**, et économe en ressources

Conçu par **cola**, codé avec **Coca** 🥤

---

## ⚖️ PC, Android, iPhone : qui fait quoi ?

| | 🖥️ PC | 📱 Android | 🍎 iPhone |
|---|---|---|---|
| **Version** | **1.6.0** | **1.6.0** | **0.0.3** 🚧 expérimental |
| **Système** | Windows / Linux | Android | iOS 16+ (iPhone / iPad) |
| **Installation** | `ColaNet.exe` ou Python | `ColaNetMobile.apk` directe | IPA à signer |
| **Audit du réseau** | ✅ Complet | ✅ Appareils + carte bulles | ✅ Analyse locale |
| **Scanner de site web** | ✅ Terminal, score /100, PDF magazine | 👀 Vérifier un site | 👀 Vérifier un site |
| **UABEA Unity** | ✅ Éditeur Unity intégré | ✅ UABEA + Scene 3D | ❌ |
| **MetadataStringEditor** | ✅ Strings global-metadata | ✅ Strings global-metadata | ❌ |
| **Décompilateur APK** | ✅ Façon APK Easy Tool | ✅ Natif + export zip | ❌ |
| **Limiteur** | ✅ Limiter / bloquer (admin) | 👀 Débit + données par app | ❌ Interdit par iOS |
| **Capture** | ✅ Sans admin (repli direct) | ✅ Intégrée, export `.pcap` | ❌ |
| **Bureau VNC** | ✅ Chiffré VeNCrypt | ❌ | ❌ |
| **Internet** | ✅ Débit, IP publique | ✅ Page Internet complète | ✅ Ping, vitesse, IP publique |
| **Rapports** | ✅ PDF magazine, CSV, JSON | ✅ Partage | 👀 Historique |
| **Thèmes** | ✅ 14 thèmes | ✅ Noir Blanc × 8 | ✅ Noir Blanc × 8 |

> Les limites sont celles des systèmes, pas des choix : Android et iOS interdisent de limiter une autre application, et iOS ne donne pas le débit par application. ColaNet le dit clairement dans l'app.

---

## 🖥️ PC — 1.6.0

### 🧩 Nouveau : ton script .cs en DLL
- **Importer mon script.cs** dans UABEA, aperçu **Inspector façon Unity** (Header, Tooltip, Range, enums, champs cachés)
- **Références de scène détectées automatiquement** : Rigidbody, main, Controller… avec chemin complet
- Bouton **🧩 Mettre en DLL** : Mono = injection dans `Assembly-CSharp.dll` avec backup ; **IL2CPP Quest = vraie DLL mod LemonLoader/MelonLoader** compilée automatiquement (Cpp2IL + Il2CppInterop + Roslyn), zip `Mods/` prêt, fichier du jeu inchangé
- **EasyInputs/EasyHand intégrés** quand le jeu ne les a pas : trigger Quest lu via Unity XR
- **Notification Windows + son** quand la DLL est prête ou en erreur, diagnostic copiable

### 🔤 Nouveau : MetadataStringEditor
- Édite les strings de `global-metadata.dat` : recherche avec propositions, Edit Form, export TXT/CSV, Ctrl+Z/Y
- **Couleur Unity**, gras/italique/souligné/barré, taille par barre volume, caractères spéciaux Unity/TextMeshPro
- Détection des caractères supportés depuis le `data.unity3d` du jeu (vert/rouge)

### 📦 Nouveau : Décompilateur APK
- Façon **APK Easy Tool** : Decompile / Compile / Sign / Zipalign, infos APK, log copiable
- Après signature, **seule l'APK signée finale** reste, au nom normal

### 🛠️ Nouveaux onglets TOOLS
- **🖥 Bureau distant RDP** : détection 3389, test NLA/TLS, connexion `mstsc`, favoris sans mot de passe
- **📍 Localiser** : recherche IP/MAC/nom, Ping, Wake-on-LAN, ouvrir RDP/VNC
- **🧹 Nettoyage PC** : analyse puis suppression confirmée au total exact, documents/photos jamais touchés


### 🎮 Nouveau : Scene 3D temps réel façon Unity
- **Scene Viewer** dans UABEA : mini-onglet et **plein écran**, Hierarchy / Scene / Inspector / Project comme Unity
- **Vrais modèles 3D** du level actif, **shading Unity**, ombres douces, modèles en **gris neutre**
- **Rendu GPU** pleine qualité (natif WGL / moderngl, repli CPU), chargement progressif, cadrage automatique de la scène
- Navigation **ZQSD**, orbite, pan, zoom, clic objet synchronisé Hierarchy/Inspector
- **Gizmo W / E / R** déplacer, pivoter, agrandir, à la taille de l'objet, **Ctrl+Z / Ctrl+Y**
- Barre d'outils Unity : View / Move / Rotate / Scale / Rect / Transform, Center|Pivot, Global|Local

### 🧊 UABEA encore plus complet
- **Recherche globale** tous levels : nom, script, type, PathID et valeurs des champs
- **Import / export OBJ**, **export/import JSON en lot**, **sons** à écouter et exporter
- **Galerie textures** : vignettes, export PNG, remplacer une Texture2D par un PNG
- **Copier un composant**, **couleurs des matériaux**, **code des scripts**, **TextMeshPro**
- **Symétrie** miroir X/Y/Z et **étiquettes** des objets dans la Scene
- **Ctrl+S remplace l'original** (`data.unity3d`) avec **backup horodaté** obligatoire et écriture atomique
- **Crash copiable** : fenêtre avec bouton « Copier le crash » pour envoyer le rapport

### 🛠️ Corrections
- **Scanner réseau Dashboard réparé** : les cartes virtuelles/VPN ne bloquent plus l'analyse
- Scene noire, objets qui disparaissaient de près et objets manquants en changeant de jeu corrigés
- Audit complet du code : 18 pages vérifiées, bugs de rendu et de création d'objet corrigés

### 🧊 UABEA Unity intégré

- **Éditeur Unity recréé dans ColaNet**, sans outil externe : ouvre `data.unity3d`, les **levels** (`level0`, `level1`…), `sharedassets` et `resources`
- **Workspace Explorer, Hierarchy, Inspector, Previewer** façon UABEANext, panneaux **redimensionnables**, menus **File / View / Tools** avec raccourcis
- **Scripts visibles et modifiables** : vrais noms de champs (assemblies `Managed` ou métadonnées IL2CPP), **Edit Data** JSON coloré, ajouter/retirer un script, ajouter **ton propre script .cs**
- **Créer et supprimer des objets comme Unity** : Cube, Sphere, Capsule, Cylinder, Plane, Quad, Empty, Light, Camera, Text — touche **Suppr**, **Ctrl+Z** pour annuler
- **Modèle 3D réel** de l'objet cliqué dans le Previewer : orbite à la souris, zoom molette, gris neutre
- **Textures/sprites** en aperçu + export **PNG**, **sons** exportables, recherche dans tous les levels, comparaison de levels, **backup automatique**
- Chargement **lazy** des gros `data.unity3d` : seul le premier level charge, les autres à la demande, aucun chargement automatique au démarrage
- **Ctrl+S** remplace l'original après confirmation, avec backup horodaté

### ✨ Smooth, fenêtres multiples et palette Ctrl+K

- **Palette de commandes Ctrl+K**, actions rapides sur le Dashboard, **Copier résumé** en 1 clic, notifications toast
- Réglage **Animations Éco / Équilibré / Ultra smooth**, compteurs et anneau de risques animés, démarrage anti-freeze (pages construites au clic)
- **Fenêtres multiples façon Windows** : chaque page en vraie fenêtre séparée, sans doublon, barre des tâches ColaNet

### 🌐 Scanner de site web
- Interface **terminal** aux couleurs du **thème actif** : gros bouton circulaire **LANCER LE SCAN**, grille des ports, journal du terminal, historique des scans
- Statut clair : **En ligne**, **Partiel** (le DNS ou l'hôte répond, mais pas de site web — normal pour une box ou un équipement) ou **Hors ligne**
- **12 ports courants** testés en parallèle : FTP, SSH, SMTP, DNS, HTTP, POP3, IMAP, HTTPS, IMAPS, POP3S, HTTP/HTTPS alternatifs
- **Certificat SSL/TLS** : émetteur, sujet, expiration et jours restants, version TLS, validité
- **DNS complet** : A, AAAA, MX, TXT et NS, plus redirections, serveur et technologies probables
- **En-têtes de sécurité** vérifiés : HSTS, CSP, X-Content-Type-Options, X-Frame-Options, Referrer-Policy, Permissions-Policy
- **Score sur 100 expliqué** point par point (DNS, hôte, site, SSL, en-têtes, ports), temps de réponse HTTP, TCP ou DNS jamais vide
- Progression visible, bouton **Arrêter**, message clair **« Scan terminé »**, historique des 20 derniers scans
- **PDF magazine 4 pages** aux couleurs du thème (couverture, score, ports, SSL, DNS, conseils) + export **JSON**
- Sites **publics ou à toi / autorisés uniquement**, confirmation pour une adresse locale ou privée

### 🛠️ Corrections incluses
- Statut **Partiel** au lieu de « Hors ligne » quand le DNS ou un port répond sans site web, score recalculé et cohérent
- Journal du terminal plus coupé, texte du gros bouton rentré dans l'anneau, icônes de statut lisibles partout
- Optimisation PC incluse : démarrage plus rapide, faible consommation au repos, interface non bloquée pendant les scans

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
- **PDF magazine** aux couleurs du thème, pour l'audit, le Limiteur et le Scanner de site web
- Export **CSV / JSON / PDF**, démarrage rapide et faible consommation

---

## 📱 Android — 1.6.0

Application **native**, interface **noir pur**, **logo canette en haut à gauche**, navigation **Accueil / Stats / Appareils / Réglages**. Quand tu changes de thème, **toute l'app change de couleur**, immédiatement.

### 🧊 Nouveau : UABEA et Scene 3D sur mobile
- **UABEA Unity aussi sur Android** : Fonctions → 🧊 **UABEA Unity**, ouvre ton `data.unity3d` directement depuis le téléphone
- **Hierarchy / Assets / Scene 3D / Inspector / Previewer / Outils**, comme sur PC
- **🎮 Scene 3D temps réel** : vrais modèles en **gris neutre**, orbite, zoom pincé, toucher un objet pour l'éditer, **plein écran paysage**
- **Recherche globale**, **import/export OBJ**, **JSON en lot**, **sons** à écouter et exporter
- **Galerie textures** : export PNG et remplacement par PNG, **copier un composant**, **couleurs des matériaux**, **code des scripts**, **symétrie**, **étiquettes**, **TextMeshPro**
- Sauvegarde en **copie** via le sélecteur Android : l'original n'est pas écrasé sur téléphone

### 🔤 Nouveau : MetadataStringEditor sur mobile
- Édite les strings de `global-metadata.dat` depuis le téléphone : recherche, Edit Form, export TXT/CSV
- Couleur Unity, gras, taille par barre volume, caractères spéciaux, détection police depuis `data.unity3d`

### 📦 Nouveau : Décompilateur APK sur mobile
- Décompile un APK depuis le téléphone : manifest décodé, DEX analysés, export du décompilé en **zip**, compile + **signature v2 native**, seule l'APK signée finale au nom normal
- `data.unity3d` extrait **binaire exact** (taille + SHA-256 vérifiés)
- **UABEA mobile corrigé** : Hierarchy rapide, plus de lecture à l'infini sur les gros `data.unity3d`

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
1. Télécharge **`ColaNet.exe`** depuis la [release V1.6.0](https://github.com/coladee1/ColaNet/releases/tag/V1.6.0).
2. Lance-le. Pour limiter/bloquer dans le Limiteur, lance-le en **administrateur**.

### 🐍 PC — depuis le code
```bash
pip install customtkinter
python colanet_clean.py
```

### 📱 Android
1. Télécharge l'**APK Android 1.6.0** depuis la [release V1.6.0](https://github.com/coladee1/ColaNet/releases/tag/V1.6.0).
2. Installe-la par-dessus l'ancienne version, ou désinstalle l'ancienne d'abord si Android le demande.
3. Autorise l'accès à l'usage pour voir les données par application dans le Limiteur.

### 🍎 iPhone
Voir la section [iPhone — IPA 0.0.2](#-iphone--ipa-003-expérimental) : téléchargement depuis Actions, signature Sideloadly/AltStore (7 jours) ou TestFlight.

### 🔄 Mise à jour automatique (PC)
ColaNet vérifie la dernière release GitHub et télécharge le nouveau `colanet_clean.py` tout seul. Rien à faire.

---

## ❓ Questions fréquentes

**Le Scanner dit « Partiel », c'est grave ?**
Non, pas forcément : le DNS ou l'équipement répond, mais aucun site web ne répond en HTTP/HTTPS. C'est normal pour une box, un serveur DNS ou un équipement réseau. Le score est expliqué ligne par ligne dans le rapport.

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

PC 1.6.0 · Android 1.6.0 · iPhone 0.0.3 expérimental

Merci de tester, et bon audit !

</div>

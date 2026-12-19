![ColaNet](colanet-banner.png)

# 🥤 ColaNet

**ColaNet** est un outil gratuit d'audit réseau domestique, pensé pour que n'importe qui puisse voir ce qui se passe sur son propre réseau Wi-Fi/local — sans ligne de commande à apprendre, sans jargon de pentester.

> **Version 1.2.0 — Limiteur façon NetLimiter, bannière et logo canette réseau, PDF magazine, optimisée.** Conçu et codé avec **Coca** (assistant IA), à la demande et sous la direction de son créateur, **cola**.

## ✨ À quoi ça sert

- 🔍 **Scanner son réseau** : découvre les appareils connectés (IP, MAC, fabricant via OUI), et les ports ouverts/fermés/filtrés sur chacun. Renomme tes appareils avec tes propres noms, marque-les comme « connus » pour ne plus être alerté à leur sujet.
- ⚠️ **Comprendre les risques** : associe les services détectés à des informations CVE connues (identifiant, gravité, description) — à titre **informatif uniquement**, aucune instruction d'exploitation. Score de sécurité du réseau avec les raisons détaillées, et liens directs vers la fiche NVD officielle de chaque CVE détectée.
- 🔔 **Surveillance en direct** : alerte (bannière + notification Windows) quand un nouvel appareil apparaît sur le réseau, historique de présence de chaque appareil, analyse automatique programmée chaque jour.
- 🫧 **Visualiser** : une carte du réseau local en bulles de verre, en direct (qui est où, couleur selon le risque, clic = fiche de l'appareil, export SVG), et une vraie carte du monde (géolocalisation de l'IP publique).
- 🌐 **Vérifier sa façade publique** : ce qui est visible depuis Internet sur sa propre connexion, comparé aux ports ouverts sur le poste.
- 🛡️ **Sécurité du poste** : pare-feu, antivirus, Bureau à distance (RDP), SMBv1, compte Invité, dossiers partagés, UAC, mises à jour Windows, BitLocker, démarrage sécurisé, comptes administrateurs, UPnP de la box — avec une note sur 100 et des conseils. Test des mots de passe par défaut sur ses propres équipements (avec confirmation avant).
- ᛒ **Bluetooth** : scan des appareils autour du poste (casques, téléphones, manettes, montres…), classification de sécurité de chaque appareil et test de sécurité noté sur 100. Aucune connexion établie.
- 🖥️ **Bureau VNC intégré** : client VNC complet en pur Python — connexion chiffrée VeNCrypt (identifiant + mot de passe de session, comme sur un Raspberry Pi RealVNC), plein écran, presse-papiers synchronisé, favoris avec capture d'écran, image compressée (ZRLE/Hextile) pour rester fluide.
- 📶 **Scanner le Wi-Fi alentour** : réseaux visibles, MAC/BSSID, sécurité, canal — avec prise en charge native de Windows, Linux et macOS. Détection d'un éventuel « jumeau » suspect (même SSID annoncé avec des sécurités différentes).
- ⌨️ **Terminal intégré** : un vrai shell directement dans l'application, avec un vrai pseudo-terminal (ssh, sudo et les mots de passe interactifs fonctionnent). Sur Windows, trois shells au choix dans une liste déroulante : cmd.exe, PowerShell, ou Linux (WSL) si installé ; sur Linux/macOS, le shell par défaut du système. Les couleurs ANSI de la sortie (celles de `ls --color`, `grep --color`, de l'invite colorée d'un shell distant via ssh, etc.) sont affichées telles quelles au lieu d'être filtrées. `telnet` est un client intégré nativement à ColaNet (`telnet <hôte> [port]`), sans aucune installation requise — fonctionne aussi tel quel dans l'exécutable autonome. `nmap`, lui, reste le VRAI binaire officiel de nmap.org (jamais une réimplémentation maison) : sur Windows, s'il n'est pas déjà installé sur le poste, ColaNet.exe embarque l'installeur officiel (récupéré automatiquement par `build_exe_windows.bat` au moment de construire l'exécutable) et l'installe silencieusement tout seul au premier `nmap ...` tapé dans le terminal — une fenêtre d'autorisation Windows (UAC) s'ouvre pour ça, normal pour tout ce qui installe un driver (Npcap, inclus). Une fois installé, toutes les options de la vraie commande `nmap` (`-sV`, `-sC`, `-p`, etc.) fonctionnent exactement comme avec un nmap installé « à la main ».
- 🦈 **Capture** façon Wireshark : en administrateur, capture complète des paquets (liste en direct, détail par couche Ethernet/ARP/IPv4/TCP/UDP/ICMP, dump hexadécimal) ; **sans administrateur, aucune demande de permission** — l'onglet bascule tout seul en mode « connexions en direct » (TCP/UDP, source, destination, état, programme).
- 📄 **Rapport PDF** complet et soigné, **aux couleurs du thème actif** : page de garde avec score de sécurité en anneau, sommaire, résumé, carte réseau en bulles, fiches des appareils, ports et services, vulnérabilités, recommandations priorisées.
- 🎨 **Interface « Liquid Glass »** façon Apple : grande fenêtre « de près », panneaux de verre, halos animés, transitions fluides à ressort, **14 thèmes** (dont la série Noir Blanc en 8 couleurs et un thème personnalisé), mode néon (halos = trafic), écran de démarrage animé, raccourcis clavier (Ctrl+1…9, Ctrl+R), badges dans le Dashboard. Économe en ressources : les animations se mettent en pause quand la fenêtre est réduite.
- 🌍 **IP publique robuste** : plusieurs méthodes de résolution (services web, demande directe à la box en UPnP, demande DNS spéciale), nouvel essai automatique, diagnostic affiché si tout échoue.
- 🚦 **Limiteur (NetLimiter)** : débit en direct avec graphique rempli aux couleurs du thème, grandes cartes descendant/montant/total, liste des applications connectées avec adresses expliquées (Discord, Cloudflare, local, ton PC…), panneau Aperçu détaillé (chemin, produit, version, société, signature), **limiter le débit** d'une application (règles QoS Windows), **bloquer** une application (pare-feu), recherche, curseur et boutons rapides de limite, quota, horaires, profils Jeu/Travail, alerte gros envoi, historique par jour, top applications, et **export PDF magazine** des résultats. Limiter/Bloquer demandent de lancer ColaNet en administrateur.
- 🧰 **Outils réseau** : test de débit, Wake-on-LAN, historique et suivi dans le temps (chaque scan comparé au précédent : nouveaux/disparus appareils, nouveaux/fermés ports).
- 🔄 **Mise à jour automatique** : vérifie au démarrage (et à la demande, dans Réglages) si une version plus récente est publiée sur GitHub, et propose de l'installer en un clic (puis de redémarrer).

## 🧭 Philosophie

ColaNet est un outil **défensif**, pas offensif :
- Aucune instruction d'exploitation n'est générée, nulle part. Pas d'interception du trafic des autres appareils.
- Aucune donnée n'est envoyée à l'extérieur : tout reste en local, les exports (CSV/JSON/PDF) ne partent que si l'utilisateur les partage lui-même. Seule exception : la vérification de mise à jour, qui télécharge le fichier source depuis GitHub (aucune donnée personnelle n'est envoyée, juste une lecture), et le test de débit, uniquement au clic.
- À utiliser uniquement sur ses propres équipements, ou avec une autorisation écrite pour tout autre réseau.

## 🚀 Utilisation

Télécharge `ColaNet.exe` depuis la [dernière release](https://github.com/coladee1/ColaNet/releases/latest), ou lance la version Python :

```
pip install customtkinter
python colanet_clean.py
```

Un script de construction d'exécutable Windows (`build_exe_windows.bat`, avec `colanet.ico` pour le logo) est fourni séparément pour celles et ceux qui veulent construire leur propre `.exe` autonome.


## 📱 Version mobile Android

ColaNet existe aussi sur téléphone Android ! Télécharge **ColaNetMobile.apk** depuis la [dernière release](https://github.com/coladee1/ColaNet/releases/latest), ouvre-la sur ton téléphone et autorise l'installation.

Nouvelle interface **Style 1 Liquid Glass premium** avec bannière logo. Au programme : analyse du réseau, **Limiteur mobile** (débit en direct, graphique, données par application), carte en bulles de verre, score de sécurité, Bluetooth avec note de sécurité, surveillance avec notification nouvel appareil, historique de présence, rapport partageable, thèmes Noir Blanc, IP publique, Wi-Fi et Wake-on-LAN.

## 📌 Statut

Version actuelle : **1.2.0** sur PC et Android. Chaque fonctionnalité, correction de bug et ligne de code a été écrite avec Coca, en échangeant directement avec cola.

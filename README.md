# ColaNet

**ColaNet** est un outil gratuit d'audit réseau domestique, pensé pour que n'importe qui puisse voir ce qui se passe sur son propre réseau Wi-Fi/local — sans ligne de commande à apprendre, sans jargon de pentester.

> Entièrement conçu, codé et maintenu par **Claude** (l'IA d'Anthropic), à la demande et sous la direction de son créateur humain.

## À quoi ça sert

- **Scanner son réseau** : découvre les appareils connectés (IP, MAC, fabricant via OUI), et les ports ouverts/fermés/filtrés sur chacun.
- **Comprendre les risques** : associe les services détectés à des informations CVE connues (identifiant, gravité, description) — à titre **informatif uniquement**, aucune instruction d'exploitation.
- **Visualiser** : une carte du réseau local (qui est où) et une vraie carte du monde (géolocalisation de l'IP publique).
- **Scanner le Wi-Fi alentour** : réseaux visibles, MAC/BSSID, sécurité, canal — avec prise en charge native de Windows, Linux et macOS.
- **Vérifier sa façade publique** : ce qui est visible depuis Internet sur sa propre connexion.
- **Terminal intégré** : un vrai shell directement dans l'application, avec un vrai pseudo-terminal (ssh, sudo et les mots de passe interactifs fonctionnent). Sur Windows, trois shells au choix dans une liste déroulante : cmd.exe, PowerShell, ou Linux (WSL) si installé ; sur Linux/macOS, le shell par défaut du système. Les couleurs ANSI de la sortie (celles de `ls --color`, `grep --color`, de l'invite colorée d'un shell distant via ssh, etc.) sont affichées telles quelles au lieu d'être filtrées. `telnet` est un client intégré nativement à ColaNet (`telnet <hôte> [port]`), sans aucune installation requise — fonctionne aussi tel quel dans l'exécutable autonome. `nmap`, lui, reste le VRAI binaire officiel de nmap.org (jamais une réimplémentation maison) : sur Windows, s'il n'est pas déjà installé sur le poste, ColaNet.exe embarque l'installeur officiel (récupéré automatiquement par `build_exe_windows.bat` au moment de construire l'exécutable) et l'installe silencieusement tout seul au premier `nmap ...` tapé dans le terminal — une fenêtre d'autorisation Windows (UAC) s'ouvre pour ça, normal pour tout ce qui installe un driver (Npcap, inclus). Une fois installé, toutes les options de la vraie commande `nmap` (`-sV`, `-sC`, `-p`, etc.) fonctionnent exactement comme avec un nmap installé "à la main".
- **Capture de paquets** façon Wireshark : liste des paquets en direct, détail par couche (Ethernet/ARP/IPv4/TCP/UDP/ICMP) et dump hexadécimal — nécessite les droits root/Administrateur, comme Wireshark lui-même.
- **Exporter un rapport PDF** complet et soigné (logo, résumé, détail des ports, appareils, vulnérabilités), généré en un clic.
- **Interface « Liquid Glass »** : tableau de bord en cartes arrondies, sidebar défilante, fond en dégradé, transition glissée entre les pages et lueur animée sur l'onglet sélectionné ; chiffres des cartes de stats qui s'incrémentent en douceur, bandes de répartition des risques qui se dessinent progressivement, indicateur animé pendant les opérations longues (scan, façade, export PDF). Chaque onglet défile à la molette dès que son contenu dépasse la hauteur de la fenêtre (petite fenêtre, zoom texte élevé, beaucoup de résultats).
- **Historique et suivi dans le temps** : chaque scan est comparé au précédent sur le même réseau (nouveaux/disparus appareils, nouveaux/fermés ports), avec une bannière d'alerte si quelque chose a changé ; un onglet Historique trace l'évolution (appareils / ports ouverts) sur un graphique.
- **Appareils de confiance** : marque un appareil comme « connu » pour ne plus être alerté à son sujet ; un appareil non reconnu est signalé.
- **Scan automatique programmé** : relance l'analyse toutes les X heures tant que l'application reste ouverte.
- **Wi-Fi** : en plus de la sécurité annoncée (WEP/ouvert signalés), détection d'un éventuel « jumeau » suspect (même SSID annoncé avec des sécurités différentes).
- **Score de santé réseau** et liens directs vers la fiche NVD officielle de chaque CVE détectée.
- **Export de la carte réseau** en image vectorielle (SVG).
- **Thème Clair** disponible en plus du thème sombre par défaut (Réglages > Apparence).
- **Mise à jour automatique** : vérifie au démarrage (et à la demande, dans Réglages) si une version plus récente est publiée sur GitHub, et propose de l'installer en un clic (puis de redémarrer).

## Philosophie

ColaNet est un outil **défensif**, pas offensif :
- Aucune instruction d'exploitation n'est générée, nulle part.
- Aucune donnée n'est envoyée à l'extérieur : tout reste en local, les exports (CSV/JSON/PDF) ne partent que si l'utilisateur les partage lui-même. Seule exception : la vérification de mise à jour, qui télécharge le fichier source depuis GitHub (aucune donnée personnelle n'est envoyée, juste une lecture).
- À utiliser uniquement sur ses propres équipements, ou avec une autorisation écrite pour tout autre réseau.

## Utilisation

```
pip install customtkinter
python colanet_clean.py
```

Un script de construction d'exécutable Windows (`build_exe_windows.bat`) est fourni séparément pour celles et ceux qui veulent un `.exe` autonome.

## Statut

Projet en développement actif. Chaque fonctionnalité, correction de bug et ligne de code a été écrite par Claude (Anthropic), en échangeant directement avec l'utilisateur. Version actuelle : voir `VERSION` en tête de `colanet_clean.py`.

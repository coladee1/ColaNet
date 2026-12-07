# ColaNet

**ColaNet** est un outil gratuit d'audit réseau domestique, pensé pour que n'importe qui puisse voir ce qui se passe sur son propre réseau Wi-Fi/local — sans ligne de commande à apprendre, sans jargon de pentester.

> Entièrement conçu, codé et maintenu par **Claude** (l'IA d'Anthropic), à la demande et sous la direction de son créateur humain.

## À quoi ça sert

- **Scanner son réseau** : découvre les appareils connectés (IP, MAC, fabricant via OUI), et les ports ouverts/fermés/filtrés sur chacun.
- **Comprendre les risques** : associe les services détectés à des informations CVE connues (identifiant, gravité, description) — à titre **informatif uniquement**, aucune instruction d'exploitation.
- **Visualiser** : une carte du réseau local (qui est où) et une vraie carte du monde (géolocalisation de l'IP publique).
- **Scanner le Wi-Fi alentour** : réseaux visibles, MAC/BSSID, sécurité, canal — avec prise en charge native de Windows, Linux et macOS.
- **Vérifier sa façade publique** : ce qui est visible depuis Internet sur sa propre connexion.
- **Terminal intégré** : un vrai shell (cmd.exe ou, sur Windows, un shell Linux via WSL) directement dans l'application, avec un vrai pseudo-terminal (ssh, sudo et les mots de passe interactifs fonctionnent). `nmap` s'installe automatiquement à la demande s'il est absent.
- **Capture de paquets** façon Wireshark : liste des paquets en direct, détail par couche (Ethernet/ARP/IPv4/TCP/UDP/ICMP) et dump hexadécimal — nécessite les droits root/Administrateur, comme Wireshark lui-même.
- **Exporter un rapport PDF** complet et soigné (logo, résumé, détail des ports, appareils, vulnérabilités), généré en un clic.
- **Interface animée** : chiffres des cartes de stats qui s'incrémentent en douceur, bandes de répartition des risques qui se dessinent progressivement, indicateur animé pendant les opérations longues (scan, façade, export PDF), petit flash sur le bouton de navigation sélectionné.
- **Historique et suivi dans le temps** : chaque scan est comparé au précédent sur le même réseau (nouveaux/disparus appareils, nouveaux/fermés ports), avec une bannière d'alerte si quelque chose a changé ; un onglet Historique trace l'évolution (appareils / ports ouverts) sur un graphique.
- **Appareils de confiance** : marque un appareil comme « connu » pour ne plus être alerté à son sujet ; un appareil non reconnu est signalé.
- **Scan automatique programmé** : relance l'analyse toutes les X heures tant que l'application reste ouverte.
- **Wi-Fi** : en plus de la sécurité annoncée (WEP/ouvert signalés), détection d'un éventuel « jumeau » suspect (même SSID annoncé avec des sécurités différentes).
- **Score de santé réseau** et liens directs vers la fiche NVD officielle de chaque CVE détectée.
- **Export de la carte réseau** en image vectorielle (SVG).
- **Thème clair** disponible en plus du thème sombre (Réglages > Apparence).
- **Client VNC intégré** : se connecte à un serveur VNC (le tien, ou un autre avec une autorisation) pour voir et piloter son écran à distance — client RFB codé à la main, rien à installer. Compatible à la fois avec l'authentification par mot de passe classique et avec l'authentification sécurisée « RSA-AES » utilisée par défaut par les serveurs RealVNC récents (chiffrement de bout en bout AES-256, implémenté entièrement à la main, vérifié face à des vecteurs de test officiels). Un double-clic sur un port VNC détecté lors d'un scan pré-remplit directement l'hôte et le port.
- **Onglet RealVNC Viewer** : repli pratique si le client intégré ne reconnaît pas la variante de chiffrement d'un serveur — lance en un clic le vrai logiciel RealVNC Viewer (séparé, de RealVNC Ltd) sur l'hôte:port saisi ; propose directement la page de téléchargement officielle s'il n'est pas installé.

## Philosophie

ColaNet est un outil **défensif**, pas offensif :
- Aucune instruction d'exploitation n'est générée, nulle part.
- Aucune donnée n'est envoyée à l'extérieur : tout reste en local, les exports (CSV/JSON/PDF) ne partent que si l'utilisateur les partage lui-même.
- À utiliser uniquement sur ses propres équipements, ou avec une autorisation écrite pour tout autre réseau.

## Utilisation

```
python colanet_clean.py
```

Un script de construction d'exécutable Windows (`build_exe_windows.bat`) est fourni séparément pour celles et ceux qui veulent un `.exe` autonome.

## Statut

Projet en développement actif. Chaque fonctionnalité, correction de bug et ligne de code a été écrite par Claude (Anthropic), en échangeant directement avec l'utilisateur. Version actuelle : voir `VERSION` en tête de `colanet_clean.py`.

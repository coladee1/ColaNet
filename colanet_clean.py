#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
ColaNet — Inventaire réseau, scan de ports, audit, CVE (information uniquement),
examen MAC, contrôle de façade publique.

Usage défensif : n'analysez QUE vos propres équipements ou pour lesquels vous
disposez d'une autorisation écrite.

Cette version :
  • 1.1.0 : nouveau logo canette réseau (même logo
    que l'application mobile), icône de fenêtre et exe.
  • 1.1.0 : palier Limiteur façon NetLimiter complet
    (graphique, Aperçu détaillé, export PDF) et version
    téléphone Android assortie.
  • 1.0.11 : Limiteur — bouton Exporter en PDF :
    débit, graphique et liste des applications avec
    leurs limites, aux couleurs du thème.
  • 1.0.10 : optimisation — graphique du Limiteur
    allégé, mesures espacées hors page, noms de serveurs
    en cache, PowerShell regroupé en un seul appel.
  • 1.0.9 : Limiteur — correctif du clic sur une
    application dans l'Aperçu (erreur ValueError).
  • 1.0.8 : Limiteur — Aperçu détaillé comme NetLimiter :
    chemin du programme, propriétés (produit, version,
    société, signature), règles Entrant/Sortant.
  • 1.0.7 : Limiteur présenté comme NetLimiter : liste
    des applications à gauche, panneau Aperçu avec les
    règles à droite, recherche d'application.
  • 1.0.6 : Limiteur — vrai correctif de la liste vide :
    l'attente des noms de serveurs ne bloque plus jamais
    l'affichage des applications.
  • 1.0.5 : Limiteur — les applications réapparaissent :
    les noms des serveurs se résolvent en parallèle avec
    un délai maximum, au lieu de bloquer la liste.
  • 1.0.4 : Limiteur — les adresses distantes sont
    expliquées : nom du service (Discord, Cloudflare…),
    réseau local ou Internet, nom d'hôte résolu.
  • 1.0.3 : Limiteur — graphique réparé sous Windows
    (compteurs netstat mal lus) et rendu façon NetLimiter :
    zones remplies, grille, légende et valeurs en direct.
  • 1.0.2 : onglet Limiteur présenté comme NetLimiter —
    grandes cartes de débit, graphique en grille, tableau
    des applications avec limites visibles.
  • 1.0.1 : nouvel onglet « Limiteur » façon NetLimiter —
    débit en direct avec courbe, applications connectées,
    limite de débit par application et blocage par le
    pare-feu Windows (admin requis pour limiter/bloquer).
  • 1.0.1 : IP publique — toutes les méthodes (sites, box UPnP,
    DNS) partent en même temps et la première réponse gagne :
    fini l'attente en série quand un site est bloqué. Clic sur
    le bandeau = diagnostic complet de chaque méthode.
  • Animations de navigation entre pages, de sélection des onglets et de survol des cartes.
  • Affichage « de près » : fenêtre centrée et maximisée au démarrage, contenu
    pleine fenêtre (sans cadre flottant), textes et zones cliquables agrandis,
    fenêtres secondaires centrées sur la fenêtre principale.
  • 1.0.0 : première version stable 🎉 Liquid Glass, 14 thèmes,
    Bureau VNC, Bluetooth, Sécurité, PDF aux couleurs du
    thème, capture sans administrateur, surveillance.
  • 0.20.3 : IP publique — 2 méthodes de secours (demande à
    ta box via UPnP, demande DNS) et diagnostic au clic sur
    le bandeau.
  • 0.20.2 : Bluetooth — bouton « Tester la sécurité » :
    adresse aléatoire, saisie, réseau, doublons, noms
    génériques, avec note par appareil.
  • 0.20.1 : Bluetooth — colonne Sécurité (type d'appareil et
    niveau d'attention) et noms accentués corrigés.
  • 0.20.0 : palier sécurité et confort — mots de passe par
    défaut, ports du poste, UPnP, BitLocker, comptes admin,
    notifications Windows, renommage des appareils, analyse
    programmée, raccourcis clavier et badges.
  • 0.19.3 : nouvel onglet Sécurité — vérifications de ton
    poste (pare-feu, antivirus, bureau à distance, SMBv1,
    compte invité, partages, DNS…) avec note et conseils.
  • 0.19.2 : correctif — le scan Bluetooth plantait sur les
    noms d'appareils avec caractères spéciaux (encodage
    Windows).
  • 0.19.1 : nouvel onglet Bluetooth — appareils Bluetooth
    détectés par le système, état et adresse.
  • 0.19.0 : palier — rapport PDF refait aux couleurs du
    thème, capture sans administrateur, IP publique robuste.
  • 0.18.10 : IP publique — résolution robuste (plus de
    services, nouvel essai automatique, clic sur le bandeau
    pour relancer).
  • 0.18.9 : correctif — l'export PDF plantait quand le
    score de sécurité valait 0 (anneau de score).
  • 0.18.8 : rapport PDF entièrement représenté — page de
    garde magazine, sommaire, donut des risques, fiches
    appareils en cartes.
  • 0.18.7 : rapport PDF refait aux couleurs de ton thème
    (fond, accent, cartes), score de sécurité en anneau,
    page carte réseau en bulles et page recommandations.
  • 0.18.6 : retrait de la fenêtre Trafic par appareil
    (à la demande de cola).
  • 0.18.5 : correctif — les boutons Réveiller et Trafic de la
    page Appareils étaient coupés hors du panneau, barre en
    deux rangées.
  • 0.18.4 : trafic par appareil — bouton « 📈 Trafic » dans
    Appareils : latence en direct (graphique), connexions entre
    ton PC et l'appareil, débit mesuré vers l'appareil.
  • 0.18.3 : onglet Capture sans administrateur — sans les droits
    admin, ColaNet bascule en « connexions en direct » (netstat)
    au lieu de refuser : plus aucune demande de permission.
  • 0.18.2 : icône ColaNet dans l'exe Windows (fini l'icône par
    défaut de PyInstaller) — colanet.ico + --icon dans le .bat.
  • 0.18.1 : beaucoup moins gourmand — boucles d'interface au ralenti
    quand rien ne se passe (scan, capture, terminal, VNC), halos
    d'ambiance et carte en direct moins souvent redessinés, pause
    des animations quand la fenêtre est réduite.
  • 0.18.0 : le grand lot — surveillance du réseau avec alerte nouvel
    appareil, historique de présence, score de sécurité détaillé,
    presse-papiers VNC synchronisé, favoris VNC avec capture, image
    VNC compressée (ZRLE/Hextile, plus fluide), carte réseau en
    direct en bulles de verre, test de débit, Wake-on-LAN, thème
    personnalisé (ta couleur), mode néon qui réagit au trafic,
    écran de démarrage animé, contraste des boutons corrigé sur
    tous les thèmes.
  • 0.17.5 : correctif — plus d'erreur « main thread is not in main
    loop » quand un thread (IP publique, scan…) répond après la
    fermeture ou le redémarrage de ColaNet (changement de thème).
  • 0.17.4 : série « Noir Blanc » complétée — Orange, Rose, Jaune
    et Cyan. 13 thèmes au total dans Apparence.
  • 0.17.3 : thèmes « Bleu Noir Blanc », « Vert Noir Blanc » et
    « Violet Noir Blanc », même style noir profond que le rouge.
  • 0.17.2 : thème « Rouge Noir Blanc » — noir profond, rouge vif,
    texte blanc, reflets blancs sur les arêtes du verre.
  • 0.17.1 : nouveaux thèmes Liquid Glass dans Apparence — Océan,
    Aurore boréale et Coucher de soleil, en plus de Violet Night et Clair.
  • 0.17.0 : palier Bureau VNC complet — détection des ports, connexion
    VNC classique et VeNCrypt (Raspberry Pi), plein écran.
  • 0.16.6 : Bureau VNC — vrai plein écran (fenêtre dédiée qui remplit
    tout l'écran, Échap ou F11 pour sortir, barre d'outils minimale).
  • 0.16.5 : Bureau VNC — authentification VeNCrypt (identifiant +
    mot de passe, chiffrée TLS quand le serveur le propose), comme
    celle du Raspberry Pi (types 19/129/5) ; champ Identifiant ajouté.
  • 0.16.4 : audit visuel des 12 pages — en-têtes « CANAL » (Wi-Fi),
    « Protocole » (Capture) et « PORT » (Vulnérabilités) qui ne sont
    plus tronqués, barre Terminal compacte qui ne déborde plus à droite.
  • 0.16.3 : Bureau VNC — le 5985 (WinRM) n'est plus pris pour du VNC,
    boutons et message d'erreur visibles sans défilement, aide intégrée
    pour le RealVNC du Raspberry Pi (authentification système).
  • 0.16.2 : nouvel onglet « Bureau VNC » — client VNC intégré (RFB,
    auth par mot de passe, souris/clavier, plein écran) qui liste les
    ports VNC détectés par l'analyse et s'y connecte directement.
  • 0.16.1 : page Appareils rééquilibrée (colonnes et boutons qui ne sont
    plus tronqués, panneaux de verre arrondis comme le reste), menu plus
    compact pour ne plus perdre le haut, barre de progression masquée au repos.
  • Liquid Glass façon Apple : panneaux de verre flottants aux coins très
    arrondis, liseré spéculaire clair, reflets colorés d'ambiance qui
    dérivent lentement derrière, et animations à ressort partout
    (entrée en cascade, navigation qui glisse, survols qui fondent,
    boutons qui s'écrasent légèrement au clic). Tkinter ne sait ni flouter
    ni rendre un widget translucide : le verre est simulé par des teintes
    froides superposées, des bordures lumineuses et des halos colorés.
  • Ne contient aucune instruction d'exploitation : les correspondances CVE
    indiquent l'identifiant, la gravité et une description du risque, rien de plus.
  • N'envoie aucune donnée à l'extérieur : tout reste local, export CSV/JSON
    uniquement, à l'initiative de l'utilisateur.

Lancer : python colanet.py
"""

VERSION = "1.1.0"

# Dépôt source utilisé pour la vérification de mise à jour (voir
# App._verifier_maj_arriere_plan plus bas) : on compare le numéro de version
# de cette copie à celui de la dernière *release* GitHub taguée (pas au
# contenu de main, qui peut bouger entre deux versions publiées).
_URL_MAJ_API = "https://api.github.com/repos/coladee1/colanet/releases/latest"
_URL_MAJ_PAGE = "https://github.com/coladee1/colanet/releases/latest"

import base64
import codecs
import csv
import datetime
import hashlib
import hmac
import http.client
import io
import ipaddress
import math as _math
_sin, _cos = _math.sin, _math.cos
import json
import os
import queue
import re
import secrets
import webbrowser
import shlex
import shutil
import signal
import socket
import ssl
import struct
import subprocess
import sys
import tempfile
import threading
import time
import unicodedata
import zlib
import tkinter as tk
import tkinter.font as tkfont
try:
    import customtkinter as ctk
except ImportError as _ctk_error:
    raise SystemExit(
        "Dépendance manquante : installe CustomTkinter avec "
        "'python -m pip install customtkinter' puis relance ColaNet."
    ) from _ctk_error
import traceback
import urllib.error
import urllib.parse
import urllib.request
from dataclasses import dataclass, field, asdict
from tkinter import ttk, filedialog, messagebox, simpledialog, colorchooser

MAPVIEW_IMPORT_ERROR = ""
try:
    import tkintermapview
    HAS_MAPVIEW = True
except Exception as _e:
    tkintermapview = None
    HAS_MAPVIEW = False
    # Gardé pour affichage à l'utilisateur : « bibliothèque manquante » cache
    # souvent une tout autre cause (installée pour un AUTRE interpréteur
    # Python que celui qui exécute ce script, dépendance transitive cassée,
    # etc.). Sans le message réel, on ne peut que deviner.
    MAPVIEW_IMPORT_ERROR = f"{type(_e).__name__}: {_e}"

PDF_IMPORT_ERROR = ""
try:
    from reportlab.lib.pagesizes import A4
    from reportlab.lib.units import mm as MM_PDF
    from reportlab.lib.utils import ImageReader
    from reportlab.pdfgen import canvas as _pdfcanvas
    HAS_REPORTLAB = True
except Exception as _e:
    A4 = (595.27, 841.89)
    MM_PDF = 2.8346456693
    ImageReader = None
    _pdfcanvas = None
    HAS_REPORTLAB = False
    PDF_IMPORT_ERROR = f"{type(_e).__name__}: {_e}"

WINPTY_IMPORT_ERROR = ""
if sys.platform == "win32":
    try:
        import winpty as _winpty
        HAS_WINPTY = True
    except Exception as _e:
        _winpty = None
        HAS_WINPTY = False
        WINPTY_IMPORT_ERROR = f"{type(_e).__name__}: {_e}"
else:
    _winpty = None
    HAS_WINPTY = False

PDF_FONT = "Helvetica"

# Logo ColaNet, utilisé sur la page de garde des rapports PDF (image fournie
# par l'utilisateur, réduite et ré-encodée en PNG pour rester compacte).
LOGO_PNG_B64 = (
    "iVBORw0KGgoAAAANSUhEUgAAAeAAAAHgCAIAAADytinCAAEAAElEQVR4nOy9d7xmaVUlvPZ+znnD"
    "TXUrV1dVd3VuGrrJGSSjIDkqggEQcfSbUTHrOCOi843jOOM4n+Og4uCAWUdRxIAINCIiCAhK6pyq"
    "K9/wpnPO8+y9vz/2c957q2kYI3RVn/W7XX3TG857711nn7XXXhvo0KFDhw4dOnTo0KFDhw4dOnTo"
    "0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFD"
    "hw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4d"
    "OnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo"
    "0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFD"
    "hw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4d"
    "OnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo"
    "0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOnTo0KFDhw4dOpznoC/1E+jQ4Z8KovxrzMz+jpmZ2fz9"
    "L83T6tDhn4yOoDuc2yAiAoh5zs6O7QTt76vql+D5dejwT0DxpX4CHTr840FEgZmIiclxt2+YU7Oq"
    "+le7grrDOYSugu5wToJahBCIOXxOBT2nYxGxFtvf/xI98Q4d/gHoKugO5xiceZ2amZmdo4mImYjQ"
    "1tEGJbCZgQlqAGJKBDNVqBGo4+gO9350BN3h3IOzsxN0CKEoChCYmJkpEAgwMgBmqsbKZmZJrCig"
    "RCIKUhGijqM73NvREXSHcw9OypmjC2dq/y9wIAIMBJCaqJqKiqZEFJIQkYAUItt6hh1Nd7jXoiPo"
    "DucSvHYuisJr517ZC70ihKIoi8I5uyhcvjAYzFQ1phSbGLlJIUlMRCRERJRSmovRHUd3uHeiI+gO"
    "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"
    "Q00xmPAzAAAAAElFTkSuQmCC"
)

# ══════════════════════════════════════════════════════════════════════════════
#  BASE DE RÈGLES
# ══════════════════════════════════════════════════════════════════════════════

RISK_ORDER = {"INFO": 0, "FAIBLE": 1, "MOYEN": 2, "ÉLEVÉ": 3, "CRITIQUE": 4}

ST_OPEN, ST_CLOSED, ST_FILTERED = 1, 2, 3
STATE_LABEL = {ST_OPEN: "Ouvert", ST_CLOSED: "Fermé", ST_FILTERED: "Filtré"}

CONF_FACT = "Fait"
CONF_DECL = "Déclaratif"
CONF_NET = "Réseau"
CONF_EXT = "Externe"
CONF_BADGE = {CONF_FACT: "✓", CONF_DECL: "~", CONF_NET: "⌁", CONF_EXT: "⟳"}

PORT_RULES = {
    21:    ("FTP", "ÉLEVÉ", "FTP transmet identifiants et données en clair.", "SFTP/FTPS, désactiver l'anonyme."),
    22:    ("SSH", "INFO", "SSH exposé : cible de force brute.", "Clés seules, pas de root, fail2ban."),
    23:    ("Telnet", "CRITIQUE", "Telnet non chiffré.", "Désactiver, passer à SSH."),
    25:    ("SMTP", "MOYEN", "Serveur mail exposé : relais ouvert / énumération.", "STARTTLS + auth, relais fermé."),
    53:    ("DNS", "INFO", "DNS exposé : récursion / AXFR possibles.", "Restreindre récursion et transferts de zone."),
    69:    ("TFTP", "ÉLEVÉ", "TFTP sans authentification.", "Le restreindre au réseau de gestion."),
    80:    ("HTTP", "FAIBLE", "Web non chiffré.", "Rediriger vers HTTPS, HSTS."),
    110:   ("POP3", "MOYEN", "POP3 en clair.", "POP3S (995)."),
    111:   ("RPCbind", "ÉLEVÉ", "Expose la liste des services RPC/NFS.", "Filtrer hors réseau local."),
    135:   ("MS-RPC", "ÉLEVÉ", "RPC Windows exposé : grande surface.", "Bloquer au pare-feu."),
    139:   ("NetBIOS", "ÉLEVÉ", "NetBIOS divulgue noms et partages.", "Désactiver, filtrer."),
    143:   ("IMAP", "MOYEN", "IMAP en clair.", "IMAPS (993)."),
    389:   ("LDAP", "MOYEN", "Annuaire non chiffré.", "LDAPS/StartTLS, pas de bind anonyme."),
    443:   ("HTTPS", "INFO", "Web chiffré exposé.", "Certificat, TLS, en-têtes de sécurité."),
    445:   ("SMB", "ÉLEVÉ", "SMB exposé : surface d'attaque historique importante.", "Pare-feu, SMBv1 off, correctifs."),
    512:   ("rexec", "CRITIQUE", "Service r* sans chiffrement.", "Remplacer par SSH."),
    513:   ("rlogin", "CRITIQUE", "Service r* sans chiffrement.", "Remplacer par SSH."),
    514:   ("rsh", "CRITIQUE", "Service r* sans chiffrement.", "Remplacer par SSH."),
    554:   ("RTSP", "MOYEN", "Flux vidéo exposé (caméra).", "Changer les identifiants par défaut, filtrer."),
    631:   ("IPP", "FAIBLE", "Impression réseau exposée.", "Réduire la portée aux postes autorisés."),
    873:   ("rsync", "MOYEN", "Modules rsync parfois sans auth.", "Auth + restriction IP."),
    1433:  ("MS SQL", "ÉLEVÉ", "Base de données exposée.", "Pare-feu / VPN."),
    1521:  ("Oracle DB", "ÉLEVÉ", "Base de données exposée.", "Pare-feu / VPN."),
    1883:  ("MQTT", "MOYEN", "Broker MQTT souvent sans auth.", "Auth + TLS (8883)."),
    2049:  ("NFS", "ÉLEVÉ", "Partage NFS exposé.", "Restriction IP, Kerberos."),
    2375:  ("Docker API", "CRITIQUE", "API Docker non chiffrée : risque de prise de contrôle.", "Socket local ou mTLS (2376)."),
    3306:  ("MySQL", "ÉLEVÉ", "Base de données exposée.", "bind-address local, pare-feu."),
    3389:  ("RDP", "ÉLEVÉ", "RDP exposé : cible fréquente des ransomwares.", "VPN, NLA, MFA."),
    5060:  ("SIP", "MOYEN", "SIP en clair : énumération, fraude au péage.", "SIP-TLS (5061), filtrer les opérateurs."),
    5432:  ("PostgreSQL", "ÉLEVÉ", "Base de données exposée.", "listen_addresses, pg_hba.conf."),
    5900:  ("VNC", "ÉLEVÉ", "VNC : auth faible, chiffrement partiel.", "Tunnel SSH/VPN, mot de passe fort."),
    5985:  ("WinRM", "MOYEN", "Administration Windows exposée.", "Restreindre, HTTPS (5986)."),
    6379:  ("Redis", "CRITIQUE", "Redis sans auth par défaut.", "127.0.0.1, requirepass/ACL."),
    7547:  ("TR-069", "ÉLEVÉ", "La box est pilotable par un ACS distant, comptes souvent faibles.", "Vérifier les comptes, limiter les plages ACS, firmware à jour."),
    8000:  ("HTTP-alt", "FAIBLE", "Service web alternatif.", "Vérifier l'exposition, HTTPS."),
    8080:  ("HTTP-alt", "FAIBLE", "Service web alternatif.", "Vérifier l'exposition, HTTPS."),
    8443:  ("HTTPS-alt", "INFO", "Web chiffré alternatif.", "Vérifier certificat et consoles."),
    8888:  ("HTTP-alt", "FAIBLE", "Service web alternatif.", "Vérifier l'authentification."),
    9100:  ("JetDirect", "FAIBLE", "Impression brute exposée.", "Réduire la portée, désactiver si inutile."),
    9200:  ("Elasticsearch", "CRITIQUE", "Elasticsearch ouvert.", "X-Pack, localhost."),
    11211: ("Memcached", "ÉLEVÉ", "Memcached sans auth.", "Localhost, filtrer."),
    27017: ("MongoDB", "CRITIQUE", "MongoDB souvent sans auth.", "Auth, bindIp local."),
}

# Ports de services/appareils fréquemment laissés avec un identifiant par défaut
# (admin/admin, aucun mot de passe, etc.) sur le matériel grand public bas de
# gamme. Purement informatif : ColaNet ne tente jamais de se connecter avec ces
# identifiants, il signale juste que c'est un point à vérifier soi-même.
DEFAULT_CREDS_PORTS = {
    23:    "accès console (Telnet) d'appareils IoT/routeurs bas de gamme",
    80:    "interface d'administration web (routeur, caméra, imprimante...)",
    8080:  "interface d'administration web alternative",
    8000:  "interface d'administration web alternative (souvent caméra/DVR)",
    8888:  "interface d'administration web alternative",
    1883:  "broker MQTT d'objets connectés",
    37777: "DVR/NVR de vidéosurveillance",
    2323:  "accès console (Telnet) alternatif, souvent laissé ouvert sur des box/IoT",
}

BANNER_RULES = [
    (r"vsftpd 2\.3\.4", "CRITIQUE", "Version de vsftpd connue pour une faille historique grave.", "Mettre à jour."),
    (r"proftpd 1\.3\.[0-3]\b", "ÉLEVÉ", "ProFTPD ancien, failles connues.", "Mettre à jour."),
    (r"ssh-1\.(?!99)", "CRITIQUE", "SSHv1 cassé.", "Forcer SSHv2."),
    (r"openssh[_ ](?:[1-6]\.|7\.[0-3]\b)", "ÉLEVÉ", "OpenSSH ancien, plusieurs failles connues.", "Mettre à jour."),
    (r"apache/1\.", "ÉLEVÉ", "Apache 1.x en fin de vie.", "Migrer."),
    (r"apache/2\.[0-2]\.", "ÉLEVÉ", "Apache 2.0-2.2 en fin de vie.", "Migrer 2.4.x."),
    (r"microsoft-iis/[1-7]\.", "ÉLEVÉ", "IIS obsolète.", "Migrer."),
    (r"nginx/1\.(?:[0-9]|1[0-5])\.", "MOYEN", "nginx ancien.", "Mettre à jour."),
    (r"php/[1-5]\.", "ÉLEVÉ", "PHP 5.x en fin de vie.", "Migrer."),
    (r"openssl/1\.0", "MOYEN", "OpenSSL 1.0 en fin de support.", "Mettre à jour."),
]

# Chaque entrée : (produit, version_min, version_max, CVE, gravité, description du risque)
# Volontairement SANS détails d'exploitation : seulement de quoi prioriser un correctif.
CVE_RULES = [
    ("vsftpd", "2.3.4", "2.3.4", "CVE-2011-2523", "CRITIQUE",
     "Version contenant une porte dérobée connue permettant un accès root à distance."),
    ("proftpd", "1.3.3", "1.3.5", "CVE-2015-3306", "CRITIQUE",
     "Module mod_copy vulnérable à une injection de commandes permettant la copie de fichiers arbitraires."),
    ("openssh", "1.0", "7.6", "CVE-2016-6210", "MOYEN",
     "Permet l'énumération de comptes utilisateurs par analyse de temps de réponse."),
    ("openssh", "2.2", "8.7", "CVE-2021-41617", "MOYEN",
     "Mauvaise gestion des privilèges avec AuthorizedKeysCommand."),
    ("openssh", "8.5", "9.7", "CVE-2023-38408", "ÉLEVÉ",
     "ssh-agent : exécution de code possible via des bibliothèques PKCS#11 chargées localement."),
    ("apache", "2.4.49", "2.4.50", "CVE-2021-41773", "CRITIQUE",
     "Traversée de chemin permettant la lecture de fichiers hors racine web, exécution de code possible avec mod_cgi."),
    ("apache", "2.4.48", "2.4.51", "CVE-2021-42013", "CRITIQUE",
     "Contournement du correctif de CVE-2021-41773, même classe de risque."),
    ("apache", "2.4.0", "2.4.29", "CVE-2017-15715", "ÉLEVÉ",
     "Contournement de filtrage d'extension de fichier pouvant permettre l'exécution de scripts uploadés."),
    ("apache", "2.2.0", "2.2.33", "CVE-2017-7668", "MOYEN",
     "Déni de service par débordement dans le traitement des en-têtes HTTP."),
    ("nginx", "1.0.0", "1.13.2", "CVE-2017-7529", "MOYEN",
     "Fuite de mémoire possible via des en-têtes Range malformés sur contenu en cache."),
    ("nginx", "1.9.5", "1.16.0", "CVE-2019-20372", "MOYEN",
     "Contournement de restrictions d'accès via la gestion d'error_page."),
    ("openssl", "1.0.1", "1.0.1f", "CVE-2014-0160", "CRITIQUE",
     "Heartbleed : fuite de mémoire serveur pouvant exposer clés privées et données sensibles."),
    ("openssl", "1.0.1", "1.0.1t", "CVE-2016-2107", "MOYEN",
     "Oracle de padding sur AES-NI pouvant permettre le déchiffrement de trafic TLS."),
    ("microsoft-iis", "7.0", "7.5", "CVE-2015-1635", "CRITIQUE",
     "Débordement mémoire via en-tête Range malformé, exécution de code à distance possible."),
    ("microsoft-iis", "6.0", "6.0", "CVE-2017-7269", "CRITIQUE",
     "Débordement dans le traitement WebDAV, exécution de code à distance sans authentification."),
    ("php", "5.0.0", "5.4.1", "CVE-2012-1823", "CRITIQUE",
     "PHP-CGI : injection d'arguments via la chaîne de requête, exécution de code possible."),
    ("php", "7.0.0", "7.4.21", "CVE-2021-21707", "MOYEN",
     "Contournement de filtrage d'URL dans certaines fonctions de flux, SSRF possible."),
    ("redis", "1.0.0", "5.0.13", "CVE-2022-0543", "CRITIQUE",
     "Évasion de bac à sable Lua sur les paquets Debian/Ubuntu, exécution de code possible."),
    ("redis", "1.0.0", "7.0.0", "CVE-2023-28858", "MOYEN",
     "Réutilisation d'état de connexion pouvant exposer des données d'une autre session."),
    ("mongodb", "1.0.0", "4.4.0", "CVE-2021-20327", "MOYEN",
     "Fuite de métadonnées possible via l'opérateur $where sur certaines versions."),
    ("mysql", "5.5.0", "5.7.27", "CVE-2019-2737", "MOYEN",
     "Traversée de chemin via LOAD DATA LOCAL avec un client complice."),
    ("smb", "1.0", "1.1", "CVE-2017-0144", "CRITIQUE",
     "EternalBlue (MS17-010) : exécution de code à distance sans authentification sur SMBv1."),
    ("smb", "1.0", "1.1", "CVE-2020-0796", "CRITIQUE",
     "SMBGhost : faille critique dans la compression SMBv3.1.1."),
    ("rdp", "1.0", "10.0", "CVE-2019-0708", "CRITIQUE",
     "BlueKeep : exécution de code à distance pré-authentification sur RDP."),
    ("tomcat", "1.0", "9.0.0", "CVE-2017-12617", "ÉLEVÉ",
     "Dépôt de fichiers JSP arbitraires si le servlet par défaut est en écriture."),
    ("jenkins", "1.0", "2.150", "CVE-2018-1000861", "CRITIQUE",
     "Exécution de code à distance non authentifiée par désérialisation Java."),
    ("elasticsearch", "1.0.0", "1.3.7", "CVE-2015-1427", "CRITIQUE",
     "Exécution de code via le moteur de script Groovy, sans authentification."),
    ("elasticsearch", "5.0.0", "6.6.1", "CVE-2019-7609", "CRITIQUE",
     "Kibana : exécution de code via une faille de prototype pollution dans Timelion."),
    ("docker", "1.0", "18.06.0", "CVE-2018-15869", "ÉLEVÉ",
     "API Docker sans authentification permettant la prise de contrôle totale de l'hôte."),
    ("cups", "1.0", "2.3.3", "CVE-2024-47176", "CRITIQUE",
     "Faille dans la découverte mDNS pouvant mener à une exécution de code côté hôte CUPS."),
    ("samba", "3.0.0", "4.6.3", "CVE-2017-7494", "CRITIQUE",
     "SambaCry : exécution de code à distance pour un attaquant disposant d'un accès en écriture à un partage."),
    ("wordpress", "1.0", "4.6.0", "CVE-2016-10033", "CRITIQUE",
     "PHPMailer embarqué vulnérable à une injection de commande via les formulaires de contact."),
    ("fortios", "5.4.0", "6.4.0", "CVE-2018-13379", "CRITIQUE",
     "Lecture de fichiers de session SSL-VPN sans authentification, exposant des identifiants."),
    ("citrix", "10.5", "13.0", "CVE-2019-19781", "CRITIQUE",
     "Citrix ADC : traversée de chemin permettant lecture et exécution de fichiers arbitraires."),
    ("openssh", "8.5", "9.7", "CVE-2024-6387", "CRITIQUE",
     "regreSSHion : condition de course dans le gestionnaire de signaux, RCE root non authentifiée."),
    ("openssh", "6.8", "9.9", "CVE-2025-26465", "ÉLEVÉ",
     "Usurpation de serveur possible en position d'attaquant intermédiaire si VerifyHostKeyDNS est actif."),
    ("openssh", "9.5", "9.9", "CVE-2025-26466", "MOYEN",
     "Déni de service pré-authentification par épuisement de ressources."),
    ("nginx", "1.9", "1.31.8", "CVE-2026-123007", "CRITIQUE",
     "Débordement d'entier dans le contrôle de flux HTTP/2 pouvant mener à une exécution de code worker."),
    ("nginx", "1.19", "1.31.8", "CVE-2026-123633", "ÉLEVÉ",
     "Use-after-free HTTP/2 lors du drainage d'une connexion vers un amont."),
    ("nginx", "1.13", "1.31.8", "CVE-2026-118899", "MOYEN",
     "Boucle infinie possible à la lecture du corps de requête en TLS 1.3."),
    ("nginx", "1.21", "1.31.9", "CVE-2026-132779", "MOYEN",
     "Consommation CPU excessive possible avec ssl_early_data activé en TLS 1.3."),
    ("samba", "3.5", "4.6", "CVE-2021-44142", "CRITIQUE",
     "Débordement mémoire dans vfs_fruit pouvant mener à une exécution de code root, authentifiée."),
    ("log4j", "*", "*", "CVE-2021-44228", "CRITIQUE",
     "Log4Shell : interpolation JNDI dans les messages journalisés, exécution de code non authentifiée."),
    ("apache", "2.4.0", "2.4.58", "CVE-2023-25690", "ÉLEVÉ",
     "Injection de requête HTTP possible via mod_proxy avec certaines règles de réécriture."),
    ("apache", "2.4.0", "2.4.59", "CVE-2024-38475", "CRITIQUE",
     "Mauvaise correspondance d'URI avec mod_rewrite pouvant exposer des fichiers hors racine."),
    ("openssl", "3.0.0", "3.0.6", "CVE-2022-3602", "ÉLEVÉ",
     "Dépassement de tampon dans la vérification de certificats au format punycode."),
    ("openssh", "8.0", "9.3", "CVE-2023-48795", "MOYEN",
     "Terrapin : affaiblissement de l'intégrité de la négociation SSH par un attaquant actif."),
]

VERSION_RE = re.compile(r"(\d+)\.(\d+)(?:\.(\d+))?")
SONDES = {22: b"SSH-2.0-ColaNet\r\n", 6379: b"INFO\r\n", 25: b"EHLO cola\r\n"}

PORT_PRODUIT = {22: "openssh", 21: "ftp", 80: "http", 443: "https",
                8080: "http", 8443: "https", 3306: "mysql", 6379: "redis",
                9200: "elasticsearch", 27017: "mongodb", 2375: "docker",
                3389: "rdp", 445: "smb", 139: "smb", 631: "cups", 2049: "samba"}


def parse_version(texte):
    m = VERSION_RE.search(texte or "")
    if not m:
        return None
    return tuple(int(x or 0) for x in m.groups())


def version_in(ver, mini, maxi):
    if ver is None:
        return mini == "*"
    lo = None if mini == "*" else parse_version(mini)
    if lo and ver < lo:
        return False
    hi = None if (maxi in ("*", "")) else parse_version(maxi)
    if hi and ver > hi:
        return False
    return True


def cve_matches(produit, banniere):
    low = (banniere or "").lower()
    prod = (produit or "").lower()
    ver = parse_version(banniere)
    sorties = []
    for p, mini, maxi, cve, risque, resume in CVE_RULES:
        if not p or (p not in low and p != prod):
            continue
        if mini == "*" or version_in(ver, mini, maxi):
            sorties.append((cve, risque, resume))
    return sorties


SIG_SERVICE = [
    (r"^ssh-", "SSH"), (r"^220[- ].*ftp", "FTP"), (r"^220.*smtp", "SMTP"),
    (r"^\+ok", "POP3"), (r"^\* ok", "IMAP"), (r"^redis", "Redis"),
    (r"^-?\s*http/", "HTTP"), (r"mysql", "MySQL"), (r"^220.*esmtp", "SMTP"),
    (r"^rtsp/", "RTSP"),
]

WEB_PORTS = {80: False, 8000: False, 8080: False, 8888: False, 443: True, 8443: True}
TLS_PORTS = {443, 465, 636, 990, 993, 995, 5986, 8443}

QUICK_PORTS = sorted(set(PORT_RULES) | {20, 88, 119, 161, 179, 500, 993, 995, 1080, 1723,
                                       3000, 5000, 5001, 7001, 8081, 9000, 9090, 10000})

PRESETS = {
    "Rapide · ports sensibles": QUICK_PORTS,
    "Standard · 1-1024": list(range(1, 1025)),
    "Étendu · 1-10000": list(range(1, 10001)),
    "Complet · 1-65535": list(range(1, 65536)),
    "Personnalisé": None,
}

DISCOVERY_PORTS = (
    80, 443, 22, 445, 135, 139, 3389, 21, 8080, 23, 53, 111, 143, 153,
    515, 631, 9100, 554, 8554, 5000, 5001, 32400, 32469, 9090, 3074, 62078,
    7000, 8008, 8096, 8123, 1883, 8883, 3478, 5060, 5061, 5985, 5986, 2375,
    2376, 161, 162, 179, 1900, 500, 4500, 123, 5353, 788,
)

OUI = {
    "001c4a": "Livebox / Orange", "0018f8": "Livebox / Orange", "2c3996": "Livebox / Orange",
    "e46c47": "SFR Box", "001f7e": "SFR Box", "5c3d3c": "SFR Box",
    "9c5cf9": "Freebox / Free", "0028f8": "Freebox / Free", "bcc6db": "Freebox / Free",
    "0024cc": "Bbox / Bouygues", "d0aeec": "Bbox / Bouygues",
    "001c10": "Cisco / Linksys", "18e829": "Ubiquiti", "788a20": "Ubiquiti",
    "24a43c": "Ubiquiti", "5c1a6f": "Ubiquiti", "b46922": "Ubiquiti",
    "0023cd": "Netgear", "2c3033": "Netgear", "a00460": "Netgear", "9c3dcf": "Netgear",
    "0018e7": "Cisco", "001d7e": "Cisco", "0026cb": "Cisco", "f8c288": "Cisco",
    "001b2a": "Meraki / Cisco", "f09fc2": "Meraki / Cisco",
    "0021cc": "Mikrotik", "4c5e0c": "Mikrotik", "2cc81b": "Mikrotik", "6c3b6b": "Mikrotik",
    "507c6f": "Zyxel", "0022b6": "Zyxel", "f89e28": "Zyxel",
    "94a67e": "TP-Link", "a42bb0": "TP-Link", "50c7bf": "TP-Link",
    "0019e0": "TP-Link", "c46e1f": "TP-Link", "9c5322": "TP-Link",
    "0024b2": "Netgear", "e091f5": "Netgear", "fca47a": "Realtek", "001cdf": "Belkin",
    "00408c": "Axis", "accc8e": "Axis", "b8a44f": "Axis",
    "0012cf": "Asustek", "1c872c": "Asustek", "2c56dc": "Asustek", "9c5c8e": "Asustek",
    "04d4c4": "Asustek", "2c4d54": "Asustek", "d850e6": "Asustek",
    "000496": "Epson", "3859f9": "Canon", "0021b7": "Lexmark", "b0386f": "Brother",
    "001ba9": "Brother", "3c2af4": "Brother", "0080a3": "Epson", "9cae14": "Epson",
    "001cf0": "HP", "3c47b4": "HP", "9c934e": "HP", "b05ada": "HP", "009c02": "HP",
    "001e0b": "HP", "d48564": "HP", "6cc217": "HP",
    "0026ab": "Seiko Epson", "a89be4": "Xerox", "0011b3": "Xerox", "00aa00": "Xerox",
    "30cd9b": "Konica Minolta", "00a037": "Ricoh", "00308d": "Ricoh",
    "005057": "Kyocera", "5cf71d": "Kyocera", "c0eeb5": "Kyocera",
    "001132": "Synology", "0011d8": "Synology", "9009d0": "Synology",
    "245ebe": "QNAP", "001c99": "QNAP",
    "00089b": "Buffalo", "001601": "Buffalo", "106f3f": "Buffalo",
    "0004ce": "Western Digital", "0090a9": "Western Digital", "5c4a2b": "Western Digital",
    "001b12": "Drobo", "0024ee": "Iomega",
    "0012dd": "Foscam", "002a6f": "Dahua", "3cef8c": "Dahua",
    "bcad28": "Hikvision", "c0562d": "Hikvision", "44094a": "Hikvision",
    "4cbd8f": "Hikvision", "a41437": "Hikvision",
    "00103f": "Reolink", "ec71db": "Reolink", "0015c5": "Avermedia",
    "001c27": "Sunell", "8c4b14": "Swann", "0018ae": "Vivotek",
    "001e06": "Philips Hue", "006a13": "Sonos", "001c4d": "Sonos", "78a3e4": "Sonos",
    "44d9e7": "Amazon Echo", "f0d2f1": "Amazon Echo", "68ee96": "Amazon Echo",
    "00e091": "Roku", "b0a737": "Roku", "cc6da0": "Roku",
    "18b430": "Google Nest", "6c0a6c": "Google Nest", "f4f5d1": "Google Nest",
    "f4f5e8": "Google Chromecast", "3cecef": "Google Chromecast",
    "0080f0": "Panasonic", "d8f1f0": "Sony", "0009b0": "Onkyo",
    "7802f8": "Xiaomi", "781108": "Xiaomi", "34ce00": "Xiaomi", "f8a45f": "Xiaomi",
    "001a11": "Samsung", "3c5a37": "Samsung", "8425db": "Samsung",
    "f4d9fb": "Samsung", "8c7a16": "Samsung", "9401c2": "Samsung",
    "00248c": "Asus", "b4e62a": "LIFX", "5cfb1d": "Belkin Wemo", "ecfa67": "Shelly",
    "0017c9": "Apple", "001451": "Apple", "3c0754": "Apple", "a4c361": "Apple",
    "001124": "Apple", "0016cb": "Apple", "b8e856": "Apple", "f0dbe2": "Apple",
    "000393": "Apple", "0025bc": "Apple", "acbc32": "Apple", "7cf05f": "Apple",
    "0012ac": "Microsoft", "00155d": "Microsoft Hyper-V", "7c1e52": "Microsoft",
    "0017fa": "Microsoft", "002248": "Microsoft", "281878": "Microsoft",
    "002590": "Dell", "00188b": "Dell", "d067e5": "Dell", "f8bc12": "Dell",
    "b4a86e": "Dell", "bc305b": "Dell",
    "00a0c9": "Intel", "001b21": "Intel", "0024d7": "Intel", "247703": "Intel",
    "001bdc": "Intel", "00173f": "Intel", "9008d6": "Intel", "3c3c15": "Intel",
    "b827eb": "Raspberry Pi", "dca632": "Raspberry Pi", "e45f01": "Raspberry Pi",
    "dc2c6e": "Raspberry Pi", "2ccf67": "Raspberry Pi", "e49a62": "Raspberry Pi",
    "18fe34": "Espressif (ESP)", "2462ab": "Espressif (ESP)", "5ccf7f": "Espressif (ESP)",
    "8caab5": "Espressif (ESP)", "a4cf12": "Espressif (ESP)", "3c6105": "Espressif (ESP)",
    "0013a6": "Espressif (ESP)", "001a7d": "Arduino", "90a2da": "Arduino",
    "0004f2": "Polycom", "00907a": "Polycom", "6c3f1e": "Yealink",
    "001565": "Yealink", "0c1105": "Polycom", "0008e8": "Cisco IP Phone",
    "0004f0": "Cisco IP Phone", "0c6803": "Cisco IP Phone",
    "0011bc": "Supermicro", "3c0e23": "Supermicro", "00247d": "Supermicro",
    "0025b3": "Supermicro", "0cc47a": "Supermicro", "ac1f6b": "Supermicro",
    "001be1": "Supermicro", "70f395": "Supermicro",
    "000c29": "VMware vSphere", "005056": "VMware ESXi", "000569": "VMware",
    "080027": "VirtualBox", "525400": "QEMU / KVM", "0003ff": "Microsoft Virtual PC",
    "020000": "Interface virtuelle", "02004c": "Docker / bridge",
    "02420a": "Docker (plage locale)", "0242ac": "Docker (plage locale)",
    "0a580a": "Pod réseau / CNI", "0a0027": "VirtualBox (hôte)",
    "f4ce46": "Intel AMT", "001d0f": "Overkill / switch",
    "9c8e99": "HP", "001438": "Hitachi", "0019b9": "Dell", "9884e3": "Dell",
    "aabbcc": "Simulé", "deadbe": "Simulé", "cafebe": "Simulé",
    "8c97ea": "Intel", "8c1645": "Intel", "a0a8cd": "Intel", "b49691": "Intel",
    "d89ef3": "Dell", "f48e38": "Dell", "18dbf2": "Dell", "3417eb": "Dell",
    "b0be76": "TP-Link", "3c84c6": "TP-Link", "1027f5": "TP-Link",
    "2c9ef4": "Realtek", "00e04c": "Realtek", "0c8268": "Realtek",
    "e0d55e": "Giga-Byte", "1c1b0d": "Giga-Byte", "74d435": "Giga-Byte",
    "00e066": "ProCurve / HP", "0026b9": "Dell", "3c2c30": "Dell",
    "fcaa14": "Giga-Byte", "408d5c": "Giga-Byte", "b42e99": "Giga-Byte",
    "d4ffff": "Supermicro", "003048": "Supermicro", "0c9d92": "Asustek",
    "f02f74": "Asustek", "2c3ae8": "Hewlett Packard", "9457a5": "Hewlett Packard",
    "a0d37a": "Apple", "f0b0e7": "Apple", "6c8dc1": "Apple",
    "109add": "Dell", "b8ca3a": "Dell", "f8b156": "Dell",
}

MAC_ALEATOIRES = {"02004c", "02420a", "0242ac", "0a580a", "0a0027"}

OUI_CACHE = {}
OUI_CACHE_PATH = os.path.join(os.path.expanduser("~"), ".colanet_oui.json")
_OUI_LOCK = threading.Lock()

PREFS_PATH = os.path.join(os.path.expanduser("~"), ".colanet_prefs.json")


def charger_prefs():
    try:
        with open(PREFS_PATH, encoding="utf-8") as f:
            return json.load(f)
    except (OSError, ValueError):
        return {}


def sauver_prefs(prefs):
    try:
        with open(PREFS_PATH, "w", encoding="utf-8") as f:
            json.dump(prefs, f, ensure_ascii=False)
        return True
    except OSError:
        return False


# ══════════════════════════════════════════════════════════════════════════════
#  TERMINAL : PROFILS, HISTORIQUE ET HELPERS PURS
# ══════════════════════════════════════════════════════════════════════════════
# Fichier dédié (même patron JSON local que les préférences) pour ne pas être
# écrasé par l'enregistrement des réglages d'apparence. Aucun mot de passe
# n'y est jamais stocké : uniquement les paramètres de connexion ci-dessous.
TERM_CONFIG_PATH = os.path.join(os.path.expanduser("~"), ".colanet_terminal.json")
TERM_HISTORIQUE_MAX = 500
TERM_PROFILS_MAX = 100


def normaliser_profil_terminal(brut):
    """Valide/nettoie un profil de connexion terminal.

    Retourne un dict aux clés fixes ; lève ValueError avec un message
    affichable tel quel si un champ est invalide. Fonction pure (testable
    sans interface) : c'est elle qui garantit qu'aucun champ ne peut
    injecter une seconde commande via un retour à la ligne ou un séparateur
    shell dans l'hôte/l'utilisateur.
    """
    if not isinstance(brut, dict):
        raise ValueError("Profil invalide.")
    profil = {}
    for cle in ("nom", "protocole", "hote", "utilisateur", "cle",
                "commande_demarrage"):
        valeur = brut.get(cle, "")
        if valeur is None:
            valeur = ""
        if not isinstance(valeur, str):
            raise ValueError(f"Champ « {cle} » invalide.")
        valeur = valeur.strip()
        if any(ord(c) < 32 or ord(c) == 127 for c in valeur):
            raise ValueError(f"Champ « {cle} » : caractères de contrôle interdits.")
        profil[cle] = valeur
    profil["protocole"] = profil["protocole"].lower() or "ssh"
    if profil["protocole"] not in ("ssh", "telnet"):
        raise ValueError("Protocole invalide : choisis SSH ou Telnet.")
    if not profil["hote"]:
        raise ValueError("Indique l'hôte (nom ou adresse IP) du profil.")
    if len(profil["hote"]) > 255 or not re.fullmatch(
            r"[A-Za-z0-9._:\-\[\]]+", profil["hote"]):
        raise ValueError("Hôte invalide : lettres, chiffres, points, tirets, "
                         "deux-points et crochets (IPv6) uniquement.")
    if profil["utilisateur"] and not re.fullmatch(
            r"[A-Za-z0-9._\\\-]+", profil["utilisateur"]):
        raise ValueError("Utilisateur invalide.")
    if len(profil["cle"]) > 1024 or '"' in profil["cle"]:
        raise ValueError("Chemin de clé SSH invalide.")
    if len(profil["commande_demarrage"]) > 500:
        raise ValueError("Commande de démarrage trop longue (500 caractères max).")
    port_brut = brut.get("port", 22 if profil["protocole"] == "ssh" else 23)
    try:
        port = int(port_brut)
    except (TypeError, ValueError):
        raise ValueError("Port invalide : un nombre entre 1 et 65535 est attendu.")
    if not 1 <= port <= 65535:
        raise ValueError("Port invalide : un nombre entre 1 et 65535 est attendu.")
    profil["port"] = port
    if not profil["nom"]:
        profil["nom"] = f"{profil['protocole'].upper()} {profil['hote']}"
    profil["nom"] = profil["nom"][:60]
    # Ordre stable et aucune clé parasite (notamment aucun mot de passe).
    return {cle: profil[cle] for cle in
            ("nom", "protocole", "hote", "port", "utilisateur", "cle",
             "commande_demarrage")}


def _term_citer_argument(valeur, mode_shell):
    """Cite un argument pour le shell qui exécutera la commande construite."""
    valeur = str(valeur)
    if mode_shell == "powershell":
        # Sans guillemets quand c'est sûr : en PowerShell, 'ssh' en tête de
        # ligne serait lu comme une chaîne, pas comme une commande.
        if valeur and re.fullmatch(r"[A-Za-z0-9_@%+=:,./\\-]+", valeur):
            return valeur
        return "'" + valeur.replace("'", "''") + "'"
    if mode_shell == "cmd":
        if valeur and not re.search(r'[\s"&|<>^%]', valeur):
            return valeur
        return '"' + valeur.replace('"', '') + '"'
    return shlex.quote(valeur)


def construire_commande_connexion(profil, mode_shell="posix"):
    """Construit la commande SSH/Telnet d'un profil (fonction pure).

    mode_shell : "posix" (Linux/macOS/WSL), "cmd" ou "powershell" — il ne
    sert qu'à citer correctement les arguments (chemin de clé notamment).
    La commande de démarrage SSH est passée en commande distante avec -t,
    suivie d'un shell interactif pour garder la session ouverte ; pour
    Telnet, elle est envoyée par l'appelant une fois la connexion établie
    (le client intégré ne passe pas par un shell).
    """
    profil = normaliser_profil_terminal(profil)
    hote = profil["hote"]
    if profil["protocole"] == "telnet":
        hote_nu = hote[1:-1] if hote.startswith("[") and hote.endswith("]") else hote
        return f"telnet {hote_nu} {profil['port']}"
    destination = hote
    if ":" in hote and not hote.startswith("["):
        destination = f"[{hote}]"  # IPv6 littérale pour ssh
    if profil["utilisateur"]:
        destination = f"{profil['utilisateur']}@{destination}"
    args = ["ssh", "-p", str(profil["port"])]
    if profil["cle"]:
        args += ["-i", profil["cle"]]
    if profil["commande_demarrage"]:
        args.append("-t")
    args.append(destination)
    if profil["commande_demarrage"]:
        args.append(profil["commande_demarrage"] +
                    "; exec ${SHELL:-/bin/sh} -l")
    return " ".join(_term_citer_argument(a, mode_shell) for a in args)


# ══════════════════════════════════════════════════════════════════════════════
#  TERMINAL : MODE MULTI-MACHINES SSH (lot 3)
#  Envoi d'une même commande SSH sur plusieurs machines autorisées, en
#  parallèle. Fonctions pures ou isolables : validation des cibles,
#  construction des arguments ssh, exécution (runner injectable pour les
#  tests, faux ssh local), regroupement des résultats et journal local.
#  Sécurité : le client ssh du système est invoqué en liste d'arguments
#  (jamais via un shell local), avec BatchMode=yes — authentification par
#  clé/agent uniquement, aucun mot de passe demandé ni stocké — et la
#  vérification des clés d'hôte reste celle par défaut d'OpenSSH
#  (StrictHostKeyChecking n'est jamais désactivé : une clé inconnue ou
#  changée fait échouer la connexion, il faut d'abord se connecter une fois
#  manuellement depuis le terminal pour vérifier l'empreinte).
# ══════════════════════════════════════════════════════════════════════════════
TERM_MULTI_CIBLES_MAX = 100
TERM_MULTI_JOURNAL_MAX = 100
TERM_MULTI_SORTIE_MAX = 100000  # caractères conservés par flux et par machine
TERM_MULTI_STATUTS = ("ok", "echec", "timeout", "annule", "erreur")
TERM_MULTI_LIBELLES_STATUT = {
    "ok": "OK", "echec": "Échec", "timeout": "Délai dépassé",
    "annule": "Annulé", "erreur": "Erreur",
}


def normaliser_cible_multi(brut):
    """Valide/nettoie une cible du mode multi-machines. Pure.

    Réutilise la validation des profils (hôte/utilisateur sans séparateur
    shell ni retour à la ligne, port borné, aucune clé parasite type mot de
    passe) et ne conserve que les champs utiles à l'envoi SSH. La commande
    de démarrage d'un profil n'est pas reprise : en multi-machines, seule
    la commande saisie pour l'envoi est exécutée."""
    if not isinstance(brut, dict):
        raise ValueError("Cible invalide.")
    profil = normaliser_profil_terminal({
        "nom": brut.get("nom", ""), "protocole": "ssh",
        "hote": brut.get("hote", ""), "port": brut.get("port", 22),
        "utilisateur": brut.get("utilisateur", ""),
        "cle": brut.get("cle", ""), "commande_demarrage": ""})
    # Une destination commençant par « - » serait lue comme une option par
    # ssh : on la refuse plutôt que de compter sur un « -- » non portable.
    if profil["hote"].startswith("-") or profil["utilisateur"].startswith("-"):
        raise ValueError("Hôte/utilisateur invalide : ne doit pas commencer "
                         "par un tiret.")
    source = str(brut.get("source", "manuel") or "manuel").strip().lower()
    if source not in ("appareil", "profil", "manuel"):
        source = "manuel"
    return {"nom": profil["nom"], "hote": profil["hote"],
            "port": profil["port"], "utilisateur": profil["utilisateur"],
            "cle": profil["cle"], "source": source}


def libelle_cible_multi(cible):
    """Libellé affichable d'une cible : nom, destination et port. Pure."""
    cible = normaliser_cible_multi(cible)
    destination = cible["hote"]
    if cible["utilisateur"]:
        destination = f"{cible['utilisateur']}@{destination}"
    return f"{cible['nom']} — {destination}:{cible['port']}"


def valider_commande_multi(commande):
    """Commande multi-machines nettoyée, ou ValueError affichable. Pure."""
    if not isinstance(commande, str):
        raise ValueError("Commande invalide.")
    commande = commande.strip()
    if not commande:
        raise ValueError("Saisis la commande à envoyer aux machines.")
    if len(commande) > 2000:
        raise ValueError("Commande trop longue (2000 caractères max).")
    if any((ord(c) < 32 and c != "\t") or ord(c) == 127 for c in commande):
        raise ValueError("Commande invalide : caractères de contrôle interdits "
                         "(une seule ligne).")
    return commande


def construire_arguments_ssh_multi(cible, commande, timeout_connexion=10,
                                   executable="ssh"):
    """Arguments du client ssh pour une cible (fonction pure).

    Liste d'arguments destinée à subprocess sans shell local : la commande
    distante est un seul argument, interprétée par le shell de la machine
    distante comme dans un ssh manuel. BatchMode=yes interdit toute demande
    interactive (mot de passe, confirmation de clé) : clé ou agent SSH
    uniquement, et clé d'hôte déjà connue/vérifiée."""
    cible = normaliser_cible_multi(cible)
    commande = valider_commande_multi(commande)
    try:
        timeout_connexion = int(timeout_connexion)
    except (TypeError, ValueError):
        raise ValueError("Délai de connexion invalide.")
    if not 1 <= timeout_connexion <= 120:
        raise ValueError("Délai de connexion : entre 1 et 120 secondes.")
    destination = cible["hote"]
    if ":" in destination and not destination.startswith("["):
        destination = f"[{destination}]"  # IPv6 littérale pour ssh
    if cible["utilisateur"]:
        destination = f"{cible['utilisateur']}@{destination}"
    args = [str(executable or "ssh"), "-p", str(cible["port"]),
            "-o", "BatchMode=yes",
            "-o", f"ConnectTimeout={timeout_connexion}",
            "-o", "ServerAliveInterval=15",
            "-o", "ServerAliveCountMax=2"]
    if cible["cle"]:
        args += ["-i", cible["cle"]]
    args += [destination, commande]
    return args


def alerte_commande_multi(commande):
    """Alerte garde-fou (lot 2) pour une commande multi-machines, ou None.

    Le shell distant est inconnu (POSIX le plus souvent, parfois cmd ou
    PowerShell sur un serveur OpenSSH Windows) : on applique les trois
    analyseurs du lot 2 et on retient la première alerte. Pure."""
    for mode in ("posix", "powershell", "cmd"):
        alerte = analyser_commande_destructrice(commande, mode)
        if alerte is not None:
            return {**alerte, "mode": mode}
    return None


def texte_confirmation_multi(cibles, commande, alerte=None):
    """Récapitulatif exact affiché avant tout envoi multi-machines. Pure."""
    cibles = [normaliser_cible_multi(c) for c in cibles]
    commande = valider_commande_multi(commande)
    lignes = [f"Envoyer cette commande sur {len(cibles)} machine(s) ?",
              "", "Commande exacte :", f"    {commande}", "", "Cibles :"]
    lignes += [f"  • {libelle_cible_multi(c)}" for c in cibles]
    lignes += ["",
               "Authentification par clé/agent SSH uniquement (aucun mot de "
               "passe ne sera demandé). N'envoie que sur tes propres "
               "machines ou celles que tu es autorisé à administrer."]
    if alerte:
        lignes += ["",
                   f"⚠ Commande destructrice détectée : {alerte['risque']}",
                   alerte["explication"],
                   "Elle sera exécutée sur TOUTES les cibles ci-dessus."]
    return "\n".join(lignes)


def _tronquer_sortie_multi(texte):
    texte = texte or ""
    if len(texte) > TERM_MULTI_SORTIE_MAX:
        return (texte[:TERM_MULTI_SORTIE_MAX] +
                "\n[… sortie tronquée par ColaNet …]\n")
    return texte


def _resultat_multi(cible, statut, code_retour=None, duree=0.0,
                    stdout="", stderr="", erreur=""):
    if statut not in TERM_MULTI_STATUTS:
        statut = "erreur"
    return {"cible": cible, "statut": statut, "code_retour": code_retour,
            "duree": round(max(0.0, float(duree or 0.0)), 3),
            "stdout": _tronquer_sortie_multi(stdout),
            "stderr": _tronquer_sortie_multi(stderr),
            "erreur": str(erreur or "")}


def _executer_ssh_multi_une(cible, commande, timeout_connexion,
                            timeout_global, annulation, executable):
    """Exécute ssh sur une cible (runner par défaut, sans shell local).

    Lève FileNotFoundError si le client ssh est introuvable ; les autres
    issues sont retournées en dict résultat. L'annulation et le délai
    global tuent le processus ssh en cours."""
    args = construire_arguments_ssh_multi(cible, commande, timeout_connexion,
                                          executable)
    debut = time.monotonic()
    proc = subprocess.Popen(
        args, stdin=subprocess.DEVNULL, stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        # Groupe de processus dédié sous POSIX : à l'annulation/au délai
        # dépassé, on tue aussi les éventuels enfants de ssh (ProxyCommand…)
        # qui garderaient les pipes ouverts.
        start_new_session=(os.name == "posix"),
        creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
    statut_force = None
    while True:
        reste = timeout_global - (time.monotonic() - debut)
        if annulation is not None and annulation.is_set():
            statut_force = "annule"
            break
        if reste <= 0:
            statut_force = "timeout"
            break
        try:
            sortie, erreurs = proc.communicate(timeout=min(0.1, reste))
            break
        except subprocess.TimeoutExpired:
            continue
    if statut_force is not None:
        try:
            if os.name == "posix":
                os.killpg(proc.pid, signal.SIGKILL)
            else:
                proc.kill()
        except OSError:
            try:
                proc.kill()
            except OSError:
                pass
        try:
            sortie, erreurs = proc.communicate(timeout=2)
        except subprocess.TimeoutExpired:
            sortie, erreurs = b"", b""
        return _resultat_multi(
            cible, statut_force, None, time.monotonic() - debut,
            sortie.decode("utf-8", errors="replace"),
            erreurs.decode("utf-8", errors="replace"),
            "Annulé par l'utilisateur." if statut_force == "annule"
            else f"Délai global de {timeout_global:g} s dépassé.")
    code = proc.returncode
    return _resultat_multi(
        cible, "ok" if code == 0 else "echec", code,
        time.monotonic() - debut,
        sortie.decode("utf-8", errors="replace"),
        erreurs.decode("utf-8", errors="replace"))


def executer_multi_ssh(cibles, commande, concurrence=5, timeout_connexion=10,
                       timeout_global=60, annulation=None, runner=None,
                       progression=None, executable=None):
    """Exécute la commande sur toutes les cibles, en parallèle borné.

    Retourne la liste des résultats dans l'ordre des cibles. `runner`
    injectable pour les tests : runner(cible, commande, timeout_connexion,
    timeout_global, annulation) -> dict résultat partiel. `progression`
    (optionnel) est appelé depuis les threads workers à chaque résultat :
    à l'appelant de repasser dans le fil UI (Tk n'est pas thread-safe)."""
    cibles = [normaliser_cible_multi(c) for c in (cibles or [])]
    if not cibles:
        raise ValueError("Sélectionne au moins une machine cible.")
    if len(cibles) > TERM_MULTI_CIBLES_MAX:
        raise ValueError(f"Trop de cibles ({TERM_MULTI_CIBLES_MAX} max).")
    commande = valider_commande_multi(commande)
    try:
        concurrence = int(concurrence)
        timeout_global = float(timeout_global)
    except (TypeError, ValueError):
        raise ValueError("Paramètres d'exécution invalides.")
    if not 1 <= concurrence <= 20:
        raise ValueError("Concurrence : entre 1 et 20 machines à la fois.")
    if not 1 <= timeout_global <= 3600:
        raise ValueError("Délai global par machine : entre 1 et 3600 secondes.")
    # Valide aussi le délai de connexion avant de lancer quoi que ce soit.
    construire_arguments_ssh_multi(cibles[0], commande, timeout_connexion)
    if runner is None:
        chemin_ssh = executable or shutil.which("ssh")
        if not chemin_ssh:
            message = ("Client SSH introuvable sur ce poste. Sous Windows, "
                       "installe « Client OpenSSH » (Paramètres > "
                       "Applications > Fonctionnalités facultatives), puis "
                       "relance ColaNet.")
            return [_resultat_multi(c, "erreur", None, 0.0, "", "", message)
                    for c in cibles]

        def runner(cible, cmd, t_conn, t_global, annul):
            return _executer_ssh_multi_une(cible, cmd, t_conn, t_global,
                                           annul, chemin_ssh)

    resultats = [None] * len(cibles)
    semaphore = threading.Semaphore(concurrence)

    def travail(index, cible):
        debut = time.monotonic()
        # Attente d'un créneau, réactive à l'annulation.
        while not semaphore.acquire(timeout=0.1):
            if annulation is not None and annulation.is_set():
                resultats[index] = _resultat_multi(
                    cible, "annule", None, time.monotonic() - debut,
                    erreur="Annulé avant le lancement.")
                _notifier(index)
                return
        try:
            if annulation is not None and annulation.is_set():
                resultats[index] = _resultat_multi(
                    cible, "annule", None, time.monotonic() - debut,
                    erreur="Annulé avant le lancement.")
                return
            try:
                brut = runner(cible, commande, timeout_connexion,
                              timeout_global, annulation) or {}
                statut = brut.get("statut")
                if statut not in TERM_MULTI_STATUTS:
                    code = brut.get("code_retour")
                    statut = "ok" if code == 0 else "echec"
                resultats[index] = _resultat_multi(
                    cible, statut, brut.get("code_retour"),
                    brut.get("duree", time.monotonic() - debut),
                    brut.get("stdout", ""), brut.get("stderr", ""),
                    brut.get("erreur", ""))
            except FileNotFoundError:
                resultats[index] = _resultat_multi(
                    cible, "erreur", None, time.monotonic() - debut,
                    erreur="Client SSH introuvable sur ce poste. Sous "
                           "Windows, installe « Client OpenSSH » "
                           "(Paramètres > Applications > Fonctionnalités "
                           "facultatives), puis relance ColaNet.")
            except Exception as e:  # un échec machine n'arrête pas les autres
                resultats[index] = _resultat_multi(
                    cible, "erreur", None, time.monotonic() - debut,
                    erreur=f"{type(e).__name__}: {e}")
        finally:
            semaphore.release()
            _notifier(index)

    def _notifier(index):
        if progression is not None:
            try:
                progression(index, resultats[index])
            except Exception:
                pass

    fils = [threading.Thread(target=travail, args=(i, c), daemon=True)
            for i, c in enumerate(cibles)]
    for fil in fils:
        fil.start()
    for fil in fils:
        fil.join()
    return resultats


def resume_resultats_multi(resultats):
    """Compteurs par statut + total. Pure."""
    resume = {statut: 0 for statut in TERM_MULTI_STATUTS}
    for resultat in resultats or []:
        statut = (resultat or {}).get("statut")
        if statut in resume:
            resume[statut] += 1
    resume["total"] = sum(resume[s] for s in TERM_MULTI_STATUTS)
    return resume


def formater_rapport_multi(commande, resultats, moment=None):
    """Rapport texte regroupé par machine, pour l'affichage et l'export."""
    moment = moment or datetime.datetime.now()
    resume = resume_resultats_multi(resultats)
    lignes = ["ColaNet — envoi multi-machines SSH",
              f"Le {moment.strftime('%d/%m/%Y à %H:%M:%S')}",
              f"Commande : {commande}",
              f"Résumé : {resume['ok']} réussite(s), {resume['echec']} "
              f"échec(s), {resume['timeout']} délai(s) dépassé(s), "
              f"{resume['annule']} annulé(s), {resume['erreur']} erreur(s) "
              f"sur {resume['total']} machine(s).",
              "=" * 60]
    for resultat in resultats or []:
        cible = resultat.get("cible") or {}
        try:
            libelle = libelle_cible_multi(cible)
        except ValueError:
            libelle = str(cible.get("nom") or cible.get("hote") or "?")
        statut = TERM_MULTI_LIBELLES_STATUT.get(resultat.get("statut"),
                                                str(resultat.get("statut")))
        code = resultat.get("code_retour")
        lignes += ["", f"===== {libelle} =====",
                   f"Statut : {statut}"
                   + (f" (code {code})" if code is not None else "")
                   + f" · durée {float(resultat.get('duree') or 0):.1f} s"]
        if resultat.get("erreur"):
            lignes.append(f"Erreur : {resultat['erreur']}")
        lignes.append("--- sortie standard ---")
        lignes.append((resultat.get("stdout") or "").rstrip()
                      or "(aucune sortie)")
        if (resultat.get("stderr") or "").strip():
            lignes.append("--- sortie d'erreur ---")
            lignes.append(resultat["stderr"].rstrip())
    return "\n".join(lignes) + "\n"


def normaliser_entree_journal_multi(brut):
    """Entrée de journal multi-machines nettoyée. Pure.

    Métadonnées uniquement : date, commande, cibles et statut/durée par
    machine. La sortie complète n'est jamais journalisée (elle ne part que
    dans l'export manuel du rapport), et aucun mot de passe n'existe dans
    ce mode."""
    if not isinstance(brut, dict):
        raise ValueError("Entrée de journal invalide.")
    date = str(brut.get("date") or "").strip()[:40]
    if not date:
        date = datetime.datetime.now().isoformat(timespec="seconds")
    commande = valider_commande_multi(brut.get("commande") or "")
    cibles = []
    for brut_cible in (brut.get("cibles") or [])[:TERM_MULTI_CIBLES_MAX]:
        if not isinstance(brut_cible, dict):
            continue
        try:
            cible = normaliser_cible_multi(brut_cible)
        except ValueError:
            continue
        statut = brut_cible.get("statut")
        if statut not in TERM_MULTI_STATUTS:
            statut = "erreur"
        code = brut_cible.get("code_retour")
        try:
            code = int(code) if code is not None else None
        except (TypeError, ValueError):
            code = None
        try:
            duree = round(max(0.0, float(brut_cible.get("duree") or 0.0)), 3)
        except (TypeError, ValueError):
            duree = 0.0
        cibles.append({"nom": cible["nom"], "hote": cible["hote"],
                       "port": cible["port"],
                       "utilisateur": cible["utilisateur"],
                       "statut": statut, "code_retour": code,
                       "duree": duree})
    resume = resume_resultats_multi(
        [{"statut": c["statut"]} for c in cibles])
    return {"date": date, "commande": commande, "cibles": cibles,
            "resume": resume}


def entree_journal_multi(commande, resultats, moment=None):
    """Entrée de journal (métadonnées seules) depuis des résultats."""
    moment = moment or datetime.datetime.now()
    return normaliser_entree_journal_multi({
        "date": moment.isoformat(timespec="seconds"),
        "commande": commande,
        "cibles": [{**(r.get("cible") or {}), "statut": r.get("statut"),
                    "code_retour": r.get("code_retour"),
                    "duree": r.get("duree")} for r in (resultats or [])]})


def ajouter_journal_multi(journal, entree, maximum=TERM_MULTI_JOURNAL_MAX):
    """Nouveau journal borné après ajout d'une entrée. Pure."""
    entrees = []
    for brut in journal or []:
        try:
            entrees.append(normaliser_entree_journal_multi(brut))
        except ValueError:
            continue
    entrees.append(normaliser_entree_journal_multi(entree))
    return entrees[-maximum:] if maximum > 0 else entrees


def positions_recherche_terminal(texte, requete):
    """Positions (début, fin) en caractères de toutes les occurrences
    insensibles à la casse, sans chevauchement. Fonction pure."""
    if not texte or not requete:
        return []
    foin = texte.lower()
    aiguille = requete.lower()
    positions = []
    debut = 0
    while True:
        idx = foin.find(aiguille, debut)
        if idx == -1:
            return positions
        positions.append((idx, idx + len(aiguille)))
        debut = idx + len(aiguille)


def ajouter_historique_terminal(historique, commande, maximum=TERM_HISTORIQUE_MAX):
    """Nouvel historique après ajout d'une commande (fonction pure) :
    ignore le vide, dédoublonne les répétitions consécutives, borne la taille."""
    commande = (commande or "").strip()
    hist = [c for c in (historique or []) if isinstance(c, str) and c.strip()]
    if commande and (not hist or hist[-1] != commande):
        hist.append(commande)
    return hist[-maximum:] if maximum > 0 else hist


def nom_fichier_export_terminal(titre, moment=None):
    """Nom de fichier horodaté et sûr pour l'export d'une session."""
    moment = moment or datetime.datetime.now()
    base = re.sub(r"[^A-Za-z0-9._-]+", "-", (titre or "terminal").strip())
    base = base.strip("-.")[:40] or "terminal"
    return f"colanet-{base}-{moment.strftime('%Y%m%d-%H%M%S')}.log"


def charger_config_terminal():
    """Profils + historique + réglages du terminal, nettoyés à la lecture."""
    config = {"profils": [], "historique": [], "garde_fous": True,
              "journal_multi": [], "plein_ecran": True}
    try:
        with open(TERM_CONFIG_PATH, encoding="utf-8") as f:
            data = json.load(f)
    except (OSError, ValueError):
        return config
    if not isinstance(data, dict):
        return config
    for brut in data.get("profils", [])[:TERM_PROFILS_MAX]:
        try:
            config["profils"].append(normaliser_profil_terminal(brut))
        except ValueError:
            continue
    hist = data.get("historique", [])
    if isinstance(hist, list):
        config["historique"] = ajouter_historique_terminal(
            [c for c in hist if isinstance(c, str)], "")
    # Garde-fous sur les commandes destructrices : actifs par défaut, seul
    # un False explicite (mode expert choisi par l'utilisateur) les coupe.
    config["garde_fous"] = data.get("garde_fous", True) is not False
    # Émulateur plein écran (lot 4) : actif par défaut, seul un False
    # explicite (interrupteur de repli décoché par l'utilisateur) le coupe
    # et revient au rendu historique qui filtre les séquences de curseur.
    config["plein_ecran"] = data.get("plein_ecran", True) is not False
    # Journal des envois multi-machines (lot 3) : métadonnées uniquement,
    # borné, nettoyé à la lecture comme le reste.
    journal = data.get("journal_multi", [])
    if isinstance(journal, list):
        for brut in journal[-TERM_MULTI_JOURNAL_MAX:]:
            try:
                config["journal_multi"].append(
                    normaliser_entree_journal_multi(brut))
            except ValueError:
                continue
    return config


def sauver_config_terminal(config):
    """Écriture atomique (fichier temporaire + remplacement) pour ne pas
    perdre profils/historique si l'app se ferme pendant l'écriture."""
    try:
        profils = []
        for brut in (config.get("profils") or [])[:TERM_PROFILS_MAX]:
            try:
                profils.append(normaliser_profil_terminal(brut))
            except ValueError:
                continue
        journal = []
        for brut in (config.get("journal_multi") or [])[-TERM_MULTI_JOURNAL_MAX:]:
            try:
                journal.append(normaliser_entree_journal_multi(brut))
            except ValueError:
                continue
        data = {"profils": profils,
                "historique": ajouter_historique_terminal(
                    config.get("historique") or [], ""),
                "garde_fous": config.get("garde_fous", True) is not False,
                "plein_ecran": config.get("plein_ecran", True) is not False,
                "journal_multi": journal}
        dossier = os.path.dirname(TERM_CONFIG_PATH) or "."
        fd, temporaire = tempfile.mkstemp(prefix=".colanet_terminal-",
                                          dir=dossier)
        try:
            with os.fdopen(fd, "w", encoding="utf-8") as f:
                json.dump(data, f, ensure_ascii=False, indent=2)
            try:
                os.chmod(temporaire, 0o600)
            except OSError:
                pass
            os.replace(temporaire, TERM_CONFIG_PATH)
        except BaseException:
            try:
                os.remove(temporaire)
            except OSError:
                pass
            raise
        return True
    except OSError:
        return False


# ══════════════════════════════════════════════════════════════════════════════
#  TERMINAL : DIAGNOSTICS PRÉDÉFINIS, ASSISTANT, ERREURS, GARDE-FOUS (lot 2)
#  Toutes les fonctions de cette section sont pures ou isolables : la
#  génération des commandes, l'interprétation du diagnostic Internet, la
#  détection des marqueurs d'erreur et la classification des commandes
#  destructrices se testent sans interface et sans réseau (les tests réseau
#  réels de l'assistant sont injectables, voir executer_diagnostic_internet).
# ══════════════════════════════════════════════════════════════════════════════

# IP publique de référence pour les tests de connectivité (résolveur DNS
# public de Cloudflare, répond au ping et au TCP 443). Constante unique pour
# que les diagnostics, l'assistant et la doc parlent de la même cible.
TERM_IP_REFERENCE = "1.1.1.1"
TERM_DOMAINE_REFERENCE = "example.com"


def _term_ip_valide(valeur):
    try:
        return str(ipaddress.ip_address(str(valeur).strip()))
    except ValueError:
        return ""


def extraire_passerelle_ipconfig(texte):
    """Passerelle par défaut depuis une sortie ipconfig (FR ou EN). Pure."""
    for ligne in (texte or "").splitlines():
        if re.search(r"(passerelle par d[ée]faut|default gateway)", ligne, re.I):
            for candidat in re.findall(r"\d+\.\d+\.\d+\.\d+", ligne):
                ip = _term_ip_valide(candidat)
                if ip and not ip.startswith("0."):
                    return ip
    return ""


def extraire_dns_ipconfig(texte):
    """Premier serveur DNS IPv4 depuis une sortie ipconfig (FR ou EN).
    Les lignes suivantes indentées listent les DNS secondaires : on prend
    le premier trouvé après l'étiquette, puis on s'arrête."""
    lignes = (texte or "").splitlines()
    for i, ligne in enumerate(lignes):
        if re.search(r"(serveurs? dns|dns servers?)", ligne, re.I):
            for suite in lignes[i:i + 4]:
                for candidat in re.findall(r"\d+\.\d+\.\d+\.\d+", suite):
                    ip = _term_ip_valide(candidat)
                    if ip and not ip.startswith("0."):
                        return ip
                # Une nouvelle étiquette (avec « : ») clôt la liste DNS.
                if suite is not ligne and ":" in suite:
                    break
    return ""


def extraire_passerelle_route_proc(texte):
    """Passerelle par défaut depuis /proc/net/route (Linux). Pure.
    La route par défaut a Destination=00000000 ; la passerelle est en
    hexadécimal petit-boutiste (ex. 0101A8C0 -> 192.168.1.1)."""
    for ligne in (texte or "").splitlines()[1:]:
        champs = ligne.split()
        if len(champs) >= 3 and champs[1] == "00000000" and champs[2] != "00000000":
            try:
                octets = bytes.fromhex(champs[2])
            except ValueError:
                continue
            if len(octets) == 4:
                return ".".join(str(b) for b in reversed(octets))
    return ""


def extraire_passerelle_route_macos(texte):
    """Passerelle depuis « route -n get default » (macOS). Pure."""
    m = re.search(r"gateway:\s*(\d+\.\d+\.\d+\.\d+)", texte or "")
    return _term_ip_valide(m.group(1)) if m else ""


def extraire_dns_resolv_conf(texte):
    """Premier nameserver IPv4 d'un /etc/resolv.conf. Pure."""
    for ligne in (texte or "").splitlines():
        m = re.match(r"\s*nameserver\s+(\d+\.\d+\.\d+\.\d+)", ligne)
        if m:
            ip = _term_ip_valide(m.group(1))
            if ip:
                return ip
    return ""


def detecter_contexte_reseau():
    """Passerelle, DNS et IP locale connus de ce poste (best effort).

    Sert à préremplir les diagnostics et l'assistant. Ne lève jamais :
    chaque champ vaut "" si l'info n'a pas pu être lue. Aucune connexion
    réseau n'est ouverte (lecture de fichiers / utilitaires locaux ;
    ip_locale() ne fait qu'un connect() UDP sans envoi)."""
    contexte = {"passerelle": "", "dns": "", "ip_locale": ""}
    try:
        contexte["ip_locale"] = ip_locale()
    except Exception:
        pass
    try:
        if sys.platform == "win32":
            txt = subprocess.run(
                ["ipconfig", "/all"], capture_output=True, text=True,
                timeout=5, errors="replace",
                creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0)).stdout
            contexte["passerelle"] = extraire_passerelle_ipconfig(txt)
            contexte["dns"] = extraire_dns_ipconfig(txt)
        elif sys.platform == "darwin":
            txt = subprocess.run(["route", "-n", "get", "default"],
                                 capture_output=True, text=True, timeout=5,
                                 errors="replace").stdout
            contexte["passerelle"] = extraire_passerelle_route_macos(txt)
            try:
                with open("/etc/resolv.conf", encoding="utf-8",
                          errors="replace") as f:
                    contexte["dns"] = extraire_dns_resolv_conf(f.read())
            except OSError:
                pass
        else:
            try:
                with open("/proc/net/route", encoding="utf-8",
                          errors="replace") as f:
                    contexte["passerelle"] = extraire_passerelle_route_proc(f.read())
            except OSError:
                pass
            try:
                with open("/etc/resolv.conf", encoding="utf-8",
                          errors="replace") as f:
                    contexte["dns"] = extraire_dns_resolv_conf(f.read())
            except OSError:
                pass
    except (OSError, subprocess.SubprocessError):
        pass
    if not contexte["dns"]:
        # Sur la plupart des box, la passerelle fait aussi office de DNS.
        contexte["dns"] = contexte["passerelle"]
    return contexte


def diagnostics_terminal(mode, contexte=None):
    """Catalogue des diagnostics prédéfinis pour un shell donné. Pure.

    mode : "posix" (Linux), "darwin" (macOS), "wsl", "cmd" ou
    "powershell". contexte : dict optionnel {passerelle, dns, ip_locale}
    pour préremplir les cibles. Chaque diagnostic : id, titre,
    explication (langage simple) et commande prête à exécuter. Si la
    passerelle est inconnue, le diagnostic correspondant est quand même
    proposé mais sans commande (commande=None) pour que l'UI explique
    pourquoi il est indisponible au lieu de lancer une cible inventée."""
    contexte = contexte or {}
    passerelle = _term_ip_valide(contexte.get("passerelle", ""))
    dns = _term_ip_valide(contexte.get("dns", ""))
    ref = TERM_IP_REFERENCE
    domaine = TERM_DOMAINE_REFERENCE
    windows = mode in ("cmd", "powershell")

    def ping(cible):
        return f"ping -n 4 {cible}" if windows else f"ping -c 4 {cible}"

    if mode == "powershell":
        cmd_dns = f"Resolve-DnsName {domaine}" + (f" -Server {dns}" if dns else "")
        cmd_routes = "Get-NetRoute -AddressFamily IPv4 | Sort-Object RouteMetric"
        cmd_config = "Get-NetIPConfiguration"
        cmd_connexions = ("Get-NetTCPConnection -State Listen | "
                          "Sort-Object LocalPort | Format-Table -AutoSize")
        cmd_arp = "arp -a"
        cmd_trace = f"tracert -d -h 15 {ref}"
    elif mode == "cmd":
        cmd_dns = f"nslookup {domaine}" + (f" {dns}" if dns else "")
        cmd_routes = "route print -4"
        cmd_config = "ipconfig /all"
        cmd_connexions = "netstat -ano"
        cmd_arp = "arp -a"
        cmd_trace = f"tracert -d -h 15 {ref}"
    elif mode == "darwin":
        cmd_dns = f"nslookup {domaine}" + (f" {dns}" if dns else "")
        cmd_routes = "netstat -rn -f inet"
        cmd_config = "ifconfig"
        cmd_connexions = "netstat -an -p tcp"
        cmd_arp = "arp -a"
        cmd_trace = f"traceroute -m 15 {ref}"
    else:  # posix / wsl
        cmd_dns = f"getent hosts {domaine} || nslookup {domaine}" + (
            f" {dns}" if dns else "")
        cmd_routes = "ip route"
        cmd_config = "ip -brief address"
        cmd_connexions = "ss -tuln"
        cmd_arp = "ip neigh"
        cmd_trace = f"traceroute -m 15 {ref}"

    catalogue = [
        {"id": "ping_passerelle",
         "titre": "Ping de la passerelle (ta box)",
         "explication": "Vérifie que ton ordinateur arrive à parler à ta box "
                        "ou à ton routeur, le premier maillon du réseau local.",
         "commande": ping(passerelle) if passerelle else None,
         "indisponible": "Passerelle non détectée sur ce poste."},
        {"id": "ping_internet",
         "titre": f"Ping d'une IP publique ({ref})",
         "explication": "Vérifie que ta connexion atteint Internet, sans "
                        "passer par les noms de domaine (DNS).",
         "commande": ping(ref)},
        {"id": "dns",
         "titre": f"Test de résolution DNS ({domaine})",
         "explication": "Vérifie que les noms de sites sont bien traduits en "
                        "adresses IP. Si le ping Internet marche mais pas "
                        "celui-ci, c'est le DNS qui est en cause.",
         "commande": cmd_dns},
        {"id": "traceroute",
         "titre": f"Traceroute vers {ref}",
         "explication": "Montre le chemin suivi pour sortir de chez toi, "
                        "étape par étape, et où ça s'arrête si ça bloque. "
                        "Peut prendre une trentaine de secondes.",
         "commande": cmd_trace},
        {"id": "config_ip",
         "titre": "Configuration IP de ce poste",
         "explication": "Affiche les adresses IP, masques et passerelles de "
                        "tes interfaces réseau.",
         "commande": cmd_config},
        {"id": "routes",
         "titre": "Table de routage",
         "explication": "Montre par où ce poste envoie son trafic, et quelle "
                        "passerelle il utilise pour Internet.",
         "commande": cmd_routes},
        {"id": "arp",
         "titre": "Table ARP (voisins du réseau local)",
         "explication": "Liste les appareils du réseau local déjà connus de "
                        "ce poste, avec leur adresse MAC.",
         "commande": cmd_arp},
        {"id": "connexions",
         "titre": "Ports en écoute sur ce poste",
         "explication": "Liste les services qui attendent des connexions sur "
                        "cet ordinateur (serveurs locaux, partages…).",
         "commande": cmd_connexions},
    ]
    for diag in catalogue:
        diag.setdefault("indisponible", "")
    return catalogue


# ── Assistant « Internet ne marche pas » ─────────────────────────────────────
# Étapes dans l'ordre du parcours. Chaque test renvoie (état, détail) où
# état vaut True (OK), False (échec) ou None (non testé / inconnu / annulé).
ETAPES_DIAGNOSTIC_INTERNET = (
    ("interface", "Interface et adresse IP locale"),
    ("passerelle", "Joignabilité de la passerelle (ta box)"),
    ("dns", "Résolution DNS (noms de sites)"),
    ("internet", "Connectivité IP vers Internet"),
    ("https", "Accès HTTPS à un site de référence"),
)


def interpreter_diagnostic_internet(resultats):
    """Verdict en langage simple à partir des résultats des étapes. Pure.

    resultats : dict {id_etape: True/False/None}. Retourne un dict
    {niveau: "ok"|"alerte"|"erreur"|"inconnu", titre, cause, conseils,
    etape_bloquante}. L'ordre des règles suit la chaîne réelle : un échec
    en amont explique les échecs en aval, on ne reproche donc jamais au
    DNS ce qui vient de la box."""
    r = {cle: (resultats or {}).get(cle) for cle, _ in ETAPES_DIAGNOSTIC_INTERNET}

    def verdict(niveau, titre, cause, conseils, etape=None):
        return {"niveau": niveau, "titre": titre, "cause": cause,
                "conseils": conseils, "etape_bloquante": etape}

    if r["interface"] is False:
        return verdict(
            "erreur", "Ce poste n'a pas d'adresse IP locale",
            "L'ordinateur n'est connecté à aucun réseau utilisable (Wi-Fi "
            "coupé, câble débranché, mode avion, ou la box ne lui a pas "
            "donné d'adresse).",
            ["Vérifie que le Wi-Fi est activé et connecté à ta box, ou que "
             "le câble Ethernet est bien branché.",
             "Désactive le mode avion et tout VPN le temps du test.",
             "Redémarre la box, attends 2 minutes, puis relance ce diagnostic."],
            "interface")
    if r["passerelle"] is False:
        return verdict(
            "erreur", "La box est injoignable depuis ce poste",
            "L'ordinateur a une adresse IP, mais il n'arrive pas à parler à "
            "ta box/ton routeur : le problème est dans le réseau local "
            "(Wi-Fi trop loin ou instable, box plantée, mauvais réseau).",
            ["Rapproche-toi de la box ou branche un câble Ethernet pour tester.",
             "Vérifie que tu es bien sur ton Wi-Fi, pas sur un réseau voisin "
             "ou un réseau invité isolé.",
             "Redémarre la box (débranche 10 secondes), attends qu'elle ait "
             "fini de démarrer, puis relance ce diagnostic."],
            "passerelle")
    if r["internet"] is False:
        return verdict(
            "erreur", "La box répond, mais Internet ne répond pas",
            "Le réseau local fonctionne, mais le trafic ne sort pas vers "
            "Internet : ligne/box sans synchronisation, panne chez le "
            "fournisseur, ou box à redémarrer.",
            ["Regarde les voyants de la box : un voyant Internet/DSL rouge ou "
             "clignotant indique un problème de ligne.",
             "Redémarre la box et attends 2 à 5 minutes avant de retester.",
             "Si ça persiste, vérifie s'il y a une panne connue chez ton "
             "fournisseur d'accès, puis contacte son assistance."],
            "internet")
    if r["dns"] is False:
        return verdict(
            "alerte", "Internet répond, mais pas le DNS",
            "Les adresses IP sont joignables, mais les noms de sites ne sont "
            "pas traduits en adresses : c'est le serveur DNS (souvent celui "
            "de la box) qui ne répond pas. Les sites semblent « introuvables ».",
            ["Redémarre la box : son relais DNS est une cause fréquente.",
             "Tu peux essayer un DNS public (1.1.1.1 ou 8.8.8.8) dans les "
             "réglages réseau de ce poste ou de la box.",
             "Vide le cache DNS du poste, puis relance ce diagnostic."],
            "dns")
    if r["https"] is False:
        return verdict(
            "alerte", "Le réseau répond, mais pas le HTTPS",
            "DNS et connectivité IP sont bons, mais l'accès chiffré à un "
            "site de référence échoue : portail captif (Wi-Fi d'hôtel/"
            "aéroport), pare-feu, antivirus, VPN ou horloge du poste fausse.",
            ["Ouvre un navigateur : si une page de connexion du Wi-Fi "
             "s'affiche, c'est un portail captif, connecte-toi dessus.",
             "Vérifie que la date et l'heure du poste sont correctes "
             "(le HTTPS échoue si l'horloge est très fausse).",
             "Désactive temporairement VPN et antivirus pour tester, puis "
             "relance ce diagnostic."],
            "https")
    if all(r[cle] is True for cle, _ in ETAPES_DIAGNOSTIC_INTERNET):
        return verdict(
            "ok", "La connexion Internet fonctionne",
            "Toutes les étapes répondent : réseau local, box, DNS, Internet "
            "et HTTPS. Le problème vient probablement d'une application ou "
            "d'un site précis, pas de la connexion.",
            ["Ferme et relance l'application qui pose problème.",
             "Essaie un autre site ou un autre navigateur pour comparer.",
             "Si seul un service est en panne, c'est peut-être lui qui est "
             "indisponible."])
    return verdict(
        "inconnu", "Diagnostic incomplet",
        "Certaines étapes n'ont pas pu être testées (annulation, cible "
        "inconnue ou résultat indéterminé), donc impossible de conclure "
        "proprement.",
        ["Relance le diagnostic en le laissant aller jusqu'au bout.",
         "Si une étape reste indéterminée, lance le diagnostic prédéfini "
         "correspondant dans le terminal pour voir le détail."])


def _ping_hote(hote, timeout=2.0):
    """Un ping système vers hote ; True si réponse. Aucun shell impliqué."""
    if sys.platform == "win32":
        cmd = ["ping", "-n", "1", "-w", str(int(timeout * 1000)), hote]
    elif sys.platform == "darwin":
        cmd = ["ping", "-c", "1", "-W", str(int(timeout * 1000)), hote]
    else:
        cmd = ["ping", "-c", "1", "-W", str(max(1, int(timeout))), hote]
    try:
        r = subprocess.run(cmd, capture_output=True, timeout=timeout + 2,
                           creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
        return r.returncode == 0
    except (OSError, subprocess.SubprocessError):
        return False


def _tester_interface(contexte, annulation=None):
    ip = (contexte or {}).get("ip_locale") or ip_locale()
    if ip:
        return True, f"Adresse IP locale : {ip}"
    return False, "Aucune adresse IP locale détectée."


def _tester_passerelle(contexte, annulation=None):
    passerelle = _term_ip_valide((contexte or {}).get("passerelle", ""))
    if not passerelle:
        return None, "Passerelle non détectée, test impossible."
    if _ping_hote(passerelle, timeout=2.0):
        return True, f"La passerelle {passerelle} répond au ping."
    # Certaines box filtrent le ping tout en fonctionnant : on tente aussi
    # une connexion TCP courte sur les ports habituels de l'interface box.
    for port in (80, 443, 53):
        if annulation is not None and annulation.is_set():
            return None, "Test annulé."
        try:
            with socket.create_connection((passerelle, port), timeout=1.0):
                return True, (f"La passerelle {passerelle} répond "
                              f"(port {port}, ping filtré).")
        except ConnectionRefusedError:
            return True, (f"La passerelle {passerelle} répond "
                          f"(connexion refusée sur le port {port} = joignable).")
        except OSError:
            continue
    return False, f"La passerelle {passerelle} ne répond ni au ping ni en TCP."


def _tester_dns(contexte, annulation=None):
    """Résolution via le résolveur système, bornée par un fil d'attente :
    getaddrinfo n'a pas de timeout propre, on l'abandonne donc après 4 s
    (fil démon, il se terminera tout seul)."""
    resultat = {}

    def resoudre():
        try:
            infos = socket.getaddrinfo(TERM_DOMAINE_REFERENCE, 443,
                                       socket.AF_INET, socket.SOCK_STREAM)
            resultat["ip"] = infos[0][4][0] if infos else ""
        except OSError as e:
            resultat["erreur"] = str(e)

    fil = threading.Thread(target=resoudre, daemon=True)
    fil.start()
    fil.join(timeout=4.0)
    if fil.is_alive():
        return False, (f"La résolution de {TERM_DOMAINE_REFERENCE} dépasse "
                       "4 secondes (DNS muet ou très lent).")
    if resultat.get("ip"):
        dns = (contexte or {}).get("dns") or ""
        suffixe = f" via {dns}" if dns else ""
        return True, f"{TERM_DOMAINE_REFERENCE} -> {resultat['ip']}{suffixe}"
    return False, (f"Impossible de résoudre {TERM_DOMAINE_REFERENCE} : "
                   f"{resultat.get('erreur', 'erreur inconnue')}")


def _tester_internet(contexte, annulation=None):
    try:
        with socket.create_connection((TERM_IP_REFERENCE, 443), timeout=3.0):
            return True, f"Connexion TCP vers {TERM_IP_REFERENCE}:443 réussie."
    except OSError as e:
        return False, f"Connexion vers {TERM_IP_REFERENCE}:443 impossible : {e}"


def _tester_https(contexte, annulation=None):
    connexion = None
    try:
        connexion = http.client.HTTPSConnection(
            TERM_DOMAINE_REFERENCE, timeout=5,
            context=ssl.create_default_context())
        connexion.request("HEAD", "/", headers={"User-Agent": "ColaNet"})
        reponse = connexion.getresponse()
        reponse.read()
        # N'importe quel code HTTP prouve que TLS + HTTP fonctionnent.
        return True, (f"HTTPS vers {TERM_DOMAINE_REFERENCE} OK "
                      f"(code {reponse.status}).")
    except (OSError, http.client.HTTPException, ssl.SSLError) as e:
        return False, f"HTTPS vers {TERM_DOMAINE_REFERENCE} impossible : {e}"
    finally:
        if connexion is not None:
            try:
                connexion.close()
            except Exception:
                pass


def tests_diagnostic_internet_defaut():
    """Tests réseau réels, un par étape. Séparés de l'orchestration pour
    pouvoir être remplacés par des simulations dans les tests."""
    return {"interface": _tester_interface,
            "passerelle": _tester_passerelle,
            "dns": _tester_dns,
            "internet": _tester_internet,
            "https": _tester_https}


def executer_diagnostic_internet(contexte=None, tests=None, annulation=None,
                                 progression=None):
    """Enchaîne les étapes de l'assistant, sans toucher à l'UI.

    tests : dict {id_etape: callable(contexte, annulation) -> (état,
    détail)} ; par défaut les tests réseau réels. annulation : objet avec
    is_set() (threading.Event), vérifié entre chaque étape. progression :
    callable(id_etape, état, détail) appelé après chaque étape.
    Retourne (resultats, details, verdict) où resultats est le dict
    d'états prêt pour interpreter_diagnostic_internet.

    Un échec d'interface ou de passerelle court-circuite la suite : les
    étapes aval sont marquées None plutôt que de produire des échecs en
    cascade qui brouilleraient le verdict."""
    tests = tests if tests is not None else tests_diagnostic_internet_defaut()
    contexte = contexte if contexte is not None else detecter_contexte_reseau()
    resultats, details = {}, {}

    def noter(cle, etat, detail):
        resultats[cle] = etat
        details[cle] = detail
        if progression is not None:
            progression(cle, etat, detail)

    bloque = False
    for cle, _libelle in ETAPES_DIAGNOSTIC_INTERNET:
        if bloque:
            noter(cle, None, "Non testé : une étape précédente bloque déjà.")
            continue
        if annulation is not None and annulation.is_set():
            noter(cle, None, "Test annulé.")
            continue
        test = tests.get(cle)
        if test is None:
            noter(cle, None, "Test indisponible.")
            continue
        try:
            etat, detail = test(contexte, annulation)
        except Exception as e:  # un test qui plante ne doit pas tuer l'assistant
            etat, detail = None, f"Test en erreur : {type(e).__name__}: {e}"
        if etat not in (True, False, None):
            etat = bool(etat)
        noter(cle, etat, str(detail or ""))
        if cle in ("interface", "passerelle") and etat is False:
            bloque = True
    return resultats, details, interpreter_diagnostic_internet(resultats)


# ── Surlignage des erreurs dans la sortie ────────────────────────────────────
_RE_MARQUEURS_ERREUR = re.compile(
    r"(permission denied|access denied|accès refusé|acces refuse|"
    r"connection refused|connexion refusée|host unreachable|"
    r"network unreachable|réseau inaccessible|reseau inaccessible|"
    r"name or service not known|temporary failure in name resolution|"
    r"no such file or directory|timed out|délai dépassé|delai depasse|"
    r"échec de|echec de|impossible de|"
    r"errors?|failed|failure|fatal|denied|refused|unreachable|timeout|"
    r"exception|traceback|erreurs?|échec|echec|échou\w+|echou\w+|"
    r"refusé\w*|refuse\w*|introuvable|planté\w*|plante\w*)",
    re.IGNORECASE)
_RE_NEGATION_AVANT = re.compile(
    r"\b(no|not|never|zero|sans|aucun\w*|jamais|0)"
    r"(\s+(an?|de|d'))?[\s-]{1,3}$", re.IGNORECASE)
_RE_ZERO_APRES = re.compile(
    r"^\s*(count|total|nombre)?\s*[:=]\s*0\b", re.IGNORECASE)


def positions_marqueurs_erreur(texte):
    """Positions (début, fin) des marqueurs d'erreur dans une sortie. Pure.

    Évite les faux positifs évidents : « 0 errors », « no error »,
    « sans erreur », « errors: 0 », les noms de fichiers type error.log et
    « error-free ». Les chevauchements (phrase contenant un mot simple)
    sont fusionnés en gardant la plus longue occurrence."""
    if not texte:
        return []
    positions = []
    for m in _RE_MARQUEURS_ERREUR.finditer(texte):
        debut, fin = m.start(), m.end()
        avant = texte[max(0, debut - 24):debut]
        apres = texte[fin:fin + 24]
        if _RE_NEGATION_AVANT.search(avant):
            continue
        if _RE_ZERO_APRES.match(apres):
            continue
        if re.match(r"\.(log|txt|out|err|json|py|sh|exe|dll)\b", apres, re.I):
            continue  # nom de fichier, pas un message d'erreur
        if re.match(r"[-_]free\b", apres, re.I):
            continue
        if debut > 0 and (texte[debut - 1].isalnum() or texte[debut - 1] in "_/\\"):
            continue  # morceau d'un identifiant ou d'un chemin
        positions.append((debut, fin))
    positions.sort(key=lambda p: (p[0], -(p[1] - p[0])))
    fusionnees = []
    for debut, fin in positions:
        if fusionnees and debut < fusionnees[-1][1]:
            if fin > fusionnees[-1][1]:
                fusionnees[-1] = (fusionnees[-1][0], fin)
            continue
        fusionnees.append((debut, fin))
    return fusionnees


# ── Garde-fous sur les commandes destructrices ───────────────────────────────
# Détection volontairement ciblée sur les motifs évidents et les cibles
# larges, pour minimiser les faux positifs (rm -rf ./build ne déclenche
# rien, rm -rf / si). Limite assumée et documentée : seules les commandes
# saisies dans ColaNet sont examinées, pas ce que lancent ensuite les
# scripts/programmes démarrés depuis le terminal.
def _cible_large_posix(cible):
    c = (cible or "").strip().strip("'\"")
    if c in ("", "-", "--"):
        return False
    if c in ("/", "/*", "~", "~/", "~/*", "$HOME", "$HOME/", "$HOME/*",
             "${HOME}", "${HOME}/*", ".", "./", "./*", "..", "../", "*",
             "/*.*"):
        return True
    if re.fullmatch(r"/(etc|usr|var|bin|sbin|lib|lib64|boot|home|Users|"
                    r"System|Library|opt|root|private|Volumes)(/\*?)?", c):
        return True
    if re.fullmatch(r"/(home|Users)/[^/]+(/\*?)?", c):
        return True
    return False


def _cible_large_windows(cible):
    c = (cible or "").strip().strip("'\"")
    if c in ("", "-", "--"):
        return False
    bas = c.lower().replace("/", "\\")
    if bas in ("\\", "\\*", "*", "*.*", ".", ".\\", ".\\*", "..", "..\\",
               "~", "~\\", "~\\*", "$home", "$home\\*", "%userprofile%",
               "%userprofile%\\*", "$env:userprofile", "$env:userprofile\\*",
               "%systemroot%", "%windir%"):
        return True
    if re.fullmatch(r"[a-z]:\\?\*?", bas):
        return True
    if re.fullmatch(r"[a-z]:\\(windows|users|program files|program files \(x86\)|"
                    r"programdata|system volume information)(\\\*?)?", bas):
        return True
    if re.fullmatch(r"[a-z]:\\users\\[^\\]+(\\\*?)?", bas):
        return True
    return False


def _segments_commande(commande):
    """Découpe sur ; && || et retours à la ligne (hors guillemets, de façon
    approchée : les séparateurs entre guillemets simples/doubles sont
    ignorés). Suffisant pour repérer le début de chaque sous-commande."""
    segments, courant, guillemet = [], [], None
    i = 0
    while i < len(commande):
        c = commande[i]
        if guillemet:
            courant.append(c)
            if c == guillemet:
                guillemet = None
            i += 1
            continue
        if c in ("'", '"'):
            guillemet = c
            courant.append(c)
            i += 1
            continue
        if commande.startswith(("&&", "||"), i):
            segments.append("".join(courant))
            courant = []
            i += 2
            continue
        if c in ";\n":
            segments.append("".join(courant))
            courant = []
            i += 1
            continue
        courant.append(c)
        i += 1
    segments.append("".join(courant))
    return [s.strip() for s in segments if s.strip()]


def _jetons_segment(segment, mode):
    if mode == "posix":
        try:
            return shlex.split(segment)
        except ValueError:
            return segment.split()
    return [t.strip("'\"") for t in
            re.findall(r'"[^"]*"|\'[^\']*\'|\S+', segment)]


def _premier_jeton_utile(jetons):
    """Saute sudo/env/affectations pour trouver la vraie commande."""
    i = 0
    while i < len(jetons):
        jeton = jetons[i]
        base = os.path.basename(jeton).lower()
        if base in ("sudo", "doas", "command", "exec", "time", "nice",
                    "nohup", "xargs"):
            i += 1
            # Options simples du wrapper (sudo -u user, nice -n 10...).
            while i < len(jetons) and jetons[i].startswith("-"):
                i += 2 if jetons[i] in ("-u", "-g", "-n") else 1
            continue
        if re.fullmatch(r"[A-Za-z_][A-Za-z0-9_]*=.*", jeton):
            i += 1
            continue
        break
    return i


def analyser_commande_destructrice(commande, mode_shell="posix"):
    """Repère une commande destructrice évidente. Pure.

    mode_shell : "posix"/"wsl"/"darwin", "cmd" ou "powershell".
    Retourne None si rien de dangereux n'est détecté, sinon un dict
    {risque, explication, segment} à afficher dans la confirmation."""
    commande = (commande or "").strip()
    if not commande:
        return None
    mode = {"wsl": "posix", "darwin": "posix", "linux": "posix",
            "ps": "powershell"}.get((mode_shell or "posix").lower(),
                                     (mode_shell or "posix").lower())
    if mode not in ("posix", "cmd", "powershell"):
        mode = "posix"

    def alerte(risque, explication, segment):
        return {"risque": risque, "explication": explication,
                "segment": segment.strip()}

    # Motifs valables sur la ligne entière, quel que soit le découpage.
    if re.search(r":\s*\(\s*\)\s*\{\s*:\s*\|\s*:\s*&\s*\}\s*;\s*:", commande):
        return alerte("Fork bomb",
                      "Cette commande lance des processus en boucle jusqu'à "
                      "saturer la machine.", commande)
    if mode == "posix" and re.search(
            r"\b(curl|wget)\b[^|]*\|\s*(sudo\s+)?(sh|bash|zsh|dash)\b", commande):
        return alerte("Script téléchargé exécuté directement",
                      "Le contenu téléchargé depuis Internet sera exécuté "
                      "sans être relu. Vérifie la source avant de continuer.",
                      commande)
    if mode == "posix" and re.search(
            r">\s*/dev/(sd|hd|nvme|vd|xvd|mmcblk|disk|rdisk)", commande):
        return alerte("Écriture directe sur un disque",
                      "La sortie est redirigée vers un disque brut : son "
                      "contenu (partitions, fichiers) sera écrasé.", commande)

    for segment in _segments_commande(commande):
        jetons = _jetons_segment(segment, mode)
        if not jetons:
            continue
        debut = _premier_jeton_utile(jetons)
        if debut >= len(jetons):
            continue
        jetons = jetons[debut:]
        premier = os.path.basename(jetons[0]).lower()
        if premier.endswith(".exe"):
            premier = premier[:-4]
        bas = [j.lower() for j in jetons]
        # Affichage/documentation : jamais destructeur en soi.
        if premier in ("echo", "printf", "cat", "grep", "egrep", "fgrep",
                       "ls", "dir", "type", "man", "help", "which", "where",
                       "head", "tail", "less", "more", "write-host",
                       "write-output", "select-string") or \
                premier.startswith(("get-", "test-")):
            continue
        if any(j in ("--help", "--version", "-h", "/?", "-?") for j in bas):
            continue
        if mode == "powershell" and "-whatif" in bas:
            continue

        if mode == "posix":
            if premier == "rm":
                recursif = any(j == "--recursive" or
                               (re.fullmatch(r"-[a-zA-Z]+", j) and
                                ("r" in j or "R" in j)) for j in jetons[1:])
                cibles = [j for j in jetons[1:] if not j.startswith("-")]
                if recursif and any(_cible_large_posix(c) for c in cibles):
                    return alerte(
                        "Suppression récursive d'une cible large",
                        "Cette commande supprime récursivement un dossier "
                        "système, personnel ou tout le contenu courant, "
                        "sans corbeille. C'est irréversible.", segment)
            elif premier.startswith("mkfs") or premier in (
                    "mke2fs", "wipefs", "blkdiscard"):
                return alerte(
                    "Formatage / effacement de disque",
                    "Cette commande formate ou efface les signatures d'un "
                    "disque ou d'une partition : les données dessus seront "
                    "perdues.", segment)
            elif premier == "dd":
                for j in jetons[1:]:
                    if j.startswith("of=/dev/") and j not in (
                            "of=/dev/null", "of=/dev/zero", "of=/dev/full"):
                        return alerte(
                            "Écriture directe sur un disque (dd)",
                            "dd va écrire directement sur un disque brut et "
                            "écraser son contenu, partitions comprises.",
                            segment)
            elif premier == "shred" and any(
                    j.startswith("/dev/") for j in jetons[1:]):
                return alerte(
                    "Destruction de disque (shred)",
                    "shred va écraser le contenu d'un disque pour le rendre "
                    "irrécupérable.", segment)
            elif premier in ("chmod", "chown"):
                recursif = any(j == "--recursive" or
                               (re.fullmatch(r"-[a-zA-Z]+", j) and "R" in j)
                               for j in jetons[1:])
                cibles = [j for j in jetons[1:] if not j.startswith("-")]
                if recursif and any(_cible_large_posix(c) for c in cibles):
                    return alerte(
                        "Changement récursif de droits sur une cible large",
                        "Modifier récursivement les droits/propriétaire d'un "
                        "dossier système ou personnel peut casser le système "
                        "ou exposer tes fichiers.", segment)
            elif premier == "find":
                cibles = [j for j in jetons[1:] if not j.startswith("-")]
                if "-delete" in bas and cibles and _cible_large_posix(cibles[0]):
                    return alerte(
                        "Suppression en masse (find -delete)",
                        "find va supprimer tous les fichiers sous une cible "
                        "large, sans corbeille.", segment)
            elif premier in ("reboot", "poweroff", "halt"):
                return alerte(
                    "Redémarrage / arrêt immédiat",
                    "La machine va redémarrer ou s'éteindre tout de suite, "
                    "sans laisser le temps d'enregistrer le travail en cours.",
                    segment)
            elif premier == "shutdown":
                if "-c" in bas:
                    continue
                if not any(re.fullmatch(r"\+\d+", j) and j != "+0"
                           for j in bas):
                    return alerte(
                        "Arrêt / redémarrage imminent",
                        "shutdown est programmé pour maintenant (ou sans "
                        "délai) : la machine va s'arrêter ou redémarrer.",
                        segment)
            elif premier == "systemctl" and len(bas) > 1 and bas[1] in (
                    "reboot", "poweroff", "halt"):
                return alerte(
                    "Redémarrage / arrêt immédiat",
                    "La machine va redémarrer ou s'éteindre tout de suite.",
                    segment)
            elif premier in ("init", "telinit") and len(bas) > 1 and \
                    bas[1] in ("0", "6"):
                return alerte(
                    "Redémarrage / arrêt immédiat",
                    "La machine va redémarrer ou s'éteindre tout de suite.",
                    segment)
            elif premier == "kill" and "-1" in bas and any(
                    j in ("-9", "-kill", "-sigkill") for j in bas):
                return alerte(
                    "Arrêt forcé de tous les processus",
                    "kill -9 -1 tue tous les processus de l'utilisateur, "
                    "session comprise, sans enregistrement.", segment)

        elif mode == "cmd":
            if premier == "format":
                return alerte(
                    "Formatage de disque",
                    "format va effacer le contenu du lecteur visé. C'est "
                    "irréversible.", segment)
            elif premier in ("del", "erase"):
                recursif = "/s" in bas
                cibles = [j for j in jetons[1:] if not j.startswith("/")]
                if recursif and any(_cible_large_windows(c) for c in cibles):
                    return alerte(
                        "Suppression récursive d'une cible large",
                        "del /s va supprimer les fichiers d'une cible large "
                        "(lecteur, dossier système ou personnel), sans "
                        "corbeille.", segment)
            elif premier in ("rd", "rmdir"):
                recursif = "/s" in bas
                cibles = [j for j in jetons[1:] if not j.startswith("/")]
                if recursif and any(_cible_large_windows(c) for c in cibles):
                    return alerte(
                        "Suppression récursive d'une cible large",
                        "rmdir /s va supprimer un dossier large et tout son "
                        "contenu, sans corbeille.", segment)
            elif premier == "diskpart":
                return alerte(
                    "Outil de partitionnement (diskpart)",
                    "diskpart peut effacer partitions et disques entiers "
                    "avec quelques commandes. À n'utiliser qu'en sachant "
                    "exactement quel disque est visé.", segment)
            elif premier == "shutdown":
                if "/a" in bas:
                    continue
                immediat = "/p" in bas or any(
                    bas[i] == "/t" and i + 1 < len(bas) and bas[i + 1] == "0"
                    for i in range(len(bas)))
                if immediat and any(j in ("/s", "/r", "/p") for j in bas):
                    return alerte(
                        "Arrêt / redémarrage immédiat",
                        "Windows va s'arrêter ou redémarrer tout de suite, "
                        "sans laisser le temps d'enregistrer.", segment)
            elif premier == "cipher" and any(j.startswith("/w") for j in bas):
                return alerte(
                    "Effacement de l'espace libre (cipher /w)",
                    "cipher /w écrase l'espace libre du lecteur : long, et "
                    "les fichiers supprimés deviennent irrécupérables.",
                    segment)
            elif premier == "reg" and len(bas) > 2 and bas[1] == "delete" and \
                    bas[2].startswith(("hklm", "hkey_local_machine")):
                return alerte(
                    "Suppression dans le registre système",
                    "Supprimer des clés HKLM peut empêcher Windows ou des "
                    "programmes de démarrer correctement.", segment)

        elif mode == "powershell":
            if premier in ("remove-item", "ri", "rm", "del", "erase", "rd",
                           "rmdir"):
                recursif = any(j.startswith("-rec") for j in bas)
                cibles = [j for j in jetons[1:] if not j.startswith("-")]
                if recursif and any(_cible_large_windows(c) for c in cibles):
                    return alerte(
                        "Suppression récursive d'une cible large",
                        "Remove-Item -Recurse va supprimer un dossier large "
                        "(lecteur, dossier système ou personnel) et tout son "
                        "contenu, sans corbeille.", segment)
            elif premier in ("format-volume", "clear-disk", "initialize-disk",
                             "remove-partition"):
                return alerte(
                    "Formatage / effacement de disque",
                    "Cette commande formate ou efface un disque/une "
                    "partition : les données dessus seront perdues.", segment)
            elif premier in ("stop-computer", "restart-computer"):
                return alerte(
                    "Arrêt / redémarrage immédiat",
                    "La machine va s'éteindre ou redémarrer tout de suite, "
                    "sans laisser le temps d'enregistrer.", segment)
            elif premier == "format" and len(jetons) > 1 and \
                    re.fullmatch(r"[A-Za-z]:\\?", jetons[1]):
                return alerte(
                    "Formatage de disque",
                    "format va effacer le contenu du lecteur visé.", segment)
            elif premier == "shutdown":
                immediat = "/p" in bas or any(
                    bas[i] == "/t" and i + 1 < len(bas) and bas[i + 1] == "0"
                    for i in range(len(bas)))
                if immediat and any(j in ("/s", "/r", "/p") for j in bas):
                    return alerte(
                        "Arrêt / redémarrage immédiat",
                        "Windows va s'arrêter ou redémarrer tout de suite.",
                        segment)
            elif premier == "diskpart":
                return alerte(
                    "Outil de partitionnement (diskpart)",
                    "diskpart peut effacer partitions et disques entiers "
                    "avec quelques commandes.", segment)
    return None


def droits_admin_actuels():
    """True si ColaNet tourne en root (POSIX) ou Administrateur (Windows),
    False sinon, None si indéterminable. Pour l'indicateur du terminal."""
    try:
        if sys.platform == "win32":
            import ctypes
            return bool(ctypes.windll.shell32.IsUserAnAdmin())
        return os.geteuid() == 0
    except Exception:
        return None


# ══════════════════════════════════════════════════════════════════════════════
#  HISTORIQUE DES SCANS
# ══════════════════════════════════════════════════════════════════════════════
# Un « profil » est simplement identifié par la cible saisie (ex. "192.168.1.0/24")
# : c'est la façon la plus simple de retrouver "mon réseau maison" d'un scan à
# l'autre sans demander à l'utilisateur de nommer quoi que ce soit en plus.
HIST_PATH = os.path.join(os.path.expanduser("~"), ".colanet_historique.json")
MAX_SNAPSHOTS_PAR_PROFIL = 60


def charger_historique():
    try:
        with open(HIST_PATH, encoding="utf-8") as f:
            data = json.load(f)
            if isinstance(data, dict) and isinstance(data.get("profils"), dict):
                return data
    except (OSError, ValueError):
        pass
    return {"profils": {}}


def sauver_historique(hist):
    try:
        with open(HIST_PATH, "w", encoding="utf-8") as f:
            json.dump(hist, f, ensure_ascii=False)
        return True
    except OSError:
        return False


def charge_cache_oui():
    global OUI_CACHE
    try:
        with open(OUI_CACHE_PATH, encoding="utf-8") as f:
            OUI_CACHE = json.load(f)
    except (OSError, ValueError):
        OUI_CACHE = {}


def sauve_cache_oui():
    try:
        with open(OUI_CACHE_PATH, "w", encoding="utf-8") as f:
            json.dump(OUI_CACHE, f, ensure_ascii=False)
    except OSError:
        pass


def oui_en_ligne(prefixe):
    if not re.fullmatch(r"[0-9a-f]{6}", prefixe or ""):
        return ""
    with _OUI_LOCK:
        if prefixe in OUI_CACHE:
            return OUI_CACHE[prefixe]
    nom = ""
    try:
        req = urllib.request.Request("https://api.macvendors.com/" + prefixe,
                                     headers={"User-Agent": "ColaNet/6.0"})
        with urllib.request.urlopen(req, timeout=4) as r:
            nom = re.sub(r"\s+", " ", r.read(200).decode("utf-8", "replace")).strip()[:80]
        if nom.lower().startswith(("not found", "host not found")):
            nom = ""
    except Exception:
        return ""
    with _OUI_LOCK:
        OUI_CACHE[prefixe] = nom
    return nom


def constructeur(prefixe):
    if prefixe in OUI:
        return OUI[prefixe]
    with _OUI_LOCK:
        if prefixe in OUI_CACHE:
            return OUI_CACHE[prefixe]
    nom = oui_en_ligne(prefixe)
    if nom:
        OUI[prefixe] = nom
    return nom


MAC_CLASSES = {
    "Livebox / Orange": "Box / passerelle", "Freebox / Free": "Box / passerelle",
    "Bbox / Bouygues": "Box / passerelle", "SFR Box": "Box / passerelle",
    "Cisco / Linksys": "Équipement réseau", "Ubiquiti": "Équipement réseau",
    "Mikrotik": "Équipement réseau", "Netgear": "Équipement réseau",
    "TP-Link": "Équipement réseau", "Zyxel": "Équipement réseau",
    "D-Link": "Équipement réseau", "Meraki / Cisco": "Équipement réseau",
    "Asustek": "Équipement réseau", "Belkin": "Équipement réseau",
    "Overkill / switch": "Équipement réseau",
    "Synology": "NAS", "QNAP": "NAS", "Buffalo": "NAS", "Drobo": "NAS",
    "Western Digital": "NAS / disque réseau", "Iomega": "NAS",
    "HP": "Poste ou serveur", "Hewlett Packard": "Poste ou serveur",
    "ProCurve / HP": "Équipement réseau",
    "Dell": "Poste ou serveur", "Supermicro": "Serveur",
    "Intel": "Poste ou serveur", "Lenovo": "Poste ou serveur",
    "Acer": "Poste ou serveur", "Toshiba": "Poste ou serveur",
    "Hitachi": "Serveur", "Fujitsu": "Poste ou serveur",
    "Giga-Byte": "Poste ou serveur", "Realtek": "Poste ou serveur",
    "Apple": "Terminal Apple", "Samsung": "Terminal grand public",
    "Xiaomi": "Terminal grand public", "Microsoft": "Terminal Windows",
    "Microsoft Hyper-V": "Machine virtuelle",
    "Google Nest": "Domotique / Google", "Google Chromecast": "Diffusion TV",
    "Amazon Echo": "Enceinte connectée", "Roku": "Diffusion TV",
    "Sonos": "Enceinte connectée", "Philips Hue": "Domotique",
    "LIFX": "Domotique", "Belkin Wemo": "Domotique", "Shelly": "Domotique",
    "Espressif (ESP)": "Objet connecté", "Arduino": "Objet connecté",
    "Raspberry Pi": "Micro-serveur / DIY", "Hikvision": "Caméra / NVR",
    "Dahua": "Caméra / NVR", "Reolink": "Caméra / NVR", "Foscam": "Caméra",
    "Axis": "Caméra IP", "Vivotek": "Caméra IP", "Sunell": "Caméra IP",
    "Swann": "Caméra / NVR", "Avermedia": "Caméra / NVR",
    "Epson": "Imprimante", "Canon": "Imprimante", "Brother": "Imprimante",
    "Lexmark": "Imprimante", "Xerox": "Imprimante", "Kyocera": "Imprimante",
    "Ricoh": "Imprimante", "Konica Minolta": "Imprimante",
    "Seiko Epson": "Imprimante",
    "Polycom": "Téléphonie IP", "Yealink": "Téléphonie IP",
    "Cisco IP Phone": "Téléphonie IP",
    "VMware": "Machine virtuelle", "VMware / ESXi": "Machine virtuelle",
    "VMware vSphere": "Machine virtuelle", "VirtualBox": "Machine virtuelle",
    "VirtualBox (hôte)": "Machine virtuelle", "Microsoft Virtual PC": "Machine virtuelle",
    "QEMU / KVM": "Machine virtuelle", "Interface virtuelle": "Interface virtuelle",
    "Docker / bridge": "Interface virtuelle", "Docker (plage locale)": "Interface virtuelle",
    "Pod réseau / CNI": "Interface virtuelle", "Intel AMT": "Contrôleur hors-bande",
    "Simulé": "Inconnu",
}

MAC_INFRA_FORTS = {"Livebox / Orange", "Freebox / Free", "Bbox / Bouygues", "SFR Box",
                   "Cisco / Linksys", "Cisco", "Ubiquiti", "Mikrotik", "Netgear",
                   "Zyxel", "Meraki / Cisco"}

MAC_ANOMALIES = {
    "locale": ("MOYEN",
               "Bit U/L à 1 : la MAC a été réécrite localement (randomisation, VM, "
               "contournement de filtrage MAC).",
               "Vérifier si le filtrage MAC du routeur repose encore sur cette adresse."),
    "multicast": ("ÉLEVÉ",
                  "Bit I/G à 1 : une MAC de groupe (multicast) est annoncée pour un hôte unique.",
                  "Anomalie sérieuse : le switch ne devrait jamais apprendre cette adresse en unicast."),
    "aleatoire": ("MOYEN",
                  "Préfixe absent de la base et bit U/L levé : très probablement une MAC aléatoire "
                  "d'appareil mobile (iOS 14+, Android 10+, Windows 10+).",
                  "Normal sur un terminal nomade, suspect sur un serveur ou une box."),
    "inconnu": ("FAIBLE",
                "Constructeur introuvable en ligne comme en base : MAC aléatoire, matériel "
                "exotique, ou OUI récent non documenté.",
                "Recouper avec le nom annoncé et les ports ouverts pour identifier l'appareil."),
    "zero": ("MOYEN", "Adresse nulle ou de diffusion : problème de couche 2.",
             "Vérifier le câblage et la table CAM du switch."),
    "dupliquee": ("ÉLEVÉ", "Cette MAC apparaît sur plusieurs adresses IP : conflit, "
                  "double-DHCP, ou usurpation.",
                  "Isoler les hôtes concernés, vérifier le serveur DHCP, suspecter un MITM."),
    "fixe_sur_nomade": ("MOYEN",
                        "Constructeur de terminal mobile sur un type établi de poste fixe : "
                        "randomisation désactivée ou MAC réécrite par l'utilisateur.",
                        "Suivre l'appareil devient possible : point positif pour l'inventaire, "
                        "négatif pour la vie privée."),
    "infra_sur_non_infra": ("FAIBLE",
                            "Préfixe d'équipement réseau mais aucune signature d'infrastructure "
                            "dans les ports ouverts.",
                            "Confirmer : hôte mal classé, ou préfixe usurpé par une VM."),
}

TYPE_HINTS = [
    ((9100, 515, 631, 35), "Imprimante / scanner"),
    ((5000, 5001, 111, 2049, 3260), "NAS / partage de fichiers"),
    ((554, 8554, 8000, 8001, 37777, 34567), "Caméra / enregistreur"),
    ((3389, 445), "Poste Windows"),
    ((32400, 32469, 8200), "Serveur multimédia"),
    ((3074, 62078, 27015, 27016), "Console de jeu"),
    ((1883, 8883), "Objet connecté / IoT"),
    ((53, 67, 68, 1900, 5353), "Routeur / box / passerelle"),
    ((22, 80, 443, 8080, 8443), "Serveur / équipement administrable"),
]

NAME_VENDOR_HINTS = [
    ("hp-", "HP"), ("hp_", "HP"), ("officejet", "HP"), ("deskjet", "HP"),
    ("laserjet", "HP"), ("envy", "HP"), ("proliant", "HP"), ("elitedesk", "HP"),
    ("epson", "Epson"), ("canon", "Canon"), ("brother", "Brother"),
    ("lexmark", "Lexmark"), ("xerox", "Xerox"), ("kyocera", "Kyocera"),
    ("ricoh", "Ricoh"), ("konica", "Konica Minolta"),
    ("diskstation", "Synology"), ("synology", "Synology"),
    ("qnap", "QNAP"), ("readynas", "Netgear"), ("mycloud", "Western Digital"),
    ("hikvision", "Hikvision"), ("dahua", "Dahua"), ("reolink", "Reolink"),
    ("foscam", "Foscam"), ("axis", "Axis"), ("tapo", "TP-Link"),
    ("raspberry", "Raspberry Pi"), ("rpi", "Raspberry Pi"),
    ("esp-", "Espressif (ESP)"), ("esp32", "Espressif (ESP)"), ("esp8266", "Espressif (ESP)"),
    ("sonos", "Sonos"), ("philips", "Philips"), ("hue", "Philips Hue"),
    ("echo", "Amazon Echo"), ("kindle", "Amazon"), ("firetv", "Amazon"),
    ("chromecast", "Google"), ("nest", "Google Nest"), ("goog", "Google"),
    ("iphone", "Apple"), ("ipad", "Apple"), ("macbook", "Apple"), ("imac", "Apple"),
    ("airport", "Apple"), ("appletv", "Apple"),
    ("desktop-", "Microsoft Windows"), ("laptop-", "Microsoft Windows"),
    ("surface", "Microsoft"), ("xbox", "Microsoft"),
    ("galaxy", "Samsung"), ("samsung", "Samsung"), ("android", "Android"),
    ("xiaomi", "Xiaomi"), ("redmi", "Xiaomi"), ("roku", "Roku"),
    ("unifi", "Ubiquiti"), ("ubnt", "Ubiquiti"), ("mikrotik", "Mikrotik"),
    ("livebox", "Livebox / Orange"), ("freebox", "Freebox / Free"),
    ("bbox", "Bbox / Bouygues"), ("sfr", "SFR Box"),
]

# ══════════════════════════════════════════════════════════════════════════════
#  FAÇADE PUBLIQUE (contrôle, depuis le poste, de ce qui est exposé sur votre IP)
# ══════════════════════════════════════════════════════════════════════════════

SERVICES_IP = (
    "https://api.ipify.org",
    "https://icanhazip.com",
    "https://checkip.amazonaws.com",
    "https://ifconfig.me/ip",
    "https://ipinfo.io/ip",
    "https://ident.me",
    "https://api64.ipify.org",
    "http://api.ipify.org",
)

PORT_MAP_PATH = os.path.join(os.path.expanduser("~"), ".colanet_mapping.json")

SIGNATURES_BOX = (
    r"^https?://\d+\.\d+\.\d+\.\d+[/:]",
    r"box|livebox|freebox|bbox|sfr|numericable|routeur|gateway",
    r"<title>\s*(index|bienvenue|welcome|\w*\s*box)",
)


def scan_bluetooth():
    """Appareils Bluetooth connus/détectés par le système, sans dépendance.
    Windows : Get-PnpDevice (classe Bluetooth). Linux : bluetoothctl.
    macOS : system_profiler. Retourne (appareils, erreur, sortie_brute),
    chaque appareil = {nom, adresse, etat, type}."""
    appareils, brut = [], ""
    try:
        if sys.platform.startswith("win"):
            cmd = ["powershell", "-NoProfile", "-Command",
                   "[Console]::OutputEncoding=[Text.Encoding]::UTF8; "
                   "Get-PnpDevice -Class Bluetooth | "
                   "Select-Object FriendlyName,Status,InstanceId | "
                   "ConvertTo-Json -Compress"]
            r = subprocess.run(cmd, capture_output=True, text=True, errors="replace", timeout=30,
                               creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
            brut = r.stdout or r.stderr
            donnees = json.loads(brut) if brut.strip().startswith(("[", "{")) else []
            if isinstance(donnees, dict):
                donnees = [donnees]
            for d in donnees:
                nom = (d.get("FriendlyName") or "").strip()
                inst = d.get("InstanceId") or ""
                m = re.search(r"([0-9A-Fa-f]{12})(?!.*[0-9A-Fa-f]{12})", inst)
                adresse = ":".join(m.group(1)[i:i + 2].upper()
                                   for i in range(0, 12, 2)) if m else ""
                if nom:
                    appareils.append({"nom": nom, "adresse": adresse,
                                      "etat": d.get("Status") or "",
                                      "type": "Bluetooth"})
        elif sys.platform == "darwin":
            r = subprocess.run(["system_profiler", "SPBluetoothDataType"],
                               capture_output=True, text=True, errors="replace", timeout=30)
            brut = r.stdout
            nom = None
            for ligne in brut.splitlines():
                t = ligne.strip()
                if t.endswith(":") and "Bluetooth" not in t and len(t) > 2:
                    nom = t[:-1]
                m = re.search(r"Address:\s*([0-9A-Fa-f:]{17})", t)
                if m and nom:
                    appareils.append({"nom": nom, "adresse": m.group(1).upper(),
                                      "etat": "", "type": "Bluetooth"})
                    nom = None
        else:
            subprocess.run(["bluetoothctl", "--timeout", "6", "scan", "on"],
                           capture_output=True, text=True, errors="replace", timeout=15)
            r = subprocess.run(["bluetoothctl", "devices"],
                               capture_output=True, text=True, errors="replace", timeout=15)
            brut = r.stdout
            for ligne in brut.splitlines():
                m = re.match(r"Device\s+([0-9A-Fa-f:]{17})\s+(.*)", ligne.strip())
                if m:
                    appareils.append({"nom": m.group(2).strip(),
                                      "adresse": m.group(1).upper(),
                                      "etat": "", "type": "Bluetooth"})
    except FileNotFoundError:
        return [], "Outil Bluetooth du système introuvable sur ce poste.", brut
    except Exception as e:
        return [], f"{type(e).__name__}: {e}", brut
    # Déduplication par adresse ou nom
    vus, uniques = set(), []
    for a in appareils:
        cle = a["adresse"] or a["nom"].lower()
        if cle not in vus:
            vus.add(cle)
            uniques.append(a)
    return uniques, "", brut


def _ps(commande, timeout=25):
    """PowerShell silencieux, sortie texte ou '' en cas d'échec."""
    try:
        r = subprocess.run(["powershell", "-NoProfile", "-Command", commande],
                           capture_output=True, text=True, errors="replace",
                           timeout=timeout,
                           creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
        return (r.stdout or "").strip()
    except Exception:
        return ""


def verifications_securite():
    """Contrôles de sécurité du poste local. Chaque résultat :
    {nom, etat: ok|attention|danger|info, detail, conseil}."""
    res = []
    def ajoute(nom, etat, detail, conseil=""):
        res.append({"nom": nom, "etat": etat, "detail": detail, "conseil": conseil})
    if sys.platform.startswith("win"):
        profils = _ps("(Get-NetFirewallProfile | ForEach-Object "
                      "{ $_.Name + '=' + $_.Enabled }) -join ';'")
        if profils:
            desactives = [x.split("=")[0] for x in profils.split(";")
                          if x.endswith("False")]
            if desactives:
                ajoute("Pare-feu Windows", "danger",
                       "Désactivé pour : " + ", ".join(desactives),
                       "Réactive-le dans Sécurité Windows > Pare-feu.")
            else:
                ajoute("Pare-feu Windows", "ok", "Activé sur tous les profils")
        av = _ps("(Get-CimInstance -Namespace root/SecurityCenter2 "
                 "-ClassName AntivirusProduct | ForEach-Object "
                 "{ $_.displayName }) -join ', '")
        if av:
            ajoute("Antivirus", "ok", av)
        else:
            ajoute("Antivirus", "attention", "Aucun antivirus détecté",
                   "Vérifie que Windows Defender est actif.")
        rdp = _ps("(Get-ItemProperty 'HKLM:\\System\\CurrentControlSet\\"
                  "Control\\Terminal Server').fDenyTSConnections")
        if rdp == "0":
            ajoute("Bureau à distance (RDP)", "attention", "Activé",
                   "Désactive-le si tu ne t'en sers pas : c'est une porte "
                   "d'entrée classique.")
        elif rdp == "1":
            ajoute("Bureau à distance (RDP)", "ok", "Désactivé")
        smb1 = _ps("(Get-SmbServerConfiguration).EnableSMB1Protocol")
        if smb1.lower() == "true":
            ajoute("SMBv1 (vieux partage)", "danger", "Activé",
                   "Protocole obsolète et dangereux (WannaCry) : désactive-le "
                   "dans les fonctionnalités Windows.")
        elif smb1.lower() == "false":
            ajoute("SMBv1 (vieux partage)", "ok", "Désactivé")
        invite = _ps("(Get-LocalUser -Name 'Invité' -ErrorAction SilentlyContinue)."
                     "Enabled")
        if not invite:
            invite = _ps("(Get-LocalUser -Name 'Guest' -ErrorAction "
                         "SilentlyContinue).Enabled")
        if invite.lower() == "true":
            ajoute("Compte Invité", "attention", "Activé",
                   "Désactive le compte Invité s'il ne sert pas.")
        elif invite.lower() == "false":
            ajoute("Compte Invité", "ok", "Désactivé")
        partages = _ps("(Get-SmbShare | Where-Object { $_.Name -notmatch "
                       "'[$]$' } | ForEach-Object { $_.Name }) -join ', '")
        if partages:
            ajoute("Dossiers partagés", "attention", partages,
                   "Vérifie que ces partages sont voulus et protégés par mot "
                   "de passe.")
        else:
            ajoute("Dossiers partagés", "ok", "Aucun partage réseau")
        uac = _ps("(Get-ItemProperty 'HKLM:\\SOFTWARE\\Microsoft\\Windows\\"
                  "CurrentVersion\\Policies\\System').EnableLUA")
        if uac == "0":
            ajoute("Contrôle de compte (UAC)", "danger", "Désactivé",
                   "Réactive l'UAC : il bloque les installations silencieuses.")
        elif uac == "1":
            ajoute("Contrôle de compte (UAC)", "ok", "Activé")
        bitlocker = _ps("(Get-BitLockerVolume -MountPoint $env:SystemDrive "
                        "-ErrorAction SilentlyContinue).ProtectionStatus")
        if bitlocker:
            if bitlocker.lower() in ("on", "1"):
                ajoute("Chiffrement du disque (BitLocker)", "ok", "Activé")
            else:
                ajoute("Chiffrement du disque (BitLocker)", "attention",
                       "Non activé",
                       "Si ton PC est volé, BitLocker protège tes fichiers.")
        secureboot = _ps("try { Confirm-SecureBootUEFI } catch { '' }")
        if secureboot.lower() == "true":
            ajoute("Démarrage sécurisé", "ok", "Activé")
        elif secureboot.lower() == "false":
            ajoute("Démarrage sécurisé", "attention", "Désactivé",
                   "Active Secure Boot dans le BIOS/UEFI si possible.")
        admins = _ps("(Get-LocalGroupMember -Group 'Administrateurs' "
                     "-ErrorAction SilentlyContinue | ForEach-Object "
                     "{ $_.Name }) -join ', '")
        if not admins:
            admins = _ps("(Get-LocalGroupMember -Group 'Administrators' "
                         "-ErrorAction SilentlyContinue | ForEach-Object "
                         "{ $_.Name }) -join ', '")
        if admins:
            nb = len([a for a in admins.split(",") if a.strip()])
            ajoute("Comptes administrateurs",
                   "attention" if nb > 2 else "info", admins,
                   "Chaque compte admin a les pleins pouvoirs : garde "
                   "seulement ceux qui servent." if nb > 2 else "")
        maj = _ps("(Get-HotFix | Sort-Object InstalledOn -Descending | "
                  "Select-Object -First 1).InstalledOn.ToString('dd/MM/yyyy')")
        if maj:
            ajoute("Dernière mise à jour Windows", "info", maj,
                   "Garde Windows à jour : c'est la protection n°1.")
    else:
        ajoute("Système", "info", sys.platform,
               "Les vérifications détaillées sont pour Windows pour l'instant.")
    # Ports en écoute sur ce poste
    try:
        ecoute = sorted({c["src"].rsplit(":", 1)[-1]
                         for c in _connexions_actives()
                         if "LISTEN" in (c["info"] or "").upper()})
        if ecoute:
            ajoute("Ports ouverts sur ton PC", "info",
                   ", ".join(ecoute[:20]),
                   "Compare avec l'onglet Façade : seuls ceux visibles depuis "
                   "Internet comptent vraiment.")
    except Exception:
        pass
    # UPnP sur le réseau local (découverte SSDP, lecture seule)
    try:
        sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        sock.settimeout(2.5)
        requete = ("M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\n"
                   "MAN: \"ssdp:discover\"\r\nMX: 2\r\n"
                   "ST: urn:schemas-upnp-org:device:InternetGatewayDevice:1\r\n\r\n")
        sock.sendto(requete.encode(), ("239.255.255.250", 1900))
        reponses = 0
        try:
            while True:
                sock.recvfrom(2048)
                reponses += 1
        except socket.timeout:
            pass
        sock.close()
        if reponses:
            ajoute("UPnP de la box", "attention",
                   f"{reponses} passerelle(s) répondent en UPnP",
                   "L'UPnP laisse les logiciels ouvrir des ports tout seuls : "
                   "désactive-le dans ta box si tu n'en as pas besoin.")
        else:
            ajoute("UPnP de la box", "ok", "Aucune passerelle UPnP détectée")
    except Exception:
        pass
    # DNS utilisés (tous systèmes)
    try:
        dns = []
        for info in socket.getaddrinfo(socket.gethostname(), None):
            pass
        ajoute("IP publique", "info", "voir le bandeau en haut de ColaNet")
    except Exception:
        pass
    return res


def notifier_windows(titre, message):
    """Notification système Windows (toast), sans dépendance."""
    if not sys.platform.startswith("win"):
        return
    script = (
        "[Windows.UI.Notifications.ToastNotificationManager, Windows.UI."
        "Notifications, ContentType = WindowsRuntime] | Out-Null; "
        "$xml = [Windows.UI.Notifications.ToastNotificationManager]::"
        "GetTemplateContent([Windows.UI.Notifications.ToastTemplateType]::"
        "ToastText02); "
        "$textes = $xml.GetElementsByTagName('text'); "
        f"$textes[0].AppendChild($xml.CreateTextNode('{titre}')) | Out-Null; "
        f"$textes[1].AppendChild($xml.CreateTextNode('{message}')) | Out-Null; "
        "[Windows.UI.Notifications.ToastNotificationManager]::"
        "CreateToastNotifier('ColaNet').Show("
        "[Windows.UI.Notifications.ToastNotification]::new($xml))")
    try:
        subprocess.Popen(["powershell", "-NoProfile", "-Command", script],
                         stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
                         creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
    except Exception:
        pass


MOTS_DE_PASSE_DEFAUT = (("admin", "admin"), ("admin", "password"),
                        ("admin", ""), ("root", "root"), ("user", "user"),
                        ("admin", "1234"))


def tester_mots_de_passe_defaut(cibles):
    """Teste quelques identifiants d'usine sur TES équipements du réseau
    local (interfaces web). cibles = [(ip, port)]. Lecture seule : une
    connexion réussie signale juste qu'il faut changer le mot de passe."""
    trouves = []
    for ip, port in cibles:
        try:
            if not ipaddress.ip_address(ip).is_private:
                continue
        except ValueError:
            continue
        for identifiant, mdp in MOTS_DE_PASSE_DEFAUT:
            try:
                gestionnaire = urllib.request.HTTPPasswordMgrWithDefaultRealm()
                gestionnaire.add_password(None, f"http://{ip}:{port}/",
                                          identifiant, mdp)
                ouvreur = urllib.request.build_opener(
                    urllib.request.HTTPBasicAuthHandler(gestionnaire))
                with ouvreur.open(f"http://{ip}:{port}/", timeout=3) as r:
                    if r.status == 200:
                        trouves.append((ip, port, identifiant))
                        break
            except Exception:
                continue
    return trouves


def _ip_via_upnp(timeout=3):
    """Demande l'IP publique directement à ta box (UPnP), sans Internet."""
    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    sock.settimeout(timeout)
    requete = ("M-SEARCH * HTTP/1.1\r\nHOST: 239.255.255.250:1900\r\n"
               "MAN: \"ssdp:discover\"\r\nMX: 2\r\n"
               "ST: urn:schemas-upnp-org:service:WANIPConnection:1\r\n\r\n")
    sock.sendto(requete.encode(), ("239.255.255.250", 1900))
    reponse, _ = sock.recvfrom(4096)
    sock.close()
    m = re.search(r"LOCATION:\s*(\S+)", reponse.decode("utf-8", "replace"),
                  re.IGNORECASE)
    if not m:
        return ""
    with urllib.request.urlopen(m.group(1), timeout=timeout) as r:
        description = r.read(65536).decode("utf-8", "replace")
    base = re.search(r"<URLBase>([^<]+)</URLBase>", description)
    controle = re.search(
        r"WANIPConnection.*?<controlURL>([^<]+)</controlURL>",
        description, re.DOTALL)
    if not controle:
        return ""
    url_controle = urllib.parse.urljoin(
        base.group(1) if base else m.group(1), controle.group(1))
    corps = ('<?xml version="1.0"?>'
             '<s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" '
             's:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">'
             '<s:Body><u:GetExternalIPAddress '
             'xmlns:u="urn:schemas-upnp-org:service:WANIPConnection:1">'
             '</u:GetExternalIPAddress></s:Body></s:Envelope>')
    req = urllib.request.Request(
        url_controle, data=corps.encode(), headers={
            "Content-Type": 'text/xml; charset="utf-8"',
            "SOAPAction": '"urn:schemas-upnp-org:service:WANIPConnection:1'
                          '#GetExternalIPAddress"'})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        reponse_xml = r.read(8192).decode("utf-8", "replace")
    m = re.search(r"<NewExternalIPAddress>([^<]+)</NewExternalIPAddress>",
                  reponse_xml)
    return str(ipaddress.ip_address(m.group(1).strip())) if m else ""


def _extraire_ip_dns(reponse):
    """Lit la première réponse A d'une réponse DNS (myip.opendns.com)."""
    if len(reponse) < 12:
        return ""
    qdcount, ancount = struct.unpack(">HH", reponse[4:8])
    pos = 12
    def saute_nom(pos):
        while pos < len(reponse):
            n = reponse[pos]
            if n == 0:
                return pos + 1
            if n & 0xC0 == 0xC0:      # pointeur de compression
                return pos + 2
            pos += n + 1
        return pos
    for _ in range(qdcount):
        pos = saute_nom(pos) + 4      # QTYPE + QCLASS
    for _ in range(ancount):
        pos = saute_nom(pos)
        if pos + 10 > len(reponse):
            return ""
        rtype, _rclass, _ttl, rdlen = struct.unpack(">HHIH", reponse[pos:pos+10])
        pos += 10
        if rtype == 1 and rdlen == 4 and pos + 4 <= len(reponse):
            return str(ipaddress.ip_address(reponse[pos:pos+4]))
        pos += rdlen
    return ""


def _ip_via_dns(timeout=3):
    """Demande DNS spéciale (myip.opendns.com) : le résolveur répond avec
    ton IP publique, sans passer par le web."""
    requete = bytearray()
    requete += b"\x12\x34\x01\x00\x00\x01\x00\x00\x00\x00\x00\x00"
    for partie in "myip.opendns.com".split("."):
        requete.append(len(partie))
        requete += partie.encode()
    requete += b"\x00\x00\x01\x00\x01"
    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        sock.settimeout(timeout)
        sock.sendto(bytes(requete), ("208.67.222.222", 53))
        reponse, _ = sock.recvfrom(512)
    finally:
        sock.close()
    return _extraire_ip_dns(reponse)


def _ip_via_site(url, timeout):
    req = urllib.request.Request(url, headers={"User-Agent": "ColaNet/1.0"})
    with urllib.request.urlopen(req, timeout=timeout) as r:
        brut = r.read(120).decode("utf-8", "replace").strip()
    return str(ipaddress.ip_address(brut))


def ip_publique(timeout=4, diagnostic=None):
    """Toutes les méthodes partent EN MÊME TEMPS (sites de résolution,
    box via UPnP, DNS OpenDNS) et la première réponse valide gagne.

    Avant la 1.0.1, les méthodes se suivaient : si les sites web étaient
    bloqués chez l'utilisateur, chacun attendait son délai complet avant
    de passer au suivant, et les secours UPnP/DNS n'arrivaient qu'après
    des dizaines de secondes — le bandeau restait sur « résolution… ».
    """
    methodes = [(url.split("/")[2], (lambda u=url: _ip_via_site(u, timeout)))
                for url in SERVICES_IP]
    methodes += [("ta box (UPnP)", lambda: _ip_via_upnp(timeout)),
                 ("DNS OpenDNS", lambda: _ip_via_dns(timeout))]
    resultats = queue.Queue()

    def essaie(nom, methode):
        try:
            ip = methode()
            if not ip and diagnostic is not None:
                diagnostic.append(f"{nom} : pas de réponse")
            resultats.put((ip or "", nom))
        except Exception as e:
            if diagnostic is not None:
                diagnostic.append(f"{nom} : {type(e).__name__}")
            resultats.put(("", nom))

    for nom, methode in methodes:
        threading.Thread(target=essaie, args=(nom, methode),
                         daemon=True).start()
    # Première IPv4 reçue gagne ; une IPv6 n'est gardée qu'en secours
    # si aucune IPv4 n'arrive avant la fin du délai global.
    secours_v6 = None
    echeance = time.monotonic() + timeout + 1
    restantes = len(methodes)
    while restantes and time.monotonic() < echeance:
        try:
            ip, nom = resultats.get(timeout=max(0.05, echeance - time.monotonic()))
        except queue.Empty:
            break
        restantes -= 1
        if not ip:
            continue
        if ipaddress.ip_address(ip).version == 4:
            return ip, nom
        secours_v6 = secours_v6 or (ip, nom)
    return secours_v6 if secours_v6 else ("", "")


def ip_locale():
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        s.connect(("10.255.255.255", 1))
        ip = s.getsockname()[0]
        s.close()
        return ip if not ip.startswith("127.") else ""
    except OSError:
        return ""


def charge_mapping():
    try:
        with open(PORT_MAP_PATH, encoding="utf-8") as f:
            d = json.load(f)
        return d if isinstance(d, dict) else {}
    except (OSError, ValueError):
        return {}


def sauve_mapping(mapping):
    try:
        with open(PORT_MAP_PATH, "w", encoding="utf-8") as f:
            json.dump(mapping, f, ensure_ascii=False, indent=2)
    except OSError:
        pass


def signature_generique(banniere, en_tetes):
    foin = ((banniere or "") + " " + " ".join(f"{k}:{v}" for k, v in (en_tetes or {}).items())).lower()
    return any(re.search(p, foin) for p in SIGNATURES_BOX)


def verdict_facade(mapping, tous_ouverts):
    notes, conseils = [], []
    if not tous_ouverts:
        return ("Façade fermée", 90,
                "Tous les ports testés sont filtrés depuis l'extérieur : la box ne répond à "
                "rien. C'est le comportement attendu d'une configuration saine.",
                ["Rien à faire. Revérifier après avoir ouvert un service."])
    score = min(60, 8 * len(tous_ouverts))
    notes.append(f"{len(tous_ouverts)} port(s) joignable(s) depuis Internet.")
    for port in tous_ouverts:
        if port in (23, 21, 445, 3389, 5900, 2375, 6379, 9200, 7547):
            score += 12
            notes.append(f"Le port {port} ({service_name(port)}) est exposé : surface "
                         "d'attaque majeure depuis l'extérieur.")
            conseils.append(f"Fermer le port {port} s'il n'est pas indispensable, ou le placer "
                            "derrière un VPN.")
    if 80 in tous_ouverts and 443 not in tous_ouverts:
        score += 5
        notes.append("HTTP ouvert sans HTTPS : trafic en clair sur la façade.")
        conseils.append("Rediriger 80 vers 443 sur la box.")
    if mapping:
        notes.append(f"{len(mapping)} redirection(s) UPnP ou manuelle connue(s).")
        orphelines = [p for p in mapping if str(p) not in {str(x) for x in tous_ouverts}]
        if orphelines:
            notes.append(f"Orphelines (cible éteinte ?) : {', '.join(orphelines)}.")
            conseils.append("Supprimer les redirections dont la machine cible n'existe plus : "
                            "elles restent actives et pointent dans le vide.")
    else:
        notes.append("Aucune redirection UPnP déclarée : les ports ouverts le sont à la main, "
                     "ou par un routeur tiers.")
    score = max(0, min(100, score))
    verdict = ("Façade très exposée" if score >= 70 else
               "Façade exposée" if score >= 40 else
               "Façade restreinte" if score >= 15 else "Façade presque fermée")
    if not conseils:
        conseils.append("Façade cohérente. Garder les firmwares à jour.")
    return verdict, score, " ".join(notes), conseils

# ══════════════════════════════════════════════════════════════════════════════
#  MOTEUR
# ══════════════════════════════════════════════════════════════════════════════

@dataclass
class Result:
    ip: str
    port: int
    service: str
    risk: str
    banner: str = ""
    issues: list = field(default_factory=list)
    advices: list = field(default_factory=list)
    extra: dict = field(default_factory=dict)

    def headline(self):
        return max(self.issues, key=lambda x: RISK_ORDER[x[0]])[1] if self.issues else "—"


@dataclass
class HostInfo:
    ip: str
    reverse: str = ""
    rdap: dict = field(default_factory=dict)
    geo: dict = field(default_factory=dict)
    resolved: bool = False
    mac: str = ""
    vendor: str = ""
    name: str = ""
    kind: str = ""
    org: str = ""
    org_conf: str = ""

    def label(self):
        return self.name or self.org or self.vendor or self.reverse or self.ip

    def device_label(self):
        return self.name or self.kind or self.org or self.vendor or "—"


def normalise_mac(raw):
    if not raw:
        return ""
    hexa = re.sub(r"[^0-9a-fA-F]", "", raw).lower()
    if len(hexa) != 12 or hexa in ("000000000000", "ffffffffffff"):
        return ""
    if int(hexa[:2], 16) & 0x01:
        return ""
    return ":".join(hexa[i:i + 2] for i in range(0, 12, 2))


def mac_to_vendor(mac):
    return constructeur(mac.replace(":", "")[:6]) if mac else ""


def inspecte_mac(mac, info=None, ouverts=None, toutes_macs=None):
    info = info or HostInfo(ip="")
    bru = (mac or "").replace(":", "").replace("-", "").lower()
    anomalies = []
    if not mac:
        return {"verdict": "Aucune MAC", "score": 0, "classes": [], "oui": "",
                "vendor": "", "anomalies": [], "multicast": False, "locale": False,
                "explication": "Aucune adresse physique récupérée : hôte sur un autre segment, "
                               "appareil muet, ou table ARP vide."}
    if len(bru) != 12 or not re.fullmatch(r"[0-9a-f]{12}", bru):
        return {"verdict": "Format invalide", "score": 0, "classes": [], "oui": "",
                "vendor": "", "anomalies": [], "multicast": False, "locale": False,
                "explication": f"« {mac} » n'est pas une adresse MAC valide (6 octets hexadécimaux)."}

    premier = int(bru[:2], 16)
    multicast = bool(premier & 0x01)
    locale = bool(premier & 0x02)
    oui = bru[:6]
    vendor = constructeur(oui)
    classe = MAC_CLASSES.get(vendor, "")
    classes = [classe] if classe else []

    if bru in ("000000000000", "ffffffffffff"):
        anomalies.append("zero")
    if multicast:
        anomalies.append("multicast")
    if locale and not vendor:
        anomalies.append("aleatoire")
    elif locale:
        anomalies.append("locale")
    if not vendor and bru not in ("000000000000", "ffffffffffff"):
        anomalies.append("inconnu")

    if vendor and (info.kind or "").lower() in ("terminal / iot grand public", "poste windows") \
            and vendor in MAC_INFRA_FORTS:
        anomalies.append("infra_sur_non_infra")
    if vendor in ("Apple", "Samsung", "Xiaomi") and not locale and not multicast \
            and (info.kind or "") in ("Poste Windows", "Infrastructure réseau"):
        anomalies.append("fixe_sur_nomade")
    if toutes_macs is not None and toutes_macs.get(mac, 0) > 1:
        anomalies.append("dupliquee")

    score = 50
    if vendor:
        score += 35
    elif locale:
        score -= 5
    else:
        score -= 15
    if multicast:
        score -= 20
    if "zero" in anomalies:
        score -= 40
    if "dupliquee" in anomalies:
        score -= 15
    score = max(0, min(100, score))

    if score >= 80:
        verdict = "Identifiée et cohérente"
    elif score >= 55:
        verdict = "Identifiée, à recouper"
    elif score >= 30:
        verdict = "Ambiguë"
    else:
        verdict = "Non fiable"

    if multicast:
        explication = ("Bit I/G levé : adresse de groupe annoncée pour un hôte unique, "
                       "anomalie de couche 2.")
    elif locale and vendor:
        explication = (f"Adresse localement administrée portant un préfixe « {vendor} » : "
                       "constructeur plausible, adresse réécrite (VM, randomisation, MAC forcée).")
    elif locale:
        explication = ("Adresse localement administrée, préfixe non attribué : randomisation "
                       "d'appareil mobile très probable, ou MAC forcée à la main.")
    elif vendor:
        explication = (f"Préfixe universel attribué à « {vendor} », classe "
                       f"« {classe or 'indéterminée'} ». Un préfixe se falsifie facilement : "
                       "ce n'est pas une preuve d'identité.")
    else:
        explication = ("Préfixe universel mais introuvable en ligne (API muette ou base "
                       "incomplète) : constructeur indéterminable, l'adresse reste crédible.")

    return {"verdict": verdict, "score": score, "classes": classes, "oui": oui,
            "vendor": vendor, "anomalies": anomalies, "explication": explication,
            "multicast": multicast, "locale": locale}


def parse_ports(text):
    ports = set()
    for part in text.split(","):
        part = part.strip()
        if not part:
            continue
        if "-" in part:
            a, b = part.split("-", 1)
            a, b = int(a), int(b)
            if a > b:
                a, b = b, a
            ports.update(range(a, b + 1))
        else:
            ports.add(int(part))
    if not ports:
        raise ValueError("Aucun port indiqué.")
    if min(ports) < 1 or max(ports) > 65535:
        raise ValueError("Ports entre 1 et 65535.")
    return sorted(ports)


def parse_targets(text, limit=1024):
    out = []
    for part in re.split(r"[,\s;]+", text.strip()):
        if not part:
            continue
        m = re.match(r"^(\d{1,3}\.\d{1,3}\.\d{1,3}\.)(\d{1,3})-(\d{1,3})$", part)
        if "/" in part:
            net = ipaddress.ip_network(part, strict=False)
            if net.num_addresses > limit + 2:
                raise ValueError(f"Réseau trop grand ({net.num_addresses}). Max {limit}.")
            out.extend([str(net.network_address)] if net.num_addresses == 1
                       else [str(h) for h in net.hosts()])
        elif m:
            base, a, b = m.group(1), int(m.group(2)), int(m.group(3))
            if a > b or b > 255:
                raise ValueError(f"Plage invalide : {part}")
            out.extend(f"{base}{i}" for i in range(a, b + 1))
        else:
            try:
                ipaddress.ip_address(part)
                out.append(part)
            except ValueError:
                try:
                    out.append(socket.gethostbyname(part))
                except OSError:
                    raise ValueError(f"Impossible de résoudre « {part} ».")
    seen, uniq = set(), []
    for ip in out:
        if ip not in seen:
            seen.add(ip)
            uniq.append(ip)
    if len(uniq) > limit:
        raise ValueError(f"Trop de cibles ({len(uniq)}). Max {limit}.")
    return uniq


def is_private(ip):
    a = ipaddress.ip_address(ip)
    return a.is_private or a.is_loopback or a.is_link_local


def local_interfaces():
    out = []
    try:
        if sys.platform == "win32":
            txt = subprocess.run(["ipconfig"], capture_output=True, text=True, timeout=5,
                                 errors="replace",
                                 creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0)).stdout
            cur = None
            for line in txt.splitlines():
                m = re.search(r"IPv4.*?:\s*(\d+\.\d+\.\d+\.\d+)", line)
                if m and not m.group(1).startswith("127."):
                    cur = m.group(1)
                m2 = re.search(r"(?:Subnet|Masque).*?:\s*(\d+\.\d+\.\d+\.\d+)", line)
                if m2 and cur:
                    try:
                        out.append((cur, ipaddress.IPv4Network(f"0.0.0.0/{m2.group(1)}").prefixlen))
                    except ValueError:
                        pass
                    cur = None
        elif sys.platform == "darwin":
            txt = subprocess.run(["ifconfig"], capture_output=True, text=True, timeout=5,
                                 errors="replace").stdout
            for m in re.finditer(r"inet (\d+\.\d+\.\d+\.\d+) netmask (0x[0-9a-f]+)", txt):
                if not m.group(1).startswith("127."):
                    out.append((m.group(1), bin(int(m.group(2), 16)).count("1")))
        else:
            txt = subprocess.run(["ip", "-4", "-o", "addr"], capture_output=True,
                                 text=True, timeout=5, errors="replace").stdout
            for line in txt.splitlines():
                m = re.search(r"inet (\d+\.\d+\.\d+\.\d+)/(\d+)", line)
                if m and not m.group(1).startswith("127."):
                    out.append((m.group(1), int(m.group(2))))
    except (OSError, subprocess.SubprocessError, ValueError):
        pass
    return out


# ══════════════════════════════════════════════════════════════════════════════
#  WI-FI À PROXIMITÉ
#  Liste passive des réseaux que la carte Wi-Fi de CE poste capte déjà
#  (balises/beacons publiques) — exactement l'équivalent du sélecteur Wi-Fi
#  de Windows/macOS/ton téléphone. Aucune association, aucune tentative de
#  déchiffrement : uniquement SSID, BSSID (MAC du point d'accès), canal,
#  signal et type de sécurité annoncé.
# ══════════════════════════════════════════════════════════════════════════════

def scan_wifi(timeout=10):
    """Renvoie (liste_de_reseaux, message_erreur, sortie_brute). liste_de_reseaux
    est une liste de dict {ssid, bssid, signal, canal, securite}. En cas d'échec,
    la liste est vide et message_erreur explique pourquoi (jamais une exception
    silencieuse). sortie_brute est le texte exact renvoyé par l'utilitaire système
    (netsh/nmcli/airport), gardé pour affichage diagnostic dans l'interface : sans
    lui, un problème de parsing propre à une configuration précise (locale
    Windows, pilote, etc.) est impossible à corriger à distance."""
    try:
        if sys.platform == "win32":
            return _scan_wifi_windows(timeout)
        if sys.platform == "darwin":
            return _scan_wifi_macos(timeout)
        return _scan_wifi_linux(timeout)
    except Exception as e:
        return [], f"{type(e).__name__}: {e}", ""


def _declenche_scan_actif_windows(attente=2.5):
    """netsh lit le cache de balayage Wi-Fi de Windows, qui peut rester figé
    sur le réseau déjà connecté tant qu'une analyse active n'a pas été
    redéclenchée (c'est pourquoi un seul réseau remonte parfois). On déclenche
    ici une vraie analyse via l'API WLAN native (wlanapi.dll — la même que
    celle qu'utilise le sélecteur Wi-Fi de Windows), puis on laisse le temps
    au pilote de la carte de remonter les résultats avant d'appeler netsh.
    Best-effort : si quoi que ce soit échoue (service wlansvc arrêté, DLL
    absente, droits insuffisants...), on abandonne silencieusement et on
    continue avec netsh seul — jamais pire qu'avant cet ajout."""
    try:
        import ctypes

        class GUID(ctypes.Structure):
            _fields_ = [("Data1", ctypes.c_ulong), ("Data2", ctypes.c_ushort),
                       ("Data3", ctypes.c_ushort), ("Data4", ctypes.c_ubyte * 8)]

        class WLAN_INTERFACE_INFO(ctypes.Structure):
            _fields_ = [("InterfaceGuid", GUID),
                       ("strInterfaceDescription", ctypes.c_wchar * 256),
                       ("isState", ctypes.c_uint)]

        class WLAN_INTERFACE_INFO_LIST(ctypes.Structure):
            _fields_ = [("dwNumberOfItems", ctypes.c_uint), ("dwIndex", ctypes.c_uint),
                       ("InterfaceInfo", WLAN_INTERFACE_INFO * 1)]

        wlanapi = ctypes.windll.wlanapi
        h_client = ctypes.c_void_p()
        version_negociee = ctypes.c_uint()
        if wlanapi.WlanOpenHandle(2, None, ctypes.byref(version_negociee),
                                  ctypes.byref(h_client)) != 0:
            return
        try:
            p_liste = ctypes.POINTER(WLAN_INTERFACE_INFO_LIST)()
            if wlanapi.WlanEnumInterfaces(h_client, None, ctypes.byref(p_liste)) != 0:
                return
            try:
                n = p_liste.contents.dwNumberOfItems
                if n <= 0:
                    return
                items = ctypes.cast(
                    ctypes.addressof(p_liste.contents) + 8,  # après les 2 DWORD d'en-tête
                    ctypes.POINTER(WLAN_INTERFACE_INFO * n)).contents
                une_analyse_lancee = False
                for i in range(n):
                    rc = wlanapi.WlanScan(h_client, ctypes.byref(items[i].InterfaceGuid),
                                         None, None, None)
                    une_analyse_lancee = une_analyse_lancee or (rc == 0)
                if une_analyse_lancee:
                    time.sleep(attente)
            finally:
                wlanapi.WlanFreeMemory(p_liste)
        finally:
            wlanapi.WlanCloseHandle(h_client, None)
    except Exception:
        pass


def _decode_sortie_console_windows(data):
    """Les utilitaires console Windows (netsh inclus) écrivent dans la page de
    code OEM active de la console, qui N'EST PAS celle que Python suppose par
    défaut avec text=True (page de code ANSI, ex. cp1252). Ce décalage corrompt
    silencieusement tout caractère accentué ou espace insécable : un espace
    insécable UTF-8 (octets C2 A0) mal décodé en cp1252 devient littéralement
    « Â » suivi d'un espace — exactement ce qui apparaît dans « WPA2Â -Â
    Personnel » au lieu de « WPA2 - Personnel ». On essaie donc plusieurs pages
    de code et on garde la première qui ne produit aucun caractère de
    remplacement, plutôt que de décoder en aveugle avec errors="replace"."""
    candidats = []
    try:
        import ctypes
        code_oem = ctypes.windll.kernel32.GetOEMCP()
        if code_oem:
            candidats.append(f"cp{code_oem}")
    except Exception:
        pass
    candidats += ["utf-8", "cp1252", "cp850", "cp437"]
    for enc in candidats:
        try:
            texte = data.decode(enc)
        except (UnicodeDecodeError, LookupError):
            continue
        if "�" not in texte:
            return texte
    return data.decode("utf-8", errors="replace")


def _wsl_disponible():
    """Dit si un vrai sous-système Linux (WSL) est installé et utilisable sur
    cette machine Windows. Ne lance jamais rien côté Linux : -l -q liste juste
    les distributions installées, très rapide."""
    if sys.platform != "win32":
        return False
    try:
        if not (shutil.which("wsl") or shutil.which("wsl.exe")):
            return False
        r = subprocess.run(["wsl.exe", "-l", "-q"], capture_output=True, timeout=5,
                           creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
        return r.returncode == 0
    except Exception:
        return False


class _SessionTelnet:
    """Client telnet intégré (socket brut + négociation minimale du protocole
    RFC 854 : IAC DO/DONT/WILL/WONT), pour que `telnet` fonctionne nativement
    dans le terminal SANS dépendre d'un client telnet installé sur le système
    — donc aussi tel quel dans l'exécutable autonome (.exe), sans rien à
    activer ni installer. Expose la même interface que _SessionTermPosix/
    _SessionTermWindows (lire/ecrire/vivant/pid/fermer) pour se brancher sur
    la même boucle de terminal.

    Politique de négociation volontairement simple et sans état complexe :
    on accepte ECHO et SUPPRESS_GO_AHEAD (options 1 et 3 — nécessaires pour
    un comportement correct avec la plupart des serveurs, y compris le mode
    mot de passe masqué), on refuse tout le reste. Suffisant pour dialoguer
    avec l'immense majorité des équipements (routeurs, switchs, IoT...) qui
    exposent un accès telnet."""

    IAC, DONT, DO, WONT, WILL, SB, SE = 255, 254, 253, 252, 251, 250, 240
    _OPTIONS_ACCEPTEES = (1, 3)  # ECHO, SUPPRESS_GO_AHEAD

    def __init__(self, hote, port, timeout=6, colonnes=80, lignes=24):
        self._sock = socket.create_connection((hote, port), timeout=timeout)
        self._sock.settimeout(0.2)
        self._vivant = True
        self._tampon = b""
        # Décodeur incrémental : un caractère UTF-8 coupé entre deux
        # lectures réseau ne doit pas devenir un caractère de remplacement.
        self._decodeur = codecs.getincrementaldecoder("utf-8")("replace")
        self._colonnes, self._lignes = colonnes, lignes
        self._naws_actif = False

    def _traiter_iac(self, data):
        """Retire les séquences IAC de négociation (en y répondant au
        passage) et retourne le texte restant, celui à afficher. Remet
        toujours self._tampon à plat d'abord : il n'est réarmé que si cet
        appel se termine sur une séquence IAC incomplète (coupure réseau en
        plein milieu), sinon il doit rester vide."""
        self._tampon = b""
        sortie = bytearray()
        i, n = 0, len(data)
        while i < n:
            b = data[i]
            if b != self.IAC:
                sortie.append(b)
                i += 1
                continue
            if i + 1 >= n:
                self._tampon = data[i:]
                break
            cmd = data[i + 1]
            if cmd == self.IAC:
                sortie.append(self.IAC)
                i += 2
                continue
            if cmd in (self.DO, self.DONT, self.WILL, self.WONT):
                if i + 2 >= n:
                    self._tampon = data[i:]
                    break
                self._repondre(cmd, data[i + 2])
                i += 3
                continue
            if cmd == self.SB:
                fin = data.find(bytes([self.IAC, self.SE]), i + 2)
                if fin == -1:
                    self._tampon = data[i:]
                    break
                i = fin + 2
                continue
            i += 2  # autre commande IAC à 2 octets (NOP, AYT...) : ignorée.
        return bytes(sortie)

    def _repondre(self, cmd, opt):
        if cmd == self.WILL:
            reponse = self.DO if opt in self._OPTIONS_ACCEPTEES else self.DONT
        elif cmd == self.DO and opt == 31:
            # NAWS (RFC 1073) : le serveur veut la taille de notre fenêtre,
            # indispensable aux programmes plein écran distants.
            reponse = self.WILL
            self._naws_actif = True
        elif cmd == self.DO:
            reponse = self.WONT
        else:
            return  # DONT/WONT venant du serveur : rien à répondre.
        try:
            self._sock.sendall(bytes([self.IAC, reponse, opt]))
            if cmd == self.DO and opt == 31:
                self._envoyer_naws()
        except OSError:
            pass

    def _envoyer_naws(self):
        def doubler(valeur):
            brut = struct.pack(">H", max(0, min(65535, int(valeur))))
            return brut.replace(bytes([self.IAC]), bytes([self.IAC, self.IAC]))
        try:
            self._sock.sendall(bytes([self.IAC, self.SB, 31])
                               + doubler(self._colonnes)
                               + doubler(self._lignes)
                               + bytes([self.IAC, self.SE]))
        except OSError:
            self._vivant = False

    def redimensionner(self, colonnes, lignes):
        self._colonnes, self._lignes = colonnes, lignes
        if self._naws_actif:
            self._envoyer_naws()
        return True

    def lire(self, delai=0.2):
        try:
            self._sock.settimeout(delai)
            data = self._sock.recv(65536)
        except socket.timeout:
            return ""
        except OSError:
            self._vivant = False
            return ""
        if not data:
            self._vivant = False
            return ""
        texte = self._traiter_iac(self._tampon + data)
        return self._decodeur.decode(texte)

    def ecrire(self, texte):
        try:
            brut = texte.replace("\n", "\r\n").encode("utf-8", "replace")
            brut = brut.replace(bytes([self.IAC]), bytes([self.IAC, self.IAC]))
            self._sock.sendall(brut)
        except OSError:
            self._vivant = False

    def vivant(self):
        return self._vivant

    def pid(self):
        return None

    def fermer(self):
        try:
            self._sock.close()
        except Exception:
            pass


# ── Session de terminal avec un vrai pseudo-terminal (TTY) ──────────────────
# Sans ça, des programmes comme ssh, sudo ou tout ce qui demande un mot de
# passe interactif refusent de fonctionner (« Pseudo-terminal will not be
# allocated because stdin is not a terminal. ») : ils exigent un vrai
# terminal, pas un simple tube stdin/stdout. Un vrai terminal (cmd.exe, bash,
# PowerShell...) en fournit toujours un ; un Popen avec de simples pipes, non.
#
# POSIX (Linux/Unix, et le shell natif à l'intérieur de WSL) : le module
# standard `pty` suffit, aucune dépendance à ajouter.
# Windows : il n'existe pas d'équivalent dans la bibliothèque standard, il
# faut passer par l'API ConPTY de Windows via le paquet `pywinpty` — installé
# automatiquement au besoin, comme reportlab pour les rapports PDF.

_RE_ANSI_TOUT = re.compile(
    "\x1b\\[([0-9;:]*)m"                      # SGR : couleurs, gras, reset...
    "|\x1b\\[[0-?]*[ -/]*[@-~]"                # autres séquences CSI : curseur, modes...
    "|\x1b\\][^\x07\x1b]*(?:\x07|\x1b\\\\)"    # séquences OSC : titre de fenêtre...
    "|\x1b[@-Z\\\\-_]"                         # séquences courtes à 2 caractères
)

# Palette ANSI 16 couleurs (standard 30-37/90-97 pour le texte, 40-47/100-107
# pour le fond), choisie pour rester lisible sur le fond très sombre
# (#05080e) de la zone de terminal de ColaNet plutôt que les couleurs "pures"
# habituelles d'un terminal (trop agressives sur un thème aussi sombre).
_ANSI_FG = {
    30: "#51565f", 31: "#fb7185", 32: "#4ade80", 33: "#fbbf24",
    34: "#60a5fa", 35: "#c084fc", 36: "#22d3ee", 37: "#c9d6e8",
    90: "#7b8396", 91: "#fda4af", 92: "#86efac", 93: "#fde68a",
    94: "#93c5fd", 95: "#e9d5ff", 96: "#67e8f9", 97: "#ffffff",
}
_ANSI_BG = {
    40: "#1b1e2b", 41: "#7f1d2e", 42: "#14532d", 43: "#78350f",
    44: "#1e3a5f", 45: "#581c87", 46: "#164e63", 47: "#3a3f55",
    100: "#30333f", 101: "#9f1239", 102: "#166534", 103: "#92400e",
    104: "#1e40af", 105: "#6b21a8", 106: "#155e75", 107: "#55596e",
}


# ── Émulateur d'écran VT/xterm (lot 4) ───────────────────────────────────────
# Noyau pur et auto-contenu (aucune dépendance externe) pour que les
# programmes plein écran (vim, less, htop/top, nano…) fonctionnent dans le
# terminal : grille de cellules caractère+attributs, curseur, effacements,
# insertions/suppressions, région de défilement, écran alternatif, couleurs
# 16/256/truecolor, caractères larges/combinants, séquences coupées entre
# deux lectures du PTY. Testable sans interface : nourrir feed() avec du
# texte, lire la grille via texte_ligne()/cellule().
#
# feed() retourne aussi le texte survenu HORS écran alternatif, séquences
# comprises : l'UI l'envoie au rendu historique existant (défilement, Ctrl+F,
# surlignage d'erreurs, export), pendant que tout ce qui se passe dans
# l'écran alternatif ne va que dans la grille — comme un vrai terminal, où
# quitter vim restaure l'écran et l'historique d'avant.
TERM_ATTR_GRAS = 1
TERM_ATTR_ATTENUE = 2
TERM_ATTR_ITALIQUE = 4
TERM_ATTR_SOULIGNE = 8
TERM_ATTR_CLIGNOTANT = 16
TERM_ATTR_INVERSE = 32
TERM_ATTR_INVISIBLE = 64
TERM_ATTR_BARRE = 128

# Caractères de dessin DEC (ESC ( 0) utilisés par beaucoup de programmes
# plein écran pour tracer cadres et séparateurs.
_DEC_GRAPHICS = {
    "`": "◆", "a": "▒", "b": "␉", "c": "␌", "d": "␍", "e": "␊",
    "f": "°", "g": "±", "h": "␤", "i": "␋", "j": "┘", "k": "┐",
    "l": "┌", "m": "└", "n": "┼", "o": "⎺", "p": "⎻", "q": "─",
    "r": "⎼", "s": "⎽", "t": "├", "u": "┤", "v": "┴", "w": "┬",
    "x": "│", "y": "≤", "z": "≥", "{": "π", "|": "≠", "}": "£",
    "~": "·", "_": " ",
}


def couleur_ansi_hex(couleur, avant_plan=True, gras=False):
    """Résout une couleur d'attribut en hexadécimal Tk. Pure.

    couleur : None (défaut du thème), ("idx", 0-255) palette xterm, ou
    ("rgb", r, g, b) truecolor. Le gras éclaircit les 8 couleurs de base
    au premier plan, comme la plupart des terminaux."""
    if couleur is None:
        return "#c9d6e8" if avant_plan else "#05080e"
    genre = couleur[0]
    if genre == "rgb":
        r, g, b = (max(0, min(255, int(v))) for v in couleur[1:4])
        return f"#{r:02x}{g:02x}{b:02x}"
    n = max(0, min(255, int(couleur[1])))
    if avant_plan and gras and n < 8:
        n += 8
    if n < 8:
        return (_ANSI_FG if avant_plan else _ANSI_BG)[(30 if avant_plan else 40) + n]
    if n < 16:
        return (_ANSI_FG if avant_plan else _ANSI_BG)[(90 if avant_plan else 100) + n - 8]
    if n < 232:
        n -= 16
        niveaux = (0, 95, 135, 175, 215, 255)
        r, g, b = niveaux[n // 36], niveaux[(n // 6) % 6], niveaux[n % 6]
        return f"#{r:02x}{g:02x}{b:02x}"
    gris = 8 + 10 * (n - 232)
    return f"#{gris:02x}{gris:02x}{gris:02x}"


def _largeur_caractere(ch):
    """Largeur d'affichage d'un caractère : 0 combinant, 2 large, sinon 1."""
    if unicodedata.combining(ch) or unicodedata.category(ch) in ("Mn", "Me", "Cf"):
        return 0
    if unicodedata.east_asian_width(ch) in ("W", "F"):
        return 2
    return 1


class _EmulateurTerminal:
    """Émulateur d'écran VT100/xterm minimal mais complet pour l'usage
    plein écran courant. Une instance par onglet de terminal."""

    def __init__(self, colonnes=80, lignes=24):
        self.colonnes = max(2, min(400, int(colonnes or 80)))
        self.lignes = max(1, min(200, int(lignes or 24)))
        self.titre = ""
        self._etat = "ground"       # ground/esc/csi/osc/chaine/charset
        self._seq_brute = ""        # séquence en cours, pour le rendu historique
        self._csi_brut = ""
        self._osc_brut = ""
        self._osc_echap = False
        self._chaine_echap = False
        self._charset_cible = 0
        self.lignes_modifiees = set()
        self._initialiser_ecran()

    # ── État d'écran ─────────────────────────────────────────────────────
    def _cellule_vide(self, fond=None):
        # [caractère, couleur avant, couleur fond, attributs, largeur]
        # largeur 0 = case de continuation d'un caractère large.
        return [" ", None, fond, 0, 1]

    def _grille_vide(self):
        return [[self._cellule_vide() for _ in range(self.colonnes)]
                for _ in range(self.lignes)]

    def _initialiser_ecran(self):
        self.grille = self._grille_vide()
        self._grille_normale = None     # sauvegardée pendant l'écran alternatif
        self._curseur_normal = None
        self.ecran_alternatif = False
        # Prise de contrôle sans écran alternatif (top…) : grille affichée
        # aussi, détectée par indicateurs forts, voir _evaluer_controle.
        self.controle_ecran = False
        self._indicateurs_controle = set()
        self._indicateurs_sortie = set()
        self._controle_dessin = False
        self.cx = 0
        self.cy = 0
        self._en_attente_retour = False  # dernier caractère en dernière colonne
        self.fg = None
        self.bg = None
        self.attrs = 0
        self.curseur_visible = True
        self.mode_curseur_application = False
        self.collage_bracketed = False
        self.souris_active = False       # suivie mais non transmise (limite doc)
        self._retour_auto = True
        self._mode_insertion = False
        self._mode_origine = False
        self._region_haut = 0
        self._region_bas = self.lignes - 1
        self._curseur_sauve = None
        self._charsets = ["B", "B"]      # G0, G1
        self._charset_actif = 0
        self._tabulations = set(range(8, self.colonnes, 8))
        self._dernier_caractere = ""
        self._derniere_cellule = None
        self.lignes_modifiees = set(range(self.lignes))

    def reinitialiser(self):
        """Nouvelle commande : écran et modes remis à zéro, taille conservée."""
        etat, seq = self._etat, self._seq_brute
        self._initialiser_ecran()
        self._etat, self._seq_brute = "ground", ""
        self._csi_brut = self._osc_brut = ""

    @property
    def plein_ecran_requis(self):
        """La grille doit-elle être affichée ? Écran alternatif ou prise
        de contrôle de l'écran sans écran alternatif (top…)."""
        return self.ecran_alternatif or self.controle_ecran

    def forcer_sortie_alternatif(self):
        """Sortie forcée du plein écran (programme tué, interrupteur de
        repli désactivé) : restaure la grille/historique normal."""
        sorti = False
        if self.controle_ecran:
            self.controle_ecran = False
            self._indicateurs_controle = set()
            self._indicateurs_sortie = set()
            self._controle_dessin = False
            sorti = True
        if self.ecran_alternatif:
            self._basculer_alternatif(False)
            sorti = True
        return sorti

    def _evaluer_controle(self):
        """Détecte un programme qui prend l'écran sans écran alternatif.

        Il faut au moins deux indicateurs forts (curseur masqué, touches
        curseur application, clavier application, région de défilement,
        souris) ET un geste de dessin (effacement d'écran, positionnement
        absolu, région) : un simple « clear » (ESC[H ESC[2J) ne déclenche
        rien, top (les trois indicateurs + effacement) déclenche. La
        sortie demande deux séquences inverses (curseur réaffiché, touches
        curseur normales, clavier normal), comme top en quittant."""
        if self.ecran_alternatif:
            return
        if not self.controle_ecran:
            if len(self._indicateurs_controle) >= 2 and self._controle_dessin:
                self.controle_ecran = True
                self._indicateurs_sortie = set()
                self.lignes_modifiees = set(range(self.lignes))
        elif len(self._indicateurs_sortie) >= 2:
            self.controle_ecran = False
            self._indicateurs_controle = set()
            self._indicateurs_sortie = set()
            self._controle_dessin = False

    def effacer_ecran(self):
        self.grille = self._grille_vide()
        self.cx = self.cy = 0
        self._en_attente_retour = False
        self.lignes_modifiees = set(range(self.lignes))

    # ── Lecture de la grille (UI et tests) ───────────────────────────────
    def cellule(self, x, y):
        """(caractère, fg, bg, attrs, largeur) à la colonne x, ligne y."""
        if 0 <= y < self.lignes and 0 <= x < self.colonnes:
            return tuple(self.grille[y][x])
        return (" ", None, None, 0, 1)

    def texte_ligne(self, y):
        if not 0 <= y < self.lignes:
            return ""
        return "".join(c[0] for c in self.grille[y] if c[4] != 0).rstrip()

    def texte_ecran(self):
        return "\n".join(self.texte_ligne(y) for y in range(self.lignes))

    def consommer_lignes_modifiees(self):
        lignes = self.lignes_modifiees
        self.lignes_modifiees = set()
        return lignes

    def _sale(self, *lignes):
        for ligne in lignes:
            if 0 <= ligne < self.lignes:
                self.lignes_modifiees.add(ligne)

    def _sale_plage(self, haut, bas):
        for ligne in range(max(0, haut), min(self.lignes - 1, bas) + 1):
            self.lignes_modifiees.add(ligne)

    # ── Redimensionnement ────────────────────────────────────────────────
    def redimensionner(self, colonnes, lignes):
        colonnes = max(2, min(400, int(colonnes or self.colonnes)))
        lignes = max(1, min(200, int(lignes or self.lignes)))
        if colonnes == self.colonnes and lignes == self.lignes:
            return False
        self.grille = self._redimensionner_grille(self.grille, colonnes, lignes)
        if self._grille_normale is not None:
            self._grille_normale = self._redimensionner_grille(
                self._grille_normale, colonnes, lignes)
        self.colonnes, self.lignes = colonnes, lignes
        self.cx = min(self.cx, colonnes - 1)
        self.cy = min(self.cy, lignes - 1)
        self._region_haut = min(self._region_haut, lignes - 1)
        self._region_bas = lignes - 1
        if self._region_bas <= self._region_haut:
            self._region_haut = 0
        self._en_attente_retour = False
        self._tabulations = {t for t in self._tabulations if t < colonnes}
        self.lignes_modifiees = set(range(lignes))
        return True

    def _redimensionner_grille(self, grille, colonnes, lignes):
        # Contenu conservé en haut à gauche ; un caractère large coupé par
        # le nouveau bord droit est remplacé par un espace.
        nouvelle = []
        for y in range(lignes):
            if y < len(grille):
                ligne = [list(c) for c in grille[y][:colonnes]]
            else:
                ligne = []
            while len(ligne) < colonnes:
                ligne.append(self._cellule_vide())
            if ligne and ligne[-1][4] == 2:
                ligne[-1] = self._cellule_vide(ligne[-1][2])
            if ligne and ligne[-1][4] == 0 and colonnes > 1 \
                    and ligne[-2][4] != 2:
                ligne[-1] = self._cellule_vide(ligne[-1][2])
            nouvelle.append(ligne)
        return nouvelle

    # ── Primitives d'écran ───────────────────────────────────────────────
    def _fond_effacement(self):
        return self.bg

    def _effacer_plage(self, y, x1, x2):
        if not 0 <= y < self.lignes:
            return
        for x in range(max(0, x1), min(self.colonnes - 1, x2) + 1):
            self.grille[y][x] = self._cellule_vide(self._fond_effacement())
        self._sale(y)

    def _defiler_haut(self, n, haut=None, bas=None):
        haut = self._region_haut if haut is None else haut
        bas = self._region_bas if bas is None else bas
        n = max(0, min(n, bas - haut + 1))
        if not n:
            return
        for _ in range(n):
            del self.grille[haut]
            self.grille.insert(bas, [self._cellule_vide(self._fond_effacement())
                                     for _ in range(self.colonnes)])
        self._sale_plage(haut, bas)

    def _defiler_bas(self, n, haut=None, bas=None):
        haut = self._region_haut if haut is None else haut
        bas = self._region_bas if bas is None else bas
        n = max(0, min(n, bas - haut + 1))
        if not n:
            return
        for _ in range(n):
            del self.grille[bas]
            self.grille.insert(haut, [self._cellule_vide(self._fond_effacement())
                                      for _ in range(self.colonnes)])
        self._sale_plage(haut, bas)

    def _saut_ligne(self):
        self._en_attente_retour = False
        if self.cy == self._region_bas:
            self._defiler_haut(1)
        elif self.cy < self.lignes - 1:
            self.cy += 1

    def _index_inverse(self):
        self._en_attente_retour = False
        if self.cy == self._region_haut:
            self._defiler_bas(1)
        elif self.cy > 0:
            self.cy -= 1

    def _poser_caractere(self, ch):
        if self._charsets[self._charset_actif] == "0":
            ch = _DEC_GRAPHICS.get(ch, ch)
        largeur = _largeur_caractere(ch)
        if largeur == 0:
            # Combinant : rattaché à la cellule précédente.
            if self._derniere_cellule is not None:
                x, y = self._derniere_cellule
                if 0 <= y < self.lignes and 0 <= x < self.colonnes:
                    self.grille[y][x][0] += ch
                    self._sale(y)
            return
        if self._en_attente_retour and self._retour_auto:
            self.cx = 0
            self._saut_ligne()
        self._en_attente_retour = False
        if largeur == 2 and self.cx == self.colonnes - 1:
            if self._retour_auto:
                self.cx = 0
                self._saut_ligne()
            else:
                largeur = 1
                ch = " "
        if self._mode_insertion:
            ligne = self.grille[self.cy]
            for _ in range(largeur):
                ligne.insert(self.cx, self._cellule_vide(self._fond_effacement()))
                ligne.pop()
        self.grille[self.cy][self.cx] = [ch, self.fg, self.bg, self.attrs,
                                         largeur]
        if largeur == 2 and self.cx + 1 < self.colonnes:
            self.grille[self.cy][self.cx + 1] = ["", self.fg, self.bg,
                                                 self.attrs, 0]
        self._derniere_cellule = (self.cx, self.cy)
        self._dernier_caractere = ch
        self._sale(self.cy)
        if self.cx + largeur >= self.colonnes:
            self.cx = self.colonnes - 1
            self._en_attente_retour = True
        else:
            self.cx += largeur

    def _basculer_alternatif(self, entrer):
        if entrer == self.ecran_alternatif:
            return
        if entrer:
            self._grille_normale = self.grille
            self._curseur_normal = (self.cx, self.cy)
            self.grille = self._grille_vide()
            self.cx = self.cy = 0
            self.ecran_alternatif = True
        else:
            if self._grille_normale is not None:
                self.grille = self._grille_normale
                self._grille_normale = None
            if self._curseur_normal is not None:
                self.cx, self.cy = self._curseur_normal
                self._curseur_normal = None
            self.ecran_alternatif = False
        self._en_attente_retour = False
        self._region_haut, self._region_bas = 0, self.lignes - 1
        self.lignes_modifiees = set(range(self.lignes))

    def _sauver_curseur(self):
        self._curseur_sauve = {
            "cx": self.cx, "cy": self.cy, "fg": self.fg, "bg": self.bg,
            "attrs": self.attrs, "charsets": list(self._charsets),
            "charset_actif": self._charset_actif,
            "retour_auto": self._retour_auto,
            "mode_origine": self._mode_origine}

    def _restaurer_curseur(self):
        sauve = self._curseur_sauve
        if not sauve:
            return
        self.cx = min(sauve["cx"], self.colonnes - 1)
        self.cy = min(sauve["cy"], self.lignes - 1)
        self.fg, self.bg, self.attrs = sauve["fg"], sauve["bg"], sauve["attrs"]
        self._charsets = list(sauve["charsets"])
        self._charset_actif = sauve["charset_actif"]
        self._retour_auto = sauve["retour_auto"]
        self._mode_origine = sauve["mode_origine"]
        self._en_attente_retour = False

    # ── Analyse du flux ──────────────────────────────────────────────────
    def feed(self, texte):
        """Nourrit l'émulateur avec un morceau de sortie du PTY.

        Retourne {"normal": texte survenu hors écran alternatif (à rendre
        dans l'historique), "reponses": [réponses à renvoyer au PTY],
        "alt_change": l'écran alternatif vient d'entrer/sortir}.
        Une séquence coupée en fin de morceau est conservée pour le suivant."""
        normal = []
        reponses = []
        alt_avant = self.plein_ecran_requis
        for ch in texte or "":
            self._analyser_caractere(ch, normal, reponses)
        return {"normal": "".join(normal), "reponses": reponses,
                "alt_change": self.plein_ecran_requis != alt_avant}

    def _analyser_caractere(self, ch, normal, reponses):
        etat = self._etat
        if etat == "ground":
            self._caractere_sol(ch, normal)
        elif etat == "esc":
            self._seq_brute += ch
            if ch == "[":
                self._etat, self._csi_brut = "csi", ""
            elif ch == "]":
                self._etat, self._osc_brut, self._osc_echap = "osc", "", False
            elif ch in "PX^_":
                self._etat, self._chaine_echap = "chaine", False
            elif ch in "()*+":
                self._etat = "charset"
                self._charset_cible = "()*+".index(ch)
            elif ch in "#%":
                self._etat = "esc_inter"
            elif ch == "\x1b":
                self._seq_brute = "\x1b"  # ESC ESC : on repart proprement
            elif "@" <= ch <= "~":
                self._etat = "ground"
                self._sequence_esc(ch, normal)
                self._seq_brute = ""
            else:
                # Caractère de contrôle au milieu d'une séquence : abandon.
                self._etat, self._seq_brute = "ground", ""
                self._caractere_sol(ch, normal)
        elif etat in ("charset", "esc_inter"):
            self._seq_brute += ch
            if etat == "charset" and self._charset_cible < 2:
                self._charsets[self._charset_cible] = ch
            elif self._seq_brute == "\x1b#8":
                # DECALN : motif d'alignement, remplit l'écran de « E ».
                for y in range(self.lignes):
                    for x in range(self.colonnes):
                        self.grille[y][x] = ["E", self.fg, self.bg,
                                             self.attrs, 1]
                self.lignes_modifiees = set(range(self.lignes))
            self._etat = "ground"
            if not self.plein_ecran_requis:
                normal.append(self._seq_brute)
            self._seq_brute = ""
        elif etat == "csi":
            self._seq_brute += ch
            if "@" <= ch <= "~":
                brut, seq = self._csi_brut, self._seq_brute
                self._etat, self._csi_brut, self._seq_brute = "ground", "", ""
                avant = self.plein_ecran_requis
                self._sequence_csi(brut, ch, reponses)
                if not avant and not self.plein_ecran_requis:
                    normal.append(seq)
            elif ch == "\x1b":
                self._etat, self._seq_brute = "esc", "\x1b"
            elif ord(ch) < 0x20:
                pass  # contrôle ignoré dans une CSI
            else:
                self._csi_brut += ch
                if len(self._csi_brut) > 256:
                    self._etat, self._csi_brut, self._seq_brute = \
                        "ground", "", ""
        elif etat == "osc":
            if self._osc_echap:
                self._seq_brute += ch
                self._osc_echap = False
                if ch == "\\":
                    self._fin_osc(normal)
                else:
                    # ESC suivi d'autre chose : OSC abandonnée, nouvelle séquence.
                    self._etat, self._seq_brute = "esc", "\x1b"
                    self._analyser_caractere(ch, normal, reponses)
            elif ch == "\x07":
                self._seq_brute += ch
                self._fin_osc(normal)
            elif ch == "\x1b":
                self._seq_brute += ch
                self._osc_echap = True
            else:
                if len(self._osc_brut) < 4096:
                    self._osc_brut += ch
                if len(self._seq_brute) < 4096:
                    self._seq_brute += ch
        elif etat == "chaine":
            # DCS/APC/PM/SOS : contenu ignoré jusqu'au ST (ESC \).
            if self._chaine_echap:
                self._chaine_echap = False
                if ch == "\\":
                    self._etat, self._seq_brute = "ground", ""
                else:
                    self._etat, self._seq_brute = "esc", "\x1b"
                    self._analyser_caractere(ch, normal, reponses)
            elif ch == "\x1b":
                self._chaine_echap = True
            elif ch == "\x07" and self._seq_brute.startswith("\x1b_"):
                self._etat, self._seq_brute = "ground", ""

    def _fin_osc(self, normal):
        # OSC 0/1/2 : titre de fenêtre ; 8 (hyperlien), 52 (presse-papiers,
        # jamais appliqué) et les autres sont ignorées proprement.
        m = re.match(r"([012]);(.*)", self._osc_brut, re.S)
        if m:
            self.titre = m.group(2)[:200]
        if not self.plein_ecran_requis:
            normal.append(self._seq_brute)
        self._etat, self._osc_brut, self._seq_brute = "ground", "", ""

    def _caractere_sol(self, ch, normal):
        if not self.plein_ecran_requis:
            normal.append(ch)
        code = ord(ch)
        if ch == "\x1b":
            self._etat, self._seq_brute = "esc", "\x1b"
            if normal and normal[-1] == "\x1b":
                normal.pop()  # réémis avec la séquence complète, ou jamais
            return
        if ch == "\r":
            self.cx = 0
            self._en_attente_retour = False
        elif ch in "\n\x0b\x0c":
            self._saut_ligne()
        elif ch == "\x08":
            self.cx = max(0, self.cx - 1)
            self._en_attente_retour = False
        elif ch == "\t":
            prochaines = [t for t in self._tabulations if t > self.cx]
            self.cx = min(prochaines) if prochaines else self.colonnes - 1
            self._en_attente_retour = False
        elif ch == "\x0e":
            self._charset_actif = 1
        elif ch == "\x0f":
            self._charset_actif = 0
        elif code < 0x20 or code == 0x7f:
            pass  # BEL et autres contrôles : sans effet d'écran
        else:
            self._poser_caractere(ch)

    def _sequence_esc(self, final, normal):
        avant = self.plein_ecran_requis
        if final == "7":
            self._sauver_curseur()
        elif final == "8":
            self._restaurer_curseur()
        elif final == "D":
            self._saut_ligne()
        elif final == "E":
            self.cx = 0
            self._saut_ligne()
        elif final == "M":
            self._index_inverse()
        elif final == "H":
            self._tabulations.add(self.cx)
        elif final == "c":
            taille = (self.colonnes, self.lignes)
            self._initialiser_ecran()
            self.colonnes, self.lignes = taille
        elif final == "=":
            self._indicateurs_controle.add("clavier_application")
        elif final == ">":
            self._indicateurs_sortie.add("clavier_normal")
        # F G l n o | } ~ et autres : modes charset sans effet ici.
        self._evaluer_controle()
        if not avant and not self.plein_ecran_requis:
            normal.append(self._seq_brute)

    # ── Séquences CSI ────────────────────────────────────────────────────
    @staticmethod
    def _params_csi(brut):
        """(préfixe, paramètres, intermédiaires) d'une CSI sans le final.

        Chaque paramètre est une liste de sous-paramètres (séparés par « : »),
        None pour un champ vide — nécessaire aux couleurs 38:2::r:g:b."""
        prefixe = ""
        while brut and brut[0] in "?<>=!":
            prefixe += brut[0]
            brut = brut[1:]
        intermediaires = ""
        while brut and brut[-1] in " !\"#$%&'()*+,-./":
            intermediaires = brut[-1] + intermediaires
            brut = brut[:-1]
        if brut == "":
            return prefixe, [], intermediaires
        params = []
        for morceau in brut.split(";"):
            sous = []
            for champ in morceau.split(":"):
                try:
                    sous.append(int(champ) if champ else None)
                except ValueError:
                    sous.append(None)
            params.append(sous)
        return prefixe, params, intermediaires

    def _sequence_csi(self, brut, final, reponses):
        prefixe, params, intermediaires = self._params_csi(brut)

        def p(index, defaut=0):
            if index < len(params) and params[index] \
                    and params[index][0] is not None:
                return params[index][0]
            return defaut

        def n(index=0):
            return max(1, p(index, 1))

        prive = "?" in prefixe
        if final == "m" and not prive:
            self._sgr(params)
            return
        if final in "hl":
            self._modes(params, final == "h", prive)
            return
        if final == "c" and not prive:
            reponses.append("\x1b[?62c")  # DA : terminal type VT220
            return
        if final == "n" and not prive:
            if p(0) == 5:
                reponses.append("\x1b[0n")
            elif p(0) == 6:
                reponses.append(f"\x1b[{self.cy + 1};{self.cx + 1}R")
            return
        if prefixe:
            return  # autres séquences privées/modernisées : ignorées
        ancien_cy = self.cy
        if final == "A":
            self.cy = max(0, self.cy - n())
        elif final == "B":
            self.cy = min(self.lignes - 1, self.cy + n())
        elif final == "C":
            self.cx = min(self.colonnes - 1, self.cx + n())
        elif final == "D":
            self.cx = max(0, self.cx - n())
        elif final == "E":
            self.cy = min(self.lignes - 1, self.cy + n())
            self.cx = 0
        elif final == "F":
            self.cy = max(0, self.cy - n())
            self.cx = 0
        elif final in "G`":
            self.cx = min(self.colonnes - 1, n() - 1)
        elif final in "Hf":
            self._controle_dessin = True
            self._evaluer_controle()
            ligne = n(0) - 1
            if self._mode_origine:
                ligne += self._region_haut
                ligne = min(ligne, self._region_bas)
            self.cy = max(0, min(self.lignes - 1, ligne))
            self.cx = max(0, min(self.colonnes - 1, n(1) - 1))
        elif final == "d":
            ligne = n() - 1
            if self._mode_origine:
                ligne = min(ligne + self._region_haut, self._region_bas)
            self.cy = max(0, min(self.lignes - 1, ligne))
        elif final == "e":
            self.cy = min(self.lignes - 1, self.cy + n())
        elif final == "a":
            self.cx = min(self.colonnes - 1, self.cx + n())
        elif final == "I":
            for _ in range(n()):
                prochaines = [t for t in self._tabulations if t > self.cx]
                self.cx = min(prochaines) if prochaines else self.colonnes - 1
        elif final == "Z":
            for _ in range(n()):
                precedentes = [t for t in self._tabulations if t < self.cx]
                self.cx = max(precedentes) if precedentes else 0
        elif final == "g":
            if p(0) == 3:
                self._tabulations = set()
            else:
                self._tabulations.discard(self.cx)
            return
        elif final == "J":
            mode = p(0)
            if mode >= 2:
                self._controle_dessin = True
                self._evaluer_controle()
            if mode == 0:
                self._effacer_plage(self.cy, self.cx, self.colonnes - 1)
                self._effacer_plage_range(self.cy + 1, self.lignes - 1)
            elif mode == 1:
                self._effacer_plage_range(0, self.cy - 1)
                self._effacer_plage(self.cy, 0, self.cx)
            else:  # 2 et 3 : tout l'écran (l'historique ColaNet est ailleurs)
                self._effacer_plage_range(0, self.lignes - 1)
            return
        elif final == "K":
            mode = p(0)
            if mode == 0:
                self._effacer_plage(self.cy, self.cx, self.colonnes - 1)
            elif mode == 1:
                self._effacer_plage(self.cy, 0, self.cx)
            else:
                self._effacer_plage(self.cy, 0, self.colonnes - 1)
            return
        elif final == "X":
            self._effacer_plage(self.cy, self.cx,
                                min(self.colonnes - 1, self.cx + n() - 1))
            return
        elif final == "P":
            ligne = self.grille[self.cy]
            for _ in range(min(n(), self.colonnes - self.cx)):
                del ligne[self.cx]
                ligne.append(self._cellule_vide(self._fond_effacement()))
            self._sale(self.cy)
            return
        elif final == "@":
            ligne = self.grille[self.cy]
            for _ in range(min(n(), self.colonnes - self.cx)):
                ligne.insert(self.cx,
                             self._cellule_vide(self._fond_effacement()))
                ligne.pop()
            self._sale(self.cy)
            return
        elif final == "L":
            if self._region_haut <= self.cy <= self._region_bas:
                self._defiler_bas(n(), self.cy, self._region_bas)
            return
        elif final == "M":
            if self._region_haut <= self.cy <= self._region_bas:
                self._defiler_haut(n(), self.cy, self._region_bas)
            return
        elif final == "S":
            self._defiler_haut(n())
            return
        elif final == "T":
            if not intermediaires:
                self._defiler_bas(n())
            return
        elif final == "r":
            self._indicateurs_controle.add("region")
            self._controle_dessin = True
            self._evaluer_controle()
            haut, bas = n(0) - 1, p(1, self.lignes) - 1
            if 0 <= haut < bas < self.lignes:
                self._region_haut, self._region_bas = haut, bas
            else:
                self._region_haut, self._region_bas = 0, self.lignes - 1
            self.cx = 0
            self.cy = self._region_haut if self._mode_origine else 0
            return
        elif final == "s":
            self._sauver_curseur()
            return
        elif final == "u":
            self._restaurer_curseur()
            return
        elif final == "b":
            for _ in range(n()):
                if self._dernier_caractere:
                    self._poser_caractere(self._dernier_caractere)
            return
        else:
            return  # q (style curseur), x, etc. : sans effet nécessaire
        self._en_attente_retour = False
        self._sale(ancien_cy, self.cy)

    def _effacer_plage_range(self, haut, bas):
        for y in range(max(0, haut), min(self.lignes - 1, bas) + 1):
            self._effacer_plage(y, 0, self.colonnes - 1)

    def _modes(self, params, activer, prive):
        for param in params:
            if not param or param[0] is None:
                continue
            mode = param[0]
            if prive:
                if mode == 1:
                    self.mode_curseur_application = activer
                    if activer:
                        self._indicateurs_controle.add("curseur_application")
                    else:
                        self._indicateurs_sortie.add("curseur_normal")
                elif mode == 6:
                    self._mode_origine = activer
                    self.cx = 0
                    self.cy = self._region_haut if activer else 0
                elif mode == 7:
                    self._retour_auto = activer
                elif mode == 25:
                    self.curseur_visible = activer
                    self._sale(self.cy)
                    if activer:
                        self._indicateurs_sortie.add("curseur_visible")
                    else:
                        self._indicateurs_controle.add("curseur_masque")
                elif mode in (47, 1047, 1049):
                    if activer and mode == 1049:
                        self._sauver_curseur()
                    self._basculer_alternatif(activer)
                    if not activer and mode == 1049:
                        self._restaurer_curseur()
                elif mode == 1048:
                    if activer:
                        self._sauver_curseur()
                    else:
                        self._restaurer_curseur()
                elif mode == 2004:
                    self.collage_bracketed = activer
                elif mode in (1000, 1002, 1003, 1006, 1015):
                    self.souris_active = activer
                    if activer:
                        self._indicateurs_controle.add("souris")
                # 12 (clignotement), 2026 (rendu synchrone)… : ignorés.
            elif mode == 4:
                self._mode_insertion = activer
        self._evaluer_controle()

    def _sgr(self, params):
        if not params:
            params = [[0]]
        i = 0
        while i < len(params):
            sous = params[i]
            code = sous[0] if sous and sous[0] is not None else 0
            if code == 0:
                self.fg = self.bg = None
                self.attrs = 0
            elif code == 1:
                self.attrs |= TERM_ATTR_GRAS
            elif code == 2:
                self.attrs |= TERM_ATTR_ATTENUE
            elif code == 3:
                self.attrs |= TERM_ATTR_ITALIQUE
            elif code == 4:
                self.attrs |= TERM_ATTR_SOULIGNE
            elif code == 5:
                self.attrs |= TERM_ATTR_CLIGNOTANT
            elif code == 7:
                self.attrs |= TERM_ATTR_INVERSE
            elif code == 8:
                self.attrs |= TERM_ATTR_INVISIBLE
            elif code == 9:
                self.attrs |= TERM_ATTR_BARRE
            elif code in (21, 22):
                self.attrs &= ~(TERM_ATTR_GRAS | TERM_ATTR_ATTENUE)
            elif code == 23:
                self.attrs &= ~TERM_ATTR_ITALIQUE
            elif code == 24:
                self.attrs &= ~TERM_ATTR_SOULIGNE
            elif code == 25:
                self.attrs &= ~TERM_ATTR_CLIGNOTANT
            elif code == 27:
                self.attrs &= ~TERM_ATTR_INVERSE
            elif code == 28:
                self.attrs &= ~TERM_ATTR_INVISIBLE
            elif code == 29:
                self.attrs &= ~TERM_ATTR_BARRE
            elif 30 <= code <= 37:
                self.fg = ("idx", code - 30)
            elif code == 39:
                self.fg = None
            elif 40 <= code <= 47:
                self.bg = ("idx", code - 40)
            elif code == 49:
                self.bg = None
            elif 90 <= code <= 97:
                self.fg = ("idx", code - 90 + 8)
            elif 100 <= code <= 107:
                self.bg = ("idx", code - 100 + 8)
            elif code in (38, 48, 58):
                couleur, consommes = self._sgr_couleur_etendue(params, i)
                if couleur is not None:
                    if code == 38:
                        self.fg = couleur
                    elif code == 48:
                        self.bg = couleur
                    # 58 : couleur de soulignement, non rendue.
                i += consommes
            i += 1

    @staticmethod
    def _sgr_couleur_etendue(params, i):
        """(couleur, paramètres supplémentaires consommés) pour 38/48/58,
        formes « ;5;n », « ;2;r;g;b » et « :5:n » / « :2::r:g:b »."""
        sous = params[i]
        if len(sous) > 1:  # forme à deux-points, tout est dans ce paramètre
            valeurs = [v for v in sous[1:] if v is not None]
            if valeurs[:1] == [5] and len(valeurs) >= 2:
                return ("idx", max(0, min(255, valeurs[1]))), 0
            if valeurs[:1] == [2] and len(valeurs) >= 4:
                return ("rgb", valeurs[1], valeurs[2], valeurs[3]), 0
            return None, 0
        if i + 1 >= len(params) or not params[i + 1] \
                or params[i + 1][0] is None:
            return None, 0
        genre = params[i + 1][0]
        if genre == 5 and i + 2 < len(params) and params[i + 2] \
                and params[i + 2][0] is not None:
            return ("idx", max(0, min(255, params[i + 2][0]))), 2
        if genre == 2:
            composantes = []
            for j in range(i + 2, min(i + 5, len(params))):
                if params[j] and params[j][0] is not None:
                    composantes.append(params[j][0])
            if len(composantes) == 3:
                return ("rgb", *composantes), 4
            return None, min(4, len(params) - i - 1)
        return None, 1


def sequence_touche_terminal(keysym, caractere, etat_modificateurs,
                             mode_curseur_application=False):
    """Séquence à envoyer au PTY pour une touche en mode plein écran. Pure.

    keysym/caractere/état sont ceux d'un événement Tk <KeyPress> (état :
    bit 0 Maj, bit 2 Ctrl, bit 3 Alt sur la plupart des plateformes)."""
    ctrl = bool(etat_modificateurs & 0x4)
    alt = bool(etat_modificateurs & 0x8)
    speciales = {
        "Return": "\r", "KP_Enter": "\r", "Escape": "\x1b",
        "BackSpace": "\x7f", "Tab": "\t", "ISO_Left_Tab": "\x1b[Z",
        "Prior": "\x1b[5~", "Next": "\x1b[6~", "Delete": "\x1b[3~",
        "Insert": "\x1b[2~",
        "F1": "\x1bOP", "F2": "\x1bOQ", "F3": "\x1bOR", "F4": "\x1bOS",
        "F5": "\x1b[15~", "F6": "\x1b[17~", "F7": "\x1b[18~",
        "F8": "\x1b[19~", "F9": "\x1b[20~", "F10": "\x1b[21~",
        "F11": "\x1b[23~", "F12": "\x1b[24~",
    }
    fleches = {"Up": "A", "Down": "B", "Right": "C", "Left": "D",
               "Home": "H", "End": "F"}
    if keysym in fleches:
        lettre = fleches[keysym]
        modif = 1 + (1 if etat_modificateurs & 0x1 else 0) \
            + (2 if alt else 0) + (4 if ctrl else 0)
        if modif > 1:
            return f"\x1b[1;{modif}{lettre}"
        return ("\x1bO" if mode_curseur_application else "\x1b[") + lettre
    if keysym in speciales:
        seq = speciales[keysym]
        return ("\x1b" + seq) if alt and not seq.startswith("\x1b") else seq
    if ctrl:
        if len(keysym) == 1 and keysym.isalpha():
            return chr(ord(keysym.lower()) - 96)
        ctrl_speciaux = {"space": "\x00", "bracketleft": "\x1b",
                         "backslash": "\x1c", "bracketright": "\x1d",
                         "asciicircum": "\x1e", "underscore": "\x1f",
                         "minus": "\x1f", "at": "\x00"}
        if keysym in ctrl_speciaux:
            return ctrl_speciaux[keysym]
        if caractere and len(caractere) == 1 and ord(caractere) < 0x20:
            return caractere
        return ""
    if caractere and len(caractere) == 1 \
            and (ord(caractere) >= 0x20 and ord(caractere) != 0x7f):
        return ("\x1b" + caractere) if alt else caractere
    return ""




class _SessionTermPosix:
    """Pseudo-terminal POSIX (pty.openpty) : utilisé pour le shell natif sur
    Linux/Unix. Une seule commande à la fois, comme avant, mais avec un vrai
    TTY cette fois."""

    def __init__(self, commande, cwd, colonnes=80, lignes=24):
        import pty
        self.master_fd, esclave_fd = pty.openpty()
        self._decodeur = codecs.getincrementaldecoder("utf-8")("replace")
        self._fixer_taille(esclave_fd, colonnes, lignes)
        # TERM/COLORTERM : sans eux, vim/less/top refusent le plein écran ou
        # se rabattent sur un mode pauvre, et ssh transmet TERM au distant.
        env = dict(os.environ)
        env["TERM"] = "xterm-256color"
        env.setdefault("COLORTERM", "truecolor")
        env["COLUMNS"] = str(colonnes)
        env["LINES"] = str(lignes)
        self.proc = subprocess.Popen(commande, shell=True, cwd=cwd, env=env,
                                     stdin=esclave_fd, stdout=esclave_fd,
                                     stderr=esclave_fd, start_new_session=True)
        os.close(esclave_fd)

    @staticmethod
    def _fixer_taille(fd, colonnes, lignes):
        try:
            import fcntl
            import termios
            fcntl.ioctl(fd, termios.TIOCSWINSZ,
                        struct.pack("HHHH", max(1, lignes),
                                    max(1, colonnes), 0, 0))
        except Exception:
            pass

    def redimensionner(self, colonnes, lignes):
        self._fixer_taille(self.master_fd, colonnes, lignes)
        try:
            # TIOCSWINSZ envoie déjà SIGWINCH au groupe de premier plan ;
            # l'envoi explicite couvre les shells qui ne le sont pas.
            os.killpg(os.getpgid(self.proc.pid), signal.SIGWINCH)
        except Exception:
            pass
        return True

    def lire(self, delai=0.2):
        import select
        try:
            prets, _e, _x = select.select([self.master_fd], [], [], delai)
        except Exception:
            return ""
        if not prets:
            return ""
        try:
            donnees = os.read(self.master_fd, 65536)
        except OSError:
            return ""
        # Incrémental : un caractère UTF-8 coupé entre deux lectures est
        # complété par la suivante au lieu d'être remplacé par « � ».
        return self._decodeur.decode(donnees)

    def ecrire(self, texte):
        try:
            os.write(self.master_fd, texte.encode("utf-8", "replace"))
        except OSError:
            pass

    def vivant(self):
        return self.proc.poll() is None

    def pid(self):
        return self.proc.pid

    def fermer(self):
        try:
            os.close(self.master_fd)
        except Exception:
            pass


class _SessionTermWindows:
    """Pseudo-console Windows (ConPTY, via pywinpty) : utilisé pour cmd.exe
    natif et pour wsl.exe (qui est lui-même un exécutable Windows normal du
    point de vue de ColaNet, même s'il lance un shell Linux)."""

    def __init__(self, commande, cwd, colonnes=80, lignes=24):
        # dimensions=(lignes, colonnes) selon l'API pywinpty ; TERM pour
        # que ssh annonce un terminal 256 couleurs au distant. Replis si
        # la version installée n'accepte pas ces paramètres.
        env = dict(os.environ)
        env["TERM"] = "xterm-256color"
        env.setdefault("COLORTERM", "truecolor")
        try:
            self.p = _winpty.PtyProcess.spawn(
                commande, cwd=cwd, dimensions=(lignes, colonnes), env=env)
        except TypeError:
            try:
                self.p = _winpty.PtyProcess.spawn(
                    commande, cwd=cwd, dimensions=(lignes, colonnes))
            except TypeError:
                self.p = _winpty.PtyProcess.spawn(commande, cwd=cwd)
        self._reste_octets = b""

    def redimensionner(self, colonnes, lignes):
        # Nom de l'API selon les versions de pywinpty ; best effort, le
        # redimensionnement ConPTY n'est pas testable depuis Linux.
        for nom in ("setwinsize", "set_winsize", "resize"):
            methode = getattr(self.p, nom, None)
            if methode is None:
                continue
            try:
                methode(lignes, colonnes)  # (rows, cols) chez pywinpty
                return True
            except Exception:
                continue
        return False

    def lire(self, delai=0.2):
        # Volontairement SANS passer par PtyProcess.read() de pywinpty : sa
        # version 3.1.2 décode en UTF-8 et, si un bloc lu se termine au milieu
        # d'un caractère multi-octets (ou contient un octet qui n'est tout
        # simplement pas de l'UTF-8 valide), elle boucle à lire UN octet à la
        # fois pour essayer de compléter la séquence — et si le processus a
        # déjà fini d'écrire (plus rien ne viendra jamais), ce recv(1) reste
        # bloqué pour de bon. C'est exactement ce qui faisait « geler » le
        # terminal juste après une ligne accentuée (ex. un "dir" qui s'arrête
        # net après "Répertoire de ..."). On lit donc nous-mêmes directement
        # la prise réseau locale que pywinpty utilise en coulisses, avec un
        # timeout, et on gère nous-mêmes la coupure en fin de bloc.
        try:
            sock = getattr(self.p, "fileobj", None)
            if sock is None:
                return self.p.read(65536)
            try:
                sock.settimeout(delai)
                data = sock.recv(65536)
            except socket.timeout:
                return ""
            except OSError:
                return ""
            if not data:
                return ""
            data = self._reste_octets + data
            for n_a_garder in (0, 1, 2, 3):
                bloc = data if n_a_garder == 0 else data[:-n_a_garder]
                try:
                    texte = bloc.decode("utf-8")
                except UnicodeDecodeError:
                    continue
                self._reste_octets = data[len(bloc):]
                return texte
            # Même en gardant jusqu'à 3 octets de côté, toujours pas décodable :
            # ce n'est pas qu'une coupure en fin de bloc, il y a un octet
            # vraiment invalide quelque part dedans. On l'affiche quand même
            # (remplacé par �) plutôt que de rester bloqué dessus.
            self._reste_octets = b""
            return data.decode("utf-8", errors="replace")
        except Exception:
            return ""

    def ecrire(self, texte):
        try:
            self.p.write(texte)
        except Exception:
            pass

    def vivant(self):
        try:
            return self.p.isalive()
        except Exception:
            return False

    def pid(self):
        try:
            return self.p.pid
        except Exception:
            return None

    def fermer(self):
        pass


# ── Capture de paquets (onglet « Capture », façon Wireshark) ────────────────
# Implémenté à la main avec struct (pas de dépendance scapy) : scapy aurait de
# toute façon besoin de Npcap sur Windows, donc ça n'évite aucune installation,
# et ça ajoute une dépendance externe pour un travail que struct fait très bien.
#
# Niveau d'accès nécessaire : exactement le même que pour Wireshark lui-même.
#   • Linux/Unix : droits root (socket brute AF_PACKET).
#   • Windows    : droits Administrateur (socket brute + SIO_RCVALL), et on ne
#     voit que la couche IP (pas les trames Ethernet) — limite de l'API Windows,
#     pas de ColaNet.
#   • macOS      : non pris en charge nativement ici (accès bas niveau verrouillé
#     par le système) — message clair plutôt qu'une implémentation bancale.

IP_PROTO_NOMS = {1: "ICMP", 2: "IGMP", 6: "TCP", 17: "UDP", 41: "IPv6", 47: "GRE",
                 50: "ESP", 51: "AH", 58: "ICMPv6", 89: "OSPF", 132: "SCTP"}
ICMP_TYPES = {0: "Echo (ping) reply", 3: "Destination unreachable", 4: "Source quench",
             5: "Redirect", 8: "Echo (ping) request", 9: "Router advertisement",
             11: "Time exceeded", 12: "Parameter problem", 13: "Timestamp request",
             14: "Timestamp reply"}


def _connexions_actives():
    """Connexions réseau actives SANS droits administrateur (netstat/ss).
    Sert de mode de repli à l'onglet Capture : la vraie capture de paquets
    exige l'admin sur Windows (comme Wireshark/Npcap), mais voir les
    connexions de sa propre machine ne demande aucune permission."""
    lignes = []
    try:
        if sys.platform == "win32":
            cmd = ["netstat", "-ano"]
        else:
            cmd = ["ss", "-tunap"] if shutil.which("ss") else ["netstat", "-an"]
        r = subprocess.run(cmd, capture_output=True, timeout=8,
                           creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
        texte = _decode_sortie_console_windows(r.stdout) if sys.platform == "win32" \
            else r.stdout.decode("utf-8", "replace")
    except Exception:
        return lignes
    for ligne in texte.splitlines():
        champs = ligne.split()
        if len(champs) < 4:
            continue
        proto = champs[0].upper()
        if proto not in ("TCP", "UDP", "TCP6", "UDP6"):
            continue
        if sys.platform == "win32":
            local, distant = champs[1], champs[2]
            etat = champs[3] if proto == "TCP" and len(champs) > 4 else ""
            pid = champs[-1] if champs[-1].isdigit() else ""
        else:
            local, distant = champs[4], champs[5]
            etat = champs[1]
            pid = ""
            m = re.search(r'users:\(\("([^"]+)",pid=(\d+)', ligne)
            if m:
                pid = f"{m.group(1)} ({m.group(2)})"
        lignes.append({"proto": proto[:3], "src": local, "dst": distant,
                       "info": (etat + (f" · PID {pid}" if pid else "")).strip(" ·")})
    return lignes


def _capture_disponible():
    """(possible, message_si_impossible)."""
    if sys.platform == "darwin":
        return False, ("La capture de paquets n'est pas prise en charge nativement sur "
                       "macOS par ColaNet : l'accès bas niveau aux interfaces réseau y "
                       "est verrouillé par le système au-delà de ce qu'un script Python "
                       "simple peut obtenir proprement. Utilise Wireshark directement "
                       "sur Mac pour ce besoin.")
    return True, ""


def _capture_interfaces():
    """Liste les interfaces proposées dans le sélecteur de l'onglet Capture,
    sous la forme [{"id": ..., "label": ...}, ...]. "id" est ce qui sera
    transmis à _capture_ouvrir_socket() ; "" désigne l'option automatique
    (toutes les interfaces), qui reproduit le comportement d'origine."""
    interfaces = [{"id": "", "label": "Toutes les interfaces (automatique)"}]
    try:
        if sys.platform == "win32":
            interfaces += _capture_interfaces_windows()
        elif sys.platform != "darwin":
            interfaces += _capture_interfaces_posix()
    except Exception:
        pass
    return interfaces


def _capture_interfaces_posix():
    """eth0, wlan0, lo, etc. — socket.if_nameindex() est fourni nativement par
    le module socket sur les systèmes POSIX, pas besoin de dépendance externe."""
    out = []
    try:
        for _idx, nom in socket.if_nameindex():
            libelle = nom + ("  (boucle locale)" if nom == "lo" else "")
            out.append({"id": nom, "label": libelle})
    except Exception:
        pass
    return out


def _capture_interfaces_windows():
    """Sur Windows, une socket brute IP s'ouvre en se liant à l'adresse IPv4
    d'une carte (pas à un nom d'interface façon eth0) : on récupère donc le
    nom de la carte ET son IPv4 en parsant `ipconfig /all`, pour afficher un
    libellé clair (« Wi-Fi (192.168.1.23) ») tout en gardant l'IP comme
    identifiant technique réel transmis à la socket."""
    out = []
    try:
        r = subprocess.run(["ipconfig", "/all"], capture_output=True, timeout=5,
                           creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
        texte = _decode_sortie_console_windows(r.stdout)
    except Exception:
        return out
    carte_courante = None
    for brute in texte.splitlines():
        ligne = brute.rstrip()
        if ligne and not ligne[0].isspace() and ligne.strip().endswith(":"):
            carte_courante = ligne.strip().rstrip(":")
            continue
        m = re.search(r"IPv4[^:]*:\s*([\d.]+)", ligne)
        if m and carte_courante:
            out.append({"id": m.group(1), "label": f"{carte_courante}  ({m.group(1)})"})
            carte_courante = None  # une adresse IPv4 par carte suffit ici
    return out


SOL_PACKET = 263
PACKET_ADD_MEMBERSHIP = 1
PACKET_MR_PROMISC = 1


def _capture_active_promiscuite(sock, interface):
    """Active le mode promiscuité (celui de la case « Promiscuous mode » de
    Wireshark) sur une ou plusieurs interfaces Linux : le NIC remonte aussi
    les trames qui transitent sur le support physique sans être adressées à
    cette machine. Si `interface` est vide (mode automatique), on l'active
    sur toutes les interfaces non-loopback détectées.

    Important à savoir, honnêtement : sur un réseau filaire avec un
    commutateur (switch) moderne — la quasi-totalité des box/routeurs
    domestiques — chaque port ne reçoit QUE le trafic qui lui est destiné ;
    le mode promiscuité n'y change rien, ce n'est pas un défaut de ColaNet,
    c'est le fonctionnement même d'un switch (contrairement à un vieux hub).
    Sur le Wi-Fi, le trafic des autres appareils est en plus chiffré
    individuellement (WPA2/WPA3) : même reçu, il reste illisible sans leur
    clé. Pour voir réellement le trafic d'autres appareils, la méthode
    légitime est de configurer un port miroir/SPAN sur son propre routeur ou
    switch (s'il le permet) — ColaNet ne cherche jamais à rediriger ou
    intercepter le trafic d'autres appareils à leur insu (ex. usurpation
    ARP) : ce serait une technique d'interception, pas un outil d'audit."""
    noms = [interface] if interface else [n for _i, n in socket.if_nameindex() if n != "lo"]
    actif = False
    for nom in noms:
        try:
            ifindex = socket.if_nametoindex(nom)
            mreq = struct.pack("iHH8s", ifindex, PACKET_MR_PROMISC, 0, b"\x00" * 8)
            sock.setsockopt(SOL_PACKET, PACKET_ADD_MEMBERSHIP, mreq)
            actif = True
        except Exception:
            continue
    return actif


def _capture_ouvrir_socket(interface="", promiscuite=False):
    """Ouvre la socket brute adaptée à l'OS. Retourne (socket, avec_ethernet).
    Lève PermissionError si les droits sont insuffisants (root/Administrateur),
    exactement comme le ferait Wireshark/Npcap dans la même situation.

    Sur Windows, `interface` (une adresse IPv4) filtre déjà au niveau du
    système d'exploitation : la socket est liée à cette IP précise ;
    RCVALL_ON est déjà le mode le plus large que l'API Windows permette
    (`promiscuite` n'a donc pas d'effet supplémentaire ici).

    Sur Linux/Unix, la socket n'est volontairement PAS liée à l'interface via
    bind() : ce filtrage par interface s'est révélé peu fiable selon les
    environnements (machines virtuelles, conteneurs) — bind() réussit sans
    erreur mais ne filtre rien. recvfrom() indique de toute façon l'interface
    d'origine de chaque paquet (premier élément de l'adresse renvoyée), donc
    _capture_worker() filtre lui-même ensuite sur cette valeur, ce qui est
    fiable partout."""
    if sys.platform == "win32":
        hote = interface or socket.gethostbyname(socket.gethostname())
        s = socket.socket(socket.AF_INET, socket.SOCK_RAW, socket.IPPROTO_IP)
        s.bind((hote, 0))
        s.setsockopt(socket.IPPROTO_IP, socket.IP_HDRINCL, 1)
        s.ioctl(socket.SIO_RCVALL, socket.RCVALL_ON)
        return s, False
    s = socket.socket(socket.AF_PACKET, socket.SOCK_RAW, socket.ntohs(3))
    if promiscuite:
        _capture_active_promiscuite(s, interface)
    return s, True


def _capture_fermer_socket(s, avec_ethernet):
    try:
        if not avec_ethernet and sys.platform == "win32":
            s.ioctl(socket.SIO_RCVALL, socket.RCVALL_OFF)
    except Exception:
        pass
    try:
        s.close()
    except Exception:
        pass


def _mac_format(brut):
    return ":".join(f"{x:02x}" for x in brut)


def _analyse_ethernet(data):
    if len(data) < 14:
        return None, None, None, data
    dest, src, ethertype = struct.unpack("!6s6sH", data[:14])
    return _mac_format(dest), _mac_format(src), ethertype, data[14:]


def _analyse_arp(data):
    if len(data) < 28:
        return None
    _hw_type, _proto_type, _hw_len, _proto_len, opcode = struct.unpack("!HHBBH", data[:8])
    return {"opcode": opcode, "sender_mac": _mac_format(data[8:14]),
           "sender_ip": socket.inet_ntoa(data[14:18]),
           "target_mac": _mac_format(data[18:24]),
           "target_ip": socket.inet_ntoa(data[24:28])}


def _analyse_ipv4(data):
    if len(data) < 20:
        return None, data
    premier = data[0]
    version = premier >> 4
    ihl = (premier & 0x0F) * 4
    tos, longueur_totale, _ident, _flags_frag, ttl, proto, somme = struct.unpack(
        "!BHHHBBH", data[1:12])
    src = socket.inet_ntoa(data[12:16])
    dst = socket.inet_ntoa(data[16:20])
    entete = {"version": version, "ihl": ihl, "tos": tos, "longueur_totale": longueur_totale,
             "ttl": ttl, "proto": proto, "somme": somme, "src": src, "dst": dst}
    coupe = ihl if ihl >= 20 else 20
    return entete, data[coupe:]


def _analyse_tcp(data):
    if len(data) < 20:
        return None
    sport, dport, seq, ack, decalage_res, flags, fenetre, _somme, _urg = struct.unpack(
        "!HHIIBBHHH", data[:20])
    decalage = (decalage_res >> 4) * 4
    drapeaux = [nom for bit, nom in ((0x01, "FIN"), (0x02, "SYN"), (0x04, "RST"),
                                     (0x08, "PSH"), (0x10, "ACK"), (0x20, "URG"))
               if flags & bit]
    return {"sport": sport, "dport": dport, "seq": seq, "ack": ack, "flags": drapeaux,
           "fenetre": fenetre, "charge_len": max(0, len(data) - decalage)}


def _analyse_udp(data):
    if len(data) < 8:
        return None
    sport, dport, longueur, _somme = struct.unpack("!HHHH", data[:8])
    return {"sport": sport, "dport": dport, "longueur": longueur}


def _analyse_icmp(data):
    if len(data) < 4:
        return None
    type_, code, _somme = struct.unpack("!BBH", data[:4])
    id_, seq = 0, 0
    if len(data) >= 8 and type_ in (0, 8):
        id_, seq = struct.unpack("!HH", data[4:8])
    return {"type": type_, "code": code, "id": id_, "seq": seq}


def _hexdump(data, par_ligne=16):
    if not data:
        return "(paquet vide)"
    lignes = []
    for i in range(0, len(data), par_ligne):
        morceau = data[i:i + par_ligne]
        hexa = " ".join(f"{b:02x}" for b in morceau).ljust(par_ligne * 3 - 1)
        ascii_ = "".join(chr(b) if 32 <= b < 127 else "." for b in morceau)
        lignes.append(f"{i:04x}   {hexa}   {ascii_}")
    return "\n".join(lignes)


def _analyse_paquet(data, numero, t_ecoule, avec_ethernet):
    """Construit un dict décrivant un paquet capturé, façon Wireshark :
    colonnes de la liste + lignes de détail par couche + octets bruts."""
    longueur = len(data)
    detail = [f"Trame n°{numero} : {longueur} octet(s) capturé(s)"]
    src = dst = ""
    proto_nom = "Inconnu"
    info = ""
    charge_ip = data

    if avec_ethernet:
        dest_mac, src_mac, ethertype, reste = _analyse_ethernet(data)
        if dest_mac is None:
            detail.append("(trame trop courte pour être décodée)")
            return {"no": numero, "temps": f"{t_ecoule:.6f}", "src": "—", "dst": "—",
                   "proto": "?", "longueur": longueur, "info": "Trame trop courte",
                   "detail": detail, "brut": bytes(data)}
        detail.append(f"Ethernet II, Src: {src_mac}, Dst: {dest_mac}")
        if ethertype == 0x0806:
            arp = _analyse_arp(reste)
            proto_nom = "ARP"
            if arp:
                src, dst = arp["sender_ip"], arp["target_ip"]
                if arp["opcode"] == 1:
                    info = f"Who has {arp['target_ip']}? Tell {arp['sender_ip']}"
                else:
                    info = f"{arp['sender_ip']} is at {arp['sender_mac']}"
                detail.append("  Type : ARP (0x0806) — " +
                              ("requête" if arp["opcode"] == 1 else "réponse"))
                detail.append(f"  Expéditeur : {arp['sender_ip']} ({arp['sender_mac']})")
                detail.append(f"  Cible      : {arp['target_ip']} ({arp['target_mac']})")
            else:
                info = "Trame ARP (trop courte pour être décodée)"
            return {"no": numero, "temps": f"{t_ecoule:.6f}", "src": src or "—",
                   "dst": dst or "—", "proto": proto_nom, "longueur": longueur,
                   "info": info, "detail": detail, "brut": bytes(data)}
        if ethertype != 0x0800:
            detail.append(f"  Type : 0x{ethertype:04x} (non décodé par ColaNet)")
            return {"no": numero, "temps": f"{t_ecoule:.6f}", "src": "—", "dst": "—",
                   "proto": f"0x{ethertype:04x}", "longueur": longueur,
                   "info": "Protocole Ethernet non décodé", "detail": detail,
                   "brut": bytes(data)}
        detail.append("  Type : IPv4 (0x0800)")
        charge_ip = reste

    entete_ip, charge = _analyse_ipv4(charge_ip)
    if entete_ip is None:
        detail.append("(paquet trop court ou non IPv4)")
        return {"no": numero, "temps": f"{t_ecoule:.6f}", "src": "—", "dst": "—",
               "proto": "?", "longueur": longueur, "info": "Non décodé", "detail": detail,
               "brut": bytes(data)}
    src, dst = entete_ip["src"], entete_ip["dst"]
    proto_num = entete_ip["proto"]
    proto_nom = IP_PROTO_NOMS.get(proto_num, f"IP-{proto_num}")
    detail.append(f"Internet Protocol Version 4, Src: {src}, Dst: {dst}")
    detail.append(f"  Longueur d'en-tête : {entete_ip['ihl']} octets")
    detail.append(f"  Longueur totale    : {entete_ip['longueur_totale']} octets")
    detail.append(f"  TTL                : {entete_ip['ttl']}")
    detail.append(f"  Protocole          : {proto_nom} ({proto_num})")

    if proto_num == 6:
        tcp = _analyse_tcp(charge)
        if tcp:
            drapeaux = ",".join(tcp["flags"]) or "—"
            info = (f"{tcp['sport']} → {tcp['dport']} [{drapeaux}] "
                    f"Seq={tcp['seq']} Win={tcp['fenetre']} Len={tcp['charge_len']}")
            detail.append(f"Transmission Control Protocol, Src Port: {tcp['sport']}, "
                          f"Dst Port: {tcp['dport']}")
            detail.append(f"  Numéro de séquence              : {tcp['seq']}")
            detail.append(f"  Numéro d'accusé de réception     : {tcp['ack']}")
            detail.append(f"  Drapeaux                         : {drapeaux}")
            detail.append(f"  Fenêtre                          : {tcp['fenetre']}")
            src, dst = f"{src}:{tcp['sport']}", f"{dst}:{tcp['dport']}"
    elif proto_num == 17:
        udp = _analyse_udp(charge)
        if udp:
            info = f"{udp['sport']} → {udp['dport']} Len={udp['longueur']}"
            detail.append(f"User Datagram Protocol, Src Port: {udp['sport']}, "
                          f"Dst Port: {udp['dport']}")
            detail.append(f"  Longueur : {udp['longueur']}")
            src, dst = f"{src}:{udp['sport']}", f"{dst}:{udp['dport']}"
    elif proto_num == 1:
        icmp = _analyse_icmp(charge)
        if icmp:
            info = ICMP_TYPES.get(icmp["type"], f"Type {icmp['type']}, Code {icmp['code']}")
            detail.append("Internet Control Message Protocol (ICMP)")
            detail.append(f"  Type : {icmp['type']} ({info})")
            detail.append(f"  Code : {icmp['code']}")

    if not info:
        info = f"{proto_nom}, {entete_ip['longueur_totale']} octet(s)"

    return {"no": numero, "temps": f"{t_ecoule:.6f}", "src": src or "—", "dst": dst or "—",
           "proto": proto_nom, "longueur": longueur, "info": info, "detail": detail,
           "brut": bytes(data)}


def _scan_wifi_windows(timeout):
    _declenche_scan_actif_windows()
    try:
        r = subprocess.run(["netsh", "wlan", "show", "networks", "mode=bssid"],
                           capture_output=True, timeout=timeout,
                           creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
    except FileNotFoundError:
        return [], "netsh introuvable : le service Wi-Fi Windows n'est pas disponible.", ""
    except subprocess.TimeoutExpired:
        return [], "netsh n'a pas répondu à temps.", ""
    sortie = _decode_sortie_console_windows((r.stdout or b"") + (r.stderr or b""))
    # Normalise les variantes d'espaces Unicode (insécable, fine insécable…)
    # en espace ordinaire : même correctement décodées, elles peuvent fausser
    # un strip() ou une comparaison si on ne les uniformise pas.
    sortie = re.sub(r"[   ⁠]", " ", sortie)
    if r.returncode != 0:
        bas = sortie.lower()
        if any(m in bas for m in ("désactivé", "disabled", "radio", "off")):
            return [], ("Le Wi-Fi semble désactivé sur ce poste, ou aucune carte Wi-Fi "
                        "n'est présente. Active-le puis relance le scan."), sortie
        return [], (sortie.strip()[:300] or "netsh a échoué sans message."), sortie

    # Dans la sortie de netsh, le type d'authentification est indiqué au
    # niveau du SSID, AVANT la ou les lignes BSSID qui en dépendent (un même
    # SSID peut avoir plusieurs BSSID, p. ex. plusieurs bornes du même
    # réseau). On mémorise donc la sécurité courante par bloc SSID et on
    # l'applique à chaque BSSID rencontré ensuite, au lieu de l'écrire sur
    # le dernier élément déjà ajouté (qui appartient au réseau précédent).
    reseaux, ssid_courant, securite_courante = [], "", ""
    for ligne in sortie.splitlines():
        l = ligne.strip()
        m_ssid = re.match(r"^SSID\s+\d+\s*:\s*(.*)$", l)
        if m_ssid:
            ssid_courant = m_ssid.group(1).strip() or "(SSID masqué)"
            securite_courante = ""
            continue
        if re.search(r"authentif|authentication", l, re.I):
            securite_courante = l.split(":", 1)[-1].strip()
            continue
        if "bssid" in l.lower():
            m_bssid = re.search(r"([0-9a-fA-F]{2}(?::[0-9a-fA-F]{2}){5})", l)
            if m_bssid:
                reseaux.append({"ssid": ssid_courant, "bssid": m_bssid.group(1).lower(),
                                "signal": None, "canal": "", "securite": securite_courante})
            continue
        if not reseaux:
            continue
        m_sig = re.search(r"(\d{1,3})\s*%", l)
        if m_sig and "signal" in l.lower():
            reseaux[-1]["signal"] = int(m_sig.group(1))
            continue
        m_can = re.search(r"(?:canal|channel)\s*:\s*(\d+)", l, re.I)
        if m_can:
            reseaux[-1]["canal"] = m_can.group(1)
    if len(reseaux) <= 1:
        sortie += ("\n\n[ColaNet] Un seul réseau (ou aucun) a été remonté par Windows. "
                  "« netsh wlan show networks » lit le cache de balayage interne de "
                  "Windows, qui peut rester figé sur le réseau déjà connecté tant qu'une "
                  "analyse active n'a pas été relancée. Essaie d'ouvrir une fois le "
                  "sélecteur Wi-Fi de Windows (icône réseau de la barre des tâches), "
                  "attends 2-3 secondes qu'il liste les réseaux, referme-le, PUIS relance "
                  "le scan ici.")
    return reseaux, "", sortie


def _scan_wifi_linux(timeout):
    try:
        subprocess.run(["nmcli", "dev", "wifi", "rescan"], capture_output=True,
                       timeout=timeout, text=True)
    except Exception:
        pass  # le rescan peut être refusé (droits, carte occupée) : on liste quand même
    try:
        r = subprocess.run(["nmcli", "-t", "-f", "SSID,BSSID,SIGNAL,CHAN,SECURITY",
                           "dev", "wifi", "list"], capture_output=True, text=True,
                          timeout=timeout, errors="replace")
    except FileNotFoundError:
        return [], ("« nmcli » est introuvable sur ce système (NetworkManager absent). "
                    "Installe-le (ex. « sudo apt install network-manager ») ou utilise "
                    "« iwlist <interface> scan » manuellement."), ""
    except subprocess.TimeoutExpired:
        return [], "nmcli n'a pas répondu à temps.", ""
    if r.returncode != 0:
        msg = (r.stderr or r.stdout).strip()[:300]
        return [], (msg or "nmcli a échoué sans message (carte Wi-Fi absente ou "
                    "désactivée ?)."), (r.stdout or "") + (r.stderr or "")

    reseaux = []
    for ligne in r.stdout.splitlines():
        if not ligne.strip():
            continue
        champs = re.split(r"(?<!\\):", ligne)
        champs = [c.replace("\\:", ":") for c in champs]
        if len(champs) < 5:
            continue
        ssid, bssid, signal, chan, sec = champs[:5]
        if not re.fullmatch(r"[0-9a-fA-F:]{17}", bssid or ""):
            continue
        reseaux.append({"ssid": ssid.strip() or "(SSID masqué)", "bssid": bssid.lower(),
                        "signal": int(signal) if signal.isdigit() else None,
                        "canal": chan.strip(), "securite": sec.strip() or "Ouvert"})
    return reseaux, "", r.stdout


_AIRPORT_BIN = ("/System/Library/PrivateFrameworks/Apple80211.framework/"
               "Versions/Current/Resources/airport")


def _scan_wifi_macos(timeout):
    if not os.path.exists(_AIRPORT_BIN):
        return [], ("L'utilitaire « airport » est absent de ce Mac (retiré sur les versions "
                    "récentes de macOS) : impossible de lister le Wi-Fi depuis ce script sur "
                    "cette version de macOS. Utilise le menu Wi-Fi (⌥ + clic) à la place."), ""
    try:
        r = subprocess.run([_AIRPORT_BIN, "-s"], capture_output=True, text=True,
                           timeout=timeout, errors="replace")
    except subprocess.TimeoutExpired:
        return [], "airport n'a pas répondu à temps.", ""
    if r.returncode != 0:
        return [], ((r.stderr or r.stdout).strip()[:300] or
                    "airport a échoué sans message."), (r.stdout or "") + (r.stderr or "")
    lignes = [l for l in r.stdout.splitlines() if l.strip()]
    if len(lignes) < 2:
        return [], ("Aucun réseau détecté (Wi-Fi désactivé, ou aucun point d'accès à "
                    "portée)."), r.stdout

    entete = lignes[0]
    pos_bssid = entete.find("BSSID")
    pos_rssi = entete.find("RSSI")
    pos_channel = entete.find("CHANNEL")
    pos_security = entete.lower().find("security")
    if pos_bssid < 0 or pos_rssi < 0:
        return [], "Format de sortie de « airport » non reconnu.", r.stdout

    reseaux = []
    for l in lignes[1:]:
        ssid = l[:pos_bssid].strip()
        zone_bssid = l[pos_bssid:pos_rssi]
        m_bssid = re.search(r"([0-9a-fA-F]{2}(?::[0-9a-fA-F]{2}){5})", zone_bssid)
        fin_rssi = pos_channel if pos_channel > pos_rssi else len(l)
        m_rssi = re.search(r"-?\d+", l[pos_rssi:fin_rssi])
        canal, securite = "", ""
        if pos_channel >= 0:
            fin_canal = pos_security if pos_security > pos_channel else len(l)
            canal = l[pos_channel:fin_canal].strip().split()[0] if l[pos_channel:fin_canal].strip() else ""
        if pos_security >= 0:
            securite = l[pos_security:].strip()
        reseaux.append({"ssid": ssid or "(SSID masqué)",
                        "bssid": m_bssid.group(1).lower() if m_bssid else "",
                        "signal": int(m_rssi.group(0)) if m_rssi else None,
                        "canal": canal, "securite": securite or "Ouvert"})
    return reseaux, ""


def local_networks():
    """Jamais vide : au pire la boucle locale, pour que l'interface démarre toujours."""
    nets = []
    for ip, prefix in local_interfaces():
        try:
            net = ipaddress.IPv4Network(f"{ip}/{prefix or 24}", strict=False)
        except ValueError:
            continue
        if net.num_addresses > 4096:
            try:
                net = ipaddress.IPv4Network(f"{ip}/20", strict=False)
            except ValueError:
                continue
        nets.append(net)
    if not nets:
        ip = ip_locale()
        if ip:
            nets.append(ipaddress.IPv4Network(ip.rsplit(".", 1)[0] + ".0/24", strict=False))
        else:
            nets.append(ipaddress.IPv4Network("127.0.0.1/32"))
    uniq, seen = [], set()
    for n in nets:
        if str(n) not in seen:
            seen.add(str(n))
            uniq.append(n)
    return uniq or [ipaddress.IPv4Network("127.0.0.1/32")]


def arp_table():
    table = {}
    try:
        if sys.platform in ("win32", "darwin"):
            txt = subprocess.run(["arp", "-a"], capture_output=True, text=True, timeout=5,
                                 errors="replace",
                                 creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0)).stdout
            for m in re.finditer(r"(\d+\.\d+\.\d+\.\d+)\s+(?:[^\s]+\s+)?([0-9a-fA-F:-]{17})", txt):
                ip, mac = m.group(1), normalise_mac(m.group(2))
                if mac and not ip.endswith(".255"):
                    table[ip] = mac
        else:
            with open("/proc/net/arp", encoding="utf-8") as f:
                for line in f.readlines()[1:]:
                    p = line.split()
                    if len(p) >= 4:
                        mac = normalise_mac(p[3])
                        if mac:
                            table[p[0]] = mac
    except (OSError, subprocess.SubprocessError):
        pass
    return table


def flood_arp(hosts, stop, timeout=0.35, workers=64):
    def knock(ip):
        if stop.is_set():
            return
        for port in (80, 443, 445):
            if stop.is_set():
                return
            try:
                socket.create_connection((ip, port), timeout=timeout).close()
                return
            except ConnectionRefusedError:
                return
            except OSError:
                continue
    parallel(hosts, knock, workers, stop, lambda _: None)


def netbios_name(ip, timeout=0.6, stop=None):
    if stop is not None and stop.is_set():
        return ""
    header = (b"\x82\x28\x00\x00\x00\x01\x00\x00\x00\x00\x00\x00\x20\x43\x4b\x41\x41\x41\x41"
              + b"\x41" * 30 + b"\x00\x00\x21\x00\x01")
    s = None
    try:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        s.settimeout(timeout)
        s.sendto(header, (ip, 137))
        data = s.recvfrom(1024)[0]
        if len(data) < 57:
            return ""
        for i in range(data[56]):
            off = 57 + i * 18
            if off + 16 > len(data):
                break
            name = data[off:off + 15].decode("latin-1", "replace").rstrip(" \x00")
            if name and not name.isdigit() and name.upper() not in ("__MSBROWSE__", "WORKGROUP"):
                return name
        return ""
    except OSError:
        return ""
    finally:
        if s:
            s.close()


_mdns_sock = None
_mdns_lock = threading.Lock()


def _mdns_socket():
    global _mdns_sock
    if _mdns_sock is None:
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
        try:
            s.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
            if hasattr(socket, "SO_REUSEPORT"):
                try:
                    s.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEPORT, 1)
                except OSError:
                    pass
            s.bind(("", 5353))
            s.settimeout(1.0)
        except OSError:
            s.close()
            return None
        _mdns_sock = s
    return _mdns_sock


def mdns_name(ip, timeout=1.0, stop=None):
    if stop is not None and stop.is_set():
        return ""
    labels = b"".join(bytes([len(p)]) + p.encode()
                      for p in "_services._dns-sd._udp.local".split("."))
    query = b"\x00\x00\x12\x34\x00\x00\x00\x01\x00\x00\x00\x00\x00\x00" + labels + b"\x00\x0c\x00\x01"
    with _mdns_lock:
        s = _mdns_socket()
        if s is None:
            return ""
        try:
            s.settimeout(timeout)
            s.sendto(query, (ip, 5353))
            data = s.recvfrom(4096)[0]
        except OSError:
            return ""
    for n in re.findall(rb"[\x03-\x1f][ -~]{2,60}", data):
        t = n[1:].decode("latin-1", "replace")
        if "dns-sd" not in t and not t.startswith(("tcp", "udp", "local")):
            return t
    return ""


def vendor_from_name(name):
    low = (name or "").lower()
    for frag, brand in NAME_VENDOR_HINTS:
        if frag in low:
            return brand
    return ""


INFRA_VENDORS = {
    "Supermicro", "Dell", "HP", "Intel", "Hitachi", "Cisco", "Mikrotik",
    "Ubiquiti", "Zyxel", "Netgear", "TP-Link", "Asus", "Asustek",
    "Meraki / Cisco", "Livebox / Orange", "Freebox / Free", "Bbox / Bouygues",
    "SFR Box", "VMware / ESXi", "VMware", "VirtualBox", "Microsoft Hyper-V",
}


def device_type(open_ports, vendor):
    if vendor in INFRA_VENDORS and not any(
            p in open_ports for p in (554, 8554, 9100, 631, 32400)):
        return "Infrastructure réseau"
    for need, label in TYPE_HINTS:
        if any(p in open_ports for p in need):
            return label
    if vendor in ("Raspberry Pi", "Apple", "Samsung", "Xiaomi", "Amazon Echo",
                  "Google", "Android"):
        return "Terminal / IoT grand public"
    return ""


def is_alive(ip, timeout, stop=None):
    for port in DISCOVERY_PORTS[:12]:
        if stop is not None and stop.is_set():
            return False
        try:
            socket.create_connection((ip, port), timeout=timeout).close()
            return True
        except ConnectionRefusedError:
            return True
        except OSError:
            continue
    return False


def enumerate_network(targets, stop, on_alive, timeout, workers):
    seen = set()

    def emit(ip, mac=""):
        if ip not in seen:
            seen.add(ip)
            on_alive(ip, mac)

    priv = [t for t in targets if is_private(t)]
    for t in targets:
        if t not in priv:
            emit(t)
    if priv and not stop.is_set():
        flood_arp(priv, stop)
        table = arp_table()
        for ip in priv:
            if ip in table:
                emit(ip, table[ip])
        reste = [ip for ip in priv if ip not in seen]
        if reste and not stop.is_set():
            parallel(reste, lambda ip: ip if is_alive(ip, timeout, stop) else None,
                     workers, stop, emit, None)
    return seen


_svc_cache = {}


def guess_service(port):
    if port not in _svc_cache:
        try:
            _svc_cache[port] = socket.getservbyport(port, "tcp")
        except OSError:
            _svc_cache[port] = "inconnu"
    return _svc_cache[port]


def service_name(port):
    rule = PORT_RULES.get(port)
    return rule[0] if rule else guess_service(port)


def banner_to_service(banner):
    low = banner.lower()
    for pat, name in SIG_SERVICE:
        if re.search(pat, low):
            return name
    return ""


def grab_banner(sock, timeout):
    sock.settimeout(min(timeout, 1.2))
    try:
        data = sock.recv(512)
    except OSError:
        return ""
    txt = "".join(c if c.isprintable() else " " for c in data.decode("latin-1", "replace"))
    return re.sub(r"\s+", " ", txt).strip()[:400]


def reverse_dns(ip):
    try:
        return socket.gethostbyaddr(ip)[0]
    except OSError:
        return ""


def rdap_lookup(ip, timeout=6):
    out = {}
    try:
        req = urllib.request.Request(f"https://rdap.org/ip/{ip}",
                                     headers={"User-Agent": "ColaNet/6.0",
                                              "Accept": "application/rdap+json"})
        with urllib.request.urlopen(req, timeout=timeout) as r:
            data = json.loads(r.read(200_000))
    except Exception:
        return {}
    for e in data.get("entities", []):
        v = e.get("vcardArray")
        if v and len(v) > 1 and "org" not in out:
            for it in v[1]:
                if it[0] == "fn":
                    out["org"] = str(it[3])[:120]
    if data.get("name"):
        out["netname"] = str(data["name"])[:80]
    if data.get("country"):
        out["country"] = str(data["country"]).upper()
    if data.get("startAddress"):
        out["range"] = f"{data.get('startAddress')} - {data.get('endAddress', '')}"
    return out


def geo_lookup(ip, timeout=5):
    if is_private(ip):
        return {}
    try:
        url = ("http://ip-api.com/json/" + ip +
               "?fields=status,country,regionName,city,isp,org,as,lat,lon")
        with urllib.request.urlopen(url, timeout=timeout) as f:
            d = json.loads(f.read(8000))
        if d.get("status") != "success":
            return {}
        return {"ville": d.get("city", ""), "region": d.get("regionName", ""),
                "pays": d.get("country", ""), "org": d.get("org") or d.get("isp", ""),
                "asn": d.get("as", ""), "lat": d.get("lat"), "lon": d.get("lon")}
    except Exception:
        return {}


def cert_info(ip, port, timeout):
    ctx = ssl.create_default_context()
    ctx.check_hostname = False
    ctx.verify_mode = ssl.CERT_NONE
    try:
        with socket.create_connection((ip, port), timeout=max(timeout, 3)) as s:
            with ctx.wrap_socket(s, server_hostname=ip) as ss:
                cert = ss.getpeercert()
                ver = ss.version()
    except Exception as e:
        return {"erreur": str(e)[:100]}
    if not cert:
        return {"erreur": "certificat illisible"}
    subj = {k: v for t in cert.get("subject", ()) for k, v in t}
    iss = {k: v for t in cert.get("issuer", ()) for k, v in t}
    return {"sujet": subj.get("commonName", ""), "emetteur": iss.get("organizationName", ""),
            "notAfter": cert.get("notAfter", ""),
            "san": [v for k, v in cert.get("subjectAltName", ())][:8], "tls": ver,
            "auto_signe": bool(subj) and subj == iss}


def http_full(ip, port, tls, timeout):
    try:
        if tls:
            ctx = ssl.create_default_context()
            ctx.check_hostname = False
            ctx.verify_mode = ssl.CERT_NONE
            conn = http.client.HTTPSConnection(ip, port, timeout=max(timeout, 3), context=ctx)
        else:
            conn = http.client.HTTPConnection(ip, port, timeout=max(timeout, 3))
        conn.request("GET", "/", headers={"User-Agent": "ColaNet/6.0"})
        resp = conn.getresponse()
        corps = resp.read(3000)
        headers = {k.lower(): v for k, v in resp.getheaders()}
        status = resp.status
        conn.close()
        return {"headers": headers, "status": status, "tls": tls,
                "corps": corps.decode("latin-1", "replace")}
    except Exception:
        return None


def analyze(ip, port, banner, web):
    rule = PORT_RULES.get(port)
    if rule:
        service, risk, issue, advice = rule
    else:
        service = banner_to_service(banner) or guess_service(port)
        risk = "INFO"
        issue = "Port ouvert : vérifier que ce service doit être joignable."
        advice = "Fermer si non indispensable."
    issues, advices = [(risk, issue)], [advice]
    extra = {}

    if web:
        h, st = web["headers"], web["status"]
        loc = h.get("location", "").lower()
        if not web["tls"] and st in (301, 302, 307, 308) and loc.startswith("https://"):
            issues = [("INFO", "HTTP redirige vers HTTPS : correct.")]
            advices = ["Aucune action requise."]
        else:
            missing = []
            if web["tls"] and "strict-transport-security" not in h:
                missing.append("HSTS")
            csp = h.get("content-security-policy", "")
            if not csp:
                missing.append("CSP")
            if "x-content-type-options" not in h:
                missing.append("X-Content-Type-Options")
            if "x-frame-options" not in h and "frame-ancestors" not in csp:
                missing.append("X-Frame-Options")
            if missing:
                issues.append(("FAIBLE", "En-têtes de sécurité manquants : " + ", ".join(missing) + "."))
                advices.append("Ajouter ces en-têtes (serveur / reverse proxy).")
        if re.search(r"\d+\.\d+", banner):
            issues.append(("FAIBLE", f"Version divulguée : {banner[:80]}."))
            advices.append("Masquer les versions (server_tokens off…).")
        extra["http"] = st
        extra["en-tetes"] = dict(list(h.items())[:15])

    low = banner.lower()
    for pat, r, msg, adv in BANNER_RULES:
        if re.search(pat, low):
            issues.append((r, msg))
            advices.append(adv)

    produit = PORT_PRODUIT.get(port, "")
    if not produit and banner:
        for mot in ("openssh", "vsftpd", "proftpd", "apache", "nginx", "openssl",
                    "microsoft-iis", "php", "redis", "mongodb", "mysql", "tomcat",
                    "jenkins", "elasticsearch", "docker", "cups", "samba", "wordpress",
                    "fortios", "citrix", "log4j", "smb", "rdp"):
            if mot in low:
                produit = mot
                break
    extra["cve"] = cve_matches(produit, banner)
    for cve, r, msg in extra["cve"]:
        issues.append((r, f"{cve} : {msg}"))
        advices.append(f"Correctif {cve} à appliquer.")

    defaut = DEFAULT_CREDS_PORTS.get(port)
    if defaut:
        issues.append(("MOYEN", f"Ce type de service ({defaut}) est fréquemment laissé "
                                "avec un identifiant par défaut (admin/admin ou similaire)."))
        advices.append("Vérifier et changer l'identifiant/mot de passe par défaut de cet appareil.")

    top = max(issues, key=lambda x: RISK_ORDER[x[0]])[0]
    return Result(ip, port, service, top, banner, issues, advices, extra)


def probe(ip, port, timeout, states=None, stop=None):
    if stop is not None and stop.is_set():
        return None
    try:
        s = socket.create_connection((ip, port), timeout=timeout)
    except ConnectionRefusedError:
        if states is not None:
            states[ip][port] = ST_CLOSED
        return None
    except OSError:
        if states is not None:
            states[ip][port] = ST_FILTERED
        return None
    if states is not None:
        states[ip][port] = ST_OPEN
    banner, web = "", None
    try:
        if port in SONDES:
            try:
                s.sendall(SONDES[port])
            except OSError:
                pass
        if port not in TLS_PORTS and port not in WEB_PORTS:
            banner = grab_banner(s, timeout)
    finally:
        s.close()
    if port in WEB_PORTS or banner_to_service(banner) == "HTTP":
        istls = port in TLS_PORTS or "https" in banner.lower()
        web = http_full(ip, port, istls, timeout)
        if web:
            h = web["headers"]
            banner = " ".join(x for x in (h.get("server", ""), h.get("x-powered-by", "")) if x).strip()
    return analyze(ip, port, banner, web)


def compress_states(arr, ports):
    runs, cur = [], None
    for p in ports:
        s = arr[p]
        if s and cur and cur[0] == s and p == cur[2] + 1:
            cur[2] = p
        else:
            if cur:
                runs.append(tuple(cur))
            cur = [s, p, p] if s else None
    if cur:
        runs.append(tuple(cur))
    return runs


_END = object()


def parallel(items, fn, workers, stop, on_result, on_progress=None):
    it = iter(items)
    lock = threading.Lock()
    done = [0]

    def run():
        while not stop.is_set():
            with lock:
                item = next(it, _END)
            if item is _END:
                return
            try:
                res = fn(item)
            except Exception:
                res = None
            with lock:
                done[0] += 1
                n = done[0]
            if res is not None:
                on_result(res)
            if on_progress and n % 25 == 0:
                on_progress(n)

    threads = [threading.Thread(target=run, daemon=True) for _ in range(max(1, workers))]
    for t in threads:
        t.start()
    # Attendre la fin réelle du travail : on ne sort plus après un délai fixe
    # arbitraire (l'ancienne version rendait la main après 0.25 s quoi qu'il
    # arrive, ce qui faisait croire le scan terminé alors que la quasi-totalité
    # des hôtes/ports n'avaient pas encore été testés). On interroge chaque
    # thread par petites tranches pour rester réactif au bouton Arrêter.
    for t in threads:
        while t.is_alive():
            t.join(0.2)
            if stop.is_set():
                break
    if on_progress and not stop.is_set():
        on_progress(done[0])


# ══════════════════════════════════════════════════════════════════════════════

# ══════════════════════════════════════════════════════════════════════════════
#  0.18.0 : présence, favoris VNC, Wake-on-LAN, trafic, couleurs
# ══════════════════════════════════════════════════════════════════════════════

PRESENCE_PATH = os.path.join(os.path.expanduser("~"), ".colanet_presence.json")
VNC_FAVORIS_PATH = os.path.join(os.path.expanduser("~"), ".colanet_vnc_favoris.json")


def _charger_json_local(chemin, defaut):
    try:
        with open(chemin, encoding="utf-8") as f:
            data = json.load(f)
        return data if isinstance(data, type(defaut)) else defaut
    except (OSError, ValueError):
        return defaut


def _sauver_json_local(chemin, data):
    try:
        with open(chemin, "w", encoding="utf-8") as f:
            json.dump(data, f, ensure_ascii=False)
        return True
    except OSError:
        return False


def _melange_hex(c1, c2, t):
    """Mélange deux couleurs #rrggbb (t=0 → c1, t=1 → c2)."""
    try:
        a = tuple(int(c1[i:i + 2], 16) for i in (1, 3, 5))
        b = tuple(int(c2[i:i + 2], 16) for i in (1, 3, 5))
    except (ValueError, IndexError):
        return c1
    return "#%02x%02x%02x" % tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def _luminance_hex(couleur):
    try:
        r, g, b = (int(couleur[i:i + 2], 16) / 255 for i in (1, 3, 5))
    except (ValueError, IndexError):
        return 0.0
    def lin(v):
        return v / 12.92 if v <= 0.04045 else ((v + 0.055) / 1.055) ** 2.4
    return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)


def texte_sur_couleur(fond):
    """Texte noir ou blanc, celui qui se lit le mieux sur `fond`.

    Le blanc sur les accents clairs (jaune, cyan, vert…) était quasi
    invisible : on choisit selon la luminance réelle du fond.
    """
    lum = _luminance_hex(fond)
    contraste_blanc = 1.05 / (lum + 0.05)
    # Biais pour le blanc (le look d'origine, ex. Rouge Noir Blanc) : on ne
    # passe au noir que quand le blanc devient vraiment illisible (< 3:1,
    # jaune/cyan/vert/orange/violet clair).
    return "#ffffff" if contraste_blanc >= 3.0 else "#101014"


def theme_personnalise(accent):
    """Thème « Noir Blanc » généré autour d'une couleur choisie par l'utilisateur."""
    if not re.fullmatch(r"#[0-9a-fA-F]{6}", accent or ""):
        accent = "#ff2d3f"
    accent = accent.lower()
    bord = _melange_hex(accent, "#0a0a0c", 0.35)
    actif = _melange_hex(accent, "#000000", 0.30)
    survol = _melange_hex(accent, "#0a0a0c", 0.82)
    haut = tuple(int(_melange_hex(accent, "#000000", 0.82)[i:i + 2], 16)
                 for i in (1, 3, 5))
    return {
        "BG": "#0a0a0c", "PANEL": "#16161a", "PANEL2": "#1f1f24",
        "PANEL3": "#2c2c33", "BORDER": bord, "FG": "#ffffff",
        "MUTED": "#c9c9d1", "ACCENT": accent,
        "ACCENT_DIM": _melange_hex(accent, "#000000", 0.55),
        "VERRE": {"FOND": "#0a0a0c", "BARRE": "#141418", "ENTETE": "#1a1a20",
                  "BORD": _melange_hex(accent, "#ffffff", 0.15),
                  "REFLET": "#ffffff", "ACTIF": actif,
                  "ACTIF_TEXTE": texte_sur_couleur(actif), "SURVOL": survol,
                  "TEXTE_NAV": "#ececf1", "CARTE_SURVOL": "#232329"},
        "GRADIENT": (haut, (5, 5, 7)),
        "ORBES": (accent, _melange_hex(accent, "#000000", 0.45),
                  _melange_hex(accent, "#ffffff", 0.20), "#3f3f46"),
    }


def wol_envoyer(mac, broadcasts=("255.255.255.255",)):
    """Wake-on-LAN : paquet magique UDP (6×FF + 16×MAC) sur le port 9."""
    hexa = re.sub(r"[^0-9a-fA-F]", "", mac or "")
    if len(hexa) != 12:
        return False
    paquet = b"\xff" * 6 + bytes.fromhex(hexa) * 16
    ok = False
    for cible in broadcasts:
        try:
            with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as s:
                s.setsockopt(socket.SOL_SOCKET, socket.SO_BROADCAST, 1)
                s.sendto(paquet, (cible, 9))
                s.sendto(paquet, (cible, 7))
            ok = True
        except OSError:
            continue
    return ok


def compteurs_reseau():
    """Octets reçus/envoyés cumulés de la machine (None si indisponible).

    Sert au mode néon : la différence entre deux lectures donne le débit
    réel qui traverse la carte réseau.
    """
    try:
        import psutil
        c = psutil.net_io_counters()
        return c.bytes_recv, c.bytes_sent
    except Exception:
        pass
    try:
        if sys.platform.startswith("linux"):
            rx = tx = 0
            with open("/proc/net/dev", encoding="utf-8") as f:
                for ligne in f.readlines()[2:]:
                    nom, _, reste = ligne.partition(":")
                    if nom.strip() == "lo":
                        continue
                    champs = reste.split()
                    rx += int(champs[0]); tx += int(champs[8])
            return rx, tx
        if sys.platform == "win32":
            txt = subprocess.run(["netstat", "-e"], capture_output=True, text=True,
                                 timeout=5, errors="replace",
                                 creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0)).stdout
            for ligne in txt.splitlines():
                if "Octets" in ligne or "Bytes" in ligne:
                    champs = [c for c in ligne.split()
                              if re.fullmatch(r"[\d.,]+", c)]
                    if len(champs) >= 2:
                        vals = [int(re.sub(r"\D", "", c)) for c in champs[:2]]
                        return vals[0], vals[1]
        if sys.platform == "darwin":
            txt = subprocess.run(["netstat", "-ib"], capture_output=True, text=True,
                                 timeout=5, errors="replace").stdout
            rx = tx = 0
            for ligne in txt.splitlines()[1:]:
                champs = ligne.split()
                if len(champs) >= 10 and champs[0].startswith("en"):
                    try:
                        rx += int(champs[6]); tx += int(champs[9])
                    except ValueError:
                        pass
            if rx or tx:
                return rx, tx
    except Exception:
        pass
    return None


#  PALETTE & STYLE
# ══════════════════════════════════════════════════════════════════════════════

# Palette ColaNet « Violet Night » inspirée de la référence fournie.
# Palette « Liquid Glass » : surfaces froides, lavande et reflets doux.
BG, PANEL, PANEL2, PANEL3 = "#12162f", "#272e55", "#303862", "#3d4778"
BORDER, FG, MUTED, ACCENT = "#7e8ac0", "#f7f8ff", "#c3cbe6", "#a78bfa"
ACCENT_DIM = "#4c5596"
RISK_COLORS = {"CRITIQUE": "#fb7185", "ÉLEVÉ": "#fb923c", "MOYEN": "#fbbf24",
               "FAIBLE": "#60a5fa", "INFO": "#8ba0bd"}
RISK_BG = {"CRITIQUE": "#2b141d", "ÉLEVÉ": "#2b1c12", "MOYEN": "#2b2410",
           "FAIBLE": "#131f33", "INFO": "#141c29"}
STATE_COLORS = {ST_OPEN: "#34d399", ST_CLOSED: "#8296b4", ST_FILTERED: "#fbbf24"}
CONF_COLORS = {CONF_FACT: "#34d399", CONF_DECL: "#fbbf24", CONF_NET: "#60a5fa",
               CONF_EXT: "#c084fc"}
MAX_PORT_ROWS = 4000

# Thème clair, choisi dans Réglages > Apparence (par défaut : thème sombre
# ci-dessus). Les couleurs de risque/état restent les mêmes (déjà lisibles sur
# fond clair), seules les couleurs de fond/texte/bordure changent.
THEME_CLAIR = {
    "BG": "#eef1f6", "PANEL": "#ffffff", "PANEL2": "#f3f5f9", "PANEL3": "#e6eaf1",
    "BORDER": "#d4dae3", "FG": "#111827", "MUTED": "#5b6472", "ACCENT": "#0d9488",
    "ACCENT_DIM": "#cdf3ed",
}
RISK_BG_CLAIR = {"CRITIQUE": "#fde2e6", "ÉLEVÉ": "#fde8d6", "MOYEN": "#fdf3d1",
                "FAIBLE": "#dbeafe", "INFO": "#e7ecf3"}

# Thèmes Liquid Glass supplémentaires (Réglages > Apparence) : palette,
# surfaces de verre, dégradé de fond et halos d'ambiance assortis.
THEMES = {
    "ocean": {
        "BG": "#06202b", "PANEL": "#0b3040", "PANEL2": "#0f3d50",
        "PANEL3": "#155066", "BORDER": "#3d8aa8", "FG": "#f2fbff",
        "MUTED": "#a8d4e2", "ACCENT": "#22d3ee", "ACCENT_DIM": "#155e75",
        "VERRE": {"FOND": "#06202b", "BARRE": "#0a2f40", "ENTETE": "#0d3a4d",
                  "BORD": "#57b6d4", "REFLET": "#e0f7ff", "ACTIF": "#0e7490",
                  "ACTIF_TEXTE": "#ffffff", "SURVOL": "#124a61",
                  "TEXTE_NAV": "#c4e9f5", "CARTE_SURVOL": "#11455c"},
        "GRADIENT": ((8, 47, 64), (3, 20, 28)),
        "ORBES": ("#0ea5c6", "#14b8a6", "#2563eb", "#06b6d4"),
    },
    "aurore": {
        "BG": "#0a1f1a", "PANEL": "#123128", "PANEL2": "#173d31",
        "PANEL3": "#1f5040", "BORDER": "#4da88a", "FG": "#f2fff8",
        "MUTED": "#a9d8c3", "ACCENT": "#34d399", "ACCENT_DIM": "#166e52",
        "VERRE": {"FOND": "#0a1f1a", "BARRE": "#102e25", "ENTETE": "#14382c",
                  "BORD": "#6fd3ae", "REFLET": "#e6fff3", "ACTIF": "#1d7a5c",
                  "ACTIF_TEXTE": "#ffffff", "SURVOL": "#1a4636",
                  "TEXTE_NAV": "#c8f0dc", "CARTE_SURVOL": "#1a4636"},
        "GRADIENT": ((13, 51, 40), (5, 24, 19)),
        "ORBES": ("#10b981", "#6d5cff", "#14b8a6", "#a3e635"),
    },
    "soleil": {
        "BG": "#241228", "PANEL": "#381b3d", "PANEL2": "#452248",
        "PANEL3": "#57305c", "BORDER": "#b06a9e", "FG": "#fff5fa",
        "MUTED": "#e3bcd4", "ACCENT": "#fb923c", "ACCENT_DIM": "#8a4a6e",
        "VERRE": {"FOND": "#241228", "BARRE": "#33183a", "ENTETE": "#3f1f46",
                  "BORD": "#d18ac0", "REFLET": "#ffe9f5", "ACTIF": "#9d4a7a",
                  "ACTIF_TEXTE": "#ffffff", "SURVOL": "#4c2754",
                  "TEXTE_NAV": "#f3d3e8", "CARTE_SURVOL": "#4c2754"},
        "GRADIENT": ((58, 26, 64), (28, 12, 34)),
        "ORBES": ("#f97316", "#ec4899", "#8b5cf6", "#f43f5e"),
    },
    "rouge": {
        "BG": "#0a0a0c", "PANEL": "#16161a", "PANEL2": "#1f1f24",
        "PANEL3": "#2c2c33", "BORDER": "#9e2b33", "FG": "#ffffff",
        "MUTED": "#c9c9d1", "ACCENT": "#ff2d3f", "ACCENT_DIM": "#7f1d24",
        "VERRE": {"FOND": "#0a0a0c", "BARRE": "#141418", "ENTETE": "#1a1a20",
                  "BORD": "#c23b47", "REFLET": "#ffffff", "ACTIF": "#b91c1c",
                  "ACTIF_TEXTE": "#ffffff", "SURVOL": "#2a1215",
                  "TEXTE_NAV": "#ececf1", "CARTE_SURVOL": "#232329"},
        "GRADIENT": ((30, 10, 14), (5, 5, 7)),
        "ORBES": ("#dc2626", "#7f1d1d", "#991b1b", "#3f3f46"),
    },
    "bleu": {
        "BG": "#0a0a0c", "PANEL": "#16161a", "PANEL2": "#1f1f24",
        "PANEL3": "#2c2c33", "BORDER": "#2b5ea8", "FG": "#ffffff",
        "MUTED": "#c9c9d1", "ACCENT": "#2f7bff", "ACCENT_DIM": "#1d3f7f",
        "VERRE": {"FOND": "#0a0a0c", "BARRE": "#141418", "ENTETE": "#1a1a20",
                  "BORD": "#4a8fe0", "REFLET": "#ffffff", "ACTIF": "#1d5fd1",
                  "ACTIF_TEXTE": "#ffffff", "SURVOL": "#101c2e",
                  "TEXTE_NAV": "#ececf1", "CARTE_SURVOL": "#232329"},
        "GRADIENT": ((10, 16, 34), (5, 5, 8)),
        "ORBES": ("#2563eb", "#1e3a8a", "#1d4ed8", "#3f3f46"),
    },
    "vert": {
        "BG": "#0a0a0c", "PANEL": "#16161a", "PANEL2": "#1f1f24",
        "PANEL3": "#2c2c33", "BORDER": "#2b9e57", "FG": "#ffffff",
        "MUTED": "#c9c9d1", "ACCENT": "#2ee66b", "ACCENT_DIM": "#14532d",
        "VERRE": {"FOND": "#0a0a0c", "BARRE": "#141418", "ENTETE": "#1a1a20",
                  "BORD": "#3fbf72", "REFLET": "#ffffff", "ACTIF": "#15803d",
                  "ACTIF_TEXTE": "#ffffff", "SURVOL": "#0f2417",
                  "TEXTE_NAV": "#ececf1", "CARTE_SURVOL": "#232329"},
        "GRADIENT": ((10, 30, 18), (5, 7, 6)),
        "ORBES": ("#16a34a", "#14532d", "#22c55e", "#3f3f46"),
    },
    "violet": {
        "BG": "#0a0a0c", "PANEL": "#16161a", "PANEL2": "#1f1f24",
        "PANEL3": "#2c2c33", "BORDER": "#7e3fa8", "FG": "#ffffff",
        "MUTED": "#c9c9d1", "ACCENT": "#b04dff", "ACCENT_DIM": "#4c1d95",
        "VERRE": {"FOND": "#0a0a0c", "BARRE": "#141418", "ENTETE": "#1a1a20",
                  "BORD": "#9d5fe0", "REFLET": "#ffffff", "ACTIF": "#7e22ce",
                  "ACTIF_TEXTE": "#ffffff", "SURVOL": "#1d1030",
                  "TEXTE_NAV": "#ececf1", "CARTE_SURVOL": "#232329"},
        "GRADIENT": ((24, 12, 36), (6, 5, 9)),
        "ORBES": ("#9333ea", "#581c87", "#a855f7", "#3f3f46"),
    },
    "orange": {
        "BG": "#0a0a0c", "PANEL": "#16161a", "PANEL2": "#1f1f24",
        "PANEL3": "#2c2c33", "BORDER": "#b35c14", "FG": "#ffffff",
        "MUTED": "#c9c9d1", "ACCENT": "#ff8a1e", "ACCENT_DIM": "#7c3f0e",
        "VERRE": {"FOND": "#0a0a0c", "BARRE": "#141418", "ENTETE": "#1a1a20",
                  "BORD": "#e08a3f", "REFLET": "#ffffff", "ACTIF": "#d96a06",
                  "ACTIF_TEXTE": "#ffffff", "SURVOL": "#2a1a0c",
                  "TEXTE_NAV": "#ececf1", "CARTE_SURVOL": "#232329"},
        "GRADIENT": ((34, 20, 8), (7, 6, 5)),
        "ORBES": ("#ea580c", "#9a3412", "#f97316", "#3f3f46"),
    },
    "rose": {
        "BG": "#0a0a0c", "PANEL": "#16161a", "PANEL2": "#1f1f24",
        "PANEL3": "#2c2c33", "BORDER": "#b03070", "FG": "#ffffff",
        "MUTED": "#c9c9d1", "ACCENT": "#ff4da6", "ACCENT_DIM": "#831843",
        "VERRE": {"FOND": "#0a0a0c", "BARRE": "#141418", "ENTETE": "#1a1a20",
                  "BORD": "#e05f9e", "REFLET": "#ffffff", "ACTIF": "#db2777",
                  "ACTIF_TEXTE": "#ffffff", "SURVOL": "#2a0f1e",
                  "TEXTE_NAV": "#ececf1", "CARTE_SURVOL": "#232329"},
        "GRADIENT": ((34, 10, 24), (7, 5, 7)),
        "ORBES": ("#ec4899", "#9d174d", "#f472b6", "#3f3f46"),
    },
    "jaune": {
        "BG": "#0a0a0c", "PANEL": "#16161a", "PANEL2": "#1f1f24",
        "PANEL3": "#2c2c33", "BORDER": "#b39b14", "FG": "#ffffff",
        "MUTED": "#c9c9d1", "ACCENT": "#ffd21e", "ACCENT_DIM": "#713f12",
        "VERRE": {"FOND": "#0a0a0c", "BARRE": "#141418", "ENTETE": "#1a1a20",
                  "BORD": "#e0c53f", "REFLET": "#ffffff", "ACTIF": "#ca9a04",
                  "ACTIF_TEXTE": "#ffffff", "SURVOL": "#29230c",
                  "TEXTE_NAV": "#ececf1", "CARTE_SURVOL": "#232329"},
        "GRADIENT": ((34, 30, 8), (7, 7, 5)),
        "ORBES": ("#eab308", "#854d0e", "#facc15", "#3f3f46"),
    },
    "cyan": {
        "BG": "#0a0a0c", "PANEL": "#16161a", "PANEL2": "#1f1f24",
        "PANEL3": "#2c2c33", "BORDER": "#149bb3", "FG": "#ffffff",
        "MUTED": "#c9c9d1", "ACCENT": "#1ee6ff", "ACCENT_DIM": "#155e75",
        "VERRE": {"FOND": "#0a0a0c", "BARRE": "#141418", "ENTETE": "#1a1a20",
                  "BORD": "#3fc7e0", "REFLET": "#ffffff", "ACTIF": "#0891b2",
                  "ACTIF_TEXTE": "#ffffff", "SURVOL": "#0c242a",
                  "TEXTE_NAV": "#ececf1", "CARTE_SURVOL": "#232329"},
        "GRADIENT": ((8, 30, 36), (5, 7, 8)),
        "ORBES": ("#06b6d4", "#155e75", "#22d3ee", "#3f3f46"),
    },
}

if sys.platform == "win32":
    FONT, MONO = "Segoe UI", "Consolas"
elif sys.platform == "darwin":
    FONT, MONO = "SF Pro Text", "SF Mono"
else:
    FONT, MONO = "DejaVu Sans", "DejaVu Sans Mono"

# Police choisie manuellement par l'utilisateur (page Réglages > Apparence),
# s'il y en a une d'enregistrée : elle remplace la police par défaut de la
# plateforme. Appliquée ici, avant toute construction de l'interface, car de
# très nombreux widgets utilisent déjà (FONT, taille) au moment où ils sont
# créés — les changer après coup un par un serait beaucoup plus fragile
# qu'appliquer la préférence une bonne fois, tout en haut, avant le départ.
_PREFS_POLICE = charger_prefs()
# Typographie UI lisible : les anciennes préférences Impact sont écartées,
# car cette police très condensée rend les menus difficiles à lire. Les autres
# préférences choisies par l'utilisateur restent respectées.
if sys.platform == "win32":
    FONT = "Segoe UI"
    MONO = "Consolas"
elif sys.platform == "darwin":
    FONT = "SF Pro Text"
    MONO = "SF Mono"
else:
    FONT = "DejaVu Sans"
    MONO = "DejaVu Sans Mono"
if _PREFS_POLICE.get("font") and _PREFS_POLICE["font"].lower() not in ("impact", "impact label"):
    FONT = _PREFS_POLICE["font"]
if _PREFS_POLICE.get("mono"):
    MONO = _PREFS_POLICE["mono"]

# Thème clair/sombre choisi dans Réglages > Apparence, appliqué pour la même
# raison et de la même façon que la police ci-dessus : avant toute construction
# de widget, en remplaçant les constantes de palette par défaut.
if _PREFS_POLICE.get("theme") == "perso":
    THEMES["perso"] = theme_personnalise(_PREFS_POLICE.get("couleur_perso", ""))
THEME_ACTIF = _PREFS_POLICE.get("theme") or "sombre"
if THEME_ACTIF not in ("sombre", "clair", *THEMES):
    THEME_ACTIF = "sombre"
if THEME_ACTIF == "clair":
    BG, PANEL, PANEL2, PANEL3 = (THEME_CLAIR["BG"], THEME_CLAIR["PANEL"],
                                 THEME_CLAIR["PANEL2"], THEME_CLAIR["PANEL3"])
    BORDER, FG, MUTED, ACCENT = (THEME_CLAIR["BORDER"], THEME_CLAIR["FG"],
                                 THEME_CLAIR["MUTED"], THEME_CLAIR["ACCENT"])
    ACCENT_DIM = THEME_CLAIR["ACCENT_DIM"]
    RISK_BG = RISK_BG_CLAIR
elif THEME_ACTIF in THEMES:
    _palette = THEMES[THEME_ACTIF]
    BG, PANEL, PANEL2, PANEL3 = (_palette["BG"], _palette["PANEL"],
                                 _palette["PANEL2"], _palette["PANEL3"])
    BORDER, FG, MUTED, ACCENT = (_palette["BORDER"], _palette["FG"],
                                 _palette["MUTED"], _palette["ACCENT"])
    ACCENT_DIM = _palette["ACCENT_DIM"]

# ── Liquid Glass ─────────────────────────────────────────────────────────────
# Surfaces de « verre » : fond profond, panneaux plus clairs et froids (comme
# s'ils laissaient passer la lumière du fond), bordure claire = reflet
# spéculaire sur l'arête, pilule active lumineuse. En thème clair, même
# principe en blanc bleuté.
if THEME_ACTIF in THEMES:
    _verre = THEMES[THEME_ACTIF]["VERRE"]
    VERRE_FOND = _verre["FOND"]
    VERRE_BARRE = _verre["BARRE"]
    VERRE_ENTETE = _verre["ENTETE"]
    VERRE_BORD = _verre["BORD"]
    VERRE_REFLET = _verre["REFLET"]
    VERRE_ACTIF = _verre["ACTIF"]
    VERRE_ACTIF_TEXTE = _verre["ACTIF_TEXTE"]
    VERRE_SURVOL = _verre["SURVOL"]
    VERRE_TEXTE_NAV = _verre["TEXTE_NAV"]
    VERRE_CARTE_SURVOL = _verre["CARTE_SURVOL"]
elif THEME_ACTIF == "clair":
    VERRE_FOND = "#e9edf9"      # coquille / fond derrière les panneaux
    VERRE_BARRE = "#eef1fd"     # sidebar, bandeaux
    VERRE_ENTETE = "#f7f9ff"    # barre du haut
    VERRE_BORD = "#c3cbe8"      # arête lumineuse
    VERRE_REFLET = "#ffffff"    # ligne spéculaire en haut des cartes
    VERRE_ACTIF = "#c9d2ff"     # pilule de navigation active
    VERRE_ACTIF_TEXTE = "#24306b"
    VERRE_SURVOL = "#dde4ff"
    VERRE_TEXTE_NAV = "#2a3358"
    VERRE_CARTE_SURVOL = "#ffffff"
else:
    VERRE_FOND = "#12162f"
    VERRE_BARRE = "#20264c"
    VERRE_ENTETE = "#262e57"
    VERRE_BORD = "#7c89c4"
    VERRE_REFLET = "#e8ecff"
    VERRE_ACTIF = "#565fb0"
    VERRE_ACTIF_TEXTE = "#ffffff"
    VERRE_SURVOL = "#343c6e"
    VERRE_TEXTE_NAV = "#c9d0f2"
    VERRE_CARTE_SURVOL = "#2e3560"

# ══════════════════════════════════════════════════════════════════════════════
#  RAPPORT PDF
# ══════════════════════════════════════════════════════════════════════════════

PDF_VERT_FONCE = "#07331f"
PDF_VERT = "#0f5f32"
PDF_VERT_CLAIR = "#39c25d"
PDF_VERT_VIF = "#7CE61A"
PDF_FOND = "#f3fbf2"
PDF_FOND_BANDE = "#e4f6e3"
PDF_TEXTE = "#13261a"
PDF_TEXTE_DOUX = "#4b6657"


def _pdf_appliquer_theme():
    """Le rapport PDF prend les couleurs du thème actif de ColaNet :
    fond, panneaux, texte et accent assortis à ce que tu vois à l'écran."""
    global PDF_VERT_FONCE, PDF_VERT, PDF_VERT_CLAIR, PDF_VERT_VIF
    global PDF_FOND, PDF_FOND_BANDE, PDF_TEXTE, PDF_TEXTE_DOUX
    clair = _luminance_hex(BG) > 0.5
    PDF_FOND = BG
    PDF_FOND_BANDE = PANEL
    PDF_TEXTE = FG
    PDF_TEXTE_DOUX = MUTED
    PDF_VERT = ACCENT_DIM
    PDF_VERT_CLAIR = ACCENT
    PDF_VERT_VIF = ACCENT
    PDF_VERT_FONCE = _melange_hex(BG, "#000000", 0.35) if not clair \
        else _melange_hex(ACCENT, "#000000", 0.45)

_logo_cache = {}


def _hex_vers_rgb01(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) / 255 for i in (0, 2, 4))


def _degrade_vertical(c, x, y, w, h, haut, bas, pas=1.5):
    """Dégradé vertical lissé : beaucoup de fines bandes plutôt qu'une seule
    couleur plate, pour un rendu « smooth » plutôt qu'un aplat brut."""
    rh, gh, bh = _hex_vers_rgb01(haut)
    rb, gb, bb = _hex_vers_rgb01(bas)
    n = max(1, int(h / pas))
    for i in range(n):
        t = i / max(1, n - 1)
        c.setFillColorRGB(rh + (rb - rh) * t, gh + (gb - gh) * t, bh + (bb - bh) * t)
        c.rect(x, y + h - (i + 1) * pas, w, pas + 0.75, fill=1, stroke=0)


def _logo_pdf_reader():
    if "img" not in _logo_cache:
        donnees = base64.b64decode(LOGO_PNG_B64)
        _logo_cache["img"] = ImageReader(io.BytesIO(donnees))
    return _logo_cache["img"]


def _pdf_arrondi(c, x, y, w, h, rayon, couleur, trait=None):
    c.setFillColor(couleur)
    if trait:
        c.setStrokeColor(trait)
        c.roundRect(x, y, w, h, rayon, fill=1, stroke=1)
    else:
        c.roundRect(x, y, w, h, rayon, fill=1, stroke=0)


def _pdf_entete_page(c, largeur, hauteur, titre):
    """Bande verte en haut de chaque page intérieure, avec mini-logo et titre
    — répété sur chaque page pour un rendu de rapport cohérent."""
    c.setFillColor(PDF_FOND)
    c.rect(0, 0, largeur, hauteur, fill=1, stroke=0)
    bande_h = 20 * MM_PDF
    _degrade_vertical(c, 0, hauteur - bande_h, largeur, bande_h, PDF_VERT, PDF_VERT_FONCE)
    c.setFillColor(ACCENT)
    c.rect(0, hauteur - bande_h - 1.2 * MM_PDF, largeur, 1.2 * MM_PDF, fill=1, stroke=0)
    try:
        c.drawImage(_logo_pdf_reader(), 10 * MM_PDF, hauteur - bande_h + 2.5 * MM_PDF,
                   width=15 * MM_PDF, height=15 * MM_PDF, mask="auto",
                   preserveAspectRatio=True)
    except Exception:
        pass
    c.setFillColor("#ffffff")
    c.setFont(f"{PDF_FONT}-Bold", 15)
    c.drawString(30 * MM_PDF, hauteur - bande_h + 10.5 * MM_PDF, "ColaNet")
    c.setFont(PDF_FONT, 9)
    c.setFillColor(ACCENT)
    c.drawString(30 * MM_PDF, hauteur - bande_h + 4.5 * MM_PDF, titre)
    return hauteur - bande_h - 6 * MM_PDF  # y de départ du contenu


def _pdf_pied_page(c, largeur, numero, horodatage):
    c.setFillColor(PDF_TEXTE_DOUX)
    c.setFont(PDF_FONT, 7.5)
    c.drawString(10 * MM_PDF, 8 * MM_PDF, f"Rapport généré par ColaNet · {horodatage}")
    c.drawRightString(largeur - 10 * MM_PDF, 8 * MM_PDF, f"Page {numero}")
    c.setStrokeColor(PDF_FOND_BANDE)
    c.setLineWidth(0.75)
    c.line(10 * MM_PDF, 12 * MM_PDF, largeur - 10 * MM_PDF, 12 * MM_PDF)


def _cle_tri_ip(ip):
    try:
        return (0, ipaddress.ip_address(ip))
    except ValueError:
        return (1, ip)


def _pdf_carte_stat(c, x, y, w, h, valeur, libelle, couleur):
    _pdf_arrondi(c, x, y, w, h, 2.6 * MM_PDF, PANEL)
    c.setStrokeColor(BORDER)
    c.setLineWidth(0.6)
    c.roundRect(x, y, w, h, 2.6 * MM_PDF, fill=0, stroke=1)
    c.setFillColor(couleur)
    c.rect(x, y, 2 * MM_PDF, h, fill=1, stroke=0)
    c.setFillColor(PDF_TEXTE)
    c.setFont(f"{PDF_FONT}-Bold", 19)
    c.drawString(x + 6 * MM_PDF, y + h - 11 * MM_PDF, str(valeur))
    c.setFillColor(PDF_TEXTE_DOUX)
    c.setFont(PDF_FONT, 7.5)
    c.drawString(x + 6 * MM_PDF, y + 5 * MM_PDF, libelle)


def _pdf_page_garde(c, largeur, hauteur, instantane):
    """Page de garde magazine : grande bande accent à gauche, titre énorme,
    score en anneau et chiffres clés en bas."""
    c.setFillColor(PDF_FOND)
    c.rect(0, 0, largeur, hauteur, fill=1, stroke=0)
    # Halos d'ambiance
    for cx, cy, r in ((175, 255, 55), (195, 180, 36), (150, 40, 60)):
        for i in range(14, 0, -1):
            c.setFillColor(_melange_hex(PDF_FOND, ACCENT, 0.04 + 0.018 * (14 - i)))
            c.circle(cx * MM_PDF, cy * MM_PDF, r * MM_PDF * i / 14, fill=1, stroke=0)
    # Bande accent verticale
    c.setFillColor(ACCENT)
    c.rect(0, 0, 14 * MM_PDF, hauteur, fill=1, stroke=0)
    c.setFillColor(_melange_hex(ACCENT, "#000000", 0.35))
    c.rect(14 * MM_PDF, 0, 2.2 * MM_PDF, hauteur, fill=1, stroke=0)
    try:
        c.drawImage(_logo_pdf_reader(), 24 * MM_PDF, hauteur - 62 * MM_PDF,
                    width=34 * MM_PDF, height=34 * MM_PDF, mask="auto",
                    preserveAspectRatio=True)
    except Exception:
        pass
    c.setFillColor(ACCENT)
    c.setFont(f"{PDF_FONT}-Bold", 11)
    c.drawString(24 * MM_PDF, hauteur - 76 * MM_PDF, "AUDIT RÉSEAU LOCAL")
    c.setFillColor(PDF_TEXTE)
    c.setFont(f"{PDF_FONT}-Bold", 46)
    c.drawString(22 * MM_PDF, hauteur - 95 * MM_PDF, "ColaNet")
    c.setFont(PDF_FONT, 17)
    c.setFillColor(PDF_TEXTE_DOUX)
    c.drawString(24 * MM_PDF, hauteur - 106 * MM_PDF, "Rapport d'analyse de ton réseau")
    c.setStrokeColor(ACCENT)
    c.setLineWidth(1.4 * MM_PDF)
    c.line(24 * MM_PDF, hauteur - 114 * MM_PDF, 74 * MM_PDF, hauteur - 114 * MM_PDF)
    c.setFont(PDF_FONT, 11.5)
    c.setFillColor(PDF_TEXTE)
    c.drawString(24 * MM_PDF, hauteur - 126 * MM_PDF,
                 f"Cible analysée : {instantane['cible']}")
    c.setFillColor(PDF_TEXTE_DOUX)
    c.drawString(24 * MM_PDF, hauteur - 133 * MM_PDF,
                 f"Analyse du {instantane['horodatage_scan']}")

    # Score en anneau, à droite
    score = _pdf_score(instantane)
    cx, cy, r = largeur - 42 * MM_PDF, hauteur - 128 * MM_PDF, 24 * MM_PDF
    c.setStrokeColor(BORDER)
    c.setLineWidth(5 * MM_PDF)
    c.circle(cx, cy, r, fill=0, stroke=1)
    coul = RISK_COLORS["FAIBLE"] if score >= 80 else \
        RISK_COLORS["MOYEN"] if score >= 50 else RISK_COLORS["CRITIQUE"]
    if score > 0:
        c.setStrokeColor(coul)
        p = c.beginPath()
        p.arc(cx - r, cy - r, cx + r, cy + r, startAng=90,
              extent=-360 * score / 100)
        c.drawPath(p, fill=0, stroke=1)
    c.setFillColor(PDF_TEXTE)
    c.setFont(f"{PDF_FONT}-Bold", 30)
    c.drawCentredString(cx, cy - 4 * MM_PDF, str(score))
    c.setFillColor(PDF_TEXTE_DOUX)
    c.setFont(PDF_FONT, 9)
    c.drawCentredString(cx, cy - 11 * MM_PDF, "score de sécurité")

    # Chiffres clés en bas, en cartes
    specs = [("appareils", instantane["nb_hotes"], ACCENT),
             ("ports ouverts", instantane["nb_ouverts"], RISK_COLORS["FAIBLE"]),
             ("critiques", instantane["totaux"].get("CRITIQUE", 0), RISK_COLORS["CRITIQUE"]),
             ("élevés", instantane["totaux"].get("ÉLEVÉ", 0), RISK_COLORS["ÉLEVÉ"]),
             ("moyens", instantane["totaux"].get("MOYEN", 0), RISK_COLORS["MOYEN"])]
    marge, ecart = 24 * MM_PDF, 4 * MM_PDF
    larg = (largeur - marge - 14 * MM_PDF - 4 * ecart) / 5
    y = 30 * MM_PDF
    for i, (libelle, valeur, couleur) in enumerate(specs):
        x = marge + i * (larg + ecart)
        _pdf_arrondi(c, x, y, larg, 34 * MM_PDF, 3.5 * MM_PDF, PANEL, trait=BORDER)
        c.setFillColor(couleur)
        c.roundRect(x, y + 30.5 * MM_PDF, larg, 3.5 * MM_PDF, 1.5 * MM_PDF,
                    fill=1, stroke=0)
        c.setFont(f"{PDF_FONT}-Bold", 24)
        c.drawCentredString(x + larg / 2, y + 16 * MM_PDF, str(valeur))
        c.setFillColor(PDF_TEXTE_DOUX)
        c.setFont(PDF_FONT, 8)
        c.drawCentredString(x + larg / 2, y + 8 * MM_PDF, libelle)
    c.setFillColor(PDF_TEXTE_DOUX)
    c.setFont(PDF_FONT, 8.5)
    c.drawString(24 * MM_PDF, 16 * MM_PDF,
                 "Usage défensif uniquement : tes propres équipements, "
                 "ou avec autorisation écrite.")
    c.showPage()


def _pdf_page_sommaire(c, largeur, hauteur, instantane, numero_page, horodatage_pied):
    y = _pdf_entete_page(c, largeur, hauteur, "Sommaire")
    marge = 14 * MM_PDF
    score = _pdf_score(instantane)
    verdict = ("Beau réseau, rien d'inquiétant." if score >= 80 else
               "Quelques points à corriger." if score >= 50 else
               "Plusieurs risques sérieux à traiter.")
    _pdf_arrondi(c, marge, y - 30 * MM_PDF, largeur - 2 * marge, 26 * MM_PDF,
                 4 * MM_PDF, PANEL, trait=BORDER)
    c.setFillColor(ACCENT)
    c.rect(marge, y - 30 * MM_PDF, 2.4 * MM_PDF, 26 * MM_PDF, fill=1, stroke=0)
    c.setFillColor(PDF_TEXTE)
    c.setFont(f"{PDF_FONT}-Bold", 13)
    c.drawString(marge + 8 * MM_PDF, y - 14 * MM_PDF, verdict)
    c.setFillColor(PDF_TEXTE_DOUX)
    c.setFont(PDF_FONT, 9.5)
    c.drawString(marge + 8 * MM_PDF, y - 22 * MM_PDF,
                 f"Score {score}/100 · {instantane['nb_hotes']} appareil(s) · "
                 f"{instantane['nb_ouverts']} service(s) · cible {instantane['cible']}")
    y -= 44 * MM_PDF
    chapitres = [
        ("01", "Résumé de l'analyse", "Chiffres clés et répartition des risques"),
        ("02", "Carte du réseau", "Tes appareils en bulles, comme dans ColaNet"),
        ("03", "Appareils détectés", "Une fiche par appareil : IP, MAC, ports"),
        ("04", "Ports et services", "Le détail de tout ce qui répond"),
        ("05", "Vulnérabilités", "Les constats de risque moyen et plus"),
        ("06", "Recommandations", "Quoi corriger, dans quel ordre"),
    ]
    for num, titre, desc in chapitres:
        _pdf_arrondi(c, marge, y - 17 * MM_PDF, largeur - 2 * marge, 15 * MM_PDF,
                     3 * MM_PDF, PANEL, trait=BORDER)
        c.setFillColor(ACCENT)
        c.setFont(f"{PDF_FONT}-Bold", 15)
        c.drawString(marge + 6 * MM_PDF, y - 11.5 * MM_PDF, num)
        c.setFillColor(PDF_TEXTE)
        c.setFont(f"{PDF_FONT}-Bold", 11)
        c.drawString(marge + 22 * MM_PDF, y - 8.5 * MM_PDF, titre)
        c.setFillColor(PDF_TEXTE_DOUX)
        c.setFont(PDF_FONT, 8.5)
        c.drawString(marge + 22 * MM_PDF, y - 13.5 * MM_PDF, desc)
        y -= 19 * MM_PDF
    _pdf_pied_page(c, largeur, numero_page[0], horodatage_pied)
    c.showPage()
    numero_page[0] += 1


def _pdf_page_resume(c, largeur, hauteur, instantane, numero_page, horodatage_pied):
    y = _pdf_entete_page(c, largeur, hauteur, "01 · Résumé de l'analyse")
    marge = 14 * MM_PDF
    largeur_dispo = largeur - 2 * marge
    # Donut des risques à gauche, légende à droite
    total = sum(instantane["totaux"].get(n, 0) for n in RISK_ORDER)
    cx, cy, r = marge + 34 * MM_PDF, y - 42 * MM_PDF, 30 * MM_PDF
    if total:
        debut = 90
        for niveau in ("CRITIQUE", "ÉLEVÉ", "MOYEN", "FAIBLE", "INFO"):
            n = instantane["totaux"].get(niveau, 0)
            if not n:
                continue
            part = 360 * n / total
            c.setFillColor(RISK_COLORS[niveau])
            c.wedge(cx - r, cy - r, cx + r, cy + r, startAng=debut,
                    extent=-part, fill=1, stroke=0)
            debut -= part
        c.setFillColor(PDF_FOND)
        c.circle(cx, cy, r * 0.58, fill=1, stroke=0)
        c.setFillColor(PDF_TEXTE)
        c.setFont(f"{PDF_FONT}-Bold", 22)
        c.drawCentredString(cx, cy - 3 * MM_PDF, str(total))
        c.setFillColor(PDF_TEXTE_DOUX)
        c.setFont(PDF_FONT, 8)
        c.drawCentredString(cx, cy - 9 * MM_PDF, "constats")
    ly = y - 16 * MM_PDF
    for niveau in ("CRITIQUE", "ÉLEVÉ", "MOYEN", "FAIBLE", "INFO"):
        n = instantane["totaux"].get(niveau, 0)
        x = marge + 78 * MM_PDF
        _pdf_arrondi(c, x, ly - 9 * MM_PDF, largeur_dispo - 78 * MM_PDF,
                     11 * MM_PDF, 2.5 * MM_PDF, PANEL, trait=BORDER)
        c.setFillColor(RISK_COLORS[niveau])
        c.circle(x + 6 * MM_PDF, ly - 3.5 * MM_PDF, 2.2 * MM_PDF, fill=1, stroke=0)
        c.setFillColor(PDF_TEXTE)
        c.setFont(f"{PDF_FONT}-Bold", 9.5)
        c.drawString(x + 11 * MM_PDF, ly - 5 * MM_PDF, niveau)
        c.setFont(f"{PDF_FONT}-Bold", 12)
        c.drawRightString(x + largeur_dispo - 78 * MM_PDF - 5 * MM_PDF,
                          ly - 5.5 * MM_PDF, str(n))
        ly -= 13.5 * MM_PDF
    y -= 88 * MM_PDF
    # Cartes chiffres clés
    specs = [("Appareils actifs", instantane["nb_hotes"], ACCENT),
             ("Ports ouverts", instantane["nb_ouverts"], RISK_COLORS["FAIBLE"]),
             ("Score de sécurité", f"{_pdf_score(instantane)}/100", ACCENT)]
    ecart = 5 * MM_PDF
    larg = (largeur_dispo - 2 * ecart) / 3
    for i, (libelle, valeur, couleur) in enumerate(specs):
        x = marge + i * (larg + ecart)
        _pdf_arrondi(c, x, y - 30 * MM_PDF, larg, 30 * MM_PDF, 3.5 * MM_PDF,
                     PANEL, trait=BORDER)
        c.setFillColor(couleur)
        c.setFont(f"{PDF_FONT}-Bold", 24)
        c.drawCentredString(x + larg / 2, y - 16 * MM_PDF, str(valeur))
        c.setFillColor(PDF_TEXTE_DOUX)
        c.setFont(PDF_FONT, 8.5)
        c.drawCentredString(x + larg / 2, y - 24 * MM_PDF, libelle)
    y -= 44 * MM_PDF
    c.setFillColor(PDF_TEXTE_DOUX)
    c.setFont(PDF_FONT, 9.5)
    texte = (f"{instantane['nb_hotes']} appareil(s) détecté(s) sur {instantane['cible']}, "
             f"pour {instantane['nb_ouverts']} service(s) identifié(s) au total. "
             "Ce rapport est purement informatif : il ne contient aucune instruction "
             "d'exploitation, uniquement des constats et des pistes de correction.")
    for ligne in _pdf_decoupe_texte(c, texte, largeur_dispo, PDF_FONT, 9.5):
        c.drawString(marge, y, ligne)
        y -= 5.4 * MM_PDF
    _pdf_pied_page(c, largeur, numero_page, horodatage_pied)
    c.showPage()


def _pdf_page_appareils(c, largeur, hauteur, instantane, numero_page, horodatage_pied):
    """Une fiche-carte par appareil, en grille de 2 colonnes."""
    marge = 14 * MM_PDF
    largeur_dispo = largeur - 2 * marge
    ecart = 5 * MM_PDF
    larg_carte = (largeur_dispo - ecart) / 2
    haut_carte = 30 * MM_PDF

    def entete(suffixe=""):
        return _pdf_entete_page(c, largeur, hauteur,
                                "03 · Appareils détectés" + suffixe)

    y = entete()
    if not instantane["hotes"]:
        c.setFillColor(PDF_TEXTE_DOUX)
        c.setFont(PDF_FONT, 10)
        c.drawString(marge, y - 10 * MM_PDF, "Aucun appareil détecté.")
    for i, h in enumerate(instantane["hotes"]):
        if i % 2 == 0:
            if y - haut_carte < 18 * MM_PDF:
                _pdf_pied_page(c, largeur, numero_page[0], horodatage_pied)
                c.showPage()
                numero_page[0] += 1
                y = entete(" (suite)")
            ligne_y = y - haut_carte
            y -= haut_carte + ecart
        x = marge + (i % 2) * (larg_carte + ecart)
        coul = RISK_COLORS["ÉLEVÉ"] if h["ouverts"] >= 5 else \
            RISK_COLORS["MOYEN"] if h["ouverts"] >= 2 else RISK_COLORS["FAIBLE"]
        _pdf_arrondi(c, x, ligne_y, larg_carte, haut_carte, 3.5 * MM_PDF,
                     PANEL, trait=BORDER)
        c.setFillColor(coul)
        c.circle(x + 9 * MM_PDF, ligne_y + haut_carte - 9 * MM_PDF,
                 4.5 * MM_PDF, fill=1, stroke=0)
        c.setFillColor("#ffffff")
        c.circle(x + 7.6 * MM_PDF, ligne_y + haut_carte - 7.4 * MM_PDF,
                 1.4 * MM_PDF, fill=1, stroke=0)
        c.setFillColor(PDF_TEXTE)
        c.setFont(f"{PDF_FONT}-Bold", 11)
        c.drawString(x + 17 * MM_PDF, ligne_y + haut_carte - 11 * MM_PDF,
                     (h["label"] or h["ip"])[:26])
        c.setFillColor(ACCENT)
        c.setFont(f"{PDF_FONT}-Bold", 9.5)
        c.drawString(x + 17 * MM_PDF, ligne_y + haut_carte - 17 * MM_PDF, h["ip"])
        c.setFillColor(PDF_TEXTE_DOUX)
        c.setFont(PDF_FONT, 8)
        c.drawString(x + 6 * MM_PDF, ligne_y + 9 * MM_PDF,
                     f"MAC {h['mac'] or '—'}")
        c.drawString(x + 6 * MM_PDF, ligne_y + 4.5 * MM_PDF,
                     f"{h['ouverts']} ouvert(s) · {h['fermes']} fermé(s) · "
                     f"{h['filtres']} filtré(s)")
    _pdf_pied_page(c, largeur, numero_page[0], horodatage_pied)
    c.showPage()
    numero_page[0] += 1


def _pdf_decoupe_texte(c, texte, largeur_max, police, taille):
    mots = texte.split()
    lignes, courante = [], ""
    for mot in mots:
        essai = (courante + " " + mot).strip()
        if c.stringWidth(essai, police, taille) <= largeur_max:
            courante = essai
        else:
            if courante:
                lignes.append(courante)
            courante = mot
    if courante:
        lignes.append(courante)
    return lignes




def _pdf_page_resultats(c, largeur, hauteur, lignes, titre, numero_page, horodatage_pied,
                        vide_texte):
    marge = 12 * MM_PDF
    largeur_table = largeur - 2 * marge
    colonnes = [("IP", 28), ("PORT", 14), ("SERVICE", 26), ("RISQUE", 20), ("CONSTAT", 0)]
    total_mm = sum(w for _, w in colonnes if w)
    reste_mm = max(0, (largeur_table / MM_PDF) - total_mm)

    def entete(suffixe=""):
        y = _pdf_entete_page(c, largeur, hauteur, titre + suffixe)
        c.setFillColor(ACCENT_DIM)
        c.rect(marge, y - 7 * MM_PDF, largeur_table, 7 * MM_PDF, fill=1, stroke=0)
        c.setFillColor(texte_sur_couleur(ACCENT_DIM))
        c.setFont(f"{PDF_FONT}-Bold", 7.6)
        xx = marge + 2 * MM_PDF
        for nom, w in colonnes:
            c.drawString(xx, y - 5 * MM_PDF, nom)
            xx += (w if w else reste_mm) * MM_PDF
        return y - 7 * MM_PDF

    y = entete()
    hauteur_ligne = 6.6 * MM_PDF
    if not lignes:
        c.setFillColor(PDF_TEXTE_DOUX)
        c.setFont(PDF_FONT, 9)
        c.drawString(marge + 2 * MM_PDF, y - 8 * MM_PDF, vide_texte)
    for i, r in enumerate(lignes):
        if y < 20 * MM_PDF:
            _pdf_pied_page(c, largeur, numero_page[0], horodatage_pied)
            c.showPage()
            numero_page[0] += 1
            y = entete(" (suite)")
        if i % 2 == 0:
            c.setFillColor(PDF_FOND_BANDE)
            c.rect(marge, y - hauteur_ligne, largeur_table, hauteur_ligne, fill=1, stroke=0)
        x = marge + 2 * MM_PDF
        c.setFont(PDF_FONT, 7.8)
        c.setFillColor(PDF_TEXTE)
        c.drawString(x, y - hauteur_ligne + 2.2 * MM_PDF, r["ip"]); x += colonnes[0][1] * MM_PDF
        c.drawString(x, y - hauteur_ligne + 2.2 * MM_PDF, str(r["port"])); x += colonnes[1][1] * MM_PDF
        c.drawString(x, y - hauteur_ligne + 2.2 * MM_PDF, (r["service"] or "—")[:20])
        x += colonnes[2][1] * MM_PDF
        couleur_risque = RISK_COLORS.get(r["risk"], "#9ca3af")
        _pdf_arrondi(c, x, y - hauteur_ligne + 1.1 * MM_PDF, 17 * MM_PDF, 4.2 * MM_PDF,
                    2 * MM_PDF, couleur_risque)
        c.setFont(f"{PDF_FONT}-Bold", 6.3)
        c.setFillColor("#17202a")
        c.drawCentredString(x + 8.5 * MM_PDF, y - hauteur_ligne + 2.2 * MM_PDF, r["risk"])
        x += colonnes[3][1] * MM_PDF
        c.setFont(PDF_FONT, 7.4)
        c.setFillColor(PDF_TEXTE)
        c.drawString(x, y - hauteur_ligne + 2.2 * MM_PDF, (r["headline"] or "—")[:92])
        y -= hauteur_ligne
    _pdf_pied_page(c, largeur, numero_page[0], horodatage_pied)
    c.showPage()
    numero_page[0] += 1


def _pdf_score(instantane):
    score = 100 - 15 * instantane["totaux"].get("CRITIQUE", 0) \
        - 8 * instantane["totaux"].get("ÉLEVÉ", 0) \
        - 3 * instantane["totaux"].get("MOYEN", 0)
    return max(0, min(100, score))


def _pdf_page_carte(c, largeur, hauteur, instantane, numero_page, horodatage_pied):
    """Carte réseau en bulles, comme dans l'application."""
    y = _pdf_entete_page(c, largeur, hauteur, "02 · Carte du réseau")
    hotes = instantane["hotes"]
    cx, cy = largeur / 2, y - 95 * MM_PDF
    if not hotes:
        c.setFillColor(PDF_TEXTE_DOUX)
        c.setFont(PDF_FONT, 10)
        c.drawCentredString(cx, cy, "Aucun appareil détecté.")
    else:
        passerelle = next((h for h in hotes if h["ip"].endswith(".1")), hotes[0])
        autres = [h for h in hotes if h is not passerelle]
        positions = {}
        for i, h in enumerate(autres):
            angle = 2 * 3.14159 * i / max(1, len(autres)) - 1.5708
            anneau = 0.58 if i % 2 == 0 else 0.95
            positions[h["ip"]] = (cx + 78 * MM_PDF * anneau * __import__("math").cos(angle),
                                  cy + 72 * MM_PDF * anneau * __import__("math").sin(angle))
        for x, yy in positions.values():
            c.setStrokeColor(_melange_hex(PDF_FOND, ACCENT, 0.45))
            c.setLineWidth(0.8)
            c.line(cx, cy, x, yy)
        for h in autres:
            x, yy = positions[h["ip"]]
            coul = RISK_COLORS["ÉLEVÉ"] if h["ouverts"] >= 5 else \
                RISK_COLORS["MOYEN"] if h["ouverts"] >= 2 else RISK_COLORS["FAIBLE"]
            c.setFillColor(coul)
            c.circle(x, yy, 7.5 * MM_PDF, fill=1, stroke=0)
            c.setFillColor("#ffffff")
            c.circle(x - 2.4 * MM_PDF, yy + 2.6 * MM_PDF, 2 * MM_PDF, fill=1, stroke=0)
            c.setFillColor(PDF_TEXTE)
            c.setFont(f"{PDF_FONT}-Bold", 7)
            c.drawCentredString(x, yy - 11.5 * MM_PDF, (h["label"] or h["ip"])[:20])
            c.setFillColor(PDF_TEXTE_DOUX)
            c.setFont(PDF_FONT, 6.5)
            c.drawCentredString(x, yy - 15 * MM_PDF,
                                f"{h['ip']} · {h['ouverts']} port(s)")
        c.setFillColor(ACCENT)
        c.circle(cx, cy, 11 * MM_PDF, fill=1, stroke=0)
        c.setFillColor("#ffffff")
        c.circle(cx - 3.5 * MM_PDF, cy + 4 * MM_PDF, 3 * MM_PDF, fill=1, stroke=0)
        c.setFillColor(PDF_TEXTE)
        c.setFont(f"{PDF_FONT}-Bold", 8)
        c.drawCentredString(cx, cy - 16 * MM_PDF,
                            (passerelle["label"] or "Passerelle")[:24])
        c.setFillColor(PDF_TEXTE_DOUX)
        c.setFont(PDF_FONT, 7)
        c.drawCentredString(cx, cy - 20 * MM_PDF, passerelle["ip"])
    _pdf_pied_page(c, largeur, numero_page[0], horodatage_pied)
    c.showPage()
    numero_page[0] += 1


def _pdf_page_recommandations(c, largeur, hauteur, instantane, numero_page,
                              horodatage_pied):
    y = _pdf_entete_page(c, largeur, hauteur, "06 · Recommandations")
    marge = 12 * MM_PDF
    largeur_dispo = largeur - 2 * marge
    score = _pdf_score(instantane)
    # Anneau de score
    cx, cy, r = marge + 22 * MM_PDF, y - 24 * MM_PDF, 17 * MM_PDF
    c.setStrokeColor(BORDER)
    c.setLineWidth(4.5 * MM_PDF)
    c.circle(cx, cy, r, fill=0, stroke=1)
    coul = RISK_COLORS["FAIBLE"] if score >= 80 else \
        RISK_COLORS["MOYEN"] if score >= 50 else RISK_COLORS["CRITIQUE"]
    if score > 0:
        c.setStrokeColor(coul)
        p = c.beginPath()
        p.arc(cx - r, cy - r, cx + r, cy + r, startAng=90,
              extent=-360 * score / 100)
        c.drawPath(p, fill=0, stroke=1)
    c.setFillColor(PDF_TEXTE)
    c.setFont(f"{PDF_FONT}-Bold", 20)
    c.drawCentredString(cx, cy - 3 * MM_PDF, str(score))
    c.setFillColor(PDF_TEXTE_DOUX)
    c.setFont(PDF_FONT, 8)
    c.drawCentredString(cx, cy - 8 * MM_PDF, "/ 100")
    c.setFillColor(PDF_TEXTE)
    c.setFont(f"{PDF_FONT}-Bold", 12)
    verdict = ("Beau réseau, rien d'inquiétant." if score >= 80 else
               "Quelques points à corriger." if score >= 50 else
               "Plusieurs risques sérieux à traiter.")
    c.drawString(marge + 48 * MM_PDF, cy + 6 * MM_PDF, verdict)
    c.setFillColor(PDF_TEXTE_DOUX)
    c.setFont(PDF_FONT, 9)
    c.drawString(marge + 48 * MM_PDF, cy - 2 * MM_PDF,
                 "Score de sécurité calculé depuis les constats de cette analyse.")
    y -= 56 * MM_PDF
    c.setFillColor(PDF_TEXTE)
    c.setFont(f"{PDF_FONT}-Bold", 10.5)
    c.drawString(marge, y, "À faire en priorité")
    y -= 8 * MM_PDF
    conseils = []
    for v in instantane["vulns"][:8]:
        conseils.append(f"[{v['risk']}] {v['ip']}:{v['port']} — {v['headline']}")
    if not conseils:
        conseils = ["Rien d'urgent : garde tes équipements à jour et "
                    "relance une analyse de temps en temps."]
    conseils += ["Change les mots de passe par défaut (box, caméras, NAS).",
                 "Désactive les services que tu n'utilises pas (Telnet, FTP…).",
                 "Mets à jour le firmware de ta box et de tes appareils."]
    for texte in conseils:
        for ligne in _pdf_decoupe_texte(c, "•  " + texte, largeur_dispo, PDF_FONT, 9):
            if y < 22 * MM_PDF:
                _pdf_pied_page(c, largeur, numero_page[0], horodatage_pied)
                c.showPage()
                numero_page[0] += 1
                y = _pdf_entete_page(c, largeur, hauteur, "06 · Recommandations (suite)")
            c.setFillColor(PDF_TEXTE)
            c.setFont(PDF_FONT, 9)
            c.drawString(marge, y, ligne)
            y -= 5.2 * MM_PDF
        y -= 1.5 * MM_PDF
    _pdf_pied_page(c, largeur, numero_page[0], horodatage_pied)
    c.showPage()
    numero_page[0] += 1


def construire_rapport_pdf(chemin, instantane):
    """Construit le rapport PDF complet sur disque à partir d'un instantané de
    données déjà figées (voir App._construire_instantane_pdf) : aucune lecture
    de widget Tk ici, pour pouvoir tourner en toute sécurité dans un thread à
    part et ne jamais geler l'interface pendant la génération."""
    _pdf_appliquer_theme()
    c = _pdfcanvas.Canvas(chemin, pagesize=A4)
    c.setTitle("ColaNet — Rapport d'audit réseau")
    c.setAuthor("ColaNet")
    largeur, hauteur = A4
    horodatage_pied = time.strftime("%d/%m/%Y %H:%M")
    numero_page = [1]

    _pdf_page_garde(c, largeur, hauteur, instantane)
    numero_page[0] += 1
    _pdf_page_sommaire(c, largeur, hauteur, instantane, numero_page, horodatage_pied)
    _pdf_page_resume(c, largeur, hauteur, instantane, numero_page[0], horodatage_pied)
    numero_page[0] += 1
    _pdf_page_carte(c, largeur, hauteur, instantane, numero_page, horodatage_pied)
    _pdf_page_appareils(c, largeur, hauteur, instantane, numero_page, horodatage_pied)
    _pdf_page_resultats(c, largeur, hauteur, instantane["resultats"],
                        "04 · Ports et services détectés", numero_page,
                        horodatage_pied, "Aucun service détecté.")
    _pdf_page_resultats(c, largeur, hauteur, instantane["vulns"],
                        "05 · Vulnérabilités (risque moyen et plus)", numero_page,
                        horodatage_pied, "Aucune vulnérabilité de niveau moyen ou "
                        "supérieur détectée. Beau travail.")
    _pdf_page_recommandations(c, largeur, hauteur, instantane, numero_page,
                              horodatage_pied)
    c.save()


# ── DES (pour l'authentification VNC) ────────────────────────────────────────
# Implémentation minimale en pur Python : un seul bloc de 8 octets, juste ce
# qu'il faut pour répondre au défi d'authentification VNC. Aucune dépendance.

_DES_IP = (58, 50, 42, 34, 26, 18, 10, 2, 60, 52, 44, 36, 28, 20, 12, 4,
           62, 54, 46, 38, 30, 22, 14, 6, 64, 56, 48, 40, 32, 24, 16, 8,
           57, 49, 41, 33, 25, 17, 9, 1, 59, 51, 43, 35, 27, 19, 11, 3,
           61, 53, 45, 37, 29, 21, 13, 5, 63, 55, 47, 39, 31, 23, 15, 7)
_DES_FP = (40, 8, 48, 16, 56, 24, 64, 32, 39, 7, 47, 15, 55, 23, 63, 31,
           38, 6, 46, 14, 54, 22, 62, 30, 37, 5, 45, 13, 53, 21, 61, 29,
           36, 4, 44, 12, 52, 20, 60, 28, 35, 3, 43, 11, 51, 19, 59, 27,
           34, 2, 42, 10, 50, 18, 58, 26, 33, 1, 41, 9, 49, 17, 57, 25)
_DES_E = (32, 1, 2, 3, 4, 5, 4, 5, 6, 7, 8, 9, 8, 9, 10, 11, 12, 13,
          12, 13, 14, 15, 16, 17, 16, 17, 18, 19, 20, 21, 20, 21, 22, 23,
          24, 25, 24, 25, 26, 27, 28, 29, 28, 29, 30, 31, 32, 1)
_DES_P = (16, 7, 20, 21, 29, 12, 28, 17, 1, 15, 23, 26, 5, 18, 31, 10,
          2, 8, 24, 14, 32, 27, 3, 9, 19, 13, 30, 6, 22, 11, 4, 25)
_DES_PC1 = (57, 49, 41, 33, 25, 17, 9, 1, 58, 50, 42, 34, 26, 18, 10, 2,
            59, 51, 43, 35, 27, 19, 11, 3, 60, 52, 44, 36, 63, 55, 47, 39,
            31, 23, 15, 7, 62, 54, 46, 38, 30, 22, 14, 6, 61, 53, 45, 37,
            29, 21, 13, 5, 28, 20, 12, 4)
_DES_PC2 = (14, 17, 11, 24, 1, 5, 3, 28, 15, 6, 21, 10, 23, 19, 12, 4,
            26, 8, 16, 7, 27, 20, 13, 2, 41, 52, 31, 37, 47, 55, 30, 40,
            51, 45, 33, 48, 44, 49, 39, 56, 34, 53, 46, 42, 50, 36, 29, 32)
_DES_DECALAGES = (1, 1, 2, 2, 2, 2, 2, 2, 1, 2, 2, 2, 2, 2, 2, 1)
_DES_S = (
    (14, 4, 13, 1, 2, 15, 11, 8, 3, 10, 6, 12, 5, 9, 0, 7,
     0, 15, 7, 4, 14, 2, 13, 1, 10, 6, 12, 11, 9, 5, 3, 8,
     4, 1, 14, 8, 13, 6, 2, 11, 15, 12, 9, 7, 3, 10, 5, 0,
     15, 12, 8, 2, 4, 9, 1, 7, 5, 11, 3, 14, 10, 0, 6, 13),
    (15, 1, 8, 14, 6, 11, 3, 4, 9, 7, 2, 13, 12, 0, 5, 10,
     3, 13, 4, 7, 15, 2, 8, 14, 12, 0, 1, 10, 6, 9, 11, 5,
     0, 14, 7, 11, 10, 4, 13, 1, 5, 8, 12, 6, 9, 3, 2, 15,
     13, 8, 10, 1, 3, 15, 4, 2, 11, 6, 7, 12, 0, 5, 14, 9),
    (10, 0, 9, 14, 6, 3, 15, 5, 1, 13, 12, 7, 11, 4, 2, 8,
     13, 7, 0, 9, 3, 4, 6, 10, 2, 8, 5, 14, 12, 11, 15, 1,
     13, 6, 4, 9, 8, 15, 3, 0, 11, 1, 2, 12, 5, 10, 14, 7,
     1, 10, 13, 0, 6, 9, 8, 7, 4, 15, 14, 3, 11, 5, 2, 12),
    (7, 13, 14, 3, 0, 6, 9, 10, 1, 2, 8, 5, 11, 12, 4, 15,
     13, 8, 11, 5, 6, 15, 0, 3, 4, 7, 2, 12, 1, 10, 14, 9,
     10, 6, 9, 0, 12, 11, 7, 13, 15, 1, 3, 14, 5, 2, 8, 4,
     3, 15, 0, 6, 10, 1, 13, 8, 9, 4, 5, 11, 12, 7, 2, 14),
    (2, 12, 4, 1, 7, 10, 11, 6, 8, 5, 3, 15, 13, 0, 14, 9,
     14, 11, 2, 12, 4, 7, 13, 1, 5, 0, 15, 10, 3, 9, 8, 6,
     4, 2, 1, 11, 10, 13, 7, 8, 15, 9, 12, 5, 6, 3, 0, 14,
     11, 8, 12, 7, 1, 14, 2, 13, 6, 15, 0, 9, 10, 4, 5, 3),
    (12, 1, 10, 15, 9, 2, 6, 8, 0, 13, 3, 4, 14, 7, 5, 11,
     10, 15, 4, 2, 7, 12, 9, 5, 6, 1, 13, 14, 0, 11, 3, 8,
     9, 14, 15, 5, 2, 8, 12, 3, 7, 0, 4, 10, 1, 13, 11, 6,
     4, 3, 2, 12, 9, 5, 15, 10, 11, 14, 1, 7, 6, 0, 8, 13),
    (4, 11, 2, 14, 15, 0, 8, 13, 3, 12, 9, 7, 5, 10, 6, 1,
     13, 0, 11, 7, 4, 9, 1, 10, 14, 3, 5, 12, 2, 15, 8, 6,
     1, 4, 11, 13, 12, 3, 7, 14, 10, 15, 6, 8, 0, 5, 9, 2,
     6, 11, 13, 8, 1, 4, 10, 7, 9, 5, 0, 15, 14, 2, 3, 12),
    (13, 2, 8, 4, 6, 15, 11, 1, 10, 9, 3, 14, 5, 0, 12, 7,
     1, 15, 13, 8, 10, 3, 7, 4, 12, 5, 6, 11, 0, 14, 9, 2,
     7, 11, 4, 1, 9, 12, 14, 2, 0, 6, 10, 13, 15, 3, 5, 8,
     2, 1, 14, 7, 4, 10, 8, 13, 15, 12, 9, 0, 3, 5, 6, 11),
)


def _des_permuter(valeur, table, bits_entree):
    sortie = 0
    for position in table:
        sortie = (sortie << 1) | ((valeur >> (bits_entree - position)) & 1)
    return sortie


def _des_chiffrer_bloc(cle, bloc):
    """Chiffre un bloc de 8 octets en DES avec une clé de 8 octets."""
    cle56 = _des_permuter(int.from_bytes(cle, "big"), _DES_PC1, 64)
    c, d = cle56 >> 28, cle56 & 0x0FFFFFFF
    sous_cles = []
    for decalage in _DES_DECALAGES:
        c = ((c << decalage) | (c >> (28 - decalage))) & 0x0FFFFFFF
        d = ((d << decalage) | (d >> (28 - decalage))) & 0x0FFFFFFF
        sous_cles.append(_des_permuter((c << 28) | d, _DES_PC2, 56))
    valeur = _des_permuter(int.from_bytes(bloc, "big"), _DES_IP, 64)
    gauche, droite = valeur >> 32, valeur & 0xFFFFFFFF
    for sous_cle in sous_cles:
        melange = _des_permuter(droite, _DES_E, 32) ^ sous_cle
        sortie_s = 0
        for i in range(8):
            six = (melange >> (42 - 6 * i)) & 0x3F
            ligne = ((six >> 4) & 2) | (six & 1)
            colonne = (six >> 1) & 0xF
            sortie_s = (sortie_s << 4) | _DES_S[i][ligne * 16 + colonne]
        gauche, droite = droite, gauche ^ _des_permuter(sortie_s, _DES_P, 32)
    resultat = _des_permuter((droite << 32) | gauche, _DES_FP, 64)
    return resultat.to_bytes(8, "big")


def _vnc_reponse_auth(mot_de_passe, defi):
    """Réponse au défi d'authentification VNC (16 octets).

    Particularité historique du protocole : les bits de chaque octet du mot
    de passe sont inversés avant de servir de clé DES.
    """
    brut = (mot_de_passe or "").encode("latin-1", "ignore")[:8].ljust(8, b"\x00")
    cle = bytes(int(f"{octet:08b}"[::-1], 2) for octet in brut)
    return (_des_chiffrer_bloc(cle, defi[:8])
            + _des_chiffrer_bloc(cle, defi[8:16]))


class App(ctk.CTk):
    # Les threads de fond (IP publique, scans, mises à jour…) renvoient leurs
    # résultats à l'interface via after(0, ...). Si ColaNet se ferme ou
    # redémarre (changement de thème) avant leur réponse, Tk lève
    # « RuntimeError: main thread is not in main loop » dans la console.
    # On avale cette erreur précise : l'application s'en va, le résultat
    # n'a plus personne à qui être affiché.
    def after(self, ms, func=None, *args):
        try:
            return super().after(ms, func, *args)
        except (RuntimeError, tk.TclError):
            return None

    def after_idle(self, func, *args):
        try:
            return super().after_idle(func, *args)
        except (RuntimeError, tk.TclError):
            return None

    def __init__(self):
        charge_cache_oui()
        super().__init__()
        self.title(f"ColaNet · inventaire réseau · v{VERSION}")
        # Affichage « de près » : on ouvre grand, centré, presque plein écran,
        # au lieu d'une fenêtre de taille fixe posée au hasard par le système
        # (loin / petite sur un grand écran, débordante sur un petit).
        ecran_l = max(800, self.winfo_screenwidth())
        ecran_h = max(600, self.winfo_screenheight())
        largeur = min(1760, max(980, int(ecran_l * 0.98)))
        hauteur = min(1080, max(680, int(ecran_h * 0.96)))
        largeur = min(largeur, ecran_l)
        hauteur = min(hauteur, ecran_h)
        pos_x = max(0, (ecran_l - largeur) // 2)
        pos_y = max(0, (ecran_h - hauteur) // 2)
        self.geometry(f"{largeur}x{hauteur}+{pos_x}+{pos_y}")
        # Taille mini adaptée à l'écran : l'ancienne (1280x820) dépassait les
        # écrans 1366x768 et repoussait la fenêtre hors champ.
        self.minsize(min(1180, max(900, ecran_l - 24)),
                     min(760, max(620, ecran_h - 48)))
        # Léger zoom des widgets CustomTkinter : boutons, menus et cartes
        # plus grands et plus lisibles, sans casser la mise en page défilante.
        ctk.set_widget_scaling(1.08)
        ctk.set_window_scaling(1.0)
        ctk.set_appearance_mode(
            "light" if _PREFS_POLICE.get("theme") == "clair" else "dark")
        ctk.set_default_color_theme("dark-blue")
        self.configure(fg_color=BG)
        # Maximisée dès l'ouverture (la géométrie ci-dessus reste la taille
        # de restauration, centrée, quand on « dé-maximise »).
        self.update_idletasks()
        try:
            if sys.platform == "win32":
                self.state("zoomed")
            elif sys.platform.startswith("linux"):
                self.attributes("-zoomed", True)
        except Exception:
            pass  # la géométrie centrée quasi plein écran suffit
        self.lift()
        self._charge_logo()

        self.q = queue.Queue()
        self.stop_evt = threading.Event()
        self.scanning = False
        self.results = []
        self.alive = set()
        self.vivants = set()
        self.states = {}
        self.scanned_ports = []
        self.res_map = {}
        self.hosts_info = {}
        self.sort_state = {}
        self.t0 = 0.0
        self._dirty = False
        self._last_refresh = 0.0
        self._ports_sig = None
        self._detail_id = None
        self._cibles = ""
        self.ip_pub = ""
        self.ip_pub_src = ""
        self.facade = {}
        self.facade_state = ("", 0, "", [])

        self.historique = charger_historique()
        self.presence = _charger_json_local(PRESENCE_PATH, {})
        self.vnc_favoris = _charger_json_local(VNC_FAVORIS_PATH, [])
        self.surveillance_stop = threading.Event()
        self._neon_niveau = 0.0
        self._plan_phase = 0.0
        self.auto_scan_actif = False
        self.auto_scan_id = None
        self.auto_scan_prochain = 0.0

        self.capture_actif = False
        self.capture_sock = None
        self.capture_avec_ethernet = True
        self.capture_stop = threading.Event()
        # Bureau VNC : connexion RFB, framebuffer local, file d'événements.
        self.vnc_sock = None
        self.vnc_thread = None
        self.vnc_stop = threading.Event()
        self.vnc_q = queue.Queue()
        self.vnc_verrou_envoi = threading.Lock()
        self.vnc_connecte = False
        self.vnc_fb = bytearray()
        self.vnc_largeur = 0
        self.vnc_hauteur = 0
        self.vnc_image = None
        self.vnc_echelle = 1.0
        self.vnc_decalage = (0, 0)
        self.vnc_boutons = 0
        self.vnc_plein = False
        self.vnc_fenetre_plein = None
        self.vnc_canvas_plein = None
        self.vnc_ecran_message = ""
        self.capture_q = queue.Queue()
        self.capture_paquets = {}
        self.capture_no = 0
        self.capture_t0 = 0.0
        self.capture_tronques = 0

        self._style()
        self._page_current = None
        self._page_transition_id = None
        self._page_transition_target = None
        # Liquid Glass : animations en cours (par widget), dernières couleurs
        # connues (point de départ des fondus), phase des halos d'ambiance.
        self._glass_anim_ids = {}
        self._glass_couleurs = {}
        self._ambiance_phase = 0.0
        self._ambiance_id = None
        self._entree_ids = []
        self._build()
        self.protocol("WM_DELETE_WINDOW", self._close)
        self.after(80, self._poll)
        self.after(150, self._capture_poll)
        threading.Thread(target=self._resout_ip_pub, daemon=True).start()
        self._neon_boucle()
        self.after(400, self._plan_animation)
        for i, cle in enumerate(("analyse", "appareils", "vulns", "securite",
                                 "plan", "wifi", "terminal", "vnc", "capture"),
                                start=1):
            self.bind_all(f"<Control-Key-{i}>",
                          lambda e, k=cle: self._nav(k))
        self.bind_all("<Control-r>", lambda e: self.start()
                      if hasattr(self, "_lancer_analyse") else None)
        self.after(5000, self._analyse_programmee_boucle)

    # ── logo ──────────────────────────────────────────────────────────────────
    def _charge_logo(self):
        """Charge le logo (même image que la page de garde des rapports PDF)
        pour l'icône de fenêtre et l'en-tête. tk.PhotoImage lit le PNG nativement
        depuis Tk 8.6 — pas besoin de Pillow pour ça, donc rien à installer en
        plus juste pour afficher le logo dans l'appli."""
        self._logo_icone = None
        self._logo_entete = None
        try:
            brut = base64.b64decode(LOGO_PNG_B64)
            img = tk.PhotoImage(data=brut)  # source : 480x480
            self._logo_icone = img.subsample(4, 4)   # ~120x120, pour la barre des tâches
            self._logo_entete = img.subsample(11, 11)  # ~44x44, pour l'en-tête
            self.iconphoto(True, self._logo_icone)
        except Exception:
            pass
        # Windows : l'icône .ico embarquée dans l'exe donne aussi la bonne
        # icône dans la barre des tâches et Alt+Tab.
        try:
            base = getattr(sys, "_MEIPASS", os.path.dirname(os.path.abspath(__file__)))
            ico = os.path.join(base, "colanet.ico")
            if os.path.exists(ico):
                self.iconbitmap(ico)
        except Exception:
            pass

    def _centrer_fenetre(self, fen, largeur, hauteur):
        """Ouvre une fenêtre secondaire centrée sur ColaNet, au premier plan.

        Avant, chaque fenêtre secondaire n'avait qu'une taille : le système la
        posait où il voulait (souvent un coin, loin de l'œil). Ici elle arrive
        juste devant, centrée, et bornée à la taille de l'écran.
        """
        try:
            ecran_l = max(640, self.winfo_screenwidth())
            ecran_h = max(480, self.winfo_screenheight())
            largeur = min(int(largeur), ecran_l - 32)
            hauteur = min(int(hauteur), ecran_h - 64)
            if self.winfo_width() > 1:
                pos_x = self.winfo_rootx() + (self.winfo_width() - largeur) // 2
                pos_y = self.winfo_rooty() + (self.winfo_height() - hauteur) // 2
            else:
                pos_x = (ecran_l - largeur) // 2
                pos_y = (ecran_h - hauteur) // 2
            pos_x = min(max(0, pos_x), max(0, ecran_l - largeur))
            pos_y = min(max(0, pos_y), max(0, ecran_h - hauteur))
            fen.geometry(f"{largeur}x{hauteur}+{pos_x}+{pos_y}")
            fen.lift()
            fen.after(30, fen.lift)
        except Exception:
            fen.geometry(f"{largeur}x{hauteur}")

    # ── style ─────────────────────────────────────────────────────────────────
    def _style(self):
        """Style ttk conservé pour Treeview, Text/Scrollbar et widgets spécialisés.

        Les conteneurs et la navigation principaux utilisent CustomTkinter ; les
        widgets Tk/ttk spécialisés restent en place afin de préserver les API
        et les callbacks du moteur historique.
        """
        st = ttk.Style(self)
        st.theme_use("clam")
        st.configure(".", background=BG, foreground=FG, fieldbackground=PANEL2,
                     font=(FONT, 12), bordercolor=BORDER, lightcolor=BORDER,
                     darkcolor=BORDER, troughcolor=PANEL)
        st.configure("TFrame", background=BG)
        st.configure("TLabel", background=BG, foreground=FG)
        st.configure("Muted.TLabel", foreground=MUTED, font=(FONT, 11))
        st.configure("TEntry", fieldbackground=PANEL2, foreground=FG, insertcolor=ACCENT,
                     padding=10, borderwidth=0)
        st.configure("TCombobox", fieldbackground=PANEL2, background=PANEL2, foreground=FG,
                     arrowcolor=FG, padding=9, borderwidth=0)
        st.map("TCombobox", fieldbackground=[("readonly", PANEL2)], foreground=[("readonly", FG)])
        st.configure("TSpinbox", fieldbackground=PANEL2, foreground=FG, arrowcolor=FG,
                     padding=9, borderwidth=0)
        st.configure("TCheckbutton", background=PANEL, foreground=FG, font=(FONT, 11))
        st.map("TCheckbutton", background=[("active", PANEL)])
        st.configure("TRadiobutton", background=PANEL, foreground=FG, font=(FONT, 11))
        st.map("TRadiobutton", background=[("active", PANEL)])
        st.configure("TButton", background=PANEL3, foreground=FG, padding=(14, 9),
                     borderwidth=0, focusthickness=0, font=(FONT, 11))
        st.map("TButton", background=[("active", BORDER), ("disabled", PANEL)],
               foreground=[("disabled", MUTED)])
        accent_texte = texte_sur_couleur(ACCENT)
        accent_survol = _melange_hex(ACCENT, "#ffffff", 0.18)
        st.configure("Accent.TButton", background=ACCENT, foreground=accent_texte,
                     font=(FONT, 12, "bold"), padding=(22, 11))
        st.map("Accent.TButton", background=[("active", accent_survol),
                                             ("disabled", PANEL2)],
               foreground=[("active", texte_sur_couleur(accent_survol)),
                           ("disabled", MUTED)])
        st.configure("Ghost.TButton", background=PANEL2, foreground=MUTED)
        st.configure("Petit.TButton", background=PANEL2, foreground=FG,
                     padding=(11, 7), borderwidth=0, focusthickness=0,
                     font=(FONT, 10, "bold"))
        st.map("Petit.TButton", background=[("active", PANEL3)],
               foreground=[("active", FG)])
        st.configure("PetitAccent.TButton", background=ACCENT,
                     foreground=texte_sur_couleur(ACCENT),
                     padding=(11, 7), borderwidth=0, focusthickness=0,
                     font=(FONT, 10, "bold"))
        st.map("PetitAccent.TButton",
               background=[("active", _melange_hex(ACCENT, "#ffffff", 0.18))],
               foreground=[("active", texte_sur_couleur(
                   _melange_hex(ACCENT, "#ffffff", 0.18)))])
        st.map("Ghost.TButton", background=[("active", PANEL3)], foreground=[("active", FG)])
        st.configure("Danger.TButton", background="#71304f", foreground="#ffe1ed")
        st.map("Danger.TButton", background=[("active", "#9b3d68"), ("disabled", PANEL)],
               foreground=[("disabled", MUTED)])
        st.configure("Nav.TButton", background=PANEL, foreground=MUTED,
                     font=(FONT, 11), padding=(15, 10), anchor="w", borderwidth=0)
        st.map("Nav.TButton", background=[("active", PANEL2)], foreground=[("active", FG)])
        st.configure("NavOn.TButton", background=ACCENT_DIM, foreground=FG,
                     font=(FONT, 11, "bold"), padding=(15, 10), anchor="w", borderwidth=0)
        st.map("NavOn.TButton", background=[("active", ACCENT_DIM)])
        st.configure("Horizontal.TProgressbar", background=ACCENT, troughcolor=PANEL2,
                     borderwidth=0, thickness=7)
        st.configure("Treeview", background=PANEL, fieldbackground=PANEL, foreground=FG,
                     rowheight=42, borderwidth=0, font=(FONT, 12))
        st.configure("Treeview.Heading", background=PANEL2, foreground=MUTED,
                     relief="flat", font=(FONT, 10, "bold"), padding=(6, 12))
        st.map("Treeview.Heading", background=[("active", PANEL3)])
        # Tableaux denses (Appareils) : police un cran plus petite pour que
        # les adresses MAC et les en-têtes courts tiennent sans être coupés.
        st.configure("Compact.Treeview", background=PANEL, fieldbackground=PANEL,
                     foreground=FG, rowheight=40, borderwidth=0, font=(FONT, 11))
        st.configure("Compact.Treeview.Heading", background=PANEL2,
                     foreground=MUTED, relief="flat", font=(FONT, 9, "bold"),
                     padding=(6, 11))
        st.map("Compact.Treeview.Heading", background=[("active", PANEL3)])
        st.map("Compact.Treeview", background=[("selected", ACCENT_DIM)],
               foreground=[("selected", FG)])
        st.map("Treeview", background=[("selected", ACCENT_DIM)], foreground=[("selected", FG)])
        st.configure("TNotebook", background=PANEL, borderwidth=0, tabmargins=(8, 6, 8, 0))
        st.configure("TNotebook.Tab", background=PANEL, foreground=MUTED,
                     padding=(16, 10), borderwidth=0, font=(FONT, 11, "bold"))
        st.map("TNotebook.Tab", background=[("selected", PANEL2)], foreground=[("selected", ACCENT)])
        # Style dédié : l'animation de sélection des onglets ne modifie pas
        # les autres Notebook éventuellement créés par des composants tiers.
        st.configure("Liquid.TNotebook", background=PANEL, borderwidth=0,
                     tabmargins=(8, 6, 8, 0))
        st.configure("Liquid.TNotebook.Tab", background=PANEL, foreground=MUTED,
                     padding=(18, 11), borderwidth=0, font=(FONT, 11, "bold"))
        st.map("Liquid.TNotebook.Tab", background=[("selected", VERRE_ACTIF), ("active", VERRE_SURVOL)],
               foreground=[("selected", VERRE_ACTIF_TEXTE), ("active", FG)])
        for _sb in ("Vertical.TScrollbar", "Horizontal.TScrollbar"):
            st.configure(_sb, background=PANEL3, troughcolor=PANEL2,
                         arrowcolor=MUTED, borderwidth=0, arrowsize=14,
                         bordercolor=PANEL, lightcolor=PANEL3, darkcolor=PANEL3,
                         relief="flat")
            st.map(_sb, background=[("active", ACCENT_DIM), ("pressed", ACCENT)])
        self.option_add("*TCombobox*Listbox.background", PANEL2)
        self.option_add("*TCombobox*Listbox.foreground", FG)
        self.option_add("*TCombobox*Listbox.selectBackground", ACCENT_DIM)

    # ── Liquid Glass : moteur d'animation ────────────────────────────────────
    @staticmethod
    def _ease_out_cubic(t):
        return 1 - (1 - t) ** 3

    @staticmethod
    def _ease_out_back(t, depassement=1.35):
        """Ressort doux façon Apple : dépasse légèrement, puis se pose."""
        t -= 1
        return 1 + (depassement + 1) * t ** 3 + depassement * t ** 2

    def _anime_couleurs(self, widget, cibles, duree=240):
        """Fait fondre les couleurs d'un widget vers leurs cibles.

        cibles : {attribut: "#rrggbb"} (fg_color, border_color, text_color…).
        Le départ est la dernière couleur connue du widget, donc enchaîner
        survol → clic → sélection reste fluide, sans saut.
        """
        cle = id(widget)
        ancien = self._glass_anim_ids.pop(cle, None)
        if ancien is not None:
            try:
                self.after_cancel(ancien)
            except (tk.TclError, ValueError):
                pass
        connues = self._glass_couleurs.setdefault(cle, {})
        depart = {}
        for attr, cible in cibles.items():
            actuel = connues.get(attr, cible)
            if not (isinstance(actuel, str) and actuel.startswith("#")):
                actuel = VERRE_BARRE  # "transparent" et compagnie
            depart[attr] = actuel
        debut = time.monotonic()

        def tick():
            try:
                if not widget.winfo_exists():
                    return
            except tk.TclError:
                return
            t = min(1.0, (time.monotonic() - debut) * 1000 / max(1, duree))
            e = self._ease_out_cubic(t)
            try:
                widget.configure(**{
                    attr: self._blend_hex(depart[attr], cible, e)
                    for attr, cible in cibles.items()})
            except tk.TclError:
                return
            if t < 1.0:
                self._glass_anim_ids[cle] = self.after(16, tick)
            else:
                self._glass_anim_ids.pop(cle, None)
                connues.update(cibles)

        tick()

    def _anime_nombre(self, widget, attribut, cible, duree=180, depart=None):
        """Anime une propriété numérique (hauteur d'un bouton qui s'écrase…)."""
        cle = (id(widget), attribut)
        ancien = self._glass_anim_ids.pop(cle, None)
        if ancien is not None:
            try:
                self.after_cancel(ancien)
            except (tk.TclError, ValueError):
                pass
        if depart is None:
            try:
                depart = float(widget.cget(attribut))
            except Exception:
                depart = cible
        debut = time.monotonic()

        def tick():
            try:
                if not widget.winfo_exists():
                    return
            except tk.TclError:
                return
            t = min(1.0, (time.monotonic() - debut) * 1000 / max(1, duree))
            valeur = depart + (cible - depart) * self._ease_out_back(t, 1.1)
            try:
                widget.configure(**{attribut: max(1, round(valeur))})
            except tk.TclError:
                return
            if t < 1.0:
                self._glass_anim_ids[cle] = self.after(16, tick)
            else:
                self._glass_anim_ids.pop(cle, None)

        tick()

    def _bouton_presse(self, widget, hauteur_repos, enfonce):
        """Écrasement élastique au clic, comme les boutons Liquid Glass."""
        self._anime_nombre(widget, "height",
                           hauteur_repos - 4 if enfonce else hauteur_repos,
                           duree=150, depart=None)

    def _pointeur_dans(self, widget):
        try:
            x, y = widget.winfo_pointerxy()
            return (widget.winfo_rootx() <= x < widget.winfo_rootx() + widget.winfo_width()
                    and widget.winfo_rooty() <= y < widget.winfo_rooty() + widget.winfo_height())
        except tk.TclError:
            return False

    def _carte_survol(self, carte, entre):
        """La carte s'illumine en fondu quand le pointeur la survole."""
        if not entre and self._pointeur_dans(carte):
            return  # on est passé sur un enfant, pas vraiment sorti
        if entre:
            self._anime_couleurs(carte, {"fg_color": VERRE_CARTE_SURVOL,
                                         "border_color": VERRE_REFLET}, 220)
        else:
            self._anime_couleurs(carte, {"fg_color": PANEL,
                                         "border_color": BORDER}, 300)

    def _animation_entree(self):
        """Entrée en scène : la coquille monte en ressort, le menu cascade."""
        try:
            self.rail_scroll._parent_canvas.yview_moveto(0)
        except Exception:
            pass
        debut = time.monotonic()
        duree = 620

        def tick_coquille():
            t = min(1.0, (time.monotonic() - debut) * 1000 / duree)
            e = self._ease_out_back(t, 1.15)
            y = round(44 + (12 - 44) * e)
            try:
                tk.Widget.place_configure(self.shell, x=12, y=y, relwidth=1,
                                          relheight=1, width=-24, height=-24)
            except tk.TclError:
                return
            if t < 1.0:
                self._entree_ids.append(self.after(16, tick_coquille))

        tick_coquille()
        for i, bouton in enumerate(getattr(self, "_nav_tout_boutons", [])):
            try:
                bouton.pack_configure(padx=(38, 10))
            except tk.TclError:
                continue

            def glisse(btn=bouton, t0=time.monotonic() + i * 0.045):
                t = min(1.0, max(0.0, (time.monotonic() - t0) * 1000 / 420))
                e = self._ease_out_back(t, 1.25)
                try:
                    btn.pack_configure(padx=(round(38 + (10 - 38) * e), 10))
                except tk.TclError:
                    return
                if t < 1.0:
                    self._entree_ids.append(self.after(16, glisse))

            glisse()

    def _fenetre_visible(self):
        try:
            return self.state() != "iconic" and self.winfo_viewable()
        except tk.TclError:
            return False

    def _anime_ambiance(self):
        """Halos colorés qui dérivent lentement derrière le verre.
        Éco : redessinés ~6 fois/s au lieu de 16, et en pause quand la
        fenêtre est réduite (invisible = aucun travail)."""
        if not self._fenetre_visible():
            self._ambiance_id = self.after(600, self._anime_ambiance)
            return
        self._ambiance_phase += 0.03 + getattr(self, "_neon_niveau", 0.0) * 0.13
        try:
            self._dessine_orbes()
        except tk.TclError:
            self._ambiance_id = None
            return
        self._ambiance_id = self.after(160, self._anime_ambiance)

    def _dessine_orbes(self):
        """Reflets d'ambiance (violet, cyan, rose) simulant la lumière qui
        traverse le verre : anneaux concentriques fondus vers le fond."""
        canvas = getattr(self, "_bg_canvas", None)
        if canvas is None:
            return
        w = max(1, canvas.winfo_width())
        h = max(1, canvas.winfo_height())
        canvas.delete("orbe")
        phase = self._ambiance_phase
        clair = THEME_ACTIF == "clair"
        fond = VERRE_FOND
        if THEME_ACTIF in THEMES:
            couleurs = THEMES[THEME_ACTIF]["ORBES"]
        elif clair:
            couleurs = ("#c9b8ff", "#a8e6ff", "#ffc7dd", "#b8ccff")
        else:
            couleurs = ("#6d5cff", "#1e7fa8", "#8a3a6e", "#2b4a9e")
        orbes = [
            (0.06 + 0.03 * _sin(phase), 0.02 + 0.03 * _cos(phase * 0.8),
             0.34, couleurs[0]),
            (0.97 + 0.02 * _cos(phase * 0.7), 0.10 + 0.04 * _sin(phase * 0.9),
             0.30, couleurs[1]),
            (0.88 + 0.03 * _sin(phase * 0.6 + 2), 1.02 + 0.02 * _cos(phase),
             0.36, couleurs[2]),
            (0.10 + 0.02 * _cos(phase * 0.5 + 4), 1.04,
             0.30, couleurs[3]),
        ]
        base = max(w, h)
        neon = getattr(self, "_neon_niveau", 0.0)
        if neon > 0.02:
            couleurs = tuple(_melange_hex(c, "#ffffff", neon * 0.35)
                             for c in couleurs)
            orbes = [(rx, ry, rr * (1 + neon * 0.30), couleurs[i])
                     for i, (rx, ry, rr, _c) in enumerate(orbes)]
        for relx, rely, relr, couleur in orbes:
            cx, cy, r = relx * w, rely * h, relr * base
            anneaux = 16
            for i in range(anneaux, 0, -1):
                t = i / anneaux
                teinte = self._blend_hex(couleur, fond, 1 - (1 - t) ** 2 * 0.92)
                rr = r * t
                canvas.create_oval(cx - rr, cy - rr, cx + rr, cy + rr,
                                   fill=teinte, outline=teinte, tags="orbe")
        canvas.tag_lower("orbe")
        canvas.tag_lower("gradient")

    # ── construction ──────────────────────────────────────────────────────────
    def _build(self):
        """Interface ColaNet : tableau de bord premium, sidebar défilante et pages."""
        self._bg_canvas = tk.Canvas(self, highlightthickness=0, bd=0, bg=BG)
        self._bg_canvas.place(relx=0, rely=0, relwidth=1, relheight=1)
        self._bg_canvas.bind("<Configure>", self._draw_outer_gradient)

        # Coquille de verre flottante : presque pleine fenêtre (12 px de
        # marge, on reste « de près »), coins très arrondis et arête claire.
        # Les halos d'ambiance du fond se voient dans la marge et les coins,
        # comme la lumière derrière une plaque de verre.
        self.shell = ctk.CTkFrame(self, fg_color=VERRE_FOND, corner_radius=30,
                                  border_width=1, border_color=VERRE_BORD)
        tk.Widget.place(self.shell, x=12, y=12, relwidth=1, relheight=1,
                        width=-24, height=-24)

        # Header principal inspiré du panneau supérieur de la référence.
        top = ctk.CTkFrame(self.shell, fg_color=VERRE_ENTETE, corner_radius=26, height=88,
                           border_width=0)
        top.pack(fill="x", padx=14, pady=(14, 0))
        top.pack_propagate(False)
        logo_box = ctk.CTkFrame(top, fg_color=PANEL3, corner_radius=18, width=56, height=56,
                                border_width=1, border_color=VERRE_BORD)
        logo_box.pack(side="left", padx=(22, 14), pady=15)
        logo_box.pack_propagate(False)
        if self._logo_entete is not None:
            tk.Label(logo_box, image=self._logo_entete, bg=PANEL3, bd=0).pack(expand=True)
        title_box = ctk.CTkFrame(top, fg_color="transparent")
        title_box.pack(side="left", pady=12)
        ctk.CTkLabel(title_box, text="ColaNet", text_color=FG,
                     font=(FONT, 30, "bold")).pack(anchor="w")
        ctk.CTkLabel(title_box,
                     text=f"NETWORK INTELLIGENCE   ·   PORTS   ·   MAC   ·   CVE   ·   v{VERSION}",
                     text_color="#b3a9d9", font=(FONT, 10)).pack(anchor="w", pady=(3, 0))

        self.status = tk.StringVar(value="Prêt.")
        self.spinner_txt = tk.StringVar(value="")
        status_box = ctk.CTkFrame(top, fg_color="transparent")
        status_box.pack(side="right", padx=24)
        ctk.CTkLabel(status_box, textvariable=self.spinner_txt, text_color=ACCENT,
                     font=(FONT, 14, "bold"), width=22).pack(side="left")
        ctk.CTkLabel(status_box, textvariable=self.status, text_color="#cfc8ee",
                     font=(FONT, 11)).pack(side="left", padx=(5, 0))
        self._spinner_compte = 0
        self._spinner_id = None
        self._spinner_frames = ["⠋", "⠙", "⠹", "⠸", "⠼", "⠴", "⠦", "⠧", "⠇", "⠏"]

        self.bandeau_pub = ctk.CTkFrame(self.shell, fg_color=VERRE_BARRE, corner_radius=20, height=42,
                                        border_width=1, border_color=VERRE_BORD)
        self.bandeau_pub.pack(fill="x", padx=14, pady=(10, 0))
        self.bandeau_pub.pack_propagate(False)
        self.pub_txt = tk.StringVar(value="IP publique : résolution…")
        self.pub_label = ctk.CTkLabel(self.bandeau_pub, textvariable=self.pub_txt,
                                      text_color=MUTED, font=(MONO, 10),
                                      cursor="hand2")
        self.pub_label.pack(side="left", padx=24)
        self.pub_label.bind("<Button-1>", lambda e: self._clic_bandeau_pub())
        self.btn_facade = ctk.CTkButton(
            self.bandeau_pub, text="Contrôler la façade  ↗", command=self._facade_scan,
            state="disabled", width=196, height=32, corner_radius=20,
            fg_color=VERRE_ACTIF, hover_color=VERRE_SURVOL,
            text_color=VERRE_ACTIF_TEXTE,
            border_width=1, border_color=VERRE_BORD,
            font=(FONT, 10, "bold"))
        self.btn_facade.pack(side="right", padx=12, pady=4)
        self.btn_facade.bind("<ButtonPress-1>",
                             lambda e: self._bouton_presse(self.btn_facade, 32, True), add="+")
        self.btn_facade.bind("<ButtonRelease-1>",
                             lambda e: self._bouton_presse(self.btn_facade, 32, False), add="+")

        self.bandeau_alerte = tk.Frame(self.shell, bg=RISK_COLORS["ÉLEVÉ"])
        self.alerte_txt = tk.StringVar(value="")
        tk.Label(self.bandeau_alerte, textvariable=self.alerte_txt,
                 bg=RISK_COLORS["ÉLEVÉ"], fg="#2b1405", font=(FONT, 10, "bold"),
                 anchor="w", justify="left", wraplength=1000).pack(
                     side="left", padx=16, pady=7, fill="x", expand=True)
        ttk.Button(self.bandeau_alerte, text="OK", style="Ghost.TButton",
                   command=self._masquer_alerte).pack(side="right", padx=14, pady=4)

        corps = ctk.CTkFrame(self.shell, fg_color=VERRE_FOND, corner_radius=0)
        corps.pack(fill="both", expand=True, padx=14, pady=14)
        # Sidebar défilante : les entrées restent accessibles sur les petits écrans.
        # Le conteneur extérieur garde une largeur fixe ; seul son contenu défile.
        rail = ctk.CTkFrame(corps, width=288, fg_color=VERRE_BARRE, corner_radius=28,
                            border_width=1, border_color=VERRE_BORD)
        rail.pack(side="left", fill="y", padx=(0, 12))
        rail.pack_propagate(False)
        rail_scroll = ctk.CTkScrollableFrame(
            rail, width=268, corner_radius=24, fg_color=VERRE_BARRE,
            scrollbar_fg_color=VERRE_BARRE, scrollbar_button_color="#4a548c",
            scrollbar_button_hover_color=ACCENT,
            label_text=None
        )
        rail_scroll.pack(fill="both", expand=True, padx=6, pady=6)
        self.rail_scroll = rail_scroll
        # Tous les groupes et boutons de navigation sont placés dans cette zone.
        rail_content = rail_scroll
        self.nav_btns = {}
        self._nav_tout_boutons = []
        icones_nav = {
            "analyse": "▦", "appareils": "▣", "vulns": "△", "fiche": "▤",
            "facade": "◎", "plan": "⌘", "monde": "◉", "wifi": "◔",
            "terminal": "▱", "vnc": "▭", "reseau": "⌂", "json": "{}", "csv": "▥",
            "capture": "◈", "bluetooth": "ᛒ", "limiteur": "🚦", "securite": "🛡", "reglages": "⚙", "historique": "◷",
        }
        groupes = (
            ("WORKSPACE", (("analyse", "Dashboard"), ("appareils", "Appareils"),
             ("vulns", "Vulnérabilités"), ("securite", "Sécurité"),
             ("fiche", "Fiche appareil"),
             ("facade", "Façade"), ("plan", "Carte réseau"),
             ("monde", "Carte du monde"), ("wifi", "Wi-Fi à proximité"),
             ("historique", "Historique"))),
            ("TOOLS", (("terminal", "Terminal"), ("vnc", "Bureau VNC"),
             ("capture", "Capture"), ("bluetooth", "Bluetooth"),
             ("limiteur", "Limiteur (NetLimiter)"))),
            ("ACTIONS", (("reseau", "Mon réseau"),)),
            ("EXPORT", (("json", "Exporter JSON"), ("csv", "Exporter CSV"))),
            ("PREFERENCES", (("reglages", "Apparence"),)),
        )
        for groupe, items in groupes:
            ctk.CTkLabel(rail_content, text=groupe, text_color="#a79fd0",
                         font=(FONT, 10, "bold")).pack(anchor="w", padx=17, pady=(13, 5))
            for cle, libelle in items:
                if cle in ("analyse", "appareils", "vulns", "securite", "fiche", "facade",
                           "plan",
                           "monde", "wifi", "terminal", "vnc", "capture", "bluetooth", "limiteur",
                           "reglages",
                           "historique"):
                    commande = lambda k=cle: self._nav(k)
                elif cle == "reseau":
                    commande = self._fill_local
                else:
                    commande = lambda k=cle: self.export(k)
                b = ctk.CTkButton(
                    rail_content, text=f"{icones_nav.get(cle, '•')}    {libelle}", command=commande,
                    anchor="w", height=42, corner_radius=21, fg_color=VERRE_BARRE,
                    hover_color=VERRE_SURVOL, text_color=VERRE_TEXTE_NAV,
                    border_width=1, border_color=VERRE_BARRE,
                    font=(FONT, 12, "bold"))
                b.pack(fill="x", padx=10, pady=2)
                self._glass_couleurs[id(b)] = {
                    "fg_color": VERRE_BARRE, "border_color": VERRE_BARRE,
                    "text_color": VERRE_TEXTE_NAV}
                self._nav_tout_boutons.append(b)
                b.bind("<Enter>", lambda e, btn=b, key=cle: self._nav_hover(btn, key, True), add="+")
                b.bind("<Leave>", lambda e, btn=b, key=cle: self._nav_hover(btn, key, False), add="+")
                b.bind("<ButtonPress-1>", lambda e, btn=b: self._bouton_presse(btn, 42, True), add="+")
                b.bind("<ButtonRelease-1>", lambda e, btn=b: self._bouton_presse(btn, 42, False), add="+")
                if cle in ("analyse", "appareils", "vulns", "securite", "fiche", "facade",
                           "plan",
                           "monde", "wifi", "terminal", "vnc", "capture", "bluetooth", "limiteur",
                           "reglages",
                           "historique"):
                    self.nav_btns[cle] = b

        self.centre = ctk.CTkFrame(corps, fg_color=VERRE_FOND, corner_radius=0)
        self.centre.pack(side="left", fill="both", expand=True)
        page_head = ctk.CTkFrame(self.centre, fg_color="transparent", height=68)
        page_head.pack(fill="x", padx=20, pady=(10, 2))
        page_head.pack_propagate(False)
        self.page_heading = ctk.CTkLabel(page_head, text="Dashboard", text_color=FG,
                                         font=(FONT, 29, "bold"))
        self.page_heading.pack(side="left", anchor="center")
        self.page_subheading = ctk.CTkLabel(
            page_head, text="Vue d'ensemble de votre réseau", text_color="#a79fd0",
            font=(FONT, 11))
        self.page_subheading.pack(side="left", anchor="center", padx=(14, 0), pady=(8, 0))

        self.pages = tk.Frame(self.centre, bg=BG)
        self.pages.pack(fill="both", expand=True, padx=18, pady=(0, 12))

        def _page_scrollable():
            """Chaque onglet est un CTkScrollableFrame : on peut y construire le
            contenu exactement comme avant (self.page_xxx comme parent direct,
            grid_columnconfigure/grid_rowconfigure dessus...), mais il défile
            à la molette dès que le contenu dépasse la hauteur visible — utile
            en petite fenêtre, en zoom texte élevé, ou avec beaucoup de résultats.
            pack/place/place_forget/lift sont déjà redirigés par CustomTkinter
            vers le cadre extérieur réel : _nav()/_transition_page() n'ont donc
            besoin d'aucun changement."""
            return ctk.CTkScrollableFrame(
                self.pages, fg_color=VERRE_FOND, corner_radius=0, border_width=0,
                scrollbar_fg_color=VERRE_FOND, scrollbar_button_color="#4a548c",
                scrollbar_button_hover_color=ACCENT, label_text=None)

        self.page_analyse = _page_scrollable()
        self.page_appareils = _page_scrollable()
        self.page_vulns = _page_scrollable()
        self.page_fiche = _page_scrollable()
        self.page_facade = _page_scrollable()
        self.page_plan = _page_scrollable()
        self.page_monde = _page_scrollable()
        self.page_wifi = _page_scrollable()
        self.page_terminal = _page_scrollable()
        self.page_vnc = _page_scrollable()
        self.page_capture = _page_scrollable()
        self.page_bluetooth = _page_scrollable()
        self.page_limiteur = _page_scrollable()
        self.page_securite = _page_scrollable()
        self.page_reglages = _page_scrollable()
        self.page_historique = _page_scrollable()

        # Dashboard en grille : overview + formulaire, statistiques, puis résultats.
        self.page_analyse.grid_columnconfigure(0, weight=5, uniform="dash")
        self.page_analyse.grid_columnconfigure(1, weight=7, uniform="dash")
        self.page_analyse.grid_rowconfigure(2, weight=1)
        self.dash_overview = tk.Frame(self.page_analyse, bg=BG)
        self.dash_overview.grid(row=0, column=0, sticky="nsew", padx=(0, 9), pady=(0, 10))
        self.dash_scan = tk.Frame(self.page_analyse, bg=BG)
        self.dash_scan.grid(row=0, column=1, sticky="nsew", pady=(0, 10))
        self.dash_stats = tk.Frame(self.page_analyse, bg=BG)
        self.dash_stats.grid(row=1, column=0, columnspan=2, sticky="ew", pady=(0, 10))
        self.dash_results = tk.Frame(self.page_analyse, bg=BG)
        self.dash_results.grid(row=2, column=0, columnspan=2, sticky="nsew")

        self._build_config()
        self._build_stats()
        self._build_overview()
        self._build_analyse()
        self._build_appareils()
        self._build_vulns()
        self._build_fiche()
        self._build_facade()
        self._build_plan()
        self._build_monde()
        self._build_wifi()
        self._build_terminal()
        self._build_vnc()
        self._build_capture()
        self._build_bluetooth()
        self._build_limiteur()
        self._build_securite()
        self._build_reglages()
        self._build_historique()
        self._nav("analyse")

        self.progress = ttk.Progressbar(self.centre, mode="determinate", maximum=100)
        # Masquée au repos : une longue barre vide en bas faisait bizarre.
        self.pied_label = tk.Label(
            self.centre, bg=BG, fg="#9aa3c4", font=(FONT, 9),
            text="Analyse locale · identité MAC/OUI · CVE informatives · données conservées localement.")
        self.pied_label.pack(anchor="w", padx=22, pady=(2, 6))
        self.after(1500, self._verifier_maj_arriere_plan)
        # Liquid Glass : entrée en ressort + halos d'ambiance en dérive.
        self._animation_entree()
        self._anime_ambiance()
        self._ecran_demarrage()

    def _draw_outer_gradient(self, event=None):
        """Dégradé profond derrière la coquille de verre (+ halos d'ambiance)."""
        if not hasattr(self, "_bg_canvas"):
            return
        canvas = self._bg_canvas
        w = max(1, canvas.winfo_width())
        h = max(1, canvas.winfo_height())
        canvas.delete("gradient")
        if THEME_ACTIF in THEMES:
            top, bottom = THEMES[THEME_ACTIF]["GRADIENT"]
        elif THEME_ACTIF == "clair":
            top, bottom = (238, 241, 253), (214, 222, 246)
        else:
            top, bottom = (30, 34, 72), (13, 16, 38)
        bands = 56
        for i in range(bands):
            t = i / max(1, bands - 1)
            rgb = tuple(round(top[j] * (1 - t) + bottom[j] * t) for j in range(3))
            color = "#%02x%02x%02x" % rgb
            y0 = int(h * i / bands)
            y1 = int(h * (i + 1) / bands) + 1
            canvas.create_rectangle(0, y0, w, y1, fill=color, outline=color, tags="gradient")
        canvas.tag_lower("gradient")
        self._dessine_orbes()

    def _carte(self, parent):
        """Carte Liquid Glass : grand rayon, arête lumineuse, reflet
        spéculaire en haut et illumination en fondu au survol.

        CustomTkinter ne gère ni transparence ni flou par widget ; le verre
        est simulé par une teinte froide plus claire que le fond, une bordure
        claire (l'arête qui attrape la lumière) et une fine ligne de reflet.
        """
        carte = ctk.CTkFrame(parent, fg_color=PANEL, corner_radius=24,
                             border_width=1, border_color=BORDER)
        reflet = ctk.CTkFrame(carte, fg_color=VERRE_REFLET, corner_radius=2,
                              height=2)
        reflet.pack(fill="x", padx=24, pady=(2, 0))
        reflet.pack_propagate(False)
        self._glass_couleurs[id(carte)] = {"fg_color": PANEL,
                                           "border_color": BORDER}
        carte.bind("<Enter>", lambda e, c=carte: self._carte_survol(c, True), add="+")
        carte.bind("<Leave>", lambda e, c=carte: self._carte_survol(c, False), add="+")
        return carte

    def _build_config(self):
        cfg = self._carte(self.dash_scan)
        cfg.pack(fill="both", expand=True)
        head = tk.Frame(cfg, bg=PANEL)
        head.pack(fill="x", padx=19, pady=(15, 7))
        tk.Label(head, text="QUICK SCAN", bg=PANEL, fg=ACCENT,
                 font=(FONT, 9, "bold")).pack(anchor="w")
        tk.Label(head, text="Configurer une analyse réseau", bg=PANEL, fg=FG,
                 font=(FONT, 16, "bold")).pack(anchor="w", pady=(3, 0))

        form = tk.Frame(cfg, bg=PANEL)
        form.pack(fill="both", expand=True, padx=19, pady=(2, 14))
        tk.Label(form, text="CIBLE / CIDR", bg=PANEL, fg=MUTED,
                 font=(FONT, 9, "bold")).grid(row=0, column=0, sticky="w", columnspan=3)
        _nets = local_networks()
        self.target = tk.StringVar(value=str(_nets[0]) if _nets else "")
        target_entry = ttk.Entry(form, textvariable=self.target, font=(MONO, 10))
        target_entry.grid(row=1, column=0, columnspan=2, sticky="ew", pady=(5, 10), ipady=3)
        ttk.Button(form, text="⌖", style="Ghost.TButton", width=3,
                   command=self._fill_local).grid(row=1, column=2, padx=(7, 0), pady=(5, 10))

        tk.Label(form, text="PROFIL DE PORTS", bg=PANEL, fg=MUTED,
                 font=(FONT, 9, "bold")).grid(row=2, column=0, sticky="w")
        tk.Label(form, text="DÉLAI", bg=PANEL, fg=MUTED,
                 font=(FONT, 9, "bold")).grid(row=2, column=1, sticky="w", padx=(9, 0))
        tk.Label(form, text="THREADS", bg=PANEL, fg=MUTED,
                 font=(FONT, 9, "bold")).grid(row=2, column=2, sticky="w", padx=(9, 0))
        self.preset = tk.StringVar(value=list(PRESETS)[0])
        cb = ttk.Combobox(form, textvariable=self.preset, values=list(PRESETS),
                          state="readonly", width=21)
        cb.grid(row=3, column=0, sticky="ew", pady=(5, 9))
        cb.bind("<<ComboboxSelected>>", self._preset_changed)
        self.timeout = tk.StringVar(value="0.6")
        ttk.Spinbox(form, from_=0.1, to=5.0, increment=0.1,
                    textvariable=self.timeout, width=6).grid(row=3, column=1, sticky="ew", padx=(9, 0), pady=(5, 9))
        self.workers = tk.StringVar(value="150")
        ttk.Spinbox(form, from_=10, to=500, increment=10,
                    textvariable=self.workers, width=7).grid(row=3, column=2, sticky="ew", padx=(9, 0), pady=(5, 9))

        tk.Label(form, text="PORTS PERSONNALISÉS", bg=PANEL, fg=MUTED,
                 font=(FONT, 9, "bold")).grid(row=4, column=0, sticky="w", columnspan=3)
        self.custom_ports = tk.StringVar(value="22,80,443,8000-8100")
        self.custom_entry = ttk.Entry(form, textvariable=self.custom_ports, font=(MONO, 10))
        self.custom_entry.grid(row=5, column=0, columnspan=3, sticky="ew", pady=(5, 9), ipady=3)

        checks = tk.Frame(form, bg=PANEL)
        checks.grid(row=6, column=0, columnspan=3, sticky="w", pady=(0, 8))
        self.discover = tk.BooleanVar(value=True)
        self.enrich = tk.BooleanVar(value=True)
        self.auth = tk.BooleanVar(value=False)
        ttk.Checkbutton(checks, text="Découverte des hôtes", variable=self.discover).pack(anchor="w", pady=2)
        ttk.Checkbutton(checks, text="Identité MAC / OUI", variable=self.enrich).pack(anchor="w", pady=2)
        ttk.Checkbutton(checks, text="Autorisation confirmée", variable=self.auth).pack(anchor="w", pady=2)

        actions = tk.Frame(form, bg=PANEL)
        actions.grid(row=7, column=0, columnspan=3, sticky="ew", pady=(2, 0))
        self.btn_pdf = ttk.Button(actions, text="Exporter PDF", style="Ghost.TButton", command=self._exporter_pdf)
        self.btn_pdf.pack(side="left")
        self.btn_stop = ttk.Button(actions, text="Arrêter", style="Danger.TButton",
                                   command=self.stop, state="disabled")
        self.btn_stop.pack(side="right")
        self.btn_scan = ttk.Button(actions, text="Lancer l'analyse  →", style="Accent.TButton", command=self.start)
        self.btn_scan.pack(side="right", padx=(0, 8))

        self.auto_scan_var = tk.BooleanVar(value=False)
        self.auto_scan_heures = tk.StringVar(value="6")
        self.auto_scan_statut = tk.StringVar(value="")
        auto = tk.Frame(form, bg=PANEL)
        auto.grid(row=8, column=0, columnspan=3, sticky="ew", pady=(8, 0))
        ttk.Checkbutton(auto, text="Scan automatique", variable=self.auto_scan_var,
                        command=self._auto_scan_bascule).pack(side="left")
        ttk.Spinbox(auto, from_=1, to=72, increment=1, textvariable=self.auto_scan_heures,
                    width=4, command=self._auto_scan_reprogrammer).pack(side="left", padx=(7, 4))
        tk.Label(auto, text="heures", bg=PANEL, fg=MUTED, font=(FONT, 9)).pack(side="left")
        tk.Label(auto, textvariable=self.auto_scan_statut, bg=PANEL, fg=MUTED,
                 font=(FONT, 9)).pack(side="right")
        self.surveillance_var = tk.BooleanVar(value=False)
        self.surveillance_statut = tk.StringVar(value="")
        surv = tk.Frame(form, bg=PANEL)
        surv.grid(row=9, column=0, columnspan=3, sticky="ew", pady=(6, 0))
        ttk.Checkbutton(surv, text="🔔 Surveillance — alerte nouvel appareil",
                        variable=self.surveillance_var,
                        command=self._surveillance_bascule).pack(side="left")
        tk.Label(surv, textvariable=self.surveillance_statut, bg=PANEL,
                 fg=MUTED, font=(FONT, 8), wraplength=430,
                 justify="left").pack(side="left", padx=(8, 0))
        for col in range(3):
            form.columnconfigure(col, weight=1 if col == 0 else 0)

    def _build_stats(self):
        bande = tk.Frame(self.dash_stats, bg=BG)
        bande.pack(fill="x")
        self.stats = {}
        self.stats_lbl = {}
        specs = [("hotes", "Appareils", "⌘", ACCENT),
                 ("ouverts", "Ports ouverts", "↗", STATE_COLORS[ST_OPEN]),
                 ("CRITIQUE", "Critique", "●", RISK_COLORS["CRITIQUE"]),
                 ("ÉLEVÉ", "Élevé", "●", RISK_COLORS["ÉLEVÉ"]),
                 ("MOYEN", "Moyen", "●", RISK_COLORS["MOYEN"]),
                 ("sante", "Santé réseau", "♥", "#34d399")]
        for i, (cle, lib, icone, coul) in enumerate(specs):
            bande.columnconfigure(i, weight=1, uniform="kpi")
            card = self._carte(bande)
            card.grid(row=0, column=i, sticky="nsew", padx=(0 if i == 0 else 7, 0))
            card.bind("<Enter>", lambda e, w=card: w.configure(border_color=VERRE_REFLET), add="+")
            card.bind("<Leave>", lambda e, w=card: w.configure(border_color=BORDER), add="+")
            card.configure(height=94)
            card.grid_propagate(False)
            body = tk.Frame(card, bg=PANEL)
            body.pack(fill="both", expand=True, padx=14, pady=10)
            tk.Label(body, text=icone, bg=PANEL, fg=coul,
                     font=(FONT, 15, "bold")).pack(anchor="w")
            var = tk.StringVar(value="—" if cle == "sante" else "0")
            lbl = tk.Label(body, textvariable=var, bg=PANEL, fg=coul,
                           font=(FONT, 22, "bold"))
            lbl.pack(anchor="w", pady=(1, 0))
            tk.Label(body, text=lib, bg=PANEL, fg=MUTED,
                     font=(FONT, 9)).pack(anchor="w")
            self.stats[cle] = var
            self.stats_lbl[cle] = lbl
        self.repartition = tk.Canvas(self.dash_stats, height=5, bg=BG,
                                     highlightthickness=0, bd=0)
        self.repartition.pack(fill="x", pady=(6, 0))

    def _build_overview(self):
        card = self._carte(self.dash_overview)
        card.pack(fill="both", expand=True)
        card.bind("<Enter>", lambda e: card.configure(border_color=VERRE_REFLET), add="+")
        card.bind("<Leave>", lambda e: card.configure(border_color=BORDER), add="+")
        top = tk.Frame(card, bg=PANEL)
        top.pack(fill="x", padx=18, pady=(16, 3))
        tk.Label(top, text="NETWORK OVERVIEW", bg=PANEL, fg=ACCENT,
                 font=(FONT, 9, "bold")).pack(anchor="w")
        tk.Label(top, text="État de votre réseau", bg=PANEL, fg=FG,
                 font=(FONT, 16, "bold")).pack(anchor="w", pady=(3, 0))
        body = tk.Frame(card, bg=PANEL)
        body.pack(fill="both", expand=True, padx=15, pady=(5, 13))
        self.risk_chart = tk.Canvas(body, width=116, height=116, bg=PANEL,
                                    highlightthickness=0, bd=0)
        self.risk_chart.pack(side="left", padx=(0, 14), pady=2)
        info = tk.Frame(body, bg=PANEL)
        info.pack(side="left", fill="both", expand=True)
        self.overview_health = tk.StringVar(value="En attente du scan")
        tk.Label(info, textvariable=self.overview_health, bg=PANEL, fg=FG,
                 font=(FONT, 13, "bold")).pack(anchor="w", pady=(5, 4))
        tk.Label(info, text="Répartition des constats", bg=PANEL, fg=MUTED,
                 font=(FONT, 9)).pack(anchor="w")
        self.risk_legend = tk.Frame(info, bg=PANEL)
        self.risk_legend.pack(anchor="w", pady=(7, 0))
        for label, color in (("Critique", RISK_COLORS["CRITIQUE"]),
                             ("Élevé", RISK_COLORS["ÉLEVÉ"]),
                             ("Moyen", RISK_COLORS["MOYEN"])):
            item = tk.Frame(self.risk_legend, bg=PANEL)
            item.pack(anchor="w", pady=1)
            tk.Label(item, text="●", fg=color, bg=PANEL, font=(FONT, 9)).pack(side="left")
            tk.Label(item, text=label, fg="#c8c0e2", bg=PANEL,
                     font=(FONT, 9)).pack(side="left", padx=(5, 0))
        self._risk_traces = []
        for key in ("CRITIQUE", "ÉLEVÉ", "MOYEN"):
            self._risk_traces.append(self.stats[key].trace_add(
                "write", lambda *_: (self._draw_risk_overview(), self._update_overview_health())))
        self._risk_traces.append(self.stats["hotes"].trace_add(
            "write", lambda *_: self._update_overview_health()))
        self.score_raisons = tk.StringVar(
            value="Lance une analyse pour obtenir ton score de sécurité détaillé.")
        tk.Label(info, textvariable=self.score_raisons, bg=PANEL, fg=MUTED,
                 font=(FONT, 9), wraplength=270, justify="left",
                 anchor="w").pack(anchor="w", pady=(8, 0), fill="x")
        debit = tk.Frame(info, bg=PANEL)
        debit.pack(anchor="w", pady=(10, 0), fill="x")
        ttk.Button(debit, text="⚡ Test de débit", style="Petit.TButton",
                   command=self._test_debit).pack(side="left")
        self.debit_txt = tk.StringVar(value="")
        tk.Label(debit, textvariable=self.debit_txt, bg=PANEL, fg=MUTED,
                 font=(FONT, 9), wraplength=270, justify="left").pack(
                     side="left", padx=(8, 0))
        self._draw_risk_overview()
        self._update_overview_health()

    def _update_overview_health(self):
        try:
            hosts = int(self.stats["hotes"].get() or 0)
            critical = int(self.stats["CRITIQUE"].get() or 0)
            elevated = int(self.stats["ÉLEVÉ"].get() or 0)
            if hosts == 0:
                text = "En attente du scan"
            elif critical:
                text = "Attention requise"
            elif elevated:
                text = "Surveillance recommandée"
            else:
                text = "Réseau sous contrôle"
            self.overview_health.set(text)
        except Exception:
            pass

    def _build_analyse(self):
        header = tk.Frame(self.dash_results, bg=BG)
        header.pack(fill="x", pady=(0, 8))
        tk.Label(header, text="ACTIVITÉ DU RÉSEAU", bg=BG, fg=FG,
                 font=(FONT, 12, "bold")).pack(side="left")
        tk.Label(header, text="Résultats détectés et détails", bg=BG, fg=MUTED,
                 font=(FONT, 9)).pack(side="left", padx=(10, 0), pady=(3, 0))
        filter_box = tk.Frame(header, bg=BG)
        filter_box.pack(side="right")
        tk.Label(filter_box, text="Filtrer", bg=BG, fg=MUTED,
                 font=(FONT, 9)).pack(side="left", padx=(0, 7))
        self.filter_var = tk.StringVar()
        ttk.Entry(filter_box, textvariable=self.filter_var, width=25).pack(side="left", ipady=3)
        self.filter_var.trace_add("write", lambda *_: self._apply_filter())

        pw = tk.PanedWindow(self.dash_results, orient="horizontal", bg=BG, bd=0,
                            sashwidth=8, sashrelief="flat")
        pw.pack(fill="both", expand=True)
        gauche = ctk.CTkFrame(pw, fg_color=PANEL, corner_radius=22,
                              border_width=1, border_color=BORDER)
        cols = ("ip", "port", "service", "risk", "detail")
        self.tree = ttk.Treeview(gauche, columns=cols, show="headings", selectmode="browse")
        entetes = {"ip": ("ADRESSE", 125), "port": ("PORT", 58), "service": ("SERVICE", 105),
                   "risk": ("RISQUE", 78), "detail": ("CONSTAT", 300)}
        for c in cols:
            self.tree.heading(c, text=entetes[c][0], command=lambda k=c: self._sort(k))
            self.tree.column(c, width=entetes[c][1], anchor="w", stretch=(c == "detail"))
        for r, coul in RISK_COLORS.items():
            self.tree.tag_configure(r, foreground=coul, background=RISK_BG[r])
        sb = ttk.Scrollbar(gauche, orient="vertical", command=self.tree.yview)
        self.tree.configure(yscrollcommand=sb.set)
        self.tree.pack(side="left", fill="both", expand=True, padx=(7, 0), pady=7)
        sb.pack(side="right", fill="y", padx=(0, 6), pady=7)
        self.tree.bind("<<TreeviewSelect>>", self._show_detail)
        self.tree.bind("<Button-3>", self._menu_contextuel)
        pw.add(gauche, minsize=470, stretch="always")

        droite = ctk.CTkFrame(pw, fg_color=PANEL, corner_radius=22,
                              border_width=1, border_color=BORDER)
        self.detail_nb = ttk.Notebook(droite, style="Liquid.TNotebook")
        self.detail_nb.pack(fill="both", expand=True, padx=7, pady=7)
        self.detail_nb.bind("<<NotebookTabChanged>>", self._animate_tab_selection, add="+")
        self._tab_animation_id = None
        self.d_const = self._zone_texte("Constats")
        self.d_cve = self._zone_texte("CVE")
        self.d_mac = self._zone_texte("MAC")
        self.d_raw = self._zone_texte("Brut", mono=True)
        self.d_adv = self._zone_texte("Conseils")
        self.d_ident = self._zone_texte("Identité")
        pw.add(droite, minsize=360)
        self._placeholder()

    def _draw_risk_overview(self):
        """Anneau de risques mis à jour avec les compteurs réels du scan."""
        canvas = getattr(self, "risk_chart", None)
        if canvas is None or not canvas.winfo_exists():
            return
        canvas.delete("all")
        colors = [RISK_COLORS["CRITIQUE"], RISK_COLORS["ÉLEVÉ"], RISK_COLORS["MOYEN"]]
        keys = ("CRITIQUE", "ÉLEVÉ", "MOYEN")
        try:
            values = [max(0, int(self.stats[k].get() or 0)) for k in keys]
        except Exception:
            values = [0, 0, 0]
        total = sum(values)
        x0, y0, x1, y1 = 10, 10, 106, 106
        canvas.create_oval(x0, y0, x1, y1, outline="#40376f", width=10)
        if total:
            angle = 90
            for value, color in zip(values, colors):
                if value:
                    extent = -360 * value / total
                    canvas.create_arc(x0, y0, x1, y1, start=angle, extent=extent,
                                      style="arc", outline=color, width=10)
                    angle += extent
            canvas.create_text(58, 52, text=str(total), fill=FG,
                               font=(FONT, 19, "bold"))
            canvas.create_text(58, 73, text="RISQUES", fill="#a69bc9",
                               font=(FONT, 7, "bold"))
        else:
            canvas.create_text(58, 58, text="—", fill="#9a90bd",
                               font=(FONT, 20, "bold"))

    def _zone_texte(self, titre, mono=False):
        cadre = tk.Frame(self.detail_nb, bg=PANEL)
        self.detail_nb.add(cadre, text=titre)
        w = tk.Text(cadre, wrap="none" if mono else "word", bg=PANEL, fg=FG, bd=0,
                    highlightthickness=0, padx=15, pady=12,
                    font=(MONO, 9) if mono else (FONT, 10), state="normal", spacing1=2, spacing3=4)
        sb = ttk.Scrollbar(cadre, orient="vertical", command=w.yview)
        w.configure(yscrollcommand=sb.set)
        w.pack(side="left", fill="both", expand=True)
        sb.pack(side="right", fill="y")
        w.tag_configure("h1", font=(FONT, 14, "bold"), foreground=FG, spacing3=8)
        w.tag_configure("h2", font=(FONT, 9, "bold"), foreground=ACCENT, spacing1=13, spacing3=3)
        w.tag_configure("muted", foreground=MUTED, font=(FONT, 10))
        w.tag_configure("mono", font=(MONO, 9), foreground=FG)
        w.tag_configure("bad", foreground=RISK_COLORS["ÉLEVÉ"])
        w.tag_configure("bon", foreground=STATE_COLORS[ST_OPEN])
        w.tag_configure("lien", foreground=ACCENT, underline=True)
        w.tag_bind("lien", "<Enter>", lambda e, w=w: w.configure(cursor="hand2"))
        w.tag_bind("lien", "<Leave>", lambda e, w=w: w.configure(cursor=""))
        for r, coul in RISK_COLORS.items():
            w.tag_configure("r_" + r, foreground=coul, font=(FONT, 11, "bold"))
        for conf, coul in CONF_COLORS.items():
            w.tag_configure("c_" + conf, foreground=coul, font=(FONT, 9, "bold"))
        return w

    def _build_appareils(self):
        pw = tk.PanedWindow(self.page_appareils, orient="horizontal",
                            bg=VERRE_FOND, bd=0, sashwidth=10, sashrelief="flat")
        pw.pack(fill="both", expand=True)

        gauche = ctk.CTkFrame(pw, fg_color=PANEL, corner_radius=24,
                              border_width=1, border_color=BORDER)
        barre_confiance = tk.Frame(gauche, bg=PANEL)
        barre_confiance.pack(fill="x", padx=12, pady=(12, 2))
        barre_confiance2 = tk.Frame(gauche, bg=PANEL)
        barre_confiance2.pack(fill="x", padx=12, pady=(0, 4))
        ttk.Button(barre_confiance, text="✓  Marquer connu", style="Petit.TButton",
                  command=self._basculer_confiance).pack(side="left")
        ttk.Button(barre_confiance, text="Terminal SSH", style="Petit.TButton",
                   command=lambda: self._term_ouvrir_appareil("ssh")).pack(
                       side="left", padx=(8, 0))
        ttk.Button(barre_confiance, text="Terminal Telnet", style="Petit.TButton",
                   command=lambda: self._term_ouvrir_appareil("telnet")).pack(
                       side="left", padx=(8, 0))
        ttk.Button(barre_confiance2, text="🖥  Écran VNC", style="Petit.TButton",
                   command=self._vnc_depuis_appareil).pack(side="left")
        ttk.Button(barre_confiance2, text="⏰  Réveiller", style="Petit.TButton",
                   command=self._wol_appareil).pack(side="left", padx=(8, 0))
        ttk.Button(barre_confiance2, text="🏷  Renommer", style="Petit.TButton",
                   command=self._renommer_appareil).pack(side="left", padx=(8, 0))
        cols = ("ip", "label", "mac", "ouverts", "fermes", "filtres", "confiance")
        self.host_tree = ttk.Treeview(gauche, columns=cols, show="headings",
                                      selectmode="browse", style="Compact.Treeview")
        entetes = {"ip": ("ADRESSE", 118), "label": ("NOM / TYPE", 104),
                   "mac": ("MAC", 142), "ouverts": ("OUV", 46),
                   "fermes": ("FER", 46), "filtres": ("FIL", 46),
                   "confiance": ("CONF.", 72)}
        for c in cols:
            self.host_tree.heading(c, text=entetes[c][0])
            self.host_tree.column(c, width=entetes[c][1],
                                  anchor="w" if c in ("ip", "label", "mac") else "center",
                                  stretch=(c == "label"))
        self.host_tree.tag_configure("chaud", foreground=STATE_COLORS[ST_OPEN])
        self.host_tree.tag_configure("froid", foreground=MUTED)
        self.host_tree.tag_configure("mac_bof", foreground=RISK_COLORS["MOYEN"])
        self.host_tree.tag_configure("attente", foreground=PANEL3)
        self.host_tree.tag_configure("inconnu", foreground=RISK_COLORS["ÉLEVÉ"])
        sb = ttk.Scrollbar(gauche, orient="vertical", command=self.host_tree.yview)
        self.host_tree.configure(yscrollcommand=sb.set)
        self.host_tree.pack(side="left", fill="both", expand=True,
                            padx=(10, 0), pady=(6, 10))
        sb.pack(side="right", fill="y", padx=(0, 8), pady=(6, 10))
        self.host_tree.bind("<<TreeviewSelect>>", lambda e: self._refresh_ports(force=True))
        pw.add(gauche, minsize=480, width=640)

        droite = ctk.CTkFrame(pw, fg_color=PANEL, corner_radius=24,
                              border_width=1, border_color=BORDER)
        haut = tk.Frame(droite, bg=PANEL)
        haut.pack(fill="x", padx=16, pady=(14, 0))
        self.ports_title = tk.StringVar(value="Aucun appareil sélectionné")
        tk.Label(haut, textvariable=self.ports_title, bg=PANEL, fg=FG,
                 font=(FONT, 12, "bold"), anchor="w", justify="left").pack(fill="x")

        legende = tk.Frame(droite, bg=PANEL)
        legende.pack(fill="x", padx=16, pady=(5, 8))
        for code, txt in ((ST_OPEN, "ouvert"), (ST_CLOSED, "fermé"), (ST_FILTERED, "filtré")):
            tk.Label(legende, text="●", bg=PANEL, fg=STATE_COLORS[code],
                     font=(FONT, 11)).pack(side="left")
            tk.Label(legende, text=txt + "   ", bg=PANEL, fg=MUTED,
                     font=(FONT, 9)).pack(side="left")

        ctl = tk.Frame(droite, bg=PANEL)
        ctl.pack(fill="x", padx=16, pady=(0, 6))
        tk.Label(ctl, text="Afficher", bg=PANEL, fg=MUTED, font=(FONT, 10)).pack(side="left")
        self.port_filter = tk.StringVar(value="Tous")
        cb = ttk.Combobox(ctl, textvariable=self.port_filter, state="readonly", width=12,
                          values=["Tous", "Ouverts", "Fermés", "Filtrés", "Non fermés"])
        cb.pack(side="left", padx=7)
        cb.bind("<<ComboboxSelected>>", lambda e: self._refresh_ports(force=True))
        self.per_port = tk.BooleanVar(value=False)
        ttk.Checkbutton(ctl, text="port par port", variable=self.per_port,
                        command=lambda: self._refresh_ports(force=True)).pack(side="left", padx=(6, 0))

        ttk.Button(droite, text="Voir l'analyse du port sélectionné",
                   style="Petit.TButton",
                   command=self._port_double_click).pack(
                       side="bottom", fill="x", padx=16, pady=(0, 14))
        enveloppe = tk.Frame(droite, bg=PANEL)
        enveloppe.pack(fill="both", expand=True, padx=16, pady=(0, 12))
        pcols = ("ports", "state", "count", "service", "risk")
        self.port_tree = ttk.Treeview(enveloppe, columns=pcols, show="headings",
                                      selectmode="browse", style="Compact.Treeview")
        ph = {"ports": ("PORT(S)", 105), "state": ("ÉTAT", 84),
              "count": ("NB", 54), "service": ("SERVICE", 130),
              "risk": ("RISQUE", 92)}
        for c in pcols:
            self.port_tree.heading(c, text=ph[c][0])
            self.port_tree.column(c, width=ph[c][1], anchor="w", stretch=(c == "service"))
        for code, coul in STATE_COLORS.items():
            self.port_tree.tag_configure(f"s{code}", foreground=coul)
        self.port_tree.tag_configure("note", foreground=MUTED)
        psb = ttk.Scrollbar(enveloppe, orient="vertical", command=self.port_tree.yview)
        self.port_tree.configure(yscrollcommand=psb.set)
        self.port_tree.pack(side="left", fill="both", expand=True)
        psb.pack(side="right", fill="y")
        self.port_tree.bind("<Double-1>", self._port_double_click)
        pw.add(droite, minsize=380, stretch="always")

    def _build_fiche(self):
        enveloppe = tk.Frame(self.page_fiche, bg=PANEL, highlightbackground=BORDER,
                             highlightthickness=1)
        enveloppe.pack(fill="both", expand=True)
        self.fiche = tk.Text(enveloppe, bg=PANEL, fg=FG, bd=0, highlightthickness=0,
                             padx=18, pady=14, wrap="word", font=(FONT, 11), state="normal")
        sb = ttk.Scrollbar(enveloppe, orient="vertical", command=self.fiche.yview)
        self.fiche.configure(yscrollcommand=sb.set)
        self.fiche.pack(side="left", fill="both", expand=True)
        sb.pack(side="right", fill="y")
        for tag, kw in (("h1", dict(font=(FONT, 15, "bold"), foreground=FG, spacing3=8)),
                        ("h2", dict(font=(FONT, 12, "bold"), foreground=ACCENT, spacing1=14)),
                        ("muted", dict(foreground=MUTED, font=(FONT, 10))),
                        ("mono", dict(font=(MONO, 10), foreground=FG)),
                        ("bad", dict(foreground=RISK_COLORS["ÉLEVÉ"]))):
            self.fiche.tag_configure(tag, **kw)
        for conf, coul in CONF_COLORS.items():
            self.fiche.tag_configure("c_" + conf, foreground=coul, font=(FONT, 9, "bold"))
        self._write(self.fiche, [("Fiche des appareils\n", "h1"),
                                 ("Chaque appareil découvert s'affichera ici.", "muted")])

    def _build_facade(self):
        enveloppe = tk.Frame(self.page_facade, bg=PANEL, highlightbackground=BORDER,
                             highlightthickness=1)
        enveloppe.pack(fill="both", expand=True)
        self.facade_txt = tk.Text(enveloppe, bg=PANEL, fg=FG, bd=0, highlightthickness=0,
                                  padx=18, pady=14, wrap="word", font=(FONT, 11), state="normal")
        sb = ttk.Scrollbar(enveloppe, orient="vertical", command=self.facade_txt.yview)
        self.facade_txt.configure(yscrollcommand=sb.set)
        self.facade_txt.pack(side="left", fill="both", expand=True)
        sb.pack(side="right", fill="y")
        for tag, kw in (("h1", dict(font=(FONT, 15, "bold"), foreground=FG, spacing3=8)),
                        ("h2", dict(font=(FONT, 12, "bold"), foreground=ACCENT, spacing1=14)),
                        ("muted", dict(foreground=MUTED, font=(FONT, 10))),
                        ("mono", dict(font=(MONO, 10), foreground=FG))):
            self.facade_txt.tag_configure(tag, **kw)
        for r, coul in RISK_COLORS.items():
            self.facade_txt.tag_configure("r_" + r, foreground=coul, font=(FONT, 11, "bold"))
        self._write(self.facade_txt, [
            ("Contrôle de façade\n", "h1"),
            ("L'IP publique est résolue au démarrage. Le contrôle teste ensuite, depuis ton "
             "poste, si les ports sensibles de la box répondent : vue externe approximative, "
             "pas une preuve.\n\n", "muted"),
            ("Appuyer sur « Contrôler la façade » dans le bandeau haut.\n", "muted")])

    def _build_plan(self):
        haut = tk.Frame(self.page_plan, bg=BG)
        haut.pack(fill="x", pady=(0, 8))
        tk.Label(haut, text="Carte en direct : bulles de verre reliées à la "
                 "passerelle, clic = appareil", bg=BG, fg=MUTED,
                 font=(FONT, 10)).pack(side="left")
        ttk.Button(haut, text="Rafraîchir", style="Ghost.TButton",
                   command=self._render_plan).pack(side="right")
        ttk.Button(haut, text="Exporter en image (SVG)", style="Ghost.TButton",
                   command=self._plan_exporter).pack(side="right", padx=(0, 8))

        enveloppe = tk.Frame(self.page_plan, bg=PANEL, highlightbackground=BORDER,
                             highlightthickness=1)
        enveloppe.pack(fill="both", expand=True)
        self.plan_canvas = tk.Canvas(enveloppe, bg=PANEL, highlightthickness=0, height=640)
        self.plan_canvas.pack(fill="both", expand=True, padx=4, pady=4)
        self.plan_canvas.bind("<Configure>", lambda e: self._render_plan())

    def _render_plan(self):
        """Carte réseau en direct : bulles de verre reliées à la passerelle,
        qui pulsent doucement ; clic sur une bulle = fiche de l'appareil."""
        cv = self.plan_canvas
        cv.delete("all")
        largeur = cv.winfo_width() or 900
        hauteur = cv.winfo_height() or 500
        if not self.vivants:
            cv.create_text(largeur / 2, hauteur / 2,
                           text="Aucun appareil découvert. Lance une analyse pour voir "
                                "la carte en direct de ton réseau.",
                           fill=MUTED, font=(FONT, 11), width=largeur - 80,
                           justify="center")
            return
        ips = sorted(self.vivants, key=_cle_tri_ip)
        passerelle = next((ip for ip in ips if ip.endswith(".1")), ips[0])
        autres = [ip for ip in ips if ip != passerelle]
        cx, cy = largeur / 2, hauteur / 2
        phase = getattr(self, "_plan_phase", 0.0)
        pulse = 1 + 0.05 * _sin(phase * 2)
        # Anneaux d'ambiance
        rayon_x = max(120, largeur / 2 - 110)
        rayon_y = max(90, hauteur / 2 - 80)
        for frac in (0.45, 0.75, 1.0):
            cv.create_oval(cx - rayon_x * frac, cy - rayon_y * frac,
                           cx + rayon_x * frac, cy + rayon_y * frac,
                           outline=_melange_hex(BORDER, PANEL, 0.55), width=1)
        positions = {}
        for i, ip in enumerate(autres):
            angle = 2 * _math.pi * i / max(1, len(autres)) - _math.pi / 2
            anneau = 0.55 if i % 2 == 0 else 0.92
            positions[ip] = (cx + rayon_x * anneau * _math.cos(angle),
                             cy + rayon_y * anneau * _math.sin(angle))
        for ip, (x, y) in positions.items():
            cv.create_line(cx, cy, x, y, fill=_melange_hex(BORDER, PANEL, 0.35),
                           width=2)
        self._plan_bulles = {}

        def bulle(ip, x, y, rayon, centre=False):
            info = self.hosts_info.get(ip)
            ouverts = sum(1 for r in self.results if r.ip == ip)
            niveau = max((r.risk for r in self.results if r.ip == ip),
                         key=lambda k: RISK_ORDER[k], default=None)
            inconnu = bool(info and info.mac
                           and info.mac.lower() not in self._macs_confiance())
            coul = (RISK_COLORS["ÉLEVÉ"] if inconnu else
                    RISK_COLORS.get(niveau, ACCENT if centre else VERRE_ACTIF))
            r = rayon * (pulse if centre else 1 + 0.04 * _sin(phase * 2 + x))
            tag = f"bulle_{ip}"
            cv.create_oval(x - r - 6, y - r - 6, x + r + 6, y + r + 6,
                           outline=_melange_hex(coul, PANEL, 0.6), width=2, tags=tag)
            cv.create_oval(x - r, y - r, x + r, y + r, fill=_melange_hex(coul, PANEL, 0.25),
                           outline=coul, width=2, tags=tag)
            cv.create_oval(x - r * 0.55, y - r * 0.75, x - r * 0.1, y - r * 0.35,
                           fill=_melange_hex("#ffffff", coul, 0.55), outline="",
                           tags=tag)
            label = info.device_label() if info and info.device_label() != "—" else ip
            texte = label if label == ip else f"{label}\n{ip}"
            if inconnu:
                texte += "\n⚠ inconnu"
            elif ouverts:
                texte += f"\n{ouverts} port(s) ouvert(s)"
            cv.create_text(x, y + r + 16, text=texte, fill=FG, font=(FONT, 9),
                           anchor="n", justify="center", tags=tag)
            cv.tag_bind(tag, "<Button-1>",
                        lambda _e, ip=ip: self._plan_cliquer(ip))
            cv.tag_bind(tag, "<Enter>", lambda _e: cv.configure(cursor="hand2"))
            cv.tag_bind(tag, "<Leave>", lambda _e: cv.configure(cursor=""))
            self._plan_bulles[ip] = (x, y)

        for ip, (x, y) in positions.items():
            bulle(ip, x, y, 26)
        bulle(passerelle, cx, cy, 40, centre=True)
        cv.create_text(16, hauteur - 14, anchor="sw", fill=MUTED, font=(FONT, 9),
                       text="Carte en direct · clic sur une bulle = appareil · "
                            "orange = inconnu · couleur = risque le plus élevé")

    def _plan_cliquer(self, ip):
        self._nav("appareils")
        try:
            if self.host_tree.exists(ip):
                self.host_tree.selection_set(ip)
                self.host_tree.see(ip)
                self._refresh_ports(force=True)
        except tk.TclError:
            pass

    def _plan_animation(self):
        if getattr(self, "_page_current", None) == "plan" and self.vivants \
                and self._fenetre_visible():
            self._plan_phase = getattr(self, "_plan_phase", 0.0) + 0.1
            try:
                self._render_plan()
            except tk.TclError:
                return
            self.after(200, self._plan_animation)
        else:
            self.after(700, self._plan_animation)


    def _canvas_vers_svg(self, cv, fond=None):
        """Convertit le contenu d'un Canvas Tkinter (lignes, ovales, rectangles,
        texte — tout ce que dessinent _render_plan/_render_monde) en SVG, sans
        dépendance externe (pas de Pillow/Ghostscript nécessaires)."""
        largeur = cv.winfo_width() or 900
        hauteur = cv.winfo_height() or 500
        morceaux = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{largeur}" '
                    f'height="{hauteur}" viewBox="0 0 {largeur} {hauteur}">']
        if fond:
            morceaux.append(f'<rect x="0" y="0" width="{largeur}" height="{hauteur}" '
                            f'fill="{fond}"/>')
        ancre_svg = {"w": "start", "nw": "start", "sw": "start",
                    "e": "end", "ne": "end", "se": "end"}
        for item in cv.find_all():
            genre = cv.type(item)
            coords = cv.coords(item)
            try:
                if genre == "line" and len(coords) >= 4:
                    coul = cv.itemcget(item, "fill") or "#000000"
                    larg = cv.itemcget(item, "width") or "1"
                    pts = " ".join(f"{coords[i]:.1f},{coords[i+1]:.1f}"
                                  for i in range(0, len(coords), 2))
                    morceaux.append(f'<polyline points="{pts}" stroke="{coul}" '
                                    f'stroke-width="{larg}" fill="none"/>')
                elif genre == "oval" and len(coords) == 4:
                    x0, y0, x1, y1 = coords
                    coul = cv.itemcget(item, "fill") or "none"
                    contour = cv.itemcget(item, "outline") or "none"
                    lc = cv.itemcget(item, "width") or "1"
                    morceaux.append(f'<ellipse cx="{(x0+x1)/2:.1f}" cy="{(y0+y1)/2:.1f}" '
                                    f'rx="{abs(x1-x0)/2:.1f}" ry="{abs(y1-y0)/2:.1f}" '
                                    f'fill="{coul}" stroke="{contour}" stroke-width="{lc}"/>')
                elif genre == "rectangle" and len(coords) == 4:
                    x0, y0, x1, y1 = coords
                    coul = cv.itemcget(item, "fill") or "none"
                    contour = cv.itemcget(item, "outline") or "none"
                    morceaux.append(f'<rect x="{min(x0,x1):.1f}" y="{min(y0,y1):.1f}" '
                                    f'width="{abs(x1-x0):.1f}" height="{abs(y1-y0):.1f}" '
                                    f'fill="{coul}" stroke="{contour}"/>')
                elif genre == "text" and coords:
                    x, y = coords[:2]
                    texte = (cv.itemcget(item, "text") or "")
                    texte = (texte.replace("&", "&amp;").replace("<", "&lt;")
                             .replace(">", "&gt;"))
                    if not texte:
                        continue
                    coul = cv.itemcget(item, "fill") or "#000000"
                    police = cv.itemcget(item, "font") or ""
                    m = re.search(r"\d+", police)
                    taille = int(m.group()) if m else 10
                    anc = ancre_svg.get(cv.itemcget(item, "anchor") or "", "middle")
                    for i, ligne in enumerate(texte.split("\n")):
                        morceaux.append(f'<text x="{x:.1f}" y="{y + i * (taille + 3):.1f}" '
                                        f'fill="{coul}" font-size="{taille}" '
                                        f'text-anchor="{anc}" dominant-baseline="middle" '
                                        f'font-family="sans-serif">{ligne}</text>')
            except (tk.TclError, ValueError):
                continue
        morceaux.append("</svg>")
        return "\n".join(morceaux)

    def _plan_exporter(self):
        chemin = filedialog.asksaveasfilename(
            title="Exporter la carte réseau",
            defaultextension=".svg",
            initialfile="ColaNet_carte_reseau.svg",
            filetypes=[("Image vectorielle SVG", "*.svg")])
        if not chemin:
            return
        try:
            svg = self._canvas_vers_svg(self.plan_canvas, fond=PANEL)
            with open(chemin, "w", encoding="utf-8") as f:
                f.write(svg)
            self.status.set(f"Carte réseau exportée : {chemin}")
        except Exception as e:
            messagebox.showerror("Export de la carte",
                                 f"Échec de l'export : {type(e).__name__}: {e}")

    # ── historique des scans ─────────────────────────────────────────────────
    def _build_historique(self):
        haut = tk.Frame(self.page_historique, bg=BG)
        haut.pack(fill="x", pady=(0, 8))
        tk.Label(haut, text="Profil (réseau / cible)", bg=BG, fg=MUTED,
                 font=(FONT, 10)).pack(side="left")
        self.hist_profil_var = tk.StringVar(value="")
        self.hist_combo = ttk.Combobox(haut, textvariable=self.hist_profil_var,
                                       state="readonly", width=34)
        self.hist_combo.pack(side="left", padx=8)
        self.hist_combo.bind("<<ComboboxSelected>>", lambda e: self._historique_rafraichir())
        ttk.Button(haut, text="Rafraîchir", style="Ghost.TButton",
                  command=lambda: (self._historique_rafraichir_profils(),
                                   self._historique_rafraichir())).pack(side="left")

        pw = tk.PanedWindow(self.page_historique, orient="vertical", bg=BG, bd=0, sashwidth=7)
        pw.pack(fill="both", expand=True)

        cadre_graphe = tk.Frame(pw, bg=PANEL, highlightbackground=BORDER, highlightthickness=1)
        self.hist_canvas = tk.Canvas(cadre_graphe, bg=PANEL, highlightthickness=0, height=260)
        self.hist_canvas.pack(fill="both", expand=True, padx=4, pady=4)
        self.hist_canvas.bind("<Configure>", lambda e: self._historique_rafraichir())
        pw.add(cadre_graphe, minsize=180, height=260)

        cadre_texte = tk.Frame(pw, bg=PANEL, highlightbackground=BORDER, highlightthickness=1)
        self.hist_txt = tk.Text(cadre_texte, bg=PANEL, fg=FG, bd=0, highlightthickness=0,
                                padx=14, pady=10, wrap="word", font=(FONT, 10), state="normal")
        self.hist_txt.tag_configure("h1", font=(FONT, 13, "bold"), foreground=FG)
        self.hist_txt.tag_configure("muted", foreground=MUTED)
        self.hist_txt.pack(fill="both", expand=True)
        pw.add(cadre_texte, minsize=100)

    def _historique_rafraichir_profils(self):
        profils = sorted(self.historique.get("profils", {}))
        self.hist_combo["values"] = profils
        if not self.hist_profil_var.get() and profils:
            cible_actuelle = self._cibles or self.target.get()
            self.hist_profil_var.set(cible_actuelle if cible_actuelle in profils else profils[0])

    def _historique_rafraichir(self):
        cv = self.hist_canvas
        cv.delete("all")
        cle = self.hist_profil_var.get()
        profil = self.historique.get("profils", {}).get(cle)
        scans = (profil or {}).get("scans", [])
        largeur = cv.winfo_width() or 900
        hauteur = cv.winfo_height() or 260
        if not scans:
            cv.create_text(largeur / 2, hauteur / 2,
                           text="Aucun historique pour ce profil pour l'instant — "
                                "lance au moins deux analyses de ce réseau pour voir "
                                "son évolution ici.",
                           fill=MUTED, font=(FONT, 11), width=largeur - 80, justify="center")
            self._write(self.hist_txt, [("Historique\n", "h1"),
                                        ("Rien à afficher pour l'instant.", "muted")])
            return

        marge_g, marge_d, marge_h, marge_b = 46, 20, 16, 24
        x0, x1 = marge_g, largeur - marge_d
        y0, y1 = marge_h, hauteur - marge_b
        n = len(scans)
        pas_x = (x1 - x0) / max(1, n - 1)
        max_val = max(1, max(max(s["nb_hotes"], s["nb_ouverts"]) for s in scans))

        cv.create_line(x0, y1, x1, y1, fill=BORDER, width=1)
        cv.create_line(x0, y0, x0, y1, fill=BORDER, width=1)
        for frac in (0, 0.25, 0.5, 0.75, 1.0):
            gy = y1 - (y1 - y0) * frac
            cv.create_line(x0, gy, x1, gy, fill=BORDER, width=1)
            cv.create_text(x0 - 6, gy, text=str(round(max_val * frac)), fill=MUTED,
                           font=(FONT, 8), anchor="e")

        def trace(cle_valeur, couleur, libelle):
            pts = []
            for i, s in enumerate(scans):
                gx = x0 + i * pas_x
                gy = y1 - (y1 - y0) * (s.get(cle_valeur, 0) / max_val)
                pts.append((gx, gy))
            for (ax, ay), (bx, by) in zip(pts, pts[1:]):
                cv.create_line(ax, ay, bx, by, fill=couleur, width=2)
            for gx, gy in pts:
                cv.create_oval(gx - 3, gy - 3, gx + 3, gy + 3, fill=couleur, outline=PANEL)
            if pts:
                cv.create_text(pts[-1][0], pts[-1][1] - 12, text=libelle, fill=couleur,
                               font=(FONT, 9, "bold"), anchor="s")

        trace("nb_hotes", ACCENT, "appareils")
        trace("nb_ouverts", RISK_COLORS["FAIBLE"], "ports ouverts")

        for i, s in enumerate(scans):
            if i == 0 or i == n - 1 or n <= 8 or i % max(1, n // 8) == 0:
                gx = x0 + i * pas_x
                horodatage = s.get("horodatage", "")[5:16].replace(" ", "\n")
                cv.create_text(gx, y1 + 6, text=horodatage, fill=MUTED, font=(FONT, 8),
                               anchor="n", justify="center")

        dernier = scans[-1]
        morceaux = [(f"Historique — {cle}\n", "h1"),
                    (f"{len(scans)} scan(s) enregistré(s).\n\n", "muted"),
                    (f"Dernier scan : {dernier.get('horodatage', '—')}\n", ""),
                    (f"{dernier['nb_hotes']} appareil(s) · {dernier['nb_ouverts']} port(s) "
                     f"ouvert(s) · {dernier.get('CRITIQUE', 0)} critique · "
                     f"{dernier.get('ÉLEVÉ', 0)} élevé · {dernier.get('MOYEN', 0)} moyen\n\n", "")]
        if n >= 2:
            precedent = scans[-2]
            diff_hotes = dernier["nb_hotes"] - precedent["nb_hotes"]
            diff_ports = dernier["nb_ouverts"] - precedent["nb_ouverts"]
            morceaux.append((f"Depuis le scan précédent : "
                            f"{'+' if diff_hotes >= 0 else ''}{diff_hotes} appareil(s), "
                            f"{'+' if diff_ports >= 0 else ''}{diff_ports} port(s) ouvert(s).\n",
                            "muted"))
        self._write(self.hist_txt, morceaux + self._presence_texte())

    def _build_monde(self):
        """Carte du monde (vraies tuiles OpenStreetMap). Important : les adresses
        privées (192.168.x.x, 10.x.x.x, 172.16-31.x.x) n'ont AUCUNE position
        géographique réelle — ce sont des numéros internes à ton réseau local,
        pas des coordonnées GPS. Seule une adresse IP publique (ta box vue
        depuis Internet, ou un hôte externe explicitement scanné) peut être
        située sur un vrai planisphère, et seulement de façon approximative
        (résolution habituelle : la ville, parfois juste la région)."""
        self.geo_cache = {}
        self._geo_en_cours = set()
        self.map_markers = []

        haut = tk.Frame(self.page_monde, bg=BG)
        haut.pack(fill="x", pady=(0, 8))
        tk.Label(haut, text="Position réelle des adresses IP PUBLIQUES (ta connexion, ou un "
                 "hôte externe scanné) — approximative, au niveau de la ville.",
                 bg=BG, fg=MUTED, font=(FONT, 10), wraplength=760,
                 justify="left").pack(side="left")
        ttk.Button(haut, text="Localiser", style="Ghost.TButton",
                   command=self._render_monde).pack(side="right")

        enveloppe = tk.Frame(self.page_monde, bg=PANEL, highlightbackground=BORDER,
                             highlightthickness=1)
        enveloppe.pack(fill="both", expand=True)

        if not HAS_MAPVIEW:
            self.map_widget = None
            texte = tk.Text(enveloppe, bg=PANEL, fg=FG, bd=0, highlightthickness=0,
                            padx=18, pady=14, wrap="word", font=(FONT, 11))
            texte.pack(fill="both", expand=True)
            texte.tag_configure("h1", font=(FONT, 14, "bold"), foreground=FG, spacing3=8)
            texte.tag_configure("mono", font=(MONO, 10), foreground=ACCENT)
            texte.tag_configure("muted", foreground=MUTED, font=(FONT, 10))
            texte.insert("end", "La carte n'a pas pu se charger\n", "h1")
            texte.insert("end", "Erreur Python exacte à l'import de « tkintermapview » :\n")
            texte.insert("end", (MAPVIEW_IMPORT_ERROR or "(aucun détail disponible)") + "\n\n",
                        "mono")
            texte.insert("end",
                "Si tu as déjà lancé « pip install tkintermapview » et que ça persiste, la "
                "cause la plus fréquente est que ColaNet est exécuté par un AUTRE Python que "
                "celui où pip a installé le paquet (fréquent sous Windows avec plusieurs "
                "Python installés, ou un raccourci qui pointe vers une autre version).\n\n"
                "L'interpréteur qui exécute ColaNet en ce moment est :\n")
            texte.insert("end", sys.executable + "  (Python " + sys.version.split()[0] + ")\n\n",
                        "mono")
            texte.insert("end", "Installe le paquet pour CE Python précis, pas juste « pip » "
                                "(qui peut pointer ailleurs) :\n\n")
            texte.insert("end", f'"{sys.executable}" -m pip install tkintermapview\n\n', "mono")
            texte.insert("end", "Puis ferme et relance complètement ColaNet.\n\n")
            texte.insert("end", "En attendant, utilise « Carte réseau » pour la position des "
                                "appareils de ton réseau local — eux n'ont de toute façon pas "
                                "de coordonnées GPS réelles.", "muted")
            texte.configure(state="disabled")
            return

        try:
            self.map_widget = tkintermapview.TkinterMapView(enveloppe, width=800, height=560,
                                                            corner_radius=0)
            self.map_widget.pack(fill="both", expand=True)
            self.map_widget.set_position(20, 0)
            self.map_widget.set_zoom(2)
        except Exception as e:
            # Le widget peut échouer à l'initialisation (Pillow absent malgré
            # tkintermapview présent, Tcl/Tk trop ancien, etc.) : on bascule
            # sur le même message de repli plutôt que de laisser planter l'appli.
            self.map_widget = None
            self._monde_erreur_init = str(e)
            tk.Label(enveloppe, text="La carte n'a pas pu s'initialiser :\n" + str(e),
                     bg=PANEL, fg=RISK_COLORS["ÉLEVÉ"], font=(FONT, 11),
                     justify="left", wraplength=700).pack(padx=18, pady=18, anchor="w")
            return

        # Message superposé DIRECTEMENT sur la carte : contrairement à la barre
        # de statut générale de l'appli (sans cesse réécrite par d'autres
        # événements - résolution de l'IP publique, avancement d'un scan…),
        # ce message reste visible tant qu'il y a quelque chose à signaler.
        self.monde_msg = tk.Label(enveloppe, bg=PANEL2, fg=FG, font=(FONT, 10),
                                  justify="left", wraplength=620, padx=12, pady=8,
                                  highlightbackground=BORDER, highlightthickness=1)

    def _affiche_msg_monde(self, texte=None, erreur=False):
        if not HAS_MAPVIEW or self.map_widget is None:
            return
        if not texte:
            self.monde_msg.place_forget()
            return
        self.monde_msg.configure(text=texte, fg=RISK_COLORS["ÉLEVÉ"] if erreur else FG)
        self.monde_msg.place(relx=0.5, rely=0.06, anchor="n")
        self.monde_msg.lift()

    def _render_monde(self):
        if not HAS_MAPVIEW or self.map_widget is None:
            return
        for m in self.map_markers:
            m.delete()
        self.map_markers = []
        self._geo_echecs = []

        cibles = []
        if self.ip_pub:
            cibles.append((self.ip_pub, "Ta connexion Internet (IP publique)"))
        for ip in sorted(self.vivants):
            if not is_private(ip) and ip != self.ip_pub:
                cibles.append((ip, None))

        if not cibles:
            if not self.ip_pub:
                self._affiche_msg_monde(
                    "Ton IP publique n'est pas encore connue : soit la résolution au "
                    "démarrage est toujours en cours, soit les services utilisés pour la "
                    "trouver (ipify, ifconfig.me, icanhazip) sont bloqués depuis ce réseau "
                    "(pare-feu, proxy d'entreprise, absence d'accès Internet).\n\n"
                    "Clique sur « Localiser » pour réessayer.")
            else:
                self._affiche_msg_monde(
                    "Aucune adresse publique à situer : seuls les appareils de ton réseau "
                    "local (192.168.x.x) ont été découverts, et ils n'ont pas de position "
                    "géographique réelle. Utilise « Carte réseau » pour eux.")
            return

        self._affiche_msg_monde(f"Localisation de {len(cibles)} adresse(s) en cours…")
        a_localiser = [(ip, label) for ip, label in cibles
                      if ip not in self.geo_cache and ip not in self._geo_en_cours]
        for ip, label in a_localiser:
            self._geo_en_cours.add(ip)
            threading.Thread(target=self._geo_worker, args=(ip, label), daemon=True).start()
        if not a_localiser:
            for ip, label in cibles:
                self._pose_marqueur(ip, label, self.geo_cache.get(ip, {}))

    def _geo_worker(self, ip, label):
        try:
            geo = geo_lookup(ip)
        except Exception as e:
            geo = {"_erreur": str(e)}
        self.geo_cache[ip] = geo
        self._geo_en_cours.discard(ip)
        self.after(0, self._pose_marqueur, ip, label, geo)

    def _pose_marqueur(self, ip, label, geo):
        if not HAS_MAPVIEW or self.map_widget is None:
            return
        lat, lon = geo.get("lat"), geo.get("lon")
        if lat is None or lon is None:
            self._geo_echecs.append(ip)
            if not self._geo_en_cours:
                if self.map_markers:
                    self._affiche_msg_monde(
                        f"{len(self._geo_echecs)} adresse(s) n'ont pas pu être localisée(s) "
                        f"({', '.join(self._geo_echecs)}) : service de géolocalisation "
                        "injoignable ou IP non répertoriée.", erreur=True)
                else:
                    self._affiche_msg_monde(
                        "Impossible de joindre le service de géolocalisation (ip-api.com) "
                        "pour situer ton IP publique. Vérifie ta connexion Internet, ou "
                        "qu'un pare-feu/proxy ne bloque pas les requêtes HTTP sortantes "
                        f"depuis ce poste.\nAdresse(s) concernée(s) : {', '.join(self._geo_echecs)}",
                        erreur=True)
            return
        lieu = ", ".join(x for x in (geo.get("ville"), geo.get("pays")) if x) or "lieu inconnu"
        texte = (label or ip) + f"\n{ip}\n{lieu}"
        if geo.get("org"):
            texte += f"\n{geo['org']}"
        marqueur = self.map_widget.set_marker(lat, lon, text=texte)
        self.map_markers.append(marqueur)
        if len(self.map_markers) == 1:
            self.map_widget.set_position(lat, lon)
            self.map_widget.set_zoom(5)
        if not self._geo_en_cours and not self._geo_echecs:
            self._affiche_msg_monde(None)

    # ── Wi-Fi à proximité ─────────────────────────────────────────────────────
    def _build_wifi(self):
        haut = tk.Frame(self.page_wifi, bg=BG)
        haut.pack(fill="x", pady=(0, 8))
        tk.Label(haut, text="Réseaux Wi-Fi captés par la carte réseau de ce poste — exactement "
                 "ce que montre déjà le sélecteur Wi-Fi de l'OS (aucune association, aucun "
                 "déchiffrement).", bg=BG, fg=MUTED, font=(FONT, 10), wraplength=760,
                 justify="left").pack(side="left")
        self.btn_wifi = ttk.Button(haut, text="Scanner le Wi-Fi", style="Accent.TButton",
                                   command=self._scan_wifi_async)
        self.btn_wifi.pack(side="right")
        self.btn_wifi_brut = ttk.Button(haut, text="Voir la sortie brute", style="Ghost.TButton",
                                        command=self._voir_sortie_brute_wifi, state="disabled")
        self.btn_wifi_brut.pack(side="right", padx=(0, 8))
        self._wifi_dernier_brut = ""

        enveloppe = tk.Frame(self.page_wifi, bg=PANEL, highlightbackground=BORDER,
                             highlightthickness=1)
        enveloppe.pack(fill="both", expand=True)
        cols = ("ssid", "bssid", "constructeur", "signal", "canal", "securite")
        self.wifi_tree = ttk.Treeview(enveloppe, columns=cols, show="headings",
                                      selectmode="browse")
        entetes = {"ssid": ("SSID", 200), "bssid": ("BSSID (MAC)", 150),
                   "constructeur": ("CONSTRUCTEUR", 150), "signal": ("SIGNAL", 80),
                   "canal": ("CANAL", 78), "securite": ("SÉCURITÉ", 160)}
        for c in cols:
            self.wifi_tree.heading(c, text=entetes[c][0])
            # minwidth empêche la colonne SSID de disparaître si on réduit la
            # fenêtre ou qu'on tire une bordure de colonne par erreur.
            self.wifi_tree.column(c, width=entetes[c][1], minwidth=70, anchor="w",
                                  stretch=(c in ("ssid", "securite")))
        self.wifi_tree.tag_configure("ouvert", foreground=RISK_COLORS["ÉLEVÉ"])
        self.wifi_tree.tag_configure("faible", foreground=RISK_COLORS["MOYEN"])
        self.wifi_tree.tag_configure("ok", foreground=FG)
        self.wifi_tree.tag_configure("suspect", foreground=RISK_COLORS["CRITIQUE"],
                                     font=(FONT, 10, "bold"))
        sb = ttk.Scrollbar(enveloppe, orient="vertical", command=self.wifi_tree.yview)
        # Barre horizontale : sans elle, sur une fenêtre réduite/un petit écran,
        # les colonnes de droite (ou de gauche selon le défilement) peuvent
        # sortir du cadre sans aucun moyen visuel d'y revenir.
        sbh = ttk.Scrollbar(enveloppe, orient="horizontal", command=self.wifi_tree.xview)
        self.wifi_tree.configure(yscrollcommand=sb.set, xscrollcommand=sbh.set)
        self.wifi_tree.grid(row=0, column=0, sticky="nsew")
        sb.grid(row=0, column=1, sticky="ns")
        sbh.grid(row=1, column=0, sticky="ew")
        enveloppe.rowconfigure(0, weight=1)
        enveloppe.columnconfigure(0, weight=1)

        bas = tk.Frame(self.page_wifi, bg=BG)
        bas.pack(fill="x", pady=(8, 0))
        self.wifi_msg = tk.StringVar(value="Aucun scan effectué pour l'instant.")
        tk.Label(bas, textvariable=self.wifi_msg, bg=BG, fg=MUTED, font=(FONT, 10),
                 wraplength=900, justify="left", anchor="w").pack(fill="x")

    def _wifi_niveau_sec(self, sec):
        sec = (sec or "").strip().lower()
        if not sec or "ouvert" in sec or sec in ("none", "open", "--", "aucun") or "wep" in sec:
            return "ouvert"
        if "wpa3" in sec or "wpa2" in sec:
            return "ok"
        return "faible"

    def _scan_wifi_async(self):
        self.btn_wifi.configure(state="disabled")
        self.wifi_tree.delete(*self.wifi_tree.get_children())
        self.wifi_msg.set("Scan en cours…")
        threading.Thread(target=self._wifi_worker, daemon=True).start()

    def _wifi_worker(self):
        try:
            reseaux, erreur, sortie_brute = scan_wifi()
        except Exception as e:
            reseaux, erreur, sortie_brute = [], f"{type(e).__name__}: {e}", ""
        self.after(0, self._affiche_wifi, reseaux, erreur, sortie_brute)

    def _voir_sortie_brute_wifi(self):
        fen = tk.Toplevel(self)
        fen.title("Sortie brute de l'utilitaire Wi-Fi système")
        fen.configure(bg=PANEL)
        self._centrer_fenetre(fen, 820, 520)
        txt = tk.Text(fen, bg=PANEL, fg=FG, bd=0, highlightthickness=0, padx=14, pady=12,
                     wrap="none", font=(MONO, 9))
        sb = ttk.Scrollbar(fen, orient="vertical", command=txt.yview)
        sbh = ttk.Scrollbar(fen, orient="horizontal", command=txt.xview)
        txt.configure(yscrollcommand=sb.set, xscrollcommand=sbh.set)
        txt.grid(row=0, column=0, sticky="nsew")
        sb.grid(row=0, column=1, sticky="ns")
        sbh.grid(row=1, column=0, sticky="ew")
        fen.rowconfigure(0, weight=1)
        fen.columnconfigure(0, weight=1)
        txt.insert("end", self._wifi_dernier_brut or "(aucune sortie disponible)")
        txt.configure(state="disabled")

    def _affiche_wifi(self, reseaux, erreur, sortie_brute=""):
        self.btn_wifi.configure(state="normal")
        self._wifi_dernier_brut = sortie_brute
        self.btn_wifi_brut.configure(state=("normal" if sortie_brute else "disabled"))
        if erreur and not reseaux:
            self.wifi_msg.set("Échec du scan Wi-Fi : " + erreur)
            return
        if not reseaux:
            self.wifi_msg.set("Aucun réseau Wi-Fi détecté à portée.")
            return
        reseaux = sorted(reseaux, key=lambda r: (r["signal"] is None, -(r["signal"] or -999)))

        # Détection de jumeau / usurpation de SSID : un même nom de réseau annoncé
        # par plusieurs BSSID avec des niveaux de sécurité différents (p. ex. un
        # point d'accès ouvert qui imite un réseau WPA2 connu) est un signe
        # classique d'Evil Twin. On reste purement informatif : aucune action,
        # juste un signalement visuel pour inciter à vérifier.
        par_ssid = {}
        for r in reseaux:
            nom = (r.get("ssid") or "").strip()
            if nom and nom != "(SSID masqué)":
                par_ssid.setdefault(nom, set()).add(self._wifi_niveau_sec(r.get("securite")))
        ssids_suspects = {nom for nom, niveaux in par_ssid.items() if len(niveaux) > 1}

        for r in reseaux:
            nom = (r.get("ssid") or "").strip()
            vendeur = mac_to_vendor(r["bssid"]) if r["bssid"] else ""
            sec = (r.get("securite") or "").strip()
            niveau = self._wifi_niveau_sec(sec)
            tag = {"ouvert": "ouvert", "faible": "faible", "ok": "ok"}[niveau]
            suspect = nom in ssids_suspects
            if suspect:
                tag = "suspect"
            libelle = ("⚠ " + nom) if suspect else (nom or "(SSID masqué)")
            self.wifi_tree.insert("", "end", values=(
                libelle, r["bssid"] or "—", vendeur or "—",
                f"{r['signal']}%" if isinstance(r["signal"], int) and r["signal"] >= 0
                else (str(r["signal"]) if r["signal"] is not None else "—"),
                r.get("canal") or "—", sec or "Ouvert / inconnue"), tags=(tag,))
        n_ouverts = sum(1 for r in reseaux
                       if not (r.get("securite") or "").strip()
                       or "ouvert" in (r.get("securite") or "").lower())
        msg = f"{len(reseaux)} réseau(x) détecté(s)."
        if n_ouverts:
            msg += (f" {n_ouverts} sans sécurité visible (ouvert/WEP) — en rouge : à "
                   "éviter pour s'y connecter, pas forcément anormal pour un réseau public.")
        if ssids_suspects:
            msg += ("\n⚠ Jumeau suspect : " + ", ".join(sorted(ssids_suspects)) +
                   " — le même nom de réseau est annoncé avec des niveaux de sécurité "
                   "différents. Ça peut être un point d'accès qui imite un réseau connu "
                   "(Evil Twin) : vérifie avant de t'y connecter.")
        if erreur:
            msg += " (Note : " + erreur + ")"
        if len(reseaux) <= 1 and "[ColaNet]" in (sortie_brute or ""):
            # Un seul réseau (ou aucun) malgré une analyse active déclenchée :
            # on remonte le conseil concret enregistré par le scanner Windows
            # (cache figé sur le réseau connecté) au lieu de laisser l'usager
            # croire que les autres réseaux sont absents.
            indice = sortie_brute.split("[ColaNet]", 1)[1].strip()
            msg += "\n\n⚠ " + indice
        self.wifi_msg.set(msg)

    # ── Bluetooth ────────────────────────────────────────────────────────────
    def _build_bluetooth(self):
        haut = tk.Frame(self.page_bluetooth, bg=BG)
        haut.pack(fill="x", pady=(0, 8))
        tk.Label(haut, text="Appareils Bluetooth détectés par ton système — casques, "
                 "téléphones, manettes, montres… Aucune connexion n'est établie, "
                 "c'est juste ce que ton poste voit autour de lui.",
                 bg=BG, fg=MUTED, font=(FONT, 10), wraplength=760,
                 justify="left").pack(side="left")
        self.btn_bt = ttk.Button(haut, text="ᛒ  Scanner le Bluetooth",
                                 style="Accent.TButton",
                                 command=self._scan_bt_async)
        self.btn_bt.pack(side="right")
        self.btn_bt_test = ttk.Button(haut, text="🛡 Tester la sécurité",
                                      style="Ghost.TButton",
                                      command=self._bt_tester_securite)
        self.btn_bt_test.pack(side="right", padx=(0, 8))
        enveloppe = tk.Frame(self.page_bluetooth, bg=PANEL,
                             highlightbackground=BORDER, highlightthickness=1)
        enveloppe.pack(fill="both", expand=True)
        cols = ("nom", "adresse", "constructeur", "securite", "etat")
        self.bt_tree = ttk.Treeview(enveloppe, columns=cols, show="headings",
                                    selectmode="browse")
        entetes = {"nom": ("APPAREIL", 280), "adresse": ("ADRESSE", 170),
                   "constructeur": ("CONSTRUCTEUR", 180),
                   "securite": ("SÉCURITÉ", 260), "etat": ("ÉTAT", 90)}
        for c in cols:
            self.bt_tree.heading(c, text=entetes[c][0])
            self.bt_tree.column(c, width=entetes[c][1], minwidth=80, anchor="w",
                                stretch=(c == "nom"))
        self.bt_tree.tag_configure("ok", foreground=RISK_COLORS["FAIBLE"])
        self.bt_tree.tag_configure("attention", foreground=RISK_COLORS["MOYEN"])
        sb = ttk.Scrollbar(enveloppe, orient="vertical", command=self.bt_tree.yview)
        sbh = ttk.Scrollbar(enveloppe, orient="horizontal", command=self.bt_tree.xview)
        self.bt_tree.configure(yscrollcommand=sb.set, xscrollcommand=sbh.set)
        self.bt_tree.grid(row=0, column=0, sticky="nsew")
        sb.grid(row=0, column=1, sticky="ns")
        sbh.grid(row=1, column=0, sticky="ew")
        enveloppe.rowconfigure(0, weight=1)
        enveloppe.columnconfigure(0, weight=1)
        bas = tk.Frame(self.page_bluetooth, bg=BG)
        bas.pack(fill="x", pady=(8, 0))
        self.bt_msg = tk.StringVar(
            value="Aucun scan effectué pour l'instant. Pense à activer le "
                  "Bluetooth de ton poste.")
        tk.Label(bas, textvariable=self.bt_msg, bg=BG, fg=MUTED, font=(FONT, 10),
                 wraplength=900, justify="left", anchor="w").pack(fill="x")

    def _bt_securite(self, nom):
        """Type d'appareil et niveau d'attention d'après son nom/service."""
        n = nom.lower()
        if any(k in n for k in ("keyboard", "clavier", "hid", "mouse", "souris")):
            return "⚠ Saisie — vérifie que c'est le tien", "attention"
        if any(k in n for k in ("nap", "réseau personnel", "reseau personnel",
                                "pan", "network")):
            return "⚠ Réseau Bluetooth", "attention"
        if any(k in n for k in ("avrcp", "a2dp", "audio", "casque", "headset",
                                "speaker", "enceinte", "sound")):
            return "✅ Audio", "ok"
        if any(k in n for k in ("énumérateur", "enumerator", "num,rateur",
                                "mediatek", "intel", "qualcomm", "rfcomm",
                                "protocole", "protocol", "adaptateur",
                                "adapter", "radio")):
            return "ℹ Composant de ton PC", ""
        if any(k in n for k in ("profil", "profile", "service", "attribut",
                                "attribute", "gatt", "le ")) or n.endswith(" le"):
            return "ℹ Service Bluetooth", ""
        if any(k in n for k in ("watch", "montre", "band")):
            return "✅ Montre / bracelet", "ok"
        if any(k in n for k in ("phone", "téléphone", "galaxy", "iphone",
                                "pixel", "xiaomi", "redmi")):
            return "✅ Téléphone", "ok"
        return "ℹ Appareil appairé/détecté", ""

    def _bt_tester_securite(self):
        lignes = [self.bt_tree.item(i, "values")
                  for i in self.bt_tree.get_children()]
        if not lignes:
            self.bt_msg.set("Lance d'abord un scan Bluetooth, puis le test "
                            "de sécurité.")
            return
        noms = [l[0].lower() for l in lignes]
        resultats = []
        for nom, adresse, _vend, _secu, etat in lignes:
            constats, note = [], 100
            secu, niveau = self._bt_securite(nom)
            if niveau == "attention":
                constats.append(secu)
                note -= 30
            # Adresse aléatoire/privée : bit local du 1er octet
            try:
                premier = int(adresse.split(":")[0], 16)
                if premier & 0x02:
                    constats.append("adresse aléatoire (vie privée, normal "
                                    "pour un téléphone/montre)")
                if premier & 0x01:
                    constats.append("⚠ adresse de groupe/multicast inhabituelle")
                    note -= 20
            except (ValueError, IndexError):
                if adresse not in ("—", ""):
                    constats.append("adresse illisible")
                    note -= 10
            if noms.count(nom.lower()) > 1:
                constats.append("⚠ nom en double — possible imitation")
                note -= 25
            if nom.lower() in ("bluetooth device", "unknown", "inconnu") or \
                    len(nom.strip()) <= 3:
                constats.append("⚠ nom générique, appareil non identifié")
                note -= 15
            if etat.lower() not in ("ok", "connected", "connecté", "détecté"):
                constats.append(f"état inhabituel : {etat}")
                note -= 10
            resultats.append((nom, max(0, note), constats))
        # Mise à jour de la colonne Sécurité avec la note
        for item, (nom, note, constats) in zip(
                self.bt_tree.get_children(), resultats):
            valeurs = list(self.bt_tree.item(item, "values"))
            valeurs[3] = f"{note}/100" + ((" · " + " ; ".join(constats))
                                         if constats else " · ✅ rien à signaler")
            tag = "attention" if note < 80 else "ok"
            self.bt_tree.item(item, values=valeurs, tags=(tag,))
        moyenne = sum(n for _nom, n, _c in resultats) // len(resultats)
        alertes = sum(1 for _nom, n, _c in resultats if n < 80)
        self.bt_msg.set(
            f"🛡 Test terminé : note moyenne {moyenne}/100 sur "
            f"{len(resultats)} appareil(s), {alertes} à vérifier. "
            "Un clavier/souris inconnu ou un nom en double mérite un coup "
            "d'œil dans les paramètres Bluetooth de Windows.")

    def _scan_bt_async(self):
        self.btn_bt.configure(state="disabled")
        self.bt_tree.delete(*self.bt_tree.get_children())
        self.bt_msg.set("Scan Bluetooth en cours…")
        threading.Thread(target=self._bt_worker, daemon=True).start()

    def _bt_worker(self):
        try:
            appareils, erreur, _brut = scan_bluetooth()
        except Exception as e:
            appareils, erreur = [], f"{type(e).__name__}: {e}"
        self.after(0, self._affiche_bt, appareils, erreur)

    def _affiche_bt(self, appareils, erreur):
        self.btn_bt.configure(state="normal")
        if erreur and not appareils:
            self.bt_msg.set("Échec du scan Bluetooth : " + erreur)
            return
        if not appareils:
            self.bt_msg.set("Aucun appareil Bluetooth détecté. Vérifie que le "
                            "Bluetooth de ton poste est activé et qu'un appareil "
                            "est à proximité (ou déjà appairé).")
            return
        for a in sorted(appareils, key=lambda x: x["nom"].lower()):
            vendeur = mac_to_vendor(a["adresse"]) if a["adresse"] else ""
            etat = a["etat"] or "détecté"
            secu, niveau = self._bt_securite(a["nom"])
            tag = niveau if niveau in ("ok", "attention") else (
                "ok" if etat.lower() in ("ok", "connected", "connecté") else "")
            self.bt_tree.insert("", "end", values=(
                a["nom"], a["adresse"] or "—", vendeur or "—", secu, etat),
                tags=(tag,) if tag else ())
        self.bt_msg.set(f"{len(appareils)} appareil(s) Bluetooth détecté(s) "
                        "par ton système.")

    # ── Sécurité du poste ────────────────────────────────────────────────────
    # ── Limiteur façon NetLimiter ────────────────────────────────────────

    @staticmethod
    def _limiteur_qui(ip):
        """Explique une adresse distante en langage simple."""
        try:
            adresse = ipaddress.ip_address(ip)
        except ValueError:
            return ip
        if adresse.is_loopback:
            return f"{ip} · ton PC"
        if adresse.is_private:
            return f"{ip} · local"
        return ip

    @staticmethod
    def _limiteur_service(nom_hote):
        n = (nom_hote or "").lower()
        for cle, libelle in (
                ("discord", "Discord"), ("cloudflare", "Cloudflare"),
                ("google", "Google"), ("youtube", "YouTube"),
                ("microsoft", "Microsoft"), ("windows", "Microsoft"),
                ("amazonaws", "Amazon AWS"), ("amazon", "Amazon"),
                ("facebook", "Meta"), ("instagram", "Meta"),
                ("steam", "Steam"), ("valve", "Steam"),
                ("twitch", "Twitch"), ("spotify", "Spotify"),
                ("netflix", "Netflix"), ("apple", "Apple"),
                ("github", "GitHub"), ("twingate", "Twingate"),
                ("akamai", "Akamai"), ("fastly", "Fastly")):
            if cle in n:
                return libelle
        return ""

    def _build_limiteur(self):
        # Barre d'outils façon NetLimiter
        barre = tk.Frame(self.page_limiteur, bg=PANEL, highlightthickness=1,
                         highlightbackground=BORDER)
        barre.pack(fill="x", padx=4, pady=(4, 10))
        for texte, commande in (
                ("↻  Rafraîchir", self._limiteur_rafraichir),
                ("🚦  Limiter…", self._limiteur_limiter),
                ("⛔  Bloquer", self._limiteur_bloquer),
                ("✅  Débloquer", self._limiteur_retirer),
                ("🧹  Tout retirer", self._limiteur_tout_retirer),
                ("📄  Exporter en PDF", self._limiteur_exporter_pdf)):
            ttk.Button(barre, text=texte, style="Petit.TButton",
                       command=commande).pack(side="left", padx=6, pady=8)
        self.limiteur_recherche = tk.StringVar()
        champ = ttk.Entry(barre, textvariable=self.limiteur_recherche,
                          width=24)
        champ.pack(side="right", padx=(4, 10), pady=8)
        tk.Label(barre, bg=PANEL, fg=MUTED, font=(FONT, 9),
                 text="🔍 Rechercher").pack(side="right")
        self.limiteur_recherche.trace_add(
            "write", lambda *_: self._limiteur_filtrer())
        # Grandes cartes de débit
        cartes = tk.Frame(self.page_limiteur, bg=BG)
        cartes.pack(fill="x", padx=4, pady=(0, 10))
        self.limiteur_cartes = {}
        for cle, titre, couleur in (
                ("desc", "⬇  DESCENDANT", ACCENT),
                ("mont", "⬆  MONTANT", "#2ee66b"),
                ("total", "Σ  TOTAL SESSION", FG),
                ("apps", "📱  APPLICATIONS", FG)):
            carte = tk.Frame(cartes, bg=PANEL, highlightthickness=1,
                             highlightbackground=BORDER)
            carte.pack(side="left", fill="both", expand=True, padx=(0, 8))
            tk.Label(carte, bg=PANEL, fg=MUTED, font=(FONT, 9, "bold"),
                     text=titre).pack(anchor="w", padx=14, pady=(10, 0))
            valeur = tk.Label(carte, bg=PANEL, fg=couleur,
                              font=(FONT, 22, "bold"), text="—")
            valeur.pack(anchor="w", padx=14, pady=(2, 10))
            self.limiteur_cartes[cle] = valeur
        self.limiteur_debit = self.limiteur_cartes["desc"]
        # Graphique principal
        cadre_graph = tk.Frame(self.page_limiteur, bg=PANEL,
                               highlightthickness=1, highlightbackground=BORDER)
        cadre_graph.pack(fill="x", padx=4, pady=(0, 10))
        tk.Label(cadre_graph, bg=PANEL, fg=MUTED, font=(FONT, 9, "bold"),
                 text="📈  TRAFIC EN DIRECT").pack(anchor="w", padx=14, pady=(8, 0))
        self.limiteur_courbe = tk.Canvas(cadre_graph, bg=PANEL, height=190,
                                         highlightthickness=0)
        self.limiteur_courbe.pack(fill="x", padx=6, pady=(2, 8))
        # Liste à gauche + Aperçu à droite, comme NetLimiter
        split = tk.Frame(self.page_limiteur, bg=BG)
        split.pack(fill="both", expand=True, padx=4)
        enveloppe = tk.Frame(split, bg=PANEL, highlightthickness=1,
                             highlightbackground=BORDER)
        enveloppe.pack(side="left", fill="both", expand=True, padx=(0, 8))
        apercu = tk.Frame(split, bg=PANEL, highlightthickness=1,
                          highlightbackground=BORDER, width=300)
        apercu.pack(side="right", fill="y")
        apercu.pack_propagate(False)
        tk.Label(apercu, bg=PANEL, fg=MUTED, font=(FONT, 9, "bold"),
                 text="APERÇU").pack(anchor="w", padx=14, pady=(10, 0))
        self.limiteur_apercu_nom = tk.Label(
            apercu, bg=PANEL, fg=ACCENT, font=(FONT, 15, "bold"),
            text="Clique une application", wraplength=270, justify="left")
        self.limiteur_apercu_nom.pack(anchor="w", padx=14, pady=(2, 8))
        self.limiteur_apercu_infos = tk.Label(
            apercu, bg=PANEL, fg=FG, font=(FONT, 10), justify="left",
            wraplength=270, text="Ses règles s'afficheront ici.")
        self.limiteur_apercu_infos.pack(anchor="w", padx=14)
        self.limiteur_apercu_chemin = tk.Label(
            apercu, bg=PANEL, fg=MUTED, font=(FONT, 8), justify="left",
            wraplength=270, text="")
        self.limiteur_apercu_chemin.pack(anchor="w", padx=14, pady=(6, 0))
        tk.Label(apercu, bg=PANEL, fg=MUTED, font=(FONT, 9, "bold"),
                 text="PROPRIÉTÉS DE L'APPLICATION").pack(
                     anchor="w", padx=14, pady=(12, 4))
        self.limiteur_apercu_props = tk.Label(
            apercu, bg=PANEL, fg=FG, font=(FONT, 9), justify="left",
            wraplength=270, text="—")
        self.limiteur_apercu_props.pack(anchor="w", padx=14)
        tk.Label(apercu, bg=PANEL, fg=MUTED, font=(FONT, 9, "bold"),
                 text="RÈGLES  ·  Entrant / Sortant").pack(anchor="w", padx=14, pady=(14, 4))
        for texte, commande in (
                ("🚦  Limiter le débit…", self._limiteur_limiter),
                ("⛔  Bloquer (pare-feu)", self._limiteur_bloquer),
                ("✅  Retirer la règle", self._limiteur_retirer)):
            ttk.Button(apercu, text=texte, style="Petit.TButton",
                       command=commande).pack(anchor="w", padx=14, pady=3)
        tk.Label(apercu, bg=PANEL, fg=MUTED, font=(FONT, 9),
                 wraplength=270, justify="left",
                 text="Limiter / Bloquer demandent de lancer ColaNet "
                      "en administrateur.").pack(anchor="w", padx=14,
                                                  pady=(12, 0))
        cols = ("app", "pid", "connexions", "distants", "limite", "etat")
        self.limiteur_table = ttk.Treeview(enveloppe, columns=cols,
                                           show="headings", height=12)
        for cle, titre, largeur in (("app", "APPLICATION", 190),
                                    ("pid", "PID", 70),
                                    ("connexions", "CONNEXIONS", 110),
                                    ("distants", "CONNECTÉ À (QUI C'EST)", 300),
                                    ("limite", "LIMITE", 120),
                                    ("etat", "ÉTAT", 130)):
            self.limiteur_table.heading(cle, text=titre)
            self.limiteur_table.column(cle, width=largeur,
                                       stretch=(cle == "distants"))
        self.limiteur_table.pack(fill="both", expand=True)
        self.limiteur_table.bind("<<TreeviewSelect>>",
                                 self._limiteur_selection_apercu)
        self._limiteur_lignes = []
        self.limiteur_statut = tk.Label(self.page_limiteur, bg=BG, fg=MUTED,
                                        font=(FONT, 10), justify="left")
        self.limiteur_statut.pack(anchor="w", padx=4, pady=(8, 4))
        self._limiteur_historique = []
        self._limiteur_dernier = None
        self._limiteur_apps = {}
        self._limiteur_total_session = [0, 0]
        self.after(600, self._limiteur_boucle)
        self.after(900, self._limiteur_rafraichir)


    def _limiteur_filtrer(self):
        terme = self.limiteur_recherche.get().strip().lower()
        for iid, nom in getattr(self, "_limiteur_lignes", []):
            visible = not terme or terme in nom.lower()
            if visible:
                self.limiteur_table.reattach(iid, "", "end")
            else:
                self.limiteur_table.detach(iid)

    def _limiteur_selection_apercu(self, _evenement=None):
        sel = self.limiteur_table.selection()
        if not sel:
            return
        valeurs = self.limiteur_table.item(sel[0], "values")
        if len(valeurs) < 6:
            return
        nom, pid, connexions, connecte, limite, etat = valeurs
        self.limiteur_apercu_nom.configure(text=nom)
        self.limiteur_apercu_infos.configure(text=(
            f"Connexions : {connexions}\n"
            f"Connecté à : {connecte or '—'}\n"
            f"Pare-feu : {'⛔ bloqué' if 'bloqué' in etat else 'non réglé'}\n"
            f"Limiteur : {limite if limite != '—' else 'non réglé'}\n"
            f"État : {etat}"))
        chemin = (self._limiteur_apps.get(sel[0]) or {}).get("chemin", "")
        self.limiteur_apercu_chemin.configure(text=chemin or "")
        self.limiteur_apercu_props.configure(text="Lecture des propriétés…")
        if chemin and sys.platform == "win32":
            def travail():
                ps = ("$f = Get-Item -LiteralPath '" +
                      chemin.replace("'", "''") +
                      "' -ErrorAction SilentlyContinue; "
                      "if ($f) { $v = $f.VersionInfo; "
                      "\"$($v.ProductName)|$($v.FileVersion)|"
                      "$($v.CompanyName)|$($v.FileDescription)\" }; "
                      "$sig = Get-AuthenticodeSignature -LiteralPath '" +
                      chemin.replace("'", "''") +
                      "' -ErrorAction SilentlyContinue; "
                      "if ($sig) { \"SIG|$($sig.Status)|"
                      "$($sig.SignerCertificate.Subject)\" }")
                sortie = _ps(ps) or ""
                produit = version = societe = description = ""
                signature = "inconnue"
                for ligne in sortie.splitlines():
                    if ligne.startswith("SIG|"):
                        morceaux = ligne.split("|", 2)
                        signature = morceaux[1] if len(morceaux) > 1 else ""
                        if len(morceaux) > 2 and morceaux[2].strip():
                            signature += " — " + morceaux[2].strip()[:80]
                    elif "|" in ligne:
                        morceaux = ligne.split("|")
                        produit = morceaux[0].strip()
                        version = morceaux[1].strip() if len(morceaux) > 1 else ""
                        societe = morceaux[2].strip() if len(morceaux) > 2 else ""
                        description = (morceaux[3].strip()
                                       if len(morceaux) > 3 else "")
                texte = (f"Nom : {nom}\n"
                         f"Produit : {produit or '—'}\n"
                         f"Version : {version or '—'}\n"
                         f"Société : {societe or '—'}\n"
                         f"Description : {description or '—'}\n"
                         f"Signature : {signature}")
                self.after(0, lambda: self.limiteur_apercu_props.configure(
                    text=texte))
            threading.Thread(target=travail, daemon=True).start()
        else:
            self.limiteur_apercu_props.configure(
                text=f"Nom : {nom}\nChemin : {chemin or 'inconnu'}")


    def _limiteur_exporter_pdf(self):
        lignes = []
        for iid in self.limiteur_table.get_children():
            valeurs = self.limiteur_table.item(iid, "values")
            if len(valeurs) >= 6:
                lignes.append(valeurs)
        chemin = filedialog.asksaveasfilename(
            title="Exporter le Limiteur en PDF",
            defaultextension=".pdf",
            initialfile="ColaNet_Limiteur.pdf",
            filetypes=[("PDF", "*.pdf")])
        if not chemin:
            return
        try:
            from reportlab.lib.pagesizes import A4
            from reportlab.lib.units import mm
            from reportlab.pdfgen import canvas as pdfcanvas
            def couleur(hexa):
                hexa = hexa.lstrip("#")
                return tuple(int(hexa[i:i + 2], 16) / 255 for i in (0, 2, 4))
            c = pdfcanvas.Canvas(chemin, pagesize=A4)
            largeur, hauteur = A4
            c.setFillColorRGB(*couleur(BG))
            c.rect(0, 0, largeur, hauteur, stroke=0, fill=1)
            c.setFillColorRGB(*couleur(ACCENT))
            c.rect(0, hauteur - 18 * mm, largeur, 18 * mm, stroke=0, fill=1)
            c.setFillColorRGB(*couleur(texte_sur_couleur(ACCENT)))
            c.setFont("Helvetica-Bold", 18)
            c.drawString(15 * mm, hauteur - 12 * mm,
                         "ColaNet — Limiteur (NetLimiter)")
            c.setFont("Helvetica", 10)
            c.drawRightString(largeur - 15 * mm, hauteur - 12 * mm,
                              time.strftime("%d/%m/%Y %H:%M"))
            y = hauteur - 30 * mm
            c.setFillColorRGB(*couleur(FG))
            c.setFont("Helvetica-Bold", 13)
            c.drawString(15 * mm, y, "Débit en direct")
            y -= 8 * mm
            c.setFont("Helvetica", 11)
            for libelle, cle in (("Descendant", "desc"),
                                 ("Montant", "mont"),
                                 ("Total session", "total"),
                                 ("Applications", "apps")):
                valeur = self.limiteur_cartes[cle].cget("text")
                c.drawString(15 * mm, y, f"{libelle} : {valeur}")
                y -= 6 * mm
            # graphique
            histo = list(self._limiteur_historique)
            if len(histo) >= 2:
                y -= 4 * mm
                gx, gy, gw, gh = 15 * mm, y - 45 * mm, largeur - 30 * mm, 45 * mm
                c.setFillColorRGB(*couleur(PANEL))
                c.roundRect(gx, gy, gw, gh, 4 * mm, stroke=0, fill=1)
                maxi = max(10240, max(max(d, m) for d, m in histo) * 1.15)
                for index, teinte in ((0, ACCENT), (1, "#2ee66b")):
                    c.setStrokeColorRGB(*couleur(teinte))
                    c.setLineWidth(1.6)
                    chemin_pdf = c.beginPath()
                    for i, valeurs in enumerate(histo):
                        x = gx + gw * i / max(1, len(histo) - 1)
                        yy = gy + 4 * mm + (gh - 8 * mm) * valeurs[index] / maxi
                        chemin_pdf.moveTo(x, yy) if i == 0 else \
                            chemin_pdf.lineTo(x, yy)
                    c.drawPath(chemin_pdf, stroke=1, fill=0)
                y = gy - 10 * mm
            c.setFillColorRGB(*couleur(FG))
            c.setFont("Helvetica-Bold", 13)
            c.drawString(15 * mm, y, f"Applications ({len(lignes)})")
            y -= 8 * mm
            c.setFont("Helvetica", 9)
            for nom, pid, connexions, connecte, limite, etat in lignes:
                if y < 18 * mm:
                    c.showPage()
                    c.setFillColorRGB(*couleur(BG))
                    c.rect(0, 0, largeur, hauteur, stroke=0, fill=1)
                    c.setFillColorRGB(*couleur(FG))
                    c.setFont("Helvetica", 9)
                    y = hauteur - 18 * mm
                c.setFont("Helvetica-Bold", 9)
                c.drawString(15 * mm, y, str(nom)[:34])
                c.setFont("Helvetica", 9)
                c.drawString(75 * mm, y, f"{connexions} connexion(s)")
                c.drawString(115 * mm, y, f"Limite : {limite}")
                c.drawString(155 * mm, y, str(etat))
                y -= 5 * mm
                c.setFillColorRGB(*couleur(MUTED))
                c.drawString(18 * mm, y, str(connecte)[:95])
                c.setFillColorRGB(*couleur(FG))
                y -= 7 * mm
            c.setFillColorRGB(*couleur(MUTED))
            c.setFont("Helvetica-Oblique", 8)
            c.drawString(15 * mm, 12 * mm,
                         "Généré par ColaNet — audit défensif, "
                         "données conservées localement.")
            c.showPage()
            c.save()
            self.limiteur_statut.configure(
                text=f"📄 PDF exporté : {chemin}")
        except Exception as exc:
            self.limiteur_statut.configure(
                text=f"Export PDF impossible : {exc}")

    def _limiteur_boucle(self):
        try:
            compteurs = compteurs_reseau()
            maintenant = time.monotonic()
            if compteurs and self._limiteur_dernier:
                rx0, tx0, t0 = self._limiteur_dernier
                dt = max(0.1, maintenant - t0)
                desc = max(0, compteurs[0] - rx0) / dt
                mont = max(0, compteurs[1] - tx0) / dt
                self._limiteur_historique.append((desc, mont))
                self._limiteur_historique = self._limiteur_historique[-60:]
                if getattr(self, "_page_current", "") == "limiteur":
                    self._limiteur_total_session[0] += desc
                    self._limiteur_total_session[1] += mont
                    total = sum(self._limiteur_total_session) / 1048576
                    self.limiteur_cartes["desc"].configure(
                        text=f"{desc / 1024:.0f} Ko/s")
                    self.limiteur_cartes["mont"].configure(
                        text=f"{mont / 1024:.0f} Ko/s")
                    self.limiteur_cartes["total"].configure(
                        text=f"{total:.1f} Mo")
                    self._limiteur_dessiner()
            if compteurs:
                self._limiteur_dernier = (compteurs[0], compteurs[1], maintenant)
        except Exception:
            pass
        sur_page = getattr(self, "_page_current", "") == "limiteur"
        self.after(1000 if sur_page else 4000, self._limiteur_boucle)

    def _limiteur_dessiner(self):
        c = self.limiteur_courbe
        c.delete("all")
        w = max(50, c.winfo_width()); h = 190
        histo = self._limiteur_historique
        if len(histo) < 2:
            c.create_text(w // 2, h // 2, fill=MUTED, font=(FONT, 11),
                          text="Mesure du débit… bouge un peu sur Internet "
                               "et la courbe apparaît")
            return
        maxi = max(10240, max(max(d, m) for d, m in histo) * 1.15)
        # grille horizontale + échelle
        for i in range(5):
            y = h - 18 - (h - 36) * i / 4
            c.create_line(52, y, w - 14, y, fill=BORDER, dash=(2, 4))
            valeur = maxi * i / 4 / 1024
            c.create_text(46, y, anchor="e", fill=MUTED, font=(FONT, 8),
                          text=f"{valeur:.0f}")
        c.create_text(46, 8, anchor="e", fill=MUTED, font=(FONT, 8),
                      text="Ko/s")
        # zones remplies puis courbes, descendant puis montant
        for index, couleur in ((0, ACCENT), (1, "#2ee66b")):
            points = []
            for i, valeurs in enumerate(histo):
                x = 52 + (w - 66) * i / max(1, len(histo) - 1)
                y = h - 18 - (h - 36) * valeurs[index] / maxi
                points += [x, y]
            zone = [52, h - 18] + points + [points[-2], h - 18]
            c.create_polygon(*zone, fill=couleur, stipple="gray25", outline="")
            c.create_line(*points, fill=couleur, width=3, smooth=True,
                          capstyle="round", joinstyle="round")
            # point lumineux sur la valeur actuelle
            x, y = points[-2], points[-1]
            c.create_oval(x - 9, y - 9, x + 9, y + 9, fill=couleur,
                          stipple="gray50", outline="")
            c.create_oval(x - 4, y - 4, x + 4, y + 4, fill="#ffffff",
                          outline=couleur, width=2)
        desc, mont = histo[-1]
        c.create_text(58, 14, anchor="w", fill=ACCENT, font=(FONT, 10, "bold"),
                      text=f"⬇ {desc / 1024:.0f} Ko/s")
        c.create_text(190, 14, anchor="w", fill="#2ee66b",
                      font=(FONT, 10, "bold"),
                      text=f"⬆ {mont / 1024:.0f} Ko/s")

    def _limiteur_rafraichir(self):
        self.limiteur_statut.configure(text="Lecture des applications connectées…")
        def travail():
            apps = {}
            try:
                for ligne in _connexions_actives():
                    m = re.search(r"PID (\d+)", ligne.get("info", ""))
                    if not m:
                        continue
                    pid = m.group(1)
                    entree = apps.setdefault(pid, {"connexions": 0, "distants": set()})
                    entree["connexions"] += 1
                    dst = ligne.get("dst", "").rsplit(":", 1)[0].strip("[]")
                    if dst and dst not in ("0.0.0.0", "*", "::"):
                        entree["distants"].add(dst)
            except Exception:
                pass
            noms = {}
            if sys.platform == "win32" and apps:
                sortie = _ps("Get-Process | ForEach-Object { "
                             "\"$($_.Id)|$($_.ProcessName)|$($_.Path)\" }")
                for ligne in (sortie or "").splitlines():
                    morceaux = ligne.split("|")
                    if len(morceaux) >= 2:
                        noms[morceaux[0].strip()] = (
                            morceaux[1].strip(),
                            morceaux[2].strip() if len(morceaux) > 2 else "")
            limitations = {}
            if sys.platform == "win32":
                sortie = _ps("Get-NetQosPolicy -ErrorAction SilentlyContinue | "
                             "Where-Object { $_.Name -like 'ColaNet-*' } | "
                             "ForEach-Object { \"$($_.Name)|$($_.ThrottleRateActionBitsPerSecond)\" }")
                for ligne in (sortie or "").splitlines():
                    if "|" in ligne:
                        nom, debit = ligne.split("|", 1)
                        limitations[nom.strip()] = debit.strip()
                sortie = _ps("Get-NetFirewallRule -DisplayName 'ColaNet-*' "
                             "-ErrorAction SilentlyContinue | "
                             "ForEach-Object { $_.DisplayName }")
                for ligne in (sortie or "").splitlines():
                    if ligne.strip():
                        limitations[ligne.strip()] = "bloqué"
            # Résolution des noms d'hôte EN PARALLÈLE avec délai maximum :
            # une adresse lente ne doit jamais bloquer la liste.
            from concurrent.futures import ThreadPoolExecutor, as_completed
            def _publique(ip):
                try:
                    return not ipaddress.ip_address(ip).is_private
                except ValueError:
                    return False
            ips_publiques = sorted({ip for entree in apps.values()
                                    for ip in entree["distants"]
                                    if _publique(ip)})
            cache = getattr(self, "_limiteur_cache_hotes", None)
            if cache is None:
                cache = self._limiteur_cache_hotes = {}
            hotes = {ip: cache[ip] for ip in ips_publiques if ip in cache}
            ips_publiques = [ip for ip in ips_publiques if ip not in cache]
            if ips_publiques:
                def _resoudre(ip):
                    try:
                        return ip, socket.gethostbyaddr(ip)[0]
                    except Exception:
                        return ip, ""
                pool = ThreadPoolExecutor(max_workers=16)
                futurs = [pool.submit(_resoudre, ip)
                          for ip in ips_publiques[:80]]
                try:
                    for futur in as_completed(futurs, timeout=3):
                        try:
                            ip, hote = futur.result()
                            cache[ip] = hote
                            if hote:
                                hotes[ip] = hote
                        except Exception:
                            pass
                except Exception:
                    pass
                pool.shutdown(wait=False)
            for entree in apps.values():
                expliquees = []
                for ip in sorted(entree["distants"])[:4]:
                    texte = self._limiteur_qui(ip)
                    hote = hotes.get(ip, "")
                    if hote:
                        texte += f" — {self._limiteur_service(hote) or hote}"
                    expliquees.append(texte)
                entree["expliquees"] = expliquees
            self.after(0, self._limiteur_afficher, apps, noms, limitations)
        threading.Thread(target=travail, daemon=True).start()

    def _limiteur_afficher(self, apps, noms, limitations):
        self._limiteur_apps = {}
        for item in self.limiteur_table.get_children():
            self.limiteur_table.delete(item)
        lignes = []
        for pid, entree in apps.items():
            nom, chemin = noms.get(pid, (f"PID {pid}", ""))
            etat = ""
            for cle, valeur in limitations.items():
                if nom.lower() in cle.lower():
                    etat = "⛔ bloqué" if valeur == "bloqué" else \
                        f"🚦 {int(valeur) // 8000} Ko/s" if valeur.isdigit() else valeur
            lignes.append((nom, pid, entree, chemin, etat))
        lignes.sort(key=lambda l: -l[2]["connexions"])
        for nom, pid, entree, chemin, etat in lignes[:80]:
            limite = etat.replace("🚦 ", "") if etat.startswith("🚦") else "—"
            etat_txt = "⛔ bloqué" if etat.startswith("⛔") else \
                ("🚦 limitée" if limite != "—" else "libre")
            iid = self.limiteur_table.insert(
                "", "end", values=(nom, pid, entree["connexions"],
                                   "  ·  ".join(entree.get("expliquees") or
                                                sorted(entree["distants"])[:4]),
                                   limite, etat_txt))
            self._limiteur_apps[iid] = {"nom": nom, "pid": pid, "chemin": chemin}
        self.limiteur_cartes["apps"].configure(text=str(len(lignes)))
        self.limiteur_statut.configure(
            text=f"{len(lignes)} application(s) avec des connexions. "
                 "Sélectionne une ligne puis Limiter ou Bloquer.")

    def _limiteur_selection(self):
        selection = self.limiteur_table.selection()
        if not selection:
            self.limiteur_statut.configure(
                text="Sélectionne d'abord une application dans la liste.")
            return None
        return self._limiteur_apps.get(selection[0])

    def _limiteur_ps_admin(self, commande, succes):
        if sys.platform != "win32":
            self.limiteur_statut.configure(
                text="Limiter/bloquer : Windows uniquement pour l'instant.")
            return
        def travail():
            sortie = _ps(commande + "; if ($?) { 'OK' } else { 'ECHEC' }")
            ok = "OK" in (sortie or "")
            self.after(0, lambda: (
                self.limiteur_statut.configure(text=succes if ok else
                    "Échec : lance ColaNet en administrateur "
                    "(clic droit sur l'exe → Exécuter en tant qu'administrateur)."),
                self._limiteur_rafraichir()))
        threading.Thread(target=travail, daemon=True).start()

    def _limiteur_limiter(self):
        app = self._limiteur_selection()
        if not app:
            return
        from tkinter import simpledialog
        debit = simpledialog.askinteger(
            "Limiter " + app["nom"],
            "Débit maximum en Ko/s (montant, règle QoS Windows) :",
            initialvalue=100, minvalue=1, maxvalue=1000000, parent=self)
        if not debit:
            return
        nom_regle = "ColaNet-" + re.sub(r"[^A-Za-z0-9_-]", "", app["nom"])
        cible = (f"-AppPathNameMatchCondition '{app['chemin']}'"
                 if app["chemin"] else "")
        self._limiteur_ps_admin(
            f"Remove-NetQosPolicy -Name '{nom_regle}' -Confirm:$false "
            f"-ErrorAction SilentlyContinue; "
            f"New-NetQosPolicy -Name '{nom_regle}' {cible} "
            f"-ThrottleRateActionBitsPerSecond {debit * 8000}",
            f"🚦 {app['nom']} limitée à {debit} Ko/s (montant).")

    def _limiteur_bloquer(self):
        app = self._limiteur_selection()
        if not app:
            return
        if not app["chemin"]:
            self.limiteur_statut.configure(
                text="Chemin de l'application introuvable, blocage impossible.")
            return
        nom_regle = "ColaNet-" + re.sub(r"[^A-Za-z0-9_-]", "", app["nom"])
        self._limiteur_ps_admin(
            f"Remove-NetFirewallRule -DisplayName '{nom_regle}' "
            f"-ErrorAction SilentlyContinue; "
            f"New-NetFirewallRule -DisplayName '{nom_regle}' "
            f"-Direction Outbound -Program '{app['chemin']}' -Action Block",
            f"⛔ {app['nom']} bloquée par le pare-feu Windows.")

    def _limiteur_retirer(self):
        app = self._limiteur_selection()
        if not app:
            return
        nom_regle = "ColaNet-" + re.sub(r"[^A-Za-z0-9_-]", "", app["nom"])
        self._limiteur_ps_admin(
            f"Remove-NetQosPolicy -Name '{nom_regle}' -Confirm:$false "
            f"-ErrorAction SilentlyContinue; "
            f"Remove-NetFirewallRule -DisplayName '{nom_regle}' "
            f"-ErrorAction SilentlyContinue; $true",
            f"✅ Limites retirées pour {app['nom']}.")

    def _limiteur_tout_retirer(self):
        self._limiteur_ps_admin(
            "Get-NetQosPolicy -ErrorAction SilentlyContinue | "
            "Where-Object { $_.Name -like 'ColaNet-*' } | "
            "Remove-NetQosPolicy -Confirm:$false; "
            "Remove-NetFirewallRule -DisplayName 'ColaNet-*' "
            "-ErrorAction SilentlyContinue; $true",
            "🧹 Toutes les limites ColaNet ont été retirées.")


    def _build_securite(self):
        haut = tk.Frame(self.page_securite, bg=BG)
        haut.pack(fill="x", pady=(0, 8))
        tk.Label(haut, text="Vérifications de sécurité de TON poste : pare-feu, "
                 "antivirus, bureau à distance, vieux protocoles, partages… "
                 "Lecture seule, ColaNet ne modifie rien.",
                 bg=BG, fg=MUTED, font=(FONT, 10), wraplength=760,
                 justify="left").pack(side="left")
        self.btn_secu = ttk.Button(haut, text="🛡  Lancer les vérifications",
                                   style="Accent.TButton",
                                   command=self._scan_secu_async)
        self.btn_secu.pack(side="right")
        self.btn_mdp = ttk.Button(haut, text="🔑 Mots de passe par défaut",
                                  style="Ghost.TButton",
                                  command=self._scan_mdp_async)
        self.btn_mdp.pack(side="right", padx=(0, 8))
        enveloppe = tk.Frame(self.page_securite, bg=PANEL,
                             highlightbackground=BORDER, highlightthickness=1)
        enveloppe.pack(fill="both", expand=True)
        cols = ("etat", "controle", "detail", "conseil")
        self.secu_tree = ttk.Treeview(enveloppe, columns=cols, show="headings",
                                      selectmode="browse")
        entetes = {"etat": ("ÉTAT", 110), "controle": ("CONTRÔLE", 240),
                   "detail": ("RÉSULTAT", 300), "conseil": ("CONSEIL", 420)}
        for c in cols:
            self.secu_tree.heading(c, text=entetes[c][0])
            self.secu_tree.column(c, width=entetes[c][1], minwidth=80, anchor="w",
                                  stretch=(c == "conseil"))
        self.secu_tree.tag_configure("ok", foreground=RISK_COLORS["FAIBLE"])
        self.secu_tree.tag_configure("attention", foreground=RISK_COLORS["MOYEN"])
        self.secu_tree.tag_configure("danger", foreground=RISK_COLORS["CRITIQUE"],
                                     font=(FONT, 10, "bold"))
        sb = ttk.Scrollbar(enveloppe, orient="vertical", command=self.secu_tree.yview)
        sbh = ttk.Scrollbar(enveloppe, orient="horizontal", command=self.secu_tree.xview)
        self.secu_tree.configure(yscrollcommand=sb.set, xscrollcommand=sbh.set)
        self.secu_tree.grid(row=0, column=0, sticky="nsew")
        sb.grid(row=0, column=1, sticky="ns")
        sbh.grid(row=1, column=0, sticky="ew")
        enveloppe.rowconfigure(0, weight=1)
        enveloppe.columnconfigure(0, weight=1)
        bas = tk.Frame(self.page_securite, bg=BG)
        bas.pack(fill="x", pady=(8, 0))
        self.secu_msg = tk.StringVar(value="Aucune vérification lancée pour l'instant.")
        tk.Label(bas, textvariable=self.secu_msg, bg=BG, fg=MUTED, font=(FONT, 10),
                 wraplength=900, justify="left", anchor="w").pack(fill="x")

    def _scan_secu_async(self):
        self.btn_secu.configure(state="disabled")
        self.secu_tree.delete(*self.secu_tree.get_children())
        self.secu_msg.set("Vérifications en cours…")
        threading.Thread(target=self._secu_worker, daemon=True).start()

    def _secu_worker(self):
        try:
            resultats = verifications_securite()
        except Exception as e:
            resultats = [{"nom": "Erreur", "etat": "danger",
                          "detail": f"{type(e).__name__}: {e}", "conseil": ""}]
        self.after(0, self._affiche_secu, resultats)

    def _affiche_secu(self, resultats):
        self.btn_secu.configure(state="normal")
        icones = {"ok": "✅ OK", "attention": "⚠ Attention",
                  "danger": "⛔ Danger", "info": "ℹ Info"}
        note = 100
        for r in resultats:
            if r["etat"] == "danger":
                note -= 25
            elif r["etat"] == "attention":
                note -= 10
            self.secu_tree.insert("", "end", values=(
                icones.get(r["etat"], r["etat"]), r["nom"], r["detail"],
                r["conseil"]), tags=(r["etat"],) if r["etat"] != "info" else ())
        note = max(0, note)
        dangers = sum(1 for r in resultats if r["etat"] == "danger")
        attentions = sum(1 for r in resultats if r["etat"] == "attention")
        self.secu_msg.set(
            f"Note de sécurité du poste : {note}/100 · {dangers} danger(s), "
            f"{attentions} point(s) d'attention sur {len(resultats)} contrôles.")

    def _scan_mdp_async(self):
        cibles = sorted({(r.ip, r.port) for r in getattr(self, "results", [])
                         if r.port in (80, 8080, 8000, 8888)})
        if not cibles:
            self.secu_msg.set("Lance d'abord une analyse du réseau : je testerai "
                              "les interfaces web trouvées (tes équipements "
                              "uniquement).")
            return
        if not messagebox.askyesno(
                "Mots de passe par défaut",
                f"Tester quelques identifiants d'usine (admin/admin…) sur "
                f"{len(cibles)} interface(s) web de TON réseau local ?\n\n"
                "À ne faire que sur tes propres équipements."):
            return
        self.btn_mdp.configure(state="disabled")
        self.secu_msg.set("Test des mots de passe par défaut en cours…")
        threading.Thread(target=self._mdp_worker, args=(cibles,),
                         daemon=True).start()

    def _mdp_worker(self, cibles):
        trouves = tester_mots_de_passe_defaut(cibles)
        self.after(0, self._affiche_mdp, trouves, len(cibles))

    def _affiche_mdp(self, trouves, nb_cibles):
        self.btn_mdp.configure(state="normal")
        for ip, port, identifiant in trouves:
            self.secu_tree.insert("", "end", values=(
                "⛔ Danger", f"Mot de passe par défaut {ip}:{port}",
                f"Connexion réussie avec l'identifiant « {identifiant} »",
                "Change ce mot de passe tout de suite dans l'interface de "
                "l'appareil."), tags=("danger",))
        if trouves:
            self.secu_msg.set(f"⚠ {len(trouves)} appareil(s) avec mot de passe "
                              "d'usine : change-les !")
        else:
            self.secu_msg.set(f"✅ Aucun mot de passe par défaut trouvé sur "
                              f"{nb_cibles} interface(s) testée(s).")

    # ── Renommage des appareils ──────────────────────────────────────────────
    def _nom_perso(self, ip, mac=""):
        noms = charger_prefs().get("noms_perso") or {}
        return noms.get(mac) or noms.get(ip) or ""

    def _renommer_appareil(self):
        sel = self.host_tree.selection() if hasattr(self, "host_tree") else ()
        if not sel:
            messagebox.showinfo("Renommer", "Sélectionne d'abord un appareil.")
            return
        ip = sel[0]
        info = self.hosts_info.get(ip)
        mac = getattr(info, "mac", "") or ""
        actuel = self._nom_perso(ip, mac)
        nom = simpledialog.askstring(
            "Renommer l'appareil",
            f"Ton nom pour {ip} (vide = nom d'origine) :",
            initialvalue=actuel, parent=self)
        if nom is None:
            return
        prefs = charger_prefs()
        noms = prefs.get("noms_perso") or {}
        cle = mac or ip
        if nom.strip():
            noms[cle] = nom.strip()
        else:
            noms.pop(cle, None)
        prefs["noms_perso"] = noms
        sauver_prefs(prefs)
        self.status.set(f"🏷 {ip} renommé « {nom.strip()} »" if nom.strip()
                        else f"🏷 Nom d'origine restauré pour {ip}")
        self._maj_ligne_hote(ip)

    # ── Analyse programmée + badges ──────────────────────────────────────────
    def _analyse_programmee_boucle(self):
        prefs = charger_prefs()
        heure = prefs.get("analyse_heure") or ""
        if heure and time.strftime("%H:%M") == heure:
            jour = time.strftime("%Y-%m-%d")
            if prefs.get("analyse_dernier_jour") != jour:
                prefs["analyse_dernier_jour"] = jour
                sauver_prefs(prefs)
                self.status.set("📅 Analyse programmée lancée")
                try:
                    self.start()
                except Exception:
                    pass
        self.after(60000, self._analyse_programmee_boucle)

    # ── Terminal intégré (multi-onglets) ─────────────────────────────────────
    # Chaque onglet possède son état complet (sortie, session/PTY, dossier
    # courant, mode shell, état ANSI, saisie en cours) dans un dict de
    # self.term_onglets ; la barre de saisie, le sélecteur de shell et les
    # boutons d'action sont partagés et reflètent toujours l'onglet actif.
    # Les threads de session ne touchent jamais Tk directement : ils postent
    # (id_onglet, genre, données) dans self.term_q, et _term_poll route
    # chaque morceau vers le bon onglet — y compris en arrière-plan.
    # ── Bureau VNC (client RFB intégré) ──────────────────────────────────────
    # Client VNC écrit en pur Python (protocole RFB) : aucun programme
    # extérieur à installer. Authentification VNC classique (défi DES) ou
    # sans mot de passe, encodages Raw et CopyRect, souris + clavier.
    # Le mot de passe n'est ni enregistré ni journalisé.

    def _build_vnc(self):
        pw = tk.PanedWindow(self.page_vnc, orient="horizontal",
                            bg=VERRE_FOND, bd=0, sashwidth=10, sashrelief="flat")
        pw.pack(fill="both", expand=True)

        gauche = ctk.CTkFrame(pw, fg_color=PANEL, corner_radius=24, height=1020,
                              border_width=1, border_color=BORDER)
        entete_vnc = tk.Frame(gauche, bg=PANEL)
        entete_vnc.pack(fill="x", padx=16, pady=(10, 2))
        tk.Label(entete_vnc, text="PORTS VNC DÉTECTÉS", bg=PANEL, fg=ACCENT,
                 font=(FONT, 9, "bold")).pack(side="left")
        ttk.Button(entete_vnc, text="↻ Actualiser", style="Petit.TButton",
                   command=self._vnc_rafraichir).pack(side="right")
        tk.Label(gauche, text="Depuis la dernière analyse (ports 5900 à 5919)",
                 bg=PANEL, fg=MUTED, font=(FONT, 9)).pack(anchor="w", padx=16)
        self.vnc_tree = ttk.Treeview(
            gauche, columns=("appareil", "adresse", "port"), show="headings",
            selectmode="browse", height=3, style="Compact.Treeview")
        for col, titre, larg in (("appareil", "APPAREIL", 130),
                                 ("adresse", "ADRESSE", 118),
                                 ("port", "PORT", 58)):
            self.vnc_tree.heading(col, text=titre)
            self.vnc_tree.column(col, width=larg, anchor="w",
                                 stretch=(col == "appareil"))
        self.vnc_tree.pack(fill="x", padx=12, pady=(8, 6))
        self.vnc_tree.bind("<<TreeviewSelect>>", self._vnc_selection)
        self.vnc_tree.bind("<Double-1>", lambda e: self._vnc_connecter())
        form = tk.Frame(gauche, bg=PANEL)
        form.pack(fill="x", padx=16, pady=(10, 0))
        self.vnc_hote = tk.StringVar()
        self.vnc_port = tk.StringVar(value="5900")
        self.vnc_identifiant = tk.StringVar()
        self.vnc_mdp = tk.StringVar()
        self.vnc_lecture_seule = tk.BooleanVar(value=False)
        champs = (
            # (libellé, variable, masque, ligne, colonne, étendue)
            ("ADRESSE DE LA MACHINE", self.vnc_hote, "", 0, 0, 2),
            ("PORT", self.vnc_port, "", 2, 0, 1),
            ("IDENTIFIANT", self.vnc_identifiant, "", 2, 1, 1),
            ("MOT DE PASSE (VNC ou de session)", self.vnc_mdp, "•", 4, 0, 2),
        )
        for libelle, var, masque, ligne, colonne, etendue in champs:
            tk.Label(form, text=libelle, bg=PANEL, fg=MUTED,
                     font=(FONT, 9, "bold")).grid(
                         row=ligne, column=colonne, columnspan=etendue,
                         sticky="w", pady=(4, 2),
                         padx=(8, 0) if colonne else 0)
            ttk.Entry(form, textvariable=var, show=masque,
                      font=(MONO, 11)).grid(
                          row=ligne + 1, column=colonne, columnspan=etendue,
                          sticky="ew", ipady=1,
                          padx=(8, 0) if colonne else 0)
        form.columnconfigure(0, weight=1)
        form.columnconfigure(1, weight=2)
        ttk.Checkbutton(form, text="Lecture seule (ne rien envoyer)",
                        variable=self.vnc_lecture_seule).grid(
                            row=6, column=0, columnspan=2, sticky="w",
                            pady=(7, 0))

        boutons = tk.Frame(gauche, bg=PANEL)
        boutons.pack(fill="x", padx=16, pady=(10, 4))
        self.vnc_btn_connect = ttk.Button(
            boutons, text="Se connecter  →", style="PetitAccent.TButton",
            command=self._vnc_connecter)
        self.vnc_btn_connect.pack(side="left")
        self.vnc_btn_disconnect = ttk.Button(
            boutons, text="Déconnecter", style="Petit.TButton",
            command=self._vnc_deconnecter, state="disabled")
        self.vnc_btn_disconnect.pack(side="left", padx=(8, 0))

        self.vnc_statut = tk.StringVar(
            value="Choisis un port VNC détecté, ou saisis une adresse.")
        tk.Label(gauche, textvariable=self.vnc_statut, bg=PANEL, fg=MUTED,
                 font=(FONT, 10), wraplength=270, justify="left",
                 anchor="w").pack(fill="x", padx=16, pady=(4, 6))
        tk.Label(gauche, bg=PANEL, fg=RISK_COLORS["MOYEN"], font=(FONT, 9),
                 wraplength=270, justify="left", anchor="w",
                 text="⚠ Tes propres machines seulement, ou avec "
                      "autorisation. Hors réseau local, passe par un VPN "
                      "ou un tunnel SSH."
                 ).pack(fill="x", padx=16, pady=(0, 10))
        tk.Label(gauche, text="★ FAVORIS", bg=PANEL, fg=ACCENT,
                 font=(FONT, 9, "bold")).pack(anchor="w", padx=16)
        self.vnc_fav_tree = ttk.Treeview(
            gauche, columns=("nom", "adresse", "port"), show="headings",
            selectmode="browse", height=3, style="Compact.Treeview")
        for col, titre, larg in (("nom", "NOM", 130), ("adresse", "ADRESSE", 118),
                                 ("port", "PORT", 58)):
            self.vnc_fav_tree.heading(col, text=titre)
            self.vnc_fav_tree.column(col, width=larg, anchor="w",
                                     stretch=(col == "nom"))
        self.vnc_fav_tree.pack(fill="x", padx=12, pady=(6, 6))
        self.vnc_fav_tree.bind("<<TreeviewSelect>>", self._vnc_favori_selection)
        self.vnc_fav_tree.bind("<Double-1>", lambda e: self._vnc_connecter())
        fav_btns = tk.Frame(gauche, bg=PANEL)
        fav_btns.pack(fill="x", padx=16, pady=(0, 6))
        ttk.Button(fav_btns, text="★ Ajouter", style="Petit.TButton",
                   command=self._vnc_favori_ajouter).pack(side="left")
        ttk.Button(fav_btns, text="Supprimer", style="Petit.TButton",
                   command=self._vnc_favori_supprimer).pack(side="left", padx=(8, 0))
        self.vnc_fav_image = tk.Label(gauche, bg=PANEL, bd=0)
        self.vnc_fav_image.pack(padx=16, pady=(0, 6))
        self._vnc_fav_capture = None
        pp = tk.Frame(gauche, bg=PANEL)
        pp.pack(fill="x", padx=16, pady=(2, 14))
        self.vnc_pp_sync = tk.BooleanVar(value=True)
        ttk.Checkbutton(pp, text="📋 Presse-papiers synchronisé",
                        variable=self.vnc_pp_sync).pack(side="left")
        ttk.Button(pp, text="Envoyer", style="Petit.TButton",
                   command=lambda: self._vnc_presse_papiers_envoyer()).pack(
                       side="left", padx=(8, 0))
        self._vnc_favoris_rafraichir()
        self.after(900, self._vnc_presse_papiers_boucle)
        pw.add(gauche, minsize=300, width=340)

        droite = ctk.CTkFrame(pw, fg_color=PANEL, corner_radius=24, height=620,
                              border_width=1, border_color=BORDER)
        barre = tk.Frame(droite, bg=PANEL)
        barre.pack(fill="x", padx=16, pady=(10, 8))
        self.vnc_titre = tk.StringVar(value="Écran distant")
        tk.Label(barre, textvariable=self.vnc_titre, bg=PANEL, fg=FG,
                 font=(FONT, 12, "bold")).pack(side="left")
        ttk.Button(barre, text="Plein écran", style="Petit.TButton",
                   command=self._vnc_plein_ecran).pack(side="right")
        ttk.Button(barre, text="Ctrl+Alt+Suppr", style="Petit.TButton",
                   command=self._vnc_ctrl_alt_suppr).pack(side="right", padx=(0, 8))
        self.vnc_canvas = tk.Canvas(droite, bg="#05070f", highlightthickness=0,
                                    bd=0, width=520, height=530, cursor="crosshair",
                                    takefocus=1)
        self.vnc_canvas.pack(fill="both", expand=True, padx=12, pady=(0, 12))
        self.vnc_canvas.bind("<Configure>",
                             lambda e: self._vnc_dessiner(self.vnc_canvas))
        self.vnc_canvas.bind("<ButtonPress-1>", lambda e: self._vnc_souris(e, 1, True))
        self.vnc_canvas.bind("<ButtonRelease-1>", lambda e: self._vnc_souris(e, 1, False))
        self.vnc_canvas.bind("<ButtonPress-2>", lambda e: self._vnc_souris(e, 2, True))
        self.vnc_canvas.bind("<ButtonRelease-2>", lambda e: self._vnc_souris(e, 2, False))
        self.vnc_canvas.bind("<ButtonPress-3>", lambda e: self._vnc_souris(e, 4, True))
        self.vnc_canvas.bind("<ButtonRelease-3>", lambda e: self._vnc_souris(e, 4, False))
        self.vnc_canvas.bind("<Motion>", lambda e: self._vnc_souris(e, 0, None))
        self.vnc_canvas.bind("<MouseWheel>", self._vnc_molette)
        self.vnc_canvas.bind("<Button-4>", lambda e: self._vnc_molette(e, 1))
        self.vnc_canvas.bind("<Button-5>", lambda e: self._vnc_molette(e, -1))
        self.vnc_canvas.bind("<KeyPress>", lambda e: self._vnc_clavier(e, True))
        self.vnc_canvas.bind("<KeyRelease>", lambda e: self._vnc_clavier(e, False))
        pw.add(droite, minsize=420, stretch="always")
        self._vnc_dessiner()
        self.after(60, self._vnc_poll)

    def _vnc_rafraichir(self):
        """Liste les ports VNC ouverts vus par la dernière analyse."""
        if not hasattr(self, "vnc_tree"):
            return
        trouves = {}
        for r in self.results:
            if 5900 <= r.port <= 5919 or (r.service or "").upper() == "VNC":
                trouves[(r.ip, r.port)] = r
        for ip, arr in self.states.items():
            for port in self.scanned_ports:
                if 5900 <= port <= 5919 and port < len(arr) and arr[port] == ST_OPEN:
                    trouves.setdefault((ip, port), None)
        self.vnc_tree.delete(*self.vnc_tree.get_children())
        for ip, port in sorted(trouves, key=lambda x: (_cle_tri_ip(x[0]), x[1])):
            info = self.hosts_info.get(ip)
            nom = info.device_label() if info else "—"
            self.vnc_tree.insert("", "end", iid=f"{ip}:{port}",
                                 values=(nom, ip, port))
        if not trouves and not self.vnc_connecte:
            self.vnc_statut.set(
                "Aucun port VNC détecté pour l'instant. Lance une analyse "
                "(le port 5900 est dans les profils habituels), ou saisis "
                "une adresse à la main ci-dessous.")

    def _vnc_selection(self, _event=None):
        sel = self.vnc_tree.selection()
        if not sel:
            return
        valeurs = self.vnc_tree.item(sel[0], "values")
        if len(valeurs) >= 3:
            self.vnc_hote.set(valeurs[1])
            self.vnc_port.set(str(valeurs[2]))
            self.vnc_statut.set(
                f"{valeurs[0]} · {valeurs[1]}:{valeurs[2]} — "
                "double-clic ou « Se connecter ».")

    def _vnc_depuis_appareil(self):
        """Depuis la page Appareils : ouvre l'onglet VNC sur l'appareil choisi."""
        sel = self.host_tree.selection() if hasattr(self, "host_tree") else ()
        ip = sel[0] if sel else ""
        self._nav("vnc")
        if ip:
            self.vnc_hote.set(ip)
            # Si un port VNC a été vu ouvert sur cet appareil, le proposer.
            for port in range(5900, 5920):
                arr = self.states.get(ip)
                if arr and port < len(arr) and arr[port] == ST_OPEN:
                    self.vnc_port.set(str(port))
                    break
            else:
                self.vnc_port.set("5900")
            self.vnc_statut.set(f"Appareil {ip} — vérifie le port, puis "
                                "« Se connecter ».")

    def _vnc_connecter(self):
        hote = self.vnc_hote.get().strip()
        if not hote:
            self.vnc_statut.set("Saisis d'abord l'adresse de la machine, "
                                "ou choisis un port détecté dans la liste.")
            return
        try:
            port = int(self.vnc_port.get().strip())
            if not 1 <= port <= 65535:
                raise ValueError
        except ValueError:
            self.vnc_statut.set("Port invalide : un nombre entre 1 et 65535 "
                                "(5900 par défaut, 5901 pour l'écran :1…).")
            return
        self._vnc_deconnecter(silencieux=True)
        self.vnc_statut.set(f"Connexion à {hote}:{port}…")
        self.vnc_ecran_message = f"Connexion à {hote}:{port}…"
        self._vnc_dessiner()
        self.vnc_titre.set(f"Écran distant · {hote}:{port}")
        self.vnc_btn_connect.configure(state="disabled")
        self.vnc_btn_disconnect.configure(state="normal")
        self.vnc_stop = threading.Event()
        mdp = self.vnc_mdp.get()
        identifiant = self.vnc_identifiant.get().strip()
        self.vnc_thread = threading.Thread(
            target=self._vnc_worker,
            args=(hote, port, identifiant, mdp, self.vnc_stop), daemon=True)
        self.vnc_thread.start()

    def _vnc_deconnecter(self, silencieux=False):
        self.vnc_stop.set()
        sock, self.vnc_sock = self.vnc_sock, None
        if sock is not None:
            try:
                sock.shutdown(socket.SHUT_RDWR)
            except OSError:
                pass
            try:
                sock.close()
            except OSError:
                pass
        self.vnc_connecte = False
        self.vnc_boutons = 0
        if hasattr(self, "vnc_btn_connect"):
            self.vnc_btn_connect.configure(state="normal")
            self.vnc_btn_disconnect.configure(state="disabled")
        if not silencieux and hasattr(self, "vnc_statut"):
            self.vnc_statut.set("Déconnecté.")

    def _vnc_envoyer(self, donnees):
        sock = self.vnc_sock
        if sock is None or not self.vnc_connecte:
            return False
        try:
            with self.vnc_verrou_envoi:
                sock.sendall(donnees)
            return True
        except OSError:
            return False

    # ── Protocole RFB ────────────────────────────────────────────────────────
    @staticmethod
    def _vnc_lire(sock, n):
        morceaux = []
        reste = n
        while reste > 0:
            bloc = sock.recv(reste)
            if not bloc:
                raise ConnectionError("connexion fermée par le serveur VNC")
            morceaux.append(bloc)
            reste -= len(bloc)
        return b"".join(morceaux)

    def _vnc_worker(self, hote, port, identifiant, mdp, stop):
        sock = None
        try:
            sock = socket.create_connection((hote, port), timeout=8)
            sock.settimeout(12)
            sock.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
            self.vnc_sock = sock
            version = self._vnc_lire(sock, 12)
            if not version.startswith(b"RFB "):
                raise ConnectionError(
                    "ce port ne répond pas comme un serveur VNC (RFB)")
            try:
                majeur = int(version[4:7])
                mineur = int(version[8:11])
            except ValueError:
                majeur, mineur = 3, 8
            if (majeur, mineur) >= (3, 8):
                proto = (3, 8)
            elif (majeur, mineur) >= (3, 7):
                proto = (3, 7)
            else:
                proto = (3, 3)
            sock.sendall(b"RFB %03d.%03d\n" % proto)

            if proto == (3, 3):
                type_secu = struct.unpack(">I", self._vnc_lire(sock, 4))[0]
                types = [type_secu]
            else:
                nb = self._vnc_lire(sock, 1)[0]
                if nb == 0:
                    longueur = struct.unpack(">I", self._vnc_lire(sock, 4))[0]
                    raison = self._vnc_lire(sock, longueur).decode(
                        "utf-8", "replace")
                    raise ConnectionError(f"le serveur refuse : {raison}")
                types = list(self._vnc_lire(sock, nb))
                if 19 in types and (identifiant or not ({1, 2} & set(types))):
                    type_secu = 19
                elif 2 in types:
                    type_secu = 2
                elif 1 in types:
                    type_secu = 1
                else:
                    raise ConnectionError(
                        "ce serveur n'accepte pas l'authentification VNC "
                        f"classique (types proposés : {types}).\n\n"
                        "Si c'est le RealVNC d'un Raspberry Pi : sur le Pi, "
                        "clic droit sur l'icône VNC → Options → Security → "
                        "Authentication : « VNC password » (définis un mot "
                        "de passe VNC), Encryption : « Prefer off », puis "
                        "Apply. Reconnecte-toi ensuite avec ce mot de "
                        "passe VNC.")
                sock.sendall(bytes([type_secu]))

            if type_secu == 0:
                longueur = struct.unpack(">I", self._vnc_lire(sock, 4))[0]
                raison = self._vnc_lire(sock, longueur).decode(
                    "utf-8", "replace")
                raise ConnectionError(f"le serveur refuse : {raison}")
            if type_secu == 19:
                sock = self._vnc_vencrypt(sock, hote, identifiant, mdp)
                self.vnc_sock = sock
            if type_secu == 2:
                defi = self._vnc_lire(sock, 16)
                sock.sendall(_vnc_reponse_auth(mdp, defi))
            if proto == (3, 8) or type_secu in (2, 19):
                resultat = struct.unpack(">I", self._vnc_lire(sock, 4))[0]
                if resultat != 0:
                    detail = ""
                    if proto == (3, 8):
                        try:
                            longueur = struct.unpack(
                                ">I", self._vnc_lire(sock, 4))[0]
                            detail = self._vnc_lire(sock, longueur).decode(
                                "utf-8", "replace")
                        except Exception:
                            pass
                    raise ConnectionError(
                        "authentification refusée — vérifie l'identifiant "
                        "et le mot de passe (sur un Raspberry Pi, ce sont "
                        "ceux de ta session du Pi). " + detail)

            sock.sendall(b"\x01")  # ClientInit : session partagée
            entete = self._vnc_lire(sock, 24)
            largeur, hauteur = struct.unpack(">HH", entete[:4])
            longueur_nom = struct.unpack(">I", entete[20:24])[0]
            nom = self._vnc_lire(sock, longueur_nom).decode(
                "utf-8", "replace") if longueur_nom else ""
            if not (0 < largeur <= 7680 and 0 < hauteur <= 4320):
                raise ConnectionError(
                    f"taille d'écran invraisemblable : {largeur}x{hauteur}")
            self.vnc_largeur, self.vnc_hauteur = largeur, hauteur
            self.vnc_fb = bytearray(largeur * hauteur * 3)
            # Format pixel demandé : 32 bits, vrai couleur, octets B,G,R,X.
            sock.sendall(struct.pack(
                ">BxxxBBBBHHHBBBxxx", 0, 32, 24, 0, 1, 255, 255, 255, 16, 8, 0))
            # Encodages, par préférence : ZRLE et Hextile (compressés,
            # beaucoup plus fluides que Raw), CopyRect, Raw, DesktopSize.
            self._vnc_zlib = zlib.decompressobj()
            sock.sendall(struct.pack(">BxHiiiiii", 2, 6, 16, 5, 1, 0, -223, -239))
            self.vnc_connecte = True
            sock.settimeout(None)
            self.vnc_q.put(("connecte", nom or hote, largeur, hauteur))
            self._vnc_demander_image(incremental=0)

            while not stop.is_set():
                type_msg = self._vnc_lire(sock, 1)[0]
                if type_msg == 0:  # FramebufferUpdate
                    self._vnc_lire(sock, 1)
                    nb_rects = struct.unpack(">H", self._vnc_lire(sock, 2))[0]
                    for _ in range(nb_rects):
                        x, y, w, h, enc = struct.unpack(
                            ">HHHHi", self._vnc_lire(sock, 12))
                        if enc == 0:  # Raw
                            donnees = self._vnc_lire(sock, w * h * 4)
                            self._vnc_peindre_brut(x, y, w, h, donnees)
                        elif enc == 16:  # ZRLE
                            self._vnc_peindre_zrle(sock, x, y, w, h)
                        elif enc == 5:  # Hextile
                            self._vnc_peindre_hextile(sock, x, y, w, h)
                        elif enc == -239:  # curseur riche : on ignore l'image
                            self._vnc_lire(sock, w * h * 4)
                            masque = (w + 7) // 8 * h
                            self._vnc_lire(sock, masque)
                        elif enc == 1:  # CopyRect
                            sx, sy = struct.unpack(
                                ">HH", self._vnc_lire(sock, 4))
                            self._vnc_copier_rect(x, y, w, h, sx, sy)
                        elif enc == -223:  # DesktopSize
                            self.vnc_largeur, self.vnc_hauteur = w, h
                            self.vnc_fb = bytearray(w * h * 3)
                        else:
                            raise ConnectionError(
                                f"encodage VNC non pris en charge : {enc}")
                    self.vnc_q.put(("image",))
                    self._vnc_demander_image(incremental=1)
                elif type_msg == 1:  # SetColourMapEntries : ignoré
                    self._vnc_lire(sock, 1)
                    _premier, nb = struct.unpack(
                        ">HH", self._vnc_lire(sock, 4))
                    self._vnc_lire(sock, nb * 6)
                elif type_msg == 2:  # Bell
                    pass
                elif type_msg == 3:  # ServerCutText : presse-papiers distant
                    self._vnc_lire(sock, 3)
                    longueur = struct.unpack(">I", self._vnc_lire(sock, 4))[0]
                    texte = self._vnc_lire(sock, longueur).decode(
                        "latin-1", "replace")
                    if texte:
                        self.vnc_q.put(("presse_papiers", texte))
                else:
                    raise ConnectionError(
                        f"message VNC inconnu : {type_msg}")
        except Exception as e:
            if not stop.is_set():
                if isinstance(e, socket.timeout):
                    message = ("délai dépassé — la machine ne répond pas "
                               "sur ce port.")
                elif isinstance(e, ConnectionError):
                    message = str(e)
                elif isinstance(e, OSError):
                    message = f"connexion impossible : {e.strerror or e}"
                else:
                    message = str(e)
                self.vnc_q.put(("erreur", message))
        finally:
            if self.vnc_sock is sock:
                self.vnc_sock = None
            self.vnc_connecte = False
            if sock is not None:
                try:
                    sock.close()
                except OSError:
                    pass
            self.vnc_q.put(("ferme",))

    def _vnc_vencrypt(self, sock, hote, identifiant, mdp):
        """Authentification VeNCrypt (type 19), celle du Raspberry Pi.

        Négocie un sous-type, chiffre en TLS quand le serveur le propose
        (X509Plain/TLSPlain en priorité), puis envoie identifiant + mot de
        passe de session — ou le défi DES pour les sous-types Vnc.
        Retourne le socket (éventuellement enveloppé en TLS).
        """
        majeur, mineur = self._vnc_lire(sock, 2)
        if majeur != 0 or mineur < 1:
            raise ConnectionError(
                f"version VeNCrypt inconnue : {majeur}.{mineur}")
        sock.sendall(bytes([0, min(mineur, 2)]))
        if self._vnc_lire(sock, 1)[0] != 0:
            raise ConnectionError("le serveur refuse la version VeNCrypt")
        nb = self._vnc_lire(sock, 1)[0]
        if nb == 0:
            raise ConnectionError("aucun sous-type VeNCrypt proposé")
        if mineur >= 2:
            sous_types = [struct.unpack(">I", self._vnc_lire(sock, 4))[0]
                          for _ in range(nb)]
        else:  # VeNCrypt 0.1 : sous-types sur un octet, numérotés 19 à 25
            correspondance = {19: 256, 20: 257, 21: 258, 22: 259,
                              23: 260, 24: 261, 25: 262}
            sous_types = [correspondance.get(o, o)
                          for o in self._vnc_lire(sock, nb)]
        # Préférence : identifiant+mot de passe chiffrés, puis mot de passe
        # VNC chiffré, puis sans authentification chiffré, Plain en dernier
        # recours (en clair, seulement sur ton réseau local).
        if identifiant:
            ordre = (262, 259, 261, 258, 260, 257, 256)
        else:
            ordre = (261, 258, 262, 259, 260, 257, 256)
        choix = next((st for st in ordre if st in sous_types), None)
        if choix is None:
            raise ConnectionError(
                "sous-types VeNCrypt non pris en charge : "
                f"{sous_types}")
        if choix in (256, 259, 262) and not identifiant:
            raise ConnectionError(
                "ce serveur demande un identifiant + mot de passe de "
                "session : remplis le champ « Identifiant » (par exemple "
                "ton utilisateur du Raspberry Pi), puis reconnecte-toi.")
        if mineur >= 2:
            sock.sendall(struct.pack(">I", choix))
        else:
            inverse = {v: k for k, v in correspondance.items()}
            sock.sendall(bytes([inverse[choix]]))
        if choix != 256:  # sous-types TLS/X509 : accusé de réception = 1
            if self._vnc_lire(sock, 1)[0] != 1:
                raise ConnectionError(
                    "le serveur refuse le sous-type VeNCrypt choisi")
            contexte = ssl.SSLContext(ssl.PROTOCOL_TLS_CLIENT)
            contexte.check_hostname = False
            # Certificat auto-signé du serveur local : pas de vérification
            # possible, on chiffre sans authentifier le serveur.
            contexte.verify_mode = ssl.CERT_NONE
            try:
                contexte.set_ciphers("ALL:@SECLEVEL=0")
            except ssl.SSLError:
                pass
            try:
                sock = contexte.wrap_socket(sock, server_hostname=None)
            except (ssl.SSLError, OSError) as e:
                raise ConnectionError(
                    f"chiffrement TLS impossible avec ce serveur : {e}")
        if choix in (256, 259, 262):  # Plain : identifiant + mot de passe
            utilisateur = identifiant.encode("utf-8")
            secret = (mdp or "").encode("utf-8")
            sock.sendall(struct.pack(">II", len(utilisateur), len(secret))
                         + utilisateur + secret)
            if choix == 256:
                self.vnc_q.put(("info",
                                "⚠ Identifiant et mot de passe envoyés "
                                "sans chiffrement (sous-type Plain) : "
                                "réseau local uniquement."))
        elif choix in (258, 261):  # Vnc : défi DES dans le tunnel TLS
            defi = self._vnc_lire(sock, 16)
            sock.sendall(_vnc_reponse_auth(mdp, defi))
        return sock

    def _vnc_demander_image(self, incremental=1):
        self._vnc_envoyer(struct.pack(
            ">BBHHHH", 3, incremental, 0, 0,
            self.vnc_largeur, self.vnc_hauteur))

    def _vnc_peindre_brut(self, x, y, w, h, donnees):
        """Rectangle Raw BGRA → framebuffer RGB local."""
        fb, largeur = self.vnc_fb, self.vnc_largeur
        rgb = bytearray(w * h * 3)
        rgb[0::3] = donnees[2::4]
        rgb[1::3] = donnees[1::4]
        rgb[2::3] = donnees[0::4]
        for ligne in range(h):
            if y + ligne >= self.vnc_hauteur:
                break
            debut_fb = ((y + ligne) * largeur + x) * 3
            debut_rgb = ligne * w * 3
            fb[debut_fb:debut_fb + w * 3] = rgb[debut_rgb:debut_rgb + w * 3]

    def _vnc_copier_rect(self, x, y, w, h, sx, sy):
        fb, largeur = self.vnc_fb, self.vnc_largeur
        lignes = range(h - 1, -1, -1) if sy < y else range(h)
        for ligne in lignes:
            if y + ligne >= self.vnc_hauteur or sy + ligne >= self.vnc_hauteur:
                continue
            debut_src = ((sy + ligne) * largeur + sx) * 3
            debut_dst = ((y + ligne) * largeur + x) * 3
            fb[debut_dst:debut_dst + w * 3] = fb[debut_src:debut_src + w * 3]

    def _vnc_poll(self):
        """Applique dans l'interface ce que le thread VNC a reçu."""
        try:
            image_a_dessiner = False
            while True:
                try:
                    evenement = self.vnc_q.get_nowait()
                except queue.Empty:
                    break
                genre = evenement[0]
                if genre == "connecte":
                    _g, nom, largeur, hauteur = evenement
                    self.vnc_statut.set(
                        f"Connecté à {nom} · {largeur}×{hauteur}. "
                        "Clique dans l'écran pour contrôler.")
                    self.vnc_titre.set(f"Écran distant · {nom}")
                    self.vnc_canvas.focus_set()
                elif genre == "info":
                    self.vnc_statut.set(evenement[1])
                elif genre == "presse_papiers":
                    if self.vnc_pp_sync.get():
                        self._vnc_pp_dernier = evenement[1]
                        self.clipboard_clear()
                        self.clipboard_append(evenement[1])
                        self.vnc_statut.set(
                            "📋 Texte copié sur la machine distante : "
                            "il est dans ton presse-papiers.")
                elif genre == "image":
                    image_a_dessiner = True
                elif genre == "erreur":
                    self.vnc_statut.set(
                        "✕ " + evenement[1].split("\n")[0])
                    self.vnc_ecran_message = "✕ " + evenement[1]
                    self._vnc_dessiner()
                    self.vnc_btn_connect.configure(state="normal")
                    self.vnc_btn_disconnect.configure(state="disabled")
                elif genre == "ferme":
                    if self.vnc_connecte is False:
                        self.vnc_btn_connect.configure(state="normal")
                        self.vnc_btn_disconnect.configure(state="disabled")
            if image_a_dessiner:
                self._vnc_dessiner()
        except tk.TclError:
            return
        self.after(50 if getattr(self, "vnc_connecte", False) else 500,
                   self._vnc_poll)

    def _vnc_dessiner(self, canvas=None):
        if canvas is None:
            canvas = self.vnc_canvas_plein or getattr(self, "vnc_canvas", None)
        if canvas is None:
            return
        try:
            if not canvas.winfo_exists():
                return
        except tk.TclError:
            return
        cw = max(50, canvas.winfo_width())
        ch = max(50, canvas.winfo_height())
        canvas.delete("all")
        if not self.vnc_fb or not self.vnc_largeur:
            canvas.create_text(
                cw // 2, ch // 2, fill="#8f9ac7", font=(FONT, 12),
                width=max(200, cw - 80),
                text=self.vnc_ecran_message or
                     "🖥\n\nL'écran distant s'affichera ici.\n"
                     "Choisis un port VNC détecté à gauche, puis "
                     "« Se connecter ».", justify="center")
            canvas._vnc_image = None
            if canvas is getattr(self, "vnc_canvas", None):
                self.vnc_image = None
            return
        ppm = (f"P6\n{self.vnc_largeur} {self.vnc_hauteur}\n255\n".encode()
               + bytes(self.vnc_fb))
        try:
            image = tk.PhotoImage(data=ppm)
        except tk.TclError:
            return
        echelle = min(cw / self.vnc_largeur, ch / self.vnc_hauteur)
        if echelle < 1:
            facteur = max(1, int(1 / echelle + 0.999))
            if facteur > 1:
                image = image.subsample(facteur, facteur)
        elif echelle > 1.05:
            # Zoom rationnel (z/s) pour remplir l'écran au plus près :
            # PhotoImage ne sait que zoomer/réduire par des entiers.
            zoom, reduction = min(
                ((z, d) for z in range(1, 9) for d in range(1, 9)),
                key=lambda zd: abs(zd[0] / zd[1] - echelle)
                + (10 if zd[0] / zd[1] > echelle * 1.02 else 0)
                + (10 if self.vnc_largeur * zd[0] > 4200
                   or self.vnc_hauteur * zd[0] > 2400 else 0))
            if zoom > 1:
                image = image.zoom(zoom, zoom)
            if reduction > 1:
                image = image.subsample(reduction, reduction)
        canvas._vnc_image = image
        canvas._vnc_echelle = image.width() / self.vnc_largeur
        canvas._vnc_decalage = ((cw - image.width()) / 2,
                                (ch - image.height()) / 2)
        if canvas is getattr(self, "vnc_canvas", None):
            self.vnc_image = image
            self.vnc_echelle = canvas._vnc_echelle
            self.vnc_decalage = canvas._vnc_decalage
        canvas.create_image(cw // 2, ch // 2, image=image, anchor="center")

    def _vnc_coords(self, event):
        canvas = getattr(event, "widget", None)
        echelle = getattr(canvas, "_vnc_echelle", self.vnc_echelle)
        decalage = getattr(canvas, "_vnc_decalage", self.vnc_decalage)
        if not self.vnc_largeur or not echelle:
            return None
        x = int((event.x - decalage[0]) / echelle)
        y = int((event.y - decalage[1]) / echelle)
        return (min(max(0, x), self.vnc_largeur - 1),
                min(max(0, y), self.vnc_hauteur - 1))

    def _vnc_souris(self, event, bouton, enfonce):
        widget = getattr(event, "widget", None)
        (widget or self.vnc_canvas).focus_set()
        if enfonce is True:
            self.vnc_boutons |= bouton
        elif enfonce is False:
            self.vnc_boutons &= ~bouton
        if not self.vnc_connecte or self.vnc_lecture_seule.get():
            return
        coords = self._vnc_coords(event)
        if coords:
            self._vnc_envoyer(struct.pack(
                ">BBHH", 5, self.vnc_boutons, coords[0], coords[1]))

    def _vnc_molette(self, event, sens=None):
        if not self.vnc_connecte or self.vnc_lecture_seule.get():
            return
        if sens is None:
            sens = 1 if getattr(event, "delta", 0) > 0 else -1
        coords = self._vnc_coords(event)
        if not coords:
            return
        bouton = 8 if sens > 0 else 16  # molette haut / bas (bits 4 et 5)
        for masque in (self.vnc_boutons | bouton, self.vnc_boutons):
            self._vnc_envoyer(struct.pack(
                ">BBHH", 5, masque, coords[0], coords[1]))

    _VNC_TOUCHES = {
        "Return": 0xff0d, "KP_Enter": 0xff8d, "Escape": 0xff1b,
        "BackSpace": 0xff08, "Tab": 0xff09, "Delete": 0xffff,
        "Insert": 0xff63, "Home": 0xff50, "End": 0xff57,
        "Left": 0xff51, "Up": 0xff52, "Right": 0xff53, "Down": 0xff54,
        "Prior": 0xff55, "Next": 0xff56, "Shift_L": 0xffe1,
        "Shift_R": 0xffe2, "Control_L": 0xffe3, "Control_R": 0xffe4,
        "Alt_L": 0xffe9, "Alt_R": 0xffea, "Super_L": 0xffeb,
        "Super_R": 0xffec, "Caps_Lock": 0xffe5, "space": 0x20,
        **{f"F{i}": 0xffbe + i - 1 for i in range(1, 13)},
    }

    def _vnc_clavier(self, event, enfonce):
        if event.keysym == "F11" and enfonce:
            self._vnc_plein_ecran()
            return "break"
        if (event.keysym == "Escape" and enfonce
                and self.vnc_fenetre_plein is not None):
            self._vnc_fermer_plein_ecran()
            return "break"
        if not self.vnc_connecte or self.vnc_lecture_seule.get():
            return None
        keysym = self._VNC_TOUCHES.get(event.keysym)
        if keysym is None and event.char and len(event.char) == 1:
            keysym = ord(event.char)
        if keysym is None and len(event.keysym) == 1:
            keysym = ord(event.keysym)
        if keysym:
            self._vnc_envoyer(struct.pack(
                ">BBxxI", 4, 1 if enfonce else 0, keysym))
        return "break"

    def _vnc_ctrl_alt_suppr(self):
        if not self.vnc_connecte or self.vnc_lecture_seule.get():
            self.vnc_statut.set("Connecte-toi d'abord (et sors du mode "
                                "lecture seule) pour envoyer Ctrl+Alt+Suppr.")
            return
        for keysym, enfonce in ((0xffe3, 1), (0xffe9, 1), (0xffff, 1),
                                (0xffff, 0), (0xffe9, 0), (0xffe3, 0)):
            self._vnc_envoyer(struct.pack(">BBxxI", 4, enfonce, keysym))

    def _vnc_lier_canvas(self, canvas):
        canvas.bind("<Configure>", lambda e: self._vnc_dessiner(canvas))
        canvas.bind("<ButtonPress-1>", lambda e: self._vnc_souris(e, 1, True))
        canvas.bind("<ButtonRelease-1>", lambda e: self._vnc_souris(e, 1, False))
        canvas.bind("<ButtonPress-2>", lambda e: self._vnc_souris(e, 2, True))
        canvas.bind("<ButtonRelease-2>", lambda e: self._vnc_souris(e, 2, False))
        canvas.bind("<ButtonPress-3>", lambda e: self._vnc_souris(e, 4, True))
        canvas.bind("<ButtonRelease-3>", lambda e: self._vnc_souris(e, 4, False))
        canvas.bind("<Motion>", lambda e: self._vnc_souris(e, 0, None))
        canvas.bind("<MouseWheel>", self._vnc_molette)
        canvas.bind("<Button-4>", lambda e: self._vnc_molette(e, 1))
        canvas.bind("<Button-5>", lambda e: self._vnc_molette(e, -1))
        canvas.bind("<KeyPress>", lambda e: self._vnc_clavier(e, True))
        canvas.bind("<KeyRelease>", lambda e: self._vnc_clavier(e, False))

    def _vnc_plein_ecran(self):
        """Bascule le vrai plein écran VNC (toute la surface de l'écran)."""
        if self.vnc_fenetre_plein is not None:
            self._vnc_fermer_plein_ecran()
            return
        fenetre = tk.Toplevel(self)
        fenetre.title("ColaNet · Bureau VNC plein écran")
        fenetre.configure(bg="#05070f")
        barre = tk.Frame(fenetre, bg=PANEL)
        barre.pack(fill="x")
        tk.Label(barre, textvariable=self.vnc_titre, bg=PANEL, fg=FG,
                 font=(FONT, 11, "bold")).pack(side="left", padx=14, pady=7)
        tk.Label(barre, text="Échap ou F11 pour sortir", bg=PANEL, fg=MUTED,
                 font=(FONT, 9)).pack(side="left", padx=(4, 0))
        ttk.Button(barre, text="✕ Quitter le plein écran",
                   style="Petit.TButton",
                   command=self._vnc_fermer_plein_ecran).pack(
                       side="right", padx=(8, 12), pady=6)
        ttk.Button(barre, text="Déconnecter", style="Petit.TButton",
                   command=lambda: (self._vnc_deconnecter(),
                                    self._vnc_fermer_plein_ecran())).pack(
                       side="right", pady=6)
        ttk.Button(barre, text="Ctrl+Alt+Suppr", style="Petit.TButton",
                   command=self._vnc_ctrl_alt_suppr).pack(
                       side="right", padx=(0, 8), pady=6)
        canvas = tk.Canvas(fenetre, bg="#05070f", highlightthickness=0, bd=0,
                           cursor="crosshair", takefocus=1)
        canvas.pack(fill="both", expand=True)
        self._vnc_lier_canvas(canvas)
        fenetre.protocol("WM_DELETE_WINDOW", self._vnc_fermer_plein_ecran)
        fenetre.bind("<Escape>", lambda e: self._vnc_fermer_plein_ecran())
        fenetre.bind("<F11>", lambda e: self._vnc_fermer_plein_ecran())
        self.vnc_fenetre_plein = fenetre
        self.vnc_canvas_plein = canvas
        self.vnc_plein = True
        fenetre.geometry(
            f"{fenetre.winfo_screenwidth()}x"
            f"{fenetre.winfo_screenheight()}+0+0")
        try:
            fenetre.attributes("-fullscreen", True)
        except tk.TclError:
            pass
        fenetre.lift()
        canvas.focus_set()
        self.after(150, lambda: self._vnc_dessiner(canvas))

    def _vnc_fermer_plein_ecran(self):
        fenetre, self.vnc_fenetre_plein = self.vnc_fenetre_plein, None
        self.vnc_canvas_plein = None
        self.vnc_plein = False
        if fenetre is not None:
            try:
                fenetre.destroy()
            except tk.TclError:
                pass
        self._vnc_dessiner(self.vnc_canvas)
        self.vnc_canvas.focus_set()

    def _build_terminal(self):
        self.term_q = queue.Queue()
        # Callbacks UI postés depuis les threads de diagnostic/assistant :
        # Tk n'est pas thread-safe, ils sont exécutés par _term_poll dans
        # le fil principal plutôt que via after() depuis un worker.
        self._term_ui_q = queue.Queue()
        self.term_onglets = []
        self._term_compteur_onglet = 0
        self._term_onglet_actif_id = None
        self._wsl_ok = _wsl_disponible()
        self.term_cb_mode = None
        config = charger_config_terminal()
        self.term_profils = config["profils"]
        self.term_historique = config["historique"]
        self.term_garde_fous = config.get("garde_fous", True)
        self.term_plein_ecran = config.get("plein_ecran", True)
        self.term_journal_multi = config.get("journal_multi", [])
        # Métriques de la police du terminal, pour convertir la taille du
        # widget en colonnes/lignes du PTY (lot 4).
        police = tkfont.Font(family=MONO, size=10)
        self._term_largeur_caractere = max(1, police.measure("M"))
        self._term_hauteur_ligne = max(1, police.metrics("linespace"))
        self._term_multi_annulation = None
        self._term_multi_en_cours = False
        self._term_recherche_positions = []
        self._term_recherche_index = -1

        haut = tk.Frame(self.page_terminal, bg=BG)
        haut.pack(fill="x", pady=(0, 6))

        if sys.platform == "win32":
            tk.Label(haut, text="Shell :", bg=BG, fg=MUTED, font=(FONT, 10)).pack(
                side="left", padx=(0, 4))
            self.term_mode_var = tk.StringVar(value="Windows (cmd.exe)")
            valeurs_mode = ["Windows (cmd.exe)", "Windows (PowerShell)", "Linux (WSL)"]
            self.term_cb_mode = ttk.Combobox(haut, textvariable=self.term_mode_var,
                                             values=valeurs_mode, state="readonly", width=20)
            self.term_cb_mode.pack(side="left", padx=(0, 12))
            self.term_cb_mode.bind("<<ComboboxSelected>>", self._term_mode_change)
            texte_aide = ("Les commandes s'exécutent avec les droits de ce poste. "
                          "« Windows (PowerShell) » lance powershell.exe directement. "
                          "« Linux (WSL) » lance un vrai shell Linux installé sur "
                          "cette machine (nécessite WSL)." if self._wsl_ok else
                          "« Windows (PowerShell) » lance powershell.exe directement. "
                          "« Linux (WSL) » nécessite d'installer WSL sur ce PC "
                          "(wsl --install, depuis une invite en administrateur).")
        else:
            self.term_mode_var = tk.StringVar(value="natif")
            nom_shell = os.environ.get("SHELL", "/bin/sh")
            texte_aide = (f"Terminal intégré ({nom_shell}) — les commandes s'exécutent avec "
                          "les droits de ce poste, exactement comme dans un terminal normal.")
        tk.Label(haut, text=texte_aide, bg=BG, fg=MUTED, font=(FONT, 10), wraplength=430,
                 justify="left").pack(side="left")
        self.btn_term_stop = ttk.Button(haut, text="Arrêter la commande", style="Danger.TButton",
                                        command=self._term_stop, state="disabled")
        self.btn_term_stop.pack(side="right")
        ttk.Button(haut, text="Effacer", style="Ghost.TButton",
                  command=self._term_effacer).pack(side="right", padx=(0, 8))

        barre = tk.Frame(self.page_terminal, bg=BG)
        barre.pack(fill="x", pady=(0, 6))
        for libelle, commande in (
                ("＋ Nouvel onglet", lambda: self._term_nouvel_onglet()),
                ("Fermer l'onglet", lambda: self._term_fermer_onglet()),
                ("Renommer", self._term_renommer_onglet),
                ("Profils…", self._term_dialogue_profils),
                ("Historique…", self._term_dialogue_historique),
                ("Rechercher (Ctrl+F)", self._term_ouvrir_recherche),
                ("Exporter la session…", self._term_exporter_session)):
            ttk.Button(barre, text=libelle, style="Petit.TButton",
                       command=commande).pack(side="left", padx=(0, 6))
        tk.Label(barre, text="● en cours · • activité en arrière-plan",
                 bg=BG, fg=MUTED, font=(FONT, 9), wraplength=220,
                 justify="left").pack(side="left", padx=(6, 0))

        barre2 = tk.Frame(self.page_terminal, bg=BG)
        barre2.pack(fill="x", pady=(0, 6))
        ttk.Button(barre2, text="Diagnostics…", style="Petit.TButton",
                   command=self._term_dialogue_diagnostics).pack(side="left")
        ttk.Button(barre2, text="Internet ne marche pas ?",
                   style="PetitAccent.TButton",
                   command=self._term_dialogue_internet).pack(
                       side="left", padx=(6, 0))
        ttk.Button(barre2, text="Multi-machines SSH…",
                   style="Petit.TButton",
                   command=self._term_dialogue_multi).pack(
                       side="left", padx=(6, 0))
        self.term_garde_fous_var = tk.BooleanVar(value=self.term_garde_fous)
        ttk.Checkbutton(
            barre2, text="Garde-fous (confirmation)",
            variable=self.term_garde_fous_var,
            command=self._term_garde_fous_change).pack(side="left", padx=(12, 0))
        # Interrupteur de repli du lot 4 : décoché, l'émulateur plein écran
        # est coupé et le rendu historique (séquences de curseur filtrées)
        # reprend la main, au cas où un programme exotique casse l'affichage.
        self.term_plein_ecran_var = tk.BooleanVar(value=self.term_plein_ecran)
        ttk.Checkbutton(
            barre2, text="Programmes plein écran",
            variable=self.term_plein_ecran_var,
            command=self._term_plein_ecran_change).pack(side="left", padx=(12, 0))
        admin = droits_admin_actuels()
        if admin:
            nom_admin = "Administrateur" if sys.platform == "win32" else "root"
            tk.Label(barre2, text=f"⚠ Droits {nom_admin}",
                     bg=BG, fg=RISK_COLORS["ÉLEVÉ"],
                     font=(FONT, 9, "bold")).pack(side="right")
        elif admin is False:
            tk.Label(barre2, text="Droits standard",
                     bg=BG, fg=MUTED, font=(FONT, 9)).pack(side="right")

        # La barre de saisie doit être empaquetée AVANT la zone de sortie :
        # en pack(), le premier widget à réclamer un côté (ici "bottom") voit
        # sa place réservée en priorité. Dans l'autre sens, la zone de sortie
        # (fill="both", expand=True) prend tout l'espace disponible en premier
        # et écrase la barre de saisie à hauteur nulle — invisible, impossible
        # d'y taper quoi que ce soit, bien que le code du champ soit correct.
        bas = tk.Frame(self.page_terminal, bg=BG)
        bas.pack(side="bottom", fill="x", pady=(6, 0))
        self.term_prompt_var = tk.StringVar()
        tk.Label(bas, textvariable=self.term_prompt_var, bg=BG, fg=ACCENT,
                 font=(MONO, 10, "bold")).pack(side="left")
        self.term_entry = ttk.Entry(bas, font=(MONO, 10))
        self.term_entry.pack(side="left", fill="x", expand=True, padx=(6, 8))
        self.term_entry.bind("<Return>", self._term_execute)
        self.term_entry.bind("<Up>", self._term_hist_haut)
        self.term_entry.bind("<Down>", self._term_hist_bas)
        self.btn_term_executer = ttk.Button(
            bas, text="Exécuter", style="Accent.TButton",
            command=self._term_execute)
        self.btn_term_executer.pack(side="right")

        # Barre de recherche (Ctrl+F), masquée jusqu'à son ouverture ; elle
        # s'empile juste au-dessus de la barre de saisie.
        self.term_recherche_barre = tk.Frame(self.page_terminal, bg=BG)
        tk.Label(self.term_recherche_barre, text="Rechercher :", bg=BG, fg=MUTED,
                 font=(FONT, 10)).pack(side="left")
        self.term_recherche_var = tk.StringVar()
        self.term_recherche_var.trace_add(
            "write", lambda *_: self._term_recherche_appliquer(voir=True))
        self.term_recherche_entry = ttk.Entry(
            self.term_recherche_barre, textvariable=self.term_recherche_var,
            font=(MONO, 10), width=32)
        self.term_recherche_entry.pack(side="left", padx=(6, 6))
        self.term_recherche_entry.bind(
            "<Return>", lambda _e: self._term_recherche_suivant(1))
        self.term_recherche_entry.bind(
            "<Shift-Return>", lambda _e: self._term_recherche_suivant(-1))
        self.term_recherche_entry.bind(
            "<Escape>", lambda _e: self._term_fermer_recherche())
        ttk.Button(self.term_recherche_barre, text="Précédent", style="Ghost.TButton",
                   command=lambda: self._term_recherche_suivant(-1)).pack(side="left")
        ttk.Button(self.term_recherche_barre, text="Suivant", style="Ghost.TButton",
                   command=lambda: self._term_recherche_suivant(1)).pack(
                       side="left", padx=(6, 6))
        self.term_recherche_compteur = tk.StringVar(value="")
        tk.Label(self.term_recherche_barre, textvariable=self.term_recherche_compteur,
                 bg=BG, fg=MUTED, font=(FONT, 10)).pack(side="left")
        ttk.Button(self.term_recherche_barre, text="Fermer (Échap)",
                   style="Ghost.TButton",
                   command=self._term_fermer_recherche).pack(side="right")
        self._term_recherche_visible = False

        self.term_notebook = ttk.Notebook(self.page_terminal, style="Liquid.TNotebook")
        self.term_notebook.pack(fill="both", expand=True)
        self.term_notebook.bind("<<NotebookTabChanged>>", self._term_onglet_change)
        self.term_notebook.bind("<Double-Button-1>", self._term_onglet_double_clic)
        self.term_notebook.bind("<Button-2>", self._term_onglet_clic_milieu)
        for widget in (self.term_entry, self.term_notebook):
            widget.bind("<Control-f>", lambda _e: self._term_ouvrir_recherche())
            widget.bind("<Control-t>", lambda _e: self._term_nouvel_onglet())
            widget.bind("<Control-w>", lambda _e: self._term_fermer_onglet())

        onglet = self._term_nouvel_onglet(titre="Terminal 1", activer=True)
        self._term_ecrit(f"Terminal prêt. Dossier de départ : {onglet['cwd']}\n",
                         "muted", onglet)
        self._term_ecrit("ssh fonctionne directement (installation automatique proposée si "
                         "absent) ; telnet est intégré nativement à ColaNet, aucune "
                         "installation requise (« telnet <hôte> [port] »).\n",
                         "muted", onglet)
        self._term_ecrit("Ctrl+T : nouvel onglet · Ctrl+W : fermer l'onglet · "
                         "Ctrl+F : rechercher dans la sortie · ↑/↓ : historique "
                         "des commandes (conservé entre les sessions).\n",
                         "muted", onglet)
        self._term_ecrit("Les programmes plein écran (vim, less, htop, nano…) "
                         "s'affichent en grille avec touches directes ; en "
                         "sortant, l'historique réapparaît. La case "
                         "« Programmes plein écran » permet de revenir à "
                         "l'ancien rendu si un programme casse l'affichage.\n",
                         "muted", onglet)
        if sys.platform == "win32" and not self._wsl_ok:
            self._term_ecrit("WSL non détecté : « Linux (WSL) » restera indisponible tant "
                             "qu'il n'est pas installé.\n", "muted", onglet)
        if sys.platform == "win32" and not HAS_WINPTY:
            self._term_ecrit("Le paquet « pywinpty » n'est pas installé : les commandes "
                             "interactives (ssh avec mot de passe, sudo...) proposeront "
                             "de l'installer automatiquement dès que tu en lances une.\n",
                             "muted", onglet)
        self.after(80, self._term_poll)

    # ── Onglets ──────────────────────────────────────────────────────────────
    def _term_nouvel_onglet(self, titre=None, commande=None, activer=True,
                            mode=None):
        self._term_compteur_onglet += 1
        numero = self._term_compteur_onglet
        cadre = tk.Frame(self.term_notebook, bg=PANEL,
                         highlightbackground=BORDER, highlightthickness=1)
        sortie = tk.Text(cadre, bg="#05080e", fg="#c9d6e8", bd=0,
                         highlightthickness=0, padx=10, pady=8, wrap="none",
                         font=(MONO, 10), state="disabled")
        sb = ttk.Scrollbar(cadre, orient="vertical", command=sortie.yview)
        sbh = ttk.Scrollbar(cadre, orient="horizontal", command=sortie.xview)
        sortie.configure(yscrollcommand=sb.set, xscrollcommand=sbh.set)
        sortie.grid(row=0, column=0, sticky="nsew")
        sb.grid(row=0, column=1, sticky="ns")
        sbh.grid(row=1, column=0, sticky="ew")
        cadre.rowconfigure(0, weight=1)
        cadre.columnconfigure(0, weight=1)
        sortie.tag_configure("prompt", foreground=ACCENT, font=(MONO, 10, "bold"))
        sortie.tag_configure("erreur", foreground=RISK_COLORS["ÉLEVÉ"])
        sortie.tag_configure("muted", foreground=MUTED)
        sortie.tag_configure("recherche", background="#5b4a1f", foreground="#ffffff")
        sortie.tag_configure("recherche_actuelle", background=ACCENT,
                             foreground="#ffffff")
        # Surlignage des marqueurs d'erreur (lot 2) : fond rouge sombre
        # lisible sur le fond du terminal, sans écraser les couleurs ANSI
        # du reste de la ligne. La recherche Ctrl+F reste au-dessus.
        sortie.tag_configure("erreur_sortie", background="#5c1a24",
                             foreground="#ffd7dd", font=(MONO, 10, "bold"))
        sortie.tag_raise("erreur_sortie")
        sortie.tag_raise("recherche")
        sortie.tag_raise("recherche_actuelle")
        sortie.bind("<Control-f>", lambda _e: self._term_ouvrir_recherche())
        sortie.bind("<Control-t>", lambda _e: self._term_nouvel_onglet())
        sortie.bind("<Control-w>", lambda _e: self._term_fermer_onglet())

        # Grille plein écran (lot 4) : même cellule que l'historique, masquée
        # tant que le programme n'a pas pris l'écran alternatif. L'historique
        # reste intact en dessous et réapparaît à la sortie du programme.
        grille = tk.Text(cadre, bg="#05080e", fg="#c9d6e8", bd=0,
                         highlightthickness=0, padx=10, pady=8, wrap="none",
                         font=(MONO, 10), state="disabled",
                         insertbackground="#c9d6e8")
        grille.grid(row=0, column=0, sticky="nsew")
        grille.grid_remove()
        grille.tag_configure("curseur", background=ACCENT, foreground="#05080e")

        cwd_natif = os.path.expanduser("~") or os.getcwd()
        onglet = {
            "id": numero,
            "titre": titre or f"Terminal {numero}",
            "cadre": cadre,
            "out": sortie,
            "session": None,
            "en_cours": False,
            "annulation": False,
            "ferme": False,
            "activite": False,
            "cwd_natif": cwd_natif,
            "cwd_wsl": "~",
            "cwd": "~" if mode == "wsl" else cwd_natif,
            "mode": mode or "natif",
            "saisie": commande or "",
            "hist_pos": len(self.term_historique),
            "ansi_etat": {"fg": None, "bg": None, "bold": False,
                          "italic": False, "underline": False},
            "ansi_reste": "",
            "ansi_tags": set(),
            "telnet_demarrage": "",
            "entrees_en_attente": [],
            # Lot 4 : émulateur d'écran propre à l'onglet, grille plein
            # écran et taille du PTY en colonnes/lignes.
            "emulateur": _EmulateurTerminal(80, 24),
            "grille": grille,
            "grille_tags": set(),
            "grille_signatures": [],
            "grille_nb_lignes": 0,
            "plein_ecran": False,
            "taille_term": (80, 24),
            "redim_apres": None,
            "rendu_planifie": False,
        }
        # En plein écran, TOUTES les touches vont au programme (Ctrl+F,
        # Ctrl+T… compris) : pas de raccourcis ColaNet sur la grille.
        grille.bind("<KeyPress>",
                    lambda e, o=onglet: self._term_touche_plein_ecran(e, o))
        grille.bind("<<Paste>>",
                    lambda e, o=onglet: self._term_coller_plein_ecran(o))
        grille.bind("<Button-1>", lambda _e: grille.focus_set())
        cadre.bind("<Configure>",
                   lambda e, o=onglet: self._term_cadre_redimensionne(e, o))
        self.term_onglets.append(onglet)
        self.term_notebook.add(cadre, text=onglet["titre"])
        if activer:
            self.term_notebook.select(cadre)
            self._term_activer_onglet(onglet)
            if commande:
                self.term_entry.delete(0, "end")
                self.term_entry.insert(0, commande)
                onglet["saisie"] = commande
            self.term_entry.focus_set()
        return onglet

    def _term_onglet_par_id(self, onglet_id):
        for onglet in self.term_onglets:
            if onglet["id"] == onglet_id and not onglet["ferme"]:
                return onglet
        return None

    def _term_actif(self):
        onglet = self._term_onglet_par_id(self._term_onglet_actif_id)
        if onglet is not None:
            return onglet
        return self.term_onglets[0] if self.term_onglets else None

    def _term_maj_titre_onglet(self, onglet):
        if onglet["ferme"]:
            return
        symbole = "● " if onglet["en_cours"] else ("• " if onglet["activite"] else "")
        try:
            self.term_notebook.tab(onglet["cadre"], text=symbole + onglet["titre"])
        except tk.TclError:
            pass

    def _term_activer_onglet(self, onglet):
        """Reflète l'onglet choisi dans les contrôles partagés (saisie,
        prompt, sélecteur de shell, bouton Arrêter)."""
        precedent = self._term_onglet_par_id(self._term_onglet_actif_id)
        if precedent is not None and precedent is not onglet:
            precedent["saisie"] = self.term_entry.get()
        self._term_onglet_actif_id = onglet["id"]
        onglet["activite"] = False
        self._term_maj_titre_onglet(onglet)
        # Alias de compatibilité pour le reste de l'app (focus, etc.).
        self.term_out = onglet["out"]
        self.term_cwd = onglet["cwd"]
        if sys.platform == "win32":
            self.term_mode_var.set(self._term_mode_libelle(onglet["mode"]))
        self.term_entry.delete(0, "end")
        if onglet["saisie"]:
            self.term_entry.insert(0, onglet["saisie"])
        self._term_maj_prompt(onglet)
        self._term_synchroniser_controles()
        if onglet.get("plein_ecran"):
            onglet["grille"].focus_set()
            self._term_demander_rendu_grille(onglet, tout=True)
        if getattr(self, "_term_recherche_visible", False):
            self._term_recherche_appliquer(voir=False)

    def _term_synchroniser_controles(self):
        onglet = self._term_actif()
        en_cours = bool(onglet and onglet["en_cours"])
        plein_ecran = bool(onglet and onglet.get("plein_ecran"))
        self.btn_term_stop.configure(state="normal" if en_cours else "disabled")
        # En plein écran, la saisie ligne ColaNet ne doit pas intercepter :
        # les touches partent directement au programme via la grille.
        self.term_entry.configure(state="disabled" if plein_ecran else "normal")
        if getattr(self, "btn_term_executer", None) is not None:
            self.btn_term_executer.configure(
                state="disabled" if plein_ecran else "normal")
        if self.term_cb_mode is not None:
            self.term_cb_mode.configure(
                state="disabled" if en_cours or plein_ecran else "readonly")

    def _term_onglet_change(self, _event=None):
        try:
            cadre = self.term_notebook.select()
        except tk.TclError:
            return
        for onglet in self.term_onglets:
            if str(onglet["cadre"]) == str(cadre):
                if onglet["id"] != self._term_onglet_actif_id:
                    self._term_activer_onglet(onglet)
                return

    def _term_onglet_double_clic(self, event):
        try:
            index = self.term_notebook.index(f"@{event.x},{event.y}")
            self.term_notebook.select(index)
        except tk.TclError:
            return
        self._term_renommer_onglet()

    def _term_onglet_clic_milieu(self, event):
        try:
            index = self.term_notebook.index(f"@{event.x},{event.y}")
            cadre = self.term_notebook.tabs()[index]
        except (tk.TclError, IndexError):
            return
        for onglet in list(self.term_onglets):
            if str(onglet["cadre"]) == str(cadre):
                self._term_fermer_onglet(onglet)
                return

    def _term_renommer_onglet(self):
        onglet = self._term_actif()
        if onglet is None:
            return
        nouveau = simpledialog.askstring(
            "Renommer l'onglet", "Nom de l'onglet :",
            initialvalue=onglet["titre"], parent=self)
        if nouveau is None:
            return
        nouveau = " ".join(nouveau.split())[:40]
        if nouveau:
            onglet["titre"] = nouveau
            self._term_maj_titre_onglet(onglet)

    def _term_fermer_onglet(self, onglet=None, confirmer=True):
        onglet = onglet or self._term_actif()
        if onglet is None or onglet["ferme"]:
            return False
        if onglet["en_cours"] and confirmer and not messagebox.askyesno(
                "Fermer l'onglet",
                f"Une commande tourne encore dans « {onglet['titre']} ». "
                "La fermer l'arrêtera. Continuer ?"):
            return False
        etait_actif = onglet["id"] == self._term_onglet_actif_id
        onglet["ferme"] = True
        if onglet["en_cours"]:
            self._term_stop(onglet, silencieux=True)
        self.term_onglets = [o for o in self.term_onglets if o is not onglet]
        try:
            self.term_notebook.forget(onglet["cadre"])
            onglet["cadre"].destroy()
        except tk.TclError:
            pass
        if not self.term_onglets:
            # Toujours garder un onglet utilisable.
            self._term_onglet_actif_id = None
            self._term_nouvel_onglet(activer=True)
        elif etait_actif:
            self._term_onglet_actif_id = None
            try:
                cadre = self.term_notebook.select()
            except tk.TclError:
                cadre = None
            cible = next((o for o in self.term_onglets
                          if str(o["cadre"]) == str(cadre)), self.term_onglets[0])
            self.term_notebook.select(cible["cadre"])
            self._term_activer_onglet(cible)
        return True

    # ── Mode shell / prompt ──────────────────────────────────────────────────
    def _term_mode_libelle(self, mode):
        return {"wsl": "Linux (WSL)",
                "powershell": "Windows (PowerShell)"}.get(
                    mode, "Windows (cmd.exe)")

    def _term_mode_actuel(self, onglet=None):
        onglet = onglet or self._term_actif()
        if onglet is not None:
            return onglet["mode"]
        if sys.platform != "win32":
            return "natif"
        valeur = self.term_mode_var.get()
        if valeur.startswith("Linux"):
            return "wsl"
        if valeur.startswith("Windows (PowerShell"):
            return "powershell"
        return "natif"

    def _term_mode_shell_citation(self, onglet=None):
        """Mode à passer à construire_commande_connexion pour citer les args."""
        mode = self._term_mode_actuel(onglet)
        if mode == "powershell":
            return "powershell"
        if mode == "wsl" or sys.platform != "win32":
            return "posix"
        return "cmd"

    def _term_mode_change(self, _=None):
        onglet = self._term_actif()
        if onglet is None:
            return
        valeur = self.term_mode_var.get()
        if valeur.startswith("Linux"):
            mode = "wsl"
        elif valeur.startswith("Windows (PowerShell"):
            mode = "powershell"
        else:
            mode = "natif"
        onglet["mode"] = mode
        if mode == "wsl" and not self._wsl_ok:
            self._term_ecrit("WSL ne semble pas installé ou accessible sur ce PC. "
                             "Installe-le avec « wsl --install » dans une invite de "
                             "commandes Windows en administrateur, redémarre, puis "
                             "réessaie.\n", "erreur", onglet)
        onglet["cwd"] = onglet["cwd_wsl"] if mode == "wsl" else onglet["cwd_natif"]
        self._term_maj_prompt(onglet)
        self._term_ecrit(f"— Shell actif : {self._term_mode_libelle(mode)} —\n",
                         "muted", onglet)

    def _term_maj_prompt(self, onglet=None):
        onglet = onglet or self._term_actif()
        if onglet is None:
            return
        mode = onglet["mode"]
        prefixe = {"wsl": "[WSL] ", "powershell": "[PS] "}.get(
            mode, "[cmd] " if sys.platform == "win32" else "")
        if onglet["id"] == self._term_onglet_actif_id:
            if onglet.get("plein_ecran"):
                self.term_prompt_var.set(
                    "Plein écran — touches directes au programme >")
            else:
                self.term_prompt_var.set(prefixe + onglet["cwd"] + " >")
            self.term_cwd = onglet["cwd"]

    # ── Plein écran / émulateur (lot 4) ──────────────────────────────────────
    def _term_plein_ecran_change(self):
        self.term_plein_ecran = bool(self.term_plein_ecran_var.get())
        self._term_sauver_config()
        if not self.term_plein_ecran:
            # Repli immédiat : tout onglet en grille revient à l'historique.
            for onglet in list(self.term_onglets):
                if onglet.get("plein_ecran"):
                    onglet["emulateur"].forcer_sortie_alternatif()
                    self._term_basculer_plein_ecran(onglet, False)
        self.status.set(
            "Programmes plein écran activés (vim, less, htop…)."
            if self.term_plein_ecran else
            "Programmes plein écran désactivés : ancien rendu du terminal.")

    def _term_cadre_redimensionne(self, event, onglet):
        # Anti-rebond : un redimensionnement de fenêtre génère une rafale
        # d'événements Configure, on ne propage au PTY que la taille finale.
        if onglet["ferme"] or event.width < 50 or event.height < 50:
            return
        if onglet["redim_apres"] is not None:
            try:
                self.after_cancel(onglet["redim_apres"])
            except tk.TclError:
                pass
        onglet["redim_apres"] = self.after(
            120, lambda o=onglet: self._term_appliquer_taille(o))

    def _term_taille_depuis_widget(self, onglet):
        cadre = onglet["cadre"]
        largeur = cadre.winfo_width()
        hauteur = cadre.winfo_height()
        if largeur < 50 or hauteur < 50:
            return onglet["taille_term"]
        # Padding des zones de texte (padx=10, pady=8) et barre de
        # défilement horizontale en bas du cadre.
        colonnes = int((largeur - 20) // self._term_largeur_caractere)
        lignes = int((hauteur - 16 - 18) // self._term_hauteur_ligne)
        return (max(20, min(300, colonnes)), max(5, min(100, lignes)))

    def _term_appliquer_taille(self, onglet):
        onglet["redim_apres"] = None
        if onglet["ferme"]:
            return
        taille = self._term_taille_depuis_widget(onglet)
        if taille == onglet["taille_term"]:
            return
        onglet["taille_term"] = taille
        onglet["emulateur"].redimensionner(*taille)
        session = onglet.get("session")
        if session is not None and hasattr(session, "redimensionner"):
            try:
                session.redimensionner(*taille)
            except Exception:
                pass
        if onglet.get("plein_ecran"):
            onglet["grille_signatures"] = []
            self._term_demander_rendu_grille(onglet, tout=True)

    def _term_basculer_plein_ecran(self, onglet, entrer):
        if onglet.get("plein_ecran") == entrer:
            if entrer:
                self._term_demander_rendu_grille(onglet)
            return
        onglet["plein_ecran"] = entrer
        cadre = onglet["cadre"]
        if entrer:
            onglet["out"].grid_remove()
            for enfant in cadre.grid_slaves():
                if enfant not in (onglet["out"], onglet["grille"]):
                    enfant.grid_remove()  # barres de défilement
            onglet["grille"].grid(row=0, column=0, sticky="nsew")
            onglet["grille_signatures"] = []
            self._term_rendre_grille(onglet, tout=True)
            if onglet["id"] == self._term_onglet_actif_id:
                onglet["grille"].focus_set()
        else:
            onglet["grille"].grid_remove()
            onglet["out"].grid(row=0, column=0, sticky="nsew")
            # Restaure les barres de défilement à leur place d'origine.
            enfants = cadre.winfo_children()
            for enfant in enfants:
                if enfant in (onglet["out"], onglet["grille"]):
                    continue
                if isinstance(enfant, ttk.Scrollbar):
                    orient = str(enfant.cget("orient"))
                    if orient == "vertical":
                        enfant.grid(row=0, column=1, sticky="ns")
                    else:
                        enfant.grid(row=1, column=0, sticky="ew")
            if onglet["id"] == self._term_onglet_actif_id:
                onglet["out"].see("end")
                self.term_entry.focus_set()
        self._term_maj_prompt(onglet)
        self._term_synchroniser_controles()

    def _term_tag_cellule(self, onglet, fg, bg, attrs, curseur=False):
        gras = bool(attrs & TERM_ATTR_GRAS)
        couleur_fg = couleur_ansi_hex(fg, True, gras)
        couleur_bg = couleur_ansi_hex(bg, False)
        if attrs & TERM_ATTR_INVERSE:
            couleur_fg, couleur_bg = couleur_bg, couleur_fg
        if attrs & TERM_ATTR_ATTENUE and fg is None:
            couleur_fg = "#8b98b8"
        if attrs & TERM_ATTR_INVISIBLE:
            couleur_fg = couleur_bg
        if curseur:
            couleur_fg, couleur_bg = "#05080e", ACCENT
        styles = []
        if gras:
            styles.append("bold")
        if attrs & TERM_ATTR_ITALIQUE:
            styles.append("italic")
        if attrs & TERM_ATTR_SOULIGNE:
            styles.append("underline")
        if attrs & TERM_ATTR_BARRE:
            styles.append("overstrike")
        nom = (f"cell_{couleur_fg[1:]}_{couleur_bg[1:]}_"
               f"{'-'.join(styles) or 'normal'}")
        if nom not in onglet["grille_tags"]:
            police = (MONO, 10, " ".join(styles)) if styles else (MONO, 10)
            onglet["grille"].tag_configure(
                nom, foreground=couleur_fg, background=couleur_bg, font=police)
            onglet["grille_tags"].add(nom)
        return nom

    def _term_demander_rendu_grille(self, onglet, tout=False):
        if onglet["ferme"] or not onglet.get("plein_ecran"):
            return
        if tout:
            onglet["grille_signatures"] = []
        if onglet["rendu_planifie"]:
            return
        onglet["rendu_planifie"] = True
        self.after_idle(lambda o=onglet: self._term_rendre_grille_planifie(o))

    def _term_rendre_grille_planifie(self, onglet):
        onglet["rendu_planifie"] = False
        if not onglet["ferme"] and onglet.get("plein_ecran"):
            self._term_rendre_grille(onglet)

    def _term_rendre_grille(self, onglet, tout=False):
        """Redessine les lignes modifiées de la grille (toutes si demandé ou
        si la taille a changé). Cache de tags par onglet, signatures par
        ligne pour ne pas retoucher ce qui n'a pas changé."""
        emu = onglet["emulateur"]
        grille = onglet["grille"]
        lignes_sale = emu.consommer_lignes_modifiees()
        if tout or onglet["grille_nb_lignes"] != emu.lignes \
                or not onglet["grille_signatures"]:
            lignes_sale = set(range(emu.lignes))
            onglet["grille_signatures"] = [None] * emu.lignes
        grille.configure(state="normal")
        if onglet["grille_nb_lignes"] != emu.lignes:
            grille.delete("1.0", "end")
            grille.insert("1.0", "\n".join([""] * emu.lignes))
            onglet["grille_nb_lignes"] = emu.lignes
        for y in sorted(lignes_sale):
            if y >= emu.lignes:
                continue
            cellules = [emu.cellule(x, y) for x in range(emu.colonnes)]
            curseur_x = emu.cx if (emu.curseur_visible and y == emu.cy) else -1
            signature = (tuple(cellules), curseur_x)
            if onglet["grille_signatures"][y] == signature:
                continue
            onglet["grille_signatures"][y] = signature
            grille.delete(f"{y + 1}.0", f"{y + 1}.end")
            # Regroupe les cellules contiguës de même apparence en un insert.
            morceaux = []  # (texte, tag)
            largeur_affichee = 0
            for x, (ch, fg, bg, attrs, largeur) in enumerate(cellules):
                if largeur == 0:
                    continue  # continuation d'un caractère large
                tag = self._term_tag_cellule(
                    onglet, fg, bg, attrs, curseur=(x == curseur_x))
                texte = ch if ch else " "
                if morceaux and morceaux[-1][1] == tag:
                    morceaux[-1] = (morceaux[-1][0] + texte, tag)
                else:
                    morceaux.append((texte, tag))
                largeur_affichee += largeur
            if largeur_affichee < emu.colonnes:
                tag = self._term_tag_cellule(onglet, None, None, 0)
                remplissage = " " * (emu.colonnes - largeur_affichee)
                if morceaux and morceaux[-1][1] == tag:
                    morceaux[-1] = (morceaux[-1][0] + remplissage, tag)
                else:
                    morceaux.append((remplissage, tag))
            for texte, tag in morceaux:
                grille.insert(f"{y + 1}.end", texte, tag)
        grille.configure(state="disabled")
        grille.see("1.0")

    def _term_envoyer_pty(self, onglet, texte):
        if not texte:
            return
        if onglet.get("session") is not None:
            onglet["session"].ecrire(texte)
        elif onglet.get("en_cours"):
            onglet["entrees_en_attente"].append(texte)

    def _term_touche_plein_ecran(self, event, onglet):
        if not onglet.get("plein_ecran"):
            return None
        # Coller : Ctrl+Maj+V / Cmd+V, le reste part au programme.
        if (event.keysym in ("v", "V")
                and event.state & 0x4 and event.state & 0x1) \
                or (event.keysym in ("v", "V") and event.state & 0x100000):
            return self._term_coller_plein_ecran(onglet)
        seq = sequence_touche_terminal(
            event.keysym, event.char, event.state,
            onglet["emulateur"].mode_curseur_application)
        self._term_envoyer_pty(onglet, seq)
        return "break"

    def _term_coller_plein_ecran(self, onglet):
        if not onglet.get("plein_ecran"):
            return None
        try:
            texte = self.clipboard_get()
        except tk.TclError:
            return "break"
        if onglet["emulateur"].collage_bracketed:
            texte = "\x1b[200~" + texte + "\x1b[201~"
        else:
            texte = texte.replace("\r\n", "\r").replace("\n", "\r")
        self._term_envoyer_pty(onglet, texte)
        return "break"

    # ── Affichage / ANSI ─────────────────────────────────────────────────────
    def _term_ecrit(self, texte, tag=None, onglet=None, surligner=True):
        onglet = onglet or self._term_actif()
        if onglet is None or onglet["ferme"]:
            return
        if tag is not None and onglet.get("plein_ecran"):
            # Message de l'appli (arrêt, erreur…) pendant un plein écran :
            # on restaure d'abord l'historique pour l'y afficher.
            onglet["emulateur"].forcer_sortie_alternatif()
            self._term_basculer_plein_ecran(onglet, False)
        sortie = onglet["out"]
        sortie.configure(state="normal")
        if tag is not None:
            # Message de l'appli elle-même (invite, erreur, info) : jamais de
            # code ANSI dedans, inséré tel quel avec son tag.
            sortie.insert("end", texte, tag)
        elif getattr(self, "term_plein_ecran", True) \
                and onglet.get("emulateur") is not None:
            # Lot 4 : l'émulateur suit tout le flux. Ce qui survient hors
            # écran alternatif va au rendu historique existant (couleurs
            # ANSI, surlignage, Ctrl+F) ; ce qui se passe dans l'écran
            # alternatif ne va que dans la grille.
            resultat = onglet["emulateur"].feed(texte)
            if resultat["normal"]:
                self._term_ecrit_ansi(resultat["normal"], onglet,
                                      surligner=surligner)
            for reponse in resultat["reponses"]:
                self._term_envoyer_pty(onglet, reponse)
            if onglet["emulateur"].plein_ecran_requis:
                if not onglet.get("plein_ecran"):
                    self._term_basculer_plein_ecran(onglet, True)
                else:
                    self._term_demander_rendu_grille(onglet)
            elif onglet.get("plein_ecran"):
                self._term_basculer_plein_ecran(onglet, False)
        else:
            # Émulateur coupé (interrupteur de repli) : rendu historique
            # d'origine, séquences de curseur filtrées.
            self._term_ecrit_ansi(texte, onglet, surligner=surligner)
        if onglet["id"] == self._term_onglet_actif_id \
                and not onglet.get("plein_ecran"):
            sortie.see("end")
        elif onglet["id"] != self._term_onglet_actif_id:
            onglet["activite"] = True
            self._term_maj_titre_onglet(onglet)
        sortie.configure(state="disabled")

    def _term_ecrit_ansi(self, texte, onglet, surligner=True):
        """Insère de la sortie de terminal en couleur : les séquences ANSI
        SGR (\\x1b[...m — couleurs, gras, reset) sont interprétées et
        appliquées comme des tags Tk sur le texte qui suit, au lieu d'être
        affichées telles quelles ou simplement supprimées. Les autres
        séquences d'échappement (déplacement du curseur, titre de fenêtre,
        modes spéciaux...) n'ont pas d'équivalent dans une zone de texte
        simple : elles sont retirées silencieusement, comme avant.

        L'état de couleur courant et un éventuel fragment de séquence coupé
        en fin de bloc sont conservés par onglet d'un appel à l'autre : un
        code ANSI peut très bien se retrouver à cheval sur deux lectures du
        pseudo-terminal."""
        data = onglet["ansi_reste"] + texte
        onglet["ansi_reste"] = ""
        pos = 0
        for m in _RE_ANSI_TOUT.finditer(data):
            if m.start() > pos:
                self._term_insere_segment_ansi(data[pos:m.start()], onglet, surligner)
            if m.group(1) is not None:
                self._term_maj_etat_ansi(m.group(1), onglet)
            pos = m.end()
        reste = data[pos:]
        idx_esc = reste.rfind("\x1b")
        if idx_esc != -1 and len(reste) - idx_esc <= 32:
            # Un "\x1b" en toute fin de bloc, sans le reste de la séquence :
            # probablement coupé par la lecture suivante. On le garde de
            # côté plutôt que de l'afficher brut ou de le perdre.
            self._term_insere_segment_ansi(reste[:idx_esc], onglet, surligner)
            onglet["ansi_reste"] = reste[idx_esc:]
        else:
            self._term_insere_segment_ansi(reste, onglet, surligner)

    def _term_insere_segment_ansi(self, texte, onglet, surligner=True):
        if not texte:
            return
        sortie = onglet["out"]
        etat = onglet["ansi_etat"]
        # Position d'insertion avant écriture, pour pouvoir surligner les
        # marqueurs d'erreur du segment sans rescanner tout l'historique.
        debut = sortie.index("end-1c")
        if etat["fg"] is None and etat["bg"] is None and not etat["bold"] \
                and not etat.get("italic") and not etat.get("underline"):
            sortie.insert("end", texte)
        else:
            nom_tag = (f"ansi_{etat['fg']}_{etat['bg']}_{int(etat['bold'])}"
                       f"_{int(bool(etat.get('italic')))}"
                       f"_{int(bool(etat.get('underline')))}")
            nom_tag = re.sub(r"[^A-Za-z0-9_]", "_", nom_tag)
            if nom_tag not in onglet["ansi_tags"]:
                options = {}
                if etat["fg"] is not None:
                    options["foreground"] = couleur_ansi_hex(
                        etat["fg"], True, etat["bold"]) \
                        if isinstance(etat["fg"], tuple) \
                        else _ANSI_FG.get(etat["fg"], "#c9d6e8")
                if etat["bg"] is not None:
                    options["background"] = couleur_ansi_hex(
                        etat["bg"], False) \
                        if isinstance(etat["bg"], tuple) \
                        else _ANSI_BG.get(etat["bg"], "#05080e")
                styles = []
                if etat["bold"]:
                    styles.append("bold")
                if etat.get("italic"):
                    styles.append("italic")
                if etat.get("underline"):
                    styles.append("underline")
                if styles:
                    options["font"] = (MONO, 10, " ".join(styles))
                sortie.tag_configure(nom_tag, **options)
                onglet["ansi_tags"].add(nom_tag)
                # Le surlignage d'erreur et la recherche restent au-dessus
                # des couleurs ANSI créées à la volée.
                sortie.tag_raise("erreur_sortie")
                sortie.tag_raise("recherche")
                sortie.tag_raise("recherche_actuelle")
            sortie.insert("end", texte, nom_tag)
        if surligner:
            for d, f in positions_marqueurs_erreur(texte):
                sortie.tag_add("erreur_sortie",
                               f"{debut}+{d}c", f"{debut}+{f}c")

    def _term_maj_etat_ansi(self, codes_str, onglet):
        # Même analyse SGR que l'émulateur (lot 4) : 16/256/truecolor,
        # gras, italique, souligné. fg/bg valent None, un code palette
        # historique (30-37…) ou un tuple ("idx"/"rgb", …).
        etat = onglet["ansi_etat"]
        _prefixe, params, _inter = _EmulateurTerminal._params_csi(codes_str)
        if not params:
            params = [[0]]
        i = 0
        while i < len(params):
            sous = params[i]
            code = sous[0] if sous and sous[0] is not None else 0
            if code == 0:
                etat.update(fg=None, bg=None, bold=False,
                            italic=False, underline=False)
            elif code == 1:
                etat["bold"] = True
            elif code == 3:
                etat["italic"] = True
            elif code == 4:
                etat["underline"] = True
            elif code == 22:
                etat["bold"] = False
            elif code == 23:
                etat["italic"] = False
            elif code == 24:
                etat["underline"] = False
            elif code == 39:
                etat["fg"] = None
            elif code == 49:
                etat["bg"] = None
            elif code in _ANSI_FG:
                etat["fg"] = code
            elif code in _ANSI_BG:
                etat["bg"] = code
            elif code in (38, 48, 58):
                couleur, consommes = \
                    _EmulateurTerminal._sgr_couleur_etendue(params, i)
                if couleur is not None:
                    if code == 38:
                        etat["fg"] = couleur
                    elif code == 48:
                        etat["bg"] = couleur
                i += consommes
            i += 1

    def _term_reset_ansi(self, onglet=None):
        onglet = onglet or self._term_actif()
        if onglet is not None:
            onglet["ansi_etat"] = {"fg": None, "bg": None, "bold": False,
                                   "italic": False, "underline": False}
            onglet["ansi_reste"] = ""

    def _term_effacer(self):
        onglet = self._term_actif()
        if onglet is None:
            return
        if onglet.get("plein_ecran"):
            # Efface l'écran visible (la grille), pas l'historique caché.
            onglet["emulateur"].effacer_ecran()
            self._term_demander_rendu_grille(onglet, tout=True)
            return
        onglet["out"].configure(state="normal")
        onglet["out"].delete("1.0", "end")
        onglet["out"].configure(state="disabled")
        self._term_reset_ansi(onglet)
        if self._term_recherche_visible:
            self._term_recherche_appliquer(voir=False)

    # ── Historique persistant ────────────────────────────────────────────────
    def _term_sauver_config(self):
        sauver_config_terminal({"profils": self.term_profils,
                                "historique": self.term_historique,
                                "garde_fous": getattr(
                                    self, "term_garde_fous", True),
                                "plein_ecran": getattr(
                                    self, "term_plein_ecran", True),
                                "journal_multi": getattr(
                                    self, "term_journal_multi", [])})

    def _term_garde_fous_change(self):
        self.term_garde_fous = bool(self.term_garde_fous_var.get())
        self._term_sauver_config()
        self.status.set(
            "Garde-fous activés : confirmation avant commande destructrice."
            if self.term_garde_fous else
            "Garde-fous désactivés (mode expert) : aucune confirmation "
            "avant commande destructrice.")

    def _term_ajouter_historique(self, commande, onglet=None):
        avant = self.term_historique
        self.term_historique = ajouter_historique_terminal(avant, commande)
        if self.term_historique != avant:
            self._term_sauver_config()
        onglet = onglet or self._term_actif()
        if onglet is not None:
            onglet["hist_pos"] = len(self.term_historique)

    def _term_hist_haut(self, _=None):
        onglet = self._term_actif()
        if onglet is None or not self.term_historique:
            return "break"
        onglet["hist_pos"] = max(0, onglet["hist_pos"] - 1)
        self.term_entry.delete(0, "end")
        self.term_entry.insert(0, self.term_historique[onglet["hist_pos"]])
        return "break"

    def _term_hist_bas(self, _=None):
        onglet = self._term_actif()
        if onglet is None or not self.term_historique:
            return "break"
        onglet["hist_pos"] = min(len(self.term_historique), onglet["hist_pos"] + 1)
        self.term_entry.delete(0, "end")
        if onglet["hist_pos"] < len(self.term_historique):
            self.term_entry.insert(0, self.term_historique[onglet["hist_pos"]])
        return "break"

    def _term_dialogue_historique(self):
        fen = tk.Toplevel(self)
        fen.title("Historique des commandes du terminal")
        fen.configure(bg=BG)
        fen.transient(self)
        self._centrer_fenetre(fen, 720, 460)
        tk.Label(fen, text="Double-clique une commande pour la remettre dans la "
                           "barre de saisie (↑/↓ y naviguent aussi).",
                 bg=BG, fg=MUTED, font=(FONT, 10)).pack(
                     anchor="w", padx=14, pady=(12, 8))
        cadre = tk.Frame(fen, bg=PANEL, highlightbackground=BORDER,
                         highlightthickness=1)
        cadre.pack(fill="both", expand=True, padx=14)
        liste = tk.Listbox(cadre, bg="#05080e", fg="#c9d6e8", bd=0,
                           highlightthickness=0, font=(MONO, 10),
                           selectbackground=ACCENT_DIM)
        sb = ttk.Scrollbar(cadre, orient="vertical", command=liste.yview)
        liste.configure(yscrollcommand=sb.set)
        liste.pack(side="left", fill="both", expand=True)
        sb.pack(side="right", fill="y")
        commandes = list(reversed(self.term_historique))
        for commande in commandes:
            liste.insert("end", commande)
        if commandes:
            liste.selection_set(0)

        def utiliser(_event=None):
            sel = liste.curselection()
            if not sel:
                return
            self.term_entry.delete(0, "end")
            self.term_entry.insert(0, commandes[sel[0]])
            fen.destroy()
            self.term_entry.focus_set()

        def effacer():
            if not messagebox.askyesno(
                    "Historique", "Effacer tout l'historique des commandes ?",
                    parent=fen):
                return
            self.term_historique = []
            for onglet in self.term_onglets:
                onglet["hist_pos"] = 0
            self._term_sauver_config()
            fen.destroy()

        liste.bind("<Double-Button-1>", utiliser)
        liste.bind("<Return>", utiliser)
        boutons = tk.Frame(fen, bg=BG)
        boutons.pack(fill="x", padx=14, pady=12)
        ttk.Button(boutons, text="Utiliser", style="Accent.TButton",
                   command=utiliser).pack(side="left")
        ttk.Button(boutons, text="Tout effacer", style="Danger.TButton",
                   command=effacer).pack(side="left", padx=(8, 0))
        ttk.Button(boutons, text="Fermer", style="Ghost.TButton",
                   command=fen.destroy).pack(side="right")
        liste.focus_set()

    # ── Recherche dans la sortie (Ctrl+F) ────────────────────────────────────
    def _term_ouvrir_recherche(self):
        onglet = self._term_actif()
        if onglet is not None and onglet.get("plein_ecran"):
            # Ctrl+F appartient au programme plein écran ; la recherche
            # ColaNet porte sur l'historique, visible à la sortie.
            self.status.set("Recherche indisponible en plein écran : "
                            "quitte le programme pour retrouver l'historique.")
            return "break"
        if not self._term_recherche_visible:
            self.term_recherche_barre.pack(side="bottom", fill="x", pady=(6, 0))
            self._term_recherche_visible = True
        self._term_recherche_appliquer(voir=True)
        self.term_recherche_entry.focus_set()
        self.term_recherche_entry.select_range(0, "end")
        return "break"

    def _term_fermer_recherche(self):
        onglet = self._term_actif()
        if onglet is not None:
            onglet["out"].tag_remove("recherche", "1.0", "end")
            onglet["out"].tag_remove("recherche_actuelle", "1.0", "end")
        self._term_recherche_positions = []
        self._term_recherche_index = -1
        self.term_recherche_compteur.set("")
        if self._term_recherche_visible:
            self.term_recherche_barre.pack_forget()
            self._term_recherche_visible = False
        self.term_entry.focus_set()
        return "break"

    def _term_recherche_appliquer(self, voir=False):
        onglet = self._term_actif()
        if onglet is None or not getattr(self, "_term_recherche_visible", False):
            return
        sortie = onglet["out"]
        sortie.tag_remove("recherche", "1.0", "end")
        sortie.tag_remove("recherche_actuelle", "1.0", "end")
        requete = self.term_recherche_var.get()
        texte = sortie.get("1.0", "end-1c")
        brutes = positions_recherche_terminal(texte, requete)
        self._term_recherche_positions = [
            (f"1.0+{debut}c", f"1.0+{fin}c") for debut, fin in brutes]
        for debut, fin in self._term_recherche_positions:
            sortie.tag_add("recherche", debut, fin)
        if not self._term_recherche_positions:
            self._term_recherche_index = -1
            self.term_recherche_compteur.set(
                "Aucun résultat" if requete else "")
            return
        if not 0 <= self._term_recherche_index < len(self._term_recherche_positions):
            self._term_recherche_index = 0
        self._term_recherche_marquer(voir=voir)

    def _term_recherche_marquer(self, voir=True):
        onglet = self._term_actif()
        if onglet is None or not self._term_recherche_positions:
            return
        sortie = onglet["out"]
        sortie.tag_remove("recherche_actuelle", "1.0", "end")
        debut, fin = self._term_recherche_positions[self._term_recherche_index]
        sortie.tag_add("recherche_actuelle", debut, fin)
        sortie.tag_raise("recherche_actuelle")
        if voir:
            sortie.see(debut)
        self.term_recherche_compteur.set(
            f"{self._term_recherche_index + 1}/{len(self._term_recherche_positions)}")

    def _term_recherche_suivant(self, sens=1):
        if not self._term_recherche_positions:
            self._term_recherche_appliquer(voir=True)
            return "break"
        self._term_recherche_index = (
            self._term_recherche_index + sens) % len(self._term_recherche_positions)
        self._term_recherche_marquer(voir=True)
        return "break"

    # ── Export de session ────────────────────────────────────────────────────
    def _term_exporter_session(self):
        onglet = self._term_actif()
        if onglet is None:
            return
        maintenant = datetime.datetime.now()
        chemin = filedialog.asksaveasfilename(
            title="Exporter la session du terminal",
            initialfile=nom_fichier_export_terminal(onglet["titre"], maintenant),
            defaultextension=".log",
            filetypes=[("Journal", "*.log"), ("Texte", "*.txt")])
        if not chemin:
            return
        if onglet.get("plein_ecran"):
            contenu = onglet["emulateur"].texte_ecran()
        else:
            contenu = onglet["out"].get("1.0", "end-1c")
        entete = (f"ColaNet — session terminal « {onglet['titre']} »\n"
                  f"Exportée le {maintenant.strftime('%d/%m/%Y à %H:%M:%S')}\n"
                  f"{'-' * 60}\n")
        try:
            with open(chemin, "w", encoding="utf-8") as f:
                f.write(entete)
                f.write(contenu)
                if contenu and not contenu.endswith("\n"):
                    f.write("\n")
        except OSError as e:
            messagebox.showerror("Export de session", str(e))
            return
        self.status.set(f"Session exportée : {chemin}")

    # ── Profils de connexion ─────────────────────────────────────────────────
    def _term_lancer_profil(self, profil):
        profil = normaliser_profil_terminal(profil)
        onglet = self._term_nouvel_onglet(titre=profil["nom"], activer=True)
        if profil["protocole"] == "telnet":
            onglet["telnet_demarrage"] = profil["commande_demarrage"]
        commande = construire_commande_connexion(
            profil, self._term_mode_shell_citation(onglet))
        self._term_executer_commande(onglet, commande)
        return onglet

    def _term_dialogue_profils(self):
        fen = tk.Toplevel(self)
        fen.title("Profils de connexion du terminal")
        fen.configure(bg=BG)
        fen.transient(self)
        self._centrer_fenetre(fen, 860, 520)
        tk.Label(fen, text="Profils SSH/Telnet sauvegardés localement. "
                           "Aucun mot de passe n'est stocké : il sera demandé "
                           "dans le terminal à la connexion.",
                 bg=BG, fg=MUTED, font=(FONT, 10), wraplength=820,
                 justify="left").pack(anchor="w", padx=14, pady=(12, 8))
        corps = tk.Frame(fen, bg=BG)
        corps.pack(fill="both", expand=True, padx=14)
        gauche = tk.Frame(corps, bg=PANEL, highlightbackground=BORDER,
                          highlightthickness=1)
        gauche.pack(side="left", fill="y")
        liste = tk.Listbox(gauche, bg="#05080e", fg="#c9d6e8", bd=0,
                           highlightthickness=0, font=(FONT, 10), width=30,
                           selectbackground=ACCENT_DIM)
        liste.pack(fill="both", expand=True)
        droite = tk.Frame(corps, bg=BG)
        droite.pack(side="left", fill="both", expand=True, padx=(14, 0))
        droite.columnconfigure(1, weight=1)
        variables = {cle: tk.StringVar() for cle in
                     ("nom", "protocole", "hote", "port", "utilisateur",
                      "cle", "commande_demarrage")}
        variables["protocole"].set("ssh")
        variables["port"].set("22")
        champs = (("Nom", "nom"), ("Protocole", "protocole"),
                  ("Hôte", "hote"), ("Port", "port"),
                  ("Utilisateur", "utilisateur"),
                  ("Clé SSH (chemin, optionnel)", "cle"),
                  ("Commande de démarrage (optionnel)", "commande_demarrage"))
        for ligne, (libelle, cle) in enumerate(champs):
            tk.Label(droite, text=libelle, bg=BG, fg=MUTED,
                     font=(FONT, 10)).grid(row=ligne, column=0, sticky="w",
                                           pady=4, padx=(0, 10))
            if cle == "protocole":
                widget = ttk.Combobox(droite, textvariable=variables[cle],
                                      values=["ssh", "telnet"], state="readonly")
            else:
                widget = ttk.Entry(droite, textvariable=variables[cle],
                                   font=(MONO, 10))
            widget.grid(row=ligne, column=1, sticky="ew", pady=4)
            if cle == "cle":
                def choisir_cle():
                    chemin = filedialog.askopenfilename(
                        title="Choisir la clé privée SSH", parent=fen)
                    if chemin:
                        variables["cle"].set(chemin)
                ttk.Button(droite, text="Parcourir…", style="Ghost.TButton",
                           command=choisir_cle).grid(row=ligne, column=2,
                                                     padx=(8, 0), pady=4)

        def rafraichir_liste(selection=None):
            liste.delete(0, "end")
            for profil in self.term_profils:
                liste.insert("end", f"{profil['nom']}  "
                                    f"({profil['protocole']}://{profil['hote']}:"
                                    f"{profil['port']})")
            if selection is not None and 0 <= selection < len(self.term_profils):
                liste.selection_set(selection)

        def remplir(profil):
            for cle, var in variables.items():
                var.set(str(profil.get(cle, "")))

        def profil_formulaire():
            return normaliser_profil_terminal(
                {cle: var.get() for cle, var in variables.items()})

        def selection():
            sel = liste.curselection()
            return sel[0] if sel else None

        def sur_selection(_event=None):
            idx = selection()
            if idx is not None:
                remplir(self.term_profils[idx])

        def nouveau():
            liste.selection_clear(0, "end")
            remplir({"nom": "", "protocole": "ssh", "hote": "", "port": 22,
                     "utilisateur": "", "cle": "", "commande_demarrage": ""})

        def enregistrer():
            try:
                profil = profil_formulaire()
            except ValueError as e:
                messagebox.showerror("Profil", str(e), parent=fen)
                return None
            idx = selection()
            if idx is None:
                # Même nom = mise à jour plutôt que doublon.
                idx = next((i for i, p in enumerate(self.term_profils)
                            if p["nom"].lower() == profil["nom"].lower()), None)
            if idx is None:
                if len(self.term_profils) >= TERM_PROFILS_MAX:
                    messagebox.showerror(
                        "Profil", f"Maximum {TERM_PROFILS_MAX} profils.", parent=fen)
                    return None
                self.term_profils.append(profil)
                idx = len(self.term_profils) - 1
            else:
                self.term_profils[idx] = profil
            self._term_sauver_config()
            rafraichir_liste(idx)
            return profil

        def supprimer():
            idx = selection()
            if idx is None:
                messagebox.showinfo("Profil", "Sélectionne d'abord un profil.",
                                    parent=fen)
                return
            if not messagebox.askyesno(
                    "Profil", f"Supprimer le profil « {self.term_profils[idx]['nom']} » ?",
                    parent=fen):
                return
            del self.term_profils[idx]
            self._term_sauver_config()
            rafraichir_liste()
            nouveau()

        def connecter():
            profil = enregistrer()
            if profil is None:
                return
            fen.destroy()
            self._nav("terminal")
            self._term_lancer_profil(profil)

        liste.bind("<<ListboxSelect>>", sur_selection)
        liste.bind("<Double-Button-1>", lambda _e: connecter())
        boutons = tk.Frame(fen, bg=BG)
        boutons.pack(fill="x", padx=14, pady=12)
        ttk.Button(boutons, text="Nouveau", style="Ghost.TButton",
                   command=nouveau).pack(side="left")
        ttk.Button(boutons, text="Enregistrer", style="Ghost.TButton",
                   command=enregistrer).pack(side="left", padx=(8, 0))
        ttk.Button(boutons, text="Supprimer", style="Danger.TButton",
                   command=supprimer).pack(side="left", padx=(8, 0))
        ttk.Button(boutons, text="Connecter", style="Accent.TButton",
                   command=connecter).pack(side="left", padx=(8, 0))
        ttk.Button(boutons, text="Fermer", style="Ghost.TButton",
                   command=fen.destroy).pack(side="right")
        rafraichir_liste(0 if self.term_profils else None)
        if self.term_profils:
            remplir(self.term_profils[0])

    # ── Diagnostics prédéfinis (lot 2) ───────────────────────────────────────
    def _term_mode_diagnostic(self, onglet=None):
        """Mode de génération des commandes de diagnostic pour le shell de
        l'onglet : posix/darwin/wsl/cmd/powershell."""
        mode = self._term_mode_actuel(onglet)
        if mode in ("wsl", "powershell"):
            return mode
        if sys.platform == "win32":
            return "cmd"
        return "darwin" if sys.platform == "darwin" else "posix"

    def _term_lancer_diagnostic(self, diagnostic, nouvel_onglet=True):
        commande = diagnostic.get("commande")
        if not commande:
            messagebox.showinfo(
                "Diagnostic",
                diagnostic.get("indisponible") or
                "Ce diagnostic n'est pas disponible sur ce poste.")
            return None
        actif = self._term_actif()
        mode = actif["mode"] if actif else "natif"
        if nouvel_onglet or actif is None or actif["en_cours"]:
            # Nouvel onglet par défaut, et toujours si une session tourne
            # dans l'onglet actif : on n'écrase jamais un SSH en cours.
            onglet = self._term_nouvel_onglet(
                titre=diagnostic["titre"][:40], activer=True, mode=mode)
        else:
            onglet = actif
        self._term_ecrit(f"— Diagnostic : {diagnostic['titre']} —\n"
                         f"{diagnostic['explication']}\n", "muted", onglet)
        self._term_executer_commande(onglet, commande)
        return onglet

    def _term_dialogue_diagnostics(self):
        onglet_actif = self._term_actif()
        mode = self._term_mode_diagnostic(onglet_actif)
        fen = tk.Toplevel(self)
        fen.title("Diagnostics réseau prédéfinis")
        fen.configure(bg=BG)
        fen.transient(self)
        self._centrer_fenetre(fen, 820, 540)
        tk.Label(fen, text="Commandes de diagnostic adaptées au shell de "
                           "l'onglet actif, préremplies avec la passerelle "
                           "et le DNS détectés sur ce poste quand c'est "
                           "possible. Le lancement se fait dans un nouvel "
                           "onglet, sans toucher aux sessions en cours.",
                 bg=BG, fg=MUTED, font=(FONT, 10), wraplength=780,
                 justify="left").pack(anchor="w", padx=14, pady=(12, 8))
        contexte_var = tk.StringVar(value="Détection de la passerelle et du DNS…")
        tk.Label(fen, textvariable=contexte_var, bg=BG, fg=MUTED,
                 font=(FONT, 9)).pack(anchor="w", padx=14)
        corps = tk.Frame(fen, bg=BG)
        corps.pack(fill="both", expand=True, padx=14, pady=(8, 0))
        gauche = tk.Frame(corps, bg=PANEL, highlightbackground=BORDER,
                          highlightthickness=1)
        gauche.pack(side="left", fill="y")
        liste = tk.Listbox(gauche, bg="#05080e", fg="#c9d6e8", bd=0,
                           highlightthickness=0, font=(FONT, 10), width=38,
                           selectbackground=ACCENT_DIM)
        liste.pack(fill="both", expand=True)
        droite = tk.Frame(corps, bg=BG)
        droite.pack(side="left", fill="both", expand=True, padx=(14, 0))
        titre_var = tk.StringVar()
        tk.Label(droite, textvariable=titre_var, bg=BG, fg=FG,
                 font=(FONT, 12, "bold"), wraplength=420,
                 justify="left").pack(anchor="w")
        explication_var = tk.StringVar()
        tk.Label(droite, textvariable=explication_var, bg=BG, fg=MUTED,
                 font=(FONT, 10), wraplength=420,
                 justify="left").pack(anchor="w", pady=(6, 10))
        tk.Label(droite, text="Commande qui sera exécutée :", bg=BG,
                 fg=MUTED, font=(FONT, 9)).pack(anchor="w")
        commande_var = tk.StringVar()
        tk.Label(droite, textvariable=commande_var, bg="#05080e",
                 fg="#c9d6e8", font=(MONO, 10), wraplength=420,
                 justify="left", padx=8, pady=6).pack(anchor="w", fill="x",
                                                      pady=(4, 0))
        etat = {"diagnostics": diagnostics_terminal(mode, {})}

        def selection():
            sel = liste.curselection()
            return sel[0] if sel else None

        def rafraichir():
            liste.delete(0, "end")
            for diag in etat["diagnostics"]:
                suffixe = "" if diag["commande"] else " (indisponible)"
                liste.insert("end", diag["titre"] + suffixe)
            if etat["diagnostics"]:
                liste.selection_set(0)
                sur_selection()

        def sur_selection(_event=None):
            idx = selection()
            if idx is None:
                return
            diag = etat["diagnostics"][idx]
            titre_var.set(diag["titre"])
            explication_var.set(diag["explication"])
            commande_var.set(diag["commande"] or
                             diag.get("indisponible") or "Indisponible.")

        def lancer(nouvel_onglet=True):
            idx = selection()
            if idx is None:
                return
            diag = etat["diagnostics"][idx]
            if not diag["commande"]:
                messagebox.showinfo("Diagnostic",
                                    diag.get("indisponible") or
                                    "Diagnostic indisponible.", parent=fen)
                return
            fen.destroy()
            self._nav("terminal")
            self._term_lancer_diagnostic(diag, nouvel_onglet=nouvel_onglet)

        liste.bind("<<ListboxSelect>>", sur_selection)
        liste.bind("<Double-Button-1>", lambda _e: lancer(True))
        boutons = tk.Frame(fen, bg=BG)
        boutons.pack(fill="x", padx=14, pady=12)
        ttk.Button(boutons, text="Lancer dans un nouvel onglet",
                   style="Accent.TButton",
                   command=lambda: lancer(True)).pack(side="left")
        btn_actif = ttk.Button(boutons, text="Lancer dans l'onglet actif",
                               style="Ghost.TButton",
                               command=lambda: lancer(False))
        btn_actif.pack(side="left", padx=(8, 0))
        if onglet_actif is not None and onglet_actif["en_cours"]:
            btn_actif.configure(state="disabled")
        ttk.Button(boutons, text="Fermer", style="Ghost.TButton",
                   command=fen.destroy).pack(side="right")
        rafraichir()

        def detecter():
            contexte = detecter_contexte_reseau()

            def appliquer():
                if not fen.winfo_exists():
                    return
                etat["diagnostics"] = diagnostics_terminal(mode, contexte)
                morceaux = []
                if contexte.get("ip_locale"):
                    morceaux.append(f"IP locale : {contexte['ip_locale']}")
                if contexte.get("passerelle"):
                    morceaux.append(f"Passerelle : {contexte['passerelle']}")
                if contexte.get("dns"):
                    morceaux.append(f"DNS : {contexte['dns']}")
                contexte_var.set(" · ".join(morceaux) if morceaux else
                                 "Passerelle/DNS non détectés sur ce poste.")
                rafraichir()
            self._term_ui_post(appliquer)
        threading.Thread(target=detecter, daemon=True).start()

    # ── Assistant « Internet ne marche pas » (lot 2) ─────────────────────────
    def _term_dialogue_internet(self):
        fen = tk.Toplevel(self)
        fen.title("Internet ne marche pas ?")
        fen.configure(bg=BG)
        fen.transient(self)
        self._centrer_fenetre(fen, 760, 600)
        tk.Label(fen, text="ColaNet teste la chaîne complète, dans l'ordre : "
                           "ce poste, ta box, le DNS, Internet, puis HTTPS. "
                           "Chaque test a un délai maximal ; tu peux annuler "
                           "à tout moment.",
                 bg=BG, fg=MUTED, font=(FONT, 10), wraplength=720,
                 justify="left").pack(anchor="w", padx=14, pady=(12, 10))

        lignes = {}
        for cle, libelle in ETAPES_DIAGNOSTIC_INTERNET:
            cadre = tk.Frame(fen, bg=PANEL, highlightbackground=BORDER,
                             highlightthickness=1)
            cadre.pack(fill="x", padx=14, pady=3)
            icone = tk.Label(cadre, text="…", bg=PANEL, fg=MUTED,
                             font=(FONT, 12, "bold"), width=3)
            icone.pack(side="left", padx=(8, 0), pady=6)
            textes = tk.Frame(cadre, bg=PANEL)
            textes.pack(side="left", fill="x", expand=True, pady=6)
            tk.Label(textes, text=libelle, bg=PANEL, fg=FG,
                     font=(FONT, 10, "bold")).pack(anchor="w")
            detail_var = tk.StringVar(value="En attente…")
            tk.Label(textes, textvariable=detail_var, bg=PANEL, fg=MUTED,
                     font=(FONT, 9), wraplength=620,
                     justify="left").pack(anchor="w")
            lignes[cle] = (icone, detail_var)

        verdict_var = tk.StringVar(value="Diagnostic en cours…")
        tk.Label(fen, textvariable=verdict_var, bg=BG, fg=FG,
                 font=(FONT, 11, "bold"), wraplength=720,
                 justify="left").pack(anchor="w", padx=14, pady=(12, 2))
        conseils = tk.Text(fen, bg="#05080e", fg="#c9d6e8", bd=0,
                           highlightthickness=1, highlightbackground=BORDER,
                           font=(FONT, 10), wrap="word", height=9,
                           state="disabled")
        conseils.pack(fill="both", expand=True, padx=14, pady=(4, 0))

        annulation = threading.Event()
        etat = {"termine": False, "rapport": ""}

        boutons = tk.Frame(fen, bg=BG)
        boutons.pack(fill="x", padx=14, pady=12)
        btn_annuler = ttk.Button(boutons, text="Annuler le diagnostic",
                                 style="Danger.TButton",
                                 command=annulation.set)
        btn_annuler.pack(side="left")
        btn_onglet = ttk.Button(boutons, text="Afficher dans un onglet",
                                style="Ghost.TButton", state="disabled",
                                command=lambda: self._term_rapport_internet_onglet(
                                    etat["rapport"]))
        btn_onglet.pack(side="left", padx=(8, 0))

        def fermer():
            annulation.set()
            fen.destroy()
        ttk.Button(boutons, text="Fermer", style="Ghost.TButton",
                   command=fermer).pack(side="right")
        fen.protocol("WM_DELETE_WINDOW", fermer)

        def progression(cle, etat_test, detail):
            def appliquer():
                if not fen.winfo_exists() or cle not in lignes:
                    return
                icone, detail_var = lignes[cle]
                symbole, couleur = {
                    True: ("✅", "#4ade80"),
                    False: ("❌", RISK_COLORS["ÉLEVÉ"]),
                    None: ("—", MUTED)}.get(etat_test, ("…", MUTED))
                icone.configure(text=symbole, fg=couleur)
                detail_var.set(detail or "")
            self._term_ui_post(appliquer)

        def travail():
            contexte = detecter_contexte_reseau()
            resultats, details, verdict = executer_diagnostic_internet(
                contexte=contexte, annulation=annulation,
                progression=progression)
            rapport_lignes = ["Diagnostic « Internet ne marche pas »", ""]
            for cle, libelle in ETAPES_DIAGNOSTIC_INTERNET:
                symbole = {True: "[OK]", False: "[ÉCHEC]",
                           None: "[NON TESTÉ]"}.get(resultats.get(cle), "[?]")
                rapport_lignes.append(f"{symbole} {libelle}")
                if details.get(cle):
                    rapport_lignes.append(f"    {details[cle]}")
            rapport_lignes += ["", verdict["titre"], verdict["cause"], "",
                               "Prochaines étapes :"]
            rapport_lignes += [f"- {c}" for c in verdict["conseils"]]
            rapport = "\n".join(rapport_lignes) + "\n"

            def terminer():
                if not fen.winfo_exists():
                    return
                etat["termine"] = True
                etat["rapport"] = rapport
                verdict_var.set(verdict["titre"])
                conseils.configure(state="normal")
                conseils.delete("1.0", "end")
                conseils.insert("end", verdict["cause"] + "\n\n"
                                       "Prochaines étapes :\n")
                for conseil in verdict["conseils"]:
                    conseils.insert("end", f"• {conseil}\n")
                conseils.configure(state="disabled")
                btn_annuler.configure(state="disabled")
                btn_onglet.configure(state="normal")
            self._term_ui_post(terminer)
        threading.Thread(target=travail, daemon=True).start()

    def _term_rapport_internet_onglet(self, rapport):
        if not rapport:
            return
        self._nav("terminal")
        onglet = self._term_nouvel_onglet(titre="Diagnostic Internet",
                                          activer=True)
        self._term_ecrit(rapport, "muted", onglet)

    # ── Garde-fous sur les commandes destructrices (lot 2) ───────────────────
    def _term_confirmer_commande_destructrice(self, commande, alerte):
        """Dialogue de confirmation modal. Retourne True si l'utilisateur
        confirme l'exécution. La case « mode expert » désactive les
        garde-fous de façon persistante, uniquement si la commande est
        effectivement lancée."""
        fen = tk.Toplevel(self)
        fen.title("Commande destructrice détectée")
        fen.configure(bg=BG)
        fen.transient(self)
        self._centrer_fenetre(fen, 640, 380)
        fen.grab_set()
        tk.Label(fen, text=f"⚠ {alerte['risque']}", bg=BG,
                 fg=RISK_COLORS["ÉLEVÉ"], font=(FONT, 13, "bold"),
                 wraplength=600, justify="left").pack(
                     anchor="w", padx=16, pady=(16, 8))
        tk.Label(fen, text=alerte["explication"], bg=BG, fg=FG,
                 font=(FONT, 10), wraplength=600,
                 justify="left").pack(anchor="w", padx=16)
        tk.Label(fen, text="Commande saisie :", bg=BG, fg=MUTED,
                 font=(FONT, 9)).pack(anchor="w", padx=16, pady=(12, 2))
        tk.Label(fen, text=commande, bg="#05080e", fg="#c9d6e8",
                 font=(MONO, 10), wraplength=600, justify="left",
                 padx=8, pady=6).pack(anchor="w", fill="x", padx=16)
        tk.Label(fen, text="Ce garde-fou ne couvre que les commandes saisies "
                           "dans ColaNet, pas ce que lancent ensuite les "
                           "scripts ou programmes démarrés depuis le terminal.",
                 bg=BG, fg=MUTED, font=(FONT, 9), wraplength=600,
                 justify="left").pack(anchor="w", padx=16, pady=(10, 0))
        expert_var = tk.BooleanVar(value=False)
        ttk.Checkbutton(
            fen, text="Ne plus demander (mode expert : désactive les "
                      "garde-fous, réactivables dans le terminal)",
            variable=expert_var).pack(anchor="w", padx=16, pady=(12, 0))
        resultat = {"confirme": False}

        def confirmer():
            resultat["confirme"] = True
            if expert_var.get():
                self.term_garde_fous = False
                if getattr(self, "term_garde_fous_var", None) is not None:
                    self.term_garde_fous_var.set(False)
                self._term_sauver_config()
            fen.destroy()

        boutons = tk.Frame(fen, bg=BG)
        boutons.pack(fill="x", padx=16, pady=16, side="bottom")
        ttk.Button(boutons, text="Annuler (ne pas exécuter)",
                   style="Accent.TButton",
                   command=fen.destroy).pack(side="left")
        ttk.Button(boutons, text="Exécuter quand même",
                   style="Danger.TButton",
                   command=confirmer).pack(side="right")
        fen.protocol("WM_DELETE_WINDOW", fen.destroy)
        fen.wait_window()
        return resultat["confirme"]

    # ── Connexion depuis un appareil scanné ──────────────────────────────────
    def _term_port_ssh_detecte(self, ip):
        """Port SSH réellement détecté ouvert sur l'appareil, sinon None.

        Sert au mode multi-machines : seuls les appareils de confiance avec
        un SSH détecté sont proposés comme cibles."""
        arr = self.states.get(ip)
        if arr is None:
            return None
        if arr[22] == ST_OPEN:
            return 22
        for port in self.scanned_ports:
            if arr[port] != ST_OPEN:
                continue
            service = (service_name(port) or "").lower()
            resultat = self.res_map.get((ip, port))
            if resultat is not None:
                service += " " + (resultat.service or "").lower()
            if "ssh" in service:
                return port
        return None

    def _term_port_detecte(self, ip, protocole):
        """Port SSH/Telnet réellement ouvert sur l'appareil, sinon le port
        standard du protocole."""
        defaut = 22 if protocole == "ssh" else 23
        if protocole == "ssh":
            return self._term_port_ssh_detecte(ip) or defaut
        arr = self.states.get(ip)
        if arr is not None and arr[defaut] == ST_OPEN:
            return defaut
        for port in self.scanned_ports:
            if arr is None or arr[port] != ST_OPEN:
                continue
            service = (service_name(port) or "").lower()
            resultat = self.res_map.get((ip, port))
            if resultat is not None:
                service += " " + (resultat.service or "").lower()
            if protocole in service:
                return port
        return defaut

    def _term_ouvrir_appareil(self, protocole):
        sel = self.host_tree.selection()
        if not sel:
            messagebox.showinfo("Terminal", "Sélectionne d'abord un appareil "
                                            "dans la liste.")
            return
        ip = sel[0]
        port = self._term_port_detecte(ip, protocole)
        profil = {"nom": f"{protocole.upper()} {ip}", "protocole": protocole,
                  "hote": ip, "port": port}
        # Commande préremplie dans un nouvel onglet : l'utilisateur peut
        # ajouter un utilisateur/une clé avant d'appuyer sur Entrée.
        commande = construire_commande_connexion(
            profil, self._term_mode_shell_citation())
        self._nav("terminal")
        self._term_nouvel_onglet(titre=profil["nom"], commande=commande,
                                 activer=True)
        self.status.set(f"Commande {protocole.upper()} préremplie pour {ip}:{port} "
                        "— appuie sur Entrée pour te connecter.")

    # ── Mode multi-machines SSH (lot 3) ──────────────────────────────────────
    def _term_cibles_multi_disponibles(self):
        """Cibles proposées : appareils de confiance avec SSH détecté et
        profils SSH sauvegardés, dédoublonnées par identité de connexion."""
        cibles = []
        index = {}

        def ajouter(cible, source_libelle):
            try:
                cible = normaliser_cible_multi(cible)
            except ValueError:
                return
            cle = (cible["hote"].lower(), cible["port"],
                   cible["utilisateur"], cible["cle"])
            if cle in index:
                existante = cibles[index[cle]]
                if source_libelle not in existante["source_libelle"]:
                    existante["source_libelle"] += f" + {source_libelle}"
                # Un profil apporte nom/utilisateur/clé : il enrichit la
                # cible appareil plutôt que de créer un doublon d'envoi.
                if cible["source"] == "profil":
                    existante["cible"] = cible
                return
            index[cle] = len(cibles)
            cibles.append({"cible": cible, "source_libelle": source_libelle})

        confiance = self._macs_confiance()
        for ip, info in sorted(getattr(self, "hosts_info", {}).items()):
            if not info.mac or info.mac.lower() not in confiance:
                continue
            port = self._term_port_ssh_detecte(ip)
            if port is None:
                continue
            ajouter({"nom": info.label(), "hote": ip, "port": port,
                     "source": "appareil"}, "appareil de confiance")
        for profil in getattr(self, "term_profils", []):
            if profil.get("protocole") != "ssh":
                continue
            ajouter({**profil, "source": "profil"}, "profil SSH")
        cibles.sort(key=lambda e: e["cible"]["nom"].lower())
        return cibles

    def _term_dialogue_multi(self):
        if getattr(self, "_term_multi_en_cours", False):
            messagebox.showinfo(
                "Multi-machines",
                "Un envoi multi-machines est déjà en cours : attends sa "
                "fin ou annule-le avant d'en lancer un autre.")
            return
        fen = tk.Toplevel(self)
        fen.title("Multi-machines SSH — envoyer une commande")
        fen.configure(bg=BG)
        fen.transient(self)
        self._centrer_fenetre(fen, 1020, 760)
        tk.Label(fen, text="Envoie la même commande SSH sur plusieurs de tes "
                           "machines autorisées, en parallèle. Authentification "
                           "par clé/agent SSH uniquement : aucun mot de passe "
                           "ne sera demandé, et la clé d'hôte doit déjà être "
                           "connue (connecte-toi une fois manuellement depuis "
                           "le terminal pour vérifier son empreinte). Aucune "
                           "cible n'est cochée par défaut.",
                 bg=BG, fg=MUTED, font=(FONT, 10), wraplength=980,
                 justify="left").pack(anchor="w", padx=14, pady=(12, 8))

        corps = tk.Frame(fen, bg=BG)
        corps.pack(fill="both", expand=True, padx=14)
        gauche = tk.Frame(corps, bg=BG)
        gauche.pack(side="left", fill="both", expand=True)
        tk.Label(gauche, text="Machines cibles (coche explicitement) :",
                 bg=BG, fg=FG, font=(FONT, 11, "bold")).pack(anchor="w")
        cadre_liste = tk.Frame(gauche, bg=PANEL, highlightbackground=BORDER,
                               highlightthickness=1)
        cadre_liste.pack(fill="both", expand=True, pady=(6, 0))
        canevas = tk.Canvas(cadre_liste, bg=PANEL, highlightthickness=0)
        sb = ttk.Scrollbar(cadre_liste, orient="vertical",
                           command=canevas.yview)
        canevas.configure(yscrollcommand=sb.set)
        canevas.pack(side="left", fill="both", expand=True)
        sb.pack(side="right", fill="y")
        interieur = tk.Frame(canevas, bg=PANEL)
        fenetre_canevas = canevas.create_window((0, 0), window=interieur,
                                                anchor="nw")
        interieur.bind("<Configure>", lambda _e: canevas.configure(
            scrollregion=canevas.bbox("all")))
        canevas.bind("<Configure>", lambda e: canevas.itemconfigure(
            fenetre_canevas, width=e.width))

        entrees = []  # {cible, var} — aucune case cochée par défaut

        def maj_apercu(*_):
            selection = [e["cible"] for e in entrees if e["var"].get()]
            commande = commande_var.get().strip()
            lignes = [f"{len(selection)} cible(s) sélectionnée(s) :"]
            lignes += [f"  • {libelle_cible_multi(c)}" for c in selection]
            lignes += ["", "Commande exacte :",
                       f"    {commande or '(à saisir)'}", "",
                       f"En parallèle : {concurrence_var.get()} à la fois · "
                       f"connexion max {timeout_conn_var.get()} s · "
                       f"délai global {timeout_global_var.get()} s/machine"]
            apercu.configure(state="normal")
            apercu.delete("1.0", "end")
            apercu.insert("end", "\n".join(lignes))
            apercu.configure(state="disabled")
            btn_lancer.configure(
                state="normal" if selection and commande else "disabled")

        def ajouter_entree(cible, source_libelle):
            cle = (cible["hote"].lower(), cible["port"],
                   cible["utilisateur"], cible["cle"])
            for entree in entrees:
                existante = entree["cible"]
                if (existante["hote"].lower(), existante["port"],
                        existante["utilisateur"],
                        existante["cle"]) == cle:
                    return False
            var = tk.BooleanVar(value=False)
            utilisateur = cible["utilisateur"] or "utilisateur par défaut"
            texte = (f"{libelle_cible_multi(cible)} · {utilisateur} · "
                     f"{source_libelle}")
            ttk.Checkbutton(interieur, text=texte, variable=var,
                            command=maj_apercu).pack(anchor="w", padx=8,
                                                     pady=3)
            entrees.append({"cible": cible, "var": var})
            return True

        disponibles = self._term_cibles_multi_disponibles()
        if not disponibles:
            tk.Label(interieur,
                     text="Aucun appareil de confiance avec SSH détecté et "
                          "aucun profil SSH sauvegardé.\nLance un scan, "
                          "marque tes machines comme connues, crée un profil "
                          "SSH, ou ajoute une cible manuellement ci-contre.",
                     bg=PANEL, fg=MUTED, font=(FONT, 10), wraplength=430,
                     justify="left").pack(anchor="w", padx=10, pady=10)
        for entree in disponibles:
            ajouter_entree(entree["cible"], entree["source_libelle"])

        droite = tk.Frame(corps, bg=BG, width=460)
        droite.pack(side="right", fill="both", padx=(14, 0))
        droite.pack_propagate(False)
        tk.Label(droite, text="Ajouter une cible manuellement :",
                 bg=BG, fg=FG, font=(FONT, 11, "bold")).pack(anchor="w")
        champs = {}
        for ligne, (cle, libelle, defaut) in enumerate((
                ("nom", "Nom (optionnel)", ""),
                ("hote", "Hôte / IP", ""),
                ("port", "Port", "22"),
                ("utilisateur", "Utilisateur (optionnel)", ""),
                ("cle", "Clé SSH (optionnel)", ""))):
            tk.Label(droite, text=libelle, bg=BG, fg=MUTED,
                     font=(FONT, 9)).grid(row=ligne, column=0, sticky="w",
                                          pady=2)
            var = tk.StringVar(value=defaut)
            champs[cle] = var
            ttk.Entry(droite, textvariable=var, font=(MONO, 10)).grid(
                row=ligne, column=1, sticky="ew", padx=(8, 0), pady=2)
        droite.columnconfigure(1, weight=1)

        def choisir_cle():
            chemin = filedialog.askopenfilename(
                title="Choisir la clé privée SSH", parent=fen)
            if chemin:
                champs["cle"].set(chemin)

        def ajouter_manuelle():
            try:
                cible = normaliser_cible_multi({
                    "nom": champs["nom"].get(), "hote": champs["hote"].get(),
                    "port": champs["port"].get() or 22,
                    "utilisateur": champs["utilisateur"].get(),
                    "cle": champs["cle"].get(), "source": "manuel"})
            except ValueError as e:
                messagebox.showerror("Cible manuelle", str(e), parent=fen)
                return
            if not ajouter_entree(cible, "manuel"):
                messagebox.showinfo(
                    "Cible manuelle",
                    "Cette cible est déjà dans la liste.", parent=fen)
                return
            maj_apercu()
            self.status.set(f"Cible ajoutée : {libelle_cible_multi(cible)}")

        boutons_manuel = tk.Frame(droite, bg=BG)
        boutons_manuel.grid(row=5, column=0, columnspan=2, sticky="w",
                            pady=(6, 12))
        ttk.Button(boutons_manuel, text="Parcourir… (clé)",
                   style="Ghost.TButton", command=choisir_cle).pack(
                       side="left")
        ttk.Button(boutons_manuel, text="Ajouter la cible",
                   style="Ghost.TButton", command=ajouter_manuelle).pack(
                       side="left", padx=(8, 0))

        tk.Label(droite, text="Commande à exécuter sur chaque machine :",
                 bg=BG, fg=FG, font=(FONT, 11, "bold")).grid(
                     row=6, column=0, columnspan=2, sticky="w")
        commande_var = tk.StringVar()
        commande_var.trace_add("write", maj_apercu)
        ttk.Entry(droite, textvariable=commande_var,
                  font=(MONO, 11)).grid(row=7, column=0, columnspan=2,
                                        sticky="ew", pady=(4, 10))
        reglages = tk.Frame(droite, bg=BG)
        reglages.grid(row=8, column=0, columnspan=2, sticky="ew")
        concurrence_var = tk.StringVar(value="5")
        timeout_conn_var = tk.StringVar(value="10")
        timeout_global_var = tk.StringVar(value="60")
        for colonne, (libelle, var, mini, maxi) in enumerate((
                ("En parallèle", concurrence_var, 1, 20),
                ("Connexion (s)", timeout_conn_var, 1, 120),
                ("Délai global (s)", timeout_global_var, 5, 600))):
            tk.Label(reglages, text=libelle, bg=BG, fg=MUTED,
                     font=(FONT, 9)).grid(row=0, column=colonne, sticky="w",
                                          padx=(0, 8))
            spin = ttk.Spinbox(reglages, from_=mini, to=maxi, width=7,
                               textvariable=var, font=(MONO, 10))
            spin.grid(row=1, column=colonne, sticky="w", padx=(0, 8))
            var.trace_add("write", maj_apercu)
        tk.Label(droite, text="Aperçu avant envoi (confirmation obligatoire "
                              "ensuite) :",
                 bg=BG, fg=MUTED, font=(FONT, 9)).grid(
                     row=9, column=0, columnspan=2, sticky="w", pady=(12, 4))
        apercu = tk.Text(droite, bg="#05080e", fg="#c9d6e8", bd=0,
                         highlightthickness=1, highlightbackground=BORDER,
                         font=(MONO, 9), wrap="word", height=11,
                         state="disabled")
        apercu.grid(row=10, column=0, columnspan=2, sticky="nsew")
        droite.rowconfigure(10, weight=1)

        def lancer():
            selection = [e["cible"] for e in entrees if e["var"].get()]
            try:
                commande = valider_commande_multi(commande_var.get())
                concurrence = int(concurrence_var.get())
                timeout_conn = int(timeout_conn_var.get())
                timeout_global = int(timeout_global_var.get())
                if not selection:
                    raise ValueError("Coche au moins une machine cible.")
                # Valide aussi bornes/concurrence avant la confirmation.
                construire_arguments_ssh_multi(selection[0], commande,
                                               timeout_conn)
                if not 1 <= concurrence <= 20:
                    raise ValueError("Concurrence : entre 1 et 20.")
                if not 5 <= timeout_global <= 600:
                    raise ValueError("Délai global : entre 5 et 600 s.")
            except ValueError as e:
                messagebox.showerror("Multi-machines", str(e), parent=fen)
                return
            if not shutil.which("ssh"):
                messagebox.showerror(
                    "Client SSH introuvable",
                    "Le client ssh du système est introuvable. Sous "
                    "Windows, installe « Client OpenSSH » (Paramètres > "
                    "Applications > Fonctionnalités facultatives), puis "
                    "relance ColaNet.", parent=fen)
                return
            alerte = (alerte_commande_multi(commande)
                      if getattr(self, "term_garde_fous", True) else None)
            if not self._term_confirmer_envoi_multi(selection, commande,
                                                    alerte):
                self.status.set("Envoi multi-machines annulé.")
                return
            fen.destroy()
            self._term_lancer_multi(selection, commande, concurrence,
                                    timeout_conn, timeout_global)

        boutons = tk.Frame(fen, bg=BG)
        boutons.pack(fill="x", padx=14, pady=12)
        btn_lancer = ttk.Button(boutons, text="Vérifier puis envoyer…",
                                style="Accent.TButton", command=lancer,
                                state="disabled")
        btn_lancer.pack(side="left")
        ttk.Button(boutons, text="Journal des envois…",
                   style="Ghost.TButton",
                   command=lambda: self._term_dialogue_journal_multi(
                       parent=fen)).pack(side="left", padx=(8, 0))
        ttk.Button(boutons, text="Fermer", style="Ghost.TButton",
                   command=fen.destroy).pack(side="right")
        maj_apercu()

    def _term_confirmer_envoi_multi(self, cibles, commande, alerte=None):
        """Confirmation obligatoire avant tout envoi multi-machines.

        Récapitule cibles et commande exacte ; l'avertissement garde-fou du
        lot 2 s'y ajoute si la commande est classée destructrice (sauf mode
        expert, mais cette confirmation-ci reste toujours requise)."""
        fen = tk.Toplevel(self)
        fen.title("Confirmer l'envoi multi-machines")
        fen.configure(bg=BG)
        fen.transient(self)
        self._centrer_fenetre(fen, 720, 560)
        fen.grab_set()
        tk.Label(fen, text="⚠ Confirmation avant envoi",
                 bg=BG, fg=RISK_COLORS["MOYEN"] if alerte else FG,
                 font=(FONT, 13, "bold")).pack(anchor="w", padx=16,
                                               pady=(16, 8))
        cadre = tk.Frame(fen, bg="#05080e", highlightbackground=BORDER,
                         highlightthickness=1)
        cadre.pack(fill="both", expand=True, padx=16)
        texte = tk.Text(cadre, bg="#05080e", fg="#c9d6e8", bd=0,
                        highlightthickness=0, font=(MONO, 10), wrap="word",
                        padx=10, pady=8)
        sb = ttk.Scrollbar(cadre, orient="vertical", command=texte.yview)
        texte.configure(yscrollcommand=sb.set)
        texte.pack(side="left", fill="both", expand=True)
        sb.pack(side="right", fill="y")
        texte.insert("end", texte_confirmation_multi(cibles, commande,
                                                     alerte))
        texte.configure(state="disabled")
        resultat = {"confirme": False}

        def confirmer():
            resultat["confirme"] = True
            fen.destroy()

        boutons = tk.Frame(fen, bg=BG)
        boutons.pack(fill="x", padx=16, pady=16)
        ttk.Button(boutons, text="Annuler (ne rien envoyer)",
                   style="Accent.TButton", command=fen.destroy).pack(
                       side="left")
        ttk.Button(boutons,
                   text=f"Envoyer sur {len(cibles)} machine(s)",
                   style="Danger.TButton" if alerte else "Accent.TButton",
                   command=confirmer).pack(side="right")
        fen.protocol("WM_DELETE_WINDOW", fen.destroy)
        fen.wait_window()
        return resultat["confirme"]

    def _term_lancer_multi(self, cibles, commande, concurrence,
                           timeout_conn, timeout_global):
        annulation = threading.Event()
        self._term_multi_annulation = annulation
        self._term_multi_en_cours = True
        fen = tk.Toplevel(self)
        fen.title("Multi-machines SSH — résultats")
        fen.configure(bg=BG)
        fen.transient(self)
        self._centrer_fenetre(fen, 900, 680)
        progression_var = tk.StringVar(
            value=f"Envoi sur {len(cibles)} machine(s)…")
        tk.Label(fen, textvariable=progression_var, bg=BG, fg=FG,
                 font=(FONT, 11, "bold"), wraplength=860,
                 justify="left").pack(anchor="w", padx=14, pady=(12, 8))
        cadre = tk.Frame(fen, bg="#05080e", highlightbackground=BORDER,
                         highlightthickness=1)
        cadre.pack(fill="both", expand=True, padx=14)
        sortie = tk.Text(cadre, bg="#05080e", fg="#c9d6e8", bd=0,
                         highlightthickness=0, font=(MONO, 10), wrap="none",
                         padx=10, pady=8, state="disabled")
        sb = ttk.Scrollbar(cadre, orient="vertical", command=sortie.yview)
        sbh = ttk.Scrollbar(cadre, orient="horizontal", command=sortie.xview)
        sortie.configure(yscrollcommand=sb.set, xscrollcommand=sbh.set)
        sortie.grid(row=0, column=0, sticky="nsew")
        sb.grid(row=0, column=1, sticky="ns")
        sbh.grid(row=1, column=0, sticky="ew")
        cadre.rowconfigure(0, weight=1)
        cadre.columnconfigure(0, weight=1)
        etat = {"resultats": [None] * len(cibles), "rapport": "",
                "termine": False}

        def afficher(rapport):
            sortie.configure(state="normal")
            sortie.delete("1.0", "end")
            sortie.insert("end", rapport)
            sortie.configure(state="disabled")
            sortie.see("end")

        def progression(index, resultat):
            def appliquer():
                etat["resultats"][index] = resultat
                termines = [r for r in etat["resultats"] if r is not None]
                progression_var.set(
                    f"{len(termines)}/{len(cibles)} machine(s) terminée(s)…")
                if fen.winfo_exists():
                    afficher(formater_rapport_multi(commande, termines))
            self._term_ui_post(appliquer)

        boutons = tk.Frame(fen, bg=BG)
        boutons.pack(fill="x", padx=14, pady=12)
        btn_annuler = ttk.Button(boutons, text="Annuler l'envoi",
                                 style="Danger.TButton",
                                 command=annulation.set)
        btn_annuler.pack(side="left")
        btn_export = ttk.Button(boutons, text="Exporter le rapport…",
                                style="Ghost.TButton", state="disabled")
        btn_export.pack(side="left", padx=(8, 0))
        btn_onglet = ttk.Button(boutons, text="Afficher dans un onglet",
                                style="Ghost.TButton", state="disabled")
        btn_onglet.pack(side="left", padx=(8, 0))

        def exporter():
            chemin = filedialog.asksaveasfilename(
                title="Exporter le rapport multi-machines", parent=fen,
                initialfile=nom_fichier_export_terminal("multi-machines"),
                defaultextension=".log",
                filetypes=[("Journal", "*.log"), ("Texte", "*.txt")])
            if not chemin:
                return
            try:
                with open(chemin, "w", encoding="utf-8") as f:
                    f.write(etat["rapport"])
            except OSError as e:
                messagebox.showerror("Export du rapport", str(e), parent=fen)
                return
            self.status.set(f"Rapport multi-machines exporté : {chemin}")

        def vers_onglet():
            self._nav("terminal")
            onglet = self._term_nouvel_onglet(titre="Multi-machines",
                                              activer=True)
            self._term_ecrit(etat["rapport"], None, onglet)

        btn_export.configure(command=exporter)
        btn_onglet.configure(command=vers_onglet)

        def fermer():
            if not etat["termine"]:
                # On annule et on attend la fin propre des processus ssh
                # avant de fermer, pour journaliser le résultat réel.
                annulation.set()
                progression_var.set("Annulation demandée, arrêt des "
                                    "connexions en cours…")
                return
            fen.destroy()

        ttk.Button(boutons, text="Fermer", style="Ghost.TButton",
                   command=fermer).pack(side="right")
        fen.protocol("WM_DELETE_WINDOW", fermer)

        def terminer(resultats):
            self._term_multi_en_cours = False
            self._term_multi_annulation = None
            etat["resultats"] = resultats
            etat["rapport"] = formater_rapport_multi(commande, resultats)
            etat["termine"] = True
            # Journal local : métadonnées uniquement, jamais la sortie.
            self.term_journal_multi = ajouter_journal_multi(
                getattr(self, "term_journal_multi", []),
                entree_journal_multi(commande, resultats))
            self._term_sauver_config()
            resume = resume_resultats_multi(resultats)
            self.status.set(
                f"Multi-machines terminé : {resume['ok']} réussite(s), "
                f"{resume['echec'] + resume['timeout'] + resume['erreur']} "
                f"échec(s)/erreur(s), {resume['annule']} annulé(s).")
            if not fen.winfo_exists():
                return
            progression_var.set(
                f"Terminé : {resume['ok']} réussite(s) sur "
                f"{resume['total']} machine(s).")
            afficher(etat["rapport"])
            btn_annuler.configure(state="disabled")
            btn_export.configure(state="normal")
            btn_onglet.configure(state="normal")

        def travail():
            try:
                resultats = executer_multi_ssh(
                    cibles, commande, concurrence=concurrence,
                    timeout_connexion=timeout_conn,
                    timeout_global=timeout_global, annulation=annulation,
                    progression=progression)
            except ValueError as e:
                resultats = [_resultat_multi(c, "erreur", None, 0.0,
                                             erreur=str(e)) for c in cibles]
            self._term_ui_post(lambda: terminer(resultats))

        threading.Thread(target=travail, daemon=True).start()
        return fen

    def _term_dialogue_journal_multi(self, parent=None):
        fen = tk.Toplevel(self)
        fen.title("Journal des envois multi-machines")
        fen.configure(bg=BG)
        fen.transient(parent or self)
        self._centrer_fenetre(fen, 860, 540)
        tk.Label(fen, text="Envois multi-machines passés (métadonnées "
                           "uniquement : la sortie complète n'est jamais "
                           "journalisée, elle ne part que dans l'export "
                           "manuel du rapport).",
                 bg=BG, fg=MUTED, font=(FONT, 10), wraplength=820,
                 justify="left").pack(anchor="w", padx=14, pady=(12, 8))
        corps = tk.Frame(fen, bg=BG)
        corps.pack(fill="both", expand=True, padx=14)
        liste = tk.Listbox(corps, bg="#05080e", fg="#c9d6e8", bd=0,
                           highlightthickness=1, highlightbackground=BORDER,
                           font=(FONT, 10), width=42,
                           selectbackground=ACCENT_DIM)
        liste.pack(side="left", fill="y")
        detail = tk.Text(corps, bg="#05080e", fg="#c9d6e8", bd=0,
                         highlightthickness=1, highlightbackground=BORDER,
                         font=(MONO, 10), wrap="word", padx=10, pady=8,
                         state="disabled")
        detail.pack(side="left", fill="both", expand=True, padx=(12, 0))
        entrees = list(reversed(getattr(self, "term_journal_multi", [])))

        def afficher_detail(_event=None):
            sel = liste.curselection()
            detail.configure(state="normal")
            detail.delete("1.0", "end")
            if sel and sel[0] < len(entrees):
                entree = entrees[sel[0]]
                resume = entree["resume"]
                lignes = [f"Date : {entree['date'].replace('T', ' ')}",
                          f"Commande : {entree['commande']}",
                          f"Résumé : {resume['ok']} réussite(s), "
                          f"{resume['echec']} échec(s), "
                          f"{resume['timeout']} délai(s) dépassé(s), "
                          f"{resume['annule']} annulé(s), "
                          f"{resume['erreur']} erreur(s)", ""]
                for cible in entree["cibles"]:
                    code = cible["code_retour"]
                    lignes.append(
                        f"• {cible['nom']} — "
                        f"{(cible['utilisateur'] + '@') if cible['utilisateur'] else ''}"
                        f"{cible['hote']}:{cible['port']} : "
                        f"{TERM_MULTI_LIBELLES_STATUT.get(cible['statut'], cible['statut'])}"
                        + (f" (code {code})" if code is not None else "")
                        + f", {cible['duree']:.1f} s")
                detail.insert("end", "\n".join(lignes))
            elif not entrees:
                detail.insert("end", "Aucun envoi multi-machines pour le "
                                     "moment.")
            detail.configure(state="disabled")

        for entree in entrees:
            resume = entree["resume"]
            liste.insert("end", f"{entree['date'].replace('T', ' ')} · "
                                f"{resume['ok']}/{resume['total']} OK · "
                                f"{entree['commande'][:40]}")
        if entrees:
            liste.selection_set(0)
        liste.bind("<<ListboxSelect>>", afficher_detail)
        afficher_detail()

        def effacer():
            if not messagebox.askyesno(
                    "Journal multi-machines",
                    "Effacer tout le journal des envois multi-machines ?",
                    parent=fen):
                return
            self.term_journal_multi = []
            self._term_sauver_config()
            fen.destroy()

        boutons = tk.Frame(fen, bg=BG)
        boutons.pack(fill="x", padx=14, pady=12)
        ttk.Button(boutons, text="Tout effacer", style="Danger.TButton",
                   command=effacer).pack(side="left")
        ttk.Button(boutons, text="Fermer", style="Ghost.TButton",
                   command=fen.destroy).pack(side="right")

    # ── Exécution ────────────────────────────────────────────────────────────
    def _term_execute(self, _=None):
        onglet = self._term_actif()
        if onglet is None:
            return
        saisie = self.term_entry.get()
        self.term_entry.delete(0, "end")
        onglet["saisie"] = ""
        self._term_executer_commande(onglet, saisie)

    def _term_executer_commande(self, onglet, saisie):
        if onglet["en_cours"]:
            # Une commande tourne déjà dans un vrai pseudo-terminal : ce qui
            # est tapé sert à répondre à ce qu'elle demande (mot de passe
            # ssh/sudo, confirmation y/n...), pas à lancer une nouvelle
            # commande. On ne l'affiche pas nous-mêmes dans le journal : le
            # pseudo-terminal le fait déjà lui-même s'il y a écho local, et
            # ne le fait justement PAS pour un mot de passe (ECHO désactivé
            # par le programme) — exactement comme un vrai terminal.
            if onglet["session"] is not None:
                onglet["session"].ecrire(saisie + "\n")
            else:
                # Session encore en démarrage : on met la réponse en file,
                # le worker l'enverra dès que le PTY/socket existera.
                onglet["entrees_en_attente"].append(saisie + "\n")
            return
        commande = saisie
        if not commande.strip():
            return
        mode = onglet["mode"]
        if mode == "wsl" and not self._wsl_ok:
            self._term_ecrit("WSL n'est pas disponible sur ce PC : repasse sur "
                             "« Windows (cmd.exe) », « Windows (PowerShell) » ou installe "
                             "WSL.\n", "erreur", onglet)
            return
        # Garde-fous (lot 2) : confirmation avant une commande destructrice
        # évidente saisie dans ColaNet. Les saisies envoyées à une session
        # déjà en cours (mot de passe, y/n…) ne passent pas par ici : elles
        # sont gérées par le bloc « en_cours » ci-dessus.
        if getattr(self, "term_garde_fous", True):
            alerte = analyser_commande_destructrice(
                commande, self._term_mode_diagnostic(onglet))
            if alerte is not None and not \
                    self._term_confirmer_commande_destructrice(commande, alerte):
                onglet["saisie"] = commande
                if onglet["id"] == self._term_onglet_actif_id:
                    self.term_entry.delete(0, "end")
                    self.term_entry.insert(0, commande)
                    self.term_entry.focus_set()
                self._term_ecrit("[Commande annulée par le garde-fou — elle "
                                 "reste dans la barre de saisie si tu veux la "
                                 "corriger.]\n", "muted", onglet)
                self.status.set("Commande destructrice annulée.")
                return
        self._term_ajouter_historique(commande, onglet)
        # Nouvelle commande/session : état de couleur ANSI remis à zéro
        # (voir _term_ecrit_ansi), pour ne rien garder d'une commande
        # précédente qui aurait laissé une couleur "ouverte".
        self._term_reset_ansi(onglet)
        # Nouvelle commande : émulateur remis à zéro (taille conservée,
        # resynchronisée sur le widget) pour ne rien garder d'un programme
        # précédent resté en écran alternatif.
        if onglet.get("plein_ecran"):
            self._term_basculer_plein_ecran(onglet, False)
        onglet["taille_term"] = self._term_taille_depuis_widget(onglet)
        onglet["emulateur"].redimensionner(*onglet["taille_term"])
        onglet["emulateur"].reinitialiser()
        self._term_ecrit(onglet["cwd"] + " > ", "prompt", onglet)
        # Écho de la commande tapée : pas de surlignage d'erreur dessus
        # (grep error, echo "failed"… ne sont pas des erreurs de sortie).
        self._term_ecrit(commande + "\n", None, onglet, surligner=False)

        # cd doit changer le dossier courant du terminal, pas celui (perdu)
        # d'un sous-processus ponctuel : on l'intercepte nous-mêmes.
        mots = commande.strip().split(None, 1)
        if mots and mots[0].lower() == "cd":
            defaut = "~" if mode == "wsl" else os.path.expanduser("~")
            cible = mots[1].strip().strip('"') if len(mots) > 1 else defaut
            if mode == "wsl":
                self._term_cd_wsl(onglet, cible)
            else:
                self._term_cd_natif(onglet, cible)
            return

        # telnet : client intégré directement à ColaNet (voir _SessionTelnet),
        # indépendant du système — fonctionne donc aussi dans l'exécutable
        # autonome, sans rien à installer ni activer, quel que soit le mode
        # (natif, cmd.exe ou WSL).
        if mots and mots[0].lower() == "telnet":
            args_telnet = commande.strip().split()[1:]
            if not args_telnet:
                self._term_ecrit("Usage : telnet <hôte> [port]\n", "erreur", onglet)
                return
            hote = args_telnet[0]
            port_telnet = 23
            if len(args_telnet) > 1:
                try:
                    port_telnet = int(args_telnet[1])
                    if not 1 <= port_telnet <= 65535:
                        raise ValueError
                except ValueError:
                    self._term_ecrit(f"Port invalide : {args_telnet[1]!r}\n",
                                     "erreur", onglet)
                    return
            demarrage = onglet["telnet_demarrage"]
            onglet["telnet_demarrage"] = ""
            self._term_lancer_telnet(onglet, hote, port_telnet, demarrage)
            return

        if sys.platform == "win32" and not HAS_WINPTY:
            self._term_proposer_winpty(onglet)
            return

        onglet["en_cours"] = True
        onglet["annulation"] = False
        onglet["session"] = None
        self._term_maj_titre_onglet(onglet)
        self._term_synchroniser_controles()
        threading.Thread(target=self._term_worker,
                         args=(onglet["id"], commande, onglet["cwd"], mode,
                               onglet["taille_term"]),
                         daemon=True).start()

    def _term_cd_natif(self, onglet, cible):
        nouveau = cible if os.path.isabs(cible) else os.path.join(onglet["cwd"], cible)
        nouveau = os.path.normpath(nouveau)
        if os.path.isdir(nouveau):
            onglet["cwd"] = nouveau
            onglet["cwd_natif"] = nouveau
            self._term_maj_prompt(onglet)
        else:
            self._term_ecrit(f"Dossier introuvable : {nouveau}\n", "erreur", onglet)

    def _term_cd_wsl(self, onglet, cible):
        # Le dossier courant WSL vit dans un autre système de fichiers (Linux,
        # pas Windows) : on ne peut pas le vérifier avec os.path depuis ici, il
        # faut demander à bash lui-même de résoudre et confirmer le chemin.
        onglet["en_cours"] = True
        onglet["annulation"] = False
        self._term_maj_titre_onglet(onglet)
        self._term_synchroniser_controles()
        threading.Thread(target=self._term_cd_wsl_worker,
                         args=(onglet["id"], cible), daemon=True).start()

    def _term_cd_wsl_worker(self, onglet_id, cible):
        onglet = self._term_onglet_par_id(onglet_id)
        base = onglet["cwd_wsl"] if onglet else "~"
        script = f"cd {shlex.quote(base)} 2>/dev/null; cd {shlex.quote(cible)} 2>/dev/null && pwd"
        try:
            r = subprocess.run(["wsl.exe", "--", "bash", "-lc", script],
                               capture_output=True, timeout=15,
                               creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
            chemin = r.stdout.decode("utf-8", errors="replace").strip()
        except Exception as e:
            self.after(0, self._term_cd_wsl_fin, onglet_id, None,
                       f"{type(e).__name__}: {e}")
            return
        if r.returncode == 0 and chemin:
            self.after(0, self._term_cd_wsl_fin, onglet_id, chemin, None)
        else:
            self.after(0, self._term_cd_wsl_fin, onglet_id, None, cible)

    def _term_cd_wsl_fin(self, onglet_id, nouveau_chemin, erreur_cible):
        onglet = self._term_onglet_par_id(onglet_id)
        if onglet is None:
            return
        annule = onglet["annulation"]
        onglet["en_cours"] = False
        onglet["annulation"] = False
        onglet["entrees_en_attente"] = []
        self._term_maj_titre_onglet(onglet)
        self._term_synchroniser_controles()
        if annule:
            return
        if nouveau_chemin:
            onglet["cwd"] = nouveau_chemin
            onglet["cwd_wsl"] = nouveau_chemin
            self._term_maj_prompt(onglet)
        else:
            self._term_ecrit(f"Dossier introuvable (WSL) : {erreur_cible}\n",
                             "erreur", onglet)

    def _term_worker(self, onglet_id, commande, cwd, mode="natif",
                     taille=(80, 24)):
        colonnes, lignes = taille
        # Chaque commande obtient maintenant un vrai pseudo-terminal (TTY),
        # pas de simples tubes stdin/stdout : indispensable pour ssh, sudo,
        # et tout programme qui refuse de fonctionner sans terminal reel
        # (message typique : « Pseudo-terminal will not be allocated »).
        try:
            if mode == "wsl":
                # wsl.exe est un process Windows normal, donc ConPTY (via
                # pywinpty) s'applique a lui comme a n'importe quel .exe.
                script = (f"export TERM=xterm-256color COLORTERM=truecolor; "
                          f"cd {shlex.quote(cwd)} 2>/dev/null; {commande}")
                session = _SessionTermWindows(["wsl.exe", "--", "bash", "-lc", script],
                                              cwd=None, colonnes=colonnes,
                                              lignes=lignes)
            elif sys.platform == "win32" and mode != "powershell":
                # Important : passer par "cmd.exe /c", pas juste la commande
                # brute. Beaucoup de commandes usuelles (dir, copy, del, cd,
                # echo, set...) ne sont PAS des .exe : ce sont des commandes
                # internes à cmd.exe lui-même (il n'existe pas de dir.exe sur
                # Windows). Sans "cmd.exe /c" devant, pywinpty essaie de les
                # exécuter directement comme un programme et échoue aussitôt
                # ("fichier introuvable"), même si le vieux code (avec
                # subprocess shell=True) s'en chargeait automatiquement.
                #
                # "chcp 65001" d'abord : par défaut, cmd.exe écrit dans la page
                # de code OEM du système (ex. CP850 en français), alors que
                # pywinpty suppose que tout ce qu'il lit est de l'UTF-8. Dès
                # qu'un accent (é, à, œ...) ou le nom d'un fichier/dossier non-
                # ASCII sort dans cette page de code, pywinpty le prend pour un
                # UTF-8 tronqué et reste bloqué à lire des octets qui ne
                # viendront jamais : la commande semble "figée" après la
                # première ligne accentuée (ex. "dir" qui s'arrête net après
                # "Répertoire de ..."). Forcer l'UTF-8 côté console avant la
                # vraie commande règle ça à la source.
                commande_cp = f"chcp 65001>nul & {commande}"
                session = _SessionTermWindows(["cmd.exe", "/c", commande_cp], cwd,
                                              colonnes, lignes)
            elif mode == "powershell":
                # Même idée que "chcp 65001" pour cmd.exe : forcer l'UTF-8
                # côté console avant la vraie commande, sans quoi les
                # caractères accentués ressortent mal décodés. "-NoLogo
                # -NoProfile" évite le bandeau de bienvenue et le profil de
                # l'utilisateur (potentiellement lent ou source d'erreurs).
                commande_ps = ("[Console]::OutputEncoding="
                              "[System.Text.Encoding]::UTF8; "
                              "$env:TERM='xterm-256color'; " + commande)
                session = _SessionTermWindows(
                    ["powershell.exe", "-NoLogo", "-NoProfile", "-Command", commande_ps],
                    cwd, colonnes, lignes)
            else:
                # start_new_session=True (= setsid) place la commande dans son
                # propre groupe de processus : indispensable pour pouvoir tuer
                # non seulement le shell lance par Popen, mais aussi les
                # processus qu'il a lui-meme demarres (ex. « sleep 10 »,
                # orphelin sinon, qui garde le pseudo-terminal ouvert pour
                # toujours, empechant le bouton Arreter de faire quoi que ce
                # soit de concret).
                session = _SessionTermPosix(commande, cwd, colonnes, lignes)
        except Exception as e:
            self.term_q.put((onglet_id, "erreur", f"{type(e).__name__}: {e}\n"))
            return
        onglet = self._term_onglet_par_id(onglet_id)
        if onglet is None or onglet["annulation"]:
            # Onglet fermé (ou arrêt demandé) pendant le démarrage.
            self._term_tuer_session(session)
            session.fermer()
            self.term_q.put((onglet_id, "fin", None))
            return
        onglet["session"] = session
        if hasattr(session, "redimensionner"):
            try:  # taille éventuellement changée pendant le démarrage
                session.redimensionner(*onglet["taille_term"])
            except Exception:
                pass
        for entree in onglet["entrees_en_attente"]:
            session.ecrire(entree)
        onglet["entrees_en_attente"] = []
        while session.vivant():
            morceau = session.lire(0.2)
            if morceau:
                morceau = self._term_normalise_sortie(morceau, mode)
                self.term_q.put((onglet_id, "sortie", morceau))
        # Dernieres donnees arrivees juste avant la fin du processus : sans
        # cette relecture, la toute fin de la sortie peut etre perdue.
        reste = session.lire(0.05)
        while reste:
            self.term_q.put((onglet_id, "sortie",
                             self._term_normalise_sortie(reste, mode)))
            reste = session.lire(0.05)
        session.fermer()
        self.term_q.put((onglet_id, "fin", None))

    def _term_normalise_sortie(self, texte, mode):
        # Les séquences ANSI (couleurs, curseur, modes...) ne sont plus
        # retirées ici : elles sont maintenant interprétées à l'affichage,
        # voir _term_ecrit_ansi (les couleurs sont rendues comme telles, le
        # reste est retiré silencieusement à ce moment-là).
        # Sur Windows en mode cmd.exe natif, winpty/ConPTY renvoie deja du
        # texte Unicode decode, mais certains caracteres d'espacement
        # exotiques (espaces insecables, etc.) restent a nettoyer comme pour
        # l'ancienne sortie par tube. En WSL/Linux, c'est deja de l'UTF-8
        # propre, rien a faire de plus.
        if sys.platform == "win32" and mode != "wsl":
            return re.sub("[\xa0\u202f\u2007\u2060]", " ", texte)
        return texte

    def _term_ui_post(self, fonction):
        self._term_ui_q.put(fonction)

    def _term_poll(self):
        actif = False
        try:
            while True:
                fonction = self._term_ui_q.get_nowait()
                actif = True
                try:
                    fonction()
                except tk.TclError:
                    pass  # fenêtre fermée entre-temps
        except queue.Empty:
            pass
        try:
            while True:
                onglet_id, genre, data = self.term_q.get_nowait()
                actif = True
                onglet = self._term_onglet_par_id(onglet_id)
                if onglet is None:
                    continue  # onglet fermé entre-temps : sortie abandonnée
                if genre == "sortie":
                    self._term_ecrit(data, None, onglet)
                    if (onglet["id"] == self._term_onglet_actif_id
                            and self._term_recherche_visible):
                        self._term_recherche_appliquer(voir=False)
                elif genre == "erreur":
                    self._term_ecrit(data, "erreur", onglet)
                    self._term_commande_terminee(onglet)
                elif genre == "fin":
                    self._term_commande_terminee(onglet)
        except queue.Empty:
            pass
        self.after(60 if actif else 300, self._term_poll)

    def _term_commande_terminee(self, onglet):
        # Programme mort en plein écran (tué, crash) : restauration de
        # l'historique comme le ferait un vrai terminal.
        if onglet.get("plein_ecran"):
            onglet["emulateur"].forcer_sortie_alternatif()
            self._term_basculer_plein_ecran(onglet, False)
        onglet["session"] = None
        onglet["entrees_en_attente"] = []
        onglet["en_cours"] = False
        onglet["annulation"] = False
        self._term_maj_titre_onglet(onglet)
        self._term_synchroniser_controles()

    def _term_proposer_winpty(self, onglet):
        if getattr(sys, "frozen", False):
            messagebox.showerror(
                "Terminal interactif",
                "Cette version (.exe) a ete construite sans le paquet « pywinpty », "
                "necessaire pour les commandes interactives (ssh, sudo...), et un "
                ".exe ne peut pas installer de paquet lui-meme.\n\n"
                "Reconstruis ColaNet.exe avec build_exe_windows.bat (il installe "
                "maintenant pywinpty automatiquement), ou lance colanet_clean.py "
                "directement avec Python pour que l'installation automatique "
                "fonctionne.")
            return
        reponse = messagebox.askyesno(
            "Terminal interactif",
            "Les commandes interactives (ssh avec mot de passe, sudo, etc.) ont "
            "besoin d'un vrai terminal (pseudo-console), fourni par le paquet "
            f"« pywinpty », absent de cet environnement Python ({sys.executable}).\n\n"
            "Veux-tu que ColaNet l'installe automatiquement maintenant ? (une "
            "connexion Internet est necessaire, ca prend quelques secondes)\n\n"
            f"Detail de l'erreur : {WINPTY_IMPORT_ERROR or '(aucun detail disponible)'}")
        if reponse:
            threading.Thread(target=self._installer_winpty_worker,
                             args=(onglet["id"],), daemon=True).start()

    def _term_lancer_telnet(self, onglet, hote, port, commande_demarrage=""):
        """Lance une session telnet intégrée (voir _SessionTelnet) : aucune
        dépendance système, fonctionne donc aussi dans l'exécutable autonome.
        L'invite et la commande ont déjà été affichées par l'appelant."""
        onglet["en_cours"] = True
        onglet["annulation"] = False
        onglet["session"] = None
        self._term_maj_titre_onglet(onglet)
        self._term_synchroniser_controles()
        threading.Thread(target=self._term_worker_telnet,
                         args=(onglet["id"], hote, port, commande_demarrage,
                               onglet["taille_term"]),
                         daemon=True).start()

    def _term_worker_telnet(self, onglet_id, hote, port, commande_demarrage="",
                            taille=(80, 24)):
        colonnes, lignes = taille
        try:
            session = _SessionTelnet(hote, port, colonnes=colonnes,
                                     lignes=lignes)
        except Exception as e:
            self.term_q.put((onglet_id, "erreur",
                             f"Connexion telnet à {hote}:{port} impossible : "
                             f"{type(e).__name__}: {e}\n"))
            self.term_q.put((onglet_id, "fin", None))
            return
        onglet = self._term_onglet_par_id(onglet_id)
        if onglet is None or onglet["annulation"]:
            session.fermer()
            self.term_q.put((onglet_id, "fin", None))
            return
        onglet["session"] = session
        if hasattr(session, "redimensionner"):
            try:  # taille éventuellement changée pendant le démarrage
                session.redimensionner(*onglet["taille_term"])
            except Exception:
                pass
        for entree in onglet["entrees_en_attente"]:
            session.ecrire(entree)
        onglet["entrees_en_attente"] = []
        if commande_demarrage:
            session.ecrire(commande_demarrage + "\n")
        while session.vivant():
            morceau = session.lire(0.2)
            if morceau:
                self.term_q.put((onglet_id, "sortie", morceau))
        reste = session.lire(0.05)
        while reste:
            self.term_q.put((onglet_id, "sortie", reste))
            reste = session.lire(0.05)
        session.fermer()
        self.term_q.put((onglet_id, "fin", None))

    def _installer_winpty_worker(self, onglet_id):
        try:
            r = subprocess.run([sys.executable, "-m", "pip", "install", "pywinpty"],
                               capture_output=True, text=True, timeout=120)
            if r.returncode != 0:
                r = subprocess.run(
                    [sys.executable, "-m", "pip", "install", "--user", "pywinpty"],
                    capture_output=True, text=True, timeout=120)
            self.after(0, self._installer_winpty_fin, onglet_id,
                       r.returncode == 0, (r.stdout or "") + (r.stderr or ""))
        except Exception as e:
            self.after(0, self._installer_winpty_fin, onglet_id, False,
                       f"{type(e).__name__}: {e}")

    def _installer_winpty_fin(self, onglet_id, succes, sortie):
        global HAS_WINPTY, WINPTY_IMPORT_ERROR, _winpty
        onglet = self._term_onglet_par_id(onglet_id) or self._term_actif()
        if succes:
            try:
                import winpty as _w
                _winpty = _w
                HAS_WINPTY = True
                WINPTY_IMPORT_ERROR = ""
                self._term_ecrit("pywinpty installe : relance ta commande, le terminal "
                                 "interactif est pret.\n", "muted", onglet)
                return
            except Exception as e:
                succes = False
                sortie = (sortie or "") + f"\n{type(e).__name__}: {e}"
        self._term_ecrit("Echec de l'installation automatique de pywinpty :\n" +
                         sortie[-1500:] + "\nInstalle-le manuellement avec : "
                         f"{sys.executable} -m pip install pywinpty\n",
                         "erreur", onglet)

    def _term_tuer_session(self, session):
        pid = session.pid()
        try:
            if pid is None:
                # Pas de process/pid à tuer (ex. session telnet intégrée,
                # simple socket) : fermer la connexion suffit à faire sortir
                # la boucle du thread de la session (son prochain lire()
                # échoue et vivant() devient False de lui-même).
                session.fermer()
            elif sys.platform == "win32":
                # terminate() seul ne tue que le process lance (le shell, ou
                # wsl.exe en mode Linux/WSL), pas les commandes qu'il a
                # lui-meme demarrees. taskkill /T tue tout l'arbre Windows,
                # /F force sans confirmation. En mode WSL, ceci arrete
                # toujours le lanceur wsl.exe ; dans de rares cas une
                # commande deja detachee en arriere-plan cote Linux peut
                # continuer a tourner dans l'instance WSL elle-meme (limite
                # connue de WSL, pas de ColaNet).
                subprocess.run(["taskkill", "/T", "/F", "/PID", str(pid)],
                               capture_output=True,
                               creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
            else:
                # Meme raison : on tue tout le groupe de processus (voir
                # start_new_session=True ci-dessus), pas seulement le shell.
                os.killpg(os.getpgid(pid), signal.SIGTERM)
        except Exception:
            pass

    def _term_stop(self, onglet=None, silencieux=False):
        onglet = onglet or self._term_actif()
        if onglet is None or not onglet["en_cours"]:
            return
        onglet["annulation"] = True
        if onglet["session"] is not None:
            self._term_tuer_session(onglet["session"])
        if not silencieux and not onglet["ferme"]:
            self._term_ecrit("[Commande interrompue]\n", "erreur", onglet)


    # ── Capture de paquets (façon Wireshark) ────────────────────────────────
    def _build_capture(self):
        tk.Label(self.page_capture, text="🦈  Capture de paquets", bg=BG, fg=FG,
                 font=(FONT, 13, "bold")).pack(anchor="w", pady=(0, 8))
        haut = tk.Frame(self.page_capture, bg=BG)
        haut.pack(fill="x", pady=(0, 6))
        self.btn_cap_demarrer = ttk.Button(haut, text="▶ Démarrer la capture",
                                           style="Accent.TButton",
                                           command=self._capture_demarrer)
        self.btn_cap_demarrer.pack(side="left")
        self.btn_cap_arreter = ttk.Button(haut, text="■ Arrêter", style="Danger.TButton",
                                          command=self._capture_arreter, state="disabled")
        self.btn_cap_arreter.pack(side="left", padx=(6, 0))
        ttk.Button(haut, text="Effacer", style="Ghost.TButton",
                  command=self._capture_effacer).pack(side="left", padx=(6, 0))
        tk.Label(haut, text="Interface :", bg=BG, fg=MUTED, font=(FONT, 10)).pack(
            side="left", padx=(16, 4))
        self.cap_interfaces = _capture_interfaces()
        self.cap_interface_var = tk.StringVar(value=self.cap_interfaces[0]["label"])
        self.cap_cb_interface = ttk.Combobox(
            haut, textvariable=self.cap_interface_var, state="readonly", width=28,
            values=[i["label"] for i in self.cap_interfaces])
        self.cap_cb_interface.pack(side="left")
        ttk.Button(haut, text="🔄", style="Ghost.TButton", width=3,
                  command=self._capture_actualiser_interfaces).pack(side="left", padx=(4, 0))
        self.cap_promisc_var = tk.BooleanVar(value=False)
        if sys.platform not in ("win32", "darwin"):
            ttk.Checkbutton(haut, text="Mode promiscuité",
                            variable=self.cap_promisc_var).pack(side="left", padx=(10, 0))
        self.cap_filtre_var = tk.StringVar()
        self.cap_filtre_var.trace_add("write", lambda *_: self._capture_filtrer())
        tk.Label(haut, text="Filtre :", bg=BG, fg=MUTED, font=(FONT, 10)).pack(
            side="left", padx=(16, 4))
        ttk.Entry(haut, textvariable=self.cap_filtre_var, font=(MONO, 10), width=24).pack(
            side="left")
        self.cap_compteur_var = tk.StringVar(value="0 paquet")
        tk.Label(haut, textvariable=self.cap_compteur_var, bg=BG, fg=MUTED,
                 font=(FONT, 10)).pack(side="right")

        disponible, message_indispo = _capture_disponible()
        if sys.platform == "win32":
            aide = ("Sans administrateur : ColaNet affiche tes connexions en direct "
                    "(aucune permission demandée). En administrateur : capture "
                    "complète des paquets, comme Wireshark/Npcap.")
        elif not disponible:
            aide = message_indispo
        else:
            aide = ("Capture complète (trames Ethernet), droits root/sudo requis — "
                    "exactement comme Wireshark sur Linux/Unix. Le « mode promiscuité » "
                    "fait remonter aussi les trames non adressées à cette machine : sur "
                    "un réseau avec un simple hub, cela montre le trafic des autres "
                    "appareils. Sur un switch moderne (la quasi-totalité des box "
                    "domestiques) et sur le Wi-Fi (chiffré par appareil en WPA2/WPA3), "
                    "ça ne change rien — ce n'est pas une limite de ColaNet, c'est le "
                    "matériel réseau qui ne laisse tout simplement pas passer ce trafic "
                    "ailleurs que vers son destinataire. Pour analyser le trafic d'autres "
                    "appareils, il faut un port miroir/SPAN configuré sur ton routeur ou "
                    "switch (si disponible), pas un réglage logiciel.")
        tk.Label(self.page_capture, text=aide, bg=BG, fg=MUTED, font=(FONT, 10),
                 wraplength=1100, justify="left").pack(anchor="w", pady=(0, 6))
        if not disponible:
            self.btn_cap_demarrer.configure(state="disabled")

        pan = tk.PanedWindow(self.page_capture, orient="vertical", bg=BG, bd=0,
                             sashwidth=5, sashrelief="flat")
        pan.pack(fill="both", expand=True)

        haut_pan = tk.Frame(pan, bg=PANEL, highlightbackground=BORDER, highlightthickness=1)
        cols = ("no", "temps", "src", "dst", "proto", "longueur", "info")
        libelles = {"no": "N°", "temps": "Heure", "src": "Source", "dst": "Destination",
                   "proto": "Protocole", "longueur": "Long.", "info": "Info"}
        largeurs = {"no": 55, "temps": 90, "src": 170, "dst": 170, "proto": 104,
                   "longueur": 70, "info": 420}
        self.cap_tree = ttk.Treeview(haut_pan, columns=cols, show="headings", height=12)
        for c in cols:
            self.cap_tree.heading(c, text=libelles[c])
            self.cap_tree.column(c, width=largeurs[c], anchor="w",
                                 stretch=(c == "info"))
        sb1 = ttk.Scrollbar(haut_pan, orient="vertical", command=self.cap_tree.yview)
        self.cap_tree.configure(yscrollcommand=sb1.set)
        self.cap_tree.grid(row=0, column=0, sticky="nsew")
        sb1.grid(row=0, column=1, sticky="ns")
        haut_pan.rowconfigure(0, weight=1)
        haut_pan.columnconfigure(0, weight=1)
        self.cap_tree.bind("<<TreeviewSelect>>", self._capture_afficher_detail)
        for proto, coul in (("TCP", ACCENT), ("UDP", "#fbbf24"), ("ICMP", "#fb923c"),
                            ("ARP", "#a78bfa")):
            self.cap_tree.tag_configure(proto, foreground=coul)
        pan.add(haut_pan, stretch="always")

        bas_pan = tk.Frame(pan, bg=BG)
        notebook_bas = tk.Frame(bas_pan, bg=BG)
        notebook_bas.pack(fill="both", expand=True)
        notebook_bas.columnconfigure(0, weight=1)
        notebook_bas.columnconfigure(1, weight=1)
        notebook_bas.rowconfigure(1, weight=1)

        tk.Label(notebook_bas, text="DÉTAIL DU PAQUET", bg=BG, fg=MUTED,
                 font=(FONT, 9, "bold")).grid(row=0, column=0, sticky="w", pady=(4, 2))
        env_detail = tk.Frame(notebook_bas, bg=PANEL, highlightbackground=BORDER,
                              highlightthickness=1)
        env_detail.grid(row=1, column=0, sticky="nsew", padx=(0, 4))
        self.cap_detail = tk.Text(env_detail, bg="#05080e", fg="#c9d6e8", bd=0,
                                  highlightthickness=0, padx=8, pady=6, wrap="word",
                                  font=(MONO, 9), state="disabled")
        self.cap_detail.pack(fill="both", expand=True)

        tk.Label(notebook_bas, text="DUMP HEXADÉCIMAL", bg=BG, fg=MUTED,
                 font=(FONT, 9, "bold")).grid(row=0, column=1, sticky="w", pady=(4, 2))
        env_hex = tk.Frame(notebook_bas, bg=PANEL, highlightbackground=BORDER,
                           highlightthickness=1)
        env_hex.grid(row=1, column=1, sticky="nsew", padx=(4, 0))
        self.cap_hex = tk.Text(env_hex, bg="#05080e", fg="#c9d6e8", bd=0,
                               highlightthickness=0, padx=8, pady=6, wrap="none",
                               font=(MONO, 9), state="disabled")
        self.cap_hex.pack(fill="both", expand=True)
        pan.add(bas_pan, stretch="always")

    def _capture_actualiser_interfaces(self):
        if self.capture_actif:
            return
        choix_actuel = self.cap_interface_var.get()
        self.cap_interfaces = _capture_interfaces()
        libelles = [i["label"] for i in self.cap_interfaces]
        self.cap_cb_interface.configure(values=libelles)
        if choix_actuel not in libelles:
            self.cap_interface_var.set(libelles[0])

    def _capture_interface_choisie(self):
        choix = self.cap_interface_var.get()
        for i in self.cap_interfaces:
            if i["label"] == choix:
                return i["id"]
        return ""

    def _capture_demarrer(self):
        if self.capture_actif:
            return
        disponible, message_indispo = _capture_disponible()
        if not disponible:
            messagebox.showerror("Capture indisponible", message_indispo)
            return
        interface = self._capture_interface_choisie()
        promiscuite = bool(self.cap_promisc_var.get())
        self.capture_stop.clear()
        self.btn_cap_demarrer.configure(state="disabled")
        self.btn_cap_arreter.configure(state="normal")
        self.cap_cb_interface.configure(state="disabled")
        self.capture_t0 = time.time()
        threading.Thread(target=self._capture_worker, args=(interface, promiscuite),
                         daemon=True).start()

    def _capture_worker(self, interface="", promiscuite=False):
        try:
            sock, avec_ethernet = _capture_ouvrir_socket(interface, promiscuite)
        except PermissionError:
            # Pas d'admin : aucun message, aucune demande de permission.
            # On bascule en « connexions en direct » (netstat), qui ne
            # demande aucun droit et montre l'activité de cette machine.
            self._capture_connexions_worker()
            return
        except Exception as e:
            self.capture_q.put(("erreur", f"Impossible d'ouvrir la capture : {e}"))
            return
        self.capture_sock = sock
        self.capture_avec_ethernet = avec_ethernet
        self.capture_q.put(("demarre", None))
        try:
            sock.settimeout(0.5)
            while not self.capture_stop.is_set():
                try:
                    data, addr = sock.recvfrom(65535)
                except socket.timeout:
                    continue
                except OSError:
                    break
                if not avec_ethernet:
                    # Windows : IP_HDRINCL ne restitue que la couche IP, sans
                    # en-tête Ethernet — c'est une limite de l'API Windows,
                    # pas de ColaNet (Wireshark/Npcap contourne ça avec un
                    # pilote dédié, que ColaNet ne requiert pas ici). Le
                    # filtrage par interface y est déjà fait par bind() sur
                    # l'IP choisie, donc rien à filtrer ici.
                    pass
                elif interface and addr and addr[0] != interface:
                    # Linux/Unix : voir le commentaire de _capture_ouvrir_socket
                    # — on filtre ici par interface plutôt que via bind().
                    continue
                self.capture_q.put(("paquet", (bytes(data), time.time() - self.capture_t0)))
        finally:
            _capture_fermer_socket(sock, avec_ethernet)
            self.capture_sock = None
            self.capture_q.put(("arretee", None))

    def _capture_connexions_worker(self):
        self.capture_q.put(("demarre", None))
        self.capture_q.put(("info_capture",
                            "Mode sans administrateur : connexions en direct "
                            "(la capture complète des paquets demande l'admin, "
                            "comme Wireshark)."))
        vues = set()
        try:
            while not self.capture_stop.is_set():
                for cx in _connexions_actives():
                    cle = (cx["proto"], cx["src"], cx["dst"], cx["info"])
                    if cle not in vues:
                        vues.add(cle)
                        self.capture_q.put(("connexion", cx))
                self.capture_stop.wait(2.0)
        finally:
            self.capture_q.put(("arretee", None))

    def _capture_arreter(self):
        if not self.capture_actif and self.capture_sock is None:
            return
        self.capture_stop.set()
        self.btn_cap_arreter.configure(state="disabled")

    def _capture_poll(self):
        try:
            while True:
                genre, data = self.capture_q.get_nowait()
                if genre == "demarre":
                    self.capture_actif = True
                elif genre == "paquet":
                    self._capture_ajoute_paquet(*data)
                elif genre == "connexion":
                    self._capture_ajoute_connexion(data)
                elif genre == "info_capture":
                    self.cap_compteur_var.set(data)
                elif genre == "erreur":
                    messagebox.showerror("Capture de paquets", data)
                    self.capture_actif = False
                    self.btn_cap_demarrer.configure(state="normal")
                    self.btn_cap_arreter.configure(state="disabled")
                    self.cap_cb_interface.configure(state="readonly")
                elif genre == "arretee":
                    self.capture_actif = False
                    self.btn_cap_demarrer.configure(state="normal")
                    self.btn_cap_arreter.configure(state="disabled")
                    self.cap_cb_interface.configure(state="readonly")
        except queue.Empty:
            pass
        self.after(150 if getattr(self, "capture_actif", False) else 900,
                   self._capture_poll)

    def _capture_ajoute_paquet(self, brut, t_ecoule):
        if len(self.capture_paquets) >= 4000:
            self.capture_tronques += 1
            return
        self.capture_no += 1
        paquet = _analyse_paquet(brut, self.capture_no, t_ecoule, self.capture_avec_ethernet)
        iid = f"p{self.capture_no}"
        self.capture_paquets[iid] = paquet
        tag = paquet["proto"] if paquet["proto"] in ("TCP", "UDP", "ICMP", "ARP") else ""
        self.cap_tree.insert("", "end", iid=iid, values=(
            paquet["no"], paquet["temps"], paquet["src"], paquet["dst"],
            paquet["proto"], paquet["longueur"], paquet["info"]), tags=(tag,))
        self.cap_tree.see(iid)
        total = len(self.capture_paquets)
        texte = f"{total} paquet(s)"
        if self.capture_tronques:
            texte += f" ({self.capture_tronques} non affiché(s), limite atteinte)"
        self.cap_compteur_var.set(texte)

    def _capture_ajoute_connexion(self, cx):
        if len(self.capture_paquets) >= 4000:
            return
        self.capture_no += 1
        iid = f"p{self.capture_no}"
        heure = time.strftime("%H:%M:%S")
        self.capture_paquets[iid] = {
            "no": self.capture_no, "temps": heure, "src": cx["src"],
            "dst": cx["dst"], "proto": cx["proto"], "longueur": "—",
            "info": cx["info"], "brut": b"",
            "detail": [f"Connexion {cx['proto']}", f"Source : {cx['src']}",
                       f"Destination : {cx['dst']}", cx["info"],
                       "", "Mode sans administrateur : les connexions de "
                       "cette machine, sans capture du contenu des paquets."]}
        tag = cx["proto"] if cx["proto"] in ("TCP", "UDP") else ""
        self.cap_tree.insert("", "end", iid=iid, values=(
            self.capture_no, heure, cx["src"], cx["dst"], cx["proto"],
            "—", cx["info"]), tags=(tag,))
        self.cap_tree.see(iid)

    def _capture_filtrer(self):
        foin = self.cap_filtre_var.get().strip().lower()
        for iid in self.cap_tree.get_children(""):
            vals = self.cap_tree.item(iid, "values")
            texte = " ".join(str(v) for v in vals).lower()
            self.cap_tree.reattach(iid, "", "end") if not foin or foin in texte \
                else self.cap_tree.detach(iid)

    def _capture_afficher_detail(self, _=None):
        sel = self.cap_tree.selection()
        self.cap_detail.configure(state="normal")
        self.cap_hex.configure(state="normal")
        self.cap_detail.delete("1.0", "end")
        self.cap_hex.delete("1.0", "end")
        if sel:
            paquet = self.capture_paquets.get(sel[0])
            if paquet:
                self.cap_detail.insert("end", "\n".join(paquet["detail"]))
                self.cap_hex.insert("end", _hexdump(paquet["brut"]))
        self.cap_detail.configure(state="disabled")
        self.cap_hex.configure(state="disabled")

    def _capture_effacer(self):
        self.cap_tree.delete(*self.cap_tree.get_children(""))
        self.capture_paquets.clear()
        self.capture_no = 0
        self.capture_tronques = 0
        self.cap_compteur_var.set("0 paquet")
        self._capture_afficher_detail()

    # ── Réglages > Apparence ─────────────────────────────────────────────────
    def _build_reglages(self):
        tk.Label(self.page_reglages, text="🎨  Apparence", bg=BG, fg=FG,
                 font=(FONT, 13, "bold")).pack(anchor="w", pady=(0, 4))
        tk.Label(self.page_reglages, text="Choisis les polices utilisées dans toute "
                 "l'application. Le changement s'applique après un redémarrage "
                 "automatique de ColaNet, déclenché par le bouton ci-dessous.",
                 bg=BG, fg=MUTED, font=(FONT, 10), wraplength=700,
                 justify="left").pack(anchor="w", pady=(0, 14))

        carte = self._carte(self.page_reglages)
        carte.pack(fill="x", padx=4, pady=(4, 0))
        inner = tk.Frame(carte, bg=PANEL)
        inner.pack(fill="both", expand=True, padx=26, pady=24)

        try:
            polices = sorted({p for p in tkfont.families() if p and not p.startswith("@")},
                             key=str.lower)
        except Exception:
            polices = sorted({FONT, MONO})

        tk.Label(inner, text="Police d'interface (textes, menus, boutons...)",
                 bg=PANEL, fg=FG, font=(FONT, 11)).grid(row=0, column=0, sticky="w",
                                                        pady=(0, 4))
        self.reglage_police_var = tk.StringVar(value=FONT)
        cb1 = ttk.Combobox(inner, textvariable=self.reglage_police_var, values=polices,
                           width=34, font=(FONT, 11))
        cb1.grid(row=1, column=0, sticky="w", pady=(0, 14))

        tk.Label(inner, text="Police du terminal / zones de code (à chasse fixe de "
                 "préférence, ex. Consolas, Cascadia Mono, DejaVu Sans Mono)",
                 bg=PANEL, fg=FG, font=(FONT, 11), wraplength=500,
                 justify="left").grid(row=2, column=0, sticky="w", pady=(0, 4))
        self.reglage_mono_var = tk.StringVar(value=MONO)
        cb2 = ttk.Combobox(inner, textvariable=self.reglage_mono_var, values=polices,
                           width=34, font=(MONO, 10))
        cb2.grid(row=3, column=0, sticky="w", pady=(0, 14))

        tk.Label(inner, text="Thème", bg=PANEL, fg=FG,
                 font=(FONT, 11)).grid(row=4, column=0, sticky="w", pady=(0, 4))
        self.reglage_theme_var = tk.StringVar(value=THEME_ACTIF)
        theme_frame = tk.Frame(inner, bg=PANEL)
        theme_frame.grid(row=5, column=0, sticky="w", pady=(0, 14))
        for i, (valeur, libelle, pastille) in enumerate((
                ("sombre", "Violet Night", "#a78bfa"),
                ("ocean", "Océan", "#22d3ee"),
                ("aurore", "Aurore boréale", "#34d399"),
                ("soleil", "Coucher de soleil", "#fb923c"),
                ("rouge", "Rouge Noir Blanc", "#ff2d3f"),
                ("bleu", "Bleu Noir Blanc", "#2f7bff"),
                ("vert", "Vert Noir Blanc", "#2ee66b"),
                ("violet", "Violet Noir Blanc", "#b04dff"),
                ("orange", "Orange Noir Blanc", "#ff8a1e"),
                ("rose", "Rose Noir Blanc", "#ff4da6"),
                ("jaune", "Jaune Noir Blanc", "#ffd21e"),
                ("cyan", "Cyan Noir Blanc", "#1ee6ff"),
                ("clair", "Clair", "#0d9488"),
                ("perso", "Personnalisé", _PREFS_POLICE.get("couleur_perso")
                 or "#ff2d3f"))):
            cellule = tk.Frame(theme_frame, bg=PANEL)
            cellule.grid(row=i // 3, column=i % 3, sticky="w",
                         padx=(0, 22), pady=3)
            tk.Label(cellule, text="●", bg=PANEL, fg=pastille,
                     font=(FONT, 13)).pack(side="left")
            ttk.Radiobutton(cellule, text=libelle, value=valeur,
                            variable=self.reglage_theme_var,
                            command=self._reglage_maj_apercu).pack(side="left")

        perso = tk.Frame(inner, bg=PANEL)
        perso.grid(row=6, column=0, sticky="w", pady=(0, 12))
        tk.Label(perso, text="Ta couleur (thème Personnalisé) :", bg=PANEL,
                 fg=FG, font=(FONT, 10)).pack(side="left")
        self.reglage_couleur_var = tk.StringVar(
            value=_PREFS_POLICE.get("couleur_perso") or "#ff2d3f")
        ttk.Entry(perso, textvariable=self.reglage_couleur_var, width=10,
                  font=(MONO, 11)).pack(side="left", padx=(8, 6))
        ttk.Button(perso, text="🎨 Choisir…", style="Petit.TButton",
                   command=self._reglage_choisir_couleur).pack(side="left")
        self.reglage_neon_var = tk.BooleanVar(
            value=bool(_PREFS_POLICE.get("neon")))
        ttk.Checkbutton(perso, text="Mode néon (halos = trafic)",
                        variable=self.reglage_neon_var).pack(side="left", padx=(16, 0))
        self.reglage_splash_var = tk.BooleanVar(
            value=_PREFS_POLICE.get("splash") is not False)
        ttk.Checkbutton(perso, text="Écran de démarrage",
                        variable=self.reglage_splash_var).pack(side="left", padx=(12, 0))
        prog = tk.Frame(inner, bg=PANEL)
        prog.grid(row=7, column=0, sticky="w", pady=(0, 12))
        tk.Label(prog, text="📅 Analyse automatique chaque jour à (HH:MM, "
                 "vide = désactivée) :", bg=PANEL, fg=FG,
                 font=(FONT, 10)).pack(side="left")
        self.reglage_heure_var = tk.StringVar(
            value=_PREFS_POLICE.get("analyse_heure") or "")
        ttk.Entry(prog, textvariable=self.reglage_heure_var, width=7,
                  font=(MONO, 11)).pack(side="left", padx=(8, 0))
        tk.Label(inner, text="APERÇU", bg=PANEL, fg=MUTED,
                 font=(FONT, 9, "bold")).grid(row=8, column=0, sticky="w", pady=(4, 4))
        self.reglage_apercu1 = tk.Label(inner, text="ColaNet — inventaire réseau",
                                        bg=PANEL2, fg=FG, anchor="w")
        self.reglage_apercu1.grid(row=9, column=0, sticky="ew", pady=(0, 6), ipady=6,
                                  ipadx=8)
        self.reglage_apercu2 = tk.Label(inner, text="192.168.1.1   TCP  22  OPEN  ssh",
                                        bg=PANEL2, fg=FG, anchor="w")
        self.reglage_apercu2.grid(row=10, column=0, sticky="ew", pady=(0, 14), ipady=6,
                                  ipadx=8)
        self._reglage_maj_apercu()
        cb1.bind("<<ComboboxSelected>>", lambda _=None: self._reglage_maj_apercu())
        cb2.bind("<<ComboboxSelected>>", lambda _=None: self._reglage_maj_apercu())
        self.reglage_police_var.trace_add("write", lambda *_: self._reglage_maj_apercu())
        self.reglage_mono_var.trace_add("write", lambda *_: self._reglage_maj_apercu())

        boutons = tk.Frame(inner, bg=PANEL)
        boutons.grid(row=10, column=0, sticky="w")
        ttk.Button(boutons, text="Appliquer et redémarrer", style="Accent.TButton",
                  command=self._reglage_appliquer).pack(side="left")
        ttk.Button(boutons, text="Réinitialiser par défaut", style="Ghost.TButton",
                  command=self._reglage_reinitialiser).pack(side="left", padx=(8, 0))

        carte_maj = self._carte(self.page_reglages)
        carte_maj.pack(fill="x", padx=4, pady=(16, 0))
        inner_maj = tk.Frame(carte_maj, bg=PANEL)
        inner_maj.pack(fill="both", expand=True, padx=26, pady=22)
        tk.Label(inner_maj, text=f"Version installée : v{VERSION}", bg=PANEL, fg=FG,
                 font=(FONT, 11)).pack(anchor="w", pady=(0, 4))
        tk.Label(inner_maj, text="ColaNet vérifie automatiquement au démarrage si une "
                 "version plus récente est disponible, et propose de l'installer. Tu "
                 "peux aussi vérifier maintenant :",
                 bg=PANEL, fg=MUTED, font=(FONT, 10), wraplength=700,
                 justify="left").pack(anchor="w", pady=(0, 8))
        ttk.Button(inner_maj, text="Vérifier les mises à jour", style="Ghost.TButton",
                  command=lambda: self._verifier_maj_arriere_plan(silencieux=False)
                  ).pack(anchor="w")

    def _reglage_maj_apercu(self):
        try:
            self.reglage_apercu1.configure(font=(self.reglage_police_var.get() or FONT, 12))
            self.reglage_apercu2.configure(font=(self.reglage_mono_var.get() or MONO, 11))
            theme = self.reglage_theme_var.get()
            if theme == "perso":
                fond, texte = "#1f1f24", "#ffffff"
            elif theme in THEMES:
                fond, texte = THEMES[theme]["PANEL2"], THEMES[theme]["FG"]
            elif theme == "clair":
                fond, texte = THEME_CLAIR["PANEL2"], THEME_CLAIR["FG"]
            else:
                fond, texte = "#303862", "#f7f8ff"
            self.reglage_apercu1.configure(bg=fond, fg=texte)
            self.reglage_apercu2.configure(bg=fond, fg=texte)
        except Exception:
            pass

    def _reglage_appliquer(self):
        police = self.reglage_police_var.get().strip()
        mono = self.reglage_mono_var.get().strip()
        if not police or not mono:
            messagebox.showerror("Apparence", "Choisis une police dans les deux champs.")
            return
        prefs = charger_prefs()
        prefs.update({"font": police, "mono": mono,
                      "theme": self.reglage_theme_var.get(),
                      "couleur_perso": self.reglage_couleur_var.get().strip(),
                      "neon": bool(self.reglage_neon_var.get()),
                      "splash": bool(self.reglage_splash_var.get()),
                      "analyse_heure": self.reglage_heure_var.get().strip()})
        sauver_prefs(prefs)
        self._redemarrer()

    def _reglage_reinitialiser(self):
        try:
            if os.path.exists(PREFS_PATH):
                os.remove(PREFS_PATH)
        except OSError:
            pass
        self._redemarrer()

    def _redemarrer(self):
        sauve_cache_oui()
        try:
            self.destroy()
        except Exception:
            pass
        try:
            os.execv(sys.executable, [sys.executable] + sys.argv)
        except Exception as e:
            messagebox.showerror(
                "Redémarrage",
                "Impossible de redémarrer automatiquement "
                f"({type(e).__name__}: {e}).\nRelance ColaNet manuellement pour "
                "appliquer le changement.")

    # ── 0.18.0 : surveillance, présence, débit, Wake-on-LAN, néon ───────────
    def _presence_maj(self, appareils, source="scan"):
        """Met à jour l'historique de présence {mac: {ip, nom, sessions…}}.

        `appareils` : {ip: mac}. Une session s'ouvre quand un appareil
        (ré)apparaît, se ferme quand la surveillance ne le voit plus.
        Retourne la liste des MAC jamais vues auparavant.
        """
        maintenant = time.strftime("%Y-%m-%d %H:%M:%S")
        nouvelles = []
        vus = set()
        for ip, mac in appareils.items():
            if not mac:
                continue
            mac = mac.lower()
            vus.add(mac)
            info = self.hosts_info.get(ip)
            nom = info.device_label() if info and info.device_label() != "—" else ""
            entree = self.presence.get(mac)
            if entree is None:
                entree = {"ip": ip, "nom": nom, "premiere": maintenant,
                          "derniere": maintenant, "present": True,
                          "sessions": [[maintenant, None]]}
                self.presence[mac] = entree
                nouvelles.append(mac)
            else:
                entree["ip"] = ip
                if nom:
                    entree["nom"] = nom
                entree["derniere"] = maintenant
                if not entree.get("present"):
                    entree["present"] = True
                    entree.setdefault("sessions", []).append([maintenant, None])
        if source == "surveillance":
            for mac, entree in self.presence.items():
                if entree.get("present") and mac not in vus:
                    entree["present"] = False
                    sessions = entree.get("sessions") or []
                    if sessions and sessions[-1][1] is None:
                        sessions[-1][1] = maintenant
        for entree in self.presence.values():
            del entree.get("sessions", [])[:-60]
        _sauver_json_local(PRESENCE_PATH, self.presence)
        return nouvelles

    def _surveillance_bascule(self):
        if self.surveillance_var.get():
            self.surveillance_stop.clear()
            self.surveillance_statut.set("Surveillance active — contrôle toutes les 45 s.")
            threading.Thread(target=self._surveillance_boucle, daemon=True).start()
        else:
            self.surveillance_stop.set()
            self.surveillance_statut.set("")

    def _surveillance_boucle(self):
        """Contrôle léger du réseau local : réveille la table ARP (UDP port 9
        vers chaque adresse du /24, sans ouvrir de connexion), puis compare
        les MAC vues à celles déjà connues. Nouvel appareil = alerte immédiate.
        """
        premier = True
        while not self.surveillance_stop.wait(2 if premier else 45):
            premier = False
            try:
                reseaux = [n for n in local_networks()
                           if n.num_addresses <= 1024 and not n.is_loopback]
                cibles = []
                for reseau in reseaux[:2]:
                    cibles.extend(str(h) for h in reseau.hosts())
                with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as s:
                    for ip in cibles[:512]:
                        if self.surveillance_stop.is_set():
                            return
                        try:
                            s.sendto(b"", (ip, 9))
                        except OSError:
                            pass
                if self.surveillance_stop.wait(1.6):
                    return
                table = {ip: mac for ip, mac in arp_table().items()
                         if any(ipaddress.IPv4Address(ip) in r for r in reseaux)}
                if not table:
                    continue
                connues = set(self.presence)
                for profil in self.historique.get("profils", {}).values():
                    connues.update(m.lower() for m in profil.get("confiance", []))
                nouvelles = self._presence_maj(table, source="surveillance")
                inconnues = [m for m in nouvelles if m not in connues]
                if inconnues:
                    details = []
                    for mac in inconnues:
                        ip = next((i for i, m in table.items() if m == mac), "?")
                        vendeur = mac_to_vendor(mac)
                        details.append(f"{ip} · {mac}" + (f" · {vendeur}" if vendeur else ""))
                    self.after(0, self._alerte_nouvel_appareil, details)
                else:
                    self.after(0, lambda n=len(table): self.surveillance_statut.set(
                        f"Surveillance active — {n} appareil(s) vu(s), rien de nouveau "
                        f"({time.strftime('%H:%M:%S')})."))
            except Exception:
                continue

    def _alerte_nouvel_appareil(self, details):
        self._banniere_alerte(
            "🔔 Nouvel appareil sur ton réseau !\n"
            + "\n".join("• " + d for d in details)
            + "\nSi ce n'est pas à toi, vérifie ta box / ton Wi-Fi. "
              "Sinon, marque-le comme connu dans l'onglet Appareils.")
        try:
            self.bell()
            self.lift()
        except tk.TclError:
            pass
        threading.Thread(target=notifier_windows, args=(
            "ColaNet — nouvel appareil",
            " ; ".join(details)[:180]), daemon=True).start()
        self.status.set("🔔 Nouvel appareil détecté : " + ", ".join(details))

    def _presence_texte(self):
        if not self.presence:
            return [("\nPrésence des appareils\n", "h1"),
                    ("Aucune donnée pour l'instant : lance une analyse ou active "
                     "la surveillance (Dashboard) pour suivre qui se connecte, "
                     "quand, et combien de temps.", "muted")]
        morceaux = [("\nPrésence des appareils\n", "h1")]
        for mac, e in sorted(self.presence.items(),
                             key=lambda kv: kv[1].get("derniere", ""), reverse=True):
            etat = "🟢 présent" if e.get("present") else "⚪ absent"
            nom = e.get("nom") or mac_to_vendor(mac) or "appareil"
            morceaux.append((f"{etat}  {nom} · {e.get('ip', '?')} · {mac}\n", ""))
            morceaux.append((f"    première vue {e.get('premiere', '—')} · "
                             f"dernière vue {e.get('derniere', '—')}\n", "muted"))
            for debut, fin in (e.get("sessions") or [])[-3:]:
                morceaux.append((f"    session : {debut} → {fin or 'en cours'}\n",
                                 "muted"))
        return morceaux

    def _wol_appareil(self):
        sel = self.host_tree.selection() if hasattr(self, "host_tree") else ()
        if not sel:
            messagebox.showinfo("Wake-on-LAN", "Sélectionne d'abord un appareil "
                                               "dans la liste.")
            return
        ip = sel[0]
        info = self.hosts_info.get(ip)
        mac = (info.mac if info else "") or self.presence and next(
            (m for m, e in self.presence.items() if e.get("ip") == ip), "")
        if not mac:
            messagebox.showinfo("Wake-on-LAN",
                                "Adresse MAC inconnue pour cet appareil : "
                                "lance une analyse quand il est allumé pour "
                                "la découvrir, puis réessaie.")
            return
        broadcasts = {"255.255.255.255"}
        for reseau in local_networks():
            broadcasts.add(str(reseau.broadcast_address))
        if wol_envoyer(mac, sorted(broadcasts)):
            self.status.set(f"⏰ Paquet Wake-on-LAN envoyé à {ip} ({mac}). "
                            "L'appareil doit avoir le Wake-on-LAN activé "
                            "(BIOS / réglages de la carte réseau).")
        else:
            messagebox.showerror("Wake-on-LAN", "Envoi du paquet magique impossible.")

    def _test_debit(self):
        if getattr(self, "_debit_en_cours", False):
            return
        self._debit_en_cours = True
        self.debit_txt.set("Test de débit en cours… (ping, descendant, montant)")
        threading.Thread(target=self._test_debit_worker, daemon=True).start()

    def _test_debit_worker(self):
        """Ping de la passerelle + débit via le service public de Cloudflare.

        C'est le seul test qui sort sur Internet, et uniquement quand
        l'utilisateur clique le bouton.
        """
        morceaux = []
        try:
            passerelle = None
            for reseau in local_networks():
                if not reseau.is_loopback:
                    passerelle = str(next(reseau.hosts()))
                    break
            if passerelle:
                debut = time.monotonic()
                try:
                    with socket.create_connection((passerelle, 80), timeout=2):
                        pass
                except OSError:
                    pass
                morceaux.append(f"Passerelle {passerelle} : "
                                f"{(time.monotonic() - debut) * 1000:.0f} ms")
            for libelle, url, donnees in (
                    ("Descendant", "https://speed.cloudflare.com/__down?bytes=10000000", None),
                    ("Montant", "https://speed.cloudflare.com/__up", b"\0" * 2000000)):
                debut = time.monotonic()
                req = urllib.request.Request(url, data=donnees,
                                             headers={"User-Agent": "ColaNet"})
                total = 0
                with urllib.request.urlopen(req, timeout=30) as rep:
                    while True:
                        bloc = rep.read(262144)
                        if not bloc:
                            break
                        total += len(bloc)
                duree = max(0.01, time.monotonic() - debut)
                octets = len(donnees) if donnees else total
                morceaux.append(f"{libelle} : {octets * 8 / duree / 1e6:.1f} Mbit/s")
            texte = " · ".join(morceaux)
        except Exception as e:
            texte = f"Test de débit impossible ({type(e).__name__}) — connexion Internet ?"
        self._debit_en_cours = False
        self.after(0, lambda: self.debit_txt.set(texte))

    def _ecran_demarrage(self):
        """Logo Liquid Glass qui se forme en ressort, puis s'efface (clic = passer)."""
        if _PREFS_POLICE.get("splash") is False:
            return
        voile = ctk.CTkFrame(self, fg_color=VERRE_FOND, corner_radius=0)
        voile.place(relx=0, rely=0, relwidth=1, relheight=1)
        voile.lift()
        centre = ctk.CTkFrame(voile, fg_color="transparent")
        centre.place(relx=0.5, rely=0.5, anchor="center")
        if self._logo_icone is not None:
            tk.Label(centre, image=self._logo_icone, bg=VERRE_FOND, bd=0).pack()
        tk.Label(centre, text="ColaNet", bg=VERRE_FOND, fg=FG,
                 font=(FONT, 40, "bold")).pack(pady=(10, 2))
        tk.Label(centre, text=f"v{VERSION} · Liquid Glass", bg=VERRE_FOND,
                 fg=ACCENT, font=(FONT, 12, "bold")).pack()
        debut = time.monotonic()

        def tick():
            t = min(1.0, (time.monotonic() - debut) * 1000 / 650)
            e = self._ease_out_back(t, 1.4)
            try:
                centre.place_configure(rely=0.5 + (1 - e) * 0.06)
            except tk.TclError:
                return
            if t < 1.0:
                self.after(16, tick)

        def fermer(_event=None):
            try:
                voile.destroy()
            except tk.TclError:
                pass

        tick()
        voile.bind("<Button-1>", fermer)
        self.after(1500, fermer)

    def _neon_boucle(self):
        """Mode néon : les halos respirent au rythme du trafic réel."""
        if not _PREFS_POLICE.get("neon"):
            self._neon_niveau = 0.0
            return

        def tache():
            precedent = compteurs_reseau()
            t_precedent = time.monotonic()
            while True:
                time.sleep(2)
                actuel = compteurs_reseau()
                if precedent and actuel:
                    duree = max(0.1, time.monotonic() - t_precedent)
                    debit = ((actuel[0] - precedent[0]) + (actuel[1] - precedent[1])) / duree
                    # 0 → calme, ~5 Mo/s → halos à fond.
                    self._neon_niveau = max(0.0, min(1.0, debit / 5_000_000))
                precedent, t_precedent = actuel, time.monotonic()

        threading.Thread(target=tache, daemon=True).start()

    def _reglage_choisir_couleur(self):
        _rgb, hexcode = colorchooser.askcolor(
            color=self.reglage_couleur_var.get() or "#ff2d3f",
            title="Ta couleur pour le thème personnalisé", parent=self)
        if hexcode:
            self.reglage_couleur_var.set(hexcode)
            self.reglage_theme_var.set("perso")
            self._reglage_maj_apercu()

    # ── 0.18.0 : favoris VNC, presse-papiers, encodages compressés ──────────
    def _vnc_favoris_rafraichir(self):
        if not hasattr(self, "vnc_fav_tree"):
            return
        self.vnc_fav_tree.delete(*self.vnc_fav_tree.get_children())
        for i, fav in enumerate(self.vnc_favoris):
            self.vnc_fav_tree.insert("", "end", iid=str(i),
                                     values=(fav.get("nom", "?"),
                                             fav.get("hote", ""),
                                             fav.get("port", 5900)))

    def _vnc_favori_selection(self, _event=None):
        sel = self.vnc_fav_tree.selection()
        if not sel:
            return
        fav = self.vnc_favoris[int(sel[0])]
        self.vnc_hote.set(fav.get("hote", ""))
        self.vnc_port.set(str(fav.get("port", 5900)))
        self.vnc_identifiant.set(fav.get("identifiant", ""))
        self._vnc_fav_capture = None
        capture = fav.get("capture")
        if capture:
            try:
                self._vnc_fav_capture = tk.PhotoImage(
                    data=base64.b64decode(capture))
                self.vnc_fav_image.configure(image=self._vnc_fav_capture)
            except tk.TclError:
                self.vnc_fav_image.configure(image="")
        else:
            self.vnc_fav_image.configure(image="")
        self.vnc_statut.set(f"Favori « {fav.get('nom', '?')} » — "
                            "double-clic ou « Se connecter » (mot de passe "
                            "jamais enregistré).")

    def _vnc_favori_ajouter(self):
        hote = self.vnc_hote.get().strip()
        if not hote:
            self.vnc_statut.set("Saisis d'abord l'adresse de la machine à "
                                "mettre en favori.")
            return
        try:
            port = int(self.vnc_port.get().strip())
        except ValueError:
            port = 5900
        info = self.hosts_info.get(hote)
        nom_defaut = (info.device_label() if info and info.device_label() != "—"
                      else hote)
        nom = simpledialog.askstring("Favori VNC", "Nom de cette machine :",
                                     initialvalue=nom_defaut, parent=self)
        if not nom:
            return
        fav = {"nom": nom, "hote": hote, "port": port,
               "identifiant": self.vnc_identifiant.get().strip(),
               "capture": self._vnc_capture_miniature()}
        self.vnc_favoris = [f for f in self.vnc_favoris
                            if not (f.get("hote") == hote and f.get("port") == port)]
        self.vnc_favoris.append(fav)
        _sauver_json_local(VNC_FAVORIS_PATH, self.vnc_favoris)
        self._vnc_favoris_rafraichir()
        self.vnc_statut.set(f"★ « {nom} » ajouté aux favoris"
                            + (" avec une capture de l'écran actuel."
                               if fav["capture"] else "."))

    def _vnc_favori_supprimer(self):
        sel = self.vnc_fav_tree.selection()
        if not sel:
            return
        fav = self.vnc_favoris.pop(int(sel[0]))
        _sauver_json_local(VNC_FAVORIS_PATH, self.vnc_favoris)
        self._vnc_favoris_rafraichir()
        self.vnc_fav_image.configure(image="")
        self.vnc_statut.set(f"Favori « {fav.get('nom', '?')} » supprimé.")

    def _vnc_capture_miniature(self):
        """Miniature PPM (base64) de l'écran distant actuel, ou None."""
        if not self.vnc_fb or not self.vnc_largeur:
            return None
        pas = max(1, self.vnc_largeur // 220)
        l = self.vnc_largeur // pas
        h = self.vnc_hauteur // pas
        if l < 8 or h < 8:
            return None
        rgb = bytearray(l * h * 3)
        for y in range(h):
            src = (y * pas) * self.vnc_largeur * 3
            for x in range(l):
                rgb[(y * l + x) * 3:(y * l + x) * 3 + 3] = \
                    self.vnc_fb[src + x * pas * 3:src + x * pas * 3 + 3]
        ppm = f"P6\n{l} {h}\n255\n".encode() + bytes(rgb)
        return base64.b64encode(ppm).decode()

    def _vnc_presse_papiers_envoyer(self, texte=None):
        if texte is None:
            try:
                texte = self.clipboard_get()
            except tk.TclError:
                self.vnc_statut.set("Presse-papiers local vide ou non textuel.")
                return
        donnees = texte.encode("latin-1", "replace")
        if self._vnc_envoyer(struct.pack(">BxxxI", 6, len(donnees)) + donnees):
            self._vnc_pp_dernier = texte
            self.vnc_statut.set("📋 Presse-papiers envoyé à la machine distante "
                                f"({len(texte)} caractère(s)).")
        else:
            self.vnc_statut.set("Connecte-toi d'abord pour envoyer le presse-papiers.")

    def _vnc_presse_papiers_boucle(self):
        """Synchronisation auto : tout texte copié ici part vers la machine
        distante (et inversement, via ServerCutText), si la case est cochée."""
        try:
            if (self.vnc_connecte and hasattr(self, "vnc_pp_sync")
                    and self.vnc_pp_sync.get()):
                try:
                    texte = self.clipboard_get()
                except tk.TclError:
                    texte = None
                if texte and texte != getattr(self, "_vnc_pp_dernier", None):
                    self._vnc_presse_papiers_envoyer(texte)
        except tk.TclError:
            return
        self.after(1500, self._vnc_presse_papiers_boucle)

    def _vnc_pixel_rgb(self, donnees, i):
        return donnees[i + 2], donnees[i + 1], donnees[i]

    def _vnc_remplir(self, x, y, w, h, rgb):
        fb, largeur = self.vnc_fb, self.vnc_largeur
        ligne = bytes(rgb) * w
        for j in range(h):
            if 0 <= y + j < self.vnc_hauteur:
                debut = ((y + j) * largeur + x) * 3
                fb[debut:debut + w * 3] = ligne

    def _vnc_peindre_hextile(self, sock, x, y, w, h):
        """Encodage Hextile (5) : tuiles 16×16, fonds et sous-rectangles."""
        fond = (0, 0, 0)
        avant = (255, 255, 255)
        for ty in range(y, y + h, 16):
            th = min(16, y + h - ty)
            for tx in range(x, x + w, 16):
                tw = min(16, x + w - tx)
                sous = self._vnc_lire(sock, 1)[0]
                if sous & 1:  # Raw
                    donnees = self._vnc_lire(sock, tw * th * 4)
                    self._vnc_peindre_brut(tx, ty, tw, th, donnees)
                    continue
                if sous & 2:
                    fond = self._vnc_pixel_rgb(self._vnc_lire(sock, 4), 0)
                if sous & 4:
                    avant = self._vnc_pixel_rgb(self._vnc_lire(sock, 4), 0)
                self._vnc_remplir(tx, ty, tw, th, fond)
                if sous & 8:
                    nb = self._vnc_lire(sock, 1)[0]
                    for _ in range(nb):
                        coul = avant
                        if sous & 16:
                            coul = self._vnc_pixel_rgb(self._vnc_lire(sock, 4), 0)
                        xy, wh = self._vnc_lire(sock, 2)
                        sx, sy = xy >> 4, xy & 15
                        sw, sh = (wh >> 4) + 1, (wh & 15) + 1
                        self._vnc_remplir(tx + sx, ty + sy,
                                          min(sw, tw - sx), min(sh, th - sy), coul)

    def _vnc_peindre_zrle(self, sock, x, y, w, h):
        """Encodage ZRLE (16) : tuiles 64×64 compressées en zlib — beaucoup
        plus fluide que Raw, surtout hors réseau local."""
        longueur = struct.unpack(">I", self._vnc_lire(sock, 4))[0]
        brut = self._vnc_lire(sock, longueur)
        donnees = self._vnc_zlib.decompress(brut)
        pos = 0

        def lire(n):
            nonlocal pos
            bloc = donnees[pos:pos + n]
            pos += n
            return bloc

        def cpi():
            b = lire(3)  # pixel compact B,G,R
            return (b[2], b[1], b[0]) if len(b) == 3 else (0, 0, 0)

        for ty in range(y, y + h, 64):
            th = min(64, y + h - ty)
            for tx in range(x, x + w, 64):
                tw = min(64, x + w - tx)
                sous = lire(1)[0]
                if sous == 0:  # brut
                    for j in range(th):
                        for i in range(tw):
                            self._vnc_remplir(tx + i, ty + j, 1, 1, cpi())
                elif sous == 1:  # uni
                    self._vnc_remplir(tx, ty, tw, th, cpi())
                elif 2 <= sous <= 16:  # palette compacte
                    palette = [cpi() for _ in range(sous)]
                    bits = 1 if sous == 2 else 2 if sous <= 4 else 4
                    par_octet = 8 // bits
                    masque = (1 << bits) - 1
                    for j in range(th):
                        octets = lire((tw + par_octet - 1) // par_octet)
                        for i in range(tw):
                            octet = octets[i // par_octet]
                            decalage = 8 - bits * (i % par_octet + 1)
                            idx = (octet >> decalage) & masque
                            self._vnc_remplir(tx + i, ty + j, 1, 1,
                                              palette[min(idx, sous - 1)])
                elif sous == 128:  # RLE simple
                    restant = tw * th
                    cx = cy = 0
                    while restant > 0:
                        coul = cpi()
                        longueur_run = 1
                        while True:
                            b = lire(1)[0]
                            longueur_run += b
                            if b < 255:
                                break
                        for _ in range(min(longueur_run, restant)):
                            self._vnc_remplir(tx + cx, ty + cy, 1, 1, coul)
                            cx += 1
                            if cx >= tw:
                                cx, cy = 0, cy + 1
                        restant -= longueur_run
                elif sous >= 130:  # RLE palette
                    palette = [cpi() for _ in range(sous - 128)]
                    restant = tw * th
                    cx = cy = 0
                    while restant > 0:
                        idx = lire(1)[0]
                        longueur_run = 1
                        if idx & 128:
                            idx &= 127
                            while True:
                                b = lire(1)[0]
                                longueur_run += b
                                if b < 255:
                                    break
                        coul = palette[min(idx, len(palette) - 1)]
                        for _ in range(min(longueur_run, restant)):
                            self._vnc_remplir(tx + cx, ty + cy, 1, 1, coul)
                            cx += 1
                            if cx >= tw:
                                cx, cy = 0, cy + 1
                        restant -= longueur_run
                else:
                    raise ConnectionError(f"sous-encodage ZRLE inconnu : {sous}")

    # ── vérification des mises à jour ───────────────────────────────────────
    def _verifier_maj_arriere_plan(self, silencieux=True):
        """Compare le VERSION de cette copie au tag/titre de la dernière
        *release* publiée sur GitHub (pas au contenu brut de main, qui peut
        changer entre deux versions réellement publiées). Lancé automatiquement
        au démarrage (silence total si pas d'accès réseau, pas de release, ou
        rien de plus récent) et, à la demande, depuis le bouton « Vérifier les
        mises à jour » des Réglages (`silencieux=False` affiche alors un
        message dans tous les cas, y compris si déjà à jour)."""
        def tache():
            erreur = None
            distante, tag, titre, source = None, None, None, None
            try:
                req = urllib.request.Request(
                    _URL_MAJ_API, headers={"Accept": "application/vnd.github+json"})
                with urllib.request.urlopen(req, timeout=8) as rep:
                    data = json.loads(rep.read().decode("utf-8", errors="replace"))
                tag = (data.get("tag_name") or "").strip()
                titre = (data.get("name") or tag or "").strip()
                m = re.search(r"\d+\.\d+(?:\.\d+)?(?:-\w+)?", tag or titre)
                if not m:
                    raise ValueError("numéro de version introuvable dans la release GitHub.")
                distante = m.group(0)
            except urllib.error.HTTPError as e:
                if e.code == 404:
                    # Pas (encore) de release publiée sur le dépôt : rien à proposer.
                    distante, erreur = None, None
                else:
                    erreur = e
            except Exception as e:
                erreur = e
            if distante and not erreur:
                try:
                    url_source = (f"https://raw.githubusercontent.com/coladee1/colanet/"
                                  f"{tag}/colanet_clean.py")
                    with urllib.request.urlopen(url_source, timeout=8) as rep:
                        source = rep.read().decode("utf-8", errors="replace")
                except Exception as e:
                    erreur = e
            self.after(0, lambda: self._maj_resultat(distante, titre, source, erreur, silencieux))
        threading.Thread(target=tache, daemon=True).start()

    def _maj_resultat(self, distante, titre, source, erreur, silencieux):
        if erreur is not None:
            if not silencieux:
                messagebox.showwarning(
                    "Vérifier les mises à jour",
                    f"Impossible de vérifier (pas d'accès à GitHub ?) : {erreur}")
            return
        if distante is None:
            if not silencieux:
                messagebox.showinfo(
                    "Vérifier les mises à jour",
                    "Aucune version publiée (release) sur GitHub pour l'instant.")
            return
        if parse_version(distante) and parse_version(VERSION) and \
                parse_version(distante) > parse_version(VERSION):
            if messagebox.askyesno(
                    "Mise à jour disponible",
                    f"Une nouvelle version de ColaNet est disponible : "
                    f"{titre or ('v' + distante)} (tu as la v{VERSION}).\n\n"
                    "L'installer maintenant ?"):
                self._installer_maj(source, distante)
        elif not silencieux:
            messagebox.showinfo("Vérifier les mises à jour",
                                f"Tu as déjà la dernière version (v{VERSION}).")

    def _installer_maj(self, source, version_distante):
        if getattr(sys, "frozen", False):
            webbrowser.open(_URL_MAJ_PAGE)
            messagebox.showinfo(
                "Mise à jour",
                "ColaNet est lancé ici comme exécutable autonome : je ne peux pas le "
                "remplacer tout seul. La page du projet vient de s'ouvrir dans ton "
                "navigateur — récupère colanet_clean.py à jour et reconstruis "
                "l'exécutable.")
            return
        chemin = os.path.abspath(sys.argv[0])
        try:
            tmp = chemin + ".maj_tmp"
            with open(tmp, "w", encoding="utf-8", newline="\n") as f:
                f.write(source)
            os.replace(tmp, chemin)
        except OSError as e:
            messagebox.showerror("Mise à jour", f"Échec de l'installation : {e}")
            return
        if messagebox.askyesno(
                "Mise à jour installée",
                f"ColaNet v{version_distante} installé. Redémarrer maintenant pour "
                "l'utiliser ?"):
            self._redemarrer()
        else:
            messagebox.showinfo(
                "Mise à jour",
                "Redémarre ColaNet quand tu veux pour utiliser la nouvelle version.")

    # ── Export PDF ───────────────────────────────────────────────────────────
    def _construire_instantane_pdf(self):
        """Fige tout ce dont le rapport a besoin en simples types Python, pour
        que la génération puisse ensuite tourner dans un thread à part sans
        jamais toucher aux widgets Tk (ce qui serait dangereux hors du thread
        principal)."""
        cible = self.target.get() if hasattr(self, "target") else ""
        cible = cible or getattr(self, "_cibles", "") or "—"
        horodatage_scan = time.strftime("%d/%m/%Y à %H:%M",
                                        time.localtime(getattr(self, "t0", time.time())))
        hotes = []
        for ip in sorted(self.vivants, key=_cle_tri_ip):
            info = self.hosts_info.get(ip)
            arr = self.states.get(ip) or bytearray(65536)
            ouverts = sum(1 for p in self.scanned_ports if arr[p] == ST_OPEN)
            fermes = sum(1 for p in self.scanned_ports if arr[p] == ST_CLOSED)
            filtres = sum(1 for p in self.scanned_ports if arr[p] == ST_FILTERED)
            hotes.append({
                "ip": ip,
                "label": info.device_label() if info else "—",
                "mac": (info.mac if info and info.mac else "—"),
                "ouverts": ouverts, "fermes": fermes, "filtres": filtres,
            })
        resultats = [{"ip": r.ip, "port": r.port, "service": r.service, "risk": r.risk,
                     "headline": r.headline()}
                    for r in sorted(self.results,
                                    key=lambda r: (-RISK_ORDER.get(r.risk, 0), r.ip, r.port))]
        totaux = {niveau: sum(1 for r in self.results if r.risk == niveau)
                 for niveau in RISK_ORDER}
        vulns = [r for r in resultats if RISK_ORDER.get(r["risk"], 0) >= RISK_ORDER["MOYEN"]]
        return {
            "cible": cible,
            "horodatage_scan": horodatage_scan,
            "hotes": hotes,
            "resultats": resultats,
            "vulns": vulns,
            "totaux": totaux,
            "nb_hotes": len(self.vivants),
            "nb_ouverts": len(self.results),
        }

    def _installer_reportlab(self):
        self.btn_pdf.configure(state="disabled")
        self._spinner_start()
        self.status.set("Installation de reportlab en cours…")
        threading.Thread(target=self._installer_reportlab_worker, daemon=True).start()

    def _installer_reportlab_worker(self):
        try:
            r = subprocess.run([sys.executable, "-m", "pip", "install", "reportlab"],
                              capture_output=True, text=True, timeout=180)
            succes = (r.returncode == 0)
            sortie = (r.stdout or "") + (r.stderr or "")
            if not succes:
                # Certains environnements Python (ex. version Microsoft Store)
                # refusent l'installation globale : on retente en mode --user.
                r2 = subprocess.run([sys.executable, "-m", "pip", "install", "--user",
                                    "reportlab"], capture_output=True, text=True, timeout=180)
                succes = (r2.returncode == 0)
                sortie += "\n--- Nouvel essai avec --user ---\n" + (r2.stdout or "") + (r2.stderr or "")
        except Exception as e:
            succes = False
            sortie = f"{type(e).__name__}: {e}"
        self.after(0, self._installer_reportlab_fin, succes, sortie)

    def _installer_reportlab_fin(self, succes, sortie):
        self.btn_pdf.configure(state="normal")
        self._spinner_stop()
        if not succes:
            self.status.set("Échec de l'installation de reportlab")
            messagebox.showerror(
                "Échec de l'installation",
                "L'installation automatique de reportlab a échoué.\n\n"
                f"Détail :\n{sortie[-1500:]}\n\n"
                "Essaie manuellement, dans une invite de commandes :\n"
                f"\"{sys.executable}\" -m pip install reportlab")
            return
        # Recharge reportlab à chaud pour l'activer sans avoir à redémarrer
        # ColaNet : on remplace les symboles globaux du module par les vrais.
        global HAS_REPORTLAB, A4, MM_PDF, ImageReader, _pdfcanvas, PDF_IMPORT_ERROR
        try:
            from reportlab.lib.pagesizes import A4 as _A4
            from reportlab.lib.units import mm as _MM
            from reportlab.lib.utils import ImageReader as _IR
            from reportlab.pdfgen import canvas as _canvas
            A4, MM_PDF, ImageReader, _pdfcanvas = _A4, _MM, _IR, _canvas
            HAS_REPORTLAB = True
            PDF_IMPORT_ERROR = ""
        except Exception as e:
            self.status.set("Installation réussie, mais redémarrage nécessaire")
            messagebox.showwarning(
                "Redémarrage nécessaire",
                "reportlab a bien été installé, mais ColaNet n'arrive pas à le charger "
                "sans redémarrer. Ferme et relance ColaNet, puis réessaie l'export PDF.\n\n"
                f"Détail : {type(e).__name__}: {e}")
            return
        self.status.set("reportlab installé avec succès — génération du rapport…")
        self._exporter_pdf()

    def _exporter_pdf(self):
        if not HAS_REPORTLAB:
            if getattr(sys, "frozen", False):
                # Un .exe PyInstaller n'embarque pas pip : impossible de
                # s'auto-installer le paquet manquant depuis l'intérieur.
                messagebox.showerror(
                    "Bibliothèque manquante",
                    "Cette version (.exe) a été construite sans le paquet « reportlab », "
                    "et un .exe ne peut pas installer de paquet lui-même.\n\n"
                    "Reconstruis ColaNet.exe avec build_exe_windows.bat (il installe "
                    "maintenant reportlab automatiquement), ou lance colanet_clean.py "
                    "directement avec Python pour que l'installation automatique "
                    "fonctionne.")
                return
            reponse = messagebox.askyesno(
                "Bibliothèque manquante",
                "La génération de rapport PDF nécessite le paquet « reportlab », "
                f"absent de cet environnement Python ({sys.executable}).\n\n"
                "Veux-tu que ColaNet l'installe automatiquement maintenant ? "
                "(une connexion Internet est nécessaire, ça prend quelques secondes)\n\n"
                f"Détail de l'erreur : {PDF_IMPORT_ERROR or '(aucun détail disponible)'}")
            if reponse:
                self._installer_reportlab()
            return
        if not self.results and not self.hosts_info:
            messagebox.showinfo("Rien à exporter",
                               "Lance d'abord une analyse : le rapport PDF reprend les "
                               "résultats du dernier scan.")
            return
        horodatage = time.strftime("%Y-%m-%d_%Hh%M")
        chemin = filedialog.asksaveasfilename(
            title="Enregistrer le rapport PDF",
            defaultextension=".pdf",
            initialfile=f"ColaNet_rapport_{horodatage}.pdf",
            filetypes=[("Document PDF", "*.pdf")])
        if not chemin:
            return
        instantane = self._construire_instantane_pdf()
        self.btn_pdf.configure(state="disabled")
        self._spinner_start()
        self.status.set("Génération du rapport PDF…")
        threading.Thread(target=self._pdf_worker, args=(chemin, instantane),
                         daemon=True).start()

    def _pdf_worker(self, chemin, instantane):
        try:
            construire_rapport_pdf(chemin, instantane)
        except Exception as e:
            self.after(0, self._pdf_fin, chemin,
                      f"{type(e).__name__}: {e}\n{traceback.format_exc()}")
            return
        self.after(0, self._pdf_fin, chemin, None)

    def _pdf_fin(self, chemin, erreur):
        self.btn_pdf.configure(state="normal")
        self._spinner_stop()
        if erreur:
            self.status.set("Échec de l'export PDF")
            messagebox.showerror("Échec de l'export PDF", erreur)
            return
        self.status.set(f"Rapport PDF enregistré : {chemin}")
        if messagebox.askyesno("Rapport généré",
                               f"Rapport enregistré :\n{chemin}\n\nL'ouvrir maintenant ?"):
            self._ouvrir_fichier(chemin)

    def _ouvrir_fichier(self, chemin):
        try:
            if sys.platform == "win32":
                os.startfile(chemin)
            elif sys.platform == "darwin":
                subprocess.run(["open", chemin])
            else:
                subprocess.run(["xdg-open", chemin])
        except Exception:
            pass

    def _write_cve(self, cves):
        """Affiche la liste de CVE avec un lien cliquable vers la fiche officielle NVD
        pour chacune (ouvre le navigateur par défaut, rien n'est téléchargé ici)."""
        w = self.d_cve
        w.configure(state="normal")
        w.delete("1.0", "end")
        w.insert("end", "CVE\n", "h1")
        for cve, risque, resume in cves:
            w.insert("end", cve + " · " + risque + "\n", "r_" + risque)
            tag_lien = f"lien_{cve}"
            url = f"https://nvd.nist.gov/vuln/detail/{cve}"
            w.insert("end", "↗ fiche NVD officielle", ("lien", tag_lien))
            w.tag_bind(tag_lien, "<Button-1>", lambda e, u=url: webbrowser.open(u))
            w.insert("end", "\n" + resume + "\n\n", "")

    def _write(self, w, morceaux):
        w.configure(state="normal")
        w.delete("1.0", "end")
        for texte, tag in morceaux:
            w.insert("end", texte, tag)
        w.configure(state="disabled")

    def _placeholder(self):
        self._write(self.d_const, [("Aucune sélection\n", "h1"),
                                   ("Sélectionnez une ligne dans le tableau.", "muted")])
        for w in (self.d_cve, self.d_mac, self.d_raw, self.d_adv, self.d_ident):
            self._write(w, [("—", "muted")])

    def _spinner_start(self):
        """Démarre (ou prolonge) l'indicateur animé en haut à droite. Compteur de
        réentrance : plusieurs opérations longues peuvent se chevaucher (scan +
        façade + export PDF...), le spinner ne s'arrête que quand la dernière finit."""
        self._spinner_compte += 1
        if self._spinner_id is None:
            self._spinner_anime(0)

    def _spinner_stop(self):
        self._spinner_compte = max(0, self._spinner_compte - 1)
        if self._spinner_compte == 0 and self._spinner_id is not None:
            self.after_cancel(self._spinner_id)
            self._spinner_id = None
            self.spinner_txt.set("")

    def _spinner_anime(self, i):
        if self._spinner_compte <= 0:
            self._spinner_id = None
            self.spinner_txt.set("")
            return
        self.spinner_txt.set(self._spinner_frames[i % len(self._spinner_frames)])
        self._spinner_id = self.after(90, self._spinner_anime, i + 1)

    def _banniere_alerte(self, texte):
        self.alerte_txt.set(texte)
        if not self.bandeau_alerte.winfo_ismapped():
            self.bandeau_alerte.pack(fill="x", after=self.bandeau_pub)

    def _masquer_alerte(self):
        self.bandeau_alerte.pack_forget()

    def _nav_hover(self, button, key, entered):
        """Survol en fondu des pilules de navigation Liquid Glass."""
        if getattr(self, "_page_current", None) == key:
            return
        if entered:
            self._anime_couleurs(button, {
                "fg_color": VERRE_SURVOL, "border_color": VERRE_BORD,
                "text_color": VERRE_ACTIF_TEXTE if _PREFS_POLICE.get("theme") != "clair"
                else VERRE_TEXTE_NAV}, duree=200)
        else:
            self._anime_couleurs(button, {
                "fg_color": VERRE_BARRE, "border_color": VERRE_BARRE,
                "text_color": VERRE_TEXTE_NAV}, duree=280)

    @staticmethod
    def _blend_hex(c1, c2, t):
        a = tuple(int(c1[i:i+2], 16) for i in (1, 3, 5))
        b = tuple(int(c2[i:i+2], 16) for i in (1, 3, 5))
        rgb = tuple(round(x + (y - x) * t) for x, y in zip(a, b))
        return "#%02x%02x%02x" % rgb

    def _animate_tab_selection(self, _event=None):
        """Fait apparaître une lueur violette sur l'onglet qui vient d'être choisi."""
        if not hasattr(self, "detail_nb"):
            return
        if self._tab_animation_id is not None:
            try:
                self.after_cancel(self._tab_animation_id)
            except (tk.TclError, ValueError):
                pass
            self._tab_animation_id = None
        style = ttk.Style(self)
        base, glow = VERRE_ACTIF, "#8f7bff"

        def frame(step=0):
            t = step / 14
            # Aller-retour en cloche douce (sinus), pas de cassure au sommet.
            color = self._blend_hex(base, glow, _sin(t * 3.14159))
            style.map("Liquid.TNotebook.Tab",
                      background=[("selected", color), ("active", VERRE_SURVOL)],
                      foreground=[("selected", VERRE_ACTIF_TEXTE), ("active", FG)])
            if step < 14:
                self._tab_animation_id = self.after(22, frame, step + 1)
            else:
                self._tab_animation_id = None

        frame()

    def _transition_page(self, old_page, new_page, direction=1):
        """Glissement à ressort entre deux pages, façon Liquid Glass :
        la nouvelle page arrive de côté en dépassant très légèrement sa
        place avant de se poser, l'ancienne recule et s'efface en arrière.
        """
        try:
            new_page.place(x=direction * 64, y=14, relwidth=1, relheight=1)
            old_page.place(x=0, y=0, relwidth=1, relheight=1)
            old_page.lift()
            new_page.lift()
        except tk.TclError:
            new_page.pack(fill="both", expand=True)
            return

        debut = time.monotonic()
        duree = 440

        def _placer(page, x, y):
            # place_configure doit viser le cadre extérieur du
            # CTkScrollableFrame, sinon la page reste décalée (voir plus haut).
            cible = getattr(page, "_parent_frame", page)
            tk.Widget.place_configure(cible, x=x, y=y,
                                      relwidth=1, relheight=1)

        def tick():
            if not new_page.winfo_exists():
                return
            t = min(1.0, (time.monotonic() - debut) * 1000 / duree)
            e = self._ease_out_back(t, 1.05)       # ressort de la nouvelle
            e_doux = self._ease_out_cubic(t)        # recul de l'ancienne
            _placer(new_page, round(direction * 64 * (1 - e)),
                    round(14 * (1 - e)))
            _placer(old_page, round(-direction * 26 * e_doux),
                    round(-8 * e_doux))
            if t < 1.0:
                self._page_transition_id = self.after(16, tick)
            else:
                old_page.place_forget()
                _placer(new_page, 0, 0)
                self._page_transition_id = None

        tick()

    def _nav(self, cle):
        titres = {
            "analyse": ("Dashboard", "Vue d'ensemble de votre réseau"),
            "appareils": ("Appareils", "Équipements détectés sur le réseau local"),
            "vulns": ("Vulnérabilités", "Constats de risque et correspondances CVE"),
            "fiche": ("Fiche appareil", "Informations détaillées sur un équipement"),
            "facade": ("Façade publique", "Contrôles DNS, RDAP et TLS"),
            "plan": ("Carte réseau", "Visualisation des équipements locaux"),
            "monde": ("Carte du monde", "Localisation géographique des adresses publiques"),
            "wifi": ("Wi-Fi à proximité", "Réseaux sans fil détectés"),
            "terminal": ("Terminal", "Outils et commandes réseau"),
            "vnc": ("Bureau VNC", "Se connecter aux écrans VNC détectés"),
            "capture": ("Capture", "Observation du trafic réseau"),
            "bluetooth": ("Bluetooth", "Appareils Bluetooth à proximité"),
            "limiteur": ("Limiteur", "Débit en direct, limites et blocage par application"),
            "securite": ("Sécurité", "Vérifications de sécurité de ton poste"),
            "reglages": ("Apparence", "Personnalisation et préférences de ColaNet"),
            "historique": ("Historique", "Analyses et profils enregistrés"),
        }
        pages = {
            "analyse": self.page_analyse, "appareils": self.page_appareils,
            "vulns": self.page_vulns, "fiche": self.page_fiche,
            "facade": self.page_facade, "plan": self.page_plan,
            "monde": self.page_monde, "wifi": self.page_wifi,
            "terminal": self.page_terminal, "vnc": self.page_vnc,
            "capture": self.page_capture, "bluetooth": self.page_bluetooth,
            "limiteur": self.page_limiteur,
            "securite": self.page_securite,
            "reglages": self.page_reglages, "historique": self.page_historique,
        }
        if cle not in pages:
            return
        if hasattr(self, "page_heading") and cle in titres:
            self.page_heading.configure(text=titres[cle][0])
            self.page_subheading.configure(text=titres[cle][1])
            # Le titre « se condense » : il apparaît en fondu depuis le verre.
            self._glass_couleurs.setdefault(id(self.page_heading), {})[
                "text_color"] = VERRE_BORD
            self._anime_couleurs(self.page_heading, {"text_color": FG}, 380)
            self._glass_couleurs.setdefault(id(self.page_subheading), {})[
                "text_color"] = VERRE_BARRE
            self._anime_couleurs(self.page_subheading,
                                 {"text_color": MUTED}, 460)

        # Si l'utilisateur clique très vite, termine proprement l'animation en cours.
        if self._page_transition_id is not None:
            try:
                self.after_cancel(self._page_transition_id)
            except (tk.TclError, ValueError):
                pass
            self._page_transition_id = None
            for page in pages.values():
                page.place_forget()

        previous_key = self._page_current
        previous_page = pages.get(previous_key) if previous_key else None
        new_page = pages[cle]
        if previous_page is None or previous_page is new_page:
            for page in pages.values():
                page.place_forget()
            new_page.place(x=0, y=0, relwidth=1, relheight=1)
        else:
            order = list(pages).index(cle) - list(pages).index(previous_key)
            self._transition_page(previous_page, new_page, 1 if order >= 0 else -1)
        self._page_current = cle

        for nom, button in self.nav_btns.items():
            actif = nom == cle
            if actif:
                cibles = {"fg_color": VERRE_ACTIF, "border_color": VERRE_REFLET,
                          "text_color": VERRE_ACTIF_TEXTE}
            else:
                cibles = {"fg_color": VERRE_BARRE, "border_color": VERRE_BARRE,
                          "text_color": VERRE_TEXTE_NAV}
            if actif or nom == previous_key:
                # La pilule de verre fond de l'ancien élément vers le nouveau.
                self._anime_couleurs(button, cibles, duree=320)
            else:
                try:
                    button.configure(**cibles)
                except tk.TclError:
                    pass
                self._glass_couleurs[id(button)] = dict(cibles)

        if cle == "appareils":
            self._refresh_ports(force=True)
        if cle == "vulns":
            self._render_vulns()
        if cle == "fiche":
            self._render_fiche()
        if cle == "plan":
            self._render_plan()
        if cle == "monde":
            self._render_monde()
        if cle == "terminal":
            self.term_entry.focus_set()
        if cle == "vnc":
            self._vnc_rafraichir()
        if cle == "historique":
            self._historique_rafraichir_profils()
            self._historique_rafraichir()

    def _fill_local(self):
        nets = local_networks()
        self.target.set(", ".join(str(n) for n in nets))
        self.status.set(f"{len(nets)} plage(s) · {sum(n.num_addresses - 2 for n in nets)} adresses")

    def _preset_changed(self, _=None):
        self.custom_entry.configure(state="normal")
        if PRESETS[self.preset.get()] is not None:
            self.custom_entry.delete(0, "end")

    def _get_ports(self):
        p = PRESETS[self.preset.get()]
        return p if p is not None else parse_ports(self.custom_ports.get())

    # ── IP publique / façade ──────────────────────────────────────────────────
    def _resout_ip_pub(self):
        diagnostic = []
        try:
            ip, src = ip_publique(diagnostic=diagnostic)
        except Exception:
            ip, src = "", ""
        self._ip_diagnostic = diagnostic
        self.after(0, self._affiche_ip_pub, ip, src)

    def _clic_bandeau_pub(self):
        """Clic sur le bandeau IP publique : si la résolution a échoué,
        montre le diagnostic complet (une ligne par méthode) avant de
        relancer ; sinon relance simplement la résolution."""
        if not getattr(self, "ip_pub", "") and getattr(self, "_ip_diagnostic", None):
            detail = "\n".join("• " + d for d in self._ip_diagnostic)
            if not messagebox.askyesno(
                    "IP publique — diagnostic",
                    "Aucune méthode n'a répondu :\n\n" + detail +
                    "\n\nRelancer la résolution ?"):
                return
        self.pub_txt.set("IP publique : résolution…")
        threading.Thread(target=self._resout_ip_pub, daemon=True).start()

    def _affiche_ip_pub(self, ip, src):
        self.ip_pub, self.ip_pub_src = ip, src
        if ip:
            self.pub_txt.set(f"IP publique : {ip}   (source {src})")
            self.btn_facade.configure(state="normal")
            if self.page_monde.winfo_ismapped():
                self._render_monde()
        else:
            loc = ip_locale() or "inconnue"
            self.pub_txt.set(f"IP publique : indéterminée · adresse locale {loc} · "
                             "clique le bandeau pour le diagnostic")
            if getattr(self, "_ip_diagnostic", None):
                self.status.set("IP publique — échecs : "
                                + " · ".join(self._ip_diagnostic[:4]))
            self.after(30000, lambda: threading.Thread(
                target=self._resout_ip_pub, daemon=True).start())

    def _facade_scan(self):
        ip = self.ip_pub
        if not ip:
            messagebox.showinfo("Façade", "IP publique inconnue : contrôle impossible.")
            return
        if not self.auth.get() and not messagebox.askyesno(
                "Cible externe", f"Scanner {ip} revient à sonder l'extérieur de ta box.\n"
                                 "C'est bien ton adresse ?"):
            return
        self._nav("facade")
        self.btn_facade.configure(state="disabled")
        self._spinner_start()
        self._write(self.facade_txt, [("Contrôle en cours…\n", "h1"), (ip, "mono")])
        threading.Thread(target=self._facade_worker, args=(ip,), daemon=True).start()

    def _facade_worker(self, ip):
        ports = sorted({21, 22, 23, 25, 53, 80, 139, 443, 445, 1433, 3306, 3389,
                        5060, 5432, 5900, 6379, 7547, 8080, 8081, 8443, 9100, 9200, 27017})
        mapping = charge_mapping()
        ouverts, generiques, details = {}, [], {}
        stop = threading.Event()

        def sonde(port):
            try:
                s = socket.create_connection((ip, port), timeout=3.0)
            except OSError:
                return None
            banniere, entetes, st = "", {}, 0
            try:
                if port in SONDES:
                    try:
                        s.sendall(SONDES[port])
                    except OSError:
                        pass
                banniere = grab_banner(s, 3.0)
            finally:
                s.close()
            if port in WEB_PORTS or banner_to_service(banniere) == "HTTP":
                web = http_full(ip, port, port in TLS_PORTS, 3)
                if web:
                    entetes = web["headers"]
                    st = web["status"]
                    banniere = entetes.get("server", "") or banniere
            return (port, banniere, entetes, st)

        def recolte(t):
            if not t:
                return
            port, banniere, entetes, st = t
            ouverts[port] = banniere
            details[port] = {"banniere": banniere, "entetes": entetes, "http": st}
            if signature_generique(banniere, entetes):
                generiques.append(port)

        parallel(ports, sonde, 16, stop, recolte, None)

        self.facade = details
        verdict, score, notes, conseils = verdict_facade(mapping, sorted(ouverts))
        self.after(0, self._affiche_facade, ip, verdict, score, notes, conseils, generiques)

    def _affiche_facade(self, ip, verdict, score, notes, conseils, generiques):
        self.btn_facade.configure(state="normal")
        self._spinner_stop()
        self.facade_state = (verdict, score, notes, conseils)
        niveau = ("CRITIQUE" if score >= 70 else "ÉLEVÉ" if score >= 40 else
                  "MOYEN" if score >= 15 else "INFO")
        morceaux = [("Contrôle de façade\n", "h1"), (ip + "\n\n", "mono"),
                    (verdict + f" · exposition {score}/100\n", "r_" + niveau),
                    ("\n" + notes + "\n\n", ""), ("CONSEILS\n", "h2")]
        for c in conseils:
            morceaux.append(("• " + c + "\n\n", ""))
        if generiques:
            morceaux += [("FAUX POSITIFS PROBABLES\n", "h2"),
                         ("Ports " + ", ".join(map(str, generiques)) + " : la réponse ressemble "
                          "à la page d'administration de la box. Peut-être ouverts sur le LAN "
                          "seulement, pas sur la façade.\n", "muted"),
                         ("Vérifier depuis un mobile en 4G/5G, hors du Wi-Fi.\n", "muted")]
        self._write(self.facade_txt, morceaux)
        self.status.set(f"Façade : {verdict} ({score}/100)")

    # ── scan automatique programmé ───────────────────────────────────────────
    def _auto_scan_bascule(self):
        if self.auto_scan_var.get():
            self._auto_scan_reprogrammer()
        else:
            self._auto_scan_arreter()

    def _auto_scan_reprogrammer(self):
        if self.auto_scan_id is not None:
            try:
                self.after_cancel(self.auto_scan_id)
            except (ValueError, tk.TclError):
                pass
            self.auto_scan_id = None
        if not self.auto_scan_var.get():
            return
        try:
            heures = max(1, int(float(self.auto_scan_heures.get())))
        except (ValueError, tk.TclError):
            heures = 6
        self.auto_scan_prochain = time.time() + heures * 3600
        self.auto_scan_id = self.after(heures * 3600 * 1000, self._auto_scan_tick)
        self.auto_scan_statut.set(f"prochain scan auto dans {heures} h")

    def _auto_scan_arreter(self):
        if self.auto_scan_id is not None:
            try:
                self.after_cancel(self.auto_scan_id)
            except (ValueError, tk.TclError):
                pass
            self.auto_scan_id = None
        self.auto_scan_statut.set("")

    def _auto_scan_tick(self):
        self.auto_scan_id = None
        if not self.auto_scan_var.get():
            return
        if not self.scanning:
            self.status.set("Scan automatique programmé : démarrage…")
            self.start()
        self._auto_scan_reprogrammer()

    # ── scan principal ────────────────────────────────────────────────────────
    def start(self):
        if self.scanning:
            return
        try:
            ports = self._get_ports()
            cibles = parse_targets(self.target.get())
        except ValueError as e:
            messagebox.showerror("Entrée invalide", str(e))
            return
        if len(cibles) * len(ports) > 2_000_000 and not messagebox.askyesno(
                "Volume", f"{len(cibles)} hôtes × {len(ports)} ports = "
                          f"{len(cibles) * len(ports):,} tests. Continuer ?"):
            return

        self.scanning = True
        self._spinner_start()
        self.stop_evt = threading.Event()
        self.results.clear()
        self.alive.clear()
        self.vivants.clear()
        self.states.clear()
        self.scanned_ports = ports
        self.res_map.clear()
        self.hosts_info.clear()
        self.facade.clear()
        self._cibles = ", ".join(cibles)
        self.t0 = time.time()
        self.progress.configure(mode="indeterminate")
        self.progress.pack(fill="x", padx=20, pady=(0, 2),
                           before=self.pied_label)
        self.progress.start(12)
        self.btn_scan.configure(state="disabled")
        self.btn_stop.configure(state="normal")
        for t in (self.tree, self.host_tree, self.port_tree):
            t.delete(*t.get_children())
        self._maj_stats()
        self._placeholder()
        self.status.set(f"Analyse de {len(cibles)} cible(s) · {len(ports)} ports…")
        threading.Thread(target=self._worker, args=(cibles, ports), daemon=True).start()

    def stop(self):
        self.stop_evt.set()
        self.status.set("Arrêt demandé…")
        self.btn_stop.configure(state="disabled")

    def _worker(self, cibles, ports):
        # Le scan de ports démarre pour chaque hôte dès qu'il est confirmé vivant,
        # sans attendre que la découverte ait fini de balayer tout le sous-réseau :
        # sur un /24, vérifier les ~250 adresses silencieuses peut prendre du temps,
        # et il serait trompeur de ne commencer le scan de ports qu'une fois ce
        # balayage entièrement terminé.
        scan_q = queue.Queue()
        deja_file = set()
        decouverte_finie = threading.Event()

        def ip_vers_scan(ip):
            if ip in deja_file:
                return
            deja_file.add(ip)
            for p in ports:
                scan_q.put((ip, p))

        def scanner():
            while True:
                try:
                    ip, p = scan_q.get(timeout=0.2)
                except queue.Empty:
                    if decouverte_finie.is_set() and scan_q.empty():
                        return
                    continue
                try:
                    if not self.stop_evt.is_set():
                        res = probe(ip, p, self._timeout(), self.states, self.stop_evt)
                        if res is not None:
                            self._collecte(res)
                finally:
                    scan_q.task_done()

        n_scanners = max(1, min(self._workers(), 200))
        threads_scan = [threading.Thread(target=scanner, daemon=True) for _ in range(n_scanners)]
        for t in threads_scan:
            t.start()

        try:
            if self.discover.get():
                self.q.put(("status", "Découverte des hôtes et scan des ports…"))

                def annonce_et_file(ip, mac=""):
                    self._annonce(ip, mac)
                    ip_vers_scan(ip)

                enumerate_network(cibles, self.stop_evt, annonce_et_file,
                                  self._timeout(), min(64, self._workers()))
            else:
                self.q.put(("status", "Scan des ports…"))
                for ip in cibles:
                    self._enregistre_hote(ip, vivant=True)
                    ip_vers_scan(ip)

            decouverte_finie.set()
            self.q.put(("status", f"{len(self.vivants)} hôte(s) découvert(s) · "
                                 "finalisation du scan de ports…"))
            scan_q.join()
        except Exception:
            self.q.put(("status", "Erreur : " + traceback.format_exc(limit=2).replace("\n", " ")))
        finally:
            self.q.put(("fin", None))

    def _timeout(self):
        try:
            return float(self.timeout.get())
        except (ValueError, tk.TclError):
            return 0.6

    def _workers(self):
        try:
            return max(1, int(self.workers.get()))
        except (ValueError, tk.TclError):
            return 150

    def _annonce(self, ip, mac=""):
        self._enregistre_hote(ip, mac, vivant=True)
        self.q.put(("host", ip))

    def _enregistre_hote(self, ip, mac="", vivant=False):
        info = self.hosts_info.get(ip)
        if info is None:
            info = HostInfo(ip=ip)
            self.hosts_info[ip] = info
            self.states[ip] = bytearray(65536)
        if mac and not info.mac:
            info.mac = mac
            info.vendor = mac_to_vendor(mac)
        if vivant:
            self.vivants.add(ip)
            self.alive.add(ip)
        if not self.host_tree.exists(ip):
            self.host_tree.insert("", "end", iid=ip, values=(ip, "…", info.mac, 0, 0, 0),
                                  tags=("attente",))
        self._dirty = True

    def _collecte(self, res):
        if res.ip not in self.vivants:
            self.vivants.add(res.ip)
        self.results.append(res)
        self.states[res.ip][res.port] = ST_OPEN
        self.res_map[(res.ip, res.port)] = res
        self.q.put(("res", res))

    def _poll(self):
        try:
            while True:
                genre, data = self.q.get_nowait()
                if genre == "res":
                    self._ajoute_ligne(data)
                    self._maj_ligne_hote(data.ip)
                elif genre == "host":
                    self._maj_ligne_hote(data)
                elif genre == "status":
                    self.status.set(data)
                elif genre == "fin":
                    self._termine()
        except queue.Empty:
            pass
        if self._dirty and time.time() - self._last_refresh > 0.4:
            self._dirty = False
            self._last_refresh = time.time()
            self._maj_stats()
            self._refresh_ports()
        self.after(80 if (self.scanning or self._dirty) else 500, self._poll)

    def _termine(self):
        self.scanning = False
        self._spinner_stop()
        self.btn_scan.configure(state="normal")
        self.btn_stop.configure(state="disabled")
        self.progress.stop()
        self.progress.configure(mode="determinate")
        self.progress["value"] = 100
        self.after(1400, lambda: (not self.scanning
                                  and self.progress.pack_forget()))
        interrompu = self.stop_evt.is_set()
        duree = time.time() - self.t0
        self._maj_stats()
        # L'historique (et donc la liste des appareils « de confiance ») doit être
        # enregistré AVANT de peindre les lignes de l'onglet Appareils : sinon, au
        # tout premier scan d'un réseau, la confiance n'est pas encore connue au
        # moment de dessiner les lignes et tout apparaît comme "⚠ inconnu" (en
        # orange) le temps d'un scan, même des appareils qu'on vient de découvrir
        # pour la première fois et qui n'ont donc rien d'anormal.
        if not interrompu:
            self._historique_enregistrer()
        # Les ports fermés/filtrés sont marqués directement dans self.states par
        # probe() sans message de file d'attente (seuls les ports OUVERTS en
        # déclenchent un) : sans ce rafraîchissement final, les colonnes
        # OUV./FERM./FILTR. de l'onglet « Appareils » restaient bloquées à 0.
        for ip in list(self.hosts_info):
            self._maj_ligne_hote(ip)
        self._refresh_ports(force=True)
        self._sort("risk")
        self._render_plan()
        self._render_vulns()
        self.status.set(("Analyse interrompue" if interrompu else "Analyse terminée")
                        + f" · {len(self.results)} constat(s) · {len(self.vivants)} appareil(s)"
                        + f" · {duree:.1f} s")

    def _historique_enregistrer(self):
        """Enregistre un instantané du scan qui vient de se terminer et le compare
        au précédent du même profil (la cible saisie sert d'identifiant simple du
        réseau) : nouveaux/disparus appareils, nouveaux/fermés ports, appareils
        non reconnus comme habituels. Purement informatif, affiché dans la
        bannière d'alerte en haut de la fenêtre si quelque chose a changé."""
        cle = self._cibles or self.target.get()
        if not cle:
            return
        appareils = {ip: (self.hosts_info[ip].mac or "") for ip in self.vivants
                    if ip in self.hosts_info}
        ports_ouverts = sorted(f"{r.ip}:{r.port}" for r in self.results if r.ip in self.vivants)
        snapshot = {
            "horodatage": time.strftime("%Y-%m-%d %H:%M:%S"),
            "nb_hotes": len(self.vivants),
            "nb_ouverts": len(ports_ouverts),
            "CRITIQUE": sum(1 for r in self.results if r.risk == "CRITIQUE" and r.ip in self.vivants),
            "ÉLEVÉ": sum(1 for r in self.results if r.risk == "ÉLEVÉ" and r.ip in self.vivants),
            "MOYEN": sum(1 for r in self.results if r.risk == "MOYEN" and r.ip in self.vivants),
            "appareils": appareils,
            "ports_ouverts": ports_ouverts,
        }
        profils = self.historique.setdefault("profils", {})
        profil = profils.setdefault(cle, {"scans": [], "confiance": []})
        precedents = profil["scans"]
        messages = []
        if not precedents:
            # Bootstrap : on fait confiance par défaut à tous les appareils vus lors
            # du tout premier scan de ce réseau, pour ne pas signaler tout le monde
            # comme "inconnu" dès le départ.
            confiance = set(profil.get("confiance", []))
            confiance.update(mac.lower() for mac in appareils.values() if mac)
            profil["confiance"] = sorted(confiance)
        else:
            precedent = precedents[-1]
            anciens_ip = set(precedent.get("appareils", {}))
            nouveaux_ip = sorted(set(appareils) - anciens_ip)
            partis_ip = sorted(anciens_ip - set(appareils))
            anciens_ports = set(precedent.get("ports_ouverts", []))
            nouveaux_ports = sorted(set(ports_ouverts) - anciens_ports)
            fermes_ports = sorted(anciens_ports - set(ports_ouverts))
            confiance = set(profil.get("confiance", []))
            inconnus = sorted(ip for ip, mac in appareils.items()
                             if mac and mac.lower() not in confiance)
            if nouveaux_ip:
                messages.append(f"{len(nouveaux_ip)} nouvel(aux) appareil(s) : "
                               + ", ".join(nouveaux_ip))
            if partis_ip:
                messages.append(f"{len(partis_ip)} appareil(s) absent(s) depuis le "
                               "dernier scan : " + ", ".join(partis_ip))
            if nouveaux_ports:
                apercu = ", ".join(nouveaux_ports[:10]) + ("…" if len(nouveaux_ports) > 10 else "")
                messages.append(f"{len(nouveaux_ports)} nouveau(x) port(s) ouvert(s) : " + apercu)
            if fermes_ports:
                messages.append(f"{len(fermes_ports)} port(s) refermé(s) depuis le dernier scan.")
            if inconnus:
                messages.append(f"{len(inconnus)} appareil(s) non reconnu(s) comme habituel(s) "
                               "(marque-les comme connus dans l'onglet Appareils si c'est "
                               "normal) : " + ", ".join(inconnus))
        precedents.append(snapshot)
        del precedents[:-MAX_SNAPSHOTS_PAR_PROFIL]
        sauver_historique(self.historique)
        self._presence_maj(appareils, source="scan")
        if messages:
            self._banniere_alerte("⚠ Depuis le dernier scan de ce réseau :\n"
                                 + "\n".join("• " + m for m in messages))
        if hasattr(self, "hist_combo"):
            self._historique_rafraichir_profils()
            self._historique_rafraichir()

    # ── tableaux ──────────────────────────────────────────────────────────────
    def _anime_valeur(self, cle, cible):
        """Anime la StringVar self.stats[cle] vers la valeur `cible` par petits pas,
        au lieu d'un changement instantané — rend les cartes de stats plus vivantes
        sans rien complexifier côté logique (pas de vrai état, juste l'affichage)."""
        cible = int(cible)
        if not hasattr(self, "_anim_stats_ids"):
            self._anim_stats_ids = {}
        try:
            actuelle = int(self.stats[cle].get())
        except (ValueError, tk.TclError):
            actuelle = 0
        ancien_id = self._anim_stats_ids.get(cle)
        if ancien_id is not None:
            try:
                self.after_cancel(ancien_id)
            except (ValueError, tk.TclError):
                pass
            self._anim_stats_ids.pop(cle, None)
        if actuelle == cible:
            self.stats[cle].set(str(cible))
            return
        ecart = cible - actuelle
        pas = max(1, abs(ecart) // 8)

        def tick(valeur):
            if valeur == cible:
                self.stats[cle].set(str(cible))
                self._anim_stats_ids.pop(cle, None)
                return
            valeur = min(cible, valeur + pas) if ecart > 0 else max(cible, valeur - pas)
            self.stats[cle].set(str(valeur))
            self._anim_stats_ids[cle] = self.after(20, tick, valeur)

        tick(actuelle)

    def _maj_stats(self):
        vivants = self.vivants
        self._anime_valeur("hotes", len(vivants))
        ouverts = sum(1 for r in self.results if r.ip in vivants)
        self._anime_valeur("ouverts", ouverts)
        comptes = {}
        for niveau in ("CRITIQUE", "ÉLEVÉ", "MOYEN"):
            n = sum(1 for r in self.results if r.risk == niveau and r.ip in vivants)
            comptes[niveau] = n
            self._anime_valeur(niveau, n)
        self._anime_repartition(ouverts, vivants)
        self._maj_sante(comptes)

    def _maj_sante(self, comptes):
        """Score de santé réseau (0-100) : part de 100 et retire des points selon
        la gravité et le nombre de constats, plus un bonus/malus si un contrôle de
        façade a déjà été fait. Purement indicatif, pour donner un repère d'un
        coup d'œil plutôt qu'il faille lire tout le détail."""
        score = 100
        score -= comptes.get("CRITIQUE", 0) * 15
        score -= comptes.get("ÉLEVÉ", 0) * 8
        score -= comptes.get("MOYEN", 0) * 3
        if getattr(self, "facade_state", None):
            _, score_facade, _, _ = self.facade_state
            score -= round(score_facade * 0.3)
        score = max(0, min(100, score))
        if score >= 80:
            coul = STATE_COLORS[ST_OPEN]
        elif score >= 50:
            coul = RISK_COLORS["MOYEN"]
        elif score >= 25:
            coul = RISK_COLORS["ÉLEVÉ"]
        else:
            coul = RISK_COLORS["CRITIQUE"]
        self.stats_lbl["sante"].configure(fg=coul)
        self._anime_valeur("sante", score)
        if hasattr(self, "score_raisons"):
            raisons = []
            if comptes.get("CRITIQUE"):
                raisons.append(f"−{comptes['CRITIQUE'] * 15} : "
                               f"{comptes['CRITIQUE']} constat(s) critique(s)")
            if comptes.get("ÉLEVÉ"):
                raisons.append(f"−{comptes['ÉLEVÉ'] * 8} : "
                               f"{comptes['ÉLEVÉ']} constat(s) élevé(s)")
            if comptes.get("MOYEN"):
                raisons.append(f"−{comptes['MOYEN'] * 3} : "
                               f"{comptes['MOYEN']} constat(s) moyen(s)")
            inconnus = sum(1 for ip in self.vivants
                           if (self.hosts_info.get(ip) and self.hosts_info[ip].mac
                               and self.hosts_info[ip].mac.lower()
                               not in self._macs_confiance()))
            if inconnus:
                raisons.append(f"⚠ {inconnus} appareil(s) inconnu(s) — "
                               "marque-les comme connus si c'est normal")
            prefs_b = charger_prefs()
            badges = prefs_b.get("badges") or {}
            if not badges.get("premier_scan"):
                badges["premier_scan"] = time.strftime("%d/%m/%Y")
            if score >= 80:
                badges.setdefault("reseau_propre", time.strftime("%d/%m/%Y"))
            if prefs_b.get("badges") != badges:
                prefs_b["badges"] = badges
                sauver_prefs(prefs_b)
            texte_badges = "🏆 " + " · ".join(
                f"{nom} ({date})" for nom, date in
                (("Premier scan", badges.get("premier_scan")),
                 ("Réseau propre", badges.get("reseau_propre"))) if date)
            self.score_raisons.set(
                f"Score de sécurité : {score}/100\n{texte_badges}"
                + ("\n" + "\n".join(raisons) if raisons
                   else "\nRien à signaler, beau réseau."))

    def _anime_repartition(self, ouverts, vivants):
        """Fait grandir les bandes colorées de répartition des risques en douceur
        plutôt que de les dessiner d'un coup à leur largeur finale."""
        largeur = self.repartition.winfo_width() or 900
        base = max(1, ouverts)
        cibles = []
        for niveau in ("CRITIQUE", "ÉLEVÉ", "MOYEN", "FAIBLE", "INFO"):
            n = sum(1 for r in self.results if r.risk == niveau and r.ip in vivants)
            if n:
                cibles.append((niveau, int(largeur * n / base)))
        ancien_id = getattr(self, "_anim_repartition_id", None)
        if ancien_id is not None:
            try:
                self.after_cancel(ancien_id)
            except (ValueError, tk.TclError):
                pass
            self._anim_repartition_id = None

        etapes = 10

        def tick(etape):
            self.repartition.delete("all")
            facteur = etape / etapes
            x = 0
            for niveau, w_final in cibles:
                w = int(w_final * facteur)
                if w > 0:
                    self.repartition.create_rectangle(x, 0, x + w, 4,
                                                      fill=RISK_COLORS[niveau], outline="")
                x += w
            if etape < etapes:
                self._anim_repartition_id = self.after(18, tick, etape + 1)
            else:
                self._anim_repartition_id = None

        tick(1)

    def _ajoute_ligne(self, res):
        iid = f"{res.ip}|{res.port}"
        if self.tree.exists(iid):
            return
        info = self.hosts_info.get(res.ip)
        texte = res.headline()
        if info and info.name:
            texte = f"{info.name} — {texte}"
        self.tree.insert("", "end", iid=iid, values=(res.ip, res.port, res.service,
                                                    res.risk, texte), tags=(res.risk,))
        self._dirty = True

    def _maj_ligne_hote(self, ip):
        if not self.host_tree.exists(ip):
            return
        info = self.hosts_info.get(ip)
        if info is None:
            return
        arr = self.states.get(ip) or bytearray(65536)
        ouverts = sum(1 for p in self.scanned_ports if arr[p] == ST_OPEN)
        fermes = sum(1 for p in self.scanned_ports if arr[p] == ST_CLOSED)
        filtres = sum(1 for p in self.scanned_ports if arr[p] == ST_FILTERED)
        tag = "chaud" if ouverts else "froid"
        if info.mac:
            rap = inspecte_mac(info.mac, info)
            if rap["score"] < 55:
                tag = "mac_bof"
        if info.mac and info.mac.lower() not in self._macs_confiance():
            confiance_lbl = "⚠ inconnu"
            tag = "inconnu"
        elif info.mac:
            confiance_lbl = "✓ connu"
        else:
            confiance_lbl = "—"
        nom_affiche = self._nom_perso(ip, info.mac or "") or info.device_label()
        self.host_tree.item(ip, values=(ip, nom_affiche, info.mac or "—",
                                        ouverts, fermes, filtres, confiance_lbl), tags=(tag,))
        self._dirty = True

    def _macs_confiance(self):
        """MAC considérées comme connues pour le profil (cible) courant, en minuscules."""
        profil = self.historique.get("profils", {}).get(self._cibles or self.target.get())
        return set((profil or {}).get("confiance", []))

    def _basculer_confiance(self):
        sel = self.host_tree.selection()
        if not sel:
            messagebox.showinfo("Confiance", "Sélectionne d'abord un appareil dans la liste.")
            return
        ip = sel[0]
        info = self.hosts_info.get(ip)
        if not info or not info.mac:
            messagebox.showinfo("Confiance", "Cet appareil n'a pas d'adresse MAC connue : "
                                             "impossible de le reconnaître d'un scan à l'autre.")
            return
        cle = self._cibles or self.target.get()
        profils = self.historique.setdefault("profils", {})
        profil = profils.setdefault(cle, {"scans": [], "confiance": []})
        confiance = set(profil.get("confiance", []))
        mac = info.mac.lower()
        if mac in confiance:
            confiance.discard(mac)
            self.status.set(f"{ip} ({info.mac}) retiré des appareils connus.")
        else:
            confiance.add(mac)
            self.status.set(f"{ip} ({info.mac}) marqué comme appareil connu.")
        profil["confiance"] = sorted(confiance)
        sauver_historique(self.historique)
        self._maj_ligne_hote(ip)

    def _refresh_ports(self, force=False):
        sel = self.host_tree.selection()
        if not sel:
            if force:
                self.port_tree.delete(*self.port_tree.get_children())
                self.ports_title.set("Aucun appareil sélectionné")
            return
        ip = sel[0]
        if ip not in self.vivants:
            self.port_tree.delete(*self.port_tree.get_children())
            self.ports_title.set(f"{ip} · en attente de réponse")
            return
        sig = (ip, self.port_filter.get(), self.per_port.get(), len(self.results))
        if not force and sig == self._ports_sig:
            return
        self._ports_sig = sig
        info = self.hosts_info.get(ip)
        self.ports_title.set(f"{ip}\n{info.device_label()}" if info else ip)
        self.port_tree.delete(*self.port_tree.get_children())
        arr = self.states.get(ip)
        if arr is None:
            return
        mode = self.port_filter.get()
        garde = {"Tous": None, "Ouverts": (ST_OPEN,), "Fermés": (ST_CLOSED,),
                 "Filtrés": (ST_FILTERED,), "Non fermés": (ST_OPEN, ST_FILTERED)}.get(mode)
        for code, debut, fin in compress_states(arr, self.scanned_ports):
            if garde and code not in garde:
                continue
            nb = fin - debut + 1
            if self.per_port.get():
                for p in range(debut, fin + 1):
                    self._ligne_port(ip, p, code)
                    if len(self.port_tree.get_children()) >= MAX_PORT_ROWS:
                        return
            else:
                self._ligne_port(ip, debut, code, fin if nb > 1 else None)
                if len(self.port_tree.get_children()) >= MAX_PORT_ROWS:
                    return

    def _ligne_port(self, ip, port, code, fin=None):
        r = self.res_map.get((ip, port)) if code == ST_OPEN else None
        libelle = str(port) if fin is None else f"{port}-{fin}"
        self.port_tree.insert("", "end", values=(
            libelle, STATE_LABEL[code], fin - port + 1 if fin else 1,
            service_name(port), r.risk if r else "—"), tags=(f"s{code}",))

    def _port_double_click(self, _=None):
        sel = self.port_tree.selection()
        if not sel:
            return
        hote = self.host_tree.selection()
        if not hote:
            return
        vals = self.port_tree.item(sel[0], "values")
        try:
            port = int(str(vals[0]).split("-")[0])
        except (ValueError, IndexError):
            return
        iid = f"{hote[0]}|{port}"
        self._nav("analyse")
        if self.tree.exists(iid):
            self.tree.selection_set(iid)
            self.tree.see(iid)
            self.tree.focus(iid)

    def _sort(self, cle):
        inverse = self.sort_state.get(cle, False)
        self.sort_state[cle] = not inverse
        lignes = [(self.tree.set(k, cle), k) for k in self.tree.get_children("")]
        if cle == "risk":
            lignes.sort(key=lambda x: RISK_ORDER.get(x[0], 0), reverse=not inverse)
        elif cle == "port":
            lignes.sort(key=lambda x: int(x[0].split("|")[-1]), reverse=inverse)
        else:
            lignes.sort(key=lambda x: x[0].lower(), reverse=inverse)
        for i, (_, iid) in enumerate(lignes):
            self.tree.move(iid, "", i)

    def _apply_filter(self):
        foin = self.filter_var.get().strip().lower()
        for iid in self.tree.get_children(""):
            vals = self.tree.item(iid, "values")
            info = self.hosts_info.get(vals[0]) if vals else None
            foin_hote = f"{info.name} {info.org} {info.mac}" if info else ""
            texte = " ".join(str(v) for v in vals) + " " + foin_hote
            self.tree.reattach(iid, "", "end") if not foin or foin in texte.lower() \
                else self.tree.detach(iid)

    def _show_detail(self, _=None):
        sel = self.tree.selection()
        if not sel:
            self._placeholder()
            return
        ip, _, port = sel[0].rpartition("|")
        try:
            port = int(port)
        except ValueError:
            return
        r = self.res_map.get((ip, port))
        if r is None:
            return
        info = self.hosts_info.get(ip) or HostInfo(ip=ip)
        self._write(self.d_const, [("Constat\n", "h1"),
                                   (r.risk + " — " + r.service + "\n\n", "r_" + r.risk)] +
                    [("• " + t + "\n\n", "") for _, t in r.issues])
        if r.extra.get("cve"):
            self._write_cve(r.extra["cve"])
        else:
            self._write(self.d_cve, [("Aucune CVE concluante\n", "h1"),
                                     ("La correspondance se fait sur le produit et la version "
                                      "annoncés : sans bannière, elle est indicative.", "muted")])
        rap = inspecte_mac(info.mac, info)
        self._write(self.d_mac, [("Adresse physique\n", "h1"),
                                 (info.mac or "—", "mono"),
                                 ("\n\n" + rap["verdict"] + f" · {rap['score']}/100\n\n", "muted"),
                                 (rap["explication"], "")])
        self._write(self.d_raw, [("Données brutes\n", "h1"),
                                 (f"IP : {ip}\nPort : {port}\nService : {r.service}\n"
                                  f"Risque : {r.risk}\nBannière : {r.banner or '—'}\n"
                                  f"HTTP : {r.extra.get('http', '—')}\n", "mono")])
        self._write(self.d_adv, [("Conseils\n", "h1")] +
                    [("• " + a + "\n\n", "") for a in dict.fromkeys(r.advices)])
        m = [("Identité\n", "h1")] + self._champ("Nom", info.name, CONF_FACT if info.name else None) \
            + self._champ("Entreprise", info.org, info.org_conf or None) \
            + self._champ("Constructeur", info.vendor, CONF_FACT if info.vendor else None) \
            + self._champ("Type", info.kind, CONF_DECL if info.kind else None) \
            + self._champ("Reverse DNS", info.reverse, CONF_NET if info.reverse else None)
        self._write(self.d_ident, m or [("Identité\n", "h1"), ("Aucune donnée.", "muted")])

    def _champ(self, label, valeur, conf=None):
        if not valeur:
            return []
        m = [(f"{label} : ", "muted"), (valeur + "  ", "mono")]
        if conf:
            m.append((CONF_BADGE.get(conf, "·") + " " + conf, "c_" + conf))
        return m + [("\n", "")]

    # ── Vulnérabilités (vue agrégée) ─────────────────────────────────────────
    def _build_vulns(self):
        haut = tk.Frame(self.page_vulns, bg=BG)
        haut.pack(fill="x", pady=(0, 8))
        tk.Label(haut, text="Constats de risque et correspondances CVE sur les appareils de "
                 "TON réseau local déjà scannés — triés du plus grave au plus bénin. "
                 "(Le Wi-Fi à proximité et ta façade publique ont leurs propres onglets.)",
                 bg=BG, fg=MUTED, font=(FONT, 10), wraplength=680,
                 justify="left").pack(side="left")
        self.vuln_filter = tk.StringVar(value="MOYEN et plus")
        cb = ttk.Combobox(haut, textvariable=self.vuln_filter, state="readonly", width=16,
                          values=["MOYEN et plus", "CRITIQUE et ÉLEVÉ", "CVE uniquement",
                                 "Tout (y compris mineur)"])
        cb.pack(side="right")
        cb.bind("<<ComboboxSelected>>", lambda e: self._render_vulns())
        tk.Label(haut, text="Filtre  ", bg=BG, fg=MUTED, font=(FONT, 10)).pack(side="right")

        enveloppe = tk.Frame(self.page_vulns, bg=PANEL, highlightbackground=BORDER,
                             highlightthickness=1)
        enveloppe.pack(fill="both", expand=True)
        cols = ("appareil", "port", "service", "risque", "cve", "constat", "conseil")
        self.vuln_tree = ttk.Treeview(enveloppe, columns=cols, show="headings",
                                      selectmode="browse")
        entetes = {"appareil": ("APPAREIL", 150), "port": ("PORT", 68),
                   "service": ("SERVICE", 95), "risque": ("RISQUE", 80),
                   "cve": ("CVE", 120), "constat": ("CONSTAT", 260),
                   "conseil": ("CONSEIL", 220)}
        for c in cols:
            self.vuln_tree.heading(c, text=entetes[c][0])
            self.vuln_tree.column(c, width=entetes[c][1], anchor="w",
                                  stretch=(c in ("constat", "conseil")))
        for r, coul in RISK_COLORS.items():
            self.vuln_tree.tag_configure(r, foreground=coul, background=RISK_BG[r])
        sb = ttk.Scrollbar(enveloppe, orient="vertical", command=self.vuln_tree.yview)
        sbh = ttk.Scrollbar(enveloppe, orient="horizontal", command=self.vuln_tree.xview)
        self.vuln_tree.configure(yscrollcommand=sb.set, xscrollcommand=sbh.set)
        self.vuln_tree.grid(row=0, column=0, sticky="nsew")
        sb.grid(row=0, column=1, sticky="ns")
        sbh.grid(row=1, column=0, sticky="ew")
        enveloppe.rowconfigure(0, weight=1)
        enveloppe.columnconfigure(0, weight=1)
        self.vuln_tree.bind("<Double-1>", self._vuln_double_click)

        bas = tk.Frame(self.page_vulns, bg=BG)
        bas.pack(fill="x", pady=(8, 0))
        self.vuln_msg = tk.StringVar(value="Lance une analyse réseau pour voir les "
                                            "vulnérabilités détectées.")
        tk.Label(bas, textvariable=self.vuln_msg, bg=BG, fg=MUTED, font=(FONT, 10),
                 wraplength=900, justify="left", anchor="w").pack(fill="x")

    def _render_vulns(self):
        self.vuln_tree.delete(*self.vuln_tree.get_children())
        mode = self.vuln_filter.get()
        lignes = []
        for r in self.results:
            if r.ip not in self.vivants:
                continue
            a_cve = bool(r.extra.get("cve"))
            if mode == "CVE uniquement" and not a_cve:
                continue
            if mode == "CRITIQUE et ÉLEVÉ" and r.risk not in ("CRITIQUE", "ÉLEVÉ"):
                continue
            if mode == "MOYEN et plus" and r.risk not in ("CRITIQUE", "ÉLEVÉ", "MOYEN"):
                continue
            # "Tout (y compris mineur)" ne filtre rien de plus.
            lignes.append(r)
        lignes.sort(key=lambda r: (-RISK_ORDER[r.risk], r.ip, r.port))

        for r in lignes:
            info = self.hosts_info.get(r.ip)
            appareil = r.ip
            if info and info.device_label() != "—":
                appareil += f"\n{info.device_label()}"
            cves = r.extra.get("cve") or []
            cve_txt = ", ".join(c[0] for c in cves) if cves else "—"
            conseil = next(iter(dict.fromkeys(r.advices)), "—")
            self.vuln_tree.insert("", "end", iid=f"{r.ip}|{r.port}", values=(
                appareil, r.port, r.service, r.risk, cve_txt, r.headline(), conseil),
                tags=(r.risk,))

        n_cve = sum(1 for r in lignes if r.extra.get("cve"))
        if not self.results:
            self.vuln_msg.set("Lance une analyse réseau pour voir les vulnérabilités détectées.")
        elif not lignes:
            self.vuln_msg.set("Aucune vulnérabilité ne correspond à ce filtre sur les "
                              "appareils scannés jusqu'ici.")
        else:
            compte = {niv: sum(1 for r in lignes if r.risk == niv)
                     for niv in ("CRITIQUE", "ÉLEVÉ", "MOYEN", "FAIBLE", "INFO")}
            resume = " · ".join(f"{compte[n]} {n.lower()}" for n in
                               ("CRITIQUE", "ÉLEVÉ", "MOYEN", "FAIBLE", "INFO") if compte[n])
            self.vuln_msg.set(f"{len(lignes)} constat(s) affiché(s) ({resume}) · {n_cve} avec "
                              "CVE identifiée. Double-clic sur une ligne pour le détail complet "
                              "dans l'onglet Analyse.")

    def _vuln_double_click(self, _=None):
        sel = self.vuln_tree.selection()
        if not sel:
            return
        ip, _, port = sel[0].rpartition("|")
        self._nav("analyse")
        if self.tree.exists(sel[0]):
            self.tree.selection_set(sel[0])
            self.tree.see(sel[0])
            self.tree.focus(sel[0])

    def _render_fiche(self):
        m = [("Fiche des appareils\n", "h1")]
        if not self.vivants:
            m.append(("Aucun appareil : lancez une analyse.", "muted"))
        toutes = {}
        for h in self.hosts_info.values():
            if h.mac:
                toutes[h.mac] = toutes.get(h.mac, 0) + 1
        for ip in sorted(self.vivants):
            info = self.hosts_info.get(ip) or HostInfo(ip=ip)
            m.append((ip + "\n", "h2"))
            rap = inspecte_mac(info.mac, info, None, toutes)
            m += self._champ("MAC", info.mac, CONF_FACT if info.mac else None)
            m.append((rap["verdict"] + f" · {rap['score']}/100\n", "muted"))
            m += self._champ("Nom", info.name)
            m += self._champ("Constructeur", info.vendor)
            m += self._champ("Entreprise", info.org, info.org_conf or None)
            m += self._champ("Type", info.kind)
            m.append(("\n", ""))
        self._write(self.fiche, m)

    def _menu_contextuel(self, event):
        iid = self.tree.identify_row(event.y)
        if not iid:
            return
        self.tree.selection_set(iid)
        ip, _, port = iid.rpartition("|")
        info = self.hosts_info.get(ip)
        r = self.res_map.get((ip, int(port)))
        menu = tk.Menu(self, tearoff=0, bg=PANEL2, fg=FG, borderwidth=0)
        menu.add_command(label="Copier le constat", command=lambda: self._copie(
            r.headline() if r else ""))
        menu.add_command(label="Copier l'adresse", command=lambda: self._copie(ip))
        if info and info.mac:
            menu.add_command(label="Copier la MAC", command=lambda: self._copie(info.mac))
        menu.add_command(label="Ouvrir dans le navigateur",
                         command=lambda: self._ouvre(ip, int(port)))
        menu.tk_popup(event.x_root, event.y_root)

    def _copie(self, texte):
        self.clipboard_clear()
        self.clipboard_append(texte)
        self.status.set("Copié.")

    def _ouvre(self, ip, port):
        import webbrowser
        schema = "https" if port in TLS_PORTS else "http"
        webbrowser.open(f"{schema}://{ip}:{port}/")

    def export(self, format_):
        if not self.results:
            messagebox.showinfo("Export", "Aucun résultat à exporter.")
            return
        ext, defaut = ("json", "colanet.json") if format_ == "json" else ("csv", "colanet.csv")
        chemin = filedialog.asksaveasfilename(defaultextension="." + ext,
                                              initialfile=defaut,
                                              filetypes=[(ext.upper(), "*." + ext)])
        if not chemin:
            return
        try:
            if format_ == "json":
                data = {"cibles": self._cibles, "ports": self.scanned_ports,
                        "appareils": [],
                        "constats": [asdict(r) for r in self.results if r.ip in self.vivants]}
                toutes = {}
                for h in self.hosts_info.values():
                    if h.mac:
                        toutes[h.mac] = toutes.get(h.mac, 0) + 1
                for ip in sorted(self.vivants):
                    info = self.hosts_info.get(ip) or HostInfo(ip=ip)
                    d = asdict(info)
                    d["examen_mac"] = inspecte_mac(info.mac, info, None, toutes)
                    data["appareils"].append(d)
                with open(chemin, "w", encoding="utf-8") as f:
                    json.dump(data, f, ensure_ascii=False, indent=2)
            else:
                with open(chemin, "w", encoding="utf-8-sig", newline="") as f:
                    w = csv.writer(f, delimiter=";")
                    w.writerow(["IP", "MAC", "Examen MAC", "Nom", "Entreprise", "Source "
                                "entreprise", "Constructeur", "Type", "Port", "Service",
                                "Risque", "CVE", "Constats", "Conseils", "Bannière"])
                    toutes = {}
                    for h in self.hosts_info.values():
                        if h.mac:
                            toutes[h.mac] = toutes.get(h.mac, 0) + 1
                    for r in self.results:
                        if r.ip not in self.vivants:
                            continue
                        info = self.hosts_info.get(r.ip) or HostInfo(ip=r.ip)
                        rap = inspecte_mac(info.mac, info, None, toutes)
                        w.writerow([r.ip, info.mac, f"{rap['verdict']} {rap['score']}/100",
                                    info.name, info.org, info.org_conf, info.vendor,
                                    info.kind, r.port, r.service, r.risk,
                                    " ".join(c[0] for c in (r.extra.get("cve") or [])),
                                    " | ".join(t for _, t in r.issues),
                                    " | ".join(dict.fromkeys(r.advices)), r.banner])
            self.status.set(f"Exporté : {chemin}")
        except OSError as e:
            messagebox.showerror("Export", str(e))

    def _close(self):
        if getattr(self, "_ambiance_id", None) is not None:
            try:
                self.after_cancel(self._ambiance_id)
            except (tk.TclError, ValueError):
                pass
            self._ambiance_id = None
        self.stop_evt.set()
        self.capture_stop.set()
        self._vnc_deconnecter(silencieux=True)
        annulation_multi = getattr(self, "_term_multi_annulation", None)
        if annulation_multi is not None:
            annulation_multi.set()
        for onglet in list(getattr(self, "term_onglets", [])):
            if onglet.get("en_cours"):
                onglet["ferme"] = True
                self._term_stop(onglet, silencieux=True)
        sauve_cache_oui()
        self.destroy()


# ══════════════════════════════════════════════════════════════════════════════
#  DÉMARRAGE
# ══════════════════════════════════════════════════════════════════════════════

def _rapporte(exc_type, exc, tb):
    trace = "".join(traceback.format_exception(exc_type, exc, tb))
    try:
        boite = tk.Tk()
        boite.withdraw()
        messagebox.showerror("ColaNet — erreur au démarrage", trace[-2500:])
        boite.destroy()
    except Exception:
        print(trace)


if __name__ == "__main__":
    if sys.platform == "win32":
        # Sans ceci, Windows étire l'image de la fenêtre sur les écrans
        # réglés à 125 %/150 % : texte flou et impression d'éloignement.
        try:
            import ctypes
            try:
                ctypes.windll.shcore.SetProcessDpiAwareness(2)  # par moniteur
            except Exception:
                ctypes.windll.user32.SetProcessDPIAware()
        except Exception:
            pass
    if getattr(sys, "frozen", False):
        try:
            import ctypes
            ctypes.windll.kernel32.SetConsoleTitleW("ColaNet")
        except Exception:
            pass
    try:
        App().mainloop()
    except Exception:
        _rapporte(*sys.exc_info())
        raise

#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
ColaNet — Inventaire réseau, scan de ports, audit, CVE (information uniquement),
examen MAC, contrôle de façade publique.

Usage défensif : n'analysez QUE vos propres équipements ou pour lesquels vous
disposez d'une autorisation écrite.

Cette version :
  • Ne contient aucune instruction d'exploitation : les correspondances CVE
    indiquent l'identifiant, la gravité et une description du risque, rien de plus.
  • N'envoie aucune donnée à l'extérieur : tout reste local, export CSV/JSON
    uniquement, à l'initiative de l'utilisateur.

Lancer : python colanet.py
"""

VERSION = "0.10.0-beta"

import base64
import csv
import hashlib
import hmac
import http.client
import io
import ipaddress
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
import tkinter as tk
import tkinter.font as tkfont
import traceback
import urllib.request
from dataclasses import dataclass, field, asdict
from tkinter import ttk, filedialog, messagebox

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
    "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"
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
    "https://ifconfig.me/ip",
    "https://icanhazip.com",
    "https://api64.ipify.org",
)

PORT_MAP_PATH = os.path.join(os.path.expanduser("~"), ".colanet_mapping.json")

SIGNATURES_BOX = (
    r"^https?://\d+\.\d+\.\d+\.\d+[/:]",
    r"box|livebox|freebox|bbox|sfr|numericable|routeur|gateway",
    r"<title>\s*(index|bienvenue|welcome|\w*\s*box)",
)


def ip_publique(timeout=5):
    for url in SERVICES_IP:
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "ColaNet/6.0"})
            with urllib.request.urlopen(req, timeout=timeout) as r:
                brut = r.read(120).decode("utf-8", "replace").strip()
            try:
                return str(ipaddress.ip_address(brut)), url.split("/")[2]
            except ValueError:
                continue
        except Exception:
            continue
    return "", ""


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


def _commande_install_nmap(mode):
    """Retourne la commande d'installation automatique de nmap adaptée au
    système (liste prête pour Popen/shell), ou None si aucune méthode connue
    n'est disponible ici — l'utilisateur doit alors l'installer lui-même.
    nmap est un outil de scan réseau standard, dans le même esprit que ce
    que ColaNet fait déjà lui-même (découverte d'hôtes, ports ouverts) : pas
    un outil d'exploitation."""
    if mode == "wsl":
        # La distribution WSL par défaut (Ubuntu/Debian) utilise apt ; si ce
        # n'est pas le cas ici, l'échec reste visible dans le terminal et
        # l'utilisateur peut adapter la commande lui-même.
        return ["sudo", "apt-get", "install", "-y", "nmap"]
    if sys.platform == "win32":
        if shutil.which("winget"):
            return ["winget", "install", "-e", "--id", "Insecure.Nmap", "--silent",
                    "--accept-source-agreements", "--accept-package-agreements"]
        if shutil.which("choco"):
            return ["choco", "install", "nmap", "-y"]
        return None
    if sys.platform == "darwin":
        if shutil.which("brew"):
            return ["brew", "install", "nmap"]
        return None
    for gestionnaire, args in (
        ("apt-get", ["sudo", "apt-get", "install", "-y", "nmap"]),
        ("dnf", ["sudo", "dnf", "install", "-y", "nmap"]),
        ("yum", ["sudo", "yum", "install", "-y", "nmap"]),
        ("pacman", ["sudo", "pacman", "-S", "--noconfirm", "nmap"]),
        ("zypper", ["sudo", "zypper", "install", "-y", "nmap"]),
        ("apk", ["sudo", "apk", "add", "nmap"]),
    ):
        if shutil.which(gestionnaire):
            return args
    return None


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

_RE_ANSI = re.compile(
    "\x1b\\[[0-?]*[ -/]*[@-~]"        # séquences CSI : couleurs, curseur, modes
    "|\x1b\\][^\x07\x1b]*(?:\x07|\x1b\\\\)"  # séquences OSC : titre de fenêtre...
    "|\x1b[@-Z\\\\-_]"                # séquences courtes à 2 caractères
)


def _term_filtre_ansi(texte):
    """Retire les séquences d'échappement terminal (couleurs, positionnement
    du curseur, modes spéciaux comme le collage entre parenthèses...) que
    ssh/bash envoient normalement à un VRAI terminal pour qu'il les
    interprète. La zone de sortie de ColaNet est une simple zone de texte,
    pas un émulateur de terminal complet (pas de couleurs, pas de
    repositionnement du curseur) : sans ce filtre, ces codes s'affichent
    tels quels (illisibles) plutôt que d'être exécutés silencieusement
    comme le ferait un vrai terminal."""
    return _RE_ANSI.sub("", texte)


class _SessionTermPosix:
    """Pseudo-terminal POSIX (pty.openpty) : utilisé pour le shell natif sur
    Linux/Unix. Une seule commande à la fois, comme avant, mais avec un vrai
    TTY cette fois."""

    def __init__(self, commande, cwd):
        import pty
        self.master_fd, esclave_fd = pty.openpty()
        self.proc = subprocess.Popen(commande, shell=True, cwd=cwd,
                                     stdin=esclave_fd, stdout=esclave_fd,
                                     stderr=esclave_fd, start_new_session=True)
        os.close(esclave_fd)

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
        return donnees.decode("utf-8", errors="replace")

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

    def __init__(self, commande, cwd):
        self.p = _winpty.PtyProcess.spawn(commande, cwd=cwd)
        self._reste_octets = b""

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


# ── Client VNC (RFB) : onglet « VNC » ───────────────────────────────────────
# Implémenté à la main (socket + struct), sans dépendance externe : un client
# RFB minimal, encodages Raw et CopyRect seulement (pas de compression — ça
# suffit largement pour un usage ponctuel d'administration sur son propre
# réseau, et ça évite d'embarquer un décodeur zlib/Tight/Hextile). Comme pour
# le Terminal (ssh) : on se CONNECTE à un service qu'on administre, on ne
# contourne ni ne casse aucune authentification — le mot de passe doit être
# fourni par l'utilisateur, exactement comme avec n'importe quel client VNC
# du commerce (RealVNC, TightVNC, TigerVNC...).
#
# L'authentification "VNC Authentication" (RFC 6143 §7.2.2) chiffre un défi
# de 16 octets avec DES, en utilisant le mot de passe (tronqué/complété à 8
# octets) comme clé — mais avec les bits de chaque octet de la clé inversés,
# une bizarrerie historique de l'implémentation d'origine que tous les
# clients/serveurs VNC reproduisent depuis pour rester compatibles entre eux.
# Python n'a pas DES dans sa bibliothèque standard : implémentation complète
# ci-dessous (vérifiée contre le vecteur de test DES officiel).

_DES_IP = [58,50,42,34,26,18,10,2, 60,52,44,36,28,20,12,4,
          62,54,46,38,30,22,14,6, 64,56,48,40,32,24,16,8,
          57,49,41,33,25,17,9,1, 59,51,43,35,27,19,11,3,
          61,53,45,37,29,21,13,5, 63,55,47,39,31,23,15,7]
_DES_FP = [40,8,48,16,56,24,64,32, 39,7,47,15,55,23,63,31,
          38,6,46,14,54,22,62,30, 37,5,45,13,53,21,61,29,
          36,4,44,12,52,20,60,28, 35,3,43,11,51,19,59,27,
          34,2,42,10,50,18,58,26, 33,1,41,9,49,17,57,25]
_DES_PC1 = [57,49,41,33,25,17,9, 1,58,50,42,34,26,18,
           10,2,59,51,43,35,27, 19,11,3,60,52,44,36,
           63,55,47,39,31,23,15, 7,62,54,46,38,30,22,
           14,6,61,53,45,37,29, 21,13,5,28,20,12,4]
_DES_PC2 = [14,17,11,24,1,5, 3,28,15,6,21,10,
           23,19,12,4,26,8, 16,7,27,20,13,2,
           41,52,31,37,47,55, 30,40,51,45,33,48,
           44,49,39,56,34,53, 46,42,50,36,29,32]
_DES_E = [32,1,2,3,4,5, 4,5,6,7,8,9,
         8,9,10,11,12,13, 12,13,14,15,16,17,
         16,17,18,19,20,21, 20,21,22,23,24,25,
         24,25,26,27,28,29, 28,29,30,31,32,1]
_DES_P = [16,7,20,21, 29,12,28,17, 1,15,23,26, 5,18,31,10,
         2,8,24,14, 32,27,3,9, 19,13,30,6, 22,11,4,25]
_DES_SBOXES = [
 [14,4,13,1,2,15,11,8,3,10,6,12,5,9,0,7,
  0,15,7,4,14,2,13,1,10,6,12,11,9,5,3,8,
  4,1,14,8,13,6,2,11,15,12,9,7,3,10,5,0,
  15,12,8,2,4,9,1,7,5,11,3,14,10,0,6,13],
 [15,1,8,14,6,11,3,4,9,7,2,13,12,0,5,10,
  3,13,4,7,15,2,8,14,12,0,1,10,6,9,11,5,
  0,14,7,11,10,4,13,1,5,8,12,6,9,3,2,15,
  13,8,10,1,3,15,4,2,11,6,7,12,0,5,14,9],
 [10,0,9,14,6,3,15,5,1,13,12,7,11,4,2,8,
  13,7,0,9,3,4,6,10,2,8,5,14,12,11,15,1,
  13,6,4,9,8,15,3,0,11,1,2,12,5,10,14,7,
  1,10,13,0,6,9,8,7,4,15,14,3,11,5,2,12],
 [7,13,14,3,0,6,9,10,1,2,8,5,11,12,4,15,
  13,8,11,5,6,15,0,3,4,7,2,12,1,10,14,9,
  10,6,9,0,12,11,7,13,15,1,3,14,5,2,8,4,
  3,15,0,6,10,1,13,8,9,4,5,11,12,7,2,14],
 [2,12,4,1,7,10,11,6,8,5,3,15,13,0,14,9,
  14,11,2,12,4,7,13,1,5,0,15,10,3,9,8,6,
  4,2,1,11,10,13,7,8,15,9,12,5,6,3,0,14,
  11,8,12,7,1,14,2,13,6,15,0,9,10,4,5,3],
 [12,1,10,15,9,2,6,8,0,13,3,4,14,7,5,11,
  10,15,4,2,7,12,9,5,6,1,13,14,0,11,3,8,
  9,14,15,5,2,8,12,3,7,0,4,10,1,13,11,6,
  4,3,2,12,9,5,15,10,11,14,1,7,6,0,8,13],
 [4,11,2,14,15,0,8,13,3,12,9,7,5,10,6,1,
  13,0,11,7,4,9,1,10,14,3,5,12,2,15,8,6,
  1,4,11,13,12,3,7,14,10,15,6,8,0,5,9,2,
  6,11,13,8,1,4,10,7,9,5,0,15,14,2,3,12],
 [13,2,8,4,6,15,11,1,10,9,3,14,5,0,12,7,
  1,15,13,8,10,3,7,4,12,5,6,11,0,14,9,2,
  7,11,4,1,9,12,14,2,0,6,10,13,15,3,5,8,
  2,1,14,7,4,10,8,13,15,12,9,0,3,5,6,11],
]
_DES_SHIFTS = [1,1,2,2,2,2,2,2,1,2,2,2,2,2,2,1]


def _des_bits_from_bytes(data):
    bits = []
    for octet in data:
        for i in range(7, -1, -1):
            bits.append((octet >> i) & 1)
    return bits


def _des_bytes_from_bits(bits):
    out = bytearray(len(bits) // 8)
    for i, b in enumerate(bits):
        if b:
            out[i // 8] |= (1 << (7 - (i % 8)))
    return bytes(out)


def _des_permute(bits, table):
    return [bits[p - 1] for p in table]


def _des_key_schedule(cle8):
    bits = _des_permute(_des_bits_from_bytes(cle8), _DES_PC1)
    C, D = bits[:28], bits[28:]
    sous_cles = []
    for decalage in _DES_SHIFTS:
        C = C[decalage:] + C[:decalage]
        D = D[decalage:] + D[:decalage]
        sous_cles.append(_des_permute(C + D, _DES_PC2))
    return sous_cles


def _des_sbox(bits48):
    out = []
    for i in range(8):
        bloc = bits48[i * 6:(i + 1) * 6]
        ligne = (bloc[0] << 1) | bloc[5]
        colonne = (bloc[1] << 3) | (bloc[2] << 2) | (bloc[3] << 1) | bloc[4]
        val = _DES_SBOXES[i][ligne * 16 + colonne]
        out += [(val >> 3) & 1, (val >> 2) & 1, (val >> 1) & 1, val & 1]
    return out


def _des_encrypt_block(cle8, bloc8):
    """Chiffre un unique bloc de 8 octets avec DES (mode ECB, un seul bloc —
    exactement ce qu'il faut pour le défi VNC, qui chiffre ses deux moitiés de
    8 octets indépendamment, sans chaînage)."""
    sous_cles = _des_key_schedule(cle8)
    bits = _des_permute(_des_bits_from_bytes(bloc8), _DES_IP)
    L, R = bits[:32], bits[32:]
    for i in range(16):
        etendu = _des_permute(R, _DES_E)
        xore = [a ^ b for a, b in zip(etendu, sous_cles[i])]
        substitue = _des_permute(_des_sbox(xore), _DES_P)
        nouveau_R = [a ^ b for a, b in zip(L, substitue)]
        L, R = R, nouveau_R
    return _des_bytes_from_bits(_des_permute(R + L, _DES_FP))


def _vnc_inverse_bits_octet(b):
    b = ((b & 0xF0) >> 4) | ((b & 0x0F) << 4)
    b = ((b & 0xCC) >> 2) | ((b & 0x33) << 2)
    b = ((b & 0xAA) >> 1) | ((b & 0x55) << 1)
    return b


def _vnc_cle_depuis_mdp(mdp):
    brut = mdp.encode("latin-1", errors="replace")[:8]
    brut = brut + b"\x00" * (8 - len(brut))
    return bytes(_vnc_inverse_bits_octet(b) for b in brut)


def _vnc_chiffrer_defi(mdp, defi16):
    cle = _vnc_cle_depuis_mdp(mdp)
    return _des_encrypt_block(cle, defi16[:8]) + _des_encrypt_block(cle, defi16[8:])


# ── Authentification « RSA-AES » (type de sécurité RFB 129) ────────────────
# Pas dans la RFC 6143 d'origine : extension créée par RealVNC et reprise par
# UltraVNC/libvncserver/TigerVNC/noVNC pour la compatibilité. Documentation
# communautaire incomplète/contradictoire sur certains détails ; les détails
# ci-dessous ont été vérifiés octet par octet face à l'implémentation de
# référence noVNC (core/ra2.js, classe RSAAESAuthenticationState), qui
# interopère couramment avec de vrais serveurs RealVNC — c'est ce que propose
# un serveur RealVNC moderne en mode « secure methods only » (avec VeNCrypt
# 19, qui ajoute une couche TLS complète non gérée ici, et RA2 5, bien moins
# répandu ; 129 est de loin le choix le plus rentable des trois).
#
# noVNC suppose toujours un aléa de 16 octets (SHA-1/AES-128). En pratique,
# de vrais serveurs RealVNC envoient parfois un aléa de 32 octets sous ce
# même numéro de type 129 (SHA-256/AES-256 — probablement un réglage de
# robustesse du chiffrement côté serveur, sans changer le numéro de type) :
# les deux variantes existent réellement sous ce nom. La taille de l'aléa du
# serveur, lue en premier, détermine laquelle est en face et adapte la suite
# en conséquence (voir _negocier_rsa_aes) — ni le numéro de type ni la
# taille de la clé RSA du serveur ne permettent de le savoir à l'avance.
#
# Déroulé (handshake) :
#   1. Serveur envoie sa clé publique RSA (longueur en bits, puis module N et
#      exposant E, chacun sur ceil(bits/8) octets, en big-endian).
#   2. Client génère sa propre paire RSA (2048 bits, exposant 65537 — valeurs
#      fixes attendues par les serveurs, cf. implémentation TigerVNC/noVNC) et
#      renvoie sa clé publique au même format.
#   3. Serveur tire un nombre aléatoire (16 ou 32 octets selon la variante),
#      le chiffre avec la clé publique du client (PKCS#1 v1.5) et l'envoie
#      (longueur U16 + chiffré) ; le client fait de même avec son propre
#      aléa, de la même taille que celui du serveur, chiffré avec la clé
#      publique du serveur.
#   4. Chaque côté dérive deux clés de session (16 octets -> AES-128 via
#      SHA-1 tronqué, ou 32 octets -> AES-256 via SHA-256 complet, selon la
#      taille de l'aléa) : clé_client = hachage(aléa_serveur ‖ aléa_client),
#      clé_serveur = hachage(aléa_client ‖ aléa_serveur). La clé « client »
#      chiffre tout ce que le client envoie, la clé « serveur » tout ce que
#      le serveur envoie.
#   5. Les deux parties confirment la clé publique de l'autre par un hash
#      (même algorithme que ci-dessus, sur les deux empreintes de clé
#      publique — chacune préfixée de ses 4 octets de longueur en bits —
#      concaténées dans un ordre puis dans l'autre) : le client envoie
#      ClientHash = hachage(clé_client ‖ clé_serveur) en premier, puis lit et
#      vérifie ServerHash = hachage(clé_serveur ‖ clé_client) envoyé par le
#      serveur.
#   6. À partir de la dérivation des clés de session, TOUT le reste de la
#      session (le hash de confirmation ci-dessus, sous-type, identifiants,
#      SecurityResult, puis tout le trafic RFB habituel —
#      ClientInit/ServerInit/FramebufferUpdate/évènements souris-clavier)
#      passe par un tunnel chiffré AES-128-EAX : chaque message est encadré
#      par une longueur U16 (qui sert aussi de donnée authentifiée associée
#      EAX) puis le chiffré puis une empreinte (tag) de 16 octets ; le nonce
#      est un compteur de 16 octets (little-endian), un par sens, qui démarre
#      à 0 et s'incrémente à chaque message.
#
# Chiffrement implémenté intégralement à la main (AES, CMAC/OMAC1, EAX, RSA —
# aucune bibliothèque crypto externe) et vérifié avant tout usage réel contre
# des vecteurs de test officiels : AES-128/256 (FIPS-197 annexes B/C), CMAC-
# AES-128/256 (NIST SP 800-38B), et EAX/RSA par comparaison croisée avec une
# implémentation tierce indépendante (voir les tests effectués pendant le
# développement — non inclus ici pour ne pas alourdir l'appli livrée).

_VNC_AES_SBOX = [
    0x63,0x7c,0x77,0x7b,0xf2,0x6b,0x6f,0xc5,0x30,0x01,0x67,0x2b,0xfe,0xd7,0xab,0x76,
    0xca,0x82,0xc9,0x7d,0xfa,0x59,0x47,0xf0,0xad,0xd4,0xa2,0xaf,0x9c,0xa4,0x72,0xc0,
    0xb7,0xfd,0x93,0x26,0x36,0x3f,0xf7,0xcc,0x34,0xa5,0xe5,0xf1,0x71,0xd8,0x31,0x15,
    0x04,0xc7,0x23,0xc3,0x18,0x96,0x05,0x9a,0x07,0x12,0x80,0xe2,0xeb,0x27,0xb2,0x75,
    0x09,0x83,0x2c,0x1a,0x1b,0x6e,0x5a,0xa0,0x52,0x3b,0xd6,0xb3,0x29,0xe3,0x2f,0x84,
    0x53,0xd1,0x00,0xed,0x20,0xfc,0xb1,0x5b,0x6a,0xcb,0xbe,0x39,0x4a,0x4c,0x58,0xcf,
    0xd0,0xef,0xaa,0xfb,0x43,0x4d,0x33,0x85,0x45,0xf9,0x02,0x7f,0x50,0x3c,0x9f,0xa8,
    0x51,0xa3,0x40,0x8f,0x92,0x9d,0x38,0xf5,0xbc,0xb6,0xda,0x21,0x10,0xff,0xf3,0xd2,
    0xcd,0x0c,0x13,0xec,0x5f,0x97,0x44,0x17,0xc4,0xa7,0x7e,0x3d,0x64,0x5d,0x19,0x73,
    0x60,0x81,0x4f,0xdc,0x22,0x2a,0x90,0x88,0x46,0xee,0xb8,0x14,0xde,0x5e,0x0b,0xdb,
    0xe0,0x32,0x3a,0x0a,0x49,0x06,0x24,0x5c,0xc2,0xd3,0xac,0x62,0x91,0x95,0xe4,0x79,
    0xe7,0xc8,0x37,0x6d,0x8d,0xd5,0x4e,0xa9,0x6c,0x56,0xf4,0xea,0x65,0x7a,0xae,0x08,
    0xba,0x78,0x25,0x2e,0x1c,0xa6,0xb4,0xc6,0xe8,0xdd,0x74,0x1f,0x4b,0xbd,0x8b,0x8a,
    0x70,0x3e,0xb5,0x66,0x48,0x03,0xf6,0x0e,0x61,0x35,0x57,0xb9,0x86,0xc1,0x1d,0x9e,
    0xe1,0xf8,0x98,0x11,0x69,0xd9,0x8e,0x94,0x9b,0x1e,0x87,0xe9,0xce,0x55,0x28,0xdf,
    0x8c,0xa1,0x89,0x0d,0xbf,0xe6,0x42,0x68,0x41,0x99,0x2d,0x0f,0xb0,0x54,0xbb,0x16,
]
_VNC_AES_RCON = [0x01,0x02,0x04,0x08,0x10,0x20,0x40,0x80,0x1b,0x36,0x6c,0xd8,0xab,0x4d]


def _vnc_aes_gmul(a, b):
    """Multiplication dans GF(2^8) (polynôme réducteur 0x11b), pour MixColumns."""
    p = 0
    for _ in range(8):
        if b & 1:
            p ^= a
        hi = a & 0x80
        a = (a << 1) & 0xff
        if hi:
            a ^= 0x1b
        b >>= 1
    return p


def _vnc_aes_etendre_cle(cle):
    """Key schedule AES (FIPS-197). cle : 16 ou 32 octets (AES-128/AES-256).
    Retourne (mots_de_cle, nb_tours)."""
    nk = len(cle) // 4
    nr = {4: 10, 8: 14}[nk]
    w = [list(cle[4 * i:4 * i + 4]) for i in range(nk)]
    for i in range(nk, 4 * (nr + 1)):
        temp = list(w[i - 1])
        if i % nk == 0:
            temp = temp[1:] + temp[:1]
            temp = [_VNC_AES_SBOX[b] for b in temp]
            temp[0] ^= _VNC_AES_RCON[i // nk - 1]
        elif nk > 6 and i % nk == 4:
            temp = [_VNC_AES_SBOX[b] for b in temp]
        w.append([a ^ b for a, b in zip(w[i - nk], temp)])
    return w, nr


def _vnc_aes_chiffrer_bloc(ctx, bloc16):
    """Chiffre un unique bloc de 16 octets. ctx = (mots_de_cle, nb_tours), tel
    que renvoyé par _vnc_aes_etendre_cle(). Sens direct uniquement : CTR et
    CMAC/EAX n'ont besoin que de « chiffrer », jamais de « déchiffrer » un
    bloc AES isolé."""
    w, nr = ctx
    etat = [[bloc16[r + 4 * c] for c in range(4)] for r in range(4)]

    def ajouter_cle_ronde(ronde):
        for c in range(4):
            mot = w[ronde * 4 + c]
            for r in range(4):
                etat[r][c] ^= mot[r]

    def sub_bytes():
        for r in range(4):
            for c in range(4):
                etat[r][c] = _VNC_AES_SBOX[etat[r][c]]

    def shift_rows():
        for r in range(1, 4):
            etat[r] = etat[r][r:] + etat[r][:r]

    def mix_columns():
        for c in range(4):
            a0, a1, a2, a3 = (etat[0][c], etat[1][c], etat[2][c], etat[3][c])
            g = _vnc_aes_gmul
            etat[0][c] = g(a0, 2) ^ g(a1, 3) ^ a2 ^ a3
            etat[1][c] = a0 ^ g(a1, 2) ^ g(a2, 3) ^ a3
            etat[2][c] = a0 ^ a1 ^ g(a2, 2) ^ g(a3, 3)
            etat[3][c] = g(a0, 3) ^ a1 ^ a2 ^ g(a3, 2)

    ajouter_cle_ronde(0)
    for ronde in range(1, nr):
        sub_bytes()
        shift_rows()
        mix_columns()
        ajouter_cle_ronde(ronde)
    sub_bytes()
    shift_rows()
    ajouter_cle_ronde(nr)
    return bytes(etat[r][c] for c in range(4) for r in range(4))


def _vnc_aes_cmac_decaler(bloc16):
    """Doublement dans GF(2^128) (polynôme 0x87), utilisé par CMAC/OMAC1."""
    n = (int.from_bytes(bloc16, "big") << 1)
    if n >> 128:
        n ^= 0x87
    return (n & ((1 << 128) - 1)).to_bytes(16, "big")


def _vnc_aes_xor(a, b):
    return bytes(x ^ y for x, y in zip(a, b))


def _vnc_aes_cmac(ctx, message):
    """CMAC-AES, alias OMAC1 (RFC 4493 / NIST SP 800-38B)."""
    l = _vnc_aes_chiffrer_bloc(ctx, b"\x00" * 16)
    k1 = _vnc_aes_cmac_decaler(l)
    k2 = _vnc_aes_cmac_decaler(k1)
    if message:
        n = (len(message) + 15) // 16
        dernier_complet = (len(message) % 16 == 0)
    else:
        n, dernier_complet = 1, False
    blocs = [message[i * 16:(i + 1) * 16] for i in range(n)] if message else [b""]
    if dernier_complet:
        blocs[-1] = _vnc_aes_xor(blocs[-1], k1)
    else:
        bloc = blocs[-1] + b"\x80"
        bloc = bloc + b"\x00" * (16 - len(bloc))
        blocs[-1] = _vnc_aes_xor(bloc, k2)
    x = b"\x00" * 16
    for bloc in blocs:
        x = _vnc_aes_chiffrer_bloc(ctx, _vnc_aes_xor(x, bloc))
    return x


def _vnc_aes_omac_t(ctx, t, message):
    """OMAC avec distinction (« tweak ») : utilisé trois fois par EAX, une
    fois par rôle (nonce / en-tête / texte chiffré), avec t = 0, 1, 2."""
    return _vnc_aes_cmac(ctx, b"\x00" * 15 + bytes([t]) + message)


def _vnc_aes_ctr_xor(ctx, compteur16, data):
    """Chiffrement/déchiffrement CTR (symétrique) : compteur16 = bloc de
    compteur initial (128 bits, incrémenté en big-endian comme un AES-CTR
    classique — indépendant du nonce 16 octets petit-boutiste du protocole
    RSA-AES, qui ne sert qu'à produire ce compteur initial via OMAC)."""
    out = bytearray(len(data))
    compteur = int.from_bytes(compteur16, "big")
    masque = (1 << 128) - 1
    for i in range(0, len(data), 16):
        flux = _vnc_aes_chiffrer_bloc(ctx, compteur.to_bytes(16, "big"))
        morceau = data[i:i + 16]
        for j, o in enumerate(morceau):
            out[i + j] = o ^ flux[j]
        compteur = (compteur + 1) & masque
    return bytes(out)


def _vnc_eax_chiffrer(ctx, nonce16, entete, clair):
    """Chiffrement authentifié EAX (Bellare/Rogaway/Wagner). Retourne
    (chiffré, tag16)."""
    n_prime = _vnc_aes_omac_t(ctx, 0, nonce16)
    h_prime = _vnc_aes_omac_t(ctx, 1, entete)
    chiffre = _vnc_aes_ctr_xor(ctx, n_prime, clair)
    c_prime = _vnc_aes_omac_t(ctx, 2, chiffre)
    tag = _vnc_aes_xor(_vnc_aes_xor(n_prime, h_prime), c_prime)
    return chiffre, tag


def _vnc_eax_dechiffrer(ctx, nonce16, entete, chiffre, tag):
    """Déchiffrement + vérification EAX. Lève ValueError si le tag ne
    correspond pas (message altéré ou mauvaise clé) : ne jamais renvoyer de
    texte en clair tant que le tag n'est pas vérifié."""
    n_prime = _vnc_aes_omac_t(ctx, 0, nonce16)
    h_prime = _vnc_aes_omac_t(ctx, 1, entete)
    c_prime = _vnc_aes_omac_t(ctx, 2, chiffre)
    tag_attendu = _vnc_aes_xor(_vnc_aes_xor(n_prime, h_prime), c_prime)
    if not hmac.compare_digest(tag_attendu, tag):
        raise ValueError("tag EAX invalide")
    return _vnc_aes_ctr_xor(ctx, n_prime, chiffre)


# RSA : les entiers Python étant de précision arbitraire, l'exponentiation
# modulaire est simplement pow(base, exposant, module) — pas besoin de
# bibliothèque de grands nombres. Reste à écrire : test de primalité
# (Miller-Rabin) pour générer la paire de clés du client, et le bourrage
# PKCS#1 v1.5 (EME) qu'utilise ce protocole pour chiffrer les aléas de 16
# octets échangés pendant le handshake.

_VNC_RSA_PETITS_PREMIERS = [
    2,3,5,7,11,13,17,19,23,29,31,37,41,43,47,53,59,61,67,71,73,79,83,89,97,
    101,103,107,109,113,127,131,137,139,149,151,157,163,167,173,179,181,191,
    193,197,199,211,223,227,229,233,239,241,251,257,263,269,271,277,281,283,
    293,307,311,313,317,331,337,347,349,353,359,367,373,379,383,389,397,401,
    409,419,421,431,433,439,443,449,457,461,463,467,479,487,491,499,503,509,
]


def _vnc_rsa_est_probable_premier(n, rounds=40):
    """Test de primalité de Miller-Rabin (probabiliste, 40 passes — marge
    très confortable : la probabilité qu'un composé passe est <= 4^-40)."""
    if n < 2:
        return False
    for p in _VNC_RSA_PETITS_PREMIERS:
        if n == p:
            return True
        if n % p == 0:
            return False
    d = n - 1
    r = 0
    while d % 2 == 0:
        d //= 2
        r += 1
    for _ in range(rounds):
        a = secrets.randbelow(n - 3) + 2
        x = pow(a, d, n)
        if x == 1 or x == n - 1:
            continue
        for _ in range(r - 1):
            x = pow(x, 2, n)
            if x == n - 1:
                break
        else:
            return False
    return True


def _vnc_rsa_nombre_premier(bits):
    """Tire un nombre premier aléatoire de la taille demandée (en bits)."""
    while True:
        n = secrets.randbits(bits) | (1 << (bits - 1)) | 1
        if any(n % p == 0 and n != p for p in _VNC_RSA_PETITS_PREMIERS):
            continue
        if _vnc_rsa_est_probable_premier(n):
            return n


def _vnc_rsa_pgcd_etendu(a, b):
    if a == 0:
        return (b, 0, 1)
    g, x1, y1 = _vnc_rsa_pgcd_etendu(b % a, a)
    return (g, y1 - (b // a) * x1, x1)


def _vnc_rsa_inverse_mod(a, m):
    g, x, _ = _vnc_rsa_pgcd_etendu(a % m, m)
    if g != 1:
        raise ValueError("pas d'inverse modulaire")
    return x % m


def _vnc_rsa_generer_cle(bits=2048, exposant=65537):
    """Génère une paire de clés RSA « à la volée » pour l'échange de clé du
    client (une par connexion — RSA-AES exige que le client ait lui aussi une
    paire, pas seulement le serveur, pour un échange mutuel façon Diffie-
    Hellman qui empêche un tiers de rejouer ou de forcer une clé de session).
    Retourne (n, e, d)."""
    while True:
        p = _vnc_rsa_nombre_premier(bits // 2)
        q = _vnc_rsa_nombre_premier(bits // 2)
        if p == q:
            continue
        n = p * q
        if n.bit_length() != bits:
            continue
        phi = (p - 1) * (q - 1)
        try:
            d = _vnc_rsa_inverse_mod(exposant, phi)
        except ValueError:
            continue
        return n, exposant, d


def _vnc_rsa_pkcs1_chiffrer(n, e, taille_octets, message):
    """Chiffrement RSA avec bourrage EME-PKCS#1 v1.5 (celui qu'utilise ce
    protocole, pas OAEP) : 0x00 0x02 PS 0x00 M, PS = octets aléatoires non
    nuls complétant jusqu'à taille_octets."""
    if len(message) > taille_octets - 11:
        raise ValueError("message trop long pour ce module RSA")
    ps_len = taille_octets - len(message) - 3
    ps = bytearray()
    while len(ps) < ps_len:
        ps.extend(b for b in secrets.token_bytes(ps_len - len(ps)) if b != 0)
    bloc = b"\x00\x02" + bytes(ps[:ps_len]) + b"\x00" + message
    return pow(int.from_bytes(bloc, "big"), e, n).to_bytes(taille_octets, "big")


def _vnc_rsa_pkcs1_dechiffrer(n, d, taille_octets, chiffre):
    bloc = pow(int.from_bytes(chiffre, "big"), d, n).to_bytes(taille_octets, "big")
    if bloc[0:2] != b"\x00\x02":
        raise ValueError("bourrage PKCS#1 invalide")
    idx = bloc.find(b"\x00", 2)
    if idx < 0:
        raise ValueError("bourrage PKCS#1 invalide (pas de séparateur)")
    return bloc[idx + 1:]


# Table des touches spéciales (nom Tkinter → keysym X11, cf. RFC 6143 §7.5.4).
# Les touches imprimables ordinaires (lettres, chiffres, ponctuation) n'ont
# pas besoin d'être listées : leur keysym X11 est simplement leur code
# Latin-1, géré directement dans _keysym_vnc_depuis_event.
_X11_KEYSYMS = {
    "BackSpace": 0xff08, "Tab": 0xff09, "Return": 0xff0d, "Escape": 0xff1b,
    "Delete": 0xffff, "Home": 0xff50, "Left": 0xff51, "Up": 0xff52,
    "Right": 0xff53, "Down": 0xff54, "Prior": 0xff55, "Page_Up": 0xff55,
    "Next": 0xff56, "Page_Down": 0xff56, "End": 0xff57, "Insert": 0xff63,
    "Shift_L": 0xffe1, "Shift_R": 0xffe2, "Control_L": 0xffe3, "Control_R": 0xffe4,
    "Caps_Lock": 0xffe5, "Alt_L": 0xffe9, "Alt_R": 0xffea,
    "Super_L": 0xffeb, "Super_R": 0xffec, "Menu": 0xff67,
    "F1": 0xffbe, "F2": 0xffbf, "F3": 0xffc0, "F4": 0xffc1, "F5": 0xffc2,
    "F6": 0xffc3, "F7": 0xffc4, "F8": 0xffc5, "F9": 0xffc6, "F10": 0xffc7,
    "F11": 0xffc8, "F12": 0xffc9, "space": 0x0020,
}


def _keysym_vnc_depuis_event(event):
    sym = event.keysym
    if sym in _X11_KEYSYMS:
        return _X11_KEYSYMS[sym]
    if event.char and 0x20 <= ord(event.char) < 0x100:
        return ord(event.char)
    if len(sym) == 1:
        return ord(sym)
    return None


class VncErreur(Exception):
    pass


# Taille maximale d'une trame EAX envoyée (bien en dessous de la limite U16 —
# 65535 — imposée par le format de trame RSA-AES) : un rectangle Raw peut
# largement dépasser cette taille (ex. 800x600x4 ~ 1,9 Mo), donc une fois le
# chiffrement actif, _envoyer() découpe en plusieurs trames ; côté lecture,
# _recv_exact() reconstitue un flux continu à partir d'autant de trames que
# nécessaire — exactement comme le ferait une couche TLS sous la couche RFB.
_VNC_EAX_TAILLE_TRAME_MAX = 32768


class VncClient:
    """Client RFB minimal, tourne dans son propre thread. Décode uniquement
    les encodages Raw et CopyRect (annoncés comme les deux seuls acceptés dans
    SetEncodings, donc un serveur correct ne doit jamais en envoyer d'autre).
    Le framebuffer décodé est accessible (sous verrou) en BGRX 32 bits par
    pixel — format imposé au serveur via SetPixelFormat pour ne jamais avoir à
    gérer les autres formats possibles."""

    def __init__(self, host, port, mot_de_passe="", on_pret=None, on_frame=None, on_erreur=None):
        self.host = host
        self.port = port
        self.mot_de_passe = mot_de_passe
        self.on_pret = on_pret
        self.on_frame = on_frame
        self.on_erreur = on_erreur
        self.sock = None
        self.largeur = 0
        self.hauteur = 0
        self.framebuffer = bytearray()
        self.verrou = threading.Lock()
        self.arret = threading.Event()
        # État de la couche de transport chiffrée RSA-AES (type 129) : tant
        # que _chiffre_actif est False, _envoyer()/_recv_exact() sont de
        # simples passe-plats vers la socket, à l'identique du comportement
        # d'origine (None / VNC Authentication). Dès que RSA-AES a dérivé ses
        # clés de session, _chiffre_actif passe à True et TOUT le reste de la
        # conversation (y compris le SecurityResult qui suit immédiatement)
        # passe par le tunnel AES-EAX, sans que le reste du code n'ait besoin
        # de le savoir — un seul endroit (ici) connaît la différence.
        self._chiffre_actif = False
        self._eax_ctx_lecture = None
        self._eax_ctx_ecriture = None
        self._eax_compteur_lecture = 0
        self._eax_compteur_ecriture = 0
        self._eax_tampon_lecture = b""
        self._verrou_ecriture = threading.Lock()

    def demarrer(self):
        threading.Thread(target=self._boucle, daemon=True).start()

    def arreter(self):
        self.arret.set()
        try:
            if self.sock:
                self.sock.close()
        except OSError:
            pass

    def envoyer_pointeur(self, x, y, masque_boutons):
        if not self.sock:
            return
        try:
            self._envoyer(struct.pack(">BBHH", 5, masque_boutons,
                                      max(0, min(0xffff, int(x))),
                                      max(0, min(0xffff, int(y)))))
        except OSError:
            pass

    def envoyer_touche(self, keysym, appui):
        if not self.sock:
            return
        try:
            self._envoyer(struct.pack(">BBxxI", 4, 1 if appui else 0, keysym))
        except OSError:
            pass

    def _envoyer(self, data):
        """Écrit sur la socket — en clair, ou (une fois RSA-AES négocié) sous
        forme d'une ou plusieurs trames AES-EAX. Seul endroit qui écrit sur
        self.sock après le handshake initial : à la fois le thread de fond
        (_boucle) et le thread Tk (envoyer_pointeur/envoyer_touche) peuvent
        appeler cette méthode, d'où le verrou — le compteur de nonce doit
        rester cohérent avec l'ordre réel des octets envoyés sur le fil."""
        if not self._chiffre_actif:
            self.sock.sendall(data)
            return
        with self._verrou_ecriture:
            for i in range(0, len(data), _VNC_EAX_TAILLE_TRAME_MAX):
                morceau = data[i:i + _VNC_EAX_TAILLE_TRAME_MAX]
                entete = struct.pack(">H", len(morceau))
                nonce = self._eax_compteur_ecriture.to_bytes(16, "little")
                chiffre, tag = _vnc_eax_chiffrer(self._eax_ctx_ecriture, nonce, entete, morceau)
                self.sock.sendall(entete + chiffre + tag)
                self._eax_compteur_ecriture += 1

    def _recv_exact_brut(self, n):
        """Lecture bas niveau, directement sur la socket — utilisée pour tout
        ce qui précède l'activation du chiffrement (y compris par le
        handshake RSA-AES lui-même, qui doit lire en clair jusqu'à avoir
        dérivé ses clés de session)."""
        buf = b""
        while len(buf) < n:
            if self.arret.is_set():
                raise VncErreur("arrêté")
            morceau = self.sock.recv(n - len(buf))
            if not morceau:
                raise VncErreur("connexion fermée par le serveur")
            buf += morceau
        return buf

    def _lire_trame_chiffree(self):
        entete = self._recv_exact_brut(2)
        longueur = struct.unpack(">H", entete)[0]
        chiffre = self._recv_exact_brut(longueur)
        tag = self._recv_exact_brut(16)
        nonce = self._eax_compteur_lecture.to_bytes(16, "little")
        try:
            clair = _vnc_eax_dechiffrer(self._eax_ctx_lecture, nonce, entete, chiffre, tag)
        except ValueError:
            raise VncErreur("message chiffré invalide (intégrité RSA-AES) : "
                            "connexion abandonnée par précaution.")
        self._eax_compteur_lecture += 1
        return clair

    def _recv_exact(self, n):
        """Lit exactement n octets du flux logique RFB — en clair tant que
        RSA-AES n'est pas actif, sinon reconstitué à partir d'autant de
        trames AES-EAX que nécessaire (une trame ne correspond pas forcément
        à un message RFB : _envoyer() découpe, donc on tamponne ici)."""
        if not self._chiffre_actif:
            return self._recv_exact_brut(n)
        while len(self._eax_tampon_lecture) < n:
            self._eax_tampon_lecture += self._lire_trame_chiffree()
        morceau = self._eax_tampon_lecture[:n]
        self._eax_tampon_lecture = self._eax_tampon_lecture[n:]
        return morceau

    def _negocier_rsa_aes(self):
        """Handshake complet du type de sécurité 129 (RSA-AES / RA2ne), cf.
        le commentaire détaillé au-dessus de _vnc_aes_etendre_cle(). Jusqu'à
        la dérivation des clés de session, tout passe par _recv_exact_brut
        (lecture brute) et self.sock.sendall via _envoyer (encore en clair à
        ce stade) ; dès que les clés sont dérivées, _chiffre_actif passe à
        True et la suite du handshake (ServerHash/ClientHash/sous-type/
        identifiants) réutilise _envoyer()/_recv_exact() normalement — ce qui
        a pour effet, sans rien faire de spécial, de faire aussi passer le
        SecurityResult qui suit (lu par le code commun à tous les types de
        sécurité, juste après l'appel à cette méthode) par le même tunnel."""
        def _lire_etape(nom, n, brut=True):
            """Comme _recv_exact_brut/_recv_exact, mais précise l'étape en
            cours dans le message si la connexion se ferme ici — utile sur ce
            protocole non normalisé où plusieurs variantes réelles circulent."""
            try:
                return self._recv_exact_brut(n) if brut else self._recv_exact(n)
            except VncErreur as e:
                if "fermée par le serveur" in str(e):
                    raise VncErreur(f"connexion fermée par le serveur pendant « {nom} » "
                                    "(RSA-AES).")
                raise

        # Journal technique : ce protocole RSA-AES n'est documenté nulle part
        # publiquement (aucune spécification RealVNC officielle, seule
        # l'implémentation de référence noVNC existe — et elle ne couvre que
        # la variante 16 octets). Faute de mieux, on consigne ici toutes les
        # valeurs intermédiaires (aléas, clés de session dérivées, empreintes
        # envoyées/attendues) et on les écrit dans un fichier si la
        # négociation échoue, pour pouvoir diagnostiquer un futur échec à
        # partir de données concrètes plutôt que de nouvelles hypothèses.
        journal = {}

        def _ecrire_journal(raison):
            try:
                chemin = os.path.join(tempfile.gettempdir(), "colanet_vnc_diag.log")
                with open(chemin, "a", encoding="utf-8") as f:
                    f.write("=== Échec RSA-AES "
                            f"({time.strftime('%Y-%m-%d %H:%M:%S')}) ===\n")
                    f.write(f"raison : {raison}\n")
                    for cle, val in journal.items():
                        f.write(f"{cle} : {val}\n")
                    f.write("\n")
                return chemin
            except OSError:
                return None

        try:
            bits_serveur = struct.unpack(
                ">I", _lire_etape("clé publique du serveur (taille)", 4))[0]
            if not (512 <= bits_serveur <= 8192):
                raise VncErreur(f"clé publique du serveur de taille suspecte "
                                f"({bits_serveur} bits) : RSA-AES abandonné par précaution.")
            journal["bits_serveur"] = bits_serveur
            taille_serveur = (bits_serveur + 7) // 8
            n_serveur_b = _lire_etape("clé publique du serveur (modulus)", taille_serveur)
            e_serveur_b = _lire_etape("clé publique du serveur (exposant)", taille_serveur)
            n_serveur = int.from_bytes(n_serveur_b, "big")
            e_serveur = int.from_bytes(e_serveur_b, "big")
            journal["e_serveur"] = e_serveur

            # Les deux « empreintes de clé publique » qui entrent dans
            # ServerHash/ClientHash incluent le préfixe de 4 octets (taille en
            # bits), pas seulement le module et l'exposant bruts — confirmé
            # face à l'implémentation de référence noVNC (core/ra2.js).
            cle_serveur_brute = struct.pack(">I", bits_serveur) + n_serveur_b + e_serveur_b
            journal["cle_serveur_brute_hex"] = cle_serveur_brute.hex()

            bits_client = 2048  # taille fixe attendue par les serveurs (RealVNC/TigerVNC/noVNC)
            taille_client = bits_client // 8
            n_client, e_client, d_client = _vnc_rsa_generer_cle(bits_client, 65537)
            n_client_b = n_client.to_bytes(taille_client, "big")
            e_client_b = e_client.to_bytes(taille_client, "big")
            cle_client_brute = struct.pack(">I", bits_client) + n_client_b + e_client_b
            journal["cle_client_brute_hex"] = cle_client_brute.hex()
            self._envoyer(struct.pack(">I", bits_client) + n_client_b + e_client_b)

            # Lit l'aléa du serveur AVANT d'envoyer le sien : l'implémentation
            # de référence (noVNC) fait l'inverse, mais elle suppose toujours
            # un aléa de 16 octets (variante SHA-1/AES-128). En pratique, de
            # vrais serveurs RealVNC envoient parfois un aléa de 32 octets
            # sous ce même numéro de type 129 (variante SHA-256/AES-256) —
            # les deux variantes existent réellement sous ce nom, et seule la
            # taille de l'aléa du serveur permet de savoir laquelle est en
            # face. On doit donc le lire en premier pour pouvoir adapter la
            # taille du sien et l'algorithme de hachage en conséquence.
            taille_alea_serveur = struct.unpack(
                ">H", _lire_etape("aléa du serveur (taille)", 2))[0]
            chiffre_alea_serveur = _lire_etape("aléa du serveur (contenu chiffré)",
                                               taille_alea_serveur)
            journal["taille_alea_serveur_chiffre"] = taille_alea_serveur
            try:
                alea_serveur = _vnc_rsa_pkcs1_dechiffrer(n_client, d_client, taille_client,
                                                          chiffre_alea_serveur)
            except ValueError as e:
                raise VncErreur(f"aléa du serveur illisible (RSA-AES) : {e}.")
            journal["alea_serveur_hex"] = alea_serveur.hex()
            if len(alea_serveur) == 16:
                hachage = hashlib.sha1
                taille_cle_session = 16  # AES-128 (SHA-1 tronqué à 16 des 20 octets)
            elif len(alea_serveur) == 32:
                hachage = hashlib.sha256
                taille_cle_session = 32  # AES-256 (SHA-256 complet)
            else:
                raise VncErreur(
                    "aléa du serveur de taille invalide (RSA-AES) : "
                    f"{len(alea_serveur)} octets après déchiffrement (16 ou 32 attendus) "
                    f"(clé serveur {bits_serveur} bits, chiffré de {taille_alea_serveur} octets) — "
                    f"contenu : {alea_serveur[:64].hex()}")
            journal["hachage_session"] = hachage.__name__

            alea_client = secrets.token_bytes(len(alea_serveur))
            journal["alea_client_hex"] = alea_client.hex()
            chiffre_alea_client = _vnc_rsa_pkcs1_chiffrer(n_serveur, e_serveur, taille_serveur,
                                                           alea_client)
            self._envoyer(struct.pack(">H", len(chiffre_alea_client)) + chiffre_alea_client)

            # Dérivation des clés de session (longueur et algorithme
            # déterminés ci-dessus par la taille réelle de l'aléa du
            # serveur).
            cle_session_client = hachage(alea_serveur + alea_client).digest()[:taille_cle_session]
            cle_session_serveur = hachage(alea_client + alea_serveur).digest()[:taille_cle_session]
            journal["cle_session_client_hex"] = cle_session_client.hex()
            journal["cle_session_serveur_hex"] = cle_session_serveur.hex()
            self._eax_ctx_ecriture = _vnc_aes_etendre_cle(cle_session_client)
            self._eax_ctx_lecture = _vnc_aes_etendre_cle(cle_session_serveur)
            self._eax_compteur_lecture = 0
            self._eax_compteur_ecriture = 0
            self._eax_tampon_lecture = b""
            self._chiffre_actif = True

            # ClientHash/ServerHash (vérification des clés publiques
            # échangées, anti-MITM) : confirmé empiriquement face à un vrai
            # serveur RealVNC (variante 32 octets, journal technique du
            # 2026-12-09) — ce n'est PAS un algorithme fixe indépendant de la
            # variante (ni toujours SHA-1 comme le fait noVNC pour sa seule
            # variante 16 octets, ni SHA-256 pleine longueur comme tenté
            # avant) : c'est le MÊME algorithme que la dérivation des clés de
            # session (`hachage`, SHA-1 ou SHA-256 selon la taille de l'aléa),
            # mais le résultat est toujours TRONQUÉ à 20 octets sur le fil,
            # quel que soit l'algorithme — pour SHA-1 la troncature est un
            # no-op (digest déjà long de 20 octets), pour SHA-256 on ne garde
            # que les 20 premiers des 32 octets du digest.
            taille_verif = 20
            hash_client = hachage(cle_client_brute + cle_serveur_brute).digest()[:taille_verif]
            journal["hash_client_envoye_hex"] = hash_client.hex()
            self._envoyer(hash_client)

            hash_serveur_recu = _lire_etape("ServerHash (vérification de la clé du serveur)",
                                            taille_verif, brut=False)
            hash_serveur_attendu = hachage(cle_serveur_brute + cle_client_brute).digest()[:taille_verif]
            journal["hash_serveur_recu_hex"] = hash_serveur_recu.hex()
            journal["hash_serveur_attendu_hex"] = hash_serveur_attendu.hex()
            if not hmac.compare_digest(hash_serveur_recu, hash_serveur_attendu):
                raise VncErreur("vérification de la clé du serveur échouée (RSA-AES) — "
                                "possible interception (MITM), connexion abandonnée.")

            sous_type = _lire_etape("sous-type d'authentification", 1, brut=False)[0]
            if sous_type not in (1, 2):
                raise VncErreur(f"sous-type d'authentification RSA-AES inconnu ({sous_type}).")
            if not self.mot_de_passe:
                raise VncErreur("ce serveur demande un mot de passe.")
            # ColaNet ne demande qu'un mot de passe : nom d'utilisateur vide
            # même si le serveur annonce le sous-type 1 (utilisateur + mot de
            # passe).
            mdp_brut = self.mot_de_passe.encode("utf-8")[:255]
            identifiants = bytes([0]) + bytes([len(mdp_brut)]) + mdp_brut
            self._envoyer(identifiants)
        except VncErreur as e:
            chemin = _ecrire_journal(str(e))
            if chemin:
                raise VncErreur(f"{e} (journal technique enregistré : {chemin})")
            raise

    def _boucle(self):
        try:
            self.sock = socket.create_connection((self.host, self.port), timeout=8)
            self.sock.settimeout(8)
            version = self._recv_exact(12)
            if not version.startswith(b"RFB "):
                raise VncErreur("réponse inattendue : ce n'est probablement pas un port VNC.")
            self.sock.sendall(b"RFB 003.008\n")
            n_types = self._recv_exact(1)[0]
            if n_types == 0:
                raison = self.sock.recv(4096)
                raise VncErreur("connexion refusée par le serveur" +
                                (f" : {raison.decode(errors='replace')}" if raison else "."))
            types = self._recv_exact(n_types)
            if 2 in types:
                if not self.mot_de_passe:
                    raise VncErreur("ce serveur demande un mot de passe.")
                self.sock.sendall(bytes([2]))
                defi = self._recv_exact(16)
                self.sock.sendall(_vnc_chiffrer_defi(self.mot_de_passe, defi))
            elif 129 in types:
                if not self.mot_de_passe:
                    raise VncErreur("ce serveur demande un mot de passe.")
                self.sock.sendall(bytes([129]))
                self._negocier_rsa_aes()
            elif 1 in types:
                self.sock.sendall(bytes([1]))
            else:
                raise VncErreur("aucune méthode d'authentification compatible "
                                f"({list(types)}).")
            try:
                resultat = struct.unpack(">I", self._recv_exact(4))[0]
            except VncErreur as e:
                if self._chiffre_actif and "fermée par le serveur" in str(e):
                    raise VncErreur("connexion fermée par le serveur pendant « SecurityResult "
                                    "(après envoi des identifiants) » (RSA-AES).")
                raise
            if resultat != 0:
                raison = ""
                try:
                    taille = struct.unpack(">I", self._recv_exact(4))[0]
                    raison = self._recv_exact(taille).decode(errors="replace")
                except VncErreur:
                    pass
                raise VncErreur("authentification refusée" +
                                (f" : {raison}" if raison else " (mot de passe incorrect ?)"))
            self._envoyer(bytes([1]))  # ClientInit : accès partagé
            w, h = struct.unpack(">HH", self._recv_exact(4))
            self._recv_exact(16)  # format de pixel du serveur : ignoré, on impose le nôtre
            taille_nom = struct.unpack(">I", self._recv_exact(4))[0]
            nom = self._recv_exact(taille_nom).decode(errors="replace")
            self.largeur, self.hauteur = w, h
            with self.verrou:
                self.framebuffer = bytearray(w * h * 4)
            pixfmt = struct.pack(">BBBBHHHBBBxxx", 32, 24, 0, 1, 255, 255, 255, 16, 8, 0)
            self._envoyer(struct.pack(">Bxxx", 0) + pixfmt)
            self._envoyer(struct.pack(">BxH", 2, 2) + struct.pack(">ii", 0, 1))
            if self.on_pret:
                self.on_pret(w, h, nom)
            self._envoyer(struct.pack(">BBHHHH", 3, 0, 0, 0, w, h))
            while not self.arret.is_set():
                self._traiter_message()
        except Exception as e:
            if not self.arret.is_set() and self.on_erreur:
                self.on_erreur(str(e) if isinstance(e, VncErreur) else f"{type(e).__name__}: {e}")
        finally:
            try:
                if self.sock:
                    self.sock.close()
            except OSError:
                pass

    def _traiter_message(self):
        type_msg = self._recv_exact(1)[0]
        if type_msg == 0:
            self._traiter_framebuffer_update()
        elif type_msg == 1:  # SetColourMapEntries — ne devrait pas arriver (true-colour demandé)
            self._recv_exact(5)
            n = struct.unpack(">H", self._recv_exact(2))[0]
            self._recv_exact(n * 6)
        elif type_msg == 2:  # Bell
            pass
        elif type_msg == 3:  # ServerCutText (presse-papiers) — ignoré
            self._recv_exact(3)
            taille = struct.unpack(">I", self._recv_exact(4))[0]
            self._recv_exact(taille)
        else:
            raise VncErreur(f"message serveur inconnu ({type_msg}).")

    def _traiter_framebuffer_update(self):
        self._recv_exact(1)
        n_rects = struct.unpack(">H", self._recv_exact(2))[0]
        w = self.largeur
        for _ in range(n_rects):
            rx, ry, rw, rh, enc = struct.unpack(">HHHHi", self._recv_exact(12))
            if enc == 0:  # Raw
                data = self._recv_exact(rw * rh * 4)
                with self.verrou:
                    for ligne in range(rh):
                        src = ligne * rw * 4
                        dst = ((ry + ligne) * w + rx) * 4
                        self.framebuffer[dst:dst + rw * 4] = data[src:src + rw * 4]
            elif enc == 1:  # CopyRect
                sx, sy = struct.unpack(">HH", self._recv_exact(4))
                with self.verrou:
                    ordre = range(rh) if sy >= ry else range(rh - 1, -1, -1)
                    for ligne in ordre:
                        dst = ((ry + ligne) * w + rx) * 4
                        src = ((sy + ligne) * w + sx) * 4
                        self.framebuffer[dst:dst + rw * 4] = bytes(
                            self.framebuffer[src:src + rw * 4])
            else:
                raise VncErreur(f"encodage non pris en charge ({enc}).")
            if self.on_frame:
                self.on_frame(rx, ry, rw, rh)
        # Redemande la suite en incrémental : ne renvoie que ce qui a changé.
        self._envoyer(struct.pack(">BBHHHH", 3, 1, 0, 0, w, self.hauteur))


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
#  PALETTE & STYLE
# ══════════════════════════════════════════════════════════════════════════════

BG, PANEL, PANEL2, PANEL3 = "#060a12", "#0c1420", "#121e2d", "#1a2838"
BORDER, FG, MUTED, ACCENT = "#24374d", "#eef4fb", "#869ab3", "#2dd4bf"
ACCENT_DIM = "#0e4a43"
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
if _PREFS_POLICE.get("font"):
    FONT = _PREFS_POLICE["font"]
if _PREFS_POLICE.get("mono"):
    MONO = _PREFS_POLICE["mono"]

# Thème clair/sombre choisi dans Réglages > Apparence, appliqué pour la même
# raison et de la même façon que la police ci-dessus : avant toute construction
# de widget, en remplaçant les constantes de palette par défaut.
if _PREFS_POLICE.get("theme") == "clair":
    BG, PANEL, PANEL2, PANEL3 = (THEME_CLAIR["BG"], THEME_CLAIR["PANEL"],
                                 THEME_CLAIR["PANEL2"], THEME_CLAIR["PANEL3"])
    BORDER, FG, MUTED, ACCENT = (THEME_CLAIR["BORDER"], THEME_CLAIR["FG"],
                                 THEME_CLAIR["MUTED"], THEME_CLAIR["ACCENT"])
    ACCENT_DIM = THEME_CLAIR["ACCENT_DIM"]
    RISK_BG = RISK_BG_CLAIR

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
    bande_h = 20 * MM_PDF
    _degrade_vertical(c, 0, hauteur - bande_h, largeur, bande_h, PDF_VERT, PDF_VERT_FONCE)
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
    c.setFillColor(PDF_VERT_VIF)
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
    _pdf_arrondi(c, x, y, w, h, 2.6 * MM_PDF, "#ffffff")
    c.setStrokeColor("#dcefe0")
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
    _degrade_vertical(c, 0, 0, largeur, hauteur, PDF_VERT_CLAIR, PDF_VERT_FONCE)
    c.setFillColor(PDF_VERT_VIF)
    c.rect(0, 0, largeur, 9 * MM_PDF, fill=1, stroke=0)
    try:
        taille = 50 * MM_PDF
        c.drawImage(_logo_pdf_reader(), (largeur - taille) / 2, hauteur - 95 * MM_PDF,
                   width=taille, height=taille, mask="auto", preserveAspectRatio=True)
    except Exception:
        pass
    c.setFillColor("#ffffff")
    c.setFont(f"{PDF_FONT}-Bold", 34)
    c.drawCentredString(largeur / 2, hauteur - 122 * MM_PDF, "ColaNet")
    c.setFont(PDF_FONT, 14.5)
    c.setFillColor(PDF_VERT_VIF)
    c.drawCentredString(largeur / 2, hauteur - 132 * MM_PDF, "Rapport d'audit réseau")
    c.setFont(PDF_FONT, 10.5)
    c.setFillColor("#e2f7e4")
    c.drawCentredString(largeur / 2, hauteur - 144 * MM_PDF, f"Cible analysée : {instantane['cible']}")
    c.drawCentredString(largeur / 2, hauteur - 151 * MM_PDF, f"Analyse du {instantane['horodatage_scan']}")

    # Cartouche résumé en bas de page de garde
    marge = 20 * MM_PDF
    cart_h = 46 * MM_PDF
    cart_y = 24 * MM_PDF
    cart_w = largeur - 2 * marge
    _pdf_arrondi(c, marge, cart_y, cart_w, cart_h, 4 * MM_PDF, "#ffffff")
    c.setFillColor(PDF_VERT_FONCE)
    c.setFont(f"{PDF_FONT}-Bold", 10)
    c.drawString(marge + 6 * MM_PDF, cart_y + cart_h - 9 * MM_PDF, "Résumé de l'analyse")
    specs = [("hôte(s)", instantane["nb_hotes"], PDF_VERT),
            ("port(s) ouvert(s)", instantane["nb_ouverts"], "#16a34a"),
            ("critique(s)", instantane["totaux"].get("CRITIQUE", 0), RISK_COLORS["CRITIQUE"]),
            ("élevé(s)", instantane["totaux"].get("ÉLEVÉ", 0), RISK_COLORS["ÉLEVÉ"]),
            ("moyen(s)", instantane["totaux"].get("MOYEN", 0), RISK_COLORS["MOYEN"])]
    n = len(specs)
    larg_case = cart_w / n
    for i, (libelle, valeur, couleur) in enumerate(specs):
        cx = marge + i * larg_case + larg_case / 2
        c.setFillColor(couleur)
        c.setFont(f"{PDF_FONT}-Bold", 20)
        c.drawCentredString(cx, cart_y + cart_h - 26 * MM_PDF, str(valeur))
        c.setFillColor(PDF_TEXTE_DOUX)
        c.setFont(PDF_FONT, 7.6)
        c.drawCentredString(cx, cart_y + 7 * MM_PDF, libelle)
        if i:
            c.setStrokeColor("#e4f0e4")
            c.line(marge + i * larg_case, cart_y + 6 * MM_PDF,
                  marge + i * larg_case, cart_y + cart_h - 8 * MM_PDF)
    c.showPage()


def _pdf_page_resume(c, largeur, hauteur, instantane, numero_page, horodatage_pied):
    y = _pdf_entete_page(c, largeur, hauteur, "Résumé de l'analyse")
    marge = 12 * MM_PDF
    largeur_dispo = largeur - 2 * marge

    # 5 cartes KPI sur une ligne
    cart_h = 26 * MM_PDF
    ecart = 4 * MM_PDF
    larg_case = (largeur_dispo - 4 * ecart) / 5
    specs = [("Appareils actifs", instantane["nb_hotes"], PDF_VERT),
            ("Ports ouverts", instantane["nb_ouverts"], "#16a34a"),
            ("Critique", instantane["totaux"].get("CRITIQUE", 0), RISK_COLORS["CRITIQUE"]),
            ("Élevé", instantane["totaux"].get("ÉLEVÉ", 0), RISK_COLORS["ÉLEVÉ"]),
            ("Moyen", instantane["totaux"].get("MOYEN", 0), RISK_COLORS["MOYEN"])]
    x = marge
    y -= cart_h
    for libelle, valeur, couleur in specs:
        _pdf_carte_stat(c, x, y, larg_case, cart_h, valeur, libelle, couleur)
        x += larg_case + ecart
    y -= 12 * MM_PDF

    # Barre de répartition des risques (reprend l'esprit de la barre de
    # l'application : une bande colorée proportionnelle à chaque niveau).
    total_risque = sum(instantane["totaux"].get(n, 0) for n in RISK_ORDER) or 1
    c.setFillColor(PDF_TEXTE)
    c.setFont(f"{PDF_FONT}-Bold", 9.5)
    c.drawString(marge, y, "Répartition des constats par niveau de risque")
    y -= 7 * MM_PDF
    barre_h = 7 * MM_PDF
    xx = marge
    for niveau in ("CRITIQUE", "ÉLEVÉ", "MOYEN", "FAIBLE", "INFO"):
        n = instantane["totaux"].get(niveau, 0)
        if not n:
            continue
        w = largeur_dispo * n / total_risque
        c.setFillColor(RISK_COLORS[niveau])
        c.rect(xx, y - barre_h, w, barre_h, fill=1, stroke=0)
        xx += w
    y -= barre_h + 10 * MM_PDF

    # Légende
    c.setFont(PDF_FONT, 8)
    lx = marge
    for niveau in ("CRITIQUE", "ÉLEVÉ", "MOYEN", "FAIBLE", "INFO"):
        n = instantane["totaux"].get(niveau, 0)
        c.setFillColor(RISK_COLORS[niveau])
        c.rect(lx, y - 3 * MM_PDF, 3.2 * MM_PDF, 3.2 * MM_PDF, fill=1, stroke=0)
        c.setFillColor(PDF_TEXTE)
        c.drawString(lx + 4.5 * MM_PDF, y - 2.9 * MM_PDF, f"{niveau} ({n})")
        lx += 34 * MM_PDF
    y -= 14 * MM_PDF

    c.setFillColor(PDF_TEXTE_DOUX)
    c.setFont(PDF_FONT, 8.4)
    texte = (f"{instantane['nb_hotes']} appareil(s) détecté(s) sur {instantane['cible']}, "
            f"pour {instantane['nb_ouverts']} service(s) identifié(s) au total. "
            "Ce rapport est purement informatif : il ne contient aucune instruction "
            "d'exploitation, uniquement des constats et des pistes de correction.")
    for ligne in _pdf_decoupe_texte(c, texte, largeur_dispo, PDF_FONT, 8.4):
        c.drawString(marge, y, ligne)
        y -= 4.6 * MM_PDF

    _pdf_pied_page(c, largeur, numero_page, horodatage_pied)
    c.showPage()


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


def _pdf_page_appareils(c, largeur, hauteur, instantane, numero_page, horodatage_pied):
    marge = 12 * MM_PDF
    largeur_table = largeur - 2 * marge
    colonnes = [("ADRESSE IP", 30), ("APPAREIL", 46), ("ADRESSE MAC", 30),
               ("OUV.", 12), ("FERM.", 12), ("FILTR.", 0)]
    total_mm = sum(w for _, w in colonnes if w)
    reste_mm = max(0, (largeur_table / MM_PDF) - total_mm)

    def entete():
        y = _pdf_entete_page(c, largeur, hauteur, "Appareils détectés sur le réseau")
        c.setFillColor(PDF_VERT_FONCE)
        c.rect(marge, y - 7 * MM_PDF, largeur_table, 7 * MM_PDF, fill=1, stroke=0)
        c.setFillColor("#ffffff")
        c.setFont(f"{PDF_FONT}-Bold", 7.6)
        xx = marge + 2 * MM_PDF
        for nom, w in colonnes:
            c.drawString(xx, y - 5 * MM_PDF, nom)
            xx += (w if w else reste_mm) * MM_PDF
        return y - 7 * MM_PDF

    y = entete()
    hauteur_ligne = 6.6 * MM_PDF
    if not instantane["hotes"]:
        c.setFillColor(PDF_TEXTE_DOUX)
        c.setFont(PDF_FONT, 9)
        c.drawString(marge + 2 * MM_PDF, y - 8 * MM_PDF, "Aucun appareil détecté.")
    for i, h in enumerate(instantane["hotes"]):
        if y < 20 * MM_PDF:
            _pdf_pied_page(c, largeur, numero_page[0], horodatage_pied)
            c.showPage()
            numero_page[0] += 1
            y = entete()
        if i % 2 == 0:
            c.setFillColor(PDF_FOND_BANDE)
            c.rect(marge, y - hauteur_ligne, largeur_table, hauteur_ligne, fill=1, stroke=0)
        x = marge + 2 * MM_PDF
        c.setFont(PDF_FONT, 7.8)
        c.setFillColor(PDF_TEXTE)
        c.drawString(x, y - hauteur_ligne + 2.2 * MM_PDF, h["ip"]); x += colonnes[0][1] * MM_PDF
        c.drawString(x, y - hauteur_ligne + 2.2 * MM_PDF, h["label"][:28]); x += colonnes[1][1] * MM_PDF
        c.drawString(x, y - hauteur_ligne + 2.2 * MM_PDF, h["mac"]); x += colonnes[2][1] * MM_PDF
        c.setFillColor("#16a34a" if h["ouverts"] else PDF_TEXTE_DOUX)
        c.drawString(x, y - hauteur_ligne + 2.2 * MM_PDF, str(h["ouverts"])); x += colonnes[3][1] * MM_PDF
        c.setFillColor(PDF_TEXTE_DOUX)
        c.drawString(x, y - hauteur_ligne + 2.2 * MM_PDF, str(h["fermes"])); x += colonnes[4][1] * MM_PDF
        c.drawString(x, y - hauteur_ligne + 2.2 * MM_PDF, str(h["filtres"]))
        y -= hauteur_ligne
    _pdf_pied_page(c, largeur, numero_page[0], horodatage_pied)
    c.showPage()
    numero_page[0] += 1


def _pdf_page_resultats(c, largeur, hauteur, lignes, titre, numero_page, horodatage_pied,
                        vide_texte):
    marge = 12 * MM_PDF
    largeur_table = largeur - 2 * marge
    colonnes = [("IP", 28), ("PORT", 14), ("SERVICE", 26), ("RISQUE", 20), ("CONSTAT", 0)]
    total_mm = sum(w for _, w in colonnes if w)
    reste_mm = max(0, (largeur_table / MM_PDF) - total_mm)

    def entete(suffixe=""):
        y = _pdf_entete_page(c, largeur, hauteur, titre + suffixe)
        c.setFillColor(PDF_VERT_FONCE)
        c.rect(marge, y - 7 * MM_PDF, largeur_table, 7 * MM_PDF, fill=1, stroke=0)
        c.setFillColor("#ffffff")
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


def construire_rapport_pdf(chemin, instantane):
    """Construit le rapport PDF complet sur disque à partir d'un instantané de
    données déjà figées (voir App._construire_instantane_pdf) : aucune lecture
    de widget Tk ici, pour pouvoir tourner en toute sécurité dans un thread à
    part et ne jamais geler l'interface pendant la génération."""
    c = _pdfcanvas.Canvas(chemin, pagesize=A4)
    largeur, hauteur = A4
    horodatage_pied = time.strftime("%d/%m/%Y %H:%M")
    numero_page = [1]

    _pdf_page_garde(c, largeur, hauteur, instantane)
    numero_page[0] += 1
    _pdf_page_resume(c, largeur, hauteur, instantane, numero_page[0], horodatage_pied)
    numero_page[0] += 1
    _pdf_page_appareils(c, largeur, hauteur, instantane, numero_page, horodatage_pied)
    _pdf_page_resultats(c, largeur, hauteur, instantane["resultats"],
                        "Détail des ports et services détectés", numero_page,
                        horodatage_pied, "Aucun service détecté.")
    _pdf_page_resultats(c, largeur, hauteur, instantane["vulns"],
                        "Vulnérabilités (risque moyen et plus)", numero_page,
                        horodatage_pied, "Aucune vulnérabilité de niveau moyen ou "
                        "supérieur détectée. Beau travail.")
    c.save()


class VncViewer(tk.Toplevel):
    """Fenêtre de visualisation/contrôle VNC : affiche le framebuffer décodé
    par VncClient et lui relaie souris + clavier. Une nouvelle PhotoImage est
    reconstruite à chaque rafraîchissement (simple, mais largement suffisant
    pour un usage d'administration ponctuel, pas du jeu vidéo en direct)."""

    def __init__(self, master, host, port, mot_de_passe):
        super().__init__(master)
        self.title(f"VNC — {host}:{port}")
        self.configure(bg=PANEL)
        self.geometry("900x620")
        self._photo = None
        self._dirty = True
        self._fermeture = False
        self._masque_boutons = 0

        barre = tk.Frame(self, bg=PANEL2)
        barre.pack(fill="x")
        self.statut_var = tk.StringVar(value=f"Connexion à {host}:{port}…")
        tk.Label(barre, textvariable=self.statut_var, bg=PANEL2, fg=MUTED,
                font=(FONT, 9)).pack(side="left", padx=10, pady=6)

        enveloppe = tk.Frame(self, bg="#000000")
        enveloppe.pack(fill="both", expand=True)
        self.canvas = tk.Canvas(enveloppe, bg="#000000", highlightthickness=0, cursor="tcross")
        self.canvas.pack(fill="both", expand=True)
        self.canvas.bind("<Motion>", self._sur_mouvement)
        for bouton in (1, 2, 3):
            self.canvas.bind(f"<ButtonPress-{bouton}>",
                             lambda e, b=bouton: self._sur_bouton(e, b, True))
            self.canvas.bind(f"<ButtonRelease-{bouton}>",
                             lambda e, b=bouton: self._sur_bouton(e, b, False))
        self.canvas.bind("<MouseWheel>",
                         lambda e: self._sur_molette(e, 1 if e.delta > 0 else -1))
        self.canvas.bind("<Button-4>", lambda e: self._sur_molette(e, 1))
        self.canvas.bind("<Button-5>", lambda e: self._sur_molette(e, -1))
        self.bind("<KeyPress>", lambda e: self._sur_touche(e, True))
        self.bind("<KeyRelease>", lambda e: self._sur_touche(e, False))
        self.canvas.focus_set()
        self.protocol("WM_DELETE_WINDOW", self._fermer)

        self.client = VncClient(host, port, mot_de_passe, on_pret=self._sur_pret,
                                on_frame=self._sur_frame, on_erreur=self._sur_erreur)
        self.client.demarrer()
        self.after(100, self._rafraichir)

    def _sur_pret(self, w, h, nom):
        self.after(0, self._appliquer_pret, w, h, nom)

    def _appliquer_pret(self, w, h, nom):
        try:
            self.canvas.configure(width=min(w, 1600), height=min(h, 1000))
            self.statut_var.set(f"Connecté — {nom or '(sans nom)'} ({w}×{h})")
        except tk.TclError:
            pass

    def _sur_frame(self, x, y, w, h):
        self._dirty = True

    def _sur_erreur(self, message):
        self.after(0, self._appliquer_erreur, message)

    def _appliquer_erreur(self, message):
        if self._fermeture:
            return
        self.statut_var.set("Erreur : " + message)
        messagebox.showerror("Connexion VNC", message, parent=self)

    def _rafraichir(self):
        if self._fermeture:
            return
        if self._dirty and self.client.largeur:
            self._dirty = False
            w, h = self.client.largeur, self.client.hauteur
            with self.client.verrou:
                data = bytes(self.client.framebuffer)
            if len(data) == w * h * 4:
                rgb = bytearray(w * h * 3)
                rgb[0::3] = data[2::4]  # R
                rgb[1::3] = data[1::4]  # G
                rgb[2::3] = data[0::4]  # B
                ppm = b"P6\n%d %d\n255\n" % (w, h) + bytes(rgb)
                try:
                    self._photo = tk.PhotoImage(data=ppm, format="PPM")
                    self.canvas.delete("all")
                    self.canvas.create_image(0, 0, anchor="nw", image=self._photo)
                except tk.TclError:
                    pass
        self.after(150, self._rafraichir)

    def _sur_mouvement(self, event):
        self.client.envoyer_pointeur(event.x, event.y, self._masque_boutons)

    def _sur_bouton(self, event, bouton, appui):
        masque = 1 << (bouton - 1)
        self._masque_boutons = (self._masque_boutons | masque) if appui \
            else (self._masque_boutons & ~masque)
        self.client.envoyer_pointeur(event.x, event.y, self._masque_boutons)

    def _sur_molette(self, event, direction):
        bit_molette = 0x08 if direction > 0 else 0x10
        self.client.envoyer_pointeur(event.x, event.y, self._masque_boutons | bit_molette)
        self.client.envoyer_pointeur(event.x, event.y, self._masque_boutons)

    def _sur_touche(self, event, appui):
        keysym = _keysym_vnc_depuis_event(event)
        if keysym is not None:
            self.client.envoyer_touche(keysym, appui)
        return "break"

    def _fermer(self):
        self._fermeture = True
        self.client.arreter()
        self.destroy()


class App(tk.Tk):
    def __init__(self):
        charge_cache_oui()
        super().__init__()
        self.title(f"ColaNet · inventaire réseau · v{VERSION}")
        self.geometry("1440x900")
        self.minsize(1160, 740)
        self.configure(bg=BG)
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
        self.auto_scan_actif = False
        self.auto_scan_id = None
        self.auto_scan_prochain = 0.0

        self.capture_actif = False
        self.capture_sock = None
        self.capture_avec_ethernet = True
        self.capture_stop = threading.Event()
        self.capture_q = queue.Queue()
        self.capture_paquets = {}
        self.capture_no = 0
        self.capture_t0 = 0.0
        self.capture_tronques = 0

        self._style()
        self._build()
        self.protocol("WM_DELETE_WINDOW", self._close)
        self.after(80, self._poll)
        self.after(150, self._capture_poll)
        threading.Thread(target=self._resout_ip_pub, daemon=True).start()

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

    # ── style ─────────────────────────────────────────────────────────────────
    def _style(self):
        st = ttk.Style(self)
        st.theme_use("clam")
        st.configure(".", background=BG, foreground=FG, fieldbackground=PANEL2,
                     font=(FONT, 10), bordercolor=BORDER, lightcolor=BORDER,
                     darkcolor=BORDER, troughcolor=PANEL)
        st.configure("TFrame", background=BG)
        st.configure("TLabel", background=BG, foreground=FG)
        st.configure("Muted.TLabel", foreground=MUTED, font=(FONT, 9))
        st.configure("TEntry", fieldbackground=PANEL2, foreground=FG, insertcolor=ACCENT,
                     padding=7, borderwidth=0)
        st.configure("TCombobox", fieldbackground=PANEL2, background=PANEL2, foreground=FG,
                     arrowcolor=FG, padding=6, borderwidth=0)
        st.map("TCombobox", fieldbackground=[("readonly", PANEL2)],
               foreground=[("readonly", FG)])
        st.configure("TSpinbox", fieldbackground=PANEL2, foreground=FG, arrowcolor=FG,
                     padding=6, borderwidth=0)
        st.configure("TCheckbutton", background=BG, foreground=FG, font=(FONT, 9))
        st.map("TCheckbutton", background=[("active", BG)])
        st.configure("TButton", background=PANEL3, foreground=FG, padding=(12, 7),
                     borderwidth=0, focusthickness=0, font=(FONT, 9))
        st.map("TButton", background=[("active", BORDER), ("disabled", PANEL)],
               foreground=[("disabled", MUTED)])
        st.configure("Accent.TButton", background=ACCENT, foreground="#04202e",
                     font=(FONT, 10, "bold"), padding=(20, 10))
        st.map("Accent.TButton", background=[("active", "#67e8f9"), ("disabled", PANEL2)],
               foreground=[("disabled", MUTED)])
        st.configure("Ghost.TButton", background=PANEL2, foreground=MUTED)
        st.map("Ghost.TButton", background=[("active", PANEL3)], foreground=[("active", FG)])
        st.configure("Danger.TButton", background="#7f1d3a", foreground="#fecdd3")
        st.map("Danger.TButton", background=[("active", "#be123c"), ("disabled", PANEL)],
               foreground=[("disabled", MUTED)])
        st.configure("Nav.TButton", background=PANEL, foreground=MUTED,
                     font=(FONT, 10), padding=(18, 11), anchor="w", borderwidth=0)
        st.map("Nav.TButton", background=[("active", PANEL2)], foreground=[("active", FG)])
        st.configure("NavOn.TButton", background=ACCENT_DIM, foreground=FG,
                     font=(FONT, 10, "bold"), padding=(18, 11), anchor="w", borderwidth=0)
        st.map("NavOn.TButton", background=[("active", ACCENT_DIM)])
        st.configure("NavFlash.TButton", background=ACCENT, foreground="#06252b",
                     font=(FONT, 10, "bold"), padding=(18, 11), anchor="w", borderwidth=0)
        st.map("NavFlash.TButton", background=[("active", ACCENT)])
        st.configure("Horizontal.TProgressbar", background=ACCENT, troughcolor=PANEL2,
                     borderwidth=0, thickness=4)
        st.configure("Treeview", background=PANEL, fieldbackground=PANEL, foreground=FG,
                     rowheight=30, borderwidth=0, font=(FONT, 10))
        st.configure("Treeview.Heading", background=PANEL2, foreground=MUTED,
                     relief="flat", font=(FONT, 8, "bold"), padding=(10, 9))
        st.map("Treeview.Heading", background=[("active", PANEL3)])
        st.configure("TNotebook", background=PANEL, borderwidth=0, tabmargins=(8, 6, 8, 0))
        st.configure("TNotebook.Tab", background=PANEL, foreground=MUTED,
                     padding=(14, 8), borderwidth=0, font=(FONT, 9, "bold"))
        st.map("TNotebook.Tab", background=[("selected", PANEL2)],
               foreground=[("selected", ACCENT)])

        def fixed(opt):
            return [e for e in st.map("Treeview", query_opt=opt)
                    if e[:2] != ("!disabled", "!selected")]

        st.map("Treeview", foreground=fixed("foreground"), background=fixed("background"))
        st.map("Treeview", background=[("selected", PANEL3)])
        st.configure("Vertical.TScrollbar", background=PANEL3, troughcolor=PANEL,
                     arrowcolor=MUTED, borderwidth=0, arrowsize=13)
        self.option_add("*TCombobox*Listbox.background", PANEL2)
        self.option_add("*TCombobox*Listbox.foreground", FG)
        self.option_add("*TCombobox*Listbox.selectBackground", PANEL3)

    # ── construction ──────────────────────────────────────────────────────────
    def _build(self):
        top = tk.Frame(self, bg=PANEL2, height=68)
        top.pack(fill="x")
        top.pack_propagate(False)
        tk.Frame(top, bg=ACCENT, width=4).pack(side="left", fill="y")
        if self._logo_entete is not None:
            tk.Label(top, image=self._logo_entete, bg=PANEL2).pack(
                side="left", padx=(16, 10), pady=10)
        titre = tk.Frame(top, bg=PANEL2)
        titre.pack(side="left", pady=(10, 0))
        tk.Label(titre, text="ColaNet", bg=PANEL2, fg=FG,
                 font=(FONT, 17, "bold")).pack(anchor="w")
        tk.Label(titre, text="inventaire · ports · MAC · CVE · façade", bg=PANEL2, fg=MUTED,
                 font=(FONT, 9)).pack(anchor="w")
        self.status = tk.StringVar(value="Prêt.")
        tk.Label(top, textvariable=self.status, bg=PANEL2, fg=MUTED,
                 font=(FONT, 9), anchor="e").pack(side="right", padx=(0, 18))
        self.spinner_txt = tk.StringVar(value="")
        tk.Label(top, textvariable=self.spinner_txt, bg=PANEL2, fg=ACCENT,
                 font=(FONT, 10), anchor="e", width=2).pack(side="right", padx=(0, 2))
        self._spinner_compte = 0
        self._spinner_id = None
        self._spinner_frames = ["⠋", "⠙", "⠹", "⠸", "⠼", "⠴", "⠦", "⠧", "⠇", "⠏"]

        self.bandeau_pub = tk.Frame(self, bg=PANEL2)
        self.bandeau_pub.pack(fill="x")
        self.pub_txt = tk.StringVar(value="IP publique : résolution…")
        tk.Label(self.bandeau_pub, textvariable=self.pub_txt, bg=PANEL2, fg=MUTED,
                 font=(MONO, 9), anchor="w").pack(side="left", padx=16, pady=5)
        self.btn_facade = ttk.Button(self.bandeau_pub, text="Contrôler la façade",
                                     style="Ghost.TButton", command=self._facade_scan,
                                     state="disabled")
        self.btn_facade.pack(side="right", padx=14, pady=4)

        self.bandeau_alerte = tk.Frame(self, bg=RISK_COLORS["ÉLEVÉ"])
        self.alerte_txt = tk.StringVar(value="")
        tk.Label(self.bandeau_alerte, textvariable=self.alerte_txt, bg=RISK_COLORS["ÉLEVÉ"],
                 fg="#2b1405", font=(FONT, 9, "bold"), anchor="w", justify="left",
                 wraplength=1000).pack(side="left", padx=16, pady=7, fill="x", expand=True)
        ttk.Button(self.bandeau_alerte, text="OK", style="Ghost.TButton",
                  command=self._masquer_alerte).pack(side="right", padx=14, pady=4)
        # Pas de .pack() ici : la bannière reste cachée tant qu'il n'y a rien à signaler
        # (voir _bannière_alerte / _masquer_alerte).

        corps = tk.Frame(self, bg=BG)
        corps.pack(fill="both", expand=True)

        rail = tk.Frame(corps, bg=PANEL, width=204)
        rail.pack(side="left", fill="y")
        rail.pack_propagate(False)
        self.nav_btns = {}
        icones_nav = {
            "analyse": "🔎", "appareils": "💻", "vulns": "⚠️", "fiche": "📋",
            "facade": "🌐", "plan": "🗺️", "monde": "🌍", "wifi": "📶",
            "terminal": "⌨️", "reseau": "🏠", "json": "🗂️", "csv": "🗂️", "capture": "🦈",
            "reglages": "🎨", "historique": "📈", "vnc": "🖥️", "realvnc": "📺",
        }
        for groupe, items in (
            ("EXPLORER", (("analyse", "Analyse"), ("appareils", "Appareils"),
                          ("vulns", "Vulnérabilités"), ("fiche", "Fiche"), ("facade", "Façade"),
                          ("plan", "Carte réseau"), ("monde", "Carte du monde"),
                          ("wifi", "Wi-Fi à proximité"), ("historique", "Historique"))),
            ("OUTILS", (("terminal", "Terminal"), ("capture", "Capture"), ("vnc", "VNC"),
                        ("realvnc", "RealVNC Viewer"))),
            ("ACTIONS", (("reseau", "Mon réseau"),)),
            ("EXPORTER", (("json", "JSON"), ("csv", "CSV"))),
            ("RÉGLAGES", (("reglages", "Apparence"),)),
        ):
            tk.Label(rail, text=groupe, bg=PANEL, fg=MUTED,
                     font=(FONT, 8, "bold")).pack(anchor="w", padx=18, pady=(16, 5))
            for cle, libelle in items:
                texte = f"{icones_nav.get(cle, '•')}  {libelle}"
                if cle in ("analyse", "appareils", "vulns", "fiche", "facade", "plan", "monde",
                          "wifi", "terminal", "capture", "reglages", "historique", "vnc",
                          "realvnc"):
                    b = ttk.Button(rail, text=texte, style="Nav.TButton",
                                   command=lambda k=cle: self._nav(k))
                    self.nav_btns[cle] = b
                elif cle == "reseau":
                    b = ttk.Button(rail, text=texte, style="Nav.TButton",
                                   command=self._fill_local)
                else:
                    b = ttk.Button(rail, text=texte, style="Nav.TButton",
                                   command=lambda k=cle: self.export(k))
                b.pack(fill="x", padx=10, pady=1)
                b.configure(cursor="hand2")

        self.centre = tk.Frame(corps, bg=BG)
        self.centre.pack(side="left", fill="both", expand=True)

        self._build_config()
        self._build_stats()

        self.pages = tk.Frame(self.centre, bg=BG)
        self.pages.pack(fill="both", expand=True, padx=14, pady=(4, 8))
        self.page_analyse = tk.Frame(self.pages, bg=BG)
        self.page_appareils = tk.Frame(self.pages, bg=BG)
        self.page_vulns = tk.Frame(self.pages, bg=BG)
        self.page_fiche = tk.Frame(self.pages, bg=BG)
        self.page_facade = tk.Frame(self.pages, bg=BG)
        self.page_plan = tk.Frame(self.pages, bg=BG)
        self.page_monde = tk.Frame(self.pages, bg=BG)
        self.page_wifi = tk.Frame(self.pages, bg=BG)
        self.page_terminal = tk.Frame(self.pages, bg=BG)
        self.page_capture = tk.Frame(self.pages, bg=BG)
        self.page_reglages = tk.Frame(self.pages, bg=BG)
        self.page_historique = tk.Frame(self.pages, bg=BG)
        self.page_vnc = tk.Frame(self.pages, bg=BG)
        self.page_realvnc = tk.Frame(self.pages, bg=BG)
        self._build_analyse()
        self._build_appareils()
        self._build_vulns()
        self._build_fiche()
        self._build_facade()
        self._build_plan()
        self._build_monde()
        self._build_wifi()
        self._build_terminal()
        self._build_capture()
        self._build_reglages()
        self._build_historique()
        self._build_vnc()
        self._build_realvnc()
        self._nav("analyse")

        self.progress = ttk.Progressbar(self.centre, mode="determinate", maximum=100)
        self.progress.pack(fill="x", padx=14)
        tk.Label(self.centre, bg=BG, fg=MUTED, font=(FONT, 8),
                 text="TCP connect · découverte L2 (ARP) · noms mDNS/NetBIOS · examen MAC et OUI "
                      "(local + API) · façade publique · RDAP/DNS/TLS · signatures CVE "
                      "(information, sans détails d'exploitation) · résultats 100% locaux."
                 ).pack(anchor="w", padx=14, pady=(5, 7))

    def _carte(self, parent):
        return tk.Frame(parent, bg=PANEL, highlightbackground=BORDER, highlightthickness=1)

    def _build_config(self):
        cfg = self._carte(self.centre)
        cfg.pack(fill="x", padx=14, pady=(14, 6))

        ligne = tk.Frame(cfg, bg=PANEL)
        ligne.pack(fill="x", padx=14, pady=(12, 0))
        tk.Label(ligne, text="CIBLE", bg=PANEL, fg=MUTED,
                 font=(FONT, 8, "bold")).grid(row=0, column=0, sticky="w")
        _nets = local_networks()
        self.target = tk.StringVar(value=str(_nets[0]) if _nets else "")
        ttk.Entry(ligne, textvariable=self.target, font=(MONO, 10)).grid(
            row=1, column=0, sticky="ew", pady=(3, 0))
        ligne.columnconfigure(0, weight=1)
        ttk.Button(ligne, text="📡", style="Ghost.TButton", width=3,
                   command=self._fill_local).grid(row=1, column=1, padx=(6, 0), pady=(3, 0))

        reg = tk.Frame(cfg, bg=PANEL)
        reg.pack(fill="x", padx=14, pady=(9, 0))
        blocs = tk.Frame(reg, bg=PANEL)
        blocs.pack(side="left")
        for lib in ("PORTS", "DÉLAI", "THREADS"):
            colonne = tk.Frame(blocs, bg=PANEL)
            colonne.pack(side="left", padx=(0, 10))
            tk.Label(colonne, text=lib, bg=PANEL, fg=MUTED,
                     font=(FONT, 8, "bold")).pack(anchor="w")
            if lib == "PORTS":
                self.preset = tk.StringVar(value=list(PRESETS)[0])
                cb = ttk.Combobox(colonne, textvariable=self.preset, values=list(PRESETS),
                                  state="readonly", width=26)
                cb.pack(anchor="w", pady=(3, 0))
                cb.bind("<<ComboboxSelected>>", self._preset_changed)
            else:
                var = "timeout" if lib == "DÉLAI" else "workers"
                setattr(self, var, tk.StringVar(value="0.6" if var == "timeout" else "150"))
                ttk.Spinbox(colonne, from_=0.1 if var == "timeout" else 10,
                            to=5.0 if var == "timeout" else 500,
                            increment=0.1 if var == "timeout" else 10,
                            textvariable=getattr(self, var), width=5).pack(anchor="w", pady=(3, 0))

        self.custom_ports = tk.StringVar(value="22,80,443,8000-8100")
        self.custom_entry = ttk.Entry(cfg, textvariable=self.custom_ports, font=(MONO, 10))
        self.custom_entry.pack(fill="x", padx=14, pady=(8, 0))

        bas = tk.Frame(cfg, bg=PANEL)
        bas.pack(fill="x", padx=14, pady=(10, 12))
        cases = tk.Frame(bas, bg=PANEL)
        cases.pack(side="left")
        self.discover = tk.BooleanVar(value=True)
        self.enrich = tk.BooleanVar(value=True)
        self.auth = tk.BooleanVar(value=False)
        ttk.Checkbutton(cases, text="Découvrir les hôtes", variable=self.discover).pack(side="left")
        ttk.Checkbutton(cases, text="Identité (noms/MAC/OUI)",
                        variable=self.enrich).pack(side="left", padx=(12, 0))
        ttk.Checkbutton(cases, text="Autorisation confirmée",
                        variable=self.auth).pack(side="left", padx=(12, 0))
        self.btn_stop = ttk.Button(bas, text="Arrêter", style="Danger.TButton",
                                   command=self.stop, state="disabled")
        self.btn_stop.pack(side="right")
        self.btn_scan = ttk.Button(bas, text="Lancer l'analyse", style="Accent.TButton",
                                   command=self.start)
        self.btn_scan.pack(side="right", padx=(0, 8))
        self.btn_pdf = ttk.Button(bas, text="📄 Exporter en PDF", style="Ghost.TButton",
                                 command=self._exporter_pdf)
        self.btn_pdf.pack(side="right", padx=(0, 8))

        auto = tk.Frame(cfg, bg=PANEL)
        auto.pack(fill="x", padx=14, pady=(0, 12))
        self.auto_scan_var = tk.BooleanVar(value=False)
        ttk.Checkbutton(auto, text="Scan automatique toutes les", variable=self.auto_scan_var,
                       command=self._auto_scan_bascule).pack(side="left")
        self.auto_scan_heures = tk.StringVar(value="6")
        ttk.Spinbox(auto, from_=1, to=72, increment=1, textvariable=self.auto_scan_heures,
                   width=4, command=self._auto_scan_reprogrammer).pack(side="left", padx=(6, 4))
        tk.Label(auto, text="heure(s) (l'appli doit rester ouverte)", bg=PANEL, fg=MUTED,
                font=(FONT, 9)).pack(side="left")
        self.auto_scan_statut = tk.StringVar(value="")
        tk.Label(auto, textvariable=self.auto_scan_statut, bg=PANEL, fg=MUTED,
                font=(FONT, 9)).pack(side="left", padx=(12, 0))

    def _build_stats(self):
        bande = tk.Frame(self.centre, bg=BG)
        bande.pack(fill="x", padx=14, pady=(0, 4))
        self.stats = {}
        self.stats_lbl = {}
        specs = [("hotes", "appareils", "📡", ACCENT),
                 ("ouverts", "ports ouverts", "🔓", STATE_COLORS[ST_OPEN]),
                 ("CRITIQUE", "critique", "🟥", RISK_COLORS["CRITIQUE"]),
                 ("ÉLEVÉ", "élevé", "🟧", RISK_COLORS["ÉLEVÉ"]),
                 ("MOYEN", "moyen", "🟨", RISK_COLORS["MOYEN"]),
                 ("sante", "santé réseau", "💚", STATE_COLORS[ST_OPEN])]
        for i, (cle, lib, icone, coul) in enumerate(specs):
            bande.columnconfigure(i, weight=1, uniform="s")
            c = self._carte(bande)
            c.grid(row=0, column=i, sticky="ew", padx=(0 if i == 0 else 5, 0))
            inner = tk.Frame(c, bg=PANEL)
            inner.pack(fill="both", expand=True)
            tk.Frame(inner, bg=coul, width=3).pack(side="left", fill="y")
            contenu = tk.Frame(inner, bg=PANEL)
            contenu.pack(side="left", fill="both", expand=True, padx=(9, 11))
            entete = tk.Frame(contenu, bg=PANEL)
            entete.pack(anchor="w", pady=(8, 0))
            tk.Label(entete, text=icone, bg=PANEL, font=(FONT, 10)).pack(side="left")
            v = tk.StringVar(value="—" if cle == "sante" else "0")
            lbl = tk.Label(contenu, textvariable=v, bg=PANEL, fg=coul,
                          font=(FONT, 20, "bold"))
            lbl.pack(anchor="w")
            tk.Label(contenu, text=lib, bg=PANEL, fg=MUTED,
                     font=(FONT, 8)).pack(anchor="w", pady=(0, 8))
            self.stats[cle] = v
            self.stats_lbl[cle] = lbl
        self.repartition = tk.Canvas(bande, height=4, bg=BG, highlightthickness=0)
        self.repartition.grid(row=1, column=0, columnspan=6, sticky="ew", pady=(4, 0))

    def _build_analyse(self):
        barre = tk.Frame(self.page_analyse, bg=BG)
        barre.pack(fill="x", pady=(0, 6))
        tk.Label(barre, text="Filtre", bg=BG, fg=MUTED, font=(FONT, 9)).pack(side="left")
        self.filter_var = tk.StringVar()
        ttk.Entry(barre, textvariable=self.filter_var, width=30).pack(side="left", padx=7)
        self.filter_var.trace_add("write", lambda *_: self._apply_filter())
        tk.Label(barre, text="IP · MAC · nom · entreprise · service · CVE · constat",
                 bg=BG, fg=MUTED, font=(FONT, 8)).pack(side="left")

        pw = tk.PanedWindow(self.page_analyse, orient="horizontal", bg=BG, bd=0, sashwidth=7)
        pw.pack(fill="both", expand=True)

        gauche = tk.Frame(pw, bg=PANEL, highlightbackground=BORDER, highlightthickness=1)
        cols = ("ip", "port", "service", "risk", "detail")
        self.tree = ttk.Treeview(gauche, columns=cols, show="headings", selectmode="browse")
        entetes = {"ip": ("ADRESSE", 130), "port": ("PORT", 52), "service": ("SERVICE", 105),
                   "risk": ("RISQUE", 78), "detail": ("CONSTAT", 330)}
        for c in cols:
            self.tree.heading(c, text=entetes[c][0], command=lambda k=c: self._sort(k))
            self.tree.column(c, width=entetes[c][1], anchor="w", stretch=(c == "detail"))
        for r, coul in RISK_COLORS.items():
            self.tree.tag_configure(r, foreground=coul, background=RISK_BG[r])
        sb = ttk.Scrollbar(gauche, orient="vertical", command=self.tree.yview)
        self.tree.configure(yscrollcommand=sb.set)
        self.tree.pack(side="left", fill="both", expand=True)
        sb.pack(side="right", fill="y")
        self.tree.bind("<<TreeviewSelect>>", self._show_detail)
        self.tree.bind("<Button-3>", self._menu_contextuel)
        pw.add(gauche, minsize=520, stretch="always")

        droite = tk.Frame(pw, bg=PANEL, highlightbackground=BORDER, highlightthickness=1)
        self.detail_nb = ttk.Notebook(droite)
        self.detail_nb.pack(fill="both", expand=True)
        self.d_const = self._zone_texte("Constats")
        self.d_cve = self._zone_texte("CVE")
        self.d_mac = self._zone_texte("MAC")
        self.d_raw = self._zone_texte("Brut", mono=True)
        self.d_adv = self._zone_texte("Conseils")
        self.d_ident = self._zone_texte("Identité")
        pw.add(droite, minsize=345)
        self._placeholder()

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
        w.tag_configure("h2", font=(FONT, 8, "bold"), foreground=ACCENT, spacing1=13, spacing3=3)
        w.tag_configure("muted", foreground=MUTED, font=(FONT, 9))
        w.tag_configure("mono", font=(MONO, 9), foreground=FG)
        w.tag_configure("bad", foreground=RISK_COLORS["ÉLEVÉ"])
        w.tag_configure("bon", foreground=STATE_COLORS[ST_OPEN])
        w.tag_configure("lien", foreground=ACCENT, underline=True)
        w.tag_bind("lien", "<Enter>", lambda e, w=w: w.configure(cursor="hand2"))
        w.tag_bind("lien", "<Leave>", lambda e, w=w: w.configure(cursor=""))
        for r, coul in RISK_COLORS.items():
            w.tag_configure("r_" + r, foreground=coul, font=(FONT, 10, "bold"))
        for conf, coul in CONF_COLORS.items():
            w.tag_configure("c_" + conf, foreground=coul, font=(FONT, 8, "bold"))
        return w

    def _build_appareils(self):
        pw = tk.PanedWindow(self.page_appareils, orient="horizontal", bg=BG, bd=0, sashwidth=7)
        pw.pack(fill="both", expand=True)

        gauche = tk.Frame(pw, bg=PANEL, highlightbackground=BORDER, highlightthickness=1)
        barre_confiance = tk.Frame(gauche, bg=PANEL)
        barre_confiance.pack(fill="x", padx=8, pady=(8, 0))
        ttk.Button(barre_confiance, text="Marquer comme connu", style="Ghost.TButton",
                  command=self._basculer_confiance).pack(side="left")
        cols = ("ip", "label", "mac", "ouverts", "fermes", "filtres", "confiance")
        self.host_tree = ttk.Treeview(gauche, columns=cols, show="headings", selectmode="browse")
        entetes = {"ip": ("ADRESSE", 108), "label": ("NOM / TYPE", 118), "mac": ("MAC", 122),
                   "ouverts": ("OUV.", 42), "fermes": ("FERM.", 48), "filtres": ("FILTR.", 48),
                   "confiance": ("CONFIANCE", 86)}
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
        self.host_tree.pack(side="left", fill="both", expand=True)
        sb.pack(side="right", fill="y")
        self.host_tree.bind("<<TreeviewSelect>>", lambda e: self._refresh_ports(force=True))
        pw.add(gauche, minsize=450, width=460)

        droite = tk.Frame(pw, bg=PANEL, highlightbackground=BORDER, highlightthickness=1)
        haut = tk.Frame(droite, bg=PANEL)
        haut.pack(fill="x", padx=13, pady=(11, 0))
        self.ports_title = tk.StringVar(value="Aucun appareil sélectionné")
        tk.Label(haut, textvariable=self.ports_title, bg=PANEL, fg=FG,
                 font=(FONT, 11, "bold"), anchor="w", justify="left").pack(fill="x")

        legende = tk.Frame(droite, bg=PANEL)
        legende.pack(fill="x", padx=13, pady=(5, 8))
        for code, txt in ((ST_OPEN, "ouvert"), (ST_CLOSED, "fermé"), (ST_FILTERED, "filtré")):
            tk.Label(legende, text="●", bg=PANEL, fg=STATE_COLORS[code],
                     font=(FONT, 10)).pack(side="left")
            tk.Label(legende, text=txt + "   ", bg=PANEL, fg=MUTED,
                     font=(FONT, 8)).pack(side="left")

        ctl = tk.Frame(droite, bg=PANEL)
        ctl.pack(fill="x", padx=13, pady=(0, 6))
        tk.Label(ctl, text="Afficher", bg=PANEL, fg=MUTED, font=(FONT, 9)).pack(side="left")
        self.port_filter = tk.StringVar(value="Tous")
        cb = ttk.Combobox(ctl, textvariable=self.port_filter, state="readonly", width=12,
                          values=["Tous", "Ouverts", "Fermés", "Filtrés", "Non fermés"])
        cb.pack(side="left", padx=7)
        cb.bind("<<ComboboxSelected>>", lambda e: self._refresh_ports(force=True))
        self.per_port = tk.BooleanVar(value=False)
        ttk.Checkbutton(ctl, text="port par port", variable=self.per_port,
                        command=lambda: self._refresh_ports(force=True)).pack(side="left", padx=(6, 0))

        enveloppe = tk.Frame(droite, bg=PANEL)
        enveloppe.pack(fill="both", expand=True, padx=13, pady=(0, 11))
        pcols = ("ports", "state", "count", "service", "risk")
        self.port_tree = ttk.Treeview(enveloppe, columns=pcols, show="headings", selectmode="browse")
        ph = {"ports": ("PORT(S)", 115), "state": ("ÉTAT", 78), "count": ("NB", 46),
              "service": ("SERVICE", 120), "risk": ("RISQUE", 85)}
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
        ttk.Button(droite, text="Voir l'analyse du port sélectionné",
                   command=self._port_double_click).pack(fill="x", padx=13, pady=(0, 11))
        pw.add(droite, minsize=430, stretch="always")

    def _build_fiche(self):
        enveloppe = tk.Frame(self.page_fiche, bg=PANEL, highlightbackground=BORDER,
                             highlightthickness=1)
        enveloppe.pack(fill="both", expand=True)
        self.fiche = tk.Text(enveloppe, bg=PANEL, fg=FG, bd=0, highlightthickness=0,
                             padx=18, pady=14, wrap="word", font=(FONT, 10), state="normal")
        sb = ttk.Scrollbar(enveloppe, orient="vertical", command=self.fiche.yview)
        self.fiche.configure(yscrollcommand=sb.set)
        self.fiche.pack(side="left", fill="both", expand=True)
        sb.pack(side="right", fill="y")
        for tag, kw in (("h1", dict(font=(FONT, 15, "bold"), foreground=FG, spacing3=8)),
                        ("h2", dict(font=(FONT, 11, "bold"), foreground=ACCENT, spacing1=14)),
                        ("muted", dict(foreground=MUTED, font=(FONT, 9))),
                        ("mono", dict(font=(MONO, 10), foreground=FG)),
                        ("bad", dict(foreground=RISK_COLORS["ÉLEVÉ"]))):
            self.fiche.tag_configure(tag, **kw)
        for conf, coul in CONF_COLORS.items():
            self.fiche.tag_configure("c_" + conf, foreground=coul, font=(FONT, 8, "bold"))
        self._write(self.fiche, [("Fiche des appareils\n", "h1"),
                                 ("Chaque appareil découvert s'affichera ici.", "muted")])

    def _build_facade(self):
        enveloppe = tk.Frame(self.page_facade, bg=PANEL, highlightbackground=BORDER,
                             highlightthickness=1)
        enveloppe.pack(fill="both", expand=True)
        self.facade_txt = tk.Text(enveloppe, bg=PANEL, fg=FG, bd=0, highlightthickness=0,
                                  padx=18, pady=14, wrap="word", font=(FONT, 10), state="normal")
        sb = ttk.Scrollbar(enveloppe, orient="vertical", command=self.facade_txt.yview)
        self.facade_txt.configure(yscrollcommand=sb.set)
        self.facade_txt.pack(side="left", fill="both", expand=True)
        sb.pack(side="right", fill="y")
        for tag, kw in (("h1", dict(font=(FONT, 15, "bold"), foreground=FG, spacing3=8)),
                        ("h2", dict(font=(FONT, 11, "bold"), foreground=ACCENT, spacing1=14)),
                        ("muted", dict(foreground=MUTED, font=(FONT, 9))),
                        ("mono", dict(font=(MONO, 10), foreground=FG))):
            self.facade_txt.tag_configure(tag, **kw)
        for r, coul in RISK_COLORS.items():
            self.facade_txt.tag_configure("r_" + r, foreground=coul, font=(FONT, 10, "bold"))
        self._write(self.facade_txt, [
            ("Contrôle de façade\n", "h1"),
            ("L'IP publique est résolue au démarrage. Le contrôle teste ensuite, depuis ton "
             "poste, si les ports sensibles de la box répondent : vue externe approximative, "
             "pas une preuve.\n\n", "muted"),
            ("Appuyer sur « Contrôler la façade » dans le bandeau haut.\n", "muted")])

    def _build_plan(self):
        haut = tk.Frame(self.page_plan, bg=BG)
        haut.pack(fill="x", pady=(0, 8))
        tk.Label(haut, text="Position des adresses IP découvertes sur le(s) sous-réseau(x) "
                 "ciblé(s)", bg=BG, fg=MUTED, font=(FONT, 9)).pack(side="left")
        ttk.Button(haut, text="Rafraîchir", style="Ghost.TButton",
                   command=self._render_plan).pack(side="right")
        ttk.Button(haut, text="Exporter en image (SVG)", style="Ghost.TButton",
                   command=self._plan_exporter).pack(side="right", padx=(0, 8))

        enveloppe = tk.Frame(self.page_plan, bg=PANEL, highlightbackground=BORDER,
                             highlightthickness=1)
        enveloppe.pack(fill="both", expand=True)
        self.plan_canvas = tk.Canvas(enveloppe, bg=PANEL, highlightthickness=0)
        self.plan_canvas.pack(fill="both", expand=True, padx=4, pady=4)
        self.plan_canvas.bind("<Configure>", lambda e: self._render_plan())

    def _render_plan(self):
        cv = self.plan_canvas
        cv.delete("all")
        largeur = cv.winfo_width() or 900
        hauteur = cv.winfo_height() or 500

        if not self.vivants:
            cv.create_text(largeur / 2, hauteur / 2,
                           text="Aucun appareil découvert. Lance une analyse pour voir leur "
                                "position sur le réseau.",
                           fill=MUTED, font=(FONT, 10), width=largeur - 80, justify="center")
            return

        # Regroupe les hôtes par sous-réseau /24 pour les positionner sur une
        # ligne par réseau, à l'abscisse correspondant à leur dernier octet.
        groupes = {}
        for ip in self.vivants:
            try:
                base = ".".join(ip.split(".")[:3])
                dernier = int(ip.split(".")[-1])
            except (ValueError, IndexError):
                base, dernier = ip, 0
            groupes.setdefault(base, []).append((dernier, ip))

        marge_g, marge_d, marge_h = 70, 40, 46
        hauteur_ligne = 108
        y = marge_h

        for base in sorted(groupes):
            hotes = sorted(groupes[base])
            cv.create_text(marge_g, y, text=f"{base}.0/24", anchor="w",
                           fill=FG, font=(FONT, 10, "bold"))
            y += 22
            axe_y = y + 18
            x0, x1 = marge_g, largeur - marge_d
            cv.create_line(x0, axe_y, x1, axe_y, fill=BORDER, width=2)
            for grad in (0, 64, 128, 192, 255):
                gx = x0 + (x1 - x0) * grad / 255
                cv.create_line(gx, axe_y - 4, gx, axe_y + 4, fill=BORDER)
                cv.create_text(gx, axe_y + 14, text=f".{grad}", fill=MUTED, font=(FONT, 7))

            derniers_x = []
            for i, (dernier, ip) in enumerate(hotes):
                info = self.hosts_info.get(ip)
                gx = x0 + (x1 - x0) * dernier / 255
                est_infra = bool(info and info.vendor in INFRA_VENDORS) or dernier in (1, 254)
                ouverts = sum(1 for r in self.results if r.ip == ip)
                niveau = max((r.risk for r in self.results if r.ip == ip),
                            key=lambda k: RISK_ORDER[k], default=None)
                couleur = RISK_COLORS.get(niveau, ACCENT if est_infra else FG)
                rayon = 8 if est_infra else 6
                cv.create_oval(gx - rayon, axe_y - rayon, gx + rayon, axe_y + rayon,
                               fill=couleur, outline=BG, width=2)
                label = info.device_label() if info and info.device_label() != "—" else ip
                decale = 16 if i % 2 == 0 else -16
                ancre = "n" if decale > 0 else "s"
                ly = axe_y + decale + (10 if decale > 0 else -10)
                # évite que deux étiquettes voisines se chevauchent horizontalement
                for ax in derniers_x:
                    if abs(ax - gx) < 60:
                        ly += 14 if decale > 0 else -14
                derniers_x.append(gx)
                cv.create_line(gx, axe_y + (rayon if decale > 0 else -rayon), gx, ly,
                              fill=BORDER)
                texte = f"{ip}\n{label}" + (f" · {ouverts} ouvert(s)" if ouverts else "")
                cv.create_text(gx, ly, text=texte, fill=FG if not est_infra else ACCENT,
                               font=(FONT, 8), anchor=ancre, justify="center")
            y = axe_y + 56

        legende_y = y + 10
        cv.create_text(marge_g, legende_y,
                       text="● passerelle / équipement réseau probable     "
                            "● hôte ordinaire     couleur = risque le plus élevé détecté",
                       anchor="w", fill=MUTED, font=(FONT, 8))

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
                 font=(FONT, 9)).pack(side="left")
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
                                padx=14, pady=10, wrap="word", font=(FONT, 9), state="normal")
        self.hist_txt.tag_configure("h1", font=(FONT, 12, "bold"), foreground=FG)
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
                           fill=MUTED, font=(FONT, 10), width=largeur - 80, justify="center")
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
                           font=(FONT, 7), anchor="e")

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
                               font=(FONT, 8, "bold"), anchor="s")

        trace("nb_hotes", ACCENT, "appareils")
        trace("nb_ouverts", RISK_COLORS["FAIBLE"], "ports ouverts")

        for i, s in enumerate(scans):
            if i == 0 or i == n - 1 or n <= 8 or i % max(1, n // 8) == 0:
                gx = x0 + i * pas_x
                horodatage = s.get("horodatage", "")[5:16].replace(" ", "\n")
                cv.create_text(gx, y1 + 6, text=horodatage, fill=MUTED, font=(FONT, 7),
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
        self._write(self.hist_txt, morceaux)

    # ── client VNC ────────────────────────────────────────────────────────────
    def _build_vnc(self):
        tk.Label(self.page_vnc, text="🖥️  Connexion VNC", bg=BG, fg=FG,
                 font=(FONT, 13, "bold")).pack(anchor="w", pady=(0, 4))
        tk.Label(self.page_vnc, text="Se connecte à un serveur VNC — le tien, ou un autre avec "
                 "une autorisation — pour voir et piloter son écran à distance. Client RFB "
                 "intégré à ColaNet, rien à installer. Comme pour le Terminal (ssh) : on se "
                 "connecte à un service qu'on administre, le mot de passe doit être le bon.",
                 bg=BG, fg=MUTED, font=(FONT, 9), wraplength=700,
                 justify="left").pack(anchor="w", pady=(0, 14))

        carte = self._carte(self.page_vnc)
        carte.pack(fill="x")
        inner = tk.Frame(carte, bg=PANEL)
        inner.pack(fill="both", expand=True, padx=18, pady=16)

        tk.Label(inner, text="HÔTE", bg=PANEL, fg=MUTED,
                 font=(FONT, 8, "bold")).grid(row=0, column=0, sticky="w")
        self.vnc_hote = tk.StringVar(value="")
        ttk.Entry(inner, textvariable=self.vnc_hote, font=(MONO, 10), width=28).grid(
            row=1, column=0, sticky="w", pady=(2, 12), padx=(0, 14))

        tk.Label(inner, text="PORT", bg=PANEL, fg=MUTED,
                 font=(FONT, 8, "bold")).grid(row=0, column=1, sticky="w")
        self.vnc_port = tk.StringVar(value="5900")
        ttk.Entry(inner, textvariable=self.vnc_port, font=(MONO, 10), width=8).grid(
            row=1, column=1, sticky="w", pady=(2, 12))

        tk.Label(inner, text="MOT DE PASSE (si demandé par le serveur)", bg=PANEL, fg=MUTED,
                 font=(FONT, 8, "bold")).grid(row=2, column=0, sticky="w", columnspan=2)
        self.vnc_mdp = tk.StringVar(value="")
        ttk.Entry(inner, textvariable=self.vnc_mdp, font=(FONT, 10), show="•", width=28).grid(
            row=3, column=0, sticky="w", pady=(2, 14), columnspan=2)

        ttk.Button(inner, text="Se connecter", style="Accent.TButton",
                  command=self._vnc_se_connecter).grid(row=4, column=0, sticky="w")

        self.vnc_statut = tk.StringVar(value="")
        tk.Label(self.page_vnc, textvariable=self.vnc_statut, bg=BG, fg=MUTED,
                font=(FONT, 9)).pack(anchor="w", pady=(10, 0))
        tk.Label(self.page_vnc, text="Si le serveur utilise une variante de chiffrement non "
                 "prise en charge, l'onglet « RealVNC Viewer » permet de se connecter avec le "
                 "vrai logiciel RealVNC Viewer à la place.",
                 bg=BG, fg=MUTED, font=(FONT, 9), wraplength=700,
                 justify="left").pack(anchor="w", pady=(2, 0))

    def _vnc_se_connecter(self):
        hote = self.vnc_hote.get().strip()
        if not hote:
            messagebox.showerror("VNC", "Indique une adresse IP ou un nom d'hôte.")
            return
        try:
            port = int(self.vnc_port.get().strip())
        except ValueError:
            messagebox.showerror("VNC", "Port invalide.")
            return
        self.vnc_statut.set(f"Connexion à {hote}:{port}…")
        VncViewer(self, hote, port, self.vnc_mdp.get())

    # ── visionneuse externe (RealVNC Viewer) ──────────────────────────────────
    def _build_realvnc(self):
        tk.Label(self.page_realvnc, text="📺  RealVNC Viewer", bg=BG, fg=FG,
                 font=(FONT, 13, "bold")).pack(anchor="w", pady=(0, 4))
        tk.Label(self.page_realvnc, text="Si le client VNC intégré à ColaNet refuse la connexion "
                 "(serveur avec une variante de chiffrement non prise en charge), lance le vrai "
                 "logiciel RealVNC Viewer sur cet hôte:port — il gère nativement tous ses propres "
                 "modes d'authentification. RealVNC Viewer reste un logiciel séparé, de RealVNC "
                 "Ltd, pas intégré à ColaNet.",
                 bg=BG, fg=MUTED, font=(FONT, 9), wraplength=700,
                 justify="left").pack(anchor="w", pady=(0, 14))

        carte = self._carte(self.page_realvnc)
        carte.pack(fill="x")
        inner = tk.Frame(carte, bg=PANEL)
        inner.pack(fill="both", expand=True, padx=18, pady=16)

        tk.Label(inner, text="HÔTE", bg=PANEL, fg=MUTED,
                 font=(FONT, 8, "bold")).grid(row=0, column=0, sticky="w")
        self.extvnc_hote = tk.StringVar(value="")
        ttk.Entry(inner, textvariable=self.extvnc_hote, font=(MONO, 10), width=28).grid(
            row=1, column=0, sticky="w", pady=(2, 12), padx=(0, 14))

        tk.Label(inner, text="PORT", bg=PANEL, fg=MUTED,
                 font=(FONT, 8, "bold")).grid(row=0, column=1, sticky="w")
        self.extvnc_port = tk.StringVar(value="5900")
        ttk.Entry(inner, textvariable=self.extvnc_port, font=(MONO, 10), width=8).grid(
            row=1, column=1, sticky="w", pady=(2, 12))

        ttk.Button(inner, text="Lancer RealVNC Viewer", style="Accent.TButton",
                  command=self._realvnc_lancer).grid(row=2, column=0, sticky="w")

        self.extvnc_statut = tk.StringVar(value="")
        tk.Label(self.page_realvnc, textvariable=self.extvnc_statut, bg=BG, fg=MUTED,
                font=(FONT, 9)).pack(anchor="w", pady=(10, 0))

    def _realvnc_chemin(self):
        """Cherche RealVNC Viewer sur la machine : d'abord dans le PATH, puis
        dans ses emplacements d'installation habituels sous Windows et macOS.
        Retourne le chemin trouvé, ou None."""
        trouve = shutil.which("vncviewer") or shutil.which("vncviewer.exe")
        if trouve:
            return trouve
        candidats = []
        if sys.platform == "win32":
            for base in (os.environ.get("ProgramFiles"), os.environ.get("ProgramFiles(x86)")):
                if base:
                    candidats.append(os.path.join(base, "RealVNC", "VNC Viewer", "vncviewer.exe"))
        elif sys.platform == "darwin":
            candidats.append("/Applications/VNC Viewer.app/Contents/MacOS/vncviewer")
        for chemin in candidats:
            if os.path.isfile(chemin):
                return chemin
        return None

    def _realvnc_lancer(self):
        hote = self.extvnc_hote.get().strip()
        if not hote:
            messagebox.showerror("RealVNC Viewer", "Indique une adresse IP ou un nom d'hôte.")
            return
        port = self.extvnc_port.get().strip() or "5900"
        chemin = self._realvnc_chemin()
        if not chemin:
            self.extvnc_statut.set("RealVNC Viewer introuvable sur cette machine — "
                                   "ouverture de la page de téléchargement…")
            webbrowser.open("https://www.realvnc.com/fr/connect/download/viewer/")
            return
        try:
            # ':: ' force l'interprétation du nombre comme un port TCP
            # explicite plutôt que comme un numéro d'affichage X11 (sinon
            # "hote:5900" serait lu comme le port 5900+5900).
            subprocess.Popen([chemin, f"{hote}::{port}"])
            self.extvnc_statut.set(f"RealVNC Viewer lancé pour {hote}:{port}…")
        except Exception as e:
            messagebox.showerror("RealVNC Viewer", f"Impossible de lancer RealVNC Viewer : {e}")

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
                 bg=BG, fg=MUTED, font=(FONT, 9), wraplength=760,
                 justify="left").pack(side="left")
        ttk.Button(haut, text="Localiser", style="Ghost.TButton",
                   command=self._render_monde).pack(side="right")

        enveloppe = tk.Frame(self.page_monde, bg=PANEL, highlightbackground=BORDER,
                             highlightthickness=1)
        enveloppe.pack(fill="both", expand=True)

        if not HAS_MAPVIEW:
            self.map_widget = None
            texte = tk.Text(enveloppe, bg=PANEL, fg=FG, bd=0, highlightthickness=0,
                            padx=18, pady=14, wrap="word", font=(FONT, 10))
            texte.pack(fill="both", expand=True)
            texte.tag_configure("h1", font=(FONT, 14, "bold"), foreground=FG, spacing3=8)
            texte.tag_configure("mono", font=(MONO, 10), foreground=ACCENT)
            texte.tag_configure("muted", foreground=MUTED, font=(FONT, 9))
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
                     bg=PANEL, fg=RISK_COLORS["ÉLEVÉ"], font=(FONT, 10),
                     justify="left", wraplength=700).pack(padx=18, pady=18, anchor="w")
            return

        # Message superposé DIRECTEMENT sur la carte : contrairement à la barre
        # de statut générale de l'appli (sans cesse réécrite par d'autres
        # événements - résolution de l'IP publique, avancement d'un scan…),
        # ce message reste visible tant qu'il y a quelque chose à signaler.
        self.monde_msg = tk.Label(enveloppe, bg=PANEL2, fg=FG, font=(FONT, 9),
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
                 "déchiffrement).", bg=BG, fg=MUTED, font=(FONT, 9), wraplength=760,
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
                   "canal": ("CANAL", 60), "securite": ("SÉCURITÉ", 160)}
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
                                     font=(FONT, 9, "bold"))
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
        tk.Label(bas, textvariable=self.wifi_msg, bg=BG, fg=MUTED, font=(FONT, 9),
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
        fen.geometry("820x520")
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

    # ── Terminal intégré ─────────────────────────────────────────────────────
    def _build_terminal(self):
        self.term_cwd_natif = os.path.expanduser("~") or os.getcwd()
        self.term_cwd_wsl = "~"
        self.term_cwd = self.term_cwd_natif
        self.term_session = None
        self.term_q = queue.Queue()
        self.term_historique = []
        self.term_hist_pos = 0
        self._wsl_ok = _wsl_disponible()
        self.term_cb_mode = None

        haut = tk.Frame(self.page_terminal, bg=BG)
        haut.pack(fill="x", pady=(0, 6))

        if sys.platform == "win32":
            tk.Label(haut, text="Shell :", bg=BG, fg=MUTED, font=(FONT, 9)).pack(
                side="left", padx=(0, 4))
            self.term_mode_var = tk.StringVar(value="Windows (cmd.exe)")
            valeurs_mode = ["Windows (cmd.exe)", "Linux (WSL)"]
            self.term_cb_mode = ttk.Combobox(haut, textvariable=self.term_mode_var,
                                             values=valeurs_mode, state="readonly", width=17)
            self.term_cb_mode.pack(side="left", padx=(0, 12))
            self.term_cb_mode.bind("<<ComboboxSelected>>", self._term_mode_change)
            texte_aide = ("Les commandes s'exécutent avec les droits de ce poste. "
                          "« Linux (WSL) » lance un vrai shell Linux installé sur "
                          "cette machine (nécessite WSL)." if self._wsl_ok else
                          "« Linux (WSL) » nécessite d'installer WSL sur ce PC "
                          "(wsl --install, depuis une invite en administrateur).")
        else:
            self.term_mode_var = tk.StringVar(value="natif")
            nom_shell = os.environ.get("SHELL", "/bin/sh")
            texte_aide = (f"Terminal intégré ({nom_shell}) — les commandes s'exécutent avec "
                          "les droits de ce poste, exactement comme dans un terminal normal.")
        tk.Label(haut, text=texte_aide, bg=BG, fg=MUTED, font=(FONT, 9), wraplength=560,
                 justify="left").pack(side="left")
        self.btn_term_stop = ttk.Button(haut, text="Arrêter la commande", style="Danger.TButton",
                                        command=self._term_stop, state="disabled")
        self.btn_term_stop.pack(side="right")
        ttk.Button(haut, text="Effacer", style="Ghost.TButton",
                  command=self._term_effacer).pack(side="right", padx=(0, 8))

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
        ttk.Button(bas, text="Exécuter", style="Accent.TButton",
                  command=self._term_execute).pack(side="right")

        enveloppe = tk.Frame(self.page_terminal, bg=PANEL, highlightbackground=BORDER,
                             highlightthickness=1)
        enveloppe.pack(fill="both", expand=True)
        self.term_out = tk.Text(enveloppe, bg="#05080e", fg="#c9d6e8", bd=0,
                                highlightthickness=0, padx=10, pady=8, wrap="none",
                                font=(MONO, 10), state="disabled")
        sb = ttk.Scrollbar(enveloppe, orient="vertical", command=self.term_out.yview)
        sbh = ttk.Scrollbar(enveloppe, orient="horizontal", command=self.term_out.xview)
        self.term_out.configure(yscrollcommand=sb.set, xscrollcommand=sbh.set)
        self.term_out.grid(row=0, column=0, sticky="nsew")
        sb.grid(row=0, column=1, sticky="ns")
        sbh.grid(row=1, column=0, sticky="ew")
        enveloppe.rowconfigure(0, weight=1)
        enveloppe.columnconfigure(0, weight=1)
        self.term_out.tag_configure("prompt", foreground=ACCENT, font=(MONO, 10, "bold"))
        self.term_out.tag_configure("erreur", foreground=RISK_COLORS["ÉLEVÉ"])

        self._term_maj_prompt()
        self._term_ecrit(f"Terminal prêt. Dossier de départ : {self.term_cwd}\n", "muted")
        if sys.platform == "win32" and not self._wsl_ok:
            self._term_ecrit("WSL non détecté : « Linux (WSL) » restera indisponible tant "
                             "qu'il n'est pas installé.\n", "muted")
        if sys.platform == "win32" and not HAS_WINPTY:
            self._term_ecrit("Le paquet « pywinpty » n'est pas installé : les commandes "
                             "interactives (ssh avec mot de passe, sudo...) proposeront "
                             "de l'installer automatiquement dès que tu en lances une.\n",
                             "muted")
        self.after(80, self._term_poll)

    def _term_mode_actuel(self):
        if sys.platform != "win32":
            return "natif"
        return "wsl" if self.term_mode_var.get().startswith("Linux") else "natif"

    def _term_mode_change(self, _=None):
        mode = self._term_mode_actuel()
        if mode == "wsl" and not self._wsl_ok:
            self._term_ecrit("WSL ne semble pas installé ou accessible sur ce PC. "
                             "Installe-le avec « wsl --install » dans une invite de "
                             "commandes Windows en administrateur, redémarre, puis "
                             "réessaie.\n", "erreur")
        self.term_cwd = self.term_cwd_wsl if mode == "wsl" else self.term_cwd_natif
        self._term_maj_prompt()
        nom = "Linux (WSL)" if mode == "wsl" else "Windows (cmd.exe)"
        self._term_ecrit(f"— Shell actif : {nom} —\n", "muted")

    def _term_maj_prompt(self):
        mode = self._term_mode_actuel()
        prefixe = "[WSL] " if mode == "wsl" else ("[cmd] " if sys.platform == "win32" else "")
        self.term_prompt_var.set(prefixe + self.term_cwd + " >")

    def _term_ecrit(self, texte, tag=None):
        self.term_out.configure(state="normal")
        self.term_out.insert("end", texte, tag or ())
        self.term_out.see("end")
        self.term_out.configure(state="disabled")

    def _term_effacer(self):
        self.term_out.configure(state="normal")
        self.term_out.delete("1.0", "end")
        self.term_out.configure(state="disabled")

    def _term_hist_haut(self, _=None):
        if not self.term_historique:
            return "break"
        self.term_hist_pos = max(0, self.term_hist_pos - 1)
        self.term_entry.delete(0, "end")
        self.term_entry.insert(0, self.term_historique[self.term_hist_pos])
        return "break"

    def _term_hist_bas(self, _=None):
        if not self.term_historique:
            return "break"
        self.term_hist_pos = min(len(self.term_historique), self.term_hist_pos + 1)
        self.term_entry.delete(0, "end")
        if self.term_hist_pos < len(self.term_historique):
            self.term_entry.insert(0, self.term_historique[self.term_hist_pos])
        return "break"

    def _term_execute(self, _=None):
        saisie = self.term_entry.get()
        self.term_entry.delete(0, "end")
        if self.term_session is not None and self.term_session.vivant():
            # Une commande tourne déjà dans un vrai pseudo-terminal : ce qui
            # est tapé sert à répondre à ce qu'elle demande (mot de passe
            # ssh/sudo, confirmation y/n...), pas à lancer une nouvelle
            # commande. On ne l'affiche pas nous-mêmes dans le journal : le
            # pseudo-terminal le fait déjà lui-même s'il y a écho local, et
            # ne le fait justement PAS pour un mot de passe (ECHO désactivé
            # par le programme) — exactement comme un vrai terminal.
            self.term_session.ecrire(saisie + "\n")
            return
        commande = saisie
        if not commande.strip():
            return
        mode = self._term_mode_actuel()
        if mode == "wsl" and not self._wsl_ok:
            self._term_ecrit("WSL n'est pas disponible sur ce PC : repasse sur "
                             "« Windows (cmd.exe) » ou installe WSL.\n", "erreur")
            return
        self.term_historique.append(commande)
        self.term_hist_pos = len(self.term_historique)
        self._term_ecrit(self.term_cwd + " > ", "prompt")
        self._term_ecrit(commande + "\n")

        # cd doit changer le dossier courant du terminal, pas celui (perdu)
        # d'un sous-processus ponctuel : on l'intercepte nous-mêmes.
        mots = commande.strip().split(None, 1)
        if mots and mots[0].lower() == "cd":
            defaut = "~" if mode == "wsl" else os.path.expanduser("~")
            cible = mots[1].strip().strip('"') if len(mots) > 1 else defaut
            if mode == "wsl":
                self._term_cd_wsl(cible)
            else:
                self._term_cd_natif(cible)
            return

        if sys.platform == "win32" and not HAS_WINPTY:
            self._term_proposer_winpty()
            return

        # nmap : outil de scan réseau standard (même famille que ce que
        # ColaNet fait déjà lui-même), souvent absent par défaut. On propose
        # de l'installer automatiquement plutôt que de laisser échouer avec
        # une erreur "commande introuvable" peu claire. Pas de vérification
        # en mode WSL (il faudrait interroger l'instance Linux à chaque
        # frappe) : si absent là-bas, bash l'indique clairement lui-même, et
        # `sudo apt-get install -y nmap` (tapé directement) fonctionne
        # maintenant très bien grâce au vrai terminal.
        if mots and mots[0].lower() == "nmap" and mode != "wsl" and not shutil.which("nmap"):
            self._term_proposer_nmap(mode)
            return

        if self.term_cb_mode is not None:
            self.term_cb_mode.configure(state="disabled")
        self.btn_term_stop.configure(state="normal")
        threading.Thread(target=self._term_worker, args=(commande, self.term_cwd, mode),
                         daemon=True).start()

    def _term_cd_natif(self, cible):
        nouveau = cible if os.path.isabs(cible) else os.path.join(self.term_cwd, cible)
        nouveau = os.path.normpath(nouveau)
        if os.path.isdir(nouveau):
            self.term_cwd = nouveau
            self.term_cwd_natif = nouveau
            self._term_maj_prompt()
        else:
            self._term_ecrit(f"Dossier introuvable : {nouveau}\n", "erreur")

    def _term_cd_wsl(self, cible):
        # Le dossier courant WSL vit dans un autre système de fichiers (Linux,
        # pas Windows) : on ne peut pas le vérifier avec os.path depuis ici, il
        # faut demander à bash lui-même de résoudre et confirmer le chemin.
        if self.term_cb_mode is not None:
            self.term_cb_mode.configure(state="disabled")
        threading.Thread(target=self._term_cd_wsl_worker, args=(cible,), daemon=True).start()

    def _term_cd_wsl_worker(self, cible):
        base = self.term_cwd_wsl
        script = f"cd {shlex.quote(base)} 2>/dev/null; cd {shlex.quote(cible)} 2>/dev/null && pwd"
        try:
            r = subprocess.run(["wsl.exe", "--", "bash", "-lc", script],
                               capture_output=True, timeout=15,
                               creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
            chemin = r.stdout.decode("utf-8", errors="replace").strip()
        except Exception as e:
            self.after(0, self._term_cd_wsl_fin, None, f"{type(e).__name__}: {e}")
            return
        if r.returncode == 0 and chemin:
            self.after(0, self._term_cd_wsl_fin, chemin, None)
        else:
            self.after(0, self._term_cd_wsl_fin, None, cible)

    def _term_cd_wsl_fin(self, nouveau_chemin, erreur_cible):
        if self.term_cb_mode is not None:
            self.term_cb_mode.configure(state="readonly")
        if nouveau_chemin:
            self.term_cwd = nouveau_chemin
            self.term_cwd_wsl = nouveau_chemin
            self._term_maj_prompt()
        else:
            self._term_ecrit(f"Dossier introuvable (WSL) : {erreur_cible}\n", "erreur")

    def _term_worker(self, commande, cwd, mode="natif"):
        # Chaque commande obtient maintenant un vrai pseudo-terminal (TTY),
        # pas de simples tubes stdin/stdout : indispensable pour ssh, sudo,
        # et tout programme qui refuse de fonctionner sans terminal reel
        # (message typique : « Pseudo-terminal will not be allocated »).
        try:
            if mode == "wsl":
                # wsl.exe est un process Windows normal, donc ConPTY (via
                # pywinpty) s'applique a lui comme a n'importe quel .exe.
                script = f"cd {shlex.quote(cwd)} 2>/dev/null; {commande}"
                session = _SessionTermWindows(["wsl.exe", "--", "bash", "-lc", script],
                                              cwd=None)
            elif sys.platform == "win32":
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
                session = _SessionTermWindows(["cmd.exe", "/c", commande_cp], cwd)
            else:
                # start_new_session=True (= setsid) place la commande dans son
                # propre groupe de processus : indispensable pour pouvoir tuer
                # non seulement le shell lance par Popen, mais aussi les
                # processus qu'il a lui-meme demarres (ex. « sleep 10 »,
                # orphelin sinon, qui garde le pseudo-terminal ouvert pour
                # toujours, empechant le bouton Arreter de faire quoi que ce
                # soit de concret).
                session = _SessionTermPosix(commande, cwd)
        except Exception as e:
            self.term_q.put(("erreur", f"{type(e).__name__}: {e}\n"))
            return
        self.term_session = session
        while session.vivant():
            morceau = session.lire(0.2)
            if morceau:
                morceau = self._term_normalise_sortie(morceau, mode)
                self.term_q.put(("sortie", morceau))
        # Dernieres donnees arrivees juste avant la fin du processus : sans
        # cette relecture, la toute fin de la sortie peut etre perdue.
        reste = session.lire(0.05)
        while reste:
            self.term_q.put(("sortie", self._term_normalise_sortie(reste, mode)))
            reste = session.lire(0.05)
        session.fermer()
        self.term_q.put(("fin", None))

    def _term_normalise_sortie(self, texte, mode):
        # Retire d'abord les s\u00e9quences d'\u00e9chappement terminal (couleurs,
        # curseur, modes...) : voir _term_filtre_ansi. Utile sur toutes les
        # plateformes d\u00e8s qu'un vrai shell/ssh est en face, pas seulement
        # Windows.
        texte = _term_filtre_ansi(texte)
        # Sur Windows en mode cmd.exe natif, winpty/ConPTY renvoie deja du
        # texte Unicode decode, mais certains caracteres d'espacement
        # exotiques (espaces insecables, etc.) restent a nettoyer comme pour
        # l'ancienne sortie par tube. En WSL/Linux, c'est deja de l'UTF-8
        # propre, rien a faire de plus.
        if sys.platform == "win32" and mode != "wsl":
            return re.sub("[\xa0\u202f\u2007\u2060]", " ", texte)
        return texte

    def _term_poll(self):
        try:
            while True:
                genre, data = self.term_q.get_nowait()
                if genre == "sortie":
                    self._term_ecrit(data)
                elif genre == "erreur":
                    self._term_ecrit(data, "erreur")
                    self._term_commande_terminee()
                elif genre == "fin":
                    self._term_commande_terminee()
        except queue.Empty:
            pass
        self.after(80, self._term_poll)

    def _term_commande_terminee(self):
        self.term_session = None
        self.btn_term_stop.configure(state="disabled")
        if self.term_cb_mode is not None:
            self.term_cb_mode.configure(state="readonly")

    def _term_proposer_winpty(self):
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
            threading.Thread(target=self._installer_winpty_worker, daemon=True).start()

    def _term_proposer_nmap(self, mode):
        install = _commande_install_nmap(mode)
        if install is None:
            self._term_ecrit(
                "nmap n'est pas installé et je ne connais pas de gestionnaire de "
                "paquets pour l'installer automatiquement sur ce système. "
                "Installe-le manuellement depuis https://nmap.org/download.html "
                "puis réessaie.\n", "erreur")
            return
        reponse = messagebox.askyesno(
            "nmap introuvable",
            "nmap n'est pas installé sur ce poste (ou pas dans le PATH).\n\n"
            "Veux-tu que ColaNet l'installe maintenant avec :\n" +
            " ".join(install) +
            "\n\n(une connexion Internet est nécessaire ; si une demande de mot "
            "de passe administrateur/sudo apparaît, tape-la directement dans le "
            "terminal, ça fonctionne maintenant comme un vrai terminal.)")
        if not reponse:
            return
        commande = " ".join(install)
        self.term_historique.append(commande)
        self.term_hist_pos = len(self.term_historique)
        self._term_ecrit(self.term_cwd + " > ", "prompt")
        self._term_ecrit(commande + "\n")
        if self.term_cb_mode is not None:
            self.term_cb_mode.configure(state="disabled")
        self.btn_term_stop.configure(state="normal")
        threading.Thread(target=self._term_worker, args=(commande, self.term_cwd, mode),
                         daemon=True).start()

    def _installer_winpty_worker(self):
        try:
            r = subprocess.run([sys.executable, "-m", "pip", "install", "pywinpty"],
                               capture_output=True, text=True, timeout=120)
            if r.returncode != 0:
                r = subprocess.run(
                    [sys.executable, "-m", "pip", "install", "--user", "pywinpty"],
                    capture_output=True, text=True, timeout=120)
            self.after(0, self._installer_winpty_fin, r.returncode == 0,
                      (r.stdout or "") + (r.stderr or ""))
        except Exception as e:
            self.after(0, self._installer_winpty_fin, False, f"{type(e).__name__}: {e}")

    def _installer_winpty_fin(self, succes, sortie):
        global HAS_WINPTY, WINPTY_IMPORT_ERROR, _winpty
        if succes:
            try:
                import winpty as _w
                _winpty = _w
                HAS_WINPTY = True
                WINPTY_IMPORT_ERROR = ""
                self._term_ecrit("pywinpty installe : relance ta commande, le terminal "
                                 "interactif est pret.\n", "muted")
                return
            except Exception as e:
                succes = False
                sortie = (sortie or "") + f"\n{type(e).__name__}: {e}"
        self._term_ecrit("Echec de l'installation automatique de pywinpty :\n" +
                         sortie[-1500:] + "\nInstalle-le manuellement avec : "
                         f"{sys.executable} -m pip install pywinpty\n", "erreur")

    def _term_stop(self):
        if self.term_session is None:
            return
        pid = self.term_session.pid()
        try:
            if pid is None:
                pass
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
        self._term_ecrit("[Commande interrompue]\n", "erreur")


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
        tk.Label(haut, text="Interface :", bg=BG, fg=MUTED, font=(FONT, 9)).pack(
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
        tk.Label(haut, text="Filtre :", bg=BG, fg=MUTED, font=(FONT, 9)).pack(
            side="left", padx=(16, 4))
        ttk.Entry(haut, textvariable=self.cap_filtre_var, font=(MONO, 10), width=24).pack(
            side="left")
        self.cap_compteur_var = tk.StringVar(value="0 paquet")
        tk.Label(haut, textvariable=self.cap_compteur_var, bg=BG, fg=MUTED,
                 font=(FONT, 9)).pack(side="right")

        disponible, message_indispo = _capture_disponible()
        if sys.platform == "win32":
            aide = ("Capture au niveau IP, droits Administrateur requis — exactement "
                    "comme Wireshark/Npcap sur Windows. Relance ColaNet en administrateur "
                    "si la capture refuse de démarrer.")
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
        tk.Label(self.page_capture, text=aide, bg=BG, fg=MUTED, font=(FONT, 9),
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
        largeurs = {"no": 55, "temps": 90, "src": 170, "dst": 170, "proto": 80,
                   "longueur": 60, "info": 420}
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
                 font=(FONT, 8, "bold")).grid(row=0, column=0, sticky="w", pady=(4, 2))
        env_detail = tk.Frame(notebook_bas, bg=PANEL, highlightbackground=BORDER,
                              highlightthickness=1)
        env_detail.grid(row=1, column=0, sticky="nsew", padx=(0, 4))
        self.cap_detail = tk.Text(env_detail, bg="#05080e", fg="#c9d6e8", bd=0,
                                  highlightthickness=0, padx=8, pady=6, wrap="word",
                                  font=(MONO, 9), state="disabled")
        self.cap_detail.pack(fill="both", expand=True)

        tk.Label(notebook_bas, text="DUMP HEXADÉCIMAL", bg=BG, fg=MUTED,
                 font=(FONT, 8, "bold")).grid(row=0, column=1, sticky="w", pady=(4, 2))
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
            if sys.platform == "win32":
                msg = ("Droits insuffisants pour capturer des paquets : relance "
                      "ColaNet en tant qu'Administrateur (clic droit → « Exécuter "
                      "en tant qu'administrateur »). C'est exactement la même "
                      "exigence que pour Wireshark/Npcap sur Windows.")
            else:
                msg = ("Droits insuffisants pour capturer des paquets : relance "
                      "ColaNet avec sudo (ou en root). C'est exactement la même "
                      "exigence que pour Wireshark sur Linux/Unix.")
            self.capture_q.put(("erreur", msg))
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
        self.after(150, self._capture_poll)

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
                 bg=BG, fg=MUTED, font=(FONT, 9), wraplength=700,
                 justify="left").pack(anchor="w", pady=(0, 14))

        carte = self._carte(self.page_reglages)
        carte.pack(fill="x")
        inner = tk.Frame(carte, bg=PANEL)
        inner.pack(fill="both", expand=True, padx=18, pady=16)

        try:
            polices = sorted({p for p in tkfont.families() if p and not p.startswith("@")},
                             key=str.lower)
        except Exception:
            polices = sorted({FONT, MONO})

        tk.Label(inner, text="Police d'interface (textes, menus, boutons...)",
                 bg=PANEL, fg=FG, font=(FONT, 10)).grid(row=0, column=0, sticky="w",
                                                        pady=(0, 4))
        self.reglage_police_var = tk.StringVar(value=FONT)
        cb1 = ttk.Combobox(inner, textvariable=self.reglage_police_var, values=polices,
                           width=34, font=(FONT, 10))
        cb1.grid(row=1, column=0, sticky="w", pady=(0, 14))

        tk.Label(inner, text="Police du terminal / zones de code (à chasse fixe de "
                 "préférence, ex. Consolas, Cascadia Mono, DejaVu Sans Mono)",
                 bg=PANEL, fg=FG, font=(FONT, 10), wraplength=500,
                 justify="left").grid(row=2, column=0, sticky="w", pady=(0, 4))
        self.reglage_mono_var = tk.StringVar(value=MONO)
        cb2 = ttk.Combobox(inner, textvariable=self.reglage_mono_var, values=polices,
                           width=34, font=(MONO, 10))
        cb2.grid(row=3, column=0, sticky="w", pady=(0, 14))

        tk.Label(inner, text="Thème", bg=PANEL, fg=FG,
                 font=(FONT, 10)).grid(row=4, column=0, sticky="w", pady=(0, 4))
        self.reglage_theme_var = tk.StringVar(
            value=("clair" if _PREFS_POLICE.get("theme") == "clair" else "sombre"))
        theme_frame = tk.Frame(inner, bg=PANEL)
        theme_frame.grid(row=5, column=0, sticky="w", pady=(0, 14))
        ttk.Radiobutton(theme_frame, text="Sombre", value="sombre",
                       variable=self.reglage_theme_var).pack(side="left")
        ttk.Radiobutton(theme_frame, text="Clair", value="clair",
                       variable=self.reglage_theme_var).pack(side="left", padx=(14, 0))

        tk.Label(inner, text="APERÇU", bg=PANEL, fg=MUTED,
                 font=(FONT, 8, "bold")).grid(row=6, column=0, sticky="w", pady=(4, 4))
        self.reglage_apercu1 = tk.Label(inner, text="ColaNet — inventaire réseau",
                                        bg=PANEL2, fg=FG, anchor="w")
        self.reglage_apercu1.grid(row=7, column=0, sticky="ew", pady=(0, 6), ipady=6,
                                  ipadx=8)
        self.reglage_apercu2 = tk.Label(inner, text="192.168.1.1   TCP  22  OPEN  ssh",
                                        bg=PANEL2, fg=FG, anchor="w")
        self.reglage_apercu2.grid(row=8, column=0, sticky="ew", pady=(0, 14), ipady=6,
                                  ipadx=8)
        self._reglage_maj_apercu()
        cb1.bind("<<ComboboxSelected>>", lambda _=None: self._reglage_maj_apercu())
        cb2.bind("<<ComboboxSelected>>", lambda _=None: self._reglage_maj_apercu())
        self.reglage_police_var.trace_add("write", lambda *_: self._reglage_maj_apercu())
        self.reglage_mono_var.trace_add("write", lambda *_: self._reglage_maj_apercu())

        boutons = tk.Frame(inner, bg=PANEL)
        boutons.grid(row=9, column=0, sticky="w")
        ttk.Button(boutons, text="Appliquer et redémarrer", style="Accent.TButton",
                  command=self._reglage_appliquer).pack(side="left")
        ttk.Button(boutons, text="Réinitialiser par défaut", style="Ghost.TButton",
                  command=self._reglage_reinitialiser).pack(side="left", padx=(8, 0))

    def _reglage_maj_apercu(self):
        try:
            self.reglage_apercu1.configure(font=(self.reglage_police_var.get() or FONT, 12))
            self.reglage_apercu2.configure(font=(self.reglage_mono_var.get() or MONO, 11))
        except Exception:
            pass

    def _reglage_appliquer(self):
        police = self.reglage_police_var.get().strip()
        mono = self.reglage_mono_var.get().strip()
        if not police or not mono:
            messagebox.showerror("Apparence", "Choisis une police dans les deux champs.")
            return
        sauver_prefs({"font": police, "mono": mono, "theme": self.reglage_theme_var.get()})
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

    def _anime_nav_flash(self, cle):
        """Petit flash de couleur sur le bouton de nav qui vient d'être sélectionné,
        pour que le changement de page se sente répondu plutôt qu'instantané."""
        b = self.nav_btns.get(cle)
        if b is None:
            return
        b.configure(style="NavFlash.TButton")
        self.after(140, lambda: b.configure(style="NavOn.TButton"))

    def _nav(self, cle):
        for p in (self.page_analyse, self.page_appareils, self.page_vulns, self.page_fiche,
                 self.page_facade, self.page_plan, self.page_monde, self.page_wifi,
                 self.page_terminal, self.page_capture, self.page_reglages,
                 self.page_historique, self.page_vnc, self.page_realvnc):
            p.pack_forget()
        {"analyse": self.page_analyse, "appareils": self.page_appareils,
         "vulns": self.page_vulns, "fiche": self.page_fiche, "facade": self.page_facade,
         "plan": self.page_plan, "monde": self.page_monde, "wifi": self.page_wifi,
         "terminal": self.page_terminal, "capture": self.page_capture,
         "reglages": self.page_reglages, "historique": self.page_historique,
         "vnc": self.page_vnc, "realvnc": self.page_realvnc}[cle].pack(
            fill="both", expand=True)
        for nom, b in self.nav_btns.items():
            b.configure(style="NavOn.TButton" if nom == cle else "Nav.TButton")
        self._anime_nav_flash(cle)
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
        try:
            ip, src = ip_publique()
        except Exception:
            ip, src = "", ""
        self.after(0, self._affiche_ip_pub, ip, src)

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
                             "aucun service joignable")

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
        self.after(80, self._poll)

    def _termine(self):
        self.scanning = False
        self._spinner_stop()
        self.btn_scan.configure(state="normal")
        self.btn_stop.configure(state="disabled")
        self.progress.stop()
        self.progress.configure(mode="determinate")
        self.progress["value"] = 100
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
        self.host_tree.item(ip, values=(ip, info.device_label(), info.mac or "—",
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
        service = str(vals[3]) if len(vals) > 3 else ""
        if "vnc" in service.lower() or port in (5900, 5901, 5902, 5903, 5904, 5905):
            self.vnc_hote.set(hote[0])
            self.vnc_port.set(str(port))
            self._nav("vnc")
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
                 bg=BG, fg=MUTED, font=(FONT, 9), wraplength=680,
                 justify="left").pack(side="left")
        self.vuln_filter = tk.StringVar(value="MOYEN et plus")
        cb = ttk.Combobox(haut, textvariable=self.vuln_filter, state="readonly", width=16,
                          values=["MOYEN et plus", "CRITIQUE et ÉLEVÉ", "CVE uniquement",
                                 "Tout (y compris mineur)"])
        cb.pack(side="right")
        cb.bind("<<ComboboxSelected>>", lambda e: self._render_vulns())
        tk.Label(haut, text="Filtre  ", bg=BG, fg=MUTED, font=(FONT, 9)).pack(side="right")

        enveloppe = tk.Frame(self.page_vulns, bg=PANEL, highlightbackground=BORDER,
                             highlightthickness=1)
        enveloppe.pack(fill="both", expand=True)
        cols = ("appareil", "port", "service", "risque", "cve", "constat", "conseil")
        self.vuln_tree = ttk.Treeview(enveloppe, columns=cols, show="headings",
                                      selectmode="browse")
        entetes = {"appareil": ("APPAREIL", 150), "port": ("PORT", 55),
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
        tk.Label(bas, textvariable=self.vuln_msg, bg=BG, fg=MUTED, font=(FONT, 9),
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
        self.stop_evt.set()
        self.capture_stop.set()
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

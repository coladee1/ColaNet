#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
ColaNet Android — inventaire et audit de ton réseau local, sur ton téléphone.

Version Android de ColaNet (même numéro de version que la version bureau) :
scan du réseau local, carte en bulles, score de sécurité, présence des
appareils, alerte nouvel appareil, test de débit, Wake-on-LAN, thèmes
« Noir Blanc ».

Usage défensif : n'analyse QUE tes propres équipements, ou avec autorisation.
"""
import ipaddress
import json
import math
import os
import re
import socket
import threading
import time
import urllib.request
from concurrent.futures import ThreadPoolExecutor

from kivy.app import App
from kivy.clock import Clock
from kivy.core.window import Window
from kivy.graphics import Color, Ellipse, Line, RoundedRectangle
from kivy.uix.boxlayout import BoxLayout
from kivy.uix.button import Button
from kivy.uix.label import Label
from kivy.uix.scrollview import ScrollView
from kivy.uix.textinput import TextInput
from kivy.uix.widget import Widget
from kivy.utils import get_color_from_hex

VERSION = "1.0.0"

PORTS = {
    21: ("FTP", "ÉLEVÉ"), 22: ("SSH", "FAIBLE"), 23: ("Telnet", "CRITIQUE"),
    53: ("DNS", "FAIBLE"), 80: ("HTTP", "FAIBLE"), 139: ("NetBIOS", "MOYEN"),
    443: ("HTTPS", "FAIBLE"), 445: ("SMB", "ÉLEVÉ"), 554: ("RTSP caméra", "MOYEN"),
    631: ("Imprimante", "FAIBLE"), 1883: ("MQTT", "MOYEN"),
    3306: ("MySQL", "ÉLEVÉ"), 3389: ("Bureau distant", "ÉLEVÉ"),
    5000: ("NAS / UPnP", "FAIBLE"), 5900: ("VNC", "MOYEN"),
    8000: ("Web", "FAIBLE"), 8080: ("Web alt", "FAIBLE"),
    8123: ("Home Assistant", "FAIBLE"), 8443: ("HTTPS alt", "FAIBLE"),
    9100: ("Imprimante", "FAIBLE"), 32400: ("Plex", "FAIBLE"),
}
RISK_ORDER = {"INFO": 0, "FAIBLE": 1, "MOYEN": 2, "ÉLEVÉ": 3, "CRITIQUE": 4}
RISK_COLORS = {"CRITIQUE": "#ff2d3f", "ÉLEVÉ": "#ff8a1e", "MOYEN": "#ffd21e",
               "FAIBLE": "#2ee66b", "INFO": "#8f9ac7"}
ACCENTS = ["#ff2d3f", "#2f7bff", "#2ee66b", "#b04dff",
           "#ff8a1e", "#ff4da6", "#ffd21e", "#1ee6ff"]


def ip_locale():
    try:
        with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as s:
            s.connect(("8.8.8.8", 80))
            return s.getsockname()[0]
    except OSError:
        return ""


def sonder(ip, port, timeout=0.45):
    try:
        with socket.create_connection((ip, port), timeout=timeout):
            return True
    except OSError:
        return False


def scanner_reseau(cidr, progression=None):
    """Découvre les appareils du /24 et leurs ports ouverts."""
    reseau = ipaddress.IPv4Network(cidr, strict=False)
    hotes = [str(h) for h in reseau.hosts()][:254]
    trouves = {}

    def tester(ip):
        ouverts = [p for p in PORTS if sonder(ip, p)]
        if ouverts:
            nom = ""
            try:
                nom = socket.gethostbyaddr(ip)[0]
            except OSError:
                pass
            trouves[ip] = {"ip": ip, "nom": nom, "ports": sorted(ouverts)}
        if progression:
            progression()

    with ThreadPoolExecutor(max_workers=64) as pool:
        list(pool.map(tester, hotes))
    return [trouves[ip] for ip in sorted(
        trouves, key=lambda x: [int(n) for n in x.split(".")])]


def score_securite(appareils, connus):
    score, raisons = 100, []
    for app in appareils:
        for port in app["ports"]:
            niveau = PORTS[port][1]
            if niveau == "CRITIQUE":
                score -= 15
                raisons.append(f"−15 : {app['ip']} port {port} "
                               f"({PORTS[port][0]}) critique")
            elif niveau == "ÉLEVÉ":
                score -= 8
                raisons.append(f"−8 : {app['ip']} port {port} "
                               f"({PORTS[port][0]}) élevé")
            elif niveau == "MOYEN":
                score -= 3
    inconnus = [a["ip"] for a in appareils if a["ip"] not in connus]
    if inconnus:
        raisons.append(f"{len(inconnus)} appareil(s) inconnu(s) : "
                       + ", ".join(inconnus))
    return max(0, min(100, score)), raisons


def wol_envoyer(mac):
    hexa = re.sub(r"[^0-9a-fA-F]", "", mac or "")
    if len(hexa) != 12:
        return False
    paquet = b"\xff" * 6 + bytes.fromhex(hexa) * 16
    try:
        with socket.socket(socket.AF_INET, socket.SOCK_DGRAM) as s:
            s.setsockopt(socket.SOL_SOCKET, socket.SO_BROADCAST, 1)
            s.sendto(paquet, ("255.255.255.255", 9))
        return True
    except OSError:
        return False


class Carte(Widget):
    """Carte réseau en bulles de verre, comme sur le bureau."""

    def __init__(self, app, **kw):
        super().__init__(**kw)
        self.app = app
        self.bind(pos=self.dessiner, size=self.dessiner)

    def dessiner(self, *_):
        self.canvas.clear()
        appareils = self.app.appareils
        cx, cy = self.center
        with self.canvas:
            Color(*get_color_from_hex("#101014"))
            RoundedRectangle(pos=self.pos, size=self.size, radius=[24])
            if not appareils:
                return
            passerelle = next((a for a in appareils
                               if a["ip"].endswith(".1")), appareils[0])
            autres = [a for a in appareils if a is not passerelle]
            rayon_x = max(60, self.width / 2 - 55)
            rayon_y = max(60, self.height / 2 - 55)
            positions = {}
            for i, app in enumerate(autres):
                angle = 2 * math.pi * i / max(1, len(autres)) - math.pi / 2
                anneau = 0.58 if i % 2 == 0 else 0.95
                positions[app["ip"]] = (
                    cx + rayon_x * anneau * math.cos(angle),
                    cy + rayon_y * anneau * math.sin(angle))
            accent = get_color_from_hex(self.app.accent)
            for x, y in positions.values():
                Color(accent[0], accent[1], accent[2], 0.35)
                Line(points=[cx, cy, x, y], width=1.4)
            for app in autres:
                x, y = positions[app["ip"]]
                niveau = max((PORTS[p][1] for p in app["ports"]),
                             key=lambda n: RISK_ORDER[n], default="INFO")
                inconnu = app["ip"] not in self.app.connus
                coul = RISK_COLORS["ÉLEVÉ"] if inconnu else RISK_COLORS[niveau]
                Color(*get_color_from_hex(coul))
                Ellipse(pos=(x - 22, y - 22), size=(44, 44))
                Color(1, 1, 1, 0.55)
                Ellipse(pos=(x - 14, y + 6), size=(14, 10))
            Color(*accent)
            Ellipse(pos=(cx - 32, cy - 32), size=(64, 64))
            Color(1, 1, 1, 0.55)
            Ellipse(pos=(cx - 20, cy + 10), size=(20, 14))


class ColaNetAndroid(App):
    title = "ColaNet"

    def build(self):
        self.accent = ACCENTS[0]
        self.appareils = []
        self.dossier = self.user_data_dir
        self.presence = self._charger("presence.json", {})
        self.connus = set(self.presence)
        Window.clearcolor = get_color_from_hex("#0a0a0c")

        racine = BoxLayout(orientation="vertical", padding=14, spacing=10)
        entete = BoxLayout(size_hint_y=None, height=64)
        self.titre = Label(text=f"[b]ColaNet[/b]  [color=888888]v{VERSION}[/color]",
                           markup=True, font_size=26, halign="left",
                           valign="middle")
        self.titre.bind(size=lambda w, s: setattr(w, "text_size", s))
        entete.add_widget(self.titre)
        self.btn_theme = self._bouton("Thème", self._theme_suivant, largeur=84)
        entete.add_widget(self.btn_theme)
        racine.add_widget(entete)

        mon_ip = ip_locale()
        self.cible = TextInput(
            text=(mon_ip.rsplit(".", 1)[0] + ".0/24") if mon_ip else "192.168.1.0/24",
            multiline=False, size_hint_y=None, height=48, font_size=17,
            background_color=get_color_from_hex("#1f1f24"),
            foreground_color=(1, 1, 1, 1), padding=(12, 12))
        racine.add_widget(self.cible)

        boutons = BoxLayout(size_hint_y=None, height=54, spacing=8)
        self.btn_scan = self._bouton("Lancer l'analyse", self._scan)
        boutons.add_widget(self.btn_scan)
        boutons.add_widget(self._bouton("Test de débit", self._debit))
        racine.add_widget(boutons)

        self.statut = Label(text="Prêt. Ton réseau local uniquement.",
                            size_hint_y=None, height=30, font_size=14,
                            color=get_color_from_hex("#c9c9d1"))
        self.statut.bind(size=lambda w, s: setattr(w, "text_size", s))
        racine.add_widget(self.statut)
        self.score = Label(text="", size_hint_y=None, height=92, font_size=14,
                           markup=True, halign="left", valign="top")
        self.score.bind(size=lambda w, s: setattr(w, "text_size", s))
        racine.add_widget(self.score)

        self.carte = Carte(self, size_hint_y=None, height=300)
        racine.add_widget(self.carte)

        defilement = ScrollView()
        self.liste = BoxLayout(orientation="vertical", size_hint_y=None,
                               spacing=8)
        self.liste.bind(minimum_height=self.liste.setter("height"))
        defilement.add_widget(self.liste)
        racine.add_widget(defilement)
        return racine

    # ── utilitaires ──────────────────────────────────────────────────────────
    def _bouton(self, texte, action, largeur=None):
        btn = Button(text=texte, font_size=16, bold=True,
                     background_normal="", background_down="",
                     background_color=get_color_from_hex(self.accent),
                     color=(1, 1, 1, 1))
        if largeur:
            btn.size_hint_x = None
            btn.width = largeur
        btn.bind(on_release=lambda *_: action())
        return btn

    def _charger(self, nom, defaut):
        try:
            with open(os.path.join(self.dossier, nom), encoding="utf-8") as f:
                return json.load(f)
        except (OSError, ValueError):
            return defaut

    def _sauver(self, nom, data):
        try:
            with open(os.path.join(self.dossier, nom), "w", encoding="utf-8") as f:
                json.dump(data, f, ensure_ascii=False)
        except OSError:
            pass

    def _theme_suivant(self):
        i = ACCENTS.index(self.accent)
        self.accent = ACCENTS[(i + 1) % len(ACCENTS)]
        for widget in self.root.walk():
            if isinstance(widget, Button):
                widget.background_color = get_color_from_hex(self.accent)
        self.carte.dessiner()
        self.statut.text = f"Thème Noir Blanc, accent {self.accent}"

    # ── scan ─────────────────────────────────────────────────────────────────
    def _scan(self):
        cidr = self.cible.text.strip()
        self.btn_scan.disabled = True
        self.statut.text = f"Analyse de {cidr}…"
        fait = [0]

        def progression():
            fait[0] += 1
            if fait[0] % 16 == 0:
                Clock.schedule_once(
                    lambda *_: setattr(self.statut, "text",
                                       f"Analyse… {fait[0]}/254 adresses"))

        def travail():
            try:
                appareils = scanner_reseau(cidr, progression)
                Clock.schedule_once(lambda *_: self._scan_fini(appareils))
            except Exception as e:
                Clock.schedule_once(lambda *_: self._scan_erreur(e))

        threading.Thread(target=travail, daemon=True).start()

    def _scan_erreur(self, erreur):
        self.btn_scan.disabled = False
        self.statut.text = f"Erreur : {erreur}"

    def _scan_fini(self, appareils):
        self.btn_scan.disabled = False
        maintenant = time.strftime("%Y-%m-%d %H:%M:%S")
        nouveaux = []
        for app in appareils:
            if app["ip"] not in self.presence:
                nouveaux.append(app["ip"])
                self.presence[app["ip"]] = {"premiere": maintenant,
                                            "derniere": maintenant, "sessions": 1}
            else:
                self.presence[app["ip"]]["derniere"] = maintenant
                self.presence[app["ip"]]["sessions"] += 1
        self._sauver("presence.json", self.presence)
        premier_scan = not self.connus
        self.appareils = appareils
        score, raisons = score_securite(appareils, self.connus)
        self.score.text = (f"[b]Score de sécurité : {score}/100[/b]"
                           + ("\n" + "\n".join(raisons[:4]) if raisons
                              else "\nRien à signaler, beau réseau."))
        if nouveaux and not premier_scan:
            self.statut.text = ("Nouvel appareil : " + ", ".join(nouveaux[:3])
                                + ("…" if len(nouveaux) > 3 else ""))
        else:
            self.statut.text = f"{len(appareils)} appareil(s) trouvé(s)."
        self.connus = set(self.presence)
        self.carte.dessiner()
        self.liste.clear_widgets()
        for app in appareils:
            niveau = max((PORTS[p][1] for p in app["ports"]),
                         key=lambda n: RISK_ORDER[n], default="INFO")
            ports = ", ".join(f"{p} {PORTS[p][0]}" for p in app["ports"])
            texte = (f"[b]{app['nom'] or app['ip']}[/b]  {app['ip']}\n"
                     f"[color={RISK_COLORS[niveau][1:]}]{niveau}[/color]  {ports}")
            carte = Label(text=texte, markup=True, font_size=15,
                          size_hint_y=None, height=64, halign="left",
                          valign="middle", padding=(12, 6))
            carte.bind(size=lambda w, s: setattr(w, "text_size", s))
            with carte.canvas.before:
                Color(*get_color_from_hex("#16161a"))
                RoundedRectangle(pos=carte.pos, size=carte.size, radius=[16])
            carte.bind(pos=lambda w, *_: self._repeindre(w),
                       size=lambda w, *_: self._repeindre(w))
            self.liste.add_widget(carte)

    def _repeindre(self, widget):
        widget.canvas.before.clear()
        with widget.canvas.before:
            Color(*get_color_from_hex("#16161a"))
            RoundedRectangle(pos=widget.pos, size=widget.size, radius=[16])

    # ── débit ────────────────────────────────────────────────────────────────
    def _debit(self):
        self.statut.text = "Test de débit en cours…"

        def travail():
            try:
                debut = time.monotonic()
                req = urllib.request.Request(
                    "https://speed.cloudflare.com/__down?bytes=10000000",
                    headers={"User-Agent": "ColaNet"})
                total = 0
                with urllib.request.urlopen(req, timeout=30) as rep:
                    while True:
                        bloc = rep.read(262144)
                        if not bloc:
                            break
                        total += len(bloc)
                duree = max(0.01, time.monotonic() - debut)
                texte = f"Descendant : {total * 8 / duree / 1e6:.1f} Mbit/s"
            except Exception:
                texte = "Test de débit impossible (connexion ?)."
            Clock.schedule_once(lambda *_: setattr(self.statut, "text", texte))

        threading.Thread(target=travail, daemon=True).start()


if __name__ == "__main__":
    try:
        ColaNetAndroid().run()
    except Exception:
        import traceback
        erreur = traceback.format_exc()
        try:
            with open(os.path.join(os.path.expanduser("~"),
                                   "colanet_crash.txt"), "w",
                      encoding="utf-8") as f:
                f.write(erreur)
        except OSError:
            pass
        raise

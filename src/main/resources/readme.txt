MorphCraft
==========
Autor: SampleCraft
Serverseitiges Morph-Plugin fuer Minecraft/Paper 26.1.2 (Purpur-kompatibel).
Kein Client-Mod noetig - benoetigt LibsDisguises + PacketEvents als Abhaengigkeit.

WAS MACHT DAS PLUGIN?
----------------------
Spieler koennen sich per Packet-Verkleidung (LibsDisguises) serverseitig in Mobs
verwandeln. Andere Spieler sehen einen echten Mob, das eigentliche Spieler-Entity,
die Steuerung und (optional) die Hitbox bleiben serverseitig normal erhalten.

ZWEI MODI (umschaltbar in config.yml: mode / per /morphadmin setmode)
------------------------------------------------------------------
- RANDOM:      jeder Spieler bekommt EIN zufaelliges Mob zugewiesen und kann sich
               nur in dieses eine Mob morphen.
- KILL_UNLOCK: Mobs werden durch Toeten freigeschaltet, freie Auswahl per /morph <mob>.

WICHTIGE DATEIEN IN DIESEM ORDNER
----------------------------------
- config.yml     Haupt-Konfiguration (Modus, Regler, Mob-Liste, Blacklist, Prefix, ...)
- spieler.yml     Automatisch verwaltete Spielerdaten (Zuweisungen/Freischaltungen)
- messages_de.yml / messages_en.yml   Chat-/Actionbar-Texte (Sprache: config.yml -> general.language)
- tutorial.yml    Text fuer den /readme (bzw. /tutorial) Befehl (Spieler-Anleitung)
- rules.yml       Text fuer den /rules (bzw. /regeln) Befehl (Server-Regeln)

Alle Dateien werden automatisch neu eingelesen, sobald sie auf der Platte geaendert
werden - ein manueller Neustart oder /morphadmin reload ist NICHT noetig (schadet aber auch nicht).

WICHTIGSTE BEFEHLE
--------------------
/morph [mob]      - Verwandeln (im RANDOM-Modus ohne Argument)
/unmorph          - Verkleidung beenden
/morphmenu        - Auswahl-GUI
/readme, /tutorial- Spieler-Anleitung anzeigen
/rules, /regeln   - Server-Regeln anzeigen
/morphadmin        reload | save | setmode <RANDOM|KILL_UNLOCK> | give <Spieler> <Mob>
                    | reroll <Spieler> | reset <Spieler>   (Permission: morphcraft.admin)

DIE BEIDEN "REGLER" IN CONFIG.YML
------------------------------------
- random-mode.max-mob-intensity: steuert, WELCHE Mobs im RANDOM-Modus ueberhaupt moeglich
  sind (LOW = nur harmlose Mobs, ... EXTREME = auch Warden/Wither moeglich, falls dort
  zusaetzlich enabled: true gesetzt ist). Niedrige Stufen sind bei jeder Einstellung
  immer mit dabei.
- abilities.power-multiplier: steuert, WIE STARK die Faehigkeiten wirken (Cooldowns,
  Attribut-Boni, Effekt-Amplifier) - gilt fuer RANDOM und KILL_UNLOCK gleichermassen.

ABHAENGIGKEITEN
------------------
- LibsDisguises (zwingend, "depend" in plugin.yml) inkl. PacketEvents
- LuckPerms (optional, wird automatisch erkannt - normale Bukkit-Permissions
  funktionieren aber auch ohne LuckPerms ganz normal)
- PlaceholderAPI (optional, aktiviert %morphcraft_*%-Platzhalter automatisch, falls installiert)

Bei Fragen/Problemen: zuerst server.log auf Warnungen von MorphCraft pruefen,
insbesondere zur PacketEvents-/Serverversions-Kompatibilitaet.

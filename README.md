# MorphCraft

Serverseitiges Morph-Plugin für Minecraft/Paper **26.2 und 26.3** — Autor: **SampleCraft**

Verwandelt Spieler rein per Packet-Verkleidung (LibsDisguises + PacketEvents) in Mobs.
**Kein Client-Mod nötig** — ein normaler Vanilla-Client reicht.

## Bauen

Voraussetzung: **Java 25**. Beim ersten Lauf lädt der Gradle Wrapper die passende Gradle-Version
sowie Paper API und die Plugin-Abhängigkeiten aus den konfigurierten Repositories herunter.

Standardmäßig wird gegen Paper 26.3 gebaut. Beide Ziele lassen sich gezielt testen:

```bash
./gradlew clean test build -PpaperVersion=26.2
./gradlew clean test build -PpaperVersion=26.3
```

Unter Windows kannst du `./gradlew` durch `gradlew.bat` ersetzen. Die jeweiligen JARs liegen
unter `build/libs/`, zum Beispiel `MorphCraft-1.0.0-paper-26.2.jar`. GitHub Actions baut und
testet beide Paper-Versionen bei jedem Push und Pull Request. Ein `v*`-Tag baut beide Varianten erneut und hängt die getesteten JARs automatisch an den GitHub Release an.

## Installation auf dem Server

1. **Abhängigkeiten zuerst installieren** (in dieser Reihenfolge):
   - [PacketEvents](https://modrinth.com/plugin/packetevents)
   - [LibsDisguises](https://www.spigotmc.org/resources/libs-disguises-free.81/) (zwingend erforderlich)
   - optional: [LuckPerms](https://luckperms.net/) — wird automatisch erkannt, ist aber nicht nötig
   - optional: [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/) — aktiviert `%morphcraft_*%`
2. Das passende `MorphCraft-1.0.0-paper-26.2.jar` oder `MorphCraft-1.0.0-paper-26.3.jar` in den `plugins`-Ordner legen.
3. Server (neu)starten. Beim ersten Start werden `config.yml`, `spieler.yml`, `messages_de.yml`,
   `messages_en.yml`, `tutorial.yml`, `rules.yml` und `readme.txt` automatisch angelegt.
4. `config.yml` nach Wunsch anpassen — **jede Änderung an diesen Dateien wird automatisch sofort
   neu eingelesen**, ein Neustart oder `/morphadmin reload` ist danach nicht mehr nötig.

## Wichtigste Befehle

| Befehl | Beschreibung | Permission |
|---|---|---|
| `/morph [mob]` | Verwandeln (RANDOM-Modus ohne Argument) | `morphcraft.use` |
| `/unmorph` | Verkleidung beenden | `morphcraft.use` |
| `/morphmenu` | Auswahl-GUI | `morphcraft.use` |
| `/readme`, `/tutorial` | Spieler-Anleitung (aus `tutorial.yml`) | - |
| `/rules`, `/regeln` | Server-Regeln (aus `rules.yml`) | - |
| `/morphadmin reload\|save\|setmode\|give\|reroll\|reset` | Admin-Befehle | `morphcraft.admin` |
| `/morphadmin allmobs [Spieler]` | Schaltet testweise ALLE Mobs frei (Toggle), unabhängig vom Server-Modus - beim erneuten Ausführen gilt wieder exakt der vorherige Freischalt-/Zuweisungsstand | `morphcraft.admin` **+** `morphcraft.admin.allmobs` |

## Die zwei Modi + zwei Regler

- **Modus** (`mode` in `config.yml`, oder `/morphadmin setmode`): `RANDOM` (ein zufällig
  zugewiesenes Mob) oder `KILL_UNLOCK` (Freischaltung durch Töten).
- **`random-mode.max-mob-intensity`**: steuert, *welche* Mobs im RANDOM-Modus überhaupt möglich
  sind (LOW…EXTREME). Niedrige Stufen sind immer mit dabei, ein höherer Wert fügt nur weitere,
  stärkere Möglichkeiten hinzu.
- **`abilities.power-multiplier`**: steuert, *wie stark* Fähigkeiten wirken — gilt für beide Modi.

## Projektstruktur

```
src/main/java/net/samplecraft/morphcraft/
├── MorphCraft.java              Hauptklasse
├── commands/                    /morph, /unmorph, /morphmenu, /morphadmin, /readme, /rules
├── config/                      ConfigManager, MorphMode
├── data/                        spieler.yml-Persistenz
├── disguise/                    LibsDisguises-Anbindung, Fähigkeiten-Registry, Nametag
├── gui/                         Morph-Auswahlmenü
├── integration/                 LuckPerms-Erkennung, PlaceholderAPI-Expansion
├── listeners/                   Join/Quit/Death/Combat/Ability-Trigger
└── util/                        Nachrichten (MiniMessage), Datei-Überwachung (Auto-Reload)
```

## Bekannte Grenzen

- Die eigene Ego-Perspektive (1st Person) zeigt weiterhin den normalen Spieler-Arm — das ist ohne
  Client-Mod technisch nicht möglich. Andere Spieler sehen die Verkleidung ganz normal.
- Echtes Spinnen-Wandklettern ist serverseitig nicht sauber simulierbar (siehe Kommentar in
  `MobProfileRegistry`) — Spinnen bekommen stattdessen eine Netz-Schuss-Fähigkeit.
- Kein Live-Countdown während eine Fähigkeit auflädt (nur reaktive Actionbar-Meldung beim
  nächsten Versuch, wie lange noch zu warten ist).
- Bedrock/Geyser-Kompatibilität ist nicht 100 % garantiert getestet — die Verkleidung sollte über
  Geysers Entity-Übersetzung grundsätzlich sichtbar sein, Selfview-Tricks sind aber tendenziell
  weniger zuverlässig als bei echten Java-Clients.

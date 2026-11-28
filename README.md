# Home Deluxe – Sweet Home 3D mit schnellerem Grundriss-Zeichnen

Angepasste Version von [Sweet Home 3D](https://www.sweethome3d.com) 7.6.1 (Open Source, GPL).
Ziel: ausgemessene Wohnungen schnell und maßgenau abzeichnen.

## Starten

Doppelklick auf **`HomeDeluxe.bat`**.
Erwartet das fertige Programm in `app` und ein JDK 17 in `tools` (siehe „Bauen“).

## Neue Funktionen

### Wände per Direkteingabe

1. Wand-Werkzeug wählen und auf die Startecke klicken.
2. Die Maus in die gewünschte Richtung halten und die Länge tippen (z. B. `420`).
3. **Enter**: Die Wand ist fertig, und die nächste beginnt direkt.
4. Trifft eine Wand auf den Anfang, schließt sich der Grundriss automatisch.

| Taste | Wirkung |
|---|---|
| Zahl tippen | Länge eingeben (Rechnen geht auch, z. B. `420-12`) |
| Enter / Klick | Wand übernehmen |
| Esc | Getippte Zahl verwerfen |
| Esc (2×) | Zeichnen beenden |

### Rechteckige Räume mit Wänden

Die eingegebenen Maße sind die **Innenmaße** des Zimmers. Die Wände werden außen herum gebaut.

- **Maus:** Im Raum-Werkzeug ein Rechteck aufziehen. Breite, Tiefe und Fläche werden angezeigt.
- **Tastatur:** Auf die Ecke klicken, die Maus in die Richtung halten, Breite tippen, **Tab**, Tiefe tippen, **Enter**.
- **Strg** beim Klicken gedrückt halten: Es entsteht nur der Raum, ohne Wände.
- Nächstes Zimmer an der Außenecke einer bestehenden Wand ansetzen: Die gemeinsame Wand wird nicht doppelt gebaut.
- **Strg+Z** entfernt Raum und Wände in einem Schritt.

Das klassische Zeichnen von Räumen Punkt für Punkt funktioniert weiterhin.

### Wandlängen anzeigen

- **Hovern:** Steht die Maus über einer Wand, wird ihre Länge als Maßlinie angezeigt (in Auswahlfarbe).
- **Taste L** (im Plan): Längen aller Wände ein- oder ausblenden.

Angezeigt wird die Länge der Wandmittellinie, bei Rundwänden die Bogenlänge. Die Maße sind nur eine Anzeige: Sie werden weder gespeichert noch gedruckt.

## Ordner

| Ordner | Inhalt |
|---|---|
| `src\SweetHome3D-7.6.1-src\src\` | Java-Quellcode inkl. Änderungen (Dateien in ISO-8859-1 kodiert!) |
| `patches\` | Patch-Skript und Tests (`QuickDrawingCheck.java`, `RenderPlanCheck.java` für die Plan-Darstellung) |
| `app\` | Fertiges Programm (nicht im Repository, entsteht beim Bauen) |
| `tools\` | JDK 17 und Apache Ant (nicht im Repository) |

## Bauen

Im Repository liegt nur der Java-Quellcode. Build-Skript und Bibliotheken kommen aus dem Original:

1. [Sweet Home 3D 7.6.1 Quellcode](https://sourceforge.net/projects/sweethome3d/files/SweetHome3D-source/) (`SweetHome3D-7.6.1-src.zip`) herunterladen und nach `src\` entpacken.
2. Den Ordner `src\SweetHome3D-7.6.1-src\src\` aus diesem Repository darüberkopieren (bzw. per `git checkout .` wiederherstellen).
3. JDK 17 und [Apache Ant](https://ant.apache.org/) nach `tools\` legen (oder vorhandene Installationen nutzen).
4. In Git Bash:

```bash
cd src/SweetHome3D-7.6.1-src
export JAVA_HOME="$PWD/../../tools/jdk-17.0.21.1+2"
export PATH="$JAVA_HOME/bin:$PATH"
../../tools/apache-ant-1.10.18/bin/ant jarExecutable
mkdir -p ../../app && cp install/SweetHome3D-7.6.1.jar ../../app/SweetHome3D-HomeDeluxe.jar
```

## Geänderte Dateien

- `viewcontroller/PlanController.java`: Direkteingabe und Rechteckräume
- `swing/PlanComponent.java`: Zahleneingabe startet die Direkteingabe, Wandlängen beim Hovern und per Taste L
- `swing/package*.properties`: Beschriftungen „Breite“ und „Tiefe“
- `SweetHome3DBootstrap.java`: Absturz beim Start behoben (fehlendes Paket `com.sm.sweethome3d`)

## Lizenz

Sweet Home 3D © eTeks, veröffentlicht unter der GNU General Public License Version 2.
Home Deluxe ist eine abgeleitete Version und steht ebenfalls unter der GPL v2 (siehe `LICENSE`).
Lizenzen der enthaltenen Fremdbibliotheken und Modelle: `src/SweetHome3D-7.6.1-src/THIRDPARTY-LICENSE-*`.

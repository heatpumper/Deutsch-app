# Deutsch-App

Android-App zum Üben des Grundwortschatzes: Die App spricht Wörter vor, das Kind schreibt sie auf Papier, ein
Erwachsener kontrolliert. Ein Karteikasten bestimmt, wann welches Wort wieder drankommt.

## Ablauf

1. **Einmalig:** Ein Erwachsener legt eine PIN fest (4 bis 8 Ziffern).
2. Das Kind wählt eine Liste und tippt auf **Diktat starten**. Die App wählt zufällig Wörter aus (Standard: 7) und
   spricht sie. Die Wörter werden dabei nicht angezeigt; der große Knopf wiederholt das Wort.
3. Das Kind zeigt sein Blatt einem Erwachsenen. Dieser gibt die **PIN** ein und tippt die **falsch** geschriebenen Wörter an.
4. Richtige Wörter rücken eine Stufe weiter, falsche gehen zurück auf Stufe 0.

Ein angefangenes Diktat bleibt gespeichert, bis es ausgewertet ist, auch nach einem Neustart der App.

| Stufe | 0 | 1 | 2 | 3 | 4 | 5 | 6 |
|---|---|---|---|---|---|---|---|
| wieder dran nach | sofort | 1 Tag | 3 Tagen | 7 Tagen | 14 Tagen | 30 Tagen | 60 Tagen |

Die Tage stehen in `INTERVAL_DAYS` in `app/src/main/java/com/heatpumper/deutschapp/domain/Leitner.kt`.
Fällige Wiederholungen haben Vorrang, aufgefüllt wird mit neuen Wörtern. Der Lernstand ist je Liste getrennt.

**Einstellungen** (Zahnrad, mit PIN): Wörter pro Diktat, PIN ändern, Stimme testen, Links zu den amtlichen Listen, neueste Version.

**PIN vergessen?** Sie lässt sich nicht auslesen. Nur *Android-Einstellungen → Apps → Deutsch-App → Speicherinhalt
löschen* hilft; dabei geht auch der Lernstand verloren. Nach 5 falschen Eingaben ist die Eingabe 1 Minute gesperrt.

## Wortlisten

Amtliche Listen des LehrplanPLUS Grundschule (Bayern):
[Klasse 1 und 2](https://www.lehrplanplus.bayern.de/fm/71/5_Grundwortschatz%201_2.pdf) (278 Wörter) und
[Klasse 3 und 4](https://www.lehrplanplus.bayern.de/fm/71/6_Grundwortschatz%203_4.pdf) (322 Wörter).
Jede Wortform zählt als eigenes Wort („Apfel – Äpfel“ = zwei Wörter), doppelte Nennungen je Liste entfallen.

Neu erzeugen: `python3 tools/wortlisten.py <PDF 1/2> <PDF 3/4>` schreibt nach `app/src/main/assets/`.
In `hinweise.txt` stehen selbst formulierte Beispielsätze für Wörter, die allein gehört nicht eindeutig sind
(z. B. „Laib“, „seit“, „Meer“). Die App spricht sie nach dem Wort.

## Sprachausgabe

Die App nutzt die Sprachausgabe von Android und braucht selbst keinen Internetzugriff. Fehlt die deutsche Stimme,
weist die App darauf hin und führt zur Installation.

## Bauen und Installieren

Wie bei der NewsApp baut GitHub Actions (`.github/workflows/android.yml`) bei jedem Push auf `main` eine signierte APK
und veröffentlicht sie als Release:
<https://github.com/heatpumper/Deutsch-app/releases/latest/download/deutsch-app.apk>

Dafür einmalig unter *Settings → Secrets and variables → Actions* anlegen (Schlüssel erzeugen: README der NewsApp, Teil 3):

| Secret | Wert |
|---|---|
| `DEUTSCHAPP_KEYSTORE_BASE64` | Schlüsseldatei (`.pfx` oder `.jks`) als Base64 |
| `DEUTSCHAPP_KEYSTORE_PASSWORD` | Passwort der Schlüsseldatei |

Immer denselben Schlüssel verwenden, sonst lassen sich Updates nicht installieren. Ohne die Secrets wird gebaut und
getestet, aber kein Release erstellt.

Lokal: `./gradlew testDebugUnitTest assembleDebug`. Der Ablauftest legt Bildschirmfotos in `app/build/screenshots` ab.

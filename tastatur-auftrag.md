# Auftrag: Eigene Tastatur mit KI

Bau mir eine eigene Android-Tastatur. Sie soll sich frei gestalten lassen und eine KI haben, die erkennt, was ich schreiben will und was in ein Feld gehört.

Sie kommt **in meine App „Design-Wechsel“** (`com.designwechsel.app`, siehe Memory `design-wechsel-app.md`) als eigener Tastatur-Dienst (InputMethodService). Dann nutzt sie denselben freien Editor und dieselben Einstellungen im iOS-Stil wie der Launcher (siehe `launcher-auftrag.md` im selben Ordner auf GitHub). Falls das technisch schlecht geht, darfst du sie als eigene App bauen, aber mit gleichem Aussehen.

## 1. Frei einstellbar, wie beim Launcher
Kein fester Look. Mit dem gleichen Editor lässt sich alles ändern, mit Live-Vorschau:

- **Tasten:** Größe, Höhe, Abstand, Form (eckig, rund, Pille), Rand, Schatten, Glas-Stärke, Durchsichtigkeit (0–100 %).
  - Jede Taste oder Tastengruppe lässt sich einzeln gestalten, zum Beispiel Leertaste, Enter, Buchstaben, Zahlen.
  - Verläufe in Farbe und Durchsichtigkeit.
- **Schrift:** Art, Dicke, Größe und Farbe der Beschriftung.
- **Hintergrund:** Farbe, Verlauf, Bild oder durchsichtig (Liquid Glass).
- **Aufbau:**
  - Tastatur höher oder niedriger ziehen.
  - Einhand-Modus links und rechts, schwebende Tastatur zum Verschieben.
  - Zahlenreihe ein und aus.
  - Tasten verschieben oder eigene Tasten hinzufügen, zum Beispiel für Emojis, Sätze oder Zeichen.
- **Gefühl:** Vibration, Ton und Tasten-Popup jeweils ein und aus, mit Stärke-Regler.
- **Designs:** speichern und durchwischen. Auf Wunsch passt die Tastatur automatisch zum aktuellen Launcher-Design.
- **Einfach erreichbar:** höchstens 2 Tipps bis zu jeder Änderung. Ein Zahnrad-Knopf in der Tastatur öffnet direkt den Editor.

## 2. KI: erkennen, was ich schreiben will
- **Wortvorschläge** in einer Leiste über den Tasten, passend zum Satz.
- **Automatische Korrektur** von Tippfehlern (abschaltbar), mit Rückgängig per Tipp.
- **Satz zu Ende schreiben:** grauer Vorschlag, mit einem Wisch übernehmen.
- **Lernt mit:** merkt sich meine Wörter, Namen und Schreibweise.
- **Wischen zum Schreiben:** über die Buchstaben wischen statt tippen.
- **Sprachen:** Deutsch und Englisch, die Tastatur erkennt selbst, welche ich gerade schreibe.

## 3. KI: erkennen, was ich eintragen muss
- Die Tastatur erkennt die Art des Feldes (E-Mail, Telefon, Adresse, Name, Zahl, Datum, Suche, Passwort) und zeigt passend die richtige Tastatur und Vorschläge.
- **Meine Daten:** In den Einstellungen kann ich meinen Namen, meine E-Mail, Adresse und Telefonnummer speichern. Sie werden mit einem Tipp eingefügt. Das bleibt nur auf dem Handy.
- Auf Wunsch den Text aus der Zwischenablage vorschlagen, zum Beispiel einen Code aus einer SMS.

## 4. Datenschutz und Sicherheit (wichtig)
- Die KI läuft **standardmäßig nur auf dem Handy, ohne Internet**. Kein Getipptes verlässt das Handy.
- **In Passwort-Feldern und Feldern mit „kein Lernen“** (z. B. Inkognito): keine Vorschläge, kein Lernen, nichts speichern.
- **Optional, standardmäßig aus:** eine „Schlaue KI“ über die Claude-API (Modell `claude-haiku-5-5`, weil es schnell ist), zum Beispiel für „Text umformulieren“ oder „Antwort vorschlagen“.
  - Die wird nur benutzt, wenn ich ausdrücklich einen Knopf drücke.
  - Nie in Passwort-Feldern.
  - Den API-Schlüssel trage ich selbst ein, er wird verschlüsselt gespeichert.
  - Sag mir vorher, was das ungefähr kostet.
- Ein Knopf „Gelerntes löschen“ in den Einstellungen.

## 5. Einrichten
Nach der Installation führt mich die App in 2 Schritten durch: Tastatur in Android aktivieren und als Standard auswählen.

## 6. Vorgehen und Testen
- Ruhig in Schritten: zuerst die Tastatur mit Aussehen-Editor und Wortvorschlägen, dann Korrektur und Wischen, dann die Feld-Erkennung, zuletzt die optionale Schlaue KI.
- Jeden Schritt erst im Emulator testen, dann per USB aufs Handy installieren und mir Screenshots zeigen.
- Der Launcher und meine Einstellungen dürfen dabei nicht kaputtgehen.

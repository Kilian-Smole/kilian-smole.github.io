# Glas-Tastatur

Eigene Android-Tastatur. Sie lässt sich frei gestalten und hat eine KI, die nur auf dem Handy läuft.

## Installieren

1. `Glas-Tastatur.apk` aufs Handy laden und öffnen. Android fragt einmal, ob Apps aus dieser Quelle installiert werden dürfen.
2. App „Glas-Tastatur“ öffnen und die 2 Schritte oben abhaken: Tastatur einschalten, dann als Tastatur auswählen.

## Was sie kann

- **Freier Editor:** Ein Tipp auf ⚙ in der Tastatur öffnet ihn. Dort tippst du auf das Teil, das du ändern willst: Hintergrund, Vorschlagsleiste, Buchstaben, Sondertasten, Leertaste, Enter oder eine einzelne Taste („Nur diese Taste ändern“).
  - **Farbe:** freie Farbe, Durchsichtigkeit, Verlauf in eine zweite Farbe mit eigener Durchsichtigkeit und Richtung.
  - **Glas:** Glas-Stärke und Durchsichtigkeit.
  - **Form:** Ecken-Rundung, Rand-Dicke, Randfarbe.
  - **Schrift:** Schriftart, Größe, Dicke, Schräge, Breite, Farbe.
  - **Effekte:** Schatten, Leuchten.
  - **Aufbau:** Höhe (auch per Ziehen am blauen Strich), Abstände, Zahlenreihe, Einhand-Modus, Tasten-Popup.
  - Dazu Rückgängig/Wiederherstellen, Stil kopieren/einfügen, Zurücksetzen, beliebig viele gespeicherte Designs zum Durchwischen.
- **KI auf dem Handy, ohne Internet:**
  - Wortvorschläge, automatische Korrektur (⌫ macht sie rückgängig), richtige Großschreibung von Nomen („haus“ → „Haus“), „schoen“ → „schön“.
  - Nächstes Wort und Satz weiterschreiben aus dem, was du oft schreibst.
  - Wischen zum Schreiben.
  - Erkennt automatisch, ob du Deutsch oder Englisch schreibst.
- **Felder erkennen:** E-Mail-, Telefon-, Zahlen-, Passwort-, Name-, Adress- und PLZ-Felder. Passend dazu kommen die richtigen Tasten und deine gespeicherten Daten als Vorschlag. Kopierter Text oder ein Code erscheint 2 Minuten lang oben.
- **Datenschutz:** Die App hat keine Internet-Berechtigung. In Passwort-Feldern gibt es keine Vorschläge und kein Lernen.

## Bauen

```
ANDROID_HOME=/pfad/zum/sdk gradle assembleRelease   # mit TASTATUR_KEYSTORE / TASTATUR_KEYSTORE_PW zum Signieren
gradle testDebugUnitTest                              # Tests (Robolectric), Bilder landen in app/build/screens
```

Wörterbücher: [FrequencyWords](https://github.com/hermitdave/FrequencyWords) von Hermit Dave (CC BY-SA 4.0) und [german-nouns](https://github.com/gambolputty/german-nouns) (CC BY-SA 4.0) für die Großschreibung der Nomen.

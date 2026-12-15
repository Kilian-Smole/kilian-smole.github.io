# Glas-Tastatur

Eigene Android-Tastatur. Sie lässt sich frei gestalten und hat eine KI, die nur auf dem Handy läuft.

## Installieren

1. `Glas-Tastatur.apk` aufs Handy laden und öffnen. Android fragt einmal, ob Apps aus dieser Quelle installiert werden dürfen.
2. App „Glas-Tastatur“ öffnen und die 2 Schritte oben abhaken: Tastatur einschalten, dann als Tastatur auswählen.

## Was sie kann

- **44 Designs zum Antippen** in der Galerie auf der Startseite, z.B. Schreibmaschine, Neon, Galaxie, Lava, Retro-Game, Gold, Regenbogen (jede Taste eine eigene Farbe), Rot-Schwarz, Matrix, Vaporwave, Comic, Synthwave, Kirschblüte, Gewitter. Alle sind nur Startpunkte und lassen sich frei ändern.
- **Reiter „Schnell“:** Tastenfarbe, Schriftfarbe, Hintergrund, Akzent, Auswahlfarbe beim langen Drücken, Durchsichtigkeit, Glas, Form, Schrift, Leuchten, Höhe und Abstand für die ganze Tastatur auf einmal.

- **Freier Editor:** Ein Tipp auf ⚙ in der Tastatur öffnet ihn. Dort tippst du auf das Teil, das du ändern willst: Hintergrund, Vorschlagsleiste, Buchstaben, Sondertasten, Leertaste, Enter oder eine einzelne Taste („Nur diese Taste ändern“).
  - **Farbe:** freie Farbe, Durchsichtigkeit, Verlauf in eine zweite Farbe mit eigener Durchsichtigkeit und Richtung.
  - **Glas:** Glas-Stärke und Durchsichtigkeit.
  - **Form:** Ecken-Rundung, Rand-Dicke, Randfarbe, Rand-Verlauf (z.B. Chrom).
  - **Schrift:** 11 Schriftarten (u.a. Schreibmaschine, Pixel, Handschrift, Plakat, Zukunft), Größe, Dicke, Schräge, Breite, Farbe.
  - **Zeichen:** Jede Taste auf jeder Seite (Buchstaben, Zahlen & Zeichen, Zeichen 2, Ziffernblock, Telefon, Emojis): Beschriftung, was sie tippt (auch ganze Wörter), Breite, Größe, Höhe der Reihe oder ganz ausblenden. Die ausgewählte Taste lässt sich in der Vorschau auch direkt mit dem Finger größer/kleiner ziehen. Ganze Reihen umschreiben, eigene Reihe oben, Anordnung (QWERTZ, QWERTY, AZERTY …), IMMER GROSS / immer klein, Symbole gezeichnet oder als Text, Emoji-Taste und Werkzeugleiste an/aus.
  - **Effekte:** Schatten, Leuchten.
  - **Aufbau:** Höhe (auch per Ziehen am blauen Strich), Abstände, Zahlenreihe, Einhand-Modus, Tasten-Popup.
  - Dazu Rückgängig/Wiederherstellen, Stil kopieren/einfügen, Zurücksetzen, beliebig viele gespeicherte Designs zum Durchwischen.
- **KI auf dem Handy, ohne Internet:**
  - Erkennt zusammengesetzte Wörter („rechtschreibfehler“ → „Rechtschreibfehler“, auch mit Tippfehler), korrigiert bis zu 2 Fehler pro Wort, kennt Nachbartasten und typische Verwechslungen (ie/ei, dt/t, ss/ß, doppelte Buchstaben).
  - Großschreibung aus dem deutschen Hunspell-Wörterbuch (igerman98, GPL): „wenn“ bleibt klein, „Haus“ wird groß.
  - Wortvorschläge, automatische Korrektur (⌫ macht sie rückgängig), ß über langes Drücken auf s, richtige Großschreibung von Nomen („haus“ → „Haus“), „schoen“ → „schön“.
  - Nächstes Wort und Satz weiterschreiben aus dem, was du oft schreibst.
  - Wischen zum Schreiben.
  - 21 Sprachen: Deutsch, Englisch, Französisch, Spanisch, Italienisch, Türkisch, Niederländisch, Portugiesisch, Polnisch, Schwedisch, Dänisch, Norwegisch, Finnisch, Tschechisch, Kroatisch, Rumänisch, Ungarisch, Russisch, Ukrainisch, Griechisch, Arabisch. Jede mit eigener Tastenbelegung. Mehrere gleichzeitig einschalten, die KI erkennt, welche du gerade schreibst; 🌐 wechselt.
- **Emojis, Werkzeugleiste:** Emoji-Seite mit 8 Kategorien. Oben: Einfügen, Emojis, Mikrofon (Spracheingabe des Handys), Einhand.
- **Felder erkennen:** E-Mail-, Telefon-, Zahlen-, Passwort-, Name-, Adress- und PLZ-Felder. Passend dazu kommen die richtigen Tasten und deine gespeicherten Daten als Vorschlag. Kopierter Text oder ein Code erscheint 2 Minuten lang oben.
- **Datenschutz:** Die App hat keine Internet-Berechtigung. In Passwort-Feldern gibt es keine Vorschläge und kein Lernen.

## Bauen

```
ANDROID_HOME=/pfad/zum/sdk gradle assembleRelease   # mit TASTATUR_KEYSTORE / TASTATUR_KEYSTORE_PW zum Signieren
gradle testDebugUnitTest                              # Tests (Robolectric), Bilder landen in app/build/screens
```

Schriften: Special Elite (Apache 2.0), Press Start 2P, Pacifico, Bebas Neue, Orbitron, Fredoka (alle SIL Open Font License).

Wörterbücher: [FrequencyWords](https://github.com/hermitdave/FrequencyWords) von Hermit Dave (CC BY-SA 4.0) und [german-nouns](https://github.com/gambolputty/german-nouns) (CC BY-SA 4.0) für die Großschreibung der Nomen.

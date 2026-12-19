# Auftrag für die PC-Session: Design-Wechsel auf 6.0 bringen

Kilians Handy hat Design-Start **5.6**, von dir (PC) gebaut und per USB installiert, mit deinem Schlüssel.
In der Cloud sind 5.7 bis 6.0 fertig geworden. Cloud-Dateien lassen sich nicht drüber installieren
(anderer Schlüssel). Deshalb bitte du:

1. Code holen (eigene ungespeicherte Änderungen vorher committen oder stashen, nichts wegwerfen):
   ```
   cd C:\Users\kilian\design-wechsel
   git fetch origin claude/tastatur-im-launcher
   git merge origin/claude/tastatur-im-launcher
   ```
   Lies danach `WEITERARBEITEN.md`, dort steht alles Neue.
2. Bauen und testen: `gradlew testDebugUnitTest assembleDebug` (16 Tests sollen grün sein).
   Neue Abhängigkeit: `play-services-mlkit-subject-segmentation` (lädt Gradle von Google).
3. Per USB **drüber installieren, NICHT deinstallieren** (`adb install -r …`), damit alle
   Einstellungen, Designs und die Tastatur bleiben. Danach muss in App-Info **6.0** stehen.
4. Ausprobieren und Kilian Screenshots zeigen:
   - Sperr-Ansicht-Einstellungen → „✂️ Motiv ausschneiden“ mit einem seiner eigenen Bilder
     (Motiv wird automatisch erkannt, mit dem Finger nachbessern) → „👀 Vorschau ansehen“:
     die Uhr liegt hinter dem Motiv.
   - Design → „Bilder, Sichern …“ → „💾 Sichern“ einmal ausführen. Ab 5.8 ist die Tastatur mit drin.
5. Danach den Branch in `main` übernehmen und hochladen.

Was neu ist:
- **5.7:** „Uhr hinter dem Motiv“ bei jedem Bild (`FreistellenActivity`), auch für die Startbildschirm-Uhr.
- **5.8:** Die Sicherung nimmt auch Tastatur-Designs, gelernte Wörter, ausgeschnittene Motive und Widget-Bilder mit.

- **5.9:** Übersichtlicher Bearbeiten-Modus (＋ Hinzufügen / Fertig, vier große Knöpfe), Symbolpakete, Schnellaktionen beim langen Drücken, rote Mitteilungs-Punkte, schlaue Suche mit Taschenrechner, Doppeltippen (z. B. Taschenlampe). Bitte den Bearbeiten-Modus auf dem Handy ansehen und Screenshot zeigen.
- **6.0:** Neue Seite „Extras“ (Bildschirmzeit, Fokus-/Schul-Modus, Apps mit Fingerabdruck sperren, Gesten + Zeichen-Gesten, Designs nach Tageszeit, eigenes Video als Hintergrund, Kontrollzentrum in allen Apps). Bitte auf dem Handy:
  1. Extras öffnen und die Erlaubnisse geben (Nutzungsdaten für die Bildschirmzeit, „Über anderen Apps einblenden“ für das Kontrollzentrum in allen Apps).
  2. „Kontrollzentrum in allen Apps“ einschalten, in einer App unter der Statusleiste rechts nach unten wischen und prüfen, dass es aufgeht und man danach wieder in der App landet.
  3. Ein Video als Hintergrund wählen und prüfen, dass es läuft.
  4. Screenshots von Extras, Bildschirmzeit oben in der App-Liste und dem Kontrollzentrum zeigen.

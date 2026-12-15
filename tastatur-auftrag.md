# Auftrag: Glas-Tastatur in den Launcher „Design-Wechsel“ einbauen

Projekt: `C:\Users\kilian\design-wechsel` (Paket `com.designwechsel.app`).

## Woher der Code kommt

Die fertige Tastatur (Version 3.0) liegt hier:

- Repo: `https://github.com/kilian-smole/kilian-smole.github.io`
- Branch: `claude/relaxed-allen-j1yabm`
- Ordner: `tastatur-app/` (Android-Projekt in reinem Java, ohne fremde Bibliotheken)
  - Code: `tastatur-app/app/src/main/java/com/designwechsel/tastatur/`
  - Wörterbücher und Schriften: `tastatur-app/app/src/main/assets/` (`words_*.txt`, `fonts/`)
  - Tastatur-Beschreibung: `tastatur-app/app/src/main/res/xml/method.xml`
  - Manifest-Einträge: `tastatur-app/app/src/main/AndroidManifest.xml`
  - Tests: `tastatur-app/app/src/test/java/com/designwechsel/tastatur/TastaturTest.java`
  - Anleitung und Lizenzen: `tastatur-app/README.md`

Zum Holen: `git clone -b claude/relaxed-allen-j1yabm https://github.com/kilian-smole/kilian-smole.github.io.git`

## Was gemacht werden soll

1. **Eine App statt zwei:** Die Tastatur wird Teil des Launchers. Paket `com.designwechsel.tastatur` als eigenes Paket in den Launcher kopieren, **ohne den Code umzuschreiben**:
   - Java-Dateien
   - Assets (`words_*.txt`, `fonts/`)
   - `res/xml/method.xml`
2. **Manifest des Launchers ergänzen:**
   - den `InputMethodService` (`GlasIME`) mit `android.permission.BIND_INPUT_METHOD` und dem `meta-data` auf `@xml/method`
   - die Einstellungs-Activity der Tastatur (`SettingsActivity`)

   Die Einträge 1:1 aus dem Manifest der Tastatur übernehmen. Die Tastatur bekommt **keine** Internet-Berechtigung, alles bleibt auf dem Handy.
3. **Im Launcher erreichbar machen:**
   - In den Launcher-Einstellungen einen neuen Bereich **„Tastatur“** anlegen, im gleichen iOS-Stil wie der Rest.
   - Ein Tipp öffnet die Tastatur-Einstellungen (Designs, Editor, Sprachen, KI).
   - Darüber zwei Knöpfe: „Tastatur einschalten“ (öffnet die Android-Tastatur-Einstellungen) und „Als Standard wählen“ (Tastatur-Auswahl von Android).
4. **Gleiches Design:** Optional ein Schalter „Tastatur passt sich dem Launcher-Design an“. Er übernimmt Akzentfarbe und Glas-Stärke des aktuellen Launcher-Designs in das Tastatur-Design. Er ist aus, wenn nichts dazu passt.
5. **Nichts kaputt machen:** Der Launcher und alle meine Launcher-Einstellungen bleiben wie sie sind. Die Tastatur hat in ihren Einstellungen eigene Namen (`SharedPreferences` der Tastatur), dabei darf nichts mit dem Launcher zusammenstoßen.
6. **Bauen und testen:**
   - Die Tests der Tastatur mit in das Launcher-Projekt nehmen (Robolectric) und laufen lassen.
   - Dann im Emulator prüfen: Tastatur einschalten, in einem Textfeld tippen, Design wechseln.
   - Danach per USB aufs Handy installieren und mir Screenshots zeigen.
7. **Danach:** Mir sagen, dass ich die einzelne App „Glas-Tastatur“ deinstallieren kann, sonst habe ich zwei gleiche Tastaturen. Meine Tastatur-Designs aus der einzelnen App werden dabei nicht übernommen, weil es eine andere App ist. Das ausgesuchte Design „Rot-Schwarz 1“ ist aber schon als Vorlage eingebaut. Es soll beim ersten Start im Launcher automatisch eingeschaltet sein, wie in `Store.addChosenDesign`.

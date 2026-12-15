# Auftrag: Launcher „Design-Wechsel“ komplett überarbeiten

Gemeint ist meine Android-App **„Design-Wechsel“** (Paket `com.designwechsel.app`, zuletzt v4.9). Den Ordner und den Stand findest du in deinem Memory (`design-wechsel-app.md`).

## 1. Ziel
Keine festen Vorlagen mehr. **Jedes Element** auf Sperr-Ansicht und Startbildschirm lässt sich frei gestalten: Uhr, Datum, Benachrichtigungen, Widgets, App-Symbole, Dock, Ordner, Suchleiste, Knöpfe, Hintergrund, App-Liste und die Einstellungsseiten selbst. Die bisherigen Designs bleiben nur als Startpunkt.

## 2. Freier Editor für jedes Element
Gleiche Bedienung überall, jede Änderung sofort live sichtbar.

- **Größe und Form:**
  - Jedes Element hat Anfasser, um es länger, breiter, höher oder schmaler zu ziehen.
  - Verschieben und drehen frei mit dem Finger.
  - Ecken-Rundung, Abstände, Ausrichtung und Raster sind einstellbar. Raster lassen sich auch abschalten, für freie Platzierung.
- **Jeder Teil einzeln:**
  - Antippen wählt einen Teil aus, zum Beispiel eine Ziffer, den Doppelpunkt, den Rahmen eines Widgets, ein Symbol oder einen Text.
  - Jeder Teil bekommt seine eigene Farbe, Durchsichtigkeit (0–100 %) und Glas-Stärke.
  - Ein Teil kann also durchsichtig sein und ein anderer nicht.
- **Verläufe:** Farbe und Durchsichtigkeit können fließend ineinander übergehen. Richtung und Stärke sind frei wählbar.
- **Schrift:** Art, Dicke, Größe, Schräge, Stauchen und Strecken, Zeichenabstand.
- **Effekte:** Rand, Leuchten, Schatten, Schimmer, Spiegelung und Unschärfe, jeweils mit Regler.
- **Ebenen:** festlegen, was vor oder hinter etwas anderem liegt, ein- und ausblenden, sperren.
- **Werkzeuge:** Rückgängig und Wiederherstellen, Kopieren und Einfügen von Stilen zwischen Elementen, eigene Elemente als Vorlage speichern.

## 3. Einstellungen im iOS-Stil
Vorbild ist die iOS-Seite „Hintergrundbild“:

- Heller, ruhiger Hintergrund, oben ein Zurück-Knopf und ein Titel in der Mitte.
- Eine große, abgerundete weiße Karte „Aktuell“ mit zwei Live-Vorschauen nebeneinander: links die Sperr-Ansicht mit der Uhr, rechts der Startbildschirm mit Widgets und Symbolen.
- Unter jeder Vorschau ein runder Glas-Knopf „Anpassen“.
- Punkte zum Wischen durch gespeicherte Designs und ein blauer Knopf „+ Neues Design“.
- Ganz unten eine graue Hinweis-Karte: „Lange drücken, um direkt zu bearbeiten.“
- Die ganze App bekommt diesen Stil mit Liquid-Glass-Knöpfen.

## 4. Einfach zu erreichen: höchstens 2 Tipps bis zu jeder Änderung
- „Anpassen“ antippen oder lange auf Sperr- oder Startbildschirm drücken. Dann das Element antippen, und unten öffnet sich das Werkzeug-Fenster.
- Keine verschachtelten Menüs. Seltenes kommt unter einen Punkt „Mehr“.
- Jedes Element hat einen Knopf „Zurücksetzen“.

## 5. Gespeicherte Designs
Mehrere komplette Designs anlegen und durch Wischen wechseln, wie die Hintergrundbilder bei iOS.

## 6. Nichts geht verloren
Meine jetzigen Einstellungen werden übernommen und als erstes Design gespeichert. Die Sperr-Ansicht bleibt auf „Wie im Video“.

## 7. Vorgehen und Testen
- Ruhig in mehreren Schritten: zuerst die Einstellungsseite und der Editor für die Uhr, dann die übrigen Elemente.
- Jeden Schritt erst im Emulator testen, dann per USB aufs Handy installieren und mir Screenshots zeigen.

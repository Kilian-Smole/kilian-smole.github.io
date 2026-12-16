package com.designwechsel.tastatur;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.BaseInputConnection;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.EditText;

import androidx.test.core.app.ApplicationProvider;

import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 36, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TastaturTest {
    static final File OUT = new File("build/screens");

    @BeforeClass
    public static void dirs() {
        OUT.mkdirs();
    }

    static void waitBrain(Context c) throws Exception {
        Brain.get(c);
        for (int i = 0; i < 300 && !Brain.ready(); i++) Thread.sleep(20);
        assertTrue("Wörterbuch geladen", Brain.ready());
    }

    static void save(View v, String name, int w) throws Exception {
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int h = Math.max(1, v.getMeasuredHeight());
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFF6E6A80);
        v.draw(c);
        try (FileOutputStream f = new FileOutputStream(new File(OUT, name + ".png"))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, f);
        }
    }

    @Test
    public void vorlagenZeichnen() throws Exception {
        Context c = ApplicationProvider.getApplicationContext();
        for (String p : Design.PRESETS) {
            KeyboardView kv = new KeyboardView(c);
            Design pd = Design.preset(p);
            kv.setDesign(pd);
            kv.setLayout(KeyboardLayout.build(KeyboardLayout.LETTERS, KeyboardLayout.FIELD_TEXT, pd, "↵"));
            kv.setSpaceLabel("Deutsch");
            List<KeyboardView.Chip> chips = new ArrayList<>();
            chips.add(new KeyboardView.Chip("„Hallo“", "", KeyboardView.Chip.LITERAL));
            KeyboardView.Chip m = new KeyboardView.Chip("Hallo!", "", KeyboardView.Chip.WORD);
            m.main = true;
            chips.add(m);
            chips.add(new KeyboardView.Chip("✉ max@beispiel.de", "", KeyboardView.Chip.DATA));
            kv.setChips(chips);
            save(kv, "vorlage_" + p.replace(' ', '_'), 1080);
        }
        // Sonderformen
        Design d = Design.preset("Glas hell");
        d.numberRow = true;
        d.oneHand = 2;
        KeyboardView kv = new KeyboardView(c);
        kv.setDesign(d);
        kv.setLayout(KeyboardLayout.build(KeyboardLayout.LETTERS, KeyboardLayout.FIELD_EMAIL, d, "Weiter"));
        save(kv, "einhand_email", 1080);
        kv = new KeyboardView(c);
        kv.setDesign(Design.preset("Glas dunkel"));
        kv.setLayout(KeyboardLayout.build(KeyboardLayout.PHONE, KeyboardLayout.FIELD_TEXT, Design.preset("Glas dunkel"), "Fertig"));
        save(kv, "telefon", 1080);
        kv = new KeyboardView(c);
        kv.setDesign(Design.preset("Glas dunkel"));
        kv.setLayout(KeyboardLayout.build(KeyboardLayout.SYMBOLS, KeyboardLayout.FIELD_TEXT, Design.preset("Glas dunkel"), "🔍"));
        save(kv, "zeichen", 1080);
        // Einzeltaste frei gestaltet: halb durchsichtig mit Verlauf
        Design e = Design.preset("Glas hell");
        Style own = e.styleFor(Design.LETTERS, null).copy();
        own.color1 = 0xFFFF2D55; own.color2 = 0x00FF2D55; own.gradient = true; own.textColor = 0xFFFFFFFF; own.corner = 30; own.textSize = 30; own.textWeight = 800;
        e.parts.put("key:a", own);
        kv = new KeyboardView(c);
        kv.setDesign(e);
        kv.setEditMode(true);
        kv.setSelectedPart("key:a");
        save(kv, "editor_einzeltaste", 1080);
        // Emojis und andere Sprachen
        Design dark = Design.preset("Glas dunkel");
        kv = new KeyboardView(c);
        kv.setDesign(dark);
        kv.setLayout(KeyboardLayout.build(KeyboardLayout.EMOJIS, KeyboardLayout.FIELD_TEXT, dark, "↵", 0));
        save(kv, "emojis", 1080);
        String[][] langs = {{"ru", "Glas hell"}, {"ar", "Neon"}, {"fr", "Sonnenuntergang"}, {"el", "Klassisch"}};
        for (String[] l : langs) {
            Design ld = Design.preset(l[1]);
            kv = new KeyboardView(c);
            kv.setDesign(ld);
            kv.setLanguage(l[0]);
            kv.setSpaceLabel(Sprachen.name(l[0]));
            kv.setLayout(KeyboardLayout.build(KeyboardLayout.LETTERS, KeyboardLayout.FIELD_TEXT, ld, "↵", 0, l[0]));
            save(kv, "sprache_" + l[0], 1080);
        }
    }

    @Test
    public void obereReiheZahlenUndVolleBreite() {
        Design d = Design.preset("Glas hell");
        KeyboardLayout l = KeyboardLayout.build(KeyboardLayout.LETTERS, KeyboardLayout.FIELD_TEXT, d, "↵");
        List<KeyboardLayout.Key> top = l.rows.get(0);
        org.junit.Assert.assertEquals("1", top.get(0).alts[0]);
        org.junit.Assert.assertEquals("0", top.get(9).alts[0]);
        for (int mode : new int[]{KeyboardLayout.LETTERS, KeyboardLayout.SYMBOLS}) {
            KeyboardLayout k = KeyboardLayout.build(mode, KeyboardLayout.FIELD_TEXT, d, "↵");
            k.layout(0, 0, 1000, 100, 0);
            List<KeyboardLayout.Key> first = k.rows.get(0), last = k.rows.get(k.rows.size() - 1);
            org.junit.Assert.assertEquals(0f, first.get(0).x, 1f);
            org.junit.Assert.assertEquals(1000f, first.get(first.size() - 1).x + first.get(first.size() - 1).w, 1f);
            org.junit.Assert.assertEquals(1000f, last.get(last.size() - 1).x + last.get(last.size() - 1).w, 1f);
        }
    }

    @Test
    public void eigeneZeichen() throws Exception {
        Design d = Design.preset("Glas hell");
        d.labels.put("a", "A!");
        d.outputs.put("s", "Hallo ");
        d.widths.put("q", "0");
        d.rows.put(KeyboardLayout.SYMBOLS + ":0", "① ② ③");
        KeyboardLayout l = KeyboardLayout.build(KeyboardLayout.LETTERS, KeyboardLayout.FIELD_TEXT, d, "↵");
        boolean q = false;
        KeyboardLayout.Key a = null, s = null;
        for (List<KeyboardLayout.Key> row : l.rows)
            for (KeyboardLayout.Key k : row) {
                if ("q".equals(k.id())) q = true;
                if ("a".equals(k.id())) a = k;
                if ("s".equals(k.id())) s = k;
            }
        assertFalse("q ausgeblendet", q);
        assertEquals("A!", a.label);
        assertEquals("a", a.text);
        assertEquals("Hallo ", s.text);
        KeyboardLayout sym = KeyboardLayout.build(KeyboardLayout.SYMBOLS, KeyboardLayout.FIELD_TEXT, d, "↵");
        assertEquals("① ② ③", sym.rowText(0));
        // ß gibt es nur noch über langes Drücken auf s
        KeyboardLayout plain = KeyboardLayout.build(KeyboardLayout.LETTERS, KeyboardLayout.FIELD_TEXT, Design.preset("Glas hell"), "↵");
        for (List<KeyboardLayout.Key> row : plain.rows)
            for (KeyboardLayout.Key k : row) assertFalse("keine eigene ß-Taste", "ß".equals(k.text));
        Context c = ApplicationProvider.getApplicationContext();
        KeyboardView kv = new KeyboardView(c);
        kv.setDesign(d);
        kv.setLayout(l);
        save(kv, "eigene_zeichen", 1080);
        // verschieden große Tasten: Reihe höher, Leertaste breiter, einzelne Tasten kleiner
        Design g = Design.preset("Glas dunkel");
        g.heights.put(KeyboardLayout.LETTERS + ":0", "160");
        g.heights.put(KeyboardLayout.LETTERS + ":3", "70");
        g.widths.put("Leertaste", "180");
        g.widths.put("Enter", "60");
        g.sizes.put("e", "60");
        g.sizes.put("x", "45");
        g.widths.put("a", "200");
        KeyboardLayout gl = KeyboardLayout.build(KeyboardLayout.LETTERS, KeyboardLayout.FIELD_TEXT, g, "↵");
        assertEquals(1.6f, gl.rows.get(0).get(0).rowScale, 0.001f);
        assertEquals(4.3f, gl.totalRows(), 0.001f);
        kv = new KeyboardView(c);
        kv.setDesign(g);
        kv.setLayout(gl);
        save(kv, "tastengroessen", 1080);
    }

    @Test
    public void kiKorrigiert() throws Exception {
        Context c = ApplicationProvider.getApplicationContext();
        waitBrain(c);
        Predictor p = Brain.get(c);
        String[][] cases = {
                {"rechtschreibfehler", "Rechtschreibfehler"}, {"rechtschreibfeler", "Rechtschreibfehler"},
                {"vieleicht", "vielleicht"}, {"warscheinlich", "wahrscheinlich"}, {"intressant", "interessant"},
                {"nähmlich", "nämlich"}, {"wiso", "wieso"}, {"haus", "Haus"}, {"standart", "standard"},
                {"fahrad", "Fahrrad"}, {"geburtstagsfeier", "Geburtstagsfeier"}, {"hausaufgaben", "Hausaufgaben"},
                {"schuhle", "Schule"}, {"becuase", "because"}, {"definately", "definitely"}, {"freuen", null},
                {"wenn", null}, {"aber", null}, {"warscheinlch", "wahrscheinlich"}, {"entschuldigung", "Entschuldigung"},
                {"handyhülle", "Handyhülle"}, {"schulbuss", "Schulbus"}};
        int ok = 0;
        StringBuilder report = new StringBuilder();
        for (String[] t : cases) {
            Predictor.Result r = p.suggest(t[0], "ich");
            boolean good = t[1] == null ? r.autoCorrect == null : t[1].equalsIgnoreCase(r.autoCorrect == null ? "" : r.autoCorrect) && (t[1].equals("standard") || t[1].equals(r.autoCorrect));
            if (good) ok++;
            report.append(good ? "✓ " : "✗ ").append(t[0]).append(" -> ").append(r.autoCorrect).append(" | ").append(java.util.Arrays.toString(r.slots)).append('\n');
        }
        long t0 = System.nanoTime();
        String[] words = {"rechtschreibfeler", "warscheinlch", "schulbuss", "hallo", "ichhabe", "geburtstagsfeiet", "a", "zusammenfasung"};
        int calls = 0;
        // wie beim echten Tippen: jeder Anfang des Wortes einmal
        for (String w : words) for (int n = 1; n <= w.length(); n++) {
            p.suggest(w.substring(0, n), "ich");
            calls++;
        }
        report.append("Zeit pro Vorschlag: ").append((System.nanoTime() - t0) / 1000000.0 / calls).append(" ms\n");
        System.out.println("KI-Test " + ok + "/" + cases.length + "\n" + report);
        try (java.io.FileWriter fw = new java.io.FileWriter(new File(OUT, "ki.txt"))) {
            fw.write("KI-Test " + ok + "/" + cases.length + "\n" + report);
        }
        assertTrue("KI-Test " + ok + "/" + cases.length + "\n" + report, ok >= cases.length - 3);
    }

    @Test
    public void sprachenWechseln() throws Exception {
        Context c = ApplicationProvider.getApplicationContext();
        Store.setLanguages(c, java.util.Arrays.asList("de", "en", "ru"));
        Store.setActiveLanguage(c, "de");
        Brain.reloadLanguages(c);
        waitBrain(c);
        TestIme ime = ime(InputType.TYPE_CLASS_TEXT);
        assertEquals("de", ime.language());
        ime.nextLanguage();
        assertEquals("en", ime.language());
        ime.nextLanguage();
        assertEquals("ru", ime.language());
        String first = ime.view.getKeyboardLayout().rowText(0);
        assertTrue(first, first.startsWith("й ц у к е н"));
        type(ime, "приве");
        boolean found = false;
        for (KeyboardView.Chip ch : ime.view.getChips()) if (ch != null && ch.label.toLowerCase().startsWith("привет")) found = true;
        assertTrue("russischer Vorschlag", found);
        ime.nextLanguage();
        assertEquals("de", ime.language());
        Store.setLanguages(c, java.util.Arrays.asList("de", "en"));
        Brain.reloadLanguages(c);
        waitBrain(c);
    }

    @Test
    public void einstellungenZeigen() throws Exception {
        Context c = ApplicationProvider.getApplicationContext();
        Store.prefs(c).edit().putString("me_email", "max@beispiel.de").apply();
        ActivityController<SettingsActivity> ac = Robolectric.buildActivity(SettingsActivity.class).setup();
        View root = ac.get().getWindow().getDecorView().getRootView();
        save(((android.view.ViewGroup) ac.get().findViewById(android.R.id.content)).getChildAt(0), "einstellungen_start", 1080);
        Intent i = new Intent(c, SettingsActivity.class).putExtra(SettingsActivity.EXTRA_EDITOR, true);
        ActivityController<SettingsActivity> ed = Robolectric.buildActivity(SettingsActivity.class, i).setup();
        ShadowLooper.idleMainLooper();
        save(((android.view.ViewGroup) ed.get().findViewById(android.R.id.content)).getChildAt(0), "einstellungen_editor", 1080);
    }

    /** Test-IME mit echtem Textfeld. */
    static class TestIme extends GlasIME {
        EditText edit;
        InputConnection ic;

        @Override
        public InputConnection getCurrentInputConnection() {
            return ic;
        }

        @Override
        public void sendDownUpKeyEvents(int keyEventCode) {
            if (keyEventCode == android.view.KeyEvent.KEYCODE_DEL) {
                CharSequence b = ic.getTextBeforeCursor(1, 0);
                if (b != null && b.length() > 0) ic.deleteSurroundingText(1, 0);
            } else super.sendDownUpKeyEvents(keyEventCode);
        }
    }

    static TestIme ime(int inputType) throws Exception {
        Context c = ApplicationProvider.getApplicationContext();
        waitBrain(c);
        TestIme ime = Robolectric.buildService(TestIme.class).create().get();
        ime.asyncSuggest = false;
        ime.edit = new EditText(c);
        ime.edit.setInputType(inputType);
        EditorInfo out = new EditorInfo();
        ime.ic = ime.edit.onCreateInputConnection(out);
        ime.onCreateInputView();
        EditorInfo ei = new EditorInfo();
        ei.inputType = inputType;
        ime.onStartInputView(ei, false);
        return ime;
    }

    static void type(TestIme ime, String s) {
        for (char ch : s.toCharArray()) {
            KeyboardLayout.Key k = null;
            for (List<KeyboardLayout.Key> row : ime.view.getKeyboardLayout().rows)
                for (KeyboardLayout.Key kk : row) {
                    if (ch == ' ' && kk.type == KeyboardLayout.SPACE) k = kk;
                    else if (kk.type == KeyboardLayout.CHAR && kk.text.equals(String.valueOf(Character.toLowerCase(ch)))) k = kk;
                }
            if (k == null) ime.typeText(String.valueOf(ch));
            else ime.handleKey(k);
        }
    }

    static KeyboardLayout.Key key(TestIme ime, int type) {
        for (List<KeyboardLayout.Key> row : ime.view.getKeyboardLayout().rows)
            for (KeyboardLayout.Key kk : row) if (kk.type == type) return kk;
        throw new AssertionError("Taste fehlt");
    }

    static String text(TestIme ime) {
        return ime.edit.getText().toString();
    }

    @Test
    public void tippenUndKorrigieren() throws Exception {
        TestIme ime = ime(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        type(ime, "ich wohne in einem haus ");
        assertEquals("Ich wohne in einem Haus ", text(ime));
        type(ime, "es ist schoen ");
        assertEquals("Ich wohne in einem Haus es ist schön ", text(ime));
        // ⌫ macht die Korrektur rückgängig
        ime.handleKey(key(ime, KeyboardLayout.DELETE));
        assertEquals("Ich wohne in einem Haus es ist schoen", text(ime));
        type(ime, ". danke");
        List<KeyboardView.Chip> chips = ime.view.getChips();
        boolean found = false;
        for (KeyboardView.Chip ch : chips) if (ch != null && ch.text.equals("Danke")) found = true;
        assertTrue("Vorschlag Danke: " + chips, found);
    }

    @Test
    public void wischen() throws Exception {
        TestIme ime = ime(InputType.TYPE_CLASS_TEXT);
        ime.handleSwipe("hgfdsaskjklkiuio");
        assertEquals("hallo ", text(ime).toLowerCase());
        ime.handleSwipe("dsasdfbnhjjke");
        assertTrue(text(ime), text(ime).toLowerCase().endsWith("hallo danke "));
        // Punkt nach automatischem Leerzeichen
        ime.typeText("!");
        assertTrue(text(ime), text(ime).toLowerCase().endsWith("danke! "));
    }

    @Test
    public void emailFeldUndDaten() throws Exception {
        Context c = ApplicationProvider.getApplicationContext();
        Store.prefs(c).edit().putString("me_email", "max@beispiel.de").commit();
        TestIme ime = ime(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        boolean at = false;
        for (List<KeyboardLayout.Key> row : ime.view.getKeyboardLayout().rows)
            for (KeyboardLayout.Key k : row) if ("@".equals(k.text)) at = true;
        assertTrue("@-Taste im E-Mail-Feld", at);
        KeyboardView.Chip data = null;
        for (KeyboardView.Chip ch : ime.view.getChips()) if (ch != null && ch.kind == KeyboardView.Chip.DATA) data = ch;
        assertTrue("E-Mail wird vorgeschlagen", data != null);
        ime.handleChip(data);
        assertEquals("max@beispiel.de", text(ime));
    }

    @Test
    public void passwortOhneLernen() throws Exception {
        TestIme ime = ime(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        type(ime, "geheimwortxyz ");
        assertEquals("geheimwortxyz ", text(ime));
        assertFalse("Passwort nicht gelernt", Brain.get(ApplicationProvider.getApplicationContext()).isKnown("geheimwortxyz"));
        for (KeyboardView.Chip ch : ime.view.getChips()) assertTrue("keine Vorschläge im Passwortfeld", ch == null);
    }

    @Test
    public void googleKnopf() {
        assertEquals("https://www.google.com/search?q=wann%20starb%20chester%20bennington",
                GlasIME.searchUrl("  wann starb chester bennington "));
        assertEquals("https://www.google.com/", GlasIME.searchUrl(""));
        String[] t = KeyboardView.withSearch(new String[]{"gear", "notes", "gif", "mic", "sticker"});
        assertEquals("gear,notes,gif,search,mic,sticker", String.join(",", t));
        assertEquals(6, KeyboardView.withSearch(t).length);
        assertTrue(java.util.Arrays.asList(KeyboardView.TOOLS).contains("search"));
    }

    @Test
    public void googleSucheInDerTastatur() throws Exception {
        TestIme ime = ime(InputType.TYPE_CLASS_TEXT);
        type(ime, "hallo ");
        String before = text(ime);
        ime.handleTool("search");
        assertTrue(ime.search.isOpen());
        type(ime, "wann starb chester bennington");
        ime.handleKey(key(ime, KeyboardLayout.DELETE));
        type(ime, "n");
        assertEquals("wann starb chester bennington", ime.search.query());
        assertEquals(before, text(ime));
        View box = (View) ime.search.getParent();
        save(box, "google_suche", 1080);
        ime.handleKey(key(ime, KeyboardLayout.ENTER));
        assertTrue(ime.search.showingResults());
        assertEquals(View.GONE, ime.view.getVisibility());
        assertEquals("https://www.google.com/search?q=wann%20starb%20chester%20bennington",
                org.robolectric.Shadows.shadowOf(ime.search.webView()).getLastLoadedUrl());
        assertEquals("Tapferkeit", SearchPanel.unquote("\"Tapferkeit\""));
        assertEquals("", SearchPanel.unquote("null"));
        ime.search.close();
        assertFalse(ime.search.isOpen());
        assertEquals(View.VISIBLE, ime.view.getVisibility());
        type(ime, "du");
        assertTrue(text(ime).startsWith(before + "du"));
    }
}

package com.designwechsel.tastatur;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;

/** Speichert Designs, persönliche Daten und Einstellungen. Alles bleibt auf dem Handy. */
public class Store {
    public static final String PREFS = "tastatur";

    // Schalter
    public static final String SUGGEST = "ai_suggest";
    public static final String AUTOCORRECT = "ai_autocorrect";
    public static final String LEARN = "ai_learn";
    public static final String SWIPE = "ai_swipe";
    public static final String PHRASE = "ai_phrase";
    public static final String CLIPBOARD = "ai_clipboard";
    public static final String FIELDS = "ai_fields";
    public static final String AUTOCAPS = "autocaps";
    public static final String DOUBLE_SPACE = "double_space";
    public static final String SOUND = "sound";        // 0..100
    public static final String VIBRATION = "vibration"; // 0..100

    // Meine Daten
    public static final String[] DATA_KEYS = {"me_name", "me_email", "me_phone", "me_street", "me_zip", "me_city"};
    public static final String[] DATA_LABELS = {"Name", "E-Mail", "Telefon", "Straße und Hausnummer", "PLZ", "Ort"};

    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean flag(Context c, String key) {
        boolean def = !key.equals(SOUND);
        return prefs(c).getBoolean(key, def);
    }

    public static int level(Context c, String key, int def) {
        return prefs(c).getInt(key, def);
    }

    /** Aktive Sprachen in der Reihenfolge, wie die Globus-Taste sie durchschaltet. */
    public static String[] languages(Context c) {
        String raw = prefs(c).getString("languages", "de,en");
        List<String> out = new ArrayList<>();
        for (String p : raw.split(",")) {
            p = p.trim();
            if (p.isEmpty() || out.contains(p)) continue;
            for (String code : Sprachen.CODES) if (code.equals(p)) out.add(p);
        }
        if (out.isEmpty()) out.add("de");
        return out.toArray(new String[0]);
    }

    public static void setLanguages(Context c, List<String> codes) {
        prefs(c).edit().putString("languages", android.text.TextUtils.join(",", codes)).apply();
    }

    /** Sprache, die gerade aktiv ist (für Belegung und Leertaste). */
    public static String activeLanguage(Context c) {
        String[] all = languages(c);
        String a = prefs(c).getString("language_now", all[0]);
        for (String l : all) if (l.equals(a)) return a;
        return all[0];
    }

    public static void setActiveLanguage(Context c, String code) {
        prefs(c).edit().putString("language_now", code).apply();
    }

    /** "Sprache automatisch erkennen": Leertaste und Belegung folgen dem, was man tippt. */
    public static boolean autoLanguage(Context c) {
        return prefs(c).getBoolean("language_auto", true);
    }

    public static String data(Context c, String key) {
        return prefs(c).getString(key, "").trim();
    }

    public static String address(Context c) {
        String street = data(c, "me_street"), zip = data(c, "me_zip"), city = data(c, "me_city");
        String town = (zip + " " + city).trim();
        if (street.isEmpty()) return town;
        if (town.isEmpty()) return street;
        return street + ", " + town;
    }

    public static List<Design> designs(Context c) {
        List<Design> list = new ArrayList<>();
        String raw = prefs(c).getString("designs", null);
        if (raw != null) {
            try {
                JSONArray a = new JSONArray(raw);
                for (int i = 0; i < a.length(); i++) list.add(Design.fromJson(a.getJSONObject(i)));
            } catch (JSONException ignored) {
            }
        }
        if (list.isEmpty()) {
            list.add(Design.preset("Glas hell"));
            list.add(Design.preset("Glas dunkel"));
        }
        return list;
    }

    public static void saveDesigns(Context c, List<Design> list, int current) {
        JSONArray a = new JSONArray();
        try {
            for (Design d : list) a.put(d.toJson());
        } catch (JSONException e) {
            return;
        }
        prefs(c).edit().putString("designs", a.toString())
                .putInt("current", Math.max(0, Math.min(current, list.size() - 1))).apply();
    }

    /**
     * Einmalig (Version 2.9): Wenn die Buchstaben einen weißen Glas-Schimmer haben,
     * die Sondertasten aber nicht, bekommen Buchstaben und Leertaste das Aussehen der Sondertasten.
     */
    private static void fixWhiteLetters(Context c, List<Design> l) {
        if (prefs(c).getBoolean("fix_letters_29", false)) return;
        boolean changed = false;
        for (Design d : l) {
            Style let = d.styleFor(Design.LETTERS, null), spec = d.styleFor(Design.SPECIAL, null);
            boolean rotSchwarz = d.name != null && d.name.startsWith("Rot-Schwarz");
            if ((let.glass > 0 && spec.glass == 0) || (rotSchwarz && let.glass > 0)) {
                if (rotSchwarz) spec.glass = 0;
                Design.sameLookAs(d, Design.SPECIAL, true);
                changed = true;
            }
        }
        if (changed) saveDesigns(c, l, currentIndex(c, l.size()));
        prefs(c).edit().putBoolean("fix_letters_29", true).apply();
    }

    /** Einmalig (Version 3.0): das ausgesuchte Design „Rot-Schwarz 1“ hinzufügen und einschalten. */
    private static void addChosenDesign(Context c, List<Design> l) {
        if (prefs(c).getBoolean("add_rs1_30", false)) return;
        prefs(c).edit().putBoolean("add_rs1_30", true).apply();
        int idx = -1;
        for (int i = 0; i < l.size(); i++) if ("Rot-Schwarz 1".equals(l.get(i).name)) idx = i;
        if (idx < 0) {
            l.add(Design.preset("Rot-Schwarz 1"));
            idx = l.size() - 1;
        }
        saveDesigns(c, l, idx);
    }

    public static int currentIndex(Context c, int count) {
        int i = prefs(c).getInt("current", 0);
        return Math.max(0, Math.min(i, count - 1));
    }

    public static Design current(Context c) {
        List<Design> l = designs(c);
        fixWhiteLetters(c, l);
        addChosenDesign(c, l);
        return l.get(currentIndex(c, l.size()));
    }
}

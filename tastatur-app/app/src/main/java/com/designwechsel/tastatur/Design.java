package com.designwechsel.tastatur;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/** Ein komplettes Tastatur-Design: Aussehen aller Teile und der Aufbau. */
public class Design {
    public static final String BG = "bg";
    public static final String BAR = "bar";
    public static final String LETTERS = "letters";
    public static final String SPECIAL = "special";
    public static final String SPACE = "space";
    public static final String ENTER = "enter";
    public static final String[] GROUPS = {BG, BAR, LETTERS, SPECIAL, SPACE, ENTER};

    public String name = "Mein Design";
    /** Gruppen-Stile und Einzeltasten-Stile ("key:a", "key:⌫" ...). */
    public final Map<String, Style> parts = new LinkedHashMap<>();

    // Aufbau
    /** Höhe der Tasten in Prozent, 60..170. */
    public int heightPct = 100;
    /** Abstand zwischen den Tasten in dp. */
    public int gap = 6;
    /** Abstand zum Rand in dp. */
    public int padding = 4;
    public boolean numberRow = false;
    /** 0 = normal, 1 = Einhand links, 2 = Einhand rechts. */
    public int oneHand = 0;
    /** Breite im Einhand-Modus in Prozent. */
    public int oneHandWidth = 78;
    public boolean popup = true;
    /** Höhe der Vorschlagsleiste in dp. */
    public int barHeight = 42;

    // Zeichen
    /** "qwertz" oder "qwerty". */
    public String keyLayout = "auto";
    /** 0 = folgt ⇧, 1 = immer GROSS, 2 = immer klein. */
    public int labelCase = 0;
    /** 0 = gezeichnete Symbole für ⇧ ⌫ ↵ 😊 🌐, 1 = Text-Zeichen. */
    public int iconStyle = 0;
    public boolean emojiKey = true;
    /** Werkzeugleiste mit Symbolen, wenn es keine Vorschläge gibt. */
    public boolean toolbar = true;
    /** Farbe der Auswahl beim langen Drücken (0 = wie die Enter-Taste). */
    public int highlight = 0;
    /** Symbole (z.B. ⇧) immer ausgefüllt zeichnen. */
    public boolean filledIcons = false;
    /** Kleine Zeichen in den Tasten-Ecken (was lange drücken bringt). */
    public boolean altHints = true;
    /** Eigene Werkzeugleiste über die ganze Breite, z.B. "gear,notes,gif,mic,sticker" (leer = Standard). */
    public String toolbarItems = "";
    /** Leertaste zeigt nur die aktuelle Sprache. */
    public boolean spaceOneLanguage = false;
    /** Eigene Zeile oben, Zeichen mit Leerzeichen getrennt (z.B. "😂 ❤️ 👍 :) #"). */
    public String extraRow = "";
    /** Eigene Beschriftung pro Taste (Kennung -> Text). */
    public final Map<String, String> labels = new LinkedHashMap<>();
    /** Was eine Taste tippt (Kennung -> Text). */
    public final Map<String, String> outputs = new LinkedHashMap<>();
    /** Eigene Reihen: "Ansicht:Reihe" -> Zeichen mit Leerzeichen getrennt. */
    public final Map<String, String> rows = new LinkedHashMap<>();
    /** Breite einzelner Tasten in Prozent (0 = ausgeblendet). */
    public final Map<String, String> widths = new LinkedHashMap<>();
    /** Höhe einer Reihe in Prozent ("mode:reihe" -> Prozent). */
    public final Map<String, String> heights = new LinkedHashMap<>();
    /** Sichtbare Größe einer Taste in ihrem Platz in Prozent (Kennung -> Prozent). */
    public final Map<String, String> sizes = new LinkedHashMap<>();

    public static String groupName(String part) {
        switch (part) {
            case BG: return "Hintergrund";
            case BAR: return "Vorschlagsleiste";
            case LETTERS: return "Buchstaben";
            case SPECIAL: return "Sondertasten";
            case SPACE: return "Leertaste";
            case ENTER: return "Enter";
            default:
                if (part.startsWith("key:")) return "Taste „" + part.substring(4) + "“";
                return part;
        }
    }

    /** Stil für eine Taste: zuerst die Einzeltaste, sonst ihre Gruppe. */
    public Style styleFor(String group, String keyId) {
        if (keyId != null) {
            Style s = parts.get("key:" + keyId);
            if (s != null) return s;
        }
        Style s = parts.get(group);
        if (s == null) {
            s = new Style();
            parts.put(group, s);
        }
        return s;
    }

    public Design copy() {
        try {
            return fromJson(toJson());
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("name", name);
        JSONObject p = new JSONObject();
        for (Map.Entry<String, Style> e : parts.entrySet()) p.put(e.getKey(), e.getValue().toJson());
        o.put("parts", p);
        o.put("height", heightPct);
        o.put("gap", gap);
        o.put("padding", padding);
        o.put("numberRow", numberRow);
        o.put("oneHand", oneHand);
        o.put("oneHandWidth", oneHandWidth);
        o.put("popup", popup);
        o.put("barHeight", barHeight);
        o.put("keyLayout", keyLayout);
        o.put("labelCase", labelCase);
        o.put("iconStyle", iconStyle);
        o.put("emojiKey", emojiKey);
        o.put("toolbar", toolbar);
        o.put("highlight", highlight);
        o.put("filledIcons", filledIcons);
        o.put("altHints", altHints);
        o.put("toolbarItems", toolbarItems);
        o.put("spaceOneLanguage", spaceOneLanguage);
        o.put("extraRow", extraRow);
        o.put("labels", new JSONObject(labels));
        o.put("outputs", new JSONObject(outputs));
        o.put("rows", new JSONObject(rows));
        o.put("widths", new JSONObject(widths));
        o.put("heights", new JSONObject(heights));
        o.put("sizes", new JSONObject(sizes));
        return o;
    }

    public static Design fromJson(JSONObject o) {
        Design d = new Design();
        d.name = o.optString("name", d.name);
        JSONObject p = o.optJSONObject("parts");
        if (p != null) {
            Iterator<String> it = p.keys();
            while (it.hasNext()) {
                String k = it.next();
                JSONObject so = p.optJSONObject(k);
                if (so != null) d.parts.put(k, Style.fromJson(so));
            }
        }
        d.heightPct = o.optInt("height", d.heightPct);
        d.gap = o.optInt("gap", d.gap);
        d.padding = o.optInt("padding", d.padding);
        d.numberRow = o.optBoolean("numberRow", d.numberRow);
        d.oneHand = o.optInt("oneHand", d.oneHand);
        d.oneHandWidth = o.optInt("oneHandWidth", d.oneHandWidth);
        d.popup = o.optBoolean("popup", d.popup);
        d.barHeight = o.optInt("barHeight", d.barHeight);
        d.keyLayout = o.optString("keyLayout", d.keyLayout);
        d.labelCase = o.optInt("labelCase", d.labelCase);
        d.iconStyle = o.optInt("iconStyle", d.iconStyle);
        d.emojiKey = o.optBoolean("emojiKey", d.emojiKey);
        d.toolbar = o.optBoolean("toolbar", d.toolbar);
        d.highlight = o.optInt("highlight", d.highlight);
        d.filledIcons = o.optBoolean("filledIcons", d.filledIcons);
        d.altHints = o.optBoolean("altHints", d.altHints);
        d.toolbarItems = o.optString("toolbarItems", d.toolbarItems);
        d.spaceOneLanguage = o.optBoolean("spaceOneLanguage", d.spaceOneLanguage);
        d.extraRow = o.optString("extraRow", d.extraRow);
        readMap(o.optJSONObject("labels"), d.labels);
        readMap(o.optJSONObject("outputs"), d.outputs);
        readMap(o.optJSONObject("rows"), d.rows);
        readMap(o.optJSONObject("widths"), d.widths);
        readMap(o.optJSONObject("heights"), d.heights);
        readMap(o.optJSONObject("sizes"), d.sizes);
        for (String g : GROUPS) d.styleFor(g, null);
        return d;
    }

    private static void readMap(JSONObject o, Map<String, String> into) {
        if (o == null) return;
        Iterator<String> it = o.keys();
        while (it.hasNext()) {
            String k = it.next();
            into.put(k, o.optString(k, ""));
        }
    }

    // ---------- Vorlagen (nur Startpunkte, danach ist alles frei änderbar) ----------

    public static final String[] PRESETS = {"Glas hell", "Glas dunkel", "Schreibmaschine", "Neon", "Sonnenuntergang", "Klassisch",
            "Galaxie", "Aurora", "Lava", "Bonbon", "Retro-Game", "Gold", "Ozean", "Eis", "Cyber", "Holz",
            "Rot-Schwarz 1", "Rot-Schwarz 2", "Rot-Schwarz 3", "Regenbogen", "Pastell-Regenbogen", "Rot-Schwarz", "Mitternacht", "Erdbeere", "Minze", "Lavendel", "Feuer",
            "Dschungel", "Kaugummi", "Matrix", "Vaporwave", "Schnee", "Kohle", "Pfirsich", "Himmel", "Smaragd", "Rubin",
            "Comic", "Tinte", "Synthwave", "Wüste", "Kirschblüte", "Stahl", "Tiefsee", "Zitrone", "Schoko", "Gewitter"};

    /**
     * Farbtabelle für viele Designs:
     * Name, Hintergrund 1, Hintergrund 2, Taste 1, Taste 2, Schrift, Akzent, Akzent-Schrift,
     * Schriftart, Ecken, Glas, Rand (Zehntel-dp), Randfarbe, Leuchten, Schatten, GROSS (1/0)
     */
    private static final Object[][] THEMES = {
            {"Rot-Schwarz", 0xFF1A0000, 0xFFE00000, 0xFFFF5A5A, 0xFF5A0000, 0xFF000000, 0xFF000000, 0xFFFFFFFF, "serif", 14, 0, 8, 0x66FFFFFF, 0, 30, 0},
            {"Mitternacht", 0xFF0F2027, 0xFF2C5364, 0x33FFFFFF, 0x14FFFFFF, 0xFFFFFFFF, 0xFF00C9FF, 0xFF00202A, "sans", 12, 40, 6, 0x44FFFFFF, 0, 10, 0},
            {"Erdbeere", 0xFFFF5F6D, 0xFFFFC371, 0xF2FFFFFF, 0xD9FFFFFF, 0xFFD6336C, 0xFFD6336C, 0xFFFFFFFF, "weich", 20, 10, 0, 0, 0, 25, 0},
            {"Minze", 0xFFA8E6CF, 0xFFDCEDC1, 0xFFFFFFFF, 0xFFF1FFF8, 0xFF2D6A4F, 0xFF40916C, 0xFFFFFFFF, "rund", 14, 0, 0, 0, 0, 20, 0},
            {"Lavendel", 0xFFE0C3FC, 0xFF8EC5FC, 0x99FFFFFF, 0x4DFFFFFF, 0xFF5A3E8C, 0xFF7B61FF, 0xFFFFFFFF, "sans", 16, 60, 8, 0x99FFFFFF, 0, 10, 0},
            {"Feuer", 0xFFF12711, 0xFFF5AF19, 0x40000000, 0x1A000000, 0xFFFFFFFF, 0xFFFFE259, 0xFF7A1F00, "plakat", 8, 0, 10, 0x66FFE259, 20, 0, 1},
            {"Dschungel", 0xFF134E5E, 0xFF71B280, 0x33FFFFFF, 0x0DFFFFFF, 0xFFE9F5DB, 0xFFB5E48C, 0xFF134E5E, "sans", 18, 45, 6, 0x55E9F5DB, 0, 10, 0},
            {"Kaugummi", 0xFFFF9A9E, 0xFFFECFEF, 0xFFFFFFFF, 0xFFFFF0F6, 0xFFFF5C8A, 0xFFFF5C8A, 0xFFFFFFFF, "weich", 40, 0, 0, 0, 0, 30, 0},
            {"Matrix", 0xFF000000, 0xFF000A00, 0xFF001A00, 0xFF000500, 0xFF00FF41, 0xFF00FF41, 0xFF000000, "mono", 4, 0, 10, 0xFF00B82E, 30, 0, 0},
            {"Vaporwave", 0xFFFF71CE, 0xFF01CDFE, 0x33FFFFFF, 0x0DFFFFFF, 0xFFFFFFFF, 0xFFB967FF, 0xFFFFFFFF, "zukunft", 10, 30, 12, 0xFFFFFB96, 30, 0, 1},
            {"Schnee", 0xFFFFFFFF, 0xFFEEF2F7, 0xFFFFFFFF, 0xFFF7F9FC, 0xFF333333, 0xFFFF3B30, 0xFFFFFFFF, "sans", 8, 0, 6, 0x14000000, 0, 35, 0},
            {"Kohle", 0xFF232526, 0xFF414345, 0xFF2E2F31, 0xFF1F2022, 0xFFEEEEEE, 0xFFFF9500, 0xFF1F1200, "sans", 10, 0, 6, 0x22FFFFFF, 0, 40, 0},
            {"Pfirsich", 0xFFFFDAB9, 0xFFFFB4A2, 0xCCFFFFFF, 0x99FFFFFF, 0xFF8C4A3B, 0xFFE5989B, 0xFFFFFFFF, "rund", 18, 30, 0, 0, 0, 15, 0},
            {"Himmel", 0xFF89F7FE, 0xFF66A6FF, 0x8CFFFFFF, 0x33FFFFFF, 0xFF1E4E8C, 0xFFFFFFFF, 0xFF3A7BD5, "sans", 18, 70, 8, 0x99FFFFFF, 0, 10, 0},
            {"Smaragd", 0xFF0B3D2E, 0xFF1B5E20, 0xFF0E1F17, 0xFF050D09, 0xFFA7F3D0, 0xFF34D399, 0xFF052E1C, "serif", 10, 0, 14, 0xFF6EE7B7, 15, 30, 0},
            {"Rubin", 0xFF3A0010, 0xFF8B0020, 0x26FFFFFF, 0x0AFFFFFF, 0xFFFFD6E0, 0xFFFF2E63, 0xFFFFFFFF, "serif", 12, 35, 8, 0x66FF2E63, 25, 0, 0},
            {"Comic", 0xFFFFE66D, 0xFFFFD23F, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF000000, 0xFFFF6B6B, 0xFF000000, "plakat", 10, 0, 30, 0xFF000000, 0, 0, 1},
            {"Tinte", 0xFFF4F1EA, 0xFFE9E4D8, 0xFFFFFFFF, 0xFFFBF9F4, 0xFF1A1A1A, 0xFF1A1A1A, 0xFFF4F1EA, "handschrift", 6, 0, 8, 0x33000000, 0, 10, 0},
            {"Synthwave", 0xFF2B1055, 0xFF7597DE, 0x1AFFFFFF, 0x05FFFFFF, 0xFFFFE6FF, 0xFFFF00C8, 0xFFFFFFFF, "zukunft", 6, 10, 12, 0xFFFF00C8, 45, 0, 1},
            {"Wüste", 0xFFE6B980, 0xFFEACDA3, 0xFFFFF4E0, 0xFFF5E1C0, 0xFF8B5A2B, 0xFFC1440E, 0xFFFFF4E0, "serif", 10, 0, 0, 0, 0, 30, 0},
            {"Kirschblüte", 0xFFFBD3E9, 0xFFBB377D, 0xCCFFFFFF, 0x99FFFFFF, 0xFFBB377D, 0xFFBB377D, 0xFFFFFFFF, "handschrift", 16, 40, 0, 0, 0, 15, 0},
            {"Stahl", 0xFF485563, 0xFF29323C, 0xFF5B6774, 0xFF3B4550, 0xFFFFFFFF, 0xFF00B4D8, 0xFFFFFFFF, "sans", 8, 0, 16, 0xFFE0E6EC, 0, 40, 0},
            {"Tiefsee", 0xFF000428, 0xFF004E92, 0x26FFFFFF, 0x08FFFFFF, 0xFFCDE7FF, 0xFF00D2FF, 0xFF001F3A, "sans", 20, 45, 8, 0x5500D2FF, 20, 0, 0},
            {"Zitrone", 0xFFFFF9C4, 0xFFFFEB3B, 0xFFFFFFFF, 0xFFFFFDE7, 0xFF5D4E00, 0xFF2E7D32, 0xFFFFFFFF, "rund", 22, 0, 0, 0, 0, 25, 0},
            {"Schoko", 0xFF3E2723, 0xFF1B0F0C, 0xFF6D4C41, 0xFF4E342E, 0xFFFFE0B2, 0xFFFFB74D, 0xFF3E2723, "rund", 14, 15, 0, 0, 0, 45, 0},
            {"Gewitter", 0xFF141E30, 0xFF243B55, 0x1AFFFFFF, 0x05FFFFFF, 0xFFE3F2FD, 0xFFFFEA00, 0xFF141E30, "plakat", 6, 25, 10, 0x99FFEA00, 35, 0, 1},
    };

    private static boolean theme(String which, Design d, Style bg, Style bar, Style let, Style spec, Style sp, Style en) {
        for (Object[] t : THEMES) {
            if (!t[0].equals(which)) continue;
            bg.color1 = (Integer) t[1]; bg.color2 = (Integer) t[2]; bg.gradient = true; bg.gradAngle = 160;
            bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
            int k1 = (Integer) t[3], k2 = (Integer) t[4], txt = (Integer) t[5], acc = (Integer) t[6], accTxt = (Integer) t[7];
            String font = (String) t[8];
            int corner = (Integer) t[9], glass = (Integer) t[10], border = (Integer) t[11], bcol = (Integer) t[12], glow = (Integer) t[13], shadow = (Integer) t[14];
            for (Style k : new Style[]{let, spec, sp, en}) {
                k.color1 = k1; k.color2 = k2; k.gradient = k1 != k2; k.glass = glass; k.corner = corner;
                k.border = border; k.borderColor = bcol; k.glow = glow; k.shadow = shadow; k.textColor = txt; k.font = font;
            }
            // Sondertasten etwas anders, damit man sie erkennt
            spec.color1 = mix(k1, txt, 0.12f);
            spec.color2 = mix(k2, txt, 0.12f);
            sp.textSize = 14;
            sp.textColor = (txt & 0x00FFFFFF) | 0xB3000000;
            en.color1 = acc; en.color2 = mix(acc, 0xFF000000, 0.25f); en.gradient = true; en.textColor = accTxt; en.borderColor = acc;
            if (glow > 0) en.glow = Math.min(100, glow + 20);
            bar.color1 = 0x00000000; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 17; bar.textColor = txt; bar.font = font;
            if (font.equals("handschrift") || font.equals("plakat")) {
                for (Style k : new Style[]{let, spec, en}) k.textSize = 24;
            }
            d.labelCase = (Integer) t[15];
            d.gap = corner >= 30 ? 8 : 6;
            return true;
        }
        return false;
    }

    /** Überträgt das Aussehen eines Teils auf die anderen Tasten (Schrift bleibt). */
    public static void sameLookAs(Design d, String source, boolean keepEnter) {
        Style src = d.styleFor(source, null);
        java.util.List<String> targets = new java.util.ArrayList<>(java.util.Arrays.asList(LETTERS, SPECIAL, SPACE));
        if (!keepEnter) targets.add(ENTER);
        for (String t : targets) {
            if (t.equals(source)) continue;
            Style old = d.styleFor(t, null);
            Style n = src.copy();
            n.textColor = old.textColor;
            n.textSize = old.textSize;
            n.textWeight = old.textWeight;
            n.font = old.font;
            d.parts.put(t, n);
        }
    }

    /** Mischt zwei Farben (auch die Durchsichtigkeit). */
    static int mix(int a, int b, float f) {
        int aa = (a >>> 24), ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = (b >>> 24), br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        int na = Math.round(aa + (ba - aa) * f * 0.3f);
        return (na << 24) | (Math.round(ar + (br - ar) * f) << 16) | (Math.round(ag + (bg - ag) * f) << 8) | Math.round(ab + (bb - ab) * f);
    }

    /** Jede Buchstabentaste in einer eigenen Regenbogenfarbe. */
    private static void rainbow(Design d, Style let, boolean pastel) {
        String[] rows = {"q w e r t z u i o p ü", "a s d f g h j k l ö ä", "y x c v b n m"};
        for (String row : rows) {
            String[] keys = row.split(" ");
            for (int i = 0; i < keys.length; i++) {
                float hue = 360f * i / keys.length;
                int col = android.graphics.Color.HSVToColor(new float[]{hue, pastel ? 0.35f : 0.85f, pastel ? 1f : 0.95f});
                Style k = let.copy();
                k.color1 = col;
                k.color2 = android.graphics.Color.HSVToColor(new float[]{(hue + 25) % 360, pastel ? 0.45f : 0.9f, pastel ? 0.95f : 0.75f});
                k.gradient = true;
                d.parts.put("key:" + keys[i], k);
            }
        }
    }

    public static Design preset(String which) {
        Design d = new Design();
        d.name = which;
        Style bg = new Style(), bar = new Style(), let = new Style(), spec = new Style(), sp = new Style(), en = new Style();
        if (theme(which, d, bg, bar, let, spec, sp, en)) {
            spec.textSize = Math.max(18, Math.min(spec.textSize, 20));
            d.parts.put(BG, bg);
            d.parts.put(BAR, bar);
            d.parts.put(LETTERS, let);
            d.parts.put(SPECIAL, spec);
            d.parts.put(SPACE, sp);
            d.parts.put(ENTER, en);
            return d;
        }
        switch (which) {
            case "Regenbogen":
            case "Pastell-Regenbogen": {
                boolean pastel = which.startsWith("Pastell");
                bg.color1 = pastel ? 0xFFFFFFFF : 0xFF111111; bg.color2 = pastel ? 0xFFF3F0FF : 0xFF000000; bg.gradient = true;
                bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                let.color1 = pastel ? 0xFFFFFFFF : 0xFF2A2A2A; let.glass = 30; let.corner = 14; let.border = 0; let.shadow = 20; let.textColor = pastel ? 0xFF3A3A3A : 0xFFFFFFFF; let.textWeight = 700;
                spec.color1 = pastel ? 0xFFE9E6F5 : 0xFF2A2A2A; spec.glass = 0; spec.corner = 14; spec.border = 0; spec.textColor = pastel ? 0xFF3A3A3A : 0xFFFFFFFF;
                sp.color1 = pastel ? 0xFFFFFFFF : 0xFF2A2A2A; sp.glass = 0; sp.corner = 14; sp.border = 0; sp.textSize = 14; sp.textColor = pastel ? 0xFF8E8E93 : 0xFFBBBBBB;
                en.color1 = pastel ? 0xFFFFB3C7 : 0xFFFF2D55; en.color2 = pastel ? 0xFFB3D9FF : 0xFF5E5CE6; en.gradient = true; en.gradAngle = 90; en.glass = 0; en.corner = 14; en.border = 0;
                en.textColor = pastel ? 0xFF3A3A3A : 0xFFFFFFFF;
                bar.color1 = 0x00000000; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 17; bar.textColor = pastel ? 0xFF3A3A3A : 0xFFFFFFFF;
                rainbow(d, let, pastel);
                d.gap = 6;
                break;
            }
            case "Rot-Schwarz 1":
            case "Rot-Schwarz 2":
            case "Rot-Schwarz 3": {
                // alle Tasten gleich: wie die Sondertasten, ohne weißen Glanz
                int v = which.charAt(which.length() - 1) - '0';
                bg.color1 = 0xFF000000; bg.color2 = 0xFFF41A0A; bg.gradient = true; bg.gradAngle = 0;
                bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                for (Style k : new Style[]{let, spec, sp, en}) {
                    k.gradient = true; k.glass = 0; k.corner = 16; k.shadow = 30; k.glow = 0;
                    k.border = 8; k.borderColor = 0x55FFFFFF; k.borderGradient = false;
                    k.font = "serif"; k.textWeight = 400;
                    if (v == 3) {
                        k.color1 = 0xFF000000; k.color2 = 0xFFE00000; k.gradAngle = 0;
                    } else {
                        k.color1 = 0xFFF01A0A; k.color2 = 0xFF000000; k.gradAngle = 35;
                    }
                    k.textColor = v == 1 ? 0xFF000000 : 0xFFFFFFFF;
                    k.textSize = 26;
                }
                sp.textSize = 15;
                bar.color1 = 0x00000000; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 17;
                bar.textColor = 0xFFFFFFFF; bar.font = "serif";
                d.gap = 7;
                break;
            }
            case "Glas dunkel":
                bg.color1 = 0xE61C1C1E; bg.color2 = 0xF0000000; bg.gradient = true; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                let.color1 = 0x40FFFFFF; let.glass = 30; let.textColor = 0xFFFFFFFF; let.borderColor = 0x33FFFFFF;
                spec.color1 = 0x26FFFFFF; spec.glass = 20; spec.textColor = 0xFFFFFFFF; spec.borderColor = 0x22FFFFFF;
                sp.color1 = 0x40FFFFFF; sp.glass = 30; sp.textColor = 0xB3FFFFFF; sp.textSize = 14;
                en.color1 = 0xFF0A84FF; en.glass = 25; en.textColor = 0xFFFFFFFF; en.borderColor = 0x55FFFFFF;
                bar.color1 = 0x00000000; bar.textColor = 0xFFFFFFFF; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 17;
                break;
            case "Schreibmaschine": {
                bg.color1 = 0xFF34302F; bg.color2 = 0xFF1E1B1B; bg.gradient = true; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                for (Style k : new Style[]{let, spec, sp, en}) {
                    k.color1 = 0xFF2A2A2A; k.color2 = 0xFF020202; k.gradient = true; k.glass = 0; k.corner = 4;
                    k.border = 14; k.borderGradient = true; k.borderColor = 0xFFF2F2F2; k.borderColor2 = 0xFF5A5A5A;
                    k.shadow = 40; k.font = "schreibmaschine"; k.textColor = 0xFFE10600; k.textSize = 26;
                }
                spec.textColor = 0xFFEDEDED;
                sp.textColor = 0xFFEDEDED; sp.textSize = 18;
                en.textColor = 0xFFEDEDED;
                bar.color1 = 0x00000000; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textColor = 0xFFE10600; bar.textSize = 17; bar.font = "schreibmaschine";
                Style shiftKey = spec.copy();
                shiftKey.color1 = 0xFFFFFFFF; shiftKey.gradient = false; shiftKey.border = 0; shiftKey.textColor = 0xFFE10600; shiftKey.textSize = 30;
                d.parts.put("key:⇧", shiftKey);
                d.labelCase = 1;
                d.keyLayout = "qwerty";
                d.gap = 8;
                d.heightPct = 112;
                d.filledIcons = true;
                d.labels.put("?123", "123");
                d.widths.put("🌐", "0");
                // untere Reihe wie im Vorbild: 123 1,5 · ☺ 1 · , 1 · Leertaste 4 · . 1 · Enter 1,5
                d.widths.put("?123", "94");
                d.widths.put("ABC", "94");
                d.widths.put("Emoji", "91");
                d.widths.put("Leertaste", "111");
                d.widths.put("Enter", "75");
                d.gap = 7;
                d.altHints = false;
                d.toolbarItems = "gear,notes,gif,search,mic,sticker";
                d.spaceOneLanguage = true;
                break;
            }
            case "Neon":
                bg.color1 = 0xFF0B0221; bg.color2 = 0xFF1A0640; bg.gradient = true; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                let.color1 = 0x1A00E5FF; let.glass = 0; let.border = 14; let.borderColor = 0xFF00E5FF; let.glow = 60; let.textColor = 0xFF9FF6FF; let.shadow = 0;
                spec.color1 = 0x1AFF2BD6; spec.glass = 0; spec.border = 14; spec.borderColor = 0xFFFF2BD6; spec.glow = 60; spec.textColor = 0xFFFFA8F1; spec.shadow = 0;
                sp.color1 = 0x1A00E5FF; sp.glass = 0; sp.border = 14; sp.borderColor = 0xFF00E5FF; sp.glow = 40; sp.textColor = 0xFF9FF6FF; sp.textSize = 14; sp.shadow = 0;
                en.color1 = 0x66FF2BD6; en.glass = 0; en.border = 14; en.borderColor = 0xFFFF2BD6; en.glow = 80; en.textColor = 0xFFFFFFFF; en.shadow = 0;
                bar.color1 = 0x00000000; bar.textColor = 0xFF9FF6FF; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 17;
                break;
            case "Sonnenuntergang":
                bg.color1 = 0xFFFF9A62; bg.color2 = 0xFF7B4397; bg.gradient = true; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                let.color1 = 0x66FFFFFF; let.color2 = 0x1AFFFFFF; let.gradient = true; let.glass = 60; let.textColor = 0xFFFFFFFF; let.corner = 14;
                spec.color1 = 0x33FFFFFF; spec.glass = 40; spec.textColor = 0xFFFFFFFF; spec.corner = 14;
                sp.color1 = 0x66FFFFFF; sp.color2 = 0x1AFFFFFF; sp.gradient = true; sp.gradAngle = 90; sp.glass = 60; sp.textColor = 0xFFFFFFFF; sp.textSize = 14; sp.corner = 14;
                en.color1 = 0xFFFFFFFF; en.glass = 0; en.textColor = 0xFF7B4397; en.corner = 14; en.textWeight = 700;
                bar.color1 = 0x00000000; bar.textColor = 0xFFFFFFFF; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 17;
                break;
            case "Klassisch":
                bg.color1 = 0xFFD1D3D9; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                let.color1 = 0xFFFFFFFF; let.glass = 0; let.border = 0; let.shadow = 30; let.corner = 6;
                spec.color1 = 0xFFADB3BC; spec.glass = 0; spec.border = 0; spec.shadow = 30; spec.corner = 6;
                sp.color1 = 0xFFFFFFFF; sp.glass = 0; sp.border = 0; sp.shadow = 30; sp.corner = 6; sp.textSize = 14; sp.textColor = 0xFF8E8E93;
                en.color1 = 0xFF007AFF; en.glass = 0; en.border = 0; en.shadow = 30; en.corner = 6; en.textColor = 0xFFFFFFFF;
                bar.color1 = 0x00000000; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 17;
                break;
            case "Galaxie": {
                bg.color1 = 0xFF0D0B2E; bg.color2 = 0xFF3A1C71; bg.gradient = true; bg.gradAngle = 160; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                for (Style k : new Style[]{let, spec, sp}) {
                    k.color1 = 0x33B388FF; k.color2 = 0x0D6A5CFF; k.gradient = true; k.glass = 35; k.corner = 16;
                    k.border = 10; k.borderColor = 0x88D7C2FF; k.glow = 25; k.shadow = 0; k.textColor = 0xFFF1E9FF; k.font = "zukunft"; k.textSize = 19;
                }
                spec.textColor = 0xFFD7C2FF;
                sp.textSize = 13;
                en.color1 = 0xFFFF6FD8; en.color2 = 0xFF6A5CFF; en.gradient = true; en.gradAngle = 90; en.glass = 30; en.corner = 16;
                en.textColor = 0xFFFFFFFF; en.glow = 60; en.borderColor = 0xFFFF6FD8; en.border = 0;
                bar.color1 = 0x00000000; bar.textColor = 0xFFF1E9FF; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 17;
                d.gap = 7;
                break;
            }
            case "Aurora": {
                bg.color1 = 0xFF051923; bg.color2 = 0xFF0B3D2E; bg.gradient = true; bg.gradAngle = 200; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                for (Style k : new Style[]{let, spec, sp, en}) {
                    k.color1 = 0x4D2EF2B6; k.color2 = 0x1A33A1FD; k.gradient = true; k.gradAngle = 45; k.glass = 50; k.corner = 20;
                    k.border = 8; k.borderColor = 0x8858F5C4; k.shadow = 0; k.textColor = 0xFFE6FFF7; k.textSize = 22;
                }
                spec.color1 = 0x2633A1FD; spec.textColor = 0xFFB8FFE8;
                sp.textSize = 14;
                en.color1 = 0xFF2EF2B6; en.color2 = 0xFF33A1FD; en.textColor = 0xFF052A22; en.textWeight = 700; en.glow = 45; en.borderColor = 0xFF2EF2B6;
                bar.color1 = 0x00000000; bar.textColor = 0xFFB8FFE8; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 17;
                d.gap = 8;
                break;
            }
            case "Lava": {
                bg.color1 = 0xFF140504; bg.color2 = 0xFF3B0A02; bg.gradient = true; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                for (Style k : new Style[]{let, spec, sp}) {
                    k.color1 = 0xFF2A0E08; k.color2 = 0xFF120504; k.gradient = true; k.glass = 0; k.corner = 10;
                    k.border = 14; k.borderGradient = true; k.borderColor = 0xFFFFB020; k.borderColor2 = 0xFFFF2E00; k.glow = 35; k.shadow = 0;
                    k.textColor = 0xFFFFC46B; k.textWeight = 700; k.textSize = 22;
                }
                spec.textColor = 0xFFFF7A3D;
                sp.textSize = 14;
                en.color1 = 0xFFFFB020; en.color2 = 0xFFFF2E00; en.gradient = true; en.gradAngle = 0; en.glass = 0; en.corner = 10;
                en.textColor = 0xFF240600; en.glow = 70; en.borderColor = 0xFFFF5A00; en.border = 0;
                bar.color1 = 0x00000000; bar.textColor = 0xFFFFC46B; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 17;
                break;
            }
            case "Bonbon": {
                bg.color1 = 0xFFFFE3F1; bg.color2 = 0xFFD9F5FF; bg.gradient = true; bg.gradAngle = 135; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                let.color1 = 0xFFFFFFFF; let.glass = 0; let.corner = 40; let.border = 0; let.shadow = 25; let.textColor = 0xFFE5559B; let.font = "weich"; let.textWeight = 600; let.textSize = 23;
                spec.color1 = 0xFFFFC2DF; spec.glass = 0; spec.corner = 40; spec.border = 0; spec.shadow = 25; spec.textColor = 0xFFFFFFFF; spec.font = "weich"; spec.textWeight = 600;
                sp.color1 = 0xFFFFFFFF; sp.glass = 0; sp.corner = 40; sp.border = 0; sp.shadow = 25; sp.textColor = 0xFFB5A6C9; sp.font = "weich"; sp.textSize = 15;
                en.color1 = 0xFF8FD8FF; en.color2 = 0xFFFF8CC6; en.gradient = true; en.gradAngle = 90; en.glass = 0; en.corner = 40; en.border = 0; en.shadow = 25; en.textColor = 0xFFFFFFFF;
                bar.color1 = 0x00000000; bar.textColor = 0xFFE5559B; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 17; bar.font = "weich";
                d.gap = 8;
                break;
            }
            case "Retro-Game": {
                bg.color1 = 0xFF0F1A0F; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                for (Style k : new Style[]{let, spec, sp, en}) {
                    k.color1 = 0xFF132613; k.glass = 0; k.corner = 0; k.border = 20; k.borderColor = 0xFF39FF14; k.shadow = 0; k.glow = 20;
                    k.textColor = 0xFF39FF14; k.font = "pixel"; k.textSize = 15;
                }
                spec.borderColor = 0xFF1FA80B; spec.textColor = 0xFF1FA80B; spec.textSize = 14;
                sp.textSize = 10;
                en.color1 = 0xFF39FF14; en.textColor = 0xFF0F1A0F; en.glow = 50;
                bar.color1 = 0x00000000; bar.textColor = 0xFF39FF14; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 12; bar.font = "pixel";
                d.labelCase = 1;
                d.gap = 7;
                break;
            }
            case "Gold": {
                bg.color1 = 0xFF0A0A0A; bg.color2 = 0xFF1C1710; bg.gradient = true; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                for (Style k : new Style[]{let, spec, sp}) {
                    k.color1 = 0xFF1A1A1A; k.color2 = 0xFF050505; k.gradient = true; k.glass = 0; k.corner = 8;
                    k.border = 16; k.borderGradient = true; k.borderColor = 0xFFFFE8A3; k.borderColor2 = 0xFF8A6417; k.shadow = 40;
                    k.textColor = 0xFFE9C46A; k.font = "serif"; k.textSize = 22;
                }
                sp.textSize = 15;
                en.color1 = 0xFFFFE8A3; en.color2 = 0xFFB8862B; en.gradient = true; en.glass = 0; en.corner = 8; en.border = 0; en.textColor = 0xFF1A1206; en.shadow = 40;
                bar.color1 = 0x00000000; bar.textColor = 0xFFE9C46A; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 17; bar.font = "serif";
                break;
            }
            case "Ozean": {
                bg.color1 = 0xFF00B4DB; bg.color2 = 0xFF0052A2; bg.gradient = true; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                for (Style k : new Style[]{let, spec, sp}) {
                    k.color1 = 0x59FFFFFF; k.color2 = 0x14FFFFFF; k.gradient = true; k.glass = 70; k.corner = 22;
                    k.border = 10; k.borderColor = 0x99FFFFFF; k.shadow = 15; k.textColor = 0xFFFFFFFF; k.textSize = 22;
                }
                spec.color1 = 0x33FFFFFF;
                sp.textSize = 14;
                en.color1 = 0xFFFFFFFF; en.glass = 0; en.corner = 22; en.border = 0; en.textColor = 0xFF0077B6; en.textWeight = 700;
                bar.color1 = 0x00000000; bar.textColor = 0xFFFFFFFF; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 17;
                d.gap = 7;
                break;
            }
            case "Eis": {
                bg.color1 = 0xFFE8F4FF; bg.color2 = 0xFFC9DDF2; bg.gradient = true; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                for (Style k : new Style[]{let, spec, sp}) {
                    k.color1 = 0x80FFFFFF; k.color2 = 0x26BFE3FF; k.gradient = true; k.gradAngle = 30; k.glass = 85; k.corner = 12;
                    k.border = 12; k.borderColor = 0xFFFFFFFF; k.shadow = 10; k.textColor = 0xFF2B5D8A; k.textWeight = 300; k.textSize = 23;
                }
                spec.textColor = 0xFF6F9CC4;
                sp.textSize = 14;
                en.color1 = 0xFF7CC6FF; en.color2 = 0xFFB9E2FF; en.gradient = true; en.glass = 60; en.corner = 12; en.textColor = 0xFFFFFFFF; en.border = 12; en.borderColor = 0xFFFFFFFF;
                bar.color1 = 0x00000000; bar.textColor = 0xFF2B5D8A; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 17;
                break;
            }
            case "Cyber": {
                bg.color1 = 0xFF0A0A0F; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                for (Style k : new Style[]{let, spec, sp}) {
                    k.color1 = 0xFF15151F; k.glass = 0; k.corner = 2; k.border = 12; k.borderColor = 0xFFFCEE0A; k.shadow = 0;
                    k.textColor = 0xFFFCEE0A; k.font = "plakat"; k.textSize = 26;
                }
                spec.borderColor = 0xFF00F0FF; spec.textColor = 0xFF00F0FF;
                sp.textSize = 18; sp.italic = 15;
                en.color1 = 0xFFFCEE0A; en.glass = 0; en.corner = 2; en.border = 0; en.textColor = 0xFF0A0A0F; en.glow = 40; en.borderColor = 0xFFFCEE0A;
                bar.color1 = 0x00000000; bar.textColor = 0xFFFCEE0A; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 19; bar.font = "plakat";
                d.labelCase = 1;
                d.gap = 6;
                break;
            }
            case "Holz": {
                bg.color1 = 0xFF6B4226; bg.color2 = 0xFF3E2414; bg.gradient = true; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                for (Style k : new Style[]{let, spec, sp}) {
                    k.color1 = 0xFFF3E3C3; k.color2 = 0xFFD9BF8F; k.gradient = true; k.glass = 0; k.corner = 9;
                    k.border = 8; k.borderColor = 0xFF8B5E34; k.shadow = 55; k.textColor = 0xFF4A2C17; k.font = "handschrift"; k.textSize = 22;
                }
                spec.color1 = 0xFFD9BF8F; spec.color2 = 0xFFB8935A;
                sp.textSize = 16;
                en.color1 = 0xFF8B5E34; en.glass = 0; en.corner = 9; en.border = 0; en.shadow = 55; en.textColor = 0xFFF3E3C3;
                bar.color1 = 0x00000000; bar.textColor = 0xFFF3E3C3; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 18; bar.font = "handschrift";
                break;
            }
            default: // Glas hell
                bg.color1 = 0xD9E9ECF2; bg.color2 = 0xE6D6DAE3; bg.gradient = true; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                let.color1 = 0xD9FFFFFF; let.glass = 55; let.borderColor = 0x99FFFFFF; let.shadow = 18;
                spec.color1 = 0x8CFFFFFF; spec.glass = 40; spec.borderColor = 0x66FFFFFF; spec.shadow = 12;
                sp.color1 = 0xD9FFFFFF; sp.glass = 55; sp.textSize = 14; sp.textColor = 0xFF8E8E93;
                en.color1 = 0xFF0A84FF; en.color2 = 0xFF5E5CE6; en.gradient = true; en.gradAngle = 90; en.glass = 35; en.textColor = 0xFFFFFFFF;
                bar.color1 = 0x00000000; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 17;
                break;
        }
        if (spec.textSize == 22 || which.equals("Schreibmaschine")) spec.textSize = 20;
        d.parts.put(BG, bg);
        d.parts.put(BAR, bar);
        d.parts.put(LETTERS, let);
        d.parts.put(SPECIAL, spec);
        d.parts.put(SPACE, sp);
        d.parts.put(ENTER, en);
        return d;
    }
}

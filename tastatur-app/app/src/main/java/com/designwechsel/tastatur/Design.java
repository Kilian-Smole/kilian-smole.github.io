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
        for (String g : GROUPS) d.styleFor(g, null);
        return d;
    }

    // ---------- Vorlagen (nur Startpunkte, danach ist alles frei änderbar) ----------

    public static final String[] PRESETS = {"Glas hell", "Glas dunkel", "Neon", "Sonnenuntergang", "Klassisch"};

    public static Design preset(String which) {
        Design d = new Design();
        d.name = which;
        Style bg = new Style(), bar = new Style(), let = new Style(), spec = new Style(), sp = new Style(), en = new Style();
        switch (which) {
            case "Glas dunkel":
                bg.color1 = 0xE61C1C1E; bg.color2 = 0xF0000000; bg.gradient = true; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                let.color1 = 0x40FFFFFF; let.glass = 30; let.textColor = 0xFFFFFFFF; let.borderColor = 0x33FFFFFF;
                spec.color1 = 0x26FFFFFF; spec.glass = 20; spec.textColor = 0xFFFFFFFF; spec.borderColor = 0x22FFFFFF;
                sp.color1 = 0x40FFFFFF; sp.glass = 30; sp.textColor = 0xB3FFFFFF; sp.textSize = 14;
                en.color1 = 0xFF0A84FF; en.glass = 25; en.textColor = 0xFFFFFFFF; en.borderColor = 0x55FFFFFF;
                bar.color1 = 0x00000000; bar.textColor = 0xFFFFFFFF; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 17;
                break;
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
            default: // Glas hell
                bg.color1 = 0xD9E9ECF2; bg.color2 = 0xE6D6DAE3; bg.gradient = true; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                let.color1 = 0xD9FFFFFF; let.glass = 55; let.borderColor = 0x99FFFFFF; let.shadow = 18;
                spec.color1 = 0x8CFFFFFF; spec.glass = 40; spec.borderColor = 0x66FFFFFF; spec.shadow = 12;
                sp.color1 = 0xD9FFFFFF; sp.glass = 55; sp.textSize = 14; sp.textColor = 0xFF8E8E93;
                en.color1 = 0xFF0A84FF; en.color2 = 0xFF5E5CE6; en.gradient = true; en.gradAngle = 90; en.glass = 35; en.textColor = 0xFFFFFFFF;
                bar.color1 = 0x00000000; bar.glass = 0; bar.border = 0; bar.shadow = 0; bar.textSize = 17;
                break;
        }
        spec.textSize = 20;
        d.parts.put(BG, bg);
        d.parts.put(BAR, bar);
        d.parts.put(LETTERS, let);
        d.parts.put(SPECIAL, spec);
        d.parts.put(SPACE, sp);
        d.parts.put(ENTER, en);
        return d;
    }
}

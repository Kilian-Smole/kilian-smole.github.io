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
            "Galaxie", "Aurora", "Lava", "Bonbon", "Retro-Game", "Gold", "Ozean", "Eis", "Cyber", "Holz"};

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
            case "Schreibmaschine": {
                bg.color1 = 0xFF34302F; bg.color2 = 0xFF1E1B1B; bg.gradient = true; bg.glass = 0; bg.border = 0; bg.shadow = 0; bg.corner = 0;
                for (Style k : new Style[]{let, spec, sp, en}) {
                    k.color1 = 0xFF2A2A2A; k.color2 = 0xFF020202; k.gradient = true; k.glass = 0; k.corner = 7;
                    k.border = 22; k.borderGradient = true; k.borderColor = 0xFFF2F2F2; k.borderColor2 = 0xFF5A5A5A;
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

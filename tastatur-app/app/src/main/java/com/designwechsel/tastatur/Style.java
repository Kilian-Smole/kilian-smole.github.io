package com.designwechsel.tastatur;

import org.json.JSONException;
import org.json.JSONObject;

/** Aussehen eines Teils der Tastatur (eine Tastengruppe, eine einzelne Taste, der Hintergrund ...). */
public class Style {
    /** Hauptfarbe mit Durchsichtigkeit (ARGB). */
    public int color1 = 0xCCFFFFFF;
    /** Zweite Farbe für den Verlauf (ARGB, eigene Durchsichtigkeit). */
    public int color2 = 0x66FFFFFF;
    public boolean gradient = false;
    /** Richtung des Verlaufs in Grad: 0 = oben nach unten, 90 = links nach rechts. */
    public int gradAngle = 0;
    /** Glas-Stärke 0..100: heller Schleier und Lichtkante. */
    public int glass = 40;
    /** Ecken-Rundung in dp. */
    public int corner = 10;
    /** Rand-Dicke in Zehntel-dp. */
    public int border = 6;
    public int borderColor = 0x55FFFFFF;
    /** Zweite Randfarbe für einen Rand mit Verlauf (z.B. Chrom/Silber). */
    public int borderColor2 = 0x22FFFFFF;
    public boolean borderGradient = false;
    /** Schatten 0..100. */
    public int shadow = 20;
    /** Leuchten 0..100 (farbiger Schein in der Hauptfarbe). */
    public int glow = 0;
    public int textColor = 0xFF1C1C1E;
    /** Schriftgröße in sp. */
    public int textSize = 22;
    /** Schriftdicke 100..900. */
    public int textWeight = 400;
    /** sans, serif, mono, condensed, rund, schreibmaschine, pixel, handschrift, plakat, zukunft, weich */
    public String font = "sans";
    /** Schräge 0..30. */
    public int italic = 0;
    /** Breite der Buchstaben in Prozent (Stauchen/Strecken), 60..160. */
    public int textScaleX = 100;

    public Style copy() {
        try {
            return fromJson(toJson());
        } catch (JSONException e) {
            throw new RuntimeException(e);
        }
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("c1", color1);
        o.put("c2", color2);
        o.put("grad", gradient);
        o.put("angle", gradAngle);
        o.put("glass", glass);
        o.put("corner", corner);
        o.put("border", border);
        o.put("borderColor", borderColor);
        o.put("borderColor2", borderColor2);
        o.put("borderGrad", borderGradient);
        o.put("shadow", shadow);
        o.put("glow", glow);
        o.put("text", textColor);
        o.put("size", textSize);
        o.put("weight", textWeight);
        o.put("font", font);
        o.put("italic", italic);
        o.put("scaleX", textScaleX);
        return o;
    }

    public static Style fromJson(JSONObject o) {
        Style s = new Style();
        s.color1 = o.optInt("c1", s.color1);
        s.color2 = o.optInt("c2", s.color2);
        s.gradient = o.optBoolean("grad", s.gradient);
        s.gradAngle = o.optInt("angle", s.gradAngle);
        s.glass = o.optInt("glass", s.glass);
        s.corner = o.optInt("corner", s.corner);
        s.border = o.optInt("border", s.border);
        s.borderColor = o.optInt("borderColor", s.borderColor);
        s.borderColor2 = o.optInt("borderColor2", s.borderColor2);
        s.borderGradient = o.optBoolean("borderGrad", s.borderGradient);
        s.shadow = o.optInt("shadow", s.shadow);
        s.glow = o.optInt("glow", s.glow);
        s.textColor = o.optInt("text", s.textColor);
        s.textSize = o.optInt("size", s.textSize);
        s.textWeight = o.optInt("weight", s.textWeight);
        s.font = o.optString("font", s.font);
        s.italic = o.optInt("italic", s.italic);
        s.textScaleX = o.optInt("scaleX", s.textScaleX);
        return s;
    }
}

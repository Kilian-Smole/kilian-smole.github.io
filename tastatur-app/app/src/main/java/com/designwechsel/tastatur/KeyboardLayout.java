package com.designwechsel.tastatur;

import java.util.ArrayList;
import java.util.List;

/** Tastenanordnungen: Buchstaben (QWERTZ), Zeichen, Zahlen und Telefon. */
public class KeyboardLayout {
    public static final int CHAR = 0, SHIFT = 1, DELETE = 2, MODE = 3, SPACE = 4, ENTER = 5, GLOBE = 6, MODE2 = 7, ABC = 8;

    public static final int LETTERS = 0, SYMBOLS = 1, SYMBOLS2 = 2, NUMBER = 3, PHONE = 4;

    /** Feldarten, die die Anordnung beeinflussen. */
    public static final int FIELD_TEXT = 0, FIELD_EMAIL = 1, FIELD_URL = 2;

    public static class Key {
        public String label;      // was auf der Taste steht
        public String text;       // was eingegeben wird
        public int type;
        public float units;       // relative Breite
        public String group;      // Stil-Gruppe
        public String[] alts;     // lange drücken
        // berechnete Position in Pixeln
        public float x, y, w, h;

        Key(String label, String text, int type, float units, String group, String[] alts) {
            this.label = label;
            this.text = text;
            this.type = type;
            this.units = units;
            this.group = group;
            this.alts = alts;
        }

        /** Kennung für Einzeltasten-Stile. */
        public String id() {
            switch (type) {
                case SHIFT: return "⇧";
                case DELETE: return "⌫";
                case SPACE: return "Leertaste";
                case ENTER: return "Enter";
                case GLOBE: return "🌐";
                default: return label.toLowerCase();
            }
        }

        public boolean isLetter() {
            return type == CHAR && text != null && text.length() == 1 && Character.isLetter(text.charAt(0));
        }

        public boolean contains(float px, float py) {
            return px >= x && px < x + w && py >= y && py < y + h;
        }
    }

    public final List<List<Key>> rows = new ArrayList<>();
    public final int mode;

    private KeyboardLayout(int mode) {
        this.mode = mode;
    }

    private static Key ch(String s, String... alts) {
        return new Key(s, s, CHAR, 1f, Design.LETTERS, alts.length == 0 ? null : alts);
    }

    private static Key sp(String label, int type, float units) {
        return new Key(label, null, type, units, Design.SPECIAL, null);
    }

    private static List<Key> row(String chars) {
        List<Key> r = new ArrayList<>();
        for (String c : chars.split(" ")) r.add(alts(c));
        return r;
    }

    private static Key alts(String c) {
        switch (c) {
            case "a": return ch(c, "ä", "à", "á", "â", "æ", "å");
            case "o": return ch(c, "ö", "ó", "ò", "ô", "ø", "œ");
            case "u": return ch(c, "ü", "ú", "ù", "û");
            case "s": return ch(c, "ß", "ś", "š", "$");
            case "e": return ch(c, "é", "è", "ê", "ë", "€");
            case "i": return ch(c, "í", "ì", "î", "ï");
            case "c": return ch(c, "ç", "ć", "č");
            case "n": return ch(c, "ñ", "ń");
            case "z": return ch(c, "ž", "ź", "ż");
            case "y": return ch(c, "ý", "ÿ");
            case "l": return ch(c, "ł");
            case "1": return ch(c, "¹", "½", "⅓", "¼");
            case "2": return ch(c, "²", "⅔");
            case "3": return ch(c, "³", "¾");
            case "0": return ch(c, "°", "∅");
            case "-": return ch(c, "–", "—", "_", "·");
            case "€": return ch(c, "$", "£", "¥", "¢");
            case "!": return ch(c, "¡");
            case "?": return ch(c, "¿");
            case "\"": return ch(c, "„", "“", "”", "«", "»");
            case "'": return ch(c, "‚", "‘", "’", "‹", "›");
            default: return ch(c);
        }
    }

    private static Key period() {
        return ch(".", ",", "?", "!", ":", ";", "-", "…", "'", "\"");
    }

    private static Key enter(String label) {
        return new Key(label, "\n", ENTER, 2f, Design.ENTER, null);
    }

    public static KeyboardLayout build(int mode, int field, boolean numberRow, String enterLabel) {
        KeyboardLayout k = new KeyboardLayout(mode);
        switch (mode) {
            case NUMBER: {
                k.rows.add(row("1 2 3 -"));
                k.rows.add(row("4 5 6 ,"));
                k.rows.add(row("7 8 9 ."));
                List<Key> r = new ArrayList<>();
                r.add(sp("ABC", ABC, 1f));
                r.add(ch("0"));
                r.add(sp("⌫", DELETE, 1f));
                r.add(enter(enterLabel));
                r.get(3).units = 1f;
                k.rows.add(r);
                return k;
            }
            case PHONE: {
                k.rows.add(row("1 2 3 +"));
                k.rows.add(row("4 5 6 *"));
                k.rows.add(row("7 8 9 #"));
                List<Key> r = new ArrayList<>();
                r.add(sp("ABC", ABC, 1f));
                r.add(ch("0"));
                r.add(sp("⌫", DELETE, 1f));
                Key e = enter(enterLabel);
                e.units = 1f;
                r.add(e);
                k.rows.add(r);
                return k;
            }
            case SYMBOLS: {
                k.rows.add(row("1 2 3 4 5 6 7 8 9 0"));
                k.rows.add(row("@ # € _ & - + ( ) /"));
                List<Key> r3 = new ArrayList<>();
                r3.add(sp("=\\<", MODE2, 1.5f));
                r3.addAll(row("* \" ' : ; ! ?"));
                r3.add(sp("⌫", DELETE, 1.5f));
                k.rows.add(r3);
                k.rows.add(bottom(field, "ABC", enterLabel));
                return k;
            }
            case SYMBOLS2: {
                k.rows.add(row("~ ` | • √ π ÷ × ¶ ∆"));
                k.rows.add(row("£ ¥ $ ¢ ^ ° = { } \\"));
                List<Key> r3 = new ArrayList<>();
                r3.add(sp("?123", MODE, 1.5f));
                r3.addAll(row("% © ® ™ [ ] < >"));
                r3.add(sp("⌫", DELETE, 1.5f));
                k.rows.add(r3);
                k.rows.add(bottom(field, "ABC", enterLabel));
                return k;
            }
            default: {
                if (numberRow) {
                    List<Key> nr = row("1 2 3 4 5 6 7 8 9 0");
                    for (Key key : nr) key.group = Design.SPECIAL;
                    k.rows.add(nr);
                }
                k.rows.add(row("q w e r t z u i o p ü"));
                k.rows.add(row("a s d f g h j k l ö ä"));
                List<Key> r3 = new ArrayList<>();
                r3.add(sp("⇧", SHIFT, 1.6f));
                r3.addAll(row("y x c v b n m"));
                if (field == FIELD_EMAIL) r3.add(ch("-", "_"));
                else r3.add(ch("ß"));
                r3.add(sp("⌫", DELETE, 1.6f));
                k.rows.add(r3);
                k.rows.add(bottom(field, "?123", enterLabel));
                return k;
            }
        }
    }

    private static List<Key> bottom(int field, String modeLabel, String enterLabel) {
        List<Key> r = new ArrayList<>();
        r.add(sp(modeLabel, modeLabel.equals("ABC") ? ABC : MODE, 1.6f));
        if (field == FIELD_EMAIL) r.add(ch("@"));
        else if (field == FIELD_URL) r.add(ch("/"));
        else r.add(ch(",", ";", ":", "\"", "'"));
        r.add(sp("🌐", GLOBE, 1.1f));
        Key space = new Key("", " ", SPACE, field == FIELD_TEXT ? 4.7f : 3.7f, Design.SPACE, null);
        r.add(space);
        if (field == FIELD_EMAIL || field == FIELD_URL) r.add(ch(field == FIELD_EMAIL ? ".de" : ".com", ".de", ".com", ".at", ".ch", ".org", ".net"));
        r.add(period());
        r.add(enter(enterLabel));
        return r;
    }

    /** Positionen berechnen. Jede Reihe füllt die volle Breite. */
    public void layout(float left, float top, float width, float rowHeight, float gap) {
        float y = top;
        for (List<Key> r : rows) {
            float total = 0;
            for (Key key : r) total += key.units;
            // kurze Reihen (z.B. mittlere Buchstabenreihe) behalten die Tastenbreite der vollen Reihe
            float unit = width / Math.max(total, 1f);
            float x = left;
            for (Key key : r) {
                key.x = x + gap / 2f;
                key.y = y + gap / 2f;
                key.w = key.units * unit - gap;
                key.h = rowHeight - gap;
                x += key.units * unit;
            }
            y += rowHeight;
        }
    }

    public Key find(float x, float y) {
        Key best = null;
        float bestD = Float.MAX_VALUE;
        for (List<Key> r : rows) {
            for (Key k : r) {
                if (k.contains(x, y)) return k;
                float cx = k.x + k.w / 2f, cy = k.y + k.h / 2f;
                float d = (cx - x) * (cx - x) + (cy - y) * (cy - y);
                if (d < bestD) {
                    bestD = d;
                    best = k;
                }
            }
        }
        return best;
    }
}

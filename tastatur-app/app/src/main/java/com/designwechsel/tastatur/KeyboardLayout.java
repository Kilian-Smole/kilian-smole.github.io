package com.designwechsel.tastatur;

import java.util.ArrayList;
import java.util.List;

/** Tastenanordnungen: Buchstaben (QWERTZ), Zeichen, Zahlen und Telefon. */
public class KeyboardLayout {
    public static final int CHAR = 0, SHIFT = 1, DELETE = 2, MODE = 3, SPACE = 4, ENTER = 5, GLOBE = 6, MODE2 = 7, ABC = 8, EMOJI = 9, CATEGORY = 10;

    public static final int LETTERS = 0, SYMBOLS = 1, SYMBOLS2 = 2, NUMBER = 3, PHONE = 4, EMOJIS = 5;

    /** Feldarten, die die Anordnung beeinflussen. */
    public static final int FIELD_TEXT = 0, FIELD_EMAIL = 1, FIELD_URL = 2;

    public static class Key {
        public String label;      // was auf der Taste steht
        public String text;       // was eingegeben wird
        public int type;
        public float units;       // relative Breite
        public String group;      // Stil-Gruppe
        public String[] alts;     // lange drücken
        public String baseId;     // Kennung, bleibt auch bei eigener Beschriftung gleich
        public boolean customLabel;
        public int page;          // für Emoji-Kategorien
        public float size = 1f;   // sichtbare Größe im eigenen Platz (0.3 bis 1)
        public float rowScale = 1f; // Höhe der Reihe (1 = normal)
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

        /** Kennung für Einzeltasten-Stile und eigene Zeichen. */
        public String id() {
            if (baseId != null) return baseId;
            switch (type) {
                case SHIFT: return "⇧";
                case DELETE: return "⌫";
                case SPACE: return "Leertaste";
                case ENTER: return "Enter";
                case GLOBE: return "🌐";
                case EMOJI: return "Emoji";
                case MODE: return "?123";
                case ABC: return "ABC";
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

    /** Baut die Anordnung und setzt eigene Beschriftungen/Zeichen aus dem Design ein. */
    public static KeyboardLayout build(int mode, int field, Design d, String enterLabel) {
        return build(mode, field, d, enterLabel, 0);
    }

    public static KeyboardLayout build(int mode, int field, Design d, String enterLabel, int emojiPage) {
        return build(mode, field, d, enterLabel, emojiPage, "de");
    }

    /** @param lang aktive Sprache: bestimmt die Belegung, wenn das Design "Passend zur Sprache" hat. */
    public static KeyboardLayout build(int mode, int field, Design d, String enterLabel, int emojiPage, String lang) {
        KeyboardLayout k = raw(mode, field, d, enterLabel, emojiPage, lang);
        // eigene Reihen: nur die Zeichen-Tasten werden ersetzt, Sondertasten am Rand bleiben
        if (mode != EMOJIS) {
            for (int ri = 0; ri < k.rows.size(); ri++) {
                String ov = d.rows.get(mode + ":" + ri);
                if (ov == null || ov.trim().isEmpty()) continue;
                List<Key> r = k.rows.get(ri);
                boolean hasSpace = false;
                for (Key key : r) if (key.type == SPACE) hasSpace = true;
                if (hasSpace) continue;
                int first = -1, last = -1;
                for (int i = 0; i < r.size(); i++) if (r.get(i).type == CHAR) { if (first < 0) first = i; last = i; }
                List<Key> nr = new ArrayList<>(r.subList(0, Math.max(first, 0)));
                String group = first >= 0 ? r.get(first).group : Design.LETTERS;
                for (String t : ov.trim().split("\\s+")) {
                    Key nk = alts(t);
                    nk.group = group;
                    nr.add(nk);
                }
                if (last >= 0) nr.addAll(r.subList(last + 1, r.size()));
                k.rows.set(ri, nr);
            }
        }
        for (List<Key> r : k.rows) {
            for (Key key : r) {
                key.baseId = key.id();
                String lab = d.labels.get(key.baseId);
                if (lab != null && !lab.isEmpty()) {
                    key.label = lab;
                    key.customLabel = true;
                }
                String wd = d.widths.get(key.baseId);
                if (wd != null) {
                    try {
                        key.units = key.units * Integer.parseInt(wd) / 100f;
                    } catch (NumberFormatException ignored) {
                    }
                }
                String out = d.outputs.get(key.baseId);
                if (out != null && !out.isEmpty() && (key.type == CHAR || key.type == SPACE)) {
                    key.text = out;
                    key.type = CHAR;
                    if (!key.customLabel) {
                        key.label = out;
                        key.customLabel = true;
                    }
                }
            }
        }
        // Reihenhöhe und Tastengröße
        for (int ri = 0; ri < k.rows.size(); ri++) {
            float rs = pct(d.heights.get(mode + ":" + ri), 1f);
            for (Key key : k.rows.get(ri)) {
                key.rowScale = Math.max(0.4f, Math.min(2.5f, rs));
                key.size = Math.max(0.3f, Math.min(1f, pct(d.sizes.get(key.id()), 1f)));
            }
        }
        // ausgeblendete Tasten (Breite 0) entfernen
        for (List<Key> r : k.rows) r.removeIf(key -> key.units <= 0.01f);
        k.rows.removeIf(List::isEmpty);
        return k;
    }

    private static float pct(String v, float def) {
        if (v == null) return def;
        try {
            return Integer.parseInt(v) / 100f;
        } catch (NumberFormatException e) {
            return def;
        }
    }

    /** Summe aller Reihenhöhen (1 = eine normale Reihe). */
    public float totalRows() {
        float t = 0;
        for (List<Key> r : rows) t += r.isEmpty() ? 1f : r.get(0).rowScale;
        return t;
    }

    /** Die Zeichen einer Reihe (für das Bearbeiten). */
    public String rowText(int ri) {
        if (ri < 0 || ri >= rows.size()) return "";
        StringBuilder sb = new StringBuilder();
        for (Key key : rows.get(ri)) {
            if (key.type != CHAR || key.text == null) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(key.text);
        }
        return sb.toString();
    }

    private static KeyboardLayout raw(int mode, int field, Design d, String enterLabel, int emojiPage, String lang) {
        boolean numberRow = d.numberRow;
        KeyboardLayout k = new KeyboardLayout(mode);
        if (mode == EMOJIS) return emojis(k, emojiPage);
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
                k.rows.add(bottom(field, "ABC", enterLabel, d.emojiKey));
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
                k.rows.add(bottom(field, "ABC", enterLabel, d.emojiKey));
                return k;
            }
            default: {
                if (d.extraRow != null && !d.extraRow.trim().isEmpty()) {
                    List<Key> er = new ArrayList<>();
                    for (String t : d.extraRow.trim().split("\\s+")) er.add(new Key(t, t, CHAR, 1f, Design.SPECIAL, null));
                    k.rows.add(er);
                }
                if (numberRow) {
                    List<Key> nr = row("1 2 3 4 5 6 7 8 9 0");
                    for (Key key : nr) key.group = Design.SPECIAL;
                    k.rows.add(nr);
                }
                String lay = d.keyLayout == null || d.keyLayout.isEmpty() || d.keyLayout.equals("auto") ? Sprachen.layout(lang) : d.keyLayout;
                String[] lr = Sprachen.rows(lay);
                List<Key> top = row(lr[0]);
                // lange drücken auf die oberste Reihe: Zahlen 1 2 3 ... 0
                if (!numberRow) {
                    for (int i = 0; i < top.size() && i < 10; i++) {
                        Key key = top.get(i);
                        String digit = String.valueOf((i + 1) % 10);
                        String[] old = key.alts == null ? new String[0] : key.alts;
                        String[] na = new String[old.length + 1];
                        na[0] = digit;
                        System.arraycopy(old, 0, na, 1, old.length);
                        key.alts = na;
                    }
                }
                k.rows.add(top);
                k.rows.add(row(lr[1]));
                boolean qwertz = lay.equals("qwertz");
                List<Key> r3 = new ArrayList<>();
                List<Key> letters3 = row(lr[2]);
                int n3 = letters3.size() + (qwertz && field == FIELD_EMAIL ? 1 : 0);
                float sw = n3 >= 9 ? 1.2f : (n3 >= 8 ? 1.6f : 1.5f);
                r3.add(sp("⇧", SHIFT, sw));
                r3.addAll(letters3);
                if (qwertz && field == FIELD_EMAIL) r3.add(ch("-", "_"));
                r3.add(sp("⌫", DELETE, sw));
                k.rows.add(r3);
                k.rows.add(bottom(field, "?123", enterLabel, d.emojiKey));
                return k;
            }
        }
    }

    private static List<Key> bottom(int field, String modeLabel, String enterLabel, boolean emojiKey) {
        List<Key> r = new ArrayList<>();
        r.add(sp(modeLabel, modeLabel.equals("ABC") ? ABC : MODE, 1.6f));
        if (emojiKey) r.add(sp("☺", EMOJI, 1.1f));
        if (field == FIELD_EMAIL) r.add(ch("@"));
        else if (field == FIELD_URL) r.add(ch("/"));
        else r.add(ch(",", ";", ":", "\"", "'"));
        r.add(sp("🌐", GLOBE, 1.1f));
        float spaceW = (field == FIELD_TEXT ? 4.7f : 3.7f) - (emojiKey ? 1.1f : 0f);
        Key space = new Key("", " ", SPACE, spaceW, Design.SPACE, null);
        r.add(space);
        if (field == FIELD_EMAIL || field == FIELD_URL) r.add(ch(field == FIELD_EMAIL ? ".de" : ".com", ".de", ".com", ".at", ".ch", ".org", ".net"));
        r.add(period());
        r.add(enter(enterLabel));
        return r;
    }

    // ------------------------------------------------------------------ Emojis

    public static final String[] EMOJI_ICONS = {"😀", "❤️", "👍", "🐶", "🍕", "⚽", "🚗", "💡"};
    public static final String[][] EMOJI_SETS = {
            ("😀 😃 😄 😁 😆 😅 😂 🤣 😊 😇 🙂 🙃 😉 😌 😍 🥰 😘 😗 😙 😚 😋 😛 😝 😜 🤪 🤨 🧐 🤓 😎 🥸 🤩 🥳 "
                    + "😏 😒 😞 😔 😟 😕 🙁 😣 😖 😫 😩 🥺 😢 😭 😤 😠 😡 🤯 😳 🥵 🥶 😱 😨 😰 😥 😓 🤗 🤔 🤭 🤫 🤥 😶 "
                    + "😐 😑 😬 🙄 😯 😦 😧 😮 😲 🥱 😴 🤤 😪 😵 🤐 🥴 🤢 🤮 🤧 😷 🤒 🤕 🤑 🤠 😈 👿 👻 💀 🤡 💩 👽 🤖").split(" "),
            ("❤️ 🧡 💛 💚 💙 💜 🖤 🤍 🤎 💔 ❣️ 💕 💞 💓 💗 💖 💘 💝 💟 ☮️ ✝️ ☯️ ⭐ 🌟 ✨ ⚡ 🔥 💥 ☀️ 🌈 ❄️ 💧 "
                    + "✅ ❌ ❓ ❗ 💯 🔴 🟠 🟡 🟢 🔵 🟣 ⚫ ⚪ 🟤 🔶 🔷").split(" "),
            ("👍 👎 👌 ✌️ 🤞 🤟 🤘 🤙 👈 👉 👆 👇 ☝️ ✋ 🤚 🖐️ 🖖 👋 🤝 🙏 👏 🙌 👐 🤲 💪 🦾 ✍️ 💅 🤳 👀 👁️ 🧠 "
                    + "👶 🧒 👦 👧 🧑 👨 👩 🧓 👴 👵 🙋 🙆 🙅 🤷 🤦 💁").split(" "),
            ("🐶 🐱 🐭 🐹 🐰 🦊 🐻 🐼 🐨 🐯 🦁 🐮 🐷 🐸 🐵 🙈 🙉 🙊 🐔 🐧 🐦 🐤 🦆 🦅 🦉 🦄 🐝 🦋 🐌 🐞 🐢 🐍 "
                    + "🦖 🐙 🦑 🦀 🐠 🐬 🐳 🦈 🐊 🐘 🦒 🐎 🐑 🐐 🌸 🌹 🌻 🌷 🌲 🌴 🍀 🍁").split(" "),
            ("🍏 🍎 🍐 🍊 🍋 🍌 🍉 🍇 🍓 🍒 🍑 🥭 🍍 🥥 🥝 🍅 🥑 🥦 🥕 🌽 🥔 🥐 🍞 🥨 🧀 🥚 🍳 🥞 🥓 🍗 🌭 🍔 "
                    + "🍟 🍕 🥪 🌮 🌯 🍝 🍜 🍣 🍦 🍩 🍪 🎂 🍰 🧁 🍫 🍬 🍭 🍿 🥤 🧃 ☕ 🍵 🥛").split(" "),
            ("⚽ 🏀 🏈 ⚾ 🎾 🏐 🏉 🎱 🏓 🏸 🏒 ⛳ 🏹 🎣 🥊 🥋 🛹 🛼 ⛸️ 🎿 🏂 🏋️ 🤸 🚴 🏊 🏆 🥇 🥈 🥉 🎮 🕹️ 🎲 "
                    + "🎯 🎳 🎸 🎹 🥁 🎤 🎧 🎬 🎨 🧩").split(" "),
            ("🚗 🚕 🚙 🚌 🏎️ 🚓 🚑 🚒 🚚 🚜 🛴 🚲 🛵 🏍️ 🚂 🚆 ✈️ 🚀 🛸 🚁 ⛵ 🚤 🚢 ⚓ 🗺️ 🏠 🏡 🏫 🏥 🏰 🗼 🌍 "
                    + "🏖️ 🏝️ ⛰️ 🌋 🏕️").split(" "),
            ("💡 📱 💻 ⌨️ 🖥️ 🖨️ 📷 📺 📻 ⏰ ⌛ 🔋 🔌 💰 💳 💎 🔧 🔨 🛠️ ⚙️ 🔑 🔒 📌 📎 ✏️ 📝 📚 📖 🎁 🎈 🎉 🎊 "
                    + "📦 📫 📅 🔔 🎵 🎶 ➕ ➖ ✖️ ➗").split(" ")};
    public static final int EMOJI_PER_PAGE = 32;

    /** Seiten: jede Kategorie hat eine oder mehrere Seiten zu je 32 Emojis. */
    public static int[] pageStart() {
        int[] start = new int[EMOJI_SETS.length + 1];
        for (int i = 0; i < EMOJI_SETS.length; i++)
            start[i + 1] = start[i] + (EMOJI_SETS[i].length + EMOJI_PER_PAGE - 1) / EMOJI_PER_PAGE;
        return start;
    }

    public static int categoryOfPage(int page) {
        int[] st = pageStart();
        for (int i = 0; i < EMOJI_SETS.length; i++) if (page < st[i + 1]) return i;
        return 0;
    }

    private static KeyboardLayout emojis(KeyboardLayout k, int page) {
        int[] st = pageStart();
        int total = st[EMOJI_SETS.length];
        page = ((page % total) + total) % total;
        int cat = categoryOfPage(page);
        int from = (page - st[cat]) * EMOJI_PER_PAGE;
        String[] set = EMOJI_SETS[cat];
        for (int r = 0; r < 4; r++) {
            List<Key> row = new ArrayList<>();
            for (int c = 0; c < 8; c++) {
                int i = from + r * 8 + c;
                String e = i < set.length ? set[i] : "";
                Key key = new Key(e, e, CHAR, 1f, Design.LETTERS, null);
                if (e.isEmpty()) key.type = -1;
                row.add(key);
            }
            k.rows.add(row);
        }
        List<Key> bottom = new ArrayList<>();
        bottom.add(sp("ABC", ABC, 1.3f));
        for (int i = 0; i < EMOJI_ICONS.length; i++) {
            Key c = new Key(EMOJI_ICONS[i], null, CATEGORY, 1f, i == cat ? Design.ENTER : Design.SPECIAL, null);
            c.page = st[i];
            if (i == cat) c.page = page + 1 < st[i + 1] ? page + 1 : st[i]; // nochmal tippen = nächste Seite
            bottom.add(c);
        }
        bottom.add(sp("⌫", DELETE, 1.3f));
        k.rows.add(bottom);
        k.emojiPage = page;
        return k;
    }

    public int emojiPage = 0;

    /** Positionen berechnen. Jede Reihe füllt die volle Breite. */
    public void layout(float left, float top, float width, float rowHeight, float gap) {
        // Bezugsbreite: die breiteste Reihe ohne die unterste (Leertasten-Reihe).
        // Die unterste und alle fast vollen Reihen gehen immer über die ganze Breite.
        float max = 0;
        for (int i = 0; i < rows.size(); i++) {
            if (i == rows.size() - 1 && rows.size() > 1) continue;
            float t = 0;
            for (Key key : rows.get(i)) t += key.units;
            max = Math.max(max, t);
        }
        List<Key> lastRow = rows.isEmpty() ? null : rows.get(rows.size() - 1);
        float y = top;
        for (List<Key> r : rows) {
            float rh = rowHeight * (r.isEmpty() ? 1f : r.get(0).rowScale);
            float total = 0;
            for (Key key : r) total += key.units;
            // fast volle Reihen füllen die Breite, kurze Reihen (z.B. "a s d ... l") stehen in der Mitte
            float unit, x;
            if (total >= max * 0.92f || r == lastRow) {
                unit = width / Math.max(total, 1f);
                x = left;
            } else {
                unit = width / Math.max(max, 1f);
                x = left + (width - total * unit) / 2f;
            }
            for (Key key : r) {
                key.x = x + gap / 2f;
                key.y = y + gap / 2f;
                key.w = key.units * unit - gap;
                key.h = rh - gap;
                x += key.units * unit;
            }
            y += rh;
        }
    }

    public Key find(float x, float y) {
        Key best = null;
        float bestD = Float.MAX_VALUE;
        for (List<Key> r : rows) {
            for (Key k : r) {
                if (k.type < 0) continue;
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

package com.designwechsel.tastatur;

import java.util.Locale;

/** Alle Sprachen der Tastatur: Kürzel, Name und passende Tastenbelegung. */
public final class Sprachen {
    private Sprachen() {}

    public static final String[] CODES = {
            "de", "en", "fr", "es", "it", "tr", "nl", "pt", "pl", "sv",
            "da", "no", "fi", "cs", "hr", "ro", "hu", "ru", "uk", "el", "ar"};
    public static final String[] NAMES = {
            "Deutsch", "English", "Français", "Español", "Italiano", "Türkçe", "Nederlands", "Português", "Polski", "Svenska",
            "Dansk", "Norsk", "Suomi", "Čeština", "Hrvatski", "Română", "Magyar", "Русский", "Українська", "Ελληνικά", "العربية"};
    /** Name auf Deutsch, für die Einstellungen. */
    public static final String[] NAMES_DE = {
            "Deutsch", "Englisch", "Französisch", "Spanisch", "Italienisch", "Türkisch", "Niederländisch", "Portugiesisch", "Polnisch", "Schwedisch",
            "Dänisch", "Norwegisch", "Finnisch", "Tschechisch", "Kroatisch", "Rumänisch", "Ungarisch", "Russisch", "Ukrainisch", "Griechisch", "Arabisch"};
    /** Belegung, die zur Sprache passt (wenn im Design "Automatisch" gewählt ist). */
    public static final String[] LAYOUTS = {
            "qwertz", "qwerty", "azerty", "spanisch", "qwerty", "türkisch", "qwerty", "portugiesisch", "qwerty", "nordisch",
            "dänisch", "norwegisch", "nordisch", "qwertz", "kroatisch", "qwerty", "ungarisch", "russisch", "ukrainisch", "griechisch", "arabisch"};

    /** Alle Belegungen: Kennung, Name und die drei Buchstabenreihen. */
    public static final String[] LAYOUT_IDS = {
            "auto", "qwertz", "qwerty", "azerty", "spanisch", "portugiesisch", "türkisch", "nordisch", "dänisch", "norwegisch",
            "kroatisch", "ungarisch", "russisch", "ukrainisch", "griechisch", "arabisch"};
    public static final String[] LAYOUT_NAMES = {
            "Passend zur Sprache", "QWERTZ", "QWERTY", "AZERTY", "Spanisch (Ñ)", "Portugiesisch (Ç)", "Türkisch (Q)", "Schwedisch/Finnisch", "Dänisch", "Norwegisch",
            "Kroatisch", "Ungarisch", "Russisch (ЙЦУКЕН)", "Ukrainisch", "Griechisch", "Arabisch"};

    public static String[] rows(String layout) {
        switch (layout) {
            case "qwerty": return new String[]{"q w e r t y u i o p", "a s d f g h j k l", "z x c v b n m"};
            case "azerty": return new String[]{"a z e r t y u i o p", "q s d f g h j k l m", "w x c v b n '"};
            case "spanisch": return new String[]{"q w e r t y u i o p", "a s d f g h j k l ñ", "z x c v b n m"};
            case "portugiesisch": return new String[]{"q w e r t y u i o p", "a s d f g h j k l ç", "z x c v b n m"};
            case "türkisch": return new String[]{"q w e r t y u ı o p ğ ü", "a s d f g h j k l ş i", "z x c v b n m ö ç"};
            case "nordisch": return new String[]{"q w e r t y u i o p å", "a s d f g h j k l ö ä", "z x c v b n m"};
            case "dänisch": return new String[]{"q w e r t y u i o p å", "a s d f g h j k l æ ø", "z x c v b n m"};
            case "norwegisch": return new String[]{"q w e r t y u i o p å", "a s d f g h j k l ø æ", "z x c v b n m"};
            case "kroatisch": return new String[]{"q w e r t z u i o p š đ", "a s d f g h j k l č ć ž", "y x c v b n m"};
            case "ungarisch": return new String[]{"q w e r t z u i o p ő ú", "a s d f g h j k l é á ű", "y x c v b n m ö ü ó"};
            case "russisch": return new String[]{"й ц у к е н г ш щ з х", "ф ы в а п р о л д ж э", "я ч с м и т ь б ю"};
            case "ukrainisch": return new String[]{"й ц у к е н г ш щ з х ї", "ф і в а п р о л д ж є", "я ч с м и т ь б ю"};
            case "griechisch": return new String[]{"ς ε ρ τ υ θ ι ο π", "α σ δ φ γ η ξ κ λ", "ζ χ ψ ω β ν μ"};
            case "arabisch": return new String[]{"ض ص ث ق ف غ ع ه خ ح ج", "ش س ي ب ل ا ت ن م ك ط", "ذ ئ ء ؤ ر ى ة و ز ظ د"};
            default: return new String[]{"q w e r t z u i o p ü", "a s d f g h j k l ö ä", "y x c v b n m"};
        }
    }

    public static int index(String code) {
        for (int i = 0; i < CODES.length; i++) if (CODES[i].equals(code)) return i;
        return 0;
    }

    public static String name(String code) {
        return NAMES[index(code)];
    }

    public static String layout(String code) {
        return LAYOUTS[index(code)];
    }

    public static String layoutName(String id) {
        for (int i = 0; i < LAYOUT_IDS.length; i++) if (LAYOUT_IDS[i].equals(id)) return LAYOUT_NAMES[i];
        return id;
    }

    /** Großschreibung passend zur Sprache (z.B. türkisch i → İ). */
    public static String upper(String s, String code) {
        if ("ß".equals(s)) return "ẞ";
        return s.toUpperCase("tr".equals(code) ? new Locale("tr") : Locale.ROOT);
    }
}

package com.designwechsel.tastatur;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.inputmethodservice.InputMethodService;
import android.media.AudioManager;
import android.os.Build;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.text.InputType;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputMethodManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Der Tastatur-Dienst: verbindet Tasten, KI und das Textfeld der jeweiligen App. */
public class GlasIME extends InputMethodService implements SharedPreferences.OnSharedPreferenceChangeListener {

    // Feldarten für "Meine Daten"
    private static final int D_NONE = 0, D_NAME = 1, D_EMAIL = 2, D_PHONE = 3, D_ADDRESS = 4, D_ZIP = 5, D_CITY = 6;

    KeyboardView view;
    /** Google-Suche in der Tastatur. */
    SearchPanel search;
    private Predictor brain;
    private Design design;

    private EditorInfo info;
    private final StringBuilder composing = new StringBuilder();
    private int mode = KeyboardLayout.LETTERS;
    private int emojiPage = 0;
    /** Vorschläge im Hintergrund berechnen (in Tests aus). */
    boolean asyncSuggest = true;
    private final String[] lastWords = new String[3];
    private final java.util.concurrent.ExecutorService worker = java.util.concurrent.Executors.newSingleThreadExecutor();
    private final android.os.Handler mainHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private String lang = "de";
    private int baseMode = KeyboardLayout.LETTERS;
    private int field = KeyboardLayout.FIELD_TEXT;
    private int dataKind = D_NONE;
    private String enterLabel = "↵";
    private int shift = 0;
    private long lastShiftTap = 0;
    private long lastSpace = 0;

    private boolean password, noLearn, noSuggest, capsAllowed;
    /** Nach Wischen oder Vorschlag automatisch eingefügtes Leerzeichen. */
    private boolean autoSpace = false;
    /** Zum Rückgängig machen einer Korrektur mit ⌫. */
    private String undoOriginal, undoReplacement;
    /** Zuletzt gewischtes Wort und seine Alternativen. */
    private String lastSwipe;
    private List<String> swipeAlts = new ArrayList<>();

    private long clipTime = 0;
    private String clipUsed = null;
    private ClipboardManager clipboard;
    private final ClipboardManager.OnPrimaryClipChangedListener clipListener = () -> {
        clipTime = SystemClock.elapsedRealtime();
        clipUsed = null;
    };

    @Override
    public void onCreate() {
        super.onCreate();
        brain = Brain.get(this);
        design = Store.current(this);
        Store.prefs(this).registerOnSharedPreferenceChangeListener(this);
        clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) clipboard.addPrimaryClipChangedListener(clipListener);
    }

    @Override
    public void onDestroy() {
        Store.prefs(this).unregisterOnSharedPreferenceChangeListener(this);
        if (clipboard != null) clipboard.removePrimaryClipChangedListener(clipListener);
        Brain.save(this);
        super.onDestroy();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences p, String key) {
        if (key == null || key.equals("designs") || key.equals("current")) {
            design = Store.current(this);
            if (view != null) {
                view.setDesign(design);
        if (search != null) search.setDesign(design);
                rebuild();
            }
        }
    }

    /** Höhe der Navigationsleiste mit den Tastatur-Knöpfen (Android-Wert, sonst 0). */
    private int navBarHeight() {
        android.content.res.Resources r = android.content.res.Resources.getSystem();
        int best = 0;
        for (String n : new String[]{"navigation_bar_frame_height", "navigation_bar_height"}) {
            int id = r.getIdentifier(n, "dimen", "android");
            if (id != 0) best = Math.max(best, r.getDimensionPixelSize(id));
        }
        return best;
    }

    @Override
    public boolean onEvaluateFullscreenMode() {
        return false;
    }

    @Override
    public View onCreateInputView() {
        view = new KeyboardView(this);
        view.setDesign(design);
        if (search != null) search.setDesign(design);
        if (Build.VERSION.SDK_INT >= 35) {
            // ab Android 15 liegt die Tastatur unter der Navigationsleiste: Platz lassen
            view.setOnApplyWindowInsetsListener((v, insets) -> {
                int b = Math.max(insets.getInsets(android.view.WindowInsets.Type.navigationBars()).bottom,
                        insets.getInsets(android.view.WindowInsets.Type.tappableElement()).bottom);
                // Die weißen Knöpfe der Navigationsleiste (⌄, 🌐, Strich) sollen unter den Tasten
                // in einem freien Streifen sitzen und nicht über den Tasten liegen.
                if (b > 0) b = Math.max(b, navBarHeight());
                if (v.getPaddingBottom() != b) {
                    v.setPadding(0, 0, 0, b);
                    v.requestLayout();
                }
                return insets;
            });
        }
        search = new SearchPanel(this, new SearchPanel.Host() {
            @Override public void insert(String text) {
                InputConnection ic = getCurrentInputConnection();
                if (ic == null) return;
                commitComposing(false);
                ic.commitText(text, 1);
            }
            @Override public void showKeys(boolean show) {
                view.setVisibility(show ? View.VISIBLE : View.GONE);
            }
            @Override public int keysHeight() {
                return view.getHeight();
            }
            @Override public void closed() {
                updateChips();
            }
        });
        search.setDesign(design);
        view.setListener(new KeyboardView.Listener() {
            @Override public void onKey(KeyboardLayout.Key k) { handleKey(k); }
            @Override public void onAlt(KeyboardLayout.Key k, String text) { typeText(text); }
            @Override public void onSwipe(String keys) { handleSwipe(keys); }
            @Override public void onCursor(int dir) { moveCursor(dir); }
            @Override public void onChip(KeyboardView.Chip c) { handleChip(c); }
            @Override public void onGear() { openSettings(); }
            @Override public void onHide() { requestHideSelf(0); }
            @Override public void onPress(KeyboardLayout.Key k) { feedback(k); }
            @Override public void onPicker() { showPicker(); }
            @Override public void onOneHand(int m) { setOneHand(m); }
            @Override public void onTool(String t) { handleTool(t); }
        });
        android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        box.addView(search, new android.widget.LinearLayout.LayoutParams(-1, -2));
        box.addView(view, new android.widget.LinearLayout.LayoutParams(-1, -2));
        return box;
    }

    // ------------------------------------------------------------------ Feld erkennen

    @Override
    public void onStartInputView(EditorInfo ei, boolean restarting) {
        super.onStartInputView(ei, restarting);
        info = ei;
        design = Store.current(this);
        lang = Store.activeLanguage(this);
        composing.setLength(0);
        undoOriginal = null;
        lastSwipe = null;
        autoSpace = false;
        int cls = ei.inputType & InputType.TYPE_MASK_CLASS;
        int var = ei.inputType & InputType.TYPE_MASK_VARIATION;
        password = false;
        field = KeyboardLayout.FIELD_TEXT;
        dataKind = D_NONE;
        baseMode = KeyboardLayout.LETTERS;
        capsAllowed = true;
        switch (cls) {
            case InputType.TYPE_CLASS_NUMBER:
                baseMode = KeyboardLayout.NUMBER;
                if (var == InputType.TYPE_NUMBER_VARIATION_PASSWORD) password = true;
                break;
            case InputType.TYPE_CLASS_PHONE:
                baseMode = KeyboardLayout.PHONE;
                dataKind = D_PHONE;
                break;
            case InputType.TYPE_CLASS_DATETIME:
                baseMode = KeyboardLayout.NUMBER;
                break;
            default:
                if (var == InputType.TYPE_TEXT_VARIATION_PASSWORD || var == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                        || var == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD) {
                    password = true;
                    capsAllowed = false;
                } else if (var == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS || var == InputType.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS) {
                    field = KeyboardLayout.FIELD_EMAIL;
                    dataKind = D_EMAIL;
                    capsAllowed = false;
                } else if (var == InputType.TYPE_TEXT_VARIATION_URI) {
                    field = KeyboardLayout.FIELD_URL;
                    capsAllowed = false;
                } else if (var == InputType.TYPE_TEXT_VARIATION_PERSON_NAME) {
                    dataKind = D_NAME;
                } else if (var == InputType.TYPE_TEXT_VARIATION_POSTAL_ADDRESS) {
                    dataKind = D_ADDRESS;
                }
        }
        if (dataKind == D_NONE && Store.flag(this, Store.FIELDS)) dataKind = guessFromHint(ei);
        noLearn = password || (ei.imeOptions & EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0;
        noSuggest = password || field == KeyboardLayout.FIELD_URL
                || (ei.inputType & InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS) != 0 && cls == InputType.TYPE_CLASS_TEXT && dataKind == D_NONE;
        enterLabel = enterLabelFor(ei);
        mode = baseMode;
        shift = 0;
        if (view != null) {
            view.setDesign(design);
        if (search != null) search.setDesign(design);
            view.setSwipeEnabled(!password && Store.flag(this, Store.SWIPE));
            view.setShowBar(!password);
        }
        rebuild();
        updateShift();
        updateChips();
    }

    /** Die KI schaut auf den Hinweistext des Feldes ("E-Mail", "Name", "PLZ" ...). */
    private int guessFromHint(EditorInfo ei) {
        StringBuilder sb = new StringBuilder();
        if (ei.hintText != null) sb.append(ei.hintText).append(' ');
        if (ei.label != null) sb.append(ei.label).append(' ');
        if (ei.fieldName != null) sb.append(ei.fieldName);
        String h = sb.toString().toLowerCase(Locale.GERMAN);
        if (h.trim().isEmpty()) return D_NONE;
        if (h.contains("mail")) return D_EMAIL;
        if (h.contains("telefon") || h.contains("phone") || h.contains("handy") || h.contains("mobil")) return D_PHONE;
        if (h.contains("plz") || h.contains("postleitzahl") || h.contains("zip")) return D_ZIP;
        if (h.contains("straße") || h.contains("strasse") || h.contains("adresse") || h.contains("address")) return D_ADDRESS;
        if (h.matches(".*\\b(ort|stadt|wohnort|city|town)\\b.*")) return D_CITY;
        if (h.contains("name")) return D_NAME;
        return D_NONE;
    }

    private String enterLabelFor(EditorInfo ei) {
        if ((ei.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) return "↵";
        switch (ei.imeOptions & EditorInfo.IME_MASK_ACTION) {
            case EditorInfo.IME_ACTION_GO: return "Los";
            case EditorInfo.IME_ACTION_SEARCH: return "🔍";
            case EditorInfo.IME_ACTION_SEND: return "Senden";
            case EditorInfo.IME_ACTION_NEXT: return "Weiter";
            case EditorInfo.IME_ACTION_DONE: return "Fertig";
            default: return "↵";
        }
    }

    private void rebuild() {
        if (view == null) return;
        view.setDesign(design);
        if (search != null) search.setDesign(design);
        view.setLayout(KeyboardLayout.build(mode, field, design, enterLabel, emojiPage, lang));
        view.setShift(shift);
        view.setLanguage(lang);
        view.setSpaceLabel(spaceLabel());
    }

    @Override
    public void onFinishInputView(boolean finishingInput) {
        super.onFinishInputView(finishingInput);
        if (search != null) search.close();
        Brain.save(this);
    }

    @Override
    public void onFinishInput() {
        super.onFinishInput();
        composing.setLength(0);
    }

    // ------------------------------------------------------------------ Tasten

    boolean searchOpen() {
        return search != null && search.isOpen();
    }

    void handleKey(KeyboardLayout.Key k) {
        if (searchOpen()) {
            if (k.type == KeyboardLayout.SPACE) { search.type(" "); return; }
            if (k.type == KeyboardLayout.DELETE) { search.delete(); return; }
            if (k.type == KeyboardLayout.ENTER) { search.submit(); return; }
        }
        if (k.type != KeyboardLayout.DELETE) undoOriginal = null;
        switch (k.type) {
            case KeyboardLayout.CHAR:
                typeText(k.text);
                break;
            case KeyboardLayout.SPACE:
                handleSpace();
                break;
            case KeyboardLayout.ENTER:
                handleEnter();
                break;
            case KeyboardLayout.DELETE:
                handleDelete();
                break;
            case KeyboardLayout.SHIFT: {
                long now = SystemClock.uptimeMillis();
                if (shift == 0) shift = 1;
                else if (shift == 1 && now - lastShiftTap < 380) shift = 2;
                else shift = 0;
                lastShiftTap = now;
                view.setShift(shift);
                break;
            }
            case KeyboardLayout.MODE:
                commitComposing(false);
                mode = KeyboardLayout.SYMBOLS;
                rebuild();
                break;
            case KeyboardLayout.MODE2:
                mode = KeyboardLayout.SYMBOLS2;
                rebuild();
                break;
            case KeyboardLayout.ABC:
                mode = KeyboardLayout.LETTERS;
                rebuild();
                updateShift();
                break;
            case KeyboardLayout.GLOBE:
                nextLanguage();
                break;
            case KeyboardLayout.EMOJI:
                commitComposing(false);
                mode = KeyboardLayout.EMOJIS;
                rebuild();
                break;
            case KeyboardLayout.CATEGORY:
                emojiPage = k.page;
                rebuild();
                break;
        }
    }

    /** Globus-Taste: nächste eigene Sprache; nach der letzten zur nächsten Tastatur-App, wenn nur eine Sprache aktiv ist. */
    void nextLanguage() {
        String[] all = Store.languages(this);
        if (all.length <= 1) {
            nextKeyboard();
            return;
        }
        commitComposing(false);
        int i = 0;
        for (int j = 0; j < all.length; j++) if (all[j].equals(lang)) i = j;
        lang = all[(i + 1) % all.length];
        Store.setActiveLanguage(this, lang);
        if (brain != null) brain.prefer(lang);
        rebuild();
        updateChips();
    }

    /** Leertaste: alle aktiven Sprachen, die gerade aktive zuerst (bei zwei Sprachen beide). */
    String spaceLabel() {
        String[] all = Store.languages(this);
        if (all.length == 2 && (design == null || !design.spaceOneLanguage)) {
            String other = all[0].equals(lang) ? all[1] : all[0];
            return Sprachen.name(lang) + " · " + Sprachen.name(other);
        }
        return Sprachen.name(lang);
    }

    String language() {
        return lang;
    }

    void handleTool(String tool) {
        InputConnection ic = getCurrentInputConnection();
        switch (tool) {
            case "clipboard":
                if (ic != null) {
                    commitComposing(false);
                    ic.performContextMenuAction(android.R.id.paste);
                }
                break;
            case "notes":
                if (ic != null) {
                    commitComposing(false);
                    ic.performContextMenuAction(android.R.id.paste);
                }
                break;
            case "gif":
            case "sticker":
            case "emoji":
                commitComposing(false);
                mode = KeyboardLayout.EMOJIS;
                rebuild();
                break;
            case "mic":
                startVoice();
                break;
            case "search":
                webSearch();
                break;
            case "onehand":
                setOneHand(design.oneHand == 0 ? 2 : 0);
                design = Store.current(this);
                rebuild();
                break;
        }
    }

    /**
     * Öffnet die Google-Suche in der Tastatur (wie bei Gboard). Die Tasten
     * tippen dann in die Suchzeile, Enter zeigt die Ergebnisse von Google.
     * Vorbelegt wird nur markierter Text.
     */
    private void webSearch() {
        if (password || search == null) return;
        if (search.isOpen()) {
            search.close();
            return;
        }
        commitComposing(false);
        String q = "";
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            CharSequence sel = ic.getSelectedText(0);
            if (sel != null) q = sel.toString().trim().replaceAll("\\s+", " ");
        }
        if (q.length() > 300) q = q.substring(0, 300);
        search.open(q);
        if (mode != KeyboardLayout.LETTERS) {
            mode = KeyboardLayout.LETTERS;
            rebuild();
        }
        updateChips();
    }

    static String searchUrl(String q) {
        if (q == null || q.trim().isEmpty()) return "https://www.google.com/";
        return "https://www.google.com/search?q=" + android.net.Uri.encode(q.trim());
    }

    /** Wechselt zur Spracheingabe des Handys (z.B. Google), falls vorhanden. */
    private void startVoice() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            for (android.view.inputmethod.InputMethodInfo imi : imm.getEnabledInputMethodList()) {
                for (android.view.inputmethod.InputMethodSubtype st : imm.getEnabledInputMethodSubtypeList(imi, true)) {
                    if ("voice".equals(st.getMode())) {
                        if (Build.VERSION.SDK_INT >= 28) {
                            switchInputMethod(imi.getId(), st);
                            return;
                        }
                    }
                }
            }
        }
        android.widget.Toast.makeText(this, "Keine Spracheingabe gefunden – in den Handy-Einstellungen z.B. „Google-Spracheingabe“ einschalten.", android.widget.Toast.LENGTH_LONG).show();
    }

    private boolean isWordChar(String t) {
        if (t.length() != 1) return false;
        char c = t.charAt(0);
        return Character.isLetterOrDigit(c) || (composing.length() > 0 && (c == '\'' || c == '-'));
    }

    void typeText(String t) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        undoOriginal = null;
        if (shift > 0 && mode == KeyboardLayout.LETTERS && t.length() == 1 && Character.isLetter(t.charAt(0)) && !t.equals("ß"))
            t = Sprachen.upper(t, lang);
        if (searchOpen()) {
            search.type(t);
            if (shift == 1) {
                shift = 0;
                view.setShift(0);
            }
            return;
        }
        boolean word = isWordChar(t);
        if (word && !noSuggest && !password) {
            lastSwipe = null;
            autoSpace = false;
            composing.append(t);
            ic.setComposingText(composing, 1);
        } else {
            boolean punct = t.length() == 1 && ".,!?;:".indexOf(t.charAt(0)) >= 0;
            if (punct) commitComposing(Store.flag(this, Store.AUTOCORRECT));
            else commitComposing(false);
            if (punct && autoSpace) {
                CharSequence before = ic.getTextBeforeCursor(1, 0);
                if (before != null && before.length() == 1 && before.charAt(0) == ' ') ic.deleteSurroundingText(1, 0);
                ic.commitText(t + " ", 1);
            } else {
                ic.commitText(t, 1);
            }
            autoSpace = false;
            lastSwipe = null;
            if (!word && mode != KeyboardLayout.LETTERS && (t.equals(" ") || t.equals("'")) && baseMode == KeyboardLayout.LETTERS) {
                mode = KeyboardLayout.LETTERS;
                rebuild();
            }
        }
        if (shift == 1) {
            shift = 0;
            view.setShift(0);
        }
        if (!word) updateShift();
        updateChips();
    }

    private void handleSpace() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        long now = SystemClock.uptimeMillis();
        if (composing.length() == 0 && Store.flag(this, Store.DOUBLE_SPACE) && now - lastSpace < 450 && !password) {
            CharSequence b = ic.getTextBeforeCursor(2, 0);
            if (b != null && b.length() == 2 && b.charAt(1) == ' ' && Character.isLetterOrDigit(b.charAt(0))) {
                ic.deleteSurroundingText(1, 0);
                ic.commitText(". ", 1);
                lastSpace = 0;
                updateShift();
                updateChips();
                return;
            }
        }
        lastSpace = now;
        if (composing.length() > 0) {
            commitComposing(Store.flag(this, Store.AUTOCORRECT));
            ic.commitText(" ", 1);
        } else {
            ic.commitText(" ", 1);
        }
        autoSpace = false;
        lastSwipe = null;
        if (mode != KeyboardLayout.LETTERS && baseMode == KeyboardLayout.LETTERS) {
            mode = KeyboardLayout.LETTERS;
            rebuild();
        }
        updateShift();
        updateChips();
    }

    private void handleEnter() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        commitComposing(Store.flag(this, Store.AUTOCORRECT));
        autoSpace = false;
        lastSwipe = null;
        int action = info == null ? EditorInfo.IME_ACTION_NONE : info.imeOptions & EditorInfo.IME_MASK_ACTION;
        boolean noAction = info == null || (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
                || action == EditorInfo.IME_ACTION_NONE || action == EditorInfo.IME_ACTION_UNSPECIFIED;
        if (noAction) sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER);
        else ic.performEditorAction(action);
        updateShift();
        updateChips();
    }

    private void handleDelete() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (undoOriginal != null) {
            // Korrektur rückgängig machen
            CharSequence b = ic.getTextBeforeCursor(undoReplacement.length() + 1, 0);
            String expect = undoReplacement + " ";
            if (b != null && b.toString().equals(expect)) {
                ic.deleteSurroundingText(expect.length(), 0);
                ic.commitText(undoOriginal, 1);
                if (Brain.ready()) brain.unlearn(undoReplacement);
                if (!noLearn && Brain.ready()) brain.learn(undoOriginal, null, true);
                undoOriginal = null;
                updateChips();
                return;
            }
            undoOriginal = null;
        }
        if (lastSwipe != null && autoSpace) {
            // ganzes gewischtes Wort auf einmal löschen
            CharSequence b = ic.getTextBeforeCursor(lastSwipe.length() + 1, 0);
            if (b != null && b.toString().equals(lastSwipe + " ")) {
                ic.deleteSurroundingText(lastSwipe.length() + 1, 0);
                lastSwipe = null;
                autoSpace = false;
                updateShift();
                updateChips();
                return;
            }
        }
        autoSpace = false;
        lastSwipe = null;
        if (composing.length() > 0) {
            int n = composing.length();
            int cut = n >= 2 && Character.isSurrogatePair(composing.charAt(n - 2), composing.charAt(n - 1)) ? 2 : 1;
            composing.setLength(n - cut);
            ic.setComposingText(composing, 1);
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL);
        }
        updateShift();
        updateChips();
    }

    /** Aktuelles Wort festschreiben, ggf. mit Korrektur. */
    private void commitComposing(boolean autocorrect) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || composing.length() == 0) return;
        String typed = composing.toString();
        String prev = previousWord();
        String out = typed;
        if (autocorrect && Brain.ready() && !noSuggest) {
            Predictor.Result r = brain.suggest(typed, prev);
            if (r.autoCorrect != null && !r.autoCorrect.equals(typed)) out = r.autoCorrect;
        }
        ic.commitText(out, 1);
        if (!out.equals(typed)) {
            undoOriginal = typed;
            undoReplacement = out;
        }
        if (!noLearn && Store.flag(this, Store.LEARN) && Brain.ready()) brain.learn(out, prev, false);
        composing.setLength(0);
    }

    private void moveCursor(int dir) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if (composing.length() > 0) {
            ic.finishComposingText();
            composing.setLength(0);
        }
        sendDownUpKeyEvents(dir < 0 ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT);
    }

    // ------------------------------------------------------------------ Wischen

    void handleSwipe(String keys) {
        if (searchOpen()) return;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null || !Brain.ready()) return;
        String prev = composing.length() > 0 ? composing.toString() : previousWord();
        List<String> words = brain.swipe(keys, prev, 4);
        if (words.isEmpty()) return;
        if (composing.length() > 0) {
            commitComposing(Store.flag(this, Store.AUTOCORRECT));
            ic.commitText(" ", 1);
        } else {
            CharSequence b = ic.getTextBeforeCursor(1, 0);
            if (b != null && b.length() == 1 && !Character.isWhitespace(b.charAt(0)) && b.charAt(0) != '(' && b.charAt(0) != '"')
                ic.commitText(" ", 1);
        }
        String w = words.get(0);
        if (shift > 0) w = Predictor.applyCase(shift == 2 && w.length() > 1 ? w.toUpperCase(Locale.GERMAN) : "X", w);
        ic.commitText(w + " ", 1);
        if (!noLearn && Store.flag(this, Store.LEARN)) brain.learn(w, prev, false);
        lastSwipe = w;
        swipeAlts = new ArrayList<>(words.subList(1, words.size()));
        autoSpace = true;
        undoOriginal = null;
        if (shift == 1) {
            shift = 0;
            view.setShift(0);
        }
        updateShift();
        updateChips();
    }

    // ------------------------------------------------------------------ Vorschlagsleiste

    private String previousWord() {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return null;
        CharSequence b = ic.getTextBeforeCursor(60, 0);
        if (b == null) return null;
        String s = b.toString();
        if (composing.length() > 0 && s.endsWith(composing.toString())) s = s.substring(0, s.length() - composing.length());
        s = s.trim();
        if (s.isEmpty()) return null;
        char last = s.charAt(s.length() - 1);
        if (".!?".indexOf(last) >= 0) return null;
        String[] parts = s.split("[\\s,;:\"()]+");
        if (parts.length == 0) return null;
        String w = parts[parts.length - 1];
        return w.isEmpty() ? null : w;
    }

    void updateChips() {
        if (view == null) return;
        if (searchOpen()) {
            view.setChips(new ArrayList<>());
            return;
        }
        List<KeyboardView.Chip> special = new ArrayList<>();
        String typed = composing.toString();
        if (!password) {
            // Meine Daten
            if (Store.flag(this, Store.FIELDS)) {
                String d = dataFor(dataKind);
                if (!d.isEmpty() && (typed.isEmpty() || d.toLowerCase(Locale.GERMAN).startsWith(typed.toLowerCase(Locale.GERMAN))))
                    special.add(new KeyboardView.Chip(dataIcon(dataKind) + " " + d, d, KeyboardView.Chip.DATA));
                if (typed.length() >= 3) {
                    for (int kind : new int[]{D_EMAIL, D_NAME}) {
                        if (kind == dataKind) continue;
                        String v = dataFor(kind);
                        if (!v.isEmpty() && v.toLowerCase(Locale.GERMAN).startsWith(typed.toLowerCase(Locale.GERMAN)) && !v.equalsIgnoreCase(typed))
                            special.add(new KeyboardView.Chip(dataIcon(kind) + " " + v, v, KeyboardView.Chip.DATA));
                    }
                }
            }
            // Zwischenablage
            String clip = recentClip();
            if (clip != null && typed.isEmpty()) {
                boolean numeric = baseMode == KeyboardLayout.NUMBER || baseMode == KeyboardLayout.PHONE;
                String code = clip.replaceAll("\\s", "");
                if (!numeric || code.matches("[0-9+\\-*#]{2,20}"))
                    special.add(0, new KeyboardView.Chip("📋 " + clip.replace('\n', ' '), numeric ? code : clip, KeyboardView.Chip.CLIP));
            }
        }
        String[] words = new String[3];
        boolean literalLeft = false;
        if (!noSuggest && Brain.ready() && Store.flag(this, Store.SUGGEST) && baseMode == KeyboardLayout.LETTERS) {
            String prev = previousWord();
            if (lastSwipe != null && typed.isEmpty() && !swipeAlts.isEmpty()) {
                for (int i = 0; i < swipeAlts.size() && i < 3; i++) words[i == 0 ? 1 : (i == 1 ? 0 : 2)] = swipeAlts.get(i);
            } else {
                Predictor.Result r;
                if (!asyncSuggest || brain.hasResult(typed, prev)) {
                    r = brain.suggest(typed, prev);
                } else {
                    // im Hintergrund rechnen, damit die Tasten nie warten; solange die alten Vorschläge zeigen
                    final String t = typed, pv = prev;
                    final Predictor b = brain;
                    worker.execute(() -> {
                        b.suggest(t, pv);
                        mainHandler.post(() -> {
                            if (composing.toString().equals(t)) updateChips();
                        });
                    });
                    r = null;
                }
                if (r == null) {
                    System.arraycopy(lastWords, 0, words, 0, 3);
                } else {
                    System.arraycopy(r.slots, 0, words, 0, 3);
                    System.arraycopy(r.slots, 0, lastWords, 0, 3);
                }
                literalLeft = !typed.isEmpty() && typed.equals(words[0]);
                if (typed.isEmpty() && Store.flag(this, Store.PHRASE)) {
                    String phrase = brain.phrase(prev, 3);
                    if (phrase.contains(" ")) special.add(new KeyboardView.Chip(phrase + " …", phrase, KeyboardView.Chip.PHRASE));
                }
            }
        }
        KeyboardView.Chip[] slots = new KeyboardView.Chip[3];
        for (int i = 0; i < 3; i++) {
            if (words[i] == null) continue;
            int kind = (i == 0 && literalLeft) ? KeyboardView.Chip.LITERAL : KeyboardView.Chip.WORD;
            String label = kind == KeyboardView.Chip.LITERAL && !brain.isKnown(words[i]) ? "„" + words[i] + "“" : words[i];
            slots[i] = new KeyboardView.Chip(label, words[i], kind);
        }
        if (slots[1] != null) slots[1].main = true;
        // Daten, Zwischenablage und Satzvorschlag: ohne getipptes Wort zuerst in die Mitte, sonst rechts
        if (typed.isEmpty()) {
            int si = 0;
            for (int pos : new int[]{1, 0, 2}) {
                if (si >= special.size()) break;
                if (slots[pos] == null) slots[pos] = special.get(si++);
            }
            if (si < special.size() && slots[1] != null && slots[1].kind == KeyboardView.Chip.WORD) {
                slots[2] = slots[0];
                slots[0] = slots[1];
                slots[0].main = false;
                slots[1] = special.get(si);
            }
        } else if (!special.isEmpty()) {
            slots[2] = special.get(0);
        }
        List<KeyboardView.Chip> list = new ArrayList<>();
        for (KeyboardView.Chip c : slots) list.add(c);
        view.setChips(list);
        view.setSpaceLabel(spaceLabel());
    }

    private String recentClip() {
        if (!Store.flag(this, Store.CLIPBOARD) || clipboard == null) return null;
        if (clipTime == 0 || SystemClock.elapsedRealtime() - clipTime > 120_000) return null;
        try {
            ClipData d = clipboard.getPrimaryClip();
            if (d == null || d.getItemCount() == 0) return null;
            if (Build.VERSION.SDK_INT >= 33 && d.getDescription() != null && d.getDescription().getExtras() != null
                    && d.getDescription().getExtras().getBoolean("android.content.extra.IS_SENSITIVE")) return null;
            CharSequence t = d.getItemAt(0).getText();
            if (t == null) return null;
            String s = t.toString().trim();
            if (s.isEmpty() || s.length() > 300 || s.equals(clipUsed)) return null;
            return s;
        } catch (SecurityException e) {
            return null;
        }
    }

    private String dataFor(int kind) {
        switch (kind) {
            case D_NAME: return Store.data(this, "me_name");
            case D_EMAIL: return Store.data(this, "me_email");
            case D_PHONE: return Store.data(this, "me_phone");
            case D_ADDRESS: return Store.address(this);
            case D_ZIP: return Store.data(this, "me_zip");
            case D_CITY: return Store.data(this, "me_city");
            default: return "";
        }
    }

    private static String dataIcon(int kind) {
        switch (kind) {
            case D_NAME: return "👤";
            case D_EMAIL: return "✉";
            case D_PHONE: return "📞";
            default: return "🏠";
        }
    }

    void handleChip(KeyboardView.Chip c) {
        if (searchOpen()) return;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        String prev = previousWord();
        undoOriginal = null;
        switch (c.kind) {
            case KeyboardView.Chip.WORD:
            case KeyboardView.Chip.LITERAL: {
                if (lastSwipe != null && autoSpace && composing.length() == 0) {
                    // gewischtes Wort durch Alternative ersetzen
                    CharSequence b = ic.getTextBeforeCursor(lastSwipe.length() + 1, 0);
                    if (b != null && b.toString().equals(lastSwipe + " ")) {
                        ic.deleteSurroundingText(lastSwipe.length() + 1, 0);
                        if (Brain.ready()) brain.unlearn(lastSwipe);
                    }
                    lastSwipe = null;
                }
                String w = c.text;
                if (composing.length() > 0) {
                    ic.commitText(w + " ", 1);
                    composing.setLength(0);
                } else {
                    ic.commitText(w + " ", 1);
                }
                if (!noLearn && Store.flag(this, Store.LEARN) && Brain.ready())
                    brain.learn(w, prev, c.kind == KeyboardView.Chip.LITERAL);
                autoSpace = true;
                break;
            }
            case KeyboardView.Chip.PHRASE:
                if (composing.length() > 0) commitComposing(false);
                ic.commitText(c.text + " ", 1);
                autoSpace = true;
                break;
            case KeyboardView.Chip.DATA:
                composing.setLength(0);
                ic.commitText(c.text, 1);
                autoSpace = false;
                break;
            case KeyboardView.Chip.CLIP:
                if (composing.length() > 0) commitComposing(false);
                ic.commitText(c.text, 1);
                clipUsed = c.text;
                autoSpace = false;
                break;
        }
        if (shift == 1) shift = 0;
        updateShift();
        updateChips();
    }

    // ------------------------------------------------------------------ Groß-/Kleinschreibung

    private void updateShift() {
        if (view == null) return;
        if (shift == 2) return;
        int s = 0;
        InputConnection ic = getCurrentInputConnection();
        if (ic != null && info != null && capsAllowed && mode == KeyboardLayout.LETTERS && Store.flag(this, Store.AUTOCAPS)
                && composing.length() == 0) {
            if (ic.getCursorCapsMode(info.inputType) != 0) s = 1;
        }
        shift = s;
        view.setShift(shift);
    }

    @Override
    public void onUpdateSelection(int oldSelStart, int oldSelEnd, int newSelStart, int newSelEnd, int candStart, int candEnd) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candStart, candEnd);
        if (composing.length() > 0 && (newSelStart != candEnd || newSelEnd != candEnd)) {
            composing.setLength(0);
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) ic.finishComposingText();
            updateShift();
            updateChips();
        } else if (composing.length() == 0 && candStart == -1 && (newSelStart != oldSelStart)) {
            updateChips();
        }
    }

    // ------------------------------------------------------------------ Sonstiges

    private void feedback(KeyboardLayout.Key k) {
        int vib = Store.level(this, Store.VIBRATION, 30);
        if (vib > 0) {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null && v.hasVibrator()) {
                int amp = Math.max(1, Math.min(255, vib * 255 / 100));
                try {
                    v.vibrate(VibrationEffect.createOneShot(14, v.hasAmplitudeControl() ? amp : VibrationEffect.DEFAULT_AMPLITUDE));
                } catch (Exception ignored) {
                }
            }
        }
        int snd = Store.level(this, Store.SOUND, 0);
        if (snd > 0) {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                int fx = AudioManager.FX_KEYPRESS_STANDARD;
                if (k.type == KeyboardLayout.DELETE) fx = AudioManager.FX_KEYPRESS_DELETE;
                else if (k.type == KeyboardLayout.SPACE) fx = AudioManager.FX_KEYPRESS_SPACEBAR;
                else if (k.type == KeyboardLayout.ENTER) fx = AudioManager.FX_KEYPRESS_RETURN;
                am.playSoundEffect(fx, snd / 100f);
            }
        }
    }

    private void openSettings() {
        Intent i = new Intent(this, SettingsActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        i.putExtra(SettingsActivity.EXTRA_EDITOR, true);
        startActivity(i);
        requestHideSelf(0);
    }

    private void showPicker() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.showInputMethodPicker();
    }

    @SuppressWarnings("deprecation")
    private void nextKeyboard() {
        boolean ok;
        if (Build.VERSION.SDK_INT >= 28) {
            ok = switchToNextInputMethod(false);
        } else {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            ok = imm != null && getWindow() != null && getWindow().getWindow() != null
                    && imm.switchToNextInputMethod(getWindow().getWindow().getAttributes().token, false);
        }
        if (!ok) showPicker();
    }

    private void setOneHand(int m) {
        List<Design> all = Store.designs(this);
        int cur = Store.currentIndex(this, all.size());
        all.get(cur).oneHand = m;
        Store.saveDesigns(this, all, cur);
    }

    static boolean isEmpty(CharSequence s) {
        return TextUtils.isEmpty(s);
    }
}

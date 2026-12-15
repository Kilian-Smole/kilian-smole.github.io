package com.designwechsel.tastatur;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.InputType;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

/** Einstellungen im iOS-Stil: Übersicht, freier Editor, KI, Meine Daten, Ton & Vibration. */
public class SettingsActivity extends Activity {
    public static final String EXTRA_EDITOR = "editor";

    private List<Design> designs;
    private int cur;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable saver = () -> Store.saveDesigns(this, designs, cur);
    private final Deque<Runnable> back = new ArrayDeque<>();
    private Runnable showing;

    // Editor
    private String part = Design.LETTERS;
    private KeyboardLayout.Key partKey;
    private int tab = 0;
    private final Deque<String> undo = new ArrayDeque<>();
    private final Deque<String> redo = new ArrayDeque<>();
    private Style clipboardStyle;
    private KeyboardView editPreview;
    private LinearLayout panel;
    private LinearLayout partRow;
    private LinearLayout partBar;
    private TextView[] tabViews;

    private void selectTab(int idx) {
        tab = idx;
        if (tabViews != null) for (int j = 0; j < tabViews.length; j++) tabViews[j].setTextColor(j == idx ? Ui.BLUE : Ui.SECOND);
        refreshPanel();
    }

    private static final String[] TABS = {"Schnell", "Farbe", "Glas", "Form", "Schrift", "Effekte", "Zeichen", "Aufbau"};
    private static final int TAB_CHARS = 5;
    private static final int[] VIEW_MODES = {KeyboardLayout.LETTERS, KeyboardLayout.SYMBOLS, KeyboardLayout.SYMBOLS2,
            KeyboardLayout.NUMBER, KeyboardLayout.PHONE, KeyboardLayout.EMOJIS};
    private static final String[] VIEW_NAMES = {"Buchstaben", "Zahlen & Zeichen", "Zeichen 2", "Ziffernblock", "Telefon", "Emojis"};
    private int previewMode = KeyboardLayout.LETTERS;
    private static final int[] PALETTE = {
            0xFFFFFFFF, 0xFFF2F2F7, 0xFFC7C7CC, 0xFF8E8E93, 0xFF3A3A3C, 0xFF1C1C1E, 0xFF000000,
            0xFFFF3B30, 0xFFFF9500, 0xFFFFCC00, 0xFF34C759, 0xFF00C7BE, 0xFF30B0C7, 0xFF0A84FF,
            0xFF5E5CE6, 0xFFAF52DE, 0xFFFF2D55, 0xFFA2845E, 0xFF00E5FF, 0xFFFF2BD6, 0xFFFF9A62, 0xFF7B4397};

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.BG);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        getWindow().setNavigationBarColor(Ui.BG);
        Brain.get(this);
        designs = Store.designs(this);
        cur = Store.currentIndex(this, designs.size());
        if (getIntent().getBooleanExtra(EXTRA_EDITOR, false)) {
            show(this::home);
            open(this::editor);
        } else {
            show(this::home);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        designs = Store.designs(this);
        cur = Store.currentIndex(this, designs.size());
        if (intent.getBooleanExtra(EXTRA_EDITOR, false)) {
            back.clear();
            show(this::home);
            open(this::editor);
        }
    }

    private String setupState = "";

    private String currentSetupState() {
        return isEnabled() + "/" + isSelected();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshSetupIfChanged();
    }

    private void refreshSetupIfChanged() {
        String st = currentSetupState();
        if (!st.equals(setupState) && showing != null && back.isEmpty()) showing.run();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(saver);
        Store.saveDesigns(this, designs, cur);
        Brain.save(this);
    }

    private Design design() {
        return designs.get(cur);
    }

    private void changed() {
        handler.removeCallbacks(saver);
        handler.postDelayed(saver, 250);
    }

    private void show(Runnable screen) {
        showing = screen;
        screen.run();
    }

    private void open(Runnable screen) {
        if (showing != null) back.push(showing);
        show(screen);
    }

    @Override
    public void onBackPressed() {
        if (!back.isEmpty()) show(back.pop());
        else super.onBackPressed();
    }

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    // ------------------------------------------------------------------ Seitengerüst

    /** Seite mit Zurück-Knopf und Titel in der Mitte (wie bei iOS). */
    private LinearLayout page(String title, boolean withBack, View right) {
        LinearLayout root = Ui.vertical(this);
        root.setBackgroundColor(Ui.BG);
        root.setFitsSystemWindows(true);
        FrameLayout bar = new FrameLayout(this);
        bar.setPadding(dp(16), dp(10), dp(16), dp(6));
        if (withBack) {
            TextView backBtn = Ui.text(this, "‹", 30, Ui.TEXT, false);
            backBtn.setGravity(Gravity.CENTER);
            GradientDrawable g = Ui.round(0xFFFFFFFF, dp(22));
            g.setStroke(dp(1), 0x14000000);
            backBtn.setBackground(g);
            backBtn.setPadding(0, 0, 0, dp(4));
            backBtn.setOnClickListener(v -> onBackPressed());
            bar.addView(backBtn, Ui.frame(dp(44), dp(44), Gravity.START | Gravity.CENTER_VERTICAL));
        }
        TextView t = Ui.text(this, title, 18, Ui.TEXT, true);
        bar.addView(t, Ui.frame(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        if (right != null) bar.addView(right, Ui.frame(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.END | Gravity.CENTER_VERTICAL));
        root.addView(bar, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, dp(64)));
        return root;
    }

    private LinearLayout scrollPage(String title, boolean withBack) {
        LinearLayout root = page(title, withBack, null);
        ScrollView sv = new ScrollView(this);
        LinearLayout content = Ui.vertical(this);
        content.setPadding(0, 0, 0, dp(32));
        sv.addView(content);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        setContentView(root);
        return content;
    }

    /** Bunter Hintergrund hinter der Vorschau, damit man Durchsichtigkeit und Glas sieht. */
    private GradientDrawable wallpaper(float radius) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xFFD8B98F, 0xFF8C7A6B, 0xFF4B4F6B, 0xFF2B2D3A});
        g.setCornerRadius(radius);
        return g;
    }

    private KeyboardView preview(Design d, boolean edit) {
        KeyboardView kv = new KeyboardView(this);
        kv.setDesign(d);
        String lang = Store.activeLanguage(this);
        kv.setLayout(KeyboardLayout.build(edit ? previewMode : KeyboardLayout.LETTERS, KeyboardLayout.FIELD_TEXT, d, "↵", 0, lang));
        kv.setLanguage(lang);
        kv.setSpaceLabel(Sprachen.name(lang));
        List<KeyboardView.Chip> chips = new ArrayList<>();
        chips.add(new KeyboardView.Chip("Hallo", "", KeyboardView.Chip.WORD));
        KeyboardView.Chip mid = new KeyboardView.Chip("Hallo!", "", KeyboardView.Chip.WORD);
        mid.main = true;
        chips.add(mid);
        chips.add(new KeyboardView.Chip("Halloween", "", KeyboardView.Chip.WORD));
        kv.setChips(chips);
        kv.setEditMode(edit);
        return kv;
    }

    // ------------------------------------------------------------------ Übersicht

    private void home() {
        LinearLayout c = scrollPage("Glas-Tastatur", false);

        // Einrichten
        boolean enabled = isEnabled(), selected = isSelected();
        setupState = enabled + "/" + selected;
        if (!enabled || !selected) {
            LinearLayout setup = Ui.card(this);
            setup.addView(Ui.text(this, "In 2 Schritten einrichten", 19, Ui.TEXT, true));
            setup.addView(stepRow(1, "Tastatur einschalten", enabled, v -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))));
            setup.addView(Ui.separator(this));
            setup.addView(stepRow(2, "Als Tastatur auswählen", selected, v -> {
                InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                if (imm != null) imm.showInputMethodPicker();
            }));
            TextView note = Ui.text(this, "Android zeigt beim Einschalten eine Warnung, dass eine Tastatur alles Getippte sehen kann. "
                    + "Diese Tastatur schickt nichts ins Internet. Sie hat gar keine Internet-Berechtigung.", 13, Ui.SECOND, false);
            note.setPadding(0, dp(6), 0, 0);
            setup.addView(note);
            c.addView(setup);
        }

        // Aktuell: Vorschau wie bei iOS
        LinearLayout cardCurrent = Ui.card(this);
        cardCurrent.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView capt = Ui.text(this, "AKTUELL", 15, Ui.SECOND, false);
        capt.setLetterSpacing(0.06f);
        capt.setGravity(Gravity.CENTER);
        cardCurrent.addView(capt);
        TextView name = Ui.text(this, design().name, 17, Ui.TEXT, true);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, dp(2), 0, dp(10));
        cardCurrent.addView(name);

        FrameLayout stage = new FrameLayout(this);
        stage.setBackground(wallpaper(dp(22)));
        stage.setClipToOutline(true);
        KeyboardView kv = preview(design(), false);
        kv.setInteractive(false);
        FrameLayout.LayoutParams kp = Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP);
        kp.setMargins(dp(10), dp(26), dp(10), dp(62));
        stage.addView(kv, kp);
        TextView anpassen = Ui.glassPill(this, "Anpassen", v -> open(this::editor));
        FrameLayout.LayoutParams ap = Ui.frame(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        ap.bottomMargin = dp(14);
        stage.addView(anpassen, ap);
        // Wischen wechselt das Design
        GestureDetector gd = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (Math.abs(vx) < Math.abs(vy)) return false;
                selectDesign(cur + (vx < 0 ? 1 : -1));
                return true;
            }

            @Override
            public boolean onSingleTapUp(MotionEvent e) {
                open(SettingsActivity.this::editor);
                return true;
            }
        });
        stage.setOnTouchListener((v, e) -> gd.onTouchEvent(e));
        cardCurrent.addView(stage, Ui.lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Punkte
        LinearLayout dots = Ui.horizontal(this);
        dots.setGravity(Gravity.CENTER);
        dots.setPadding(0, dp(14), 0, dp(10));
        for (int i = 0; i < designs.size(); i++) {
            final int idx = i;
            View dot = new View(this);
            dot.setBackground(Ui.round(i == cur ? Ui.TEXT : 0xFFC7C7CC, dp(4)));
            LinearLayout.LayoutParams p = Ui.lp(dp(8), dp(8));
            p.setMargins(dp(5), 0, dp(5), 0);
            dot.setOnClickListener(v -> selectDesign(idx));
            dots.addView(dot, p);
        }
        cardCurrent.addView(dots);
        TextView howTo = Ui.text(this, "Tippen = anpassen · Wischen = Design wechseln", 13, Ui.SECOND, false);
        howTo.setGravity(Gravity.CENTER);
        cardCurrent.addView(howTo);
        LinearLayout small = Ui.horizontal(this);
        small.setGravity(Gravity.CENTER);
        small.setPadding(0, dp(10), 0, dp(4));
        TextView rename = Ui.text(this, "Umbenennen", 15, Ui.BLUE, false);
        rename.setOnClickListener(v -> renameDesign());
        TextView del = Ui.text(this, "Löschen", 15, Ui.RED, false);
        del.setOnClickListener(v -> deleteDesign());
        TextView copyD = Ui.text(this, "Kopieren", 15, Ui.BLUE, false);
        copyD.setOnClickListener(v -> {
            Design nd = design().copy();
            nd.name = design().name + " 2";
            designs.add(nd);
            selectDesign(designs.size() - 1);
        });
        small.addView(copyD);
        small.addView(Ui.text(this, "   ·   ", 15, Ui.SECOND, false));
        small.addView(rename);
        small.addView(Ui.text(this, "   ·   ", 15, Ui.SECOND, false));
        small.addView(del);
        cardCurrent.addView(small);
        c.addView(cardCurrent);

        // Galerie: ein Tipp übernimmt ein Design
        c.addView(Ui.caption(this, "Designs – antippen zum Ausprobieren"));
        HorizontalScrollView gal = new HorizontalScrollView(this);
        gal.setHorizontalScrollBarEnabled(false);
        LinearLayout galCol = Ui.vertical(this);
        galCol.setPadding(dp(16), dp(4), dp(16), dp(8));
        LinearLayout row1 = Ui.horizontal(this), row2 = Ui.horizontal(this);
        galCol.addView(row1);
        galCol.addView(row2);
        for (int i = 0; i < Design.PRESETS.length; i++) (i % 2 == 0 ? row1 : row2).addView(galleryTile(Design.PRESETS[i]));
        gal.addView(galCol);
        c.addView(gal);

        // Weitere Einstellungen
        LinearLayout list = Ui.card(this);
        list.setPadding(dp(16), dp(2), dp(16), dp(2));
        list.addView(Ui.row(this, "🌐", "Sprachen", languagesSummary(), v -> open(this::languagePage)));
        list.addView(Ui.separator(this));
        list.addView(Ui.row(this, "✨", "KI & Vorschläge", null, v -> open(this::aiPage)));
        list.addView(Ui.separator(this));
        list.addView(Ui.row(this, "👤", "Meine Daten", null, v -> open(this::dataPage)));
        list.addView(Ui.separator(this));
        list.addView(Ui.row(this, "🔊", "Ton & Vibration", null, v -> open(this::feelPage)));
        list.addView(Ui.separator(this));
        list.addView(Ui.row(this, "ⓘ", "Über die Tastatur", null, v -> open(this::aboutPage)));
        c.addView(list);

        c.addView(Ui.caption(this, "Ausprobieren"));
        LinearLayout tryCard = Ui.card(this);
        tryCard.addView(Ui.input(this, "Hier tippen …", "", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES | InputType.TYPE_TEXT_FLAG_MULTI_LINE));
        c.addView(tryCard);
    }

    private LinearLayout stepRow(int n, String label, boolean done, View.OnClickListener l) {
        LinearLayout r = Ui.horizontal(this);
        r.setPadding(0, dp(12), 0, dp(12));
        TextView num = Ui.text(this, done ? "✓" : String.valueOf(n), 15, Color.WHITE, true);
        num.setGravity(Gravity.CENTER);
        num.setBackground(Ui.round(done ? 0xFF34C759 : Ui.BLUE, dp(14)));
        r.addView(num, Ui.lp(dp(28), dp(28)));
        TextView t = Ui.text(this, "  " + label, 17, done ? Ui.SECOND : Ui.TEXT, false);
        r.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        if (!done) r.addView(Ui.text(this, "›", 22, 0xFFC7C7CC, false));
        r.setOnClickListener(l);
        return r;
    }

    private boolean isEnabled() {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm == null) return false;
        for (InputMethodInfo i : imm.getEnabledInputMethodList())
            if (i.getPackageName().equals(getPackageName())) return true;
        return false;
    }

    private boolean isSelected() {
        String id = Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
        return id != null && id.startsWith(getPackageName() + "/");
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        // nach dem Auswählen im Android-Fenster den Haken sofort zeigen
        if (hasFocus) handler.postDelayed(this::refreshSetupIfChanged, 300);
    }

    private static final java.util.Map<String, android.graphics.Bitmap> THUMBS = new java.util.HashMap<>();

    /** Kleines Vorschaubild eines Designs (wird einmal gezeichnet und gemerkt). */
    private android.graphics.Bitmap thumb(String presetName) {
        android.graphics.Bitmap b = THUMBS.get(presetName);
        if (b != null) return b;
        Design d = Design.preset(presetName);
        KeyboardView kv = new KeyboardView(this);
        kv.setDesign(d);
        String lang = Store.activeLanguage(this);
        kv.setLayout(KeyboardLayout.build(KeyboardLayout.LETTERS, KeyboardLayout.FIELD_TEXT, d, "↵", 0, lang));
        kv.setSpaceLabel(Sprachen.name(lang));
        int w = dp(300);
        kv.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int h = Math.max(1, kv.getMeasuredHeight());
        kv.layout(0, 0, w, h);
        b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas cv = new android.graphics.Canvas(b);
        cv.drawColor(0xFF6E6A80);
        kv.draw(cv);
        THUMBS.put(presetName, b);
        return b;
    }

    private View galleryTile(String presetName) {
        LinearLayout tile = Ui.vertical(this);
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        android.widget.ImageView iv = new android.widget.ImageView(this);
        // Vorschaubilder nacheinander zeichnen, damit die Seite sofort erscheint
        android.graphics.Bitmap ready = THUMBS.get(presetName);
        if (ready != null) iv.setImageBitmap(ready);
        else handler.post(() -> iv.setImageBitmap(thumb(presetName)));
        iv.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        iv.setClipToOutline(true);
        iv.setBackground(Ui.round(0xFF6E6A80, dp(14)));
        boolean isCurrent = presetName.equals(design().name);
        if (isCurrent) iv.setForeground(strokeOnly(Ui.BLUE, dp(14)));
        tile.addView(iv, Ui.lp(dp(150), dp(104)));
        TextView t = Ui.text(this, presetName, 14, isCurrent ? Ui.BLUE : Ui.TEXT, isCurrent);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(6), 0, 0);
        tile.addView(t);
        LinearLayout.LayoutParams lp = Ui.lp(dp(150), ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, dp(12), dp(10));
        tile.setLayoutParams(lp);
        tile.setOnClickListener(v -> usePreset(presetName));
        return tile;
    }

    private static GradientDrawable strokeOnly(int color, float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(radius);
        g.setStroke((int) (radius / 4), color);
        g.setColor(0x00000000);
        return g;
    }

    /** Design aus der Galerie übernehmen: schon vorhanden → auswählen, sonst als neues Design anlegen. */
    private void usePreset(String presetName) {
        for (int i = 0; i < designs.size(); i++) {
            if (designs.get(i).name.equals(presetName)) {
                selectDesign(i);
                return;
            }
        }
        designs.add(Design.preset(presetName));
        selectDesign(designs.size() - 1);
    }

    private void selectDesign(int i) {
        if (designs.isEmpty()) return;
        cur = (i + designs.size()) % designs.size();
        Store.saveDesigns(this, designs, cur);
        show(this::home);
    }

    private void newDesign() {
        String[] items = new String[Design.PRESETS.length + 1];
        items[0] = "Kopie von „" + design().name + "“";
        System.arraycopy(Design.PRESETS, 0, items, 1, Design.PRESETS.length);
        new AlertDialog.Builder(this).setTitle("Neues Design – Startpunkt").setItems(items, (d, which) -> {
            Design nd = which == 0 ? design().copy() : Design.preset(items[which]);
            if (which == 0) nd.name = design().name + " 2";
            designs.add(nd);
            cur = designs.size() - 1;
            Store.saveDesigns(this, designs, cur);
            show(this::home);
            open(this::editor);
        }).show();
    }

    private void renameDesign() {
        EditText e = Ui.input(this, "Name", design().name, 0);
        e.setPadding(dp(20), dp(10), dp(20), dp(10));
        new AlertDialog.Builder(this).setTitle("Umbenennen").setView(e).setPositiveButton("OK", (d, w) -> {
            String n = e.getText().toString().trim();
            if (!n.isEmpty()) design().name = n;
            Store.saveDesigns(this, designs, cur);
            show(this::home);
        }).setNegativeButton("Abbrechen", null).show();
    }

    private void deleteDesign() {
        if (designs.size() <= 1) {
            new AlertDialog.Builder(this).setMessage("Das letzte Design kann man nicht löschen.").setPositiveButton("OK", null).show();
            return;
        }
        new AlertDialog.Builder(this).setTitle("„" + design().name + "“ löschen?").setPositiveButton("Löschen", (d, w) -> {
            designs.remove(cur);
            cur = Math.max(0, cur - 1);
            Store.saveDesigns(this, designs, cur);
            show(this::home);
        }).setNegativeButton("Abbrechen", null).show();
    }

    // ------------------------------------------------------------------ Freier Editor

    private void editor() {
        undo.clear();
        redo.clear();
        LinearLayout tools = Ui.horizontal(this);
        TextView un = Ui.text(this, "↶", 24, Ui.BLUE, false);
        un.setPadding(dp(10), 0, dp(10), 0);
        un.setOnClickListener(v -> doUndo(true));
        TextView re = Ui.text(this, "↷", 24, Ui.BLUE, false);
        re.setPadding(dp(10), 0, dp(4), 0);
        re.setOnClickListener(v -> doUndo(false));
        tools.addView(un);
        tools.addView(re);
        LinearLayout root = page("Anpassen", true, tools);
        setContentView(root);

        // Vorschau auf buntem Hintergrund
        FrameLayout stage = new FrameLayout(this);
        stage.setBackground(wallpaper(dp(24)));
        stage.setPadding(dp(8), dp(10), dp(8), dp(10));
        editPreview = preview(design(), true);
        editPreview.setSelectedPart(part);
        editPreview.setListener(new KeyboardView.Listener() {
            @Override
            public void onPartTapped(String p, KeyboardLayout.Key key) {
                part = p;
                partKey = key;
                editPreview.setResizeKey(key != null && key.type >= 0 ? key.id() : null);
                editPreview.setSelectedPart(part);
                refreshParts();
                if (tab == 0) selectTab(1);
                else refreshPanel();
            }

            @Override
            public void onEditStart() {
                remember();
            }

            @Override
            public void onResizeStart(KeyboardLayout.Key k) {
                remember();
                resizeId = k.id();
                resizeRow = rowKeyOf(k.id());
                resizeStartW = intOf(design().widths.get(resizeId), 100);
                resizeStartH = resizeRow == null ? 100 : intOf(design().heights.get(resizeRow), 100);
            }

            @Override
            public void onResize(KeyboardLayout.Key k, float wf, float hf) {
                int w = Math.max(20, Math.min(250, Math.round(resizeStartW * wf)));
                if (w == 100) design().widths.remove(resizeId);
                else design().widths.put(resizeId, String.valueOf(w));
                if (resizeRow != null) {
                    int h = Math.max(40, Math.min(250, Math.round(resizeStartH * hf)));
                    if (h == 100) design().heights.remove(resizeRow);
                    else design().heights.put(resizeRow, String.valueOf(h));
                }
                afterEdit();
                handler.removeCallbacks(panelRefresher);
                handler.postDelayed(panelRefresher, 350);
            }

            @Override
            public void onHeightChanged(int pct) {
                design().heightPct = pct;
                editPreview.setDesign(design());
                changed();
            }
        });
        stage.addView(editPreview, Ui.frame(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM));
        LinearLayout.LayoutParams sp = Ui.margins(this, 12, 0, 12, 4);
        root.addView(stage, sp);
        TextView tip = Ui.text(this, "Tippe auf ein Teil. Ziehe den blauen Strich, um die Tastatur höher oder flacher zu machen.", 13, Ui.SECOND, false);
        tip.setGravity(Gravity.CENTER);
        tip.setPadding(dp(20), dp(2), dp(20), dp(4));
        root.addView(tip);

        // Ansicht: jede Tastatur-Seite lässt sich bearbeiten
        int vm = 0;
        for (int i = 0; i < VIEW_MODES.length; i++) if (VIEW_MODES[i] == previewMode) vm = i;
        View views = Ui.choices(this, VIEW_NAMES, vm, i -> {
            previewMode = VIEW_MODES[i];
            partKey = null;
            if (part.startsWith("key:")) part = Design.LETTERS;
            afterEdit();
            refreshParts();
            refreshPanel();
        });
        views.setPadding(dp(12), 0, dp(12), 0);
        partBar = Ui.vertical(this);
        partBar.addView(views);

        // Teile
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        partRow = Ui.horizontal(this);
        partRow.setPadding(dp(12), dp(4), dp(12), dp(4));
        hs.addView(partRow);
        partBar.addView(hs);
        root.addView(partBar);
        refreshParts();

        // Werkzeuge
        HorizontalScrollView ts = new HorizontalScrollView(this);
        ts.setHorizontalScrollBarEnabled(false);
        LinearLayout tabsRow = Ui.horizontal(this);
        tabsRow.setPadding(dp(12), dp(2), dp(12), dp(6));
        tabViews = new TextView[TABS.length];
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            TextView t = Ui.text(this, TABS[i], 16, i == tab ? Ui.BLUE : Ui.SECOND, true);
            t.setPadding(dp(12), dp(8), dp(12), dp(8));
            t.setOnClickListener(v -> selectTab(idx));
            tabViews[i] = t;
            tabsRow.addView(t);
        }
        ts.addView(tabsRow);
        root.addView(ts);

        ScrollView sv = new ScrollView(this);
        panel = Ui.card(this);
        LinearLayout holder = Ui.vertical(this);
        holder.addView(panel);
        holder.setPadding(0, 0, 0, dp(24));
        sv.addView(holder);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        refreshPanel();
    }

    private void refreshParts() {
        if (partRow == null) return;
        partRow.removeAllViews();
        for (String g : Design.GROUPS) addPartChip(g, Design.groupName(g), part.equals(g));
        if (partKey != null) {
            String keyPart = "key:" + partKey.id();
            boolean own = design().parts.containsKey(keyPart);
            TextView t = chip(own ? "✓ Nur „" + partKey.id() + "“" : "Nur „" + partKey.id() + "“ ändern", own && part.equals(keyPart));
            t.setOnClickListener(v -> {
                remember();
                if (own) {
                    design().parts.remove(keyPart);
                    part = partKey.group;
                } else {
                    design().parts.put(keyPart, design().styleFor(partKey.group, null).copy());
                    part = keyPart;
                }
                afterEdit();
                refreshParts();
                refreshPanel();
            });
            partRow.addView(t);
        }
    }

    private void addPartChip(String p, String label, boolean sel) {
        TextView t = chip(label, sel);
        t.setOnClickListener(v -> {
            part = p;
            if (partKey != null && !partKey.group.equals(p)) partKey = null;
            editPreview.setSelectedPart(part);
            refreshParts();
            refreshPanel();
        });
        partRow.addView(t);
    }

    private TextView chip(String label, boolean sel) {
        TextView t = Ui.text(this, label, 15, sel ? Color.WHITE : Ui.TEXT, true);
        t.setPadding(dp(14), dp(8), dp(14), dp(8));
        t.setBackground(Ui.round(sel ? Ui.BLUE : 0xFFFFFFFF, dp(18)));
        LinearLayout.LayoutParams p = Ui.lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, 0, dp(8), 0);
        t.setLayoutParams(p);
        return t;
    }

    private Style style() {
        Style s = design().parts.get(part);
        if (s == null) {
            s = design().styleFor(part.startsWith("key:") && partKey != null ? partKey.group : part, null);
        }
        return s;
    }

    private String snapshot() {
        try {
            return design().toJson().toString();
        } catch (JSONException e) {
            return "";
        }
    }

    private void remember() {
        undo.push(snapshot());
        if (undo.size() > 60) undo.removeLast();
        redo.clear();
    }

    private void doUndo(boolean isUndo) {
        Deque<String> from = isUndo ? undo : redo, to = isUndo ? redo : undo;
        if (from.isEmpty()) return;
        to.push(snapshot());
        try {
            designs.set(cur, Design.fromJson(new JSONObject(from.pop())));
        } catch (JSONException ignored) {
        }
        if (!design().parts.containsKey(part)) part = Design.LETTERS;
        afterEdit();
        refreshParts();
        refreshPanel();
    }

    private String resizeId, resizeRow;
    private int resizeStartW, resizeStartH;
    private final Runnable panelRefresher = this::refreshPanel;

    private static int intOf(String v, int def) {
        try {
            return v == null ? def : Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    /** "mode:reihe" der Reihe, in der die Taste liegt (oder null). */
    private String rowKeyOf(String id) {
        if (editPreview == null) return null;
        List<List<KeyboardLayout.Key>> rows = editPreview.getKeyboardLayout().rows;
        for (int i = 0; i < rows.size(); i++)
            for (KeyboardLayout.Key k : rows.get(i)) if (id.equals(k.id())) return previewMode + ":" + i;
        return null;
    }

    private void afterEdit() {
        editPreview.setDesign(design());
        editPreview.setResizeKey(partKey != null && partKey.type >= 0 ? partKey.id() : null);
        editPreview.setLayout(KeyboardLayout.build(previewMode, KeyboardLayout.FIELD_TEXT, design(), "↵", 0, Store.activeLanguage(this)));
        editPreview.setSelectedPart(tab == 0 ? null : part);
        changed();
    }

    private void refreshPanel() {
        if (panel == null) return;
        panel.removeAllViews();
        Style s = style();
        boolean isBg = part.equals(Design.BG);
        TextView head = Ui.text(this, Design.groupName(part), 13, Ui.SECOND, false);
        head.setPadding(0, 0, 0, dp(4));
        panel.addView(head);
        Runnable start = this::remember;
        if (partBar != null) partBar.setVisibility(tab == 0 ? View.GONE : View.VISIBLE);
        if (editPreview != null) editPreview.setSelectedPart(tab == 0 ? null : part);
        if (tab == 0) {
            head.setText("Gilt für die ganze Tastatur – für Einzelnes die anderen Reiter");
            quickPanel();
            return;
        }
        switch (tab - 1) {
            case 0: { // Farbe
                colorEditor("Farbe", s.color1, v -> { s.color1 = v; afterEdit(); });
                panel.addView(Ui.slider(this, "Durchsichtigkeit", 0, 100, transparency(s.color1), " %",
                        v -> { s.color1 = withTransparency(s.color1, v); afterEdit(); }, start));
                panel.addView(Ui.switchRow(this, "Verlauf", "Fließender Übergang in eine zweite Farbe", s.gradient, (b, on) -> {
                    remember();
                    s.gradient = on;
                    afterEdit();
                    refreshPanel();
                }));
                if (s.gradient) {
                    colorEditor("Farbe 2", s.color2, v -> { s.color2 = v; afterEdit(); });
                    panel.addView(Ui.slider(this, "Durchsichtigkeit 2", 0, 100, transparency(s.color2), " %",
                            v -> { s.color2 = withTransparency(s.color2, v); afterEdit(); }, start));
                    panel.addView(Ui.slider(this, "Richtung", 0, 359, s.gradAngle, "°", v -> { s.gradAngle = v; afterEdit(); }, start));
                }
                if (!isBg) colorEditor("Schriftfarbe", s.textColor, v -> { s.textColor = v; afterEdit(); });
                break;
            }
            case 1: // Glas
                panel.addView(Ui.slider(this, "Glas-Stärke", 0, 100, s.glass, " %", v -> { s.glass = v; afterEdit(); }, start));
                panel.addView(Ui.slider(this, "Durchsichtigkeit", 0, 100, transparency(s.color1), " %",
                        v -> { s.color1 = withTransparency(s.color1, v); afterEdit(); }, start));
                if (s.gradient)
                    panel.addView(Ui.slider(this, "Durchsichtigkeit unten/hinten", 0, 100, transparency(s.color2), " %",
                            v -> { s.color2 = withTransparency(s.color2, v); afterEdit(); }, start));
                panel.addView(Ui.text(this, "Tipp: Mit „Verlauf“ unter Farbe kann ein Teil der Taste durchsichtig sein und der andere nicht.", 13, Ui.SECOND, false));
                break;
            case 2: // Form
                panel.addView(Ui.slider(this, "Ecken-Rundung", 0, 40, s.corner, " dp", v -> { s.corner = v; afterEdit(); }, start));
                panel.addView(Ui.slider(this, "Rand-Dicke", 0, 50, s.border, "", v -> { s.border = v; afterEdit(); }, start));
                colorEditor("Randfarbe", s.borderColor, v -> { s.borderColor = v; afterEdit(); });
                panel.addView(Ui.slider(this, "Rand-Durchsichtigkeit", 0, 100, transparency(s.borderColor), " %",
                        v -> { s.borderColor = withTransparency(s.borderColor, v); afterEdit(); }, start));
                panel.addView(Ui.switchRow(this, "Rand-Verlauf", "Der Rand geht in eine zweite Farbe über, z.B. wie Chrom", s.borderGradient, (b, on) -> {
                    remember();
                    s.borderGradient = on;
                    afterEdit();
                    refreshPanel();
                }));
                if (s.borderGradient) colorEditor("Randfarbe 2", s.borderColor2, v -> { s.borderColor2 = v; afterEdit(); });
                break;
            case 3: { // Schrift
                if (isBg) {
                    panel.addView(Ui.text(this, "Der Hintergrund hat keine Schrift. Tippe oben auf eine Taste oder die Vorschlagsleiste.", 15, Ui.SECOND, false));
                    break;
                }
                String[] fonts = {"sans", "serif", "mono", "condensed", "rund", "schreibmaschine", "pixel", "handschrift", "plakat", "zukunft", "weich"};
                String[] fontNames = {"Normal", "Mit Füßchen", "Computer", "Schmal", "Rund", "Schreibmaschine", "Pixel", "Handschrift", "Plakat", "Zukunft", "Weich"};
                panel.addView(Ui.text(this, "Schriftart", 15, Ui.TEXT, false));
                panel.addView(Ui.choices(this, fontNames, Math.max(0, Arrays.asList(fonts).indexOf(s.font)), i -> {
                    remember();
                    s.font = fonts[i];
                    afterEdit();
                }));
                panel.addView(Ui.slider(this, "Größe", 8, 40, s.textSize, "", v -> { s.textSize = v; afterEdit(); }, start));
                panel.addView(Ui.slider(this, "Dicke", 100, 900, s.textWeight, "", v -> { s.textWeight = v; afterEdit(); }, start));
                panel.addView(Ui.slider(this, "Schräge", 0, 30, s.italic, "", v -> { s.italic = v; afterEdit(); }, start));
                panel.addView(Ui.slider(this, "Breite (stauchen/strecken)", 60, 160, s.textScaleX, " %", v -> { s.textScaleX = v; afterEdit(); }, start));
                colorEditor("Schriftfarbe", s.textColor, v -> { s.textColor = v; afterEdit(); });
                break;
            }
            case 4: // Effekte
                panel.addView(Ui.slider(this, "Schatten", 0, 100, s.shadow, " %", v -> { s.shadow = v; afterEdit(); }, start));
                panel.addView(Ui.slider(this, "Leuchten", 0, 100, s.glow, " %", v -> { s.glow = v; afterEdit(); }, start));
                panel.addView(Ui.text(this, "Das Leuchten nimmt die Randfarbe. Ohne Rand die Hauptfarbe.", 13, Ui.SECOND, false));
                break;
            case TAB_CHARS:
                charsPanel();
                break;
            default: { // Aufbau (gilt für die ganze Tastatur)
                Design d = design();
                panel.addView(Ui.text(this, "Gilt für die ganze Tastatur", 13, Ui.SECOND, false));
                panel.addView(Ui.slider(this, "Höhe", 60, 170, d.heightPct, " %", v -> { d.heightPct = v; afterEdit(); }, start));
                panel.addView(Ui.slider(this, "Abstand zwischen Tasten", 0, 20, d.gap, " dp", v -> { d.gap = v; afterEdit(); }, start));
                panel.addView(Ui.slider(this, "Abstand zum Rand", 0, 24, d.padding, " dp", v -> { d.padding = v; afterEdit(); }, start));
                panel.addView(Ui.slider(this, "Höhe der Vorschlagsleiste", 30, 64, d.barHeight, " dp", v -> { d.barHeight = v; afterEdit(); }, start));
                panel.addView(Ui.switchRow(this, "Zahlenreihe", "Zahlen 1–0 immer oben", d.numberRow, (b, on) -> {
                    remember();
                    d.numberRow = on;
                    afterEdit();
                }));
                panel.addView(Ui.switchRow(this, "Großer Buchstabe beim Tippen", "Zeigt die Taste vergrößert über dem Finger", d.popup, (b, on) -> {
                    remember();
                    d.popup = on;
                    afterEdit();
                }));
                panel.addView(Ui.text(this, "Einhand-Modus", 15, Ui.TEXT, false));
                panel.addView(Ui.choices(this, new String[]{"Aus", "Links", "Rechts"}, d.oneHand, i -> {
                    remember();
                    d.oneHand = i;
                    afterEdit();
                }));
                panel.addView(Ui.slider(this, "Breite im Einhand-Modus", 55, 95, d.oneHandWidth, " %", v -> { d.oneHandWidth = v; afterEdit(); }, start));
                break;
            }
        }
        // Stil kopieren / einfügen / zurücksetzen
        if (tab >= 1 && tab - 1 < TAB_CHARS) {
            LinearLayout actions = Ui.horizontal(this);
            actions.setGravity(Gravity.CENTER);
            actions.setPadding(0, dp(14), 0, dp(4));
            TextView copy = Ui.text(this, "Stil kopieren", 15, Ui.BLUE, false);
            copy.setOnClickListener(v -> clipboardStyle = style().copy());
            TextView paste = Ui.text(this, "Einfügen", 15, Ui.BLUE, false);
            paste.setOnClickListener(v -> {
                if (clipboardStyle == null) return;
                remember();
                design().parts.put(part, clipboardStyle.copy());
                afterEdit();
                refreshPanel();
            });
            TextView reset = Ui.text(this, "Zurücksetzen", 15, Ui.RED, false);
            reset.setOnClickListener(v -> {
                remember();
                if (part.startsWith("key:")) {
                    design().parts.remove(part);
                    if (partKey != null) part = partKey.group;
                } else {
                    Design base = Design.preset(Arrays.asList(Design.PRESETS).contains(design().name) ? design().name : "Glas hell");
                    design().parts.put(part, base.styleFor(part, null).copy());
                }
                afterEdit();
                refreshParts();
                refreshPanel();
            });
            actions.addView(copy);
            if (!part.startsWith("key:") && Arrays.asList(Design.LETTERS, Design.SPECIAL, Design.SPACE, Design.ENTER).contains(part)) {
                TextView all = Ui.text(this, "Für alle Tasten", 15, Ui.BLUE, false);
                all.setOnClickListener(v -> {
                    remember();
                    sameLookAs(part, !part.equals(Design.ENTER));
                    afterEdit();
                    refreshPanel();
                });
                actions.addView(Ui.text(this, "   ·   ", 15, Ui.SECOND, false));
                actions.addView(all);
            }
            actions.addView(Ui.text(this, "   ·   ", 15, Ui.SECOND, false));
            actions.addView(paste);
            actions.addView(Ui.text(this, "   ·   ", 15, Ui.SECOND, false));
            actions.addView(reset);
            panel.addView(actions);
        }
    }

    /**
     * Überträgt das Aussehen (Farbe, Verlauf, Glas, Form, Rand, Schatten, Leuchten) eines Teils
     * auf Buchstaben, Sondertasten und Leertaste. Schrift, Schriftfarbe und Schriftgröße bleiben.
     * @param keepEnter Enter-Taste behalten (sonst wird sie auch angepasst)
     */
    private void sameLookAs(String source, boolean keepEnter) {
        Design d = design();
        Style src = d.styleFor(source, null);
        List<String> targets = new ArrayList<>(Arrays.asList(Design.LETTERS, Design.SPECIAL, Design.SPACE));
        if (!keepEnter) targets.add(Design.ENTER);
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

    /** Alle Tasten-Teile auf einmal (Buchstaben, Sondertasten, Leertaste). */
    private Style[] keyStyles() {
        Design d = design();
        return new Style[]{d.styleFor(Design.LETTERS, null), d.styleFor(Design.SPECIAL, null), d.styleFor(Design.SPACE, null)};
    }

    private Style[] allStyles() {
        List<Style> l = new ArrayList<>(design().parts.values());
        return l.toArray(new Style[0]);
    }

    private void paletteRow(String title, Ui.IntSink sink) {
        panel.addView(Ui.text(this, title, 15, Ui.TEXT, false));
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = Ui.horizontal(this);
        row.setPadding(0, dp(6), 0, dp(10));
        for (int col : PALETTE) {
            View dot = new View(this);
            GradientDrawable g = Ui.round(col, dp(16));
            g.setStroke(dp(1), 0x22000000);
            dot.setBackground(g);
            LinearLayout.LayoutParams p = Ui.lp(dp(32), dp(32));
            p.setMargins(0, 0, dp(8), 0);
            dot.setOnClickListener(v -> {
                remember();
                sink.set(col);
                afterEdit();
            });
            row.addView(dot, p);
        }
        hs.addView(row);
        panel.addView(hs);
    }

    /** Reiter „Schnell“: die wichtigsten Dinge mit einem Tipp, für die ganze Tastatur. */
    private void quickPanel() {
        Design d = design();
        Runnable start = this::remember;
        panel.addView(Ui.text(this, "Alle Tasten gleich aussehen lassen wie …", 15, Ui.TEXT, false));
        final String[] sources = {Design.LETTERS, Design.SPECIAL, Design.SPACE, Design.ENTER};
        panel.addView(Ui.choices(this, new String[]{"Buchstaben", "Sondertasten", "Leertaste", "Enter"}, -1, i -> {
            remember();
            sameLookAs(sources[i], i != 3);
            afterEdit();
        }));
        paletteRow("Tastenfarbe", col -> {
            for (Style k : keyStyles()) {
                k.color1 = (col & 0x00FFFFFF) | (k.color1 & 0xFF000000);
                k.color2 = (col & 0x00FFFFFF) | (k.color2 & 0xFF000000);
            }
        });
        paletteRow("Schriftfarbe", col -> {
            for (Style k : keyStyles()) k.textColor = col;
            d.styleFor(Design.BAR, null).textColor = col;
        });
        paletteRow("Hintergrund", col -> {
            Style bg = d.styleFor(Design.BG, null);
            bg.color1 = col;
            bg.color2 = darker(col);
        });
        paletteRow("Akzent (Enter-Taste)", col -> {
            Style en = d.styleFor(Design.ENTER, null);
            en.color1 = col;
            en.color2 = darker(col);
            en.borderColor = col;
        });
        paletteRow("Auswahlfarbe (beim langen Drücken, z.B. ß auf s)", col -> d.highlight = col);
        TextView autoHl = Ui.text(this, d.highlight == 0 ? "✓ Automatisch wie die Enter-Taste" : "Automatisch wie die Enter-Taste", 14, Ui.BLUE, false);
        autoHl.setPadding(0, 0, 0, dp(10));
        autoHl.setOnClickListener(v -> {
            remember();
            d.highlight = 0;
            afterEdit();
            refreshPanel();
        });
        panel.addView(autoHl);
        int t = transparency(d.styleFor(Design.LETTERS, null).color1);
        panel.addView(Ui.slider(this, "Durchsichtigkeit der Tasten", 0, 100, t, " %", v -> {
            for (Style k : keyStyles()) {
                k.color1 = withTransparency(k.color1, v);
                k.color2 = withTransparency(k.color2, Math.min(100, v + 30));
            }
            afterEdit();
        }, start));
        panel.addView(Ui.slider(this, "Glas", 0, 100, d.styleFor(Design.LETTERS, null).glass, " %", v -> {
            for (Style k : keyStyles()) k.glass = v;
            d.styleFor(Design.ENTER, null).glass = v;
            afterEdit();
        }, start));
        panel.addView(Ui.text(this, "Form der Tasten", 15, Ui.TEXT, false));
        int[] corners = {0, 6, 12, 22, 40};
        int cc = d.styleFor(Design.LETTERS, null).corner, ci = 0;
        for (int i = 0; i < corners.length; i++) if (Math.abs(corners[i] - cc) < Math.abs(corners[ci] - cc)) ci = i;
        panel.addView(Ui.choices(this, new String[]{"Eckig", "Leicht rund", "Rund", "Sehr rund", "Pille"}, ci, i -> {
            remember();
            for (Style k : allStyles()) if (k != d.styleFor(Design.BG, null) && k != d.styleFor(Design.BAR, null)) k.corner = corners[i];
            afterEdit();
        }));
        panel.addView(Ui.text(this, "Schrift", 15, Ui.TEXT, false));
        String[] fonts = {"sans", "serif", "mono", "rund", "schreibmaschine", "pixel", "handschrift", "plakat", "zukunft", "weich"};
        String[] fontNames = {"Normal", "Mit Füßchen", "Computer", "Rund", "Schreibmaschine", "Pixel", "Handschrift", "Plakat", "Zukunft", "Weich"};
        panel.addView(Ui.choices(this, fontNames, Math.max(0, Arrays.asList(fonts).indexOf(d.styleFor(Design.LETTERS, null).font)), i -> {
            remember();
            for (Style k : allStyles()) k.font = fonts[i];
            afterEdit();
        }));
        panel.addView(Ui.slider(this, "Leuchten", 0, 100, d.styleFor(Design.LETTERS, null).glow, " %", v -> {
            for (Style k : keyStyles()) k.glow = v;
            afterEdit();
        }, start));
        panel.addView(Ui.slider(this, "Höhe der Tastatur", 60, 170, d.heightPct, " %", v -> { d.heightPct = v; afterEdit(); }, start));
        panel.addView(Ui.slider(this, "Abstand zwischen Tasten", 0, 20, d.gap, " dp", v -> { d.gap = v; afterEdit(); }, start));
        TextView more = Ui.text(this, "Mehr? Tippe in der Vorschau auf ein Teil oder eine Taste und nimm die anderen Reiter oben.", 13, Ui.SECOND, false);
        more.setPadding(0, dp(10), 0, 0);
        panel.addView(more);
    }

    private static int darker(int col) {
        float[] hsv = new float[3];
        Color.colorToHSV(col, hsv);
        hsv[2] = hsv[2] * 0.7f;
        return Color.HSVToColor(Color.alpha(col), hsv);
    }

    /** Eingabefeld, das bei jeder Änderung sofort speichert und die Vorschau neu zeichnet. */
    private EditText liveInput(String hint, String value, java.util.function.Consumer<String> sink) {
        EditText e = Ui.input(this, hint, value, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        final boolean[] saved = {false};
        e.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int a, int b, int d) {}
            @Override public void onTextChanged(CharSequence c, int a, int b, int d) {}
            @Override public void afterTextChanged(android.text.Editable ed) {
                if (!saved[0]) {
                    remember();
                    saved[0] = true;
                }
                sink.accept(ed.toString());
                afterEdit();
            }
        });
        return e;
    }

    private static void putOrRemove(java.util.Map<String, String> m, String k, String v) {
        if (v == null || v.isEmpty()) m.remove(k);
        else m.put(k, v);
    }

    /** Zeichen: Beschriftung, Ausgabe und Breite jeder Taste, ganze Reihen, Belegung. */
    private void charsPanel() {
        Design d = design();
        if (partKey != null && partKey.type >= 0) {
            final String id = partKey.id();
            panel.addView(Ui.text(this, "Taste „" + id + "“", 17, Ui.TEXT, true));
            panel.addView(Ui.text(this, "Beschriftung (was auf der Taste steht)", 13, Ui.SECOND, false));
            panel.addView(liveInput(partKey.label, d.labels.containsKey(id) ? d.labels.get(id) : "",
                    v -> putOrRemove(d.labels, id, v)));
            if (partKey.type == KeyboardLayout.CHAR || partKey.type == KeyboardLayout.SPACE) {
                panel.addView(Ui.text(this, "Tippt (was beim Drücken geschrieben wird – auch mehrere Zeichen oder ganze Wörter)", 13, Ui.SECOND, false));
                panel.addView(liveInput(partKey.text == null ? "" : partKey.text, d.outputs.containsKey(id) ? d.outputs.get(id) : "",
                        v -> putOrRemove(d.outputs, id, v)));
            }
            int w = 100;
            try {
                if (d.widths.containsKey(id)) w = Integer.parseInt(d.widths.get(id));
            } catch (NumberFormatException ignored) {
            }
            panel.addView(Ui.text(this, "Tipp: Halte die ausgewählte Taste in der Vorschau fest und ziehe – nach rechts/links für die Breite, nach unten/oben für die Höhe.", 13, Ui.BLUE, false));
            panel.addView(Ui.slider(this, "Breite (0 = Taste ausblenden)", 0, 250, w, " %", v -> {
                if (v == 100) d.widths.remove(id);
                else d.widths.put(id, String.valueOf(v));
                afterEdit();
            }, this::remember));
            panel.addView(Ui.slider(this, "Größe der Taste (in ihrem Platz)", 30, 100, intOf(d.sizes.get(id), 100), " %", v -> {
                if (v == 100) d.sizes.remove(id);
                else d.sizes.put(id, String.valueOf(v));
                afterEdit();
            }, this::remember));
            final String hk = rowKeyOf(id);
            if (hk != null)
                panel.addView(Ui.slider(this, "Höhe dieser Reihe", 40, 250, intOf(d.heights.get(hk), 100), " %", v -> {
                    if (v == 100) d.heights.remove(hk);
                    else d.heights.put(hk, String.valueOf(v));
                    afterEdit();
                }, this::remember));
            // Reihe, in der die Taste liegt
            KeyboardLayout kl = editPreview.getKeyboardLayout();
            int ri = -1;
            for (int i = 0; i < kl.rows.size(); i++) for (KeyboardLayout.Key k : kl.rows.get(i)) if (k == partKey || id.equals(k.id())) ri = i;
            final int rowIdx = ri;
            if (rowIdx >= 0 && previewMode != KeyboardLayout.EMOJIS) {
                final String rowKey = previewMode + ":" + rowIdx;
                final String original = kl.rowText(rowIdx);
                String current = d.rows.containsKey(rowKey) ? d.rows.get(rowKey) : original;
                if (!current.isEmpty()) {
                    panel.addView(Ui.text(this, "Ganze Reihe " + (rowIdx + 1) + " (Zeichen mit Leerzeichen trennen)", 13, Ui.SECOND, false));
                    panel.addView(liveInput("", current, v -> {
                        if (v.trim().isEmpty() || (!d.rows.containsKey(rowKey) && v.trim().equals(original.trim()))) d.rows.remove(rowKey);
                        else d.rows.put(rowKey, v.trim());
                    }));
                }
            }
            TextView resetKey = Ui.text(this, "Diese Taste zurücksetzen", 15, Ui.RED, false);
            resetKey.setPadding(0, dp(10), 0, dp(10));
            resetKey.setOnClickListener(v -> {
                remember();
                d.labels.remove(id);
                d.outputs.remove(id);
                d.widths.remove(id);
                d.sizes.remove(id);
                afterEdit();
                refreshPanel();
            });
            panel.addView(resetKey);
            panel.addView(Ui.separator(this));
        } else {
            panel.addView(Ui.text(this, "Tippe oben in der Vorschau auf eine Taste: Dann kannst du ändern, was draufsteht, was sie tippt, wie breit sie ist – und die ganze Reihe umschreiben. Oben wählst du, welche Seite (Buchstaben, Zahlen, Emojis …) du bearbeitest.", 15, Ui.SECOND, false));
        }
        panel.addView(Ui.text(this, "Buchstaben-Anordnung", 15, Ui.TEXT, false));
        int li = Math.max(0, Arrays.asList(Sprachen.LAYOUT_IDS).indexOf(d.keyLayout == null ? "auto" : d.keyLayout));
        panel.addView(Ui.choices(this, Sprachen.LAYOUT_NAMES, li, i -> {
            remember();
            d.keyLayout = Sprachen.LAYOUT_IDS[i];
            afterEdit();
        }));
        panel.addView(Ui.text(this, "Beschriftung", 15, Ui.TEXT, false));
        panel.addView(Ui.choices(this, new String[]{"Wie Umschalttaste", "IMMER GROSS", "immer klein"}, d.labelCase, i -> {
            remember();
            d.labelCase = i;
            afterEdit();
        }));
        panel.addView(Ui.text(this, "Sondertasten (⇧ ⌫ ↵ 🌐)", 15, Ui.TEXT, false));
        panel.addView(Ui.choices(this, new String[]{"Gezeichnete Symbole", "Als Text"}, d.iconStyle, i -> {
            remember();
            d.iconStyle = i;
            afterEdit();
        }));
        panel.addView(Ui.switchRow(this, "Emoji-Taste", "☺ neben der Leertaste", d.emojiKey, (b, on) -> {
            remember();
            d.emojiKey = on;
            afterEdit();
        }));
        panel.addView(Ui.switchRow(this, "Werkzeugleiste", "Einfügen, Emojis, Mikrofon und Einhand oben, solange keine Vorschläge da sind", d.toolbar, (b, on) -> {
            remember();
            d.toolbar = on;
            afterEdit();
        }));
        panel.addView(Ui.switchRow(this, "Kleine Zeichen in den Ecken", "Zeigt, was lange drücken bringt (z.B. Zahlen auf q w e …)", d.altHints, (b, on) -> {
            remember();
            d.altHints = on;
            afterEdit();
        }));
        panel.addView(Ui.switchRow(this, "Leiste über die ganze Breite", "5 Symbole wie bei der Schreibmaschine: ⚙ Notizen GIF Mikrofon Sticker", d.toolbarItems != null && !d.toolbarItems.isEmpty(), (b, on) -> {
            remember();
            d.toolbarItems = on ? "gear,notes,gif,mic,sticker" : "";
            afterEdit();
        }));
        panel.addView(Ui.switchRow(this, "Nur eine Sprache auf der Leertaste", "Statt „Deutsch · English“", d.spaceOneLanguage, (b, on) -> {
            remember();
            d.spaceOneLanguage = on;
            afterEdit();
        }));
        panel.addView(Ui.text(this, "Eigene Reihe ganz oben (z.B. Lieblings-Emojis oder Zeichen, mit Leerzeichen getrennt)", 13, Ui.SECOND, false));
        panel.addView(liveInput("z.B. 😂 ❤️ 👍 # @", d.extraRow == null ? "" : d.extraRow, v -> d.extraRow = v));
        TextView showAll = Ui.text(this, "Ausgeblendete Tasten wieder zeigen", 15, Ui.BLUE, false);
        showAll.setPadding(0, dp(12), 0, dp(4));
        showAll.setOnClickListener(v -> {
            remember();
            d.widths.values().removeIf("0"::equals);
            afterEdit();
        });
        panel.addView(showAll);
        TextView resetAll = Ui.text(this, "Alle Zeichen zurücksetzen", 15, Ui.RED, false);
        resetAll.setPadding(0, dp(10), 0, dp(4));
        resetAll.setOnClickListener(v -> {
            remember();
            d.labels.clear();
            d.outputs.clear();
            d.rows.clear();
            d.widths.clear();
            d.heights.clear();
            d.sizes.clear();
            d.extraRow = "";
            afterEdit();
            refreshPanel();
        });
        panel.addView(resetAll);
    }

    private static int transparency(int color) {
        return Math.round(100 - Color.alpha(color) * 100f / 255f);
    }

    private static int withTransparency(int color, int t) {
        int a = Math.round((100 - t) * 255f / 100f);
        return (color & 0x00FFFFFF) | (a << 24);
    }

    /** Farbwahl: schnelle Farben plus Farbton, Sättigung und Helligkeit. Die Durchsichtigkeit bleibt erhalten. */
    private void colorEditor(String title, int color, Ui.IntSink sink) {
        final int alpha = color & 0xFF000000;
        final float[] hsv = new float[3];
        Color.colorToHSV(color | 0xFF000000, hsv);
        LinearLayout head = Ui.horizontal(this);
        head.setPadding(0, dp(8), 0, dp(2));
        head.addView(Ui.text(this, title, 15, Ui.TEXT, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        View sw = new View(this);
        GradientDrawable g = Ui.round(color | 0xFF000000, dp(11));
        g.setStroke(dp(1), 0x22000000);
        sw.setBackground(g);
        head.addView(sw, Ui.lp(dp(22), dp(22)));
        panel.addView(head);

        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = Ui.horizontal(this);
        row.setPadding(0, dp(6), 0, dp(6));
        for (int col : PALETTE) {
            View dot = new View(this);
            GradientDrawable d = Ui.round(col, dp(15));
            d.setStroke(dp(1), 0x22000000);
            dot.setBackground(d);
            LinearLayout.LayoutParams p = Ui.lp(dp(30), dp(30));
            p.setMargins(0, 0, dp(8), 0);
            dot.setOnClickListener(v -> {
                remember();
                sink.set((col & 0x00FFFFFF) | alpha);
                refreshPanel();
            });
            row.addView(dot, p);
        }
        hs.addView(row);
        panel.addView(hs);
        Runnable start = this::remember;
        panel.addView(Ui.slider(this, "Farbton", 0, 359, Math.round(hsv[0]), "°", v -> {
            hsv[0] = v;
            sink.set((Color.HSVToColor(hsv) & 0x00FFFFFF) | alpha);
            g.setColor(Color.HSVToColor(hsv));
        }, start));
        panel.addView(Ui.slider(this, "Sättigung", 0, 100, Math.round(hsv[1] * 100), " %", v -> {
            hsv[1] = v / 100f;
            sink.set((Color.HSVToColor(hsv) & 0x00FFFFFF) | alpha);
            g.setColor(Color.HSVToColor(hsv));
        }, start));
        panel.addView(Ui.slider(this, "Helligkeit", 0, 100, Math.round(hsv[2] * 100), " %", v -> {
            hsv[2] = v / 100f;
            sink.set((Color.HSVToColor(hsv) & 0x00FFFFFF) | alpha);
            g.setColor(Color.HSVToColor(hsv));
        }, start));
        panel.addView(Ui.separator(this));
    }

    // ------------------------------------------------------------------ KI & Vorschläge

    private void aiPage() {
        LinearLayout c = scrollPage("KI & Vorschläge", true);
        Predictor p = Brain.get(this);
        c.addView(Ui.caption(this, "Was ich schreiben will"));
        LinearLayout a = Ui.card(this);
        a.addView(flagRow("Wortvorschläge", "Passende Wörter über den Tasten", Store.SUGGEST));
        a.addView(Ui.separator(this));
        a.addView(flagRow("Automatisch korrigieren", "Tippfehler beim Leerzeichen verbessern. ⌫ macht es rückgängig.", Store.AUTOCORRECT));
        a.addView(Ui.separator(this));
        a.addView(flagRow("Satz weiterschreiben", "Schlägt die nächsten Wörter vor, die du oft schreibst", Store.PHRASE));
        a.addView(Ui.separator(this));
        a.addView(flagRow("Wischen zum Schreiben", "Über die Buchstaben wischen statt tippen", Store.SWIPE));
        a.addView(Ui.separator(this));
        a.addView(flagRow("Mitlernen", "Merkt sich deine Wörter und Namen", Store.LEARN));
        a.addView(Ui.separator(this));
        a.addView(flagRow("Großschreibung am Satzanfang", null, Store.AUTOCAPS));
        a.addView(Ui.separator(this));
        a.addView(flagRow("Zwei Leerzeichen = Punkt", null, Store.DOUBLE_SPACE));
        c.addView(a);

        c.addView(Ui.caption(this, "Was ich eintragen muss"));
        LinearLayout b = Ui.card(this);
        b.addView(flagRow("Felder erkennen", "Erkennt E-Mail, Telefon, Name, Adresse, PLZ und Passwort-Felder", Store.FIELDS));
        b.addView(Ui.separator(this));
        b.addView(flagRow("Zwischenablage vorschlagen", "Kopierter Text oder Code erscheint 2 Minuten lang oben", Store.CLIPBOARD));
        b.addView(Ui.separator(this));
        b.addView(Ui.row(this, null, "Meine Daten bearbeiten", null, v -> open(this::dataPage)));
        c.addView(b);

        c.addView(Ui.caption(this, "Gelerntes"));
        LinearLayout l = Ui.card(this);
        String status = Brain.ready() ? p.learnedCount() + " eigene Wörter gelernt · Sprache gerade: " + p.languageName()
                : "Wörterbuch wird geladen …";
        l.addView(Ui.text(this, status, 15, Ui.SECOND, false));
        TextView clear = Ui.text(this, "Gelerntes löschen", 17, Ui.RED, false);
        clear.setPadding(0, dp(12), 0, dp(6));
        clear.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Alles Gelernte löschen?")
                .setMessage("Die Tastatur vergisst deine eigenen Wörter. Das Wörterbuch bleibt.")
                .setPositiveButton("Löschen", (d, w) -> {
                    p.clearLearned();
                    p.saveLearned(Brain.file(this));
                    show(this::aiPage);
                }).setNegativeButton("Abbrechen", null).show());
        l.addView(clear);
        c.addView(l);

        TextView privacy = Ui.text(this, "Die KI läuft nur auf deinem Handy. Die App hat keine Internet-Berechtigung, "
                + "nichts von dem, was du tippst, verlässt das Handy. In Passwort-Feldern gibt es keine Vorschläge und kein Lernen.", 13, Ui.SECOND, false);
        privacy.setPadding(dp(32), dp(8), dp(32), 0);
        c.addView(privacy);
    }

    private String languagesSummary() {
        String[] l = Store.languages(this);
        if (l.length > 2) return l.length + " Sprachen";
        StringBuilder sb = new StringBuilder();
        for (String c : l) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(Sprachen.NAMES_DE[Sprachen.index(c)]);
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ Sprachen

    private void languagePage() {
        LinearLayout c = scrollPage("Sprachen", true);
        TextView intro = Ui.text(this, "Schalte alle Sprachen ein, in denen du schreibst. Die KI erkennt beim Tippen, welche gerade dran ist. "
                + "Mit der 🌐-Taste wechselst du die Sprache und die passende Tastenbelegung. Lange auf 🌐 drücken: andere Tastatur-Apps.", 14, Ui.SECOND, false);
        intro.setPadding(dp(32), dp(4), dp(32), dp(4));
        c.addView(intro);
        final List<String> active = new ArrayList<>(Arrays.asList(Store.languages(this)));

        c.addView(Ui.caption(this, "Meine Sprachen"));
        LinearLayout mine = Ui.card(this);
        for (int n = 0; n < active.size(); n++) {
            final String code = active.get(n);
            int i = Sprachen.index(code);
            boolean now = code.equals(Store.activeLanguage(this));
            LinearLayout row = Ui.row(this, now ? "✓" : String.valueOf(n + 1), Sprachen.NAMES_DE[i],
                    Sprachen.layoutName(Sprachen.LAYOUTS[i]), v -> {
                        Store.setActiveLanguage(this, code);
                        Brain.get(this).prefer(code);
                        Brain.save(this);
                        show(this::languagePage);
                    });
            mine.addView(row);
            if (n < active.size() - 1) mine.addView(Ui.separator(this));
        }
        c.addView(mine);
        TextView tip = Ui.text(this, "Tippe auf eine Sprache, um sie jetzt zu benutzen. ✓ = gerade aktiv.", 13, Ui.SECOND, false);
        tip.setPadding(dp(32), dp(6), dp(32), 0);
        c.addView(tip);

        c.addView(Ui.caption(this, "Alle Sprachen"));
        LinearLayout all = Ui.card(this);
        for (int i = 0; i < Sprachen.CODES.length; i++) {
            final String code = Sprachen.CODES[i];
            all.addView(Ui.switchRow(this, Sprachen.NAMES_DE[i], Sprachen.NAMES[i] + " · " + Sprachen.layoutName(Sprachen.LAYOUTS[i]),
                    active.contains(code), (b, on) -> {
                        if (on && !active.contains(code)) active.add(code);
                        if (!on) {
                            if (active.size() <= 1) {
                                b.setChecked(true);
                                return;
                            }
                            active.remove(code);
                        }
                        Store.setLanguages(this, active);
                        Brain.reloadLanguages(this);
                        handler.post(() -> show(this::languagePage));
                    }));
            if (i < Sprachen.CODES.length - 1) all.addView(Ui.separator(this));
        }
        c.addView(all);
        TextView more = Ui.text(this, "Eine ganz eigene Belegung? Unter Anpassen → Zeichen kannst du die Anordnung wählen und jede Reihe selbst schreiben.", 13, Ui.SECOND, false);
        more.setPadding(dp(32), dp(8), dp(32), dp(16));
        c.addView(more);
    }

    private LinearLayout flagRow(String label, String sub, String key) {
        return Ui.switchRow(this, label, sub, Store.flag(this, key), (b, on) -> Store.prefs(this).edit().putBoolean(key, on).apply());
    }

    // ------------------------------------------------------------------ Meine Daten

    private void dataPage() {
        LinearLayout c = scrollPage("Meine Daten", true);
        TextView intro = Ui.text(this, "Wenn ein Feld danach fragt, schlägt die Tastatur diese Daten oben vor. Ein Tipp fügt sie ein. Sie bleiben nur auf diesem Handy.", 14, Ui.SECOND, false);
        intro.setPadding(dp(32), dp(4), dp(32), dp(4));
        c.addView(intro);
        LinearLayout card = Ui.card(this);
        int[] types = {
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME | InputType.TYPE_TEXT_FLAG_CAP_WORDS,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                InputType.TYPE_CLASS_PHONE,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_POSTAL_ADDRESS | InputType.TYPE_TEXT_FLAG_CAP_WORDS,
                InputType.TYPE_CLASS_NUMBER,
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS};
        for (int i = 0; i < Store.DATA_KEYS.length; i++) {
            final String key = Store.DATA_KEYS[i];
            card.addView(Ui.text(this, Store.DATA_LABELS[i], 13, Ui.SECOND, false));
            EditText e = Ui.input(this, Store.DATA_LABELS[i], Store.data(this, key), types[i]);
            e.setOnFocusChangeListener((v, has) -> {
                if (!has) Store.prefs(this).edit().putString(key, e.getText().toString()).apply();
            });
            e.addTextChangedListener(new android.text.TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b2, int c2) {}
                @Override public void onTextChanged(CharSequence s, int a, int b2, int c2) {}
                @Override public void afterTextChanged(android.text.Editable s) {
                    Store.prefs(SettingsActivity.this).edit().putString(key, s.toString()).apply();
                }
            });
            card.addView(e);
            if (i < Store.DATA_KEYS.length - 1) card.addView(Ui.separator(this));
        }
        c.addView(card);
    }

    // ------------------------------------------------------------------ Ton & Vibration

    private void feelPage() {
        LinearLayout c = scrollPage("Ton & Vibration", true);
        LinearLayout card = Ui.card(this);
        card.addView(Ui.slider(this, "Vibration", 0, 100, Store.level(this, Store.VIBRATION, 30), " %",
                v -> Store.prefs(this).edit().putInt(Store.VIBRATION, v).apply(), null));
        card.addView(Ui.slider(this, "Tastenton", 0, 100, Store.level(this, Store.SOUND, 0), " %",
                v -> Store.prefs(this).edit().putInt(Store.SOUND, v).apply(), null));
        c.addView(card);
        TextView t = Ui.text(this, "0 % schaltet es aus. Der Ton hängt auch von der Lautstärke des Handys ab.", 13, Ui.SECOND, false);
        t.setPadding(dp(32), dp(4), dp(32), 0);
        c.addView(t);
    }

    // ------------------------------------------------------------------ Über

    private void aboutPage() {
        LinearLayout c = scrollPage("Über die Tastatur", true);
        LinearLayout card = Ui.card(this);
        card.addView(Ui.text(this, "Glas-Tastatur 1.0", 19, Ui.TEXT, true));
        TextView t = Ui.text(this,
                "• Alles frei gestaltbar: jede Tastengruppe oder einzelne Taste, Hintergrund und Vorschlagsleiste.\n"
                        + "• KI auf dem Handy: Vorschläge, Korrektur, nächstes Wort, Wischen, Deutsch und Englisch.\n"
                        + "• Erkennt Felder und schlägt deine Daten oder kopierten Text vor.\n\n"
                        + "Bedienung:\n"
                        + "• Lange drücken auf a, o, u, s, e … zeigt ä, ö, ü, ß, é …\n"
                        + "• Auf der Leertaste nach links/rechts ziehen bewegt den Cursor.\n"
                        + "• 🌐 wechselt die Tastatur, lange drücken zeigt alle.\n"
                        + "• ⌄ oben rechts blendet die Tastatur aus.\n\n"
                        + "Wörterbücher: FrequencyWords von Hermit Dave (CC BY-SA 4.0) und german-nouns von gambolputty (CC BY-SA 4.0).",
                15, Ui.TEXT, false);
        t.setPadding(0, dp(8), 0, 0);
        card.addView(t);
        c.addView(card);
    }
}

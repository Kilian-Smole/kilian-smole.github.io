package com.designwechsel.tastatur;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.SparseArray;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** Zeichnet die Tastatur komplett selbst, damit sich jedes Teil frei gestalten lässt. */
public class KeyboardView extends View {

    public static class Chip {
        public static final int WORD = 0, DATA = 1, CLIP = 2, PHRASE = 3, LITERAL = 4;
        public final String label;
        public final String text;
        public final int kind;
        public boolean main;

        public Chip(String label, String text, int kind) {
            this.label = label;
            this.text = text;
            this.kind = kind;
        }
    }

    public static class Listener {
        public void onKey(KeyboardLayout.Key k) {}
        public void onAlt(KeyboardLayout.Key k, String text) {}
        public void onSwipe(String keys) {}
        public void onCursor(int dir) {}
        public void onChip(Chip c) {}
        public void onGear() {}
        public void onHide() {}
        public void onPress(KeyboardLayout.Key k) {}
        public void onPicker() {}
        public void onPartTapped(String part, KeyboardLayout.Key key) {}
        public void onHeightChanged(int pct) {}
        public void onEditStart() {}
        public void onOneHand(int mode) {}
        /** Werkzeug in der Leiste: "clipboard", "emoji", "mic", "onehand". */
        public void onTool(String tool) {}
        /** Bearbeiten: ausgewählte Taste wird mit dem Finger gezogen (Faktor zur Startgröße). */
        public void onResizeStart(KeyboardLayout.Key k) {}
        public void onResize(KeyboardLayout.Key k, float widthFactor, float heightFactor) {}
    }

    /** Fügt den Google-Knopf in eine eigene Leiste ein (vor dem Mikrofon). */
    static String[] withSearch(String[] items) {
        for (String t : items) if ("search".equals(t)) return items;
        java.util.List<String> l = new java.util.ArrayList<>(java.util.Arrays.asList(items));
        int i = l.indexOf("mic");
        l.add(i < 0 ? l.size() : i, "search");
        return l.toArray(new String[0]);
    }

    public static final String[] TOOLS = {"clipboard", "emoji", "search", "mic", "onehand"};
    private RectF[] toolRects = {new RectF(), new RectF(), new RectF(), new RectF()};
    private String[] tools = TOOLS;
    /** true: eigene Leiste über die ganze Breite (ohne extra Zahnrad und Pfeil). */
    private boolean fullBar = false;
    private String language = "de";

    private Design design = Design.preset("Glas hell");
    private KeyboardLayout layout;
    private Listener listener = new Listener();
    private int shift = 0; // 0 aus, 1 einmal, 2 fest
    private String spaceLabel = "";
    private final List<Chip> chips = new ArrayList<>();

    // Bearbeiten-Modus (Einstellungen)
    private boolean editMode = false;
    private String selectedPart = null;
    private boolean showBar = true;

    private final float density;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trail = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final RectF barRect = new RectF();
    private final RectF gearRect = new RectF();
    private final RectF hideRect = new RectF();
    /** Google-Knopf neben den Wortvorschlägen. */
    private final RectF searchRect = new RectF();
    private final RectF sideRect = new RectF();
    private final RectF[] chipRects = {new RectF(), new RectF(), new RectF()};
    private final Handler handler = new Handler(Looper.getMainLooper());

    // Berührungen
    private static class Touch {
        KeyboardLayout.Key key;
        float sx, sy, lx, ly;
        boolean swiping, cursor, longPressed, done;
        final StringBuilder swipeKeys = new StringBuilder();
        final Path path = new Path();
        Runnable longPress;
        int altIndex = 0;
        float cursorAnchor;
    }

    private final SparseArray<Touch> touches = new SparseArray<>();
    private KeyboardLayout.Key pressedKey;
    private Touch altTouch;
    private boolean swipeEnabled = true;
    private float heightDragStartY = -1;
    private int heightDragStartPct;

    public KeyboardView(Context c) {
        super(c);
        density = c.getResources().getDisplayMetrics().density;
        stroke.setStyle(Paint.Style.STROKE);
        text.setTextAlign(Paint.Align.CENTER);
        trail.setStyle(Paint.Style.STROKE);
        trail.setStrokeCap(Paint.Cap.ROUND);
        trail.setStrokeJoin(Paint.Join.ROUND);
        if (Build.VERSION.SDK_INT < 28) setLayerType(LAYER_TYPE_SOFTWARE, null);
        if (assets == null) assets = c.getApplicationContext().getAssets();
        layout = KeyboardLayout.build(KeyboardLayout.LETTERS, KeyboardLayout.FIELD_TEXT, design, "↵");
    }

    private float dp(float v) {
        return v * density;
    }

    // ------------------------------------------------------------------ Setter

    public void setDesign(Design d) {
        design = d;
        requestLayout();
        invalidate();
    }

    public Design getDesign() {
        return design;
    }

    public void setLayout(KeyboardLayout l) {
        layout = l;
        requestLayout();
        invalidate();
    }

    public KeyboardLayout getKeyboardLayout() {
        return layout;
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setShift(int s) {
        shift = s;
        invalidate();
    }

    public void setLanguage(String code) {
        language = code;
        invalidate();
    }

    public void setSpaceLabel(String s) {
        spaceLabel = s;
        invalidate();
    }

    public void setChips(List<Chip> c) {
        chips.clear();
        chips.addAll(c);
        invalidate();
    }

    public List<Chip> getChips() {
        return chips;
    }

    public void setSwipeEnabled(boolean b) {
        swipeEnabled = b;
    }

    public void setShowBar(boolean b) {
        showBar = b;
        requestLayout();
    }

    private boolean interactive = true;

    /** Reine Vorschau: Berührungen gehen an die Umgebung weiter. */
    public void setInteractive(boolean b) {
        interactive = b;
    }

    public void setEditMode(boolean b) {
        editMode = b;
        invalidate();
    }

    public void setSelectedPart(String p) {
        selectedPart = p;
        invalidate();
    }

    // ------------------------------------------------------------------ Größe

    private float barHeight() {
        return showBar ? dp(design.barHeight) : 0;
    }

    private float rowHeight() {
        boolean numeric = layout.mode == KeyboardLayout.NUMBER || layout.mode == KeyboardLayout.PHONE;
        return dp((numeric ? 58 : 54) * design.heightPct / 100f);
    }

    private float editHandle() {
        return editMode ? dp(22) : 0;
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        float h = editHandle() + barHeight() + layout.totalRows() * rowHeight() + dp(design.padding) * 2 + getPaddingBottom();
        setMeasuredDimension(w, (int) Math.ceil(h));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int ri, int b) {
        super.onLayout(changed, l, t, ri, b);
        relayout();
    }

    private void relayout() {
        float w = getWidth();
        float pad = dp(design.padding);
        float kw = w - pad * 2;
        float left = pad;
        sideRect.setEmpty();
        if (design.oneHand != 0) {
            float ow = w * design.oneHandWidth / 100f;
            if (design.oneHand == 1) {
                left = pad;
                sideRect.set(ow, editHandle() + barHeight(), w, getHeight());
            } else {
                left = w - ow + pad;
                sideRect.set(0, editHandle() + barHeight(), w - ow, getHeight());
            }
            kw = ow - pad * 2;
        }
        float top = editHandle() + barHeight() + pad;
        layout.layout(left, top, kw, rowHeight(), dp(design.gap));
        barRect.set(0, editHandle(), w, editHandle() + barHeight());
        float icon = barHeight();
        gearRect.set(0, barRect.top, icon, barRect.bottom);
        hideRect.set(w - icon, barRect.top, w, barRect.bottom);
        searchRect.set(w - icon * 2, barRect.top, w - icon, barRect.bottom);
        float cw = (w - icon * 3) / 3f;
        for (int i = 0; i < 3; i++) chipRects[i].set(icon + i * cw, barRect.top, icon + (i + 1) * cw, barRect.bottom);
        String items = design.toolbarItems == null ? "" : design.toolbarItems.trim();
        fullBar = !items.isEmpty();
        tools = fullBar ? withSearch(items.split("\\s*,\\s*")) : TOOLS;
        if (toolRects.length != tools.length) {
            toolRects = new RectF[tools.length];
            for (int i = 0; i < tools.length; i++) toolRects[i] = new RectF();
        }
        float start = fullBar ? 0 : icon, span = fullBar ? w : w - icon * 2;
        float tw = span / tools.length;
        for (int i = 0; i < tools.length; i++) toolRects[i].set(start + i * tw, barRect.top, start + (i + 1) * tw, barRect.bottom);
    }

    // ------------------------------------------------------------------ Zeichnen

    @Override
    protected void onDraw(Canvas c) {
        if (layout.rows.isEmpty()) return;
        if (layout.rows.get(0).get(0).w <= 0) relayout();
        // Hintergrund
        Style bg = design.styleFor(Design.BG, null);
        r.set(0, editHandle(), getWidth(), getHeight());
        drawShape(c, r, bg, false, true);
        if (editMode) {
            fill.setShader(null);
            fill.clearShadowLayer();
            fill.setColor(0x990A84FF);
            float hw = dp(44);
            r.set(getWidth() / 2f - hw / 2, dp(8), getWidth() / 2f + hw / 2, dp(13));
            c.drawRoundRect(r, dp(3), dp(3), fill);
        }
        if (showBar) drawBar(c);
        if (!sideRect.isEmpty()) drawSide(c);
        for (List<KeyboardLayout.Key> row : layout.rows) {
            for (KeyboardLayout.Key k : row) drawKey(c, k, k == pressedKey);
        }
        if (editMode && selectedPart != null) drawSelection(c);
        // Spur beim Wischen
        for (int i = 0; i < touches.size(); i++) {
            Touch t = touches.valueAt(i);
            if (t.swiping) {
                Style en = design.styleFor(Design.ENTER, null);
                trail.setColor((en.color1 & 0x00FFFFFF) | 0xCC000000);
                trail.setStrokeWidth(dp(6));
                c.drawPath(t.path, trail);
            }
        }
        if (pressedKey != null && design.popup && !editMode && pressedKey.type == KeyboardLayout.CHAR && altTouch == null)
            drawPopup(c, pressedKey);
        if (altTouch != null && altTouch.key != null) drawAlts(c, altTouch);
    }

    private void drawSide(Canvas c) {
        Style s = design.styleFor(Design.SPECIAL, null);
        text.setShader(null);
        text.clearShadowLayer();
        text.setColor(s.textColor);
        text.setTextSize(dp(26));
        text.setTypeface(Typeface.DEFAULT);
        text.setTextScaleX(1f);
        text.setTextSkewX(0);
        float cx = sideRect.centerX();
        c.drawText(design.oneHand == 1 ? "▶" : "◀", cx, sideRect.top + sideRect.height() * 0.38f, text);
        text.setTextSize(dp(22));
        c.drawText("⛶", cx, sideRect.top + sideRect.height() * 0.72f, text);
    }

    private void drawBar(Canvas c) {
        Style bs = design.styleFor(Design.BAR, null);
        if (Color.alpha(bs.color1) > 0 || bs.gradient) {
            r.set(barRect);
            r.inset(dp(design.padding), dp(3));
            drawShape(c, r, bs, false, false);
        }
        setupText(bs, 1f);
        text.setColor(bs.textColor);
        float base = barRect.centerY() - (text.descent() + text.ascent()) / 2f;
        // Zahnrad und Ausblenden
        float iconSize = Math.min(dp(22), barRect.height() * 0.55f);
        if (toolbarVisible() && fullBar) {
            float big = Math.min(dp(28), barRect.height() * 0.66f);
            for (int i = 0; i < tools.length; i++)
                Icons.draw(c, tools[i], toolRects[i].centerX(), barRect.centerY(), big, bs.textColor, design.filledIcons);
            return;
        }
        Icons.draw(c, "gear", gearRect.centerX(), barRect.centerY(), iconSize, bs.textColor, false);
        Icons.draw(c, "hide", hideRect.centerX(), barRect.centerY(), iconSize, bs.textColor, false);
        if (toolbarVisible()) {
            for (int i = 0; i < tools.length; i++)
                Icons.draw(c, tools[i], toolRects[i].centerX(), barRect.centerY(), iconSize, bs.textColor, false);
            return;
        }
        Icons.draw(c, "search", searchRect.centerX(), barRect.centerY(), iconSize, bs.textColor, false);
        setupText(bs, 1f);
        for (int i = 0; i < 3; i++) {
            Chip chip = chipAt(i);
            if (chip == null) continue;
            RectF cr = chipRects[i];
            if (chip.kind != Chip.WORD && chip.kind != Chip.LITERAL) {
                fill.setShader(null);
                fill.clearShadowLayer();
                fill.setColor((bs.textColor & 0x00FFFFFF) | 0x1F000000);
                r.set(cr.left + dp(3), barRect.top + dp(6), cr.right - dp(3), barRect.bottom - dp(6));
                c.drawRoundRect(r, r.height() / 2, r.height() / 2, fill);
            }
            setupText(bs, 1f);
            text.setColor(bs.textColor);
            if (chip.main) text.setFakeBoldText(true);
            String label = fit(chip.label, cr.width() - dp(10));
            c.drawText(label, cr.centerX(), base, text);
            text.setFakeBoldText(false);
            if (i < 2 && chipAt(i + 1) != null && chip.kind == Chip.WORD) {
                stroke.setShader(null);
                stroke.setColor((bs.textColor & 0x00FFFFFF) | 0x33000000);
                stroke.setStrokeWidth(dp(1));
                c.drawLine(cr.right, barRect.top + dp(12), cr.right, barRect.bottom - dp(12), stroke);
            }
        }
    }

    /** Werkzeuge zeigen, solange keine Vorschläge da sind. */
    private boolean toolbarVisible() {
        return design.toolbar && chips.isEmpty();
    }

    /** Slot i: 0 links, 1 Mitte, 2 rechts. */
    private Chip chipAt(int i) {
        if (chips.size() == 1) return i == 1 ? chips.get(0) : null;
        if (chips.size() == 2) return i == 0 ? chips.get(0) : (i == 1 ? chips.get(1) : null);
        return i < chips.size() ? chips.get(i) : null;
    }

    private String fit(String s, float w) {
        if (text.measureText(s) <= w) return s;
        String t = s;
        while (t.length() > 1 && text.measureText(t + "…") > w) t = t.substring(0, t.length() - 1);
        return t + "…";
    }

    private void setupText(Style s, float scale) {
        text.setShader(null);
        text.clearShadowLayer();
        text.setTextSize(dp(s.textSize) * scale);
        text.setTypeface(typeface(s));
        text.setTextSkewX(-s.italic / 100f);
        text.setTextScaleX(s.textScaleX / 100f);
        text.setFakeBoldText(false);
        text.setColor(s.textColor);
    }

    private static android.content.res.AssetManager assets;
    private static final java.util.Map<String, Typeface> FONT_CACHE = new java.util.HashMap<>();

    /** Mitgelieferte Schriften (assets/fonts). */
    public static final String[] ASSET_FONTS = {"schreibmaschine", "pixel", "handschrift", "plakat", "zukunft", "weich"};

    private static Typeface assetFont(String name) {
        synchronized (FONT_CACHE) {
            if (FONT_CACHE.containsKey(name)) return FONT_CACHE.get(name);
            Typeface t = null;
            try {
                if (assets != null) t = Typeface.createFromAsset(assets, "fonts/" + name + ".ttf");
            } catch (RuntimeException ignored) {
            }
            FONT_CACHE.put(name, t);
            return t;
        }
    }

    static Typeface typeface(Style s) {
        for (String f : ASSET_FONTS) {
            if (f.equals(s.font)) {
                Typeface t = assetFont(f);
                if (t == null) break;
                if (Build.VERSION.SDK_INT >= 28 && (f.equals("zukunft") || f.equals("weich")))
                    return Typeface.create(t, Math.max(100, Math.min(900, s.textWeight)), false);
                return s.textWeight >= 700 && !f.equals("pixel") ? Typeface.create(t, Typeface.BOLD) : t;
            }
        }
        String fam;
        switch (s.font) {
            case "serif": fam = "serif"; break;
            case "mono": fam = "monospace"; break;
            case "condensed": fam = "sans-serif-condensed"; break;
            case "rund": fam = "casual"; break;
            default: fam = "sans-serif"; break;
        }
        Typeface base = Typeface.create(fam, Typeface.NORMAL);
        if (Build.VERSION.SDK_INT >= 28) return Typeface.create(base, Math.max(100, Math.min(900, s.textWeight)), false);
        return Typeface.create(base, s.textWeight >= 600 ? Typeface.BOLD : Typeface.NORMAL);
    }

    private String labelFor(KeyboardLayout.Key k) {
        if (k.customLabel) return caseOf(k, k.label);
        switch (k.type) {
            case KeyboardLayout.SHIFT: return shift == 2 ? "⇪" : "⇧";
            case KeyboardLayout.SPACE: return caseOf(k, spaceLabel);
            case KeyboardLayout.CHAR: return caseOf(k, k.label);
            default: return k.label;
        }
    }

    /** Groß/klein je nach Einstellung: 0 folgt der Umschalttaste, 1 immer groß, 2 immer klein. */
    private String caseOf(KeyboardLayout.Key k, String label) {
        if (label == null) return "";
        if (k.type == KeyboardLayout.SPACE) return label;
        if (design.labelCase == 1 && k.isLetter()) return Sprachen.upper(label, language);
        if (design.labelCase == 2) return label.toLowerCase();
        if (shift > 0 && layout.mode == KeyboardLayout.LETTERS && k.isLetter()) return Sprachen.upper(label, language);
        return label;
    }

    /** Gezeichnetes Symbol für Sondertasten (oder null für Text). */
    private String iconFor(KeyboardLayout.Key k) {
        if (k.customLabel || design.iconStyle == 1) return null;
        switch (k.type) {
            case KeyboardLayout.SHIFT: return shift == 2 ? "capslock" : "shift";
            case KeyboardLayout.DELETE: return "delete";
            case KeyboardLayout.EMOJI: return design.filledIcons ? "grin" : "emoji";
            case KeyboardLayout.GLOBE: return "globe";
            case KeyboardLayout.ENTER: return "↵".equals(k.label) ? "enter" : null;
            default: return null;
        }
    }

    private void drawKey(Canvas c, KeyboardLayout.Key k, boolean pressed) {
        if (k.type < 0) return;
        Style s = design.styleFor(k.group, k.id());
        r.set(k.x, k.y, k.x + k.w, k.y + k.h);
        if (k.size < 1f) r.inset(k.w * (1 - k.size) / 2f, k.h * (1 - k.size) / 2f);
        drawShape(c, r, s, pressed, false);
        String icon = iconFor(k);
        if (k.type == KeyboardLayout.SHIFT && shift > 0 && icon == null) {
            fill.setShader(null);
            fill.clearShadowLayer();
            fill.setColor((s.textColor & 0x00FFFFFF) | (shift == 2 ? 0x55000000 : 0x26000000));
            float cr = Math.min(dp(s.corner), Math.min(r.width(), r.height()) / 2);
            c.drawRoundRect(r, cr, cr, fill);
        }
        if (icon != null) {
            float size = Math.min(k.h * 0.42f, dp(s.textSize) * 1.05f) * k.size;
            if ("grin".equals(icon)) size = Math.min(k.w, k.h) * 0.62f * k.size;
            Icons.draw(c, icon, r.centerX(), r.centerY(), size, s.textColor, k.type == KeyboardLayout.SHIFT && (shift > 0 || design.filledIcons));
            return;
        }
        String label = labelFor(k);
        if (label.isEmpty()) return;
        float scale = 1f;
        if (k.type == KeyboardLayout.SPACE) scale = 1f;
        else if (label.length() > 2 && k.type != KeyboardLayout.CHAR) scale = 0.62f;
        else if (label.length() > 2) scale = 0.7f;
        setupText(s, scale * k.size);
        while (text.measureText(label) > r.width() * 0.9f && text.getTextSize() > dp(8)) text.setTextSize(text.getTextSize() * 0.9f);
        if (s.glow > 0) text.setShadowLayer(dp(6) * s.glow / 100f, 0, 0, s.borderColor | 0xFF000000);
        float y = r.centerY() - (text.descent() + text.ascent()) / 2f;
        c.drawText(label, r.centerX(), y, text);
        if (design.altHints && k.alts != null && k.alts.length > 0 && k.type == KeyboardLayout.CHAR && k.label.length() == 1 && layout.mode == KeyboardLayout.LETTERS) {
            text.clearShadowLayer();
            text.setTextSize(dp(9));
            text.setColor((s.textColor & 0x00FFFFFF) | 0x66000000);
            c.drawText(k.alts[0], r.right - dp(7), r.top + dp(11), text);
        }
    }

    /** Zeichnet eine Fläche mit Farbe, Verlauf, Glas, Rand, Schatten und Leuchten. */
    private void drawShape(Canvas c, RectF rect, Style s, boolean pressed, boolean isBackground) {
        float corner = Math.min(dp(s.corner), Math.min(rect.width(), rect.height()) / 2f);
        fill.setShader(null);
        fill.clearShadowLayer();
        int c1 = s.color1, c2 = s.color2;
        if (pressed) {
            c1 = darken(c1);
            c2 = darken(c2);
        }
        if (!isBackground) {
            if (s.glow > 0) {
                fill.setShadowLayer(dp(14) * s.glow / 100f, 0, 0, (s.border > 0 ? s.borderColor : c1) | 0xFF000000);
            } else if (s.shadow > 0) {
                int a = Math.min(255, (int) (s.shadow * 1.6f));
                fill.setShadowLayer(dp(1 + 6 * s.shadow / 100f), 0, dp(2 * s.shadow / 100f), Color.argb(a, 0, 0, 0));
            }
        }
        if (s.gradient) {
            double ang = Math.toRadians(s.gradAngle);
            float dx = (float) Math.sin(ang), dy = (float) Math.cos(ang);
            float cx = rect.centerX(), cy = rect.centerY();
            float hw = rect.width() / 2f * Math.abs(dx) + rect.height() / 2f * Math.abs(dy);
            fill.setShader(new LinearGradient(cx - dx * hw, cy - dy * hw, cx + dx * hw, cy + dy * hw, c1, c2, Shader.TileMode.CLAMP));
            fill.setColor(Color.BLACK);
        } else {
            fill.setColor(c1);
        }
        if (Color.alpha(c1) == 0 && (!s.gradient || Color.alpha(c2) == 0)) {
            // ganz durchsichtig: nur Schatten/Leuchten ohne Fläche ist nicht sichtbar -> nichts füllen
            fill.clearShadowLayer();
        }
        c.drawRoundRect(rect, corner, corner, fill);
        fill.setShader(null);
        fill.clearShadowLayer();
        // Glas: Schleier oben und Lichtkante
        if (s.glass > 0) {
            int a = Math.min(255, (int) (s.glass * 1.1f));
            fill.setShader(new LinearGradient(0, rect.top, 0, rect.top + rect.height() * 0.65f,
                    Color.argb(a, 255, 255, 255), Color.argb(0, 255, 255, 255), Shader.TileMode.CLAMP));
            c.drawRoundRect(rect, corner, corner, fill);
            fill.setShader(null);
            stroke.setShader(new LinearGradient(0, rect.top, 0, rect.bottom,
                    Color.argb(Math.min(255, (int) (s.glass * 2.2f)), 255, 255, 255), Color.argb(0, 255, 255, 255), Shader.TileMode.CLAMP));
            stroke.setStrokeWidth(dp(1.2f));
            r2.set(rect.left + dp(0.6f), rect.top + dp(0.6f), rect.right - dp(0.6f), rect.bottom - dp(0.6f));
            c.drawRoundRect(r2, corner, corner, stroke);
            stroke.setShader(null);
        }
        if (s.border > 0) {
            stroke.setShader(null);
            stroke.setColor(s.borderColor);
            if (s.borderGradient)
                stroke.setShader(new LinearGradient(rect.left, rect.top, rect.left + rect.width() * 0.3f, rect.bottom,
                        s.borderColor, s.borderColor2, Shader.TileMode.CLAMP));
            stroke.setStrokeWidth(dp(s.border / 10f));
            float in = dp(s.border / 20f);
            r2.set(rect.left + in, rect.top + in, rect.right - in, rect.bottom - in);
            c.drawRoundRect(r2, corner, corner, stroke);
            stroke.setShader(null);
        }
    }

    private final RectF r2 = new RectF();

    private static int darken(int col) {
        int a = Color.alpha(col);
        float f = 0.82f;
        int na = Math.min(255, a + 40);
        return Color.argb(na, (int) (Color.red(col) * f), (int) (Color.green(col) * f), (int) (Color.blue(col) * f));
    }

    private Style solid(Style s) {
        Style p = s.copy();
        p.color1 = s.color1 | 0xFF000000;
        if (Color.alpha(s.color1) < 200) p.color1 = blendOnBg(s.color1);
        p.color2 = s.color2 | 0xFF000000;
        p.shadow = 60;
        p.glow = s.glow;
        return p;
    }

    private int blendOnBg(int col) {
        Style bg = design.styleFor(Design.BG, null);
        int b = bg.color1 | 0xFF000000;
        float a = Color.alpha(col) / 255f;
        return Color.rgb((int) (Color.red(col) * a + Color.red(b) * (1 - a)),
                (int) (Color.green(col) * a + Color.green(b) * (1 - a)),
                (int) (Color.blue(col) * a + Color.blue(b) * (1 - a)));
    }

    private void drawPopup(Canvas c, KeyboardLayout.Key k) {
        Style s = solid(design.styleFor(k.group, k.id()));
        float w = Math.max(k.w * 1.25f, dp(44)), h = k.h * 1.35f;
        float cx = Math.max(w / 2, Math.min(getWidth() - w / 2, k.x + k.w / 2));
        r.set(cx - w / 2, k.y - h - dp(4), cx + w / 2, k.y - dp(4));
        if (r.top < 0) r.offset(0, -r.top);
        drawShape(c, r, s, false, false);
        setupText(s, 1.35f);
        String label = labelFor(k);
        c.drawText(label, r.centerX(), r.centerY() - (text.descent() + text.ascent()) / 2f, text);
    }

    private void drawAlts(Canvas c, Touch t) {
        KeyboardLayout.Key k = t.key;
        String[] alts = altsOf(k);
        Style s = solid(design.styleFor(k.group, k.id()));
        float cw = Math.max(k.w, dp(34)), h = k.h * 1.1f;
        float total = cw * alts.length;
        float left = Math.max(dp(2), Math.min(getWidth() - total - dp(2), k.x + k.w / 2 - cw / 2));
        r.set(left, k.y - h - dp(6), left + total, k.y - dp(6));
        if (r.top < 0) r.offset(0, -r.top);
        drawShape(c, r, s, false, false);
        altLeft = left;
        altCell = cw;
        for (int i = 0; i < alts.length; i++) {
            RectF cr = new RectF(left + i * cw, r.top, left + (i + 1) * cw, r.bottom);
            if (i == t.altIndex) {
                fill.setShader(null);
                fill.clearShadowLayer();
                fill.setColor(highlightColor());
                cr.inset(dp(3), dp(3));
                float rc = Math.min(dp(design.styleFor(k.group, k.id()).corner), cr.height() / 2);
                c.drawRoundRect(cr, rc, rc, fill);
            }
            setupText(s, 1f);
            if (i == t.altIndex) text.setColor(highlightTextColor());
            c.drawText(alts[i], cr.centerX(), cr.centerY() - (text.descent() + text.ascent()) / 2f, text);
        }
    }

    private float altLeft, altCell;

    /** Farbe der Auswahl beim langen Drücken: eigene Farbe oder automatisch wie die Enter-Taste. */
    private int highlightColor() {
        if (design.highlight != 0) return design.highlight | 0xFF000000;
        Style en = design.styleFor(Design.ENTER, null);
        int col = en.color1;
        if (Color.alpha(col) < 200) col = en.border > 0 && Color.alpha(en.borderColor) > 200 ? en.borderColor : blendOnBg(col);
        return col | 0xFF000000;
    }

    private int highlightTextColor() {
        int col = highlightColor();
        double lum = 0.299 * Color.red(col) + 0.587 * Color.green(col) + 0.114 * Color.blue(col);
        return lum > 160 ? 0xFF1C1C1E : 0xFFFFFFFF;
    }

    private String[] altsOf(KeyboardLayout.Key k) {
        String[] alts = k.alts;
        boolean upper = shift > 0 && k.isLetter();
        String[] out = new String[alts.length];
        for (int i = 0; i < alts.length; i++) out[i] = upper ? Sprachen.upper(alts[i], language) : alts[i];
        return out;
    }

    private void drawSelection(Canvas c) {
        stroke.setShader(null);
        stroke.setColor(0xFF0A84FF);
        stroke.setStrokeWidth(dp(2.5f));
        stroke.setPathEffect(new DashPathEffect(new float[]{dp(6), dp(4)}, 0));
        if (selectedPart.equals(Design.BG)) {
            r.set(dp(2), editHandle() + barHeight() + dp(2), getWidth() - dp(2), getHeight() - dp(2));
            c.drawRoundRect(r, dp(10), dp(10), stroke);
        } else if (selectedPart.equals(Design.BAR)) {
            r.set(barRect);
            r.inset(dp(2), dp(2));
            c.drawRoundRect(r, dp(10), dp(10), stroke);
        } else {
            for (List<KeyboardLayout.Key> row : layout.rows) {
                for (KeyboardLayout.Key k : row) {
                    boolean sel;
                    if (selectedPart.startsWith("key:")) sel = selectedPart.equals("key:" + k.id());
                    else sel = selectedPart.equals(k.group) && !design.parts.containsKey("key:" + k.id());
                    if (sel) {
                        r.set(k.x - dp(1), k.y - dp(1), k.x + k.w + dp(1), k.y + k.h + dp(1));
                        c.drawRoundRect(r, dp(8), dp(8), stroke);
                    }
                }
            }
        }
        stroke.setPathEffect(null);
    }

    // ------------------------------------------------------------------ Berührungen

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (!interactive) return false;
        if (editMode) return editTouch(e);
        int action = e.getActionMasked();
        int idx = e.getActionIndex();
        int id = e.getPointerId(idx);
        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                // schnelles Tippen mit zwei Daumen: vorige Taste sofort auslösen
                for (int i = 0; i < touches.size(); i++) {
                    Touch o = touches.valueAt(i);
                    if (!o.done && !o.swiping && !o.cursor && !o.longPressed && o.key != null && o.key.type == KeyboardLayout.CHAR) {
                        fire(o);
                    }
                }
                float x = e.getX(idx), y = e.getY(idx);
                if (showBar && barRect.contains(x, y)) {
                    barTap(x);
                    return true;
                }
                if (!sideRect.isEmpty() && sideRect.contains(x, y)) {
                    if (y < sideRect.centerY()) listener.onOneHand(design.oneHand == 1 ? 2 : 1);
                    else listener.onOneHand(0);
                    return true;
                }
                Touch t = new Touch();
                t.sx = t.lx = x;
                t.sy = t.ly = y;
                t.key = layout.find(x, y);
                if (t.key == null) return true;
                touches.put(id, t);
                pressedKey = t.key;
                listener.onPress(t.key);
                if (t.key.isLetter()) t.swipeKeys.append(Character.toLowerCase(t.key.text.charAt(0)));
                t.path.moveTo(x, y);
                scheduleLongPress(t);
                if (t.key.type == KeyboardLayout.DELETE) {
                    listener.onKey(t.key);
                    t.done = true;
                }
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_MOVE: {
                for (int p = 0; p < e.getPointerCount(); p++) {
                    Touch t = touches.get(e.getPointerId(p));
                    if (t == null || t.key == null) continue;
                    move(t, e.getX(p), e.getY(p));
                }
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP: {
                Touch t = touches.get(id);
                touches.remove(id);
                if (t != null) up(t);
                if (action == MotionEvent.ACTION_UP) {
                    touches.clear();
                    pressedKey = null;
                }
                invalidate();
                return true;
            }
            case MotionEvent.ACTION_CANCEL: {
                for (int i = 0; i < touches.size(); i++) cancelLongPress(touches.valueAt(i));
                touches.clear();
                pressedKey = null;
                altTouch = null;
                invalidate();
                return true;
            }
        }
        return true;
    }

    private void barTap(float x) {
        if (toolbarVisible() && fullBar) {
            for (int i = 0; i < tools.length; i++) {
                if (x >= toolRects[i].left && x < toolRects[i].right) {
                    if (tools[i].equals("gear")) listener.onGear();
                    else if (tools[i].equals("hide")) listener.onHide();
                    else listener.onTool(tools[i]);
                    return;
                }
            }
            return;
        }
        if (x < gearRect.right) {
            listener.onGear();
            return;
        }
        if (x > hideRect.left) {
            listener.onHide();
            return;
        }
        if (toolbarVisible()) {
            for (int i = 0; i < tools.length; i++) {
                if (x >= toolRects[i].left && x < toolRects[i].right) {
                    listener.onTool(tools[i]);
                    return;
                }
            }
            return;
        }
        if (x >= searchRect.left) {
            listener.onTool("search");
            return;
        }
        for (int i = 0; i < 3; i++) {
            if (x >= chipRects[i].left && x < chipRects[i].right) {
                Chip c = chipAt(i);
                if (c != null) listener.onChip(c);
                return;
            }
        }
    }

    private void move(Touch t, float x, float y) {
        float dx = x - t.sx;
        if (altTouch == t) {
            String[] alts = altsOf(t.key);
            int i = (int) ((x - altLeft) / Math.max(1, altCell));
            t.altIndex = Math.max(0, Math.min(alts.length - 1, i));
            return;
        }
        if (t.key.type == KeyboardLayout.SPACE) {
            if (!t.cursor && Math.abs(dx) > dp(14)) {
                t.cursor = true;
                t.cursorAnchor = x;
                cancelLongPress(t);
            }
            if (t.cursor) {
                float step = dp(11);
                while (x - t.cursorAnchor > step) {
                    listener.onCursor(1);
                    t.cursorAnchor += step;
                }
                while (t.cursorAnchor - x > step) {
                    listener.onCursor(-1);
                    t.cursorAnchor -= step;
                }
            }
            return;
        }
        if (t.key.type == KeyboardLayout.DELETE) return;
        if (swipeEnabled && t.key.isLetter() && layout.mode == KeyboardLayout.LETTERS && !t.longPressed) {
            float dist = (float) Math.hypot(x - t.sx, y - t.sy);
            if (!t.swiping && dist > Math.max(t.key.w * 0.9f, dp(24))) {
                t.swiping = true;
                cancelLongPress(t);
                pressedKey = null;
            }
            if (t.swiping) {
                t.path.lineTo(x, y);
                KeyboardLayout.Key k = layout.find(x, y);
                if (k != null && k.isLetter() && k.contains(x, y)) {
                    // nur zählen, wenn der Finger nah an der Tastenmitte ist
                    float cx = k.x + k.w / 2, cy = k.y + k.h / 2;
                    if (Math.abs(x - cx) < k.w * 0.45f && Math.abs(y - cy) < k.h * 0.45f) {
                        char ch = Character.toLowerCase(k.text.charAt(0));
                        int n = t.swipeKeys.length();
                        if (n == 0 || t.swipeKeys.charAt(n - 1) != ch) t.swipeKeys.append(ch);
                    }
                }
                return;
            }
        }
        // Finger auf andere Taste gerutscht
        KeyboardLayout.Key k = layout.find(x, y);
        if (k != null && k != t.key && !t.longPressed && k.contains(x, y)) {
            cancelLongPress(t);
            t.key = k;
            pressedKey = k;
            scheduleLongPress(t);
        }
        t.lx = x;
        t.ly = y;
    }

    private void up(Touch t) {
        cancelLongPress(t);
        if (altTouch == t) {
            String[] alts = altsOf(t.key);
            listener.onAlt(t.key, alts[t.altIndex]);
            altTouch = null;
            return;
        }
        if (t.done || t.cursor || t.longPressed) return;
        if (t.swiping) {
            if (t.key != null) {
                KeyboardLayout.Key last = layout.find(t.lx, t.ly);
                if (last != null && last.isLetter()) {
                    char ch = Character.toLowerCase(last.text.charAt(0));
                    int n = t.swipeKeys.length();
                    if (n == 0 || t.swipeKeys.charAt(n - 1) != ch) t.swipeKeys.append(ch);
                }
            }
            listener.onSwipe(t.swipeKeys.toString());
            return;
        }
        fire(t);
    }

    private void fire(Touch t) {
        if (t.done) return;
        t.done = true;
        cancelLongPress(t);
        listener.onKey(t.key);
    }

    private void scheduleLongPress(final Touch t) {
        cancelLongPress(t);
        final KeyboardLayout.Key k = t.key;
        if (k == null) return;
        t.longPress = new Runnable() {
            int repeats = 0;

            @Override
            public void run() {
                if (k.type == KeyboardLayout.DELETE) {
                    listener.onKey(k);
                    repeats++;
                    handler.postDelayed(this, repeats > 12 ? 30 : 60);
                    return;
                }
                if (t.swiping || t.cursor) return;
                if (k.type == KeyboardLayout.GLOBE || k.type == KeyboardLayout.SPACE) {
                    t.longPressed = true;
                    listener.onPicker();
                    return;
                }
                if (k.alts != null && k.alts.length > 0) {
                    t.longPressed = true;
                    altTouch = t;
                    t.altIndex = 0;
                    pressedKey = null;
                    invalidate();
                }
            }
        };
        handler.postDelayed(t.longPress, k.type == KeyboardLayout.DELETE ? 400 : 380);
    }

    private void cancelLongPress(Touch t) {
        if (t != null && t.longPress != null) handler.removeCallbacks(t.longPress);
    }

    // ------------------------------------------------------------------ Bearbeiten

    private String resizeKeyId;
    private KeyboardLayout.Key resizing;
    private float resizeX, resizeY, resizeW, resizeH;
    private boolean resized;

    /** Diese Taste lässt sich im Editor mit dem Finger größer/kleiner ziehen. */
    public void setResizeKey(String id) {
        resizeKeyId = id;
    }

    private boolean editTouch(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                resizing = null;
                resized = false;
                if (resizeKeyId != null) {
                    for (List<KeyboardLayout.Key> row : layout.rows)
                        for (KeyboardLayout.Key k : row)
                            if (k.type >= 0 && resizeKeyId.equals(k.id()) && k.contains(x, y)) resizing = k;
                    if (resizing != null) {
                        resizeX = x;
                        resizeY = y;
                        resizeW = Math.max(1, resizing.w);
                        resizeH = Math.max(1, resizing.h);
                        getParent().requestDisallowInterceptTouchEvent(true);
                        return true;
                    }
                }
                if (y < editHandle() + dp(6)) {
                    heightDragStartY = y;
                    heightDragStartPct = design.heightPct;
                    listener.onEditStart();
                    getParent().requestDisallowInterceptTouchEvent(true);
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (resizing != null) {
                    float dx = x - resizeX, dy = y - resizeY;
                    if (!resized && Math.hypot(dx, dy) > dp(8)) {
                        resized = true;
                        listener.onResizeStart(resizing);
                    }
                    if (resized) {
                        // nach rechts ziehen = breiter, nach unten ziehen = höher
                        float wf = Math.max(0.2f, (resizeW + dx * 2) / resizeW);
                        float hf = Math.max(0.3f, (resizeH + dy * 2) / resizeH);
                        listener.onResize(resizing, wf, hf);
                    }
                    return true;
                }
                if (heightDragStartY >= 0) {
                    float rows = Math.max(1, layout.rows.size());
                    float dy = heightDragStartY - y;
                    int pct = (int) (heightDragStartPct + dy / (dp(54) * rows) * 100f);
                    pct = Math.max(60, Math.min(170, pct));
                    if (pct != design.heightPct) listener.onHeightChanged(pct);
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (resizing != null && resized) {
                    resizing = null;
                    return true;
                }
                resizing = null;
                if (heightDragStartY >= 0) {
                    heightDragStartY = -1;
                    return true;
                }
                if (showBar && barRect.contains(x, y)) {
                    listener.onPartTapped(Design.BAR, null);
                    return true;
                }
                for (List<KeyboardLayout.Key> row : layout.rows) {
                    for (KeyboardLayout.Key k : row) {
                        if (k.type >= 0 && k.contains(x, y)) {
                            listener.onPartTapped(design.parts.containsKey("key:" + k.id()) ? "key:" + k.id() : k.group, k);
                            return true;
                        }
                    }
                }
                listener.onPartTapped(Design.BG, null);
                return true;
        }
        return true;
    }
}

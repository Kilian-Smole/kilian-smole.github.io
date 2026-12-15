package com.designwechsel.tastatur;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/** Kleine Bausteine für die Oberfläche im iOS-Stil (hell, ruhig, runde Karten). */
public final class Ui {
    public static final int BG = 0xFFF2F2F7;
    public static final int CARD = 0xFFFFFFFF;
    public static final int TEXT = 0xFF1C1C1E;
    public static final int SECOND = 0xFF8E8E93;
    public static final int BLUE = 0xFF0A84FF;
    public static final int SEP = 0xFFE5E5EA;
    public static final int RED = 0xFFFF3B30;

    private Ui() {}

    public interface IntSink {
        void set(int v);
    }

    public static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable round(int color, float radiusPx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusPx);
        return g;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams margins(Context c, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = lp(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(dp(c, l), dp(c, t), dp(c, r), dp(c, b));
        return p;
    }

    public static LinearLayout vertical(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    public static LinearLayout horizontal(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = vertical(c);
        l.setBackground(round(CARD, dp(c, 22)));
        l.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
        l.setLayoutParams(margins(c, 16, 8, 16, 8));
        return l;
    }

    public static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    public static TextView caption(Context c, String s) {
        TextView t = text(c, s.toUpperCase(), 13, SECOND, false);
        t.setLetterSpacing(0.04f);
        t.setPadding(dp(c, 32), dp(c, 18), dp(c, 32), dp(c, 2));
        return t;
    }

    /** Pillen-Knopf: blau (Hauptaktion) oder Glas (halbdurchsichtig). */
    public static TextView pill(Context c, String s, boolean primary, View.OnClickListener l) {
        TextView t = text(c, s, 16, primary ? Color.WHITE : TEXT, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 20), dp(c, 9), dp(c, 20), dp(c, 9));
        t.setBackground(round(primary ? BLUE : 0xE6E5E5EA, dp(c, 22)));
        t.setOnClickListener(l);
        return t;
    }

    public static TextView glassPill(Context c, String s, View.OnClickListener l) {
        TextView t = text(c, s, 15, Color.WHITE, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 18), dp(c, 7), dp(c, 18), dp(c, 7));
        GradientDrawable g = round(0x7A3A3A3C, dp(c, 20));
        g.setStroke(dp(c, 1), 0x66FFFFFF);
        t.setBackground(g);
        t.setOnClickListener(l);
        return t;
    }

    public static View separator(Context c) {
        View v = new View(c);
        v.setBackgroundColor(SEP);
        LinearLayout.LayoutParams p = lp(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, dp(c, 0.6f)));
        v.setLayoutParams(p);
        return v;
    }

    /** Listenzeile mit Pfeil (wie in den iOS-Einstellungen). */
    public static LinearLayout row(Context c, String icon, String label, String value, View.OnClickListener l) {
        LinearLayout r = horizontal(c);
        r.setPadding(0, dp(c, 12), 0, dp(c, 12));
        if (icon != null) {
            TextView i = text(c, icon, 18, TEXT, false);
            i.setPadding(0, 0, dp(c, 12), 0);
            r.addView(i);
        }
        TextView t = text(c, label, 17, TEXT, false);
        r.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        if (value != null) r.addView(text(c, value, 16, SECOND, false));
        TextView arrow = text(c, "  ›", 22, 0xFFC7C7CC, false);
        r.addView(arrow);
        r.setOnClickListener(l);
        return r;
    }

    public static LinearLayout switchRow(Context c, String label, String sub, boolean on, Switch.OnCheckedChangeListener l) {
        LinearLayout r = horizontal(c);
        r.setPadding(0, dp(c, 10), 0, dp(c, 10));
        LinearLayout texts = vertical(c);
        texts.addView(text(c, label, 17, TEXT, false));
        if (sub != null) texts.addView(text(c, sub, 13, SECOND, false));
        r.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        Switch s = new Switch(c);
        s.setChecked(on);
        s.setOnCheckedChangeListener(l);
        r.addView(s);
        r.setOnClickListener(v -> s.toggle());
        return r;
    }

    /** Regler mit Beschriftung und Wert. */
    public static LinearLayout slider(Context c, String label, int min, int max, int value, String unit, IntSink sink, Runnable onStart) {
        LinearLayout box = vertical(c);
        box.setPadding(0, dp(c, 6), 0, dp(c, 2));
        LinearLayout head = horizontal(c);
        head.addView(text(c, label, 15, TEXT, false), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        TextView val = text(c, value + unit, 15, SECOND, false);
        head.addView(val);
        box.addView(head);
        SeekBar sb = new SeekBar(c);
        sb.setMax(max - min);
        sb.setProgress(value - min);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean user) {
                if (!user) return;
                val.setText((p + min) + unit);
                sink.set(p + min);
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
                if (onStart != null) onStart.run();
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {}
        });
        box.addView(sb);
        return box;
    }

    /** Auswahl-Chips in einer Reihe (z.B. Schriftart). */
    public static HorizontalScrollView choices(Context c, String[] labels, int selected, IntSink sink) {
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = horizontal(c);
        row.setPadding(0, dp(c, 6), 0, dp(c, 6));
        TextView[] views = new TextView[labels.length];
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            TextView t = text(c, labels[i], 15, i == selected ? Color.WHITE : TEXT, true);
            t.setPadding(dp(c, 14), dp(c, 7), dp(c, 14), dp(c, 7));
            t.setBackground(round(i == selected ? BLUE : 0xFFE5E5EA, dp(c, 18)));
            LinearLayout.LayoutParams p = lp(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            p.setMargins(0, 0, dp(c, 8), 0);
            views[i] = t;
            t.setOnClickListener(v -> {
                for (int j = 0; j < views.length; j++) {
                    views[j].setTextColor(j == idx ? Color.WHITE : TEXT);
                    views[j].setBackground(round(j == idx ? BLUE : 0xFFE5E5EA, dp(c, 18)));
                }
                sink.set(idx);
            });
            row.addView(t, p);
        }
        hs.addView(row);
        return hs;
    }

    public static EditText input(Context c, String hint, String value, int type) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setText(value);
        e.setInputType(type == 0 ? InputType.TYPE_CLASS_TEXT : type);
        e.setTextSize(17);
        e.setTextColor(TEXT);
        e.setBackground(null);
        e.setPadding(0, dp(c, 10), 0, dp(c, 10));
        return e;
    }

    public static FrameLayout.LayoutParams frame(int w, int h, int gravity) {
        return new FrameLayout.LayoutParams(w, h, gravity);
    }
}

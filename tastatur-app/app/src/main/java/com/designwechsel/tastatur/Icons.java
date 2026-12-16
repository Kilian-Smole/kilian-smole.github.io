package com.designwechsel.tastatur;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** Gezeichnete Symbole: lassen sich in jeder Farbe und Größe darstellen. */
public final class Icons {
    private Icons() {}

    private static final Path P = new Path();
    private static final RectF R = new RectF();

    /**
     * @param s Größe (Kantenlänge) in Pixeln
     * @param filled gefüllt statt nur Umriss
     */
    public static void draw(Canvas c, String name, float cx, float cy, float s, int color, boolean filled) {
        Paint st = new Paint(Paint.ANTI_ALIAS_FLAG);
        st.setStyle(Paint.Style.STROKE);
        st.setStrokeWidth(Math.max(1.5f, s * 0.085f));
        st.setStrokeCap(Paint.Cap.ROUND);
        st.setStrokeJoin(Paint.Join.ROUND);
        st.setColor(color);
        Paint fi = new Paint(Paint.ANTI_ALIAS_FLAG);
        fi.setStyle(Paint.Style.FILL);
        fi.setColor(color);
        float h = s / 2f;
        P.reset();
        switch (name) {
            case "shift": {
                P.moveTo(cx, cy - h);
                P.lineTo(cx + h, cy);
                P.lineTo(cx + h * 0.45f, cy);
                P.lineTo(cx + h * 0.45f, cy + h * 0.75f);
                P.lineTo(cx - h * 0.45f, cy + h * 0.75f);
                P.lineTo(cx - h * 0.45f, cy);
                P.lineTo(cx - h, cy);
                P.close();
                c.drawPath(P, filled ? fi : st);
                break;
            }
            case "capslock": {
                draw(c, "shift", cx, cy - h * 0.15f, s * 0.85f, color, true);
                R.set(cx - h * 0.4f, cy + h * 0.72f, cx + h * 0.4f, cy + h * 0.9f);
                c.drawRect(R, fi);
                break;
            }
            case "delete": {
                float w = s * 1.15f;
                float l = cx - w / 2, r = cx + w / 2;
                P.moveTo(l, cy);
                P.lineTo(l + w * 0.3f, cy - h * 0.72f);
                P.lineTo(r, cy - h * 0.72f);
                P.lineTo(r, cy + h * 0.72f);
                P.lineTo(l + w * 0.3f, cy + h * 0.72f);
                P.close();
                if (filled) {
                    c.drawPath(P, fi);
                    st.setColor(0xFFFFFFFF & (~0) ^ 0); // Kreuz bleibt in Kontrastfarbe
                }
                c.drawPath(P, st);
                float xc = l + w * 0.62f, xs = h * 0.32f;
                Paint x = new Paint(st);
                if (filled) x.setColor(0xFF000000);
                c.drawLine(xc - xs, cy - xs, xc + xs, cy + xs, x);
                c.drawLine(xc - xs, cy + xs, xc + xs, cy - xs, x);
                break;
            }
            case "enter": {
                float w = s * 1.1f;
                P.moveTo(cx + w / 2, cy - h * 0.7f);
                P.lineTo(cx + w / 2, cy + h * 0.15f);
                P.lineTo(cx - w / 2, cy + h * 0.15f);
                c.drawPath(P, st);
                P.reset();
                P.moveTo(cx - w / 2 + h * 0.45f, cy + h * 0.15f - h * 0.45f);
                P.lineTo(cx - w / 2, cy + h * 0.15f);
                P.lineTo(cx - w / 2 + h * 0.45f, cy + h * 0.15f + h * 0.45f);
                c.drawPath(P, st);
                break;
            }
            case "emoji": {
                c.drawCircle(cx, cy, h * 0.9f, st);
                c.drawCircle(cx - h * 0.32f, cy - h * 0.22f, h * 0.09f, fi);
                c.drawCircle(cx + h * 0.32f, cy - h * 0.22f, h * 0.09f, fi);
                R.set(cx - h * 0.45f, cy - h * 0.25f, cx + h * 0.45f, cy + h * 0.5f);
                c.drawArc(R, 20, 140, false, st);
                break;
            }
            case "globe": {
                c.drawCircle(cx, cy, h * 0.9f, st);
                R.set(cx - h * 0.4f, cy - h * 0.9f, cx + h * 0.4f, cy + h * 0.9f);
                c.drawOval(R, st);
                c.drawLine(cx - h * 0.9f, cy, cx + h * 0.9f, cy, st);
                c.drawLine(cx, cy - h * 0.9f, cx, cy + h * 0.9f, st);
                break;
            }
            case "gear": {
                int teeth = 8;
                float ro = h * 0.92f, ri = h * 0.7f;
                for (int i = 0; i < teeth * 2; i++) {
                    double a1 = Math.PI * 2 * i / (teeth * 2) - Math.PI / (teeth * 4);
                    double a2 = Math.PI * 2 * (i + 1) / (teeth * 2) - Math.PI / (teeth * 4);
                    float rr = i % 2 == 0 ? ro : ri;
                    float x1 = cx + (float) Math.cos(a1) * rr, y1 = cy + (float) Math.sin(a1) * rr;
                    float x2 = cx + (float) Math.cos(a2) * rr, y2 = cy + (float) Math.sin(a2) * rr;
                    if (i == 0) P.moveTo(x1, y1);
                    else P.lineTo(x1, y1);
                    P.lineTo(x2, y2);
                }
                P.close();
                c.drawPath(P, st);
                c.drawCircle(cx, cy, h * 0.3f, st);
                break;
            }
            case "clipboard": {
                R.set(cx - h * 0.65f, cy - h * 0.75f, cx + h * 0.65f, cy + h * 0.9f);
                c.drawRoundRect(R, h * 0.12f, h * 0.12f, st);
                R.set(cx - h * 0.3f, cy - h * 0.95f, cx + h * 0.3f, cy - h * 0.6f);
                c.drawRoundRect(R, h * 0.08f, h * 0.08f, filled ? fi : st);
                for (int i = 0; i < 3; i++) {
                    float y = cy - h * 0.25f + i * h * 0.35f;
                    c.drawLine(cx - h * 0.38f, y, cx + h * 0.38f, y, st);
                }
                break;
            }
            case "search": {
                // Lupe
                float r = h * 0.5f;
                float mx = cx - h * 0.2f, my = cy - h * 0.2f;
                c.drawCircle(mx, my, r, st);
                float d = r * 0.7071f;
                c.drawLine(mx + d, my + d, cx + h * 0.8f, cy + h * 0.8f, st);
                break;
            }
            case "mic": {
                R.set(cx - h * 0.3f, cy - h * 0.95f, cx + h * 0.3f, cy + h * 0.25f);
                c.drawRoundRect(R, h * 0.3f, h * 0.3f, filled ? fi : st);
                R.set(cx - h * 0.6f, cy - h * 0.5f, cx + h * 0.6f, cy + h * 0.5f);
                c.drawArc(R, 0, 180, false, st);
                c.drawLine(cx, cy + h * 0.5f, cx, cy + h * 0.85f, st);
                c.drawLine(cx - h * 0.35f, cy + h * 0.85f, cx + h * 0.35f, cy + h * 0.85f, st);
                break;
            }
            case "hide": {
                P.moveTo(cx - h * 0.6f, cy - h * 0.25f);
                P.lineTo(cx, cy + h * 0.3f);
                P.lineTo(cx + h * 0.6f, cy - h * 0.25f);
                c.drawPath(P, st);
                break;
            }
            case "grin": {
                // großer lachender Smiley, ausgefüllt
                c.drawCircle(cx, cy, h * 0.95f, fi);
                Paint dk = new Paint(Paint.ANTI_ALIAS_FLAG);
                dk.setColor(0xFF111111);
                R.set(cx - h * 0.4f, cy - h * 0.48f, cx - h * 0.18f, cy - h * 0.08f);
                c.drawOval(R, dk);
                R.set(cx + h * 0.18f, cy - h * 0.48f, cx + h * 0.4f, cy - h * 0.08f);
                c.drawOval(R, dk);
                R.set(cx - h * 0.6f, cy - h * 0.3f, cx + h * 0.6f, cy + h * 0.68f);
                c.drawArc(R, 0, 180, true, dk);
                Paint wt = new Paint(Paint.ANTI_ALIAS_FLAG);
                wt.setColor(color);
                R.set(cx - h * 0.48f, cy + h * 0.2f, cx + h * 0.48f, cy + h * 0.34f);
                c.drawRect(R, wt);
                break;
            }
            case "notes": {
                // Blatt mit Stift
                R.set(cx - h * 0.75f, cy - h * 0.8f, cx + h * 0.35f, cy + h * 0.85f);
                c.drawRoundRect(R, h * 0.12f, h * 0.12f, st);
                for (int i = 0; i < 3; i++) {
                    float y = cy - h * 0.35f + i * h * 0.35f;
                    c.drawLine(cx - h * 0.5f, y, cx + h * 0.05f, y, st);
                }
                P.moveTo(cx + h * 0.9f, cy - h * 0.55f);
                P.lineTo(cx + h * 0.15f, cy + h * 0.45f);
                P.lineTo(cx + h * 0.08f, cy + h * 0.7f);
                P.lineTo(cx + h * 0.3f, cy + h * 0.58f);
                P.lineTo(cx + h * 1.02f, cy - h * 0.42f);
                P.close();
                c.drawPath(P, filled ? fi : st);
                break;
            }
            case "gif": {
                R.set(cx - h * 0.95f, cy - h * 0.62f, cx + h * 0.95f, cy + h * 0.62f);
                c.drawRoundRect(R, h * 0.2f, h * 0.2f, st);
                Paint tx = new Paint(Paint.ANTI_ALIAS_FLAG);
                tx.setColor(color);
                tx.setTextAlign(Paint.Align.CENTER);
                tx.setFakeBoldText(true);
                tx.setTextSize(h * 0.72f);
                c.drawText("GIF", cx, cy + h * 0.26f, tx);
                break;
            }
            case "sticker": {
                // Smiley auf einem Blatt mit umgeknickter Ecke
                P.moveTo(cx - h * 0.85f, cy - h * 0.85f);
                P.lineTo(cx + h * 0.85f, cy - h * 0.85f);
                P.lineTo(cx + h * 0.85f, cy + h * 0.25f);
                P.lineTo(cx + h * 0.25f, cy + h * 0.85f);
                P.lineTo(cx - h * 0.85f, cy + h * 0.85f);
                P.close();
                c.drawPath(P, st);
                Path fold = new Path();
                fold.moveTo(cx + h * 0.85f, cy + h * 0.25f);
                fold.lineTo(cx + h * 0.25f, cy + h * 0.25f);
                fold.lineTo(cx + h * 0.25f, cy + h * 0.85f);
                c.drawPath(fold, st);
                c.drawCircle(cx - h * 0.32f, cy - h * 0.3f, h * 0.09f, fi);
                c.drawCircle(cx + h * 0.28f, cy - h * 0.3f, h * 0.09f, fi);
                R.set(cx - h * 0.45f, cy - h * 0.35f, cx + h * 0.2f, cy + h * 0.35f);
                c.drawArc(R, 30, 120, false, st);
                break;
            }
            case "onehand": {
                R.set(cx - h * 0.5f, cy - h * 0.9f, cx + h * 0.5f, cy + h * 0.9f);
                c.drawRoundRect(R, h * 0.15f, h * 0.15f, st);
                R.set(cx - h * 0.3f, cy + h * 0.1f, cx + h * 0.3f, cy + h * 0.65f);
                c.drawRect(R, fi);
                break;
            }
        }
    }
}

package com.designwechsel.tastatur;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Google-Suche direkt in der Tastatur (wie bei Gboard).
 * Oben eine Suchzeile, in die die Tasten tippen; nach Enter erscheinen die
 * Ergebnisse von Google in der Tastatur. Ins Internet geht nur, was hier
 * gesucht wird, und nur nach dem Druck auf Enter.
 */
public class SearchPanel extends LinearLayout {

    /** Was das Panel von der Tastatur braucht. */
    public interface Host {
        /** Text in das eigentliche Eingabefeld schreiben. */
        void insert(String text);

        /** Tasten zeigen oder für die Ergebnisse ausblenden. */
        void showKeys(boolean show);

        /** Aktuelle Höhe der Tasten in Pixeln. */
        int keysHeight();

        /** Das Panel wurde geschlossen. */
        void closed();
    }

    private final Host host;
    private final StringBuilder query = new StringBuilder();
    private final LinearLayout header;
    private final TextView queryView;
    private final TextView insertBtn, openBtn, closeBtn;
    private WebView web;
    private boolean open, results;
    private int bg = 0xFF1C1C1E, fg = Color.WHITE, accent = 0xFF0A84FF;

    public SearchPanel(Context c, Host host) {
        super(c);
        this.host = host;
        setOrientation(VERTICAL);
        setVisibility(GONE);

        header = new LinearLayout(c);
        header.setOrientation(HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(8), dp(6), dp(6), dp(6));
        addView(header, new LayoutParams(LayoutParams.MATCH_PARENT, dp(52)));

        queryView = new TextView(c);
        queryView.setSingleLine(true);
        queryView.setEllipsize(TextUtils.TruncateAt.START);
        queryView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        queryView.setGravity(Gravity.CENTER_VERTICAL);
        queryView.setPadding(dp(14), 0, dp(14), 0);
        queryView.setOnClickListener(v -> showResults(false));
        header.addView(queryView, new LayoutParams(0, LayoutParams.MATCH_PARENT, 1f));

        insertBtn = button(c, "Einfügen");
        insertBtn.setOnClickListener(v -> insertFromPage());
        insertBtn.setVisibility(GONE);
        header.addView(insertBtn);
        openBtn = button(c, "↗");
        openBtn.setOnClickListener(v -> openInBrowser());
        openBtn.setVisibility(GONE);
        header.addView(openBtn);
        closeBtn = button(c, "✕");
        closeBtn.setOnClickListener(v -> close());
        header.addView(closeBtn);
        applyColors();
    }

    private TextView button(Context c, String label) {
        TextView b = new TextView(c);
        b.setText(label);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(12), 0, dp(12), 0);
        b.setMinWidth(dp(44));
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT);
        lp.leftMargin = dp(6);
        b.setLayoutParams(lp);
        return b;
    }

    /** Farben aus dem Tastatur-Design übernehmen. */
    public void setDesign(Design d) {
        Style b = d.styleFor(Design.BG, null);
        Style keys = d.styleFor(Design.LETTERS, null);
        Style enter = d.styleFor(Design.ENTER, null);
        bg = b.color1 | 0xFF000000;
        fg = keys.textColor | 0xFF000000;
        if (Math.abs(lum(fg) - lum(bg)) < 0.35) fg = lum(bg) > 0.5 ? Color.BLACK : Color.WHITE;
        accent = enter.color1 | 0xFF000000;
        applyColors();
    }

    private static double lum(int c) {
        return (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0;
    }

    private void applyColors() {
        setBackgroundColor(bg);
        int field = lum(bg) > 0.5 ? 0x22000000 : 0x33FFFFFF;
        GradientDrawable f = new GradientDrawable();
        f.setColor(field);
        f.setCornerRadius(dp(20));
        queryView.setBackground(f);
        queryView.setTextColor(fg);
        queryView.setHintTextColor((fg & 0x00FFFFFF) | 0x99000000);
        int textOnAccent = lum(accent) > 0.6 ? Color.BLACK : Color.WHITE;
        for (TextView b : new TextView[]{insertBtn, openBtn, closeBtn}) {
            GradientDrawable g = new GradientDrawable();
            g.setColor(b == insertBtn ? accent : field);
            g.setCornerRadius(dp(20));
            b.setBackground(g);
            b.setTextColor(b == insertBtn ? textOnAccent : fg);
        }
        updateQuery();
    }

    public boolean isOpen() {
        return open;
    }

    public String query() {
        return query.toString();
    }

    public boolean showingResults() {
        return results;
    }

    /** Suche öffnen, vorbelegt mit dem markierten Text. */
    public void open(String initial) {
        open = true;
        query.setLength(0);
        if (initial != null) query.append(initial.trim());
        setVisibility(VISIBLE);
        showResults(false);
        updateQuery();
    }

    public void close() {
        if (!open) return;
        open = false;
        results = false;
        query.setLength(0);
        if (web != null) {
            web.stopLoading();
            web.loadUrl("about:blank");
            web.setVisibility(GONE);
        }
        setVisibility(GONE);
        insertBtn.setVisibility(GONE);
        openBtn.setVisibility(GONE);
        host.showKeys(true);
        host.closed();
    }

    public void type(String t) {
        if (!open) return;
        if (results) showResults(false);
        query.append(t);
        updateQuery();
    }

    public void delete() {
        if (!open) return;
        if (results) showResults(false);
        if (query.length() > 0) {
            int cp = Character.codePointBefore(query, query.length());
            query.setLength(query.length() - Character.charCount(cp));
        }
        updateQuery();
    }

    /** Enter: bei Google suchen und das Ergebnis hier zeigen. */
    public void submit() {
        if (!open) return;
        String q = query.toString().trim();
        if (q.isEmpty()) return;
        ensureWeb();
        web.loadUrl(GlasIME.searchUrl(q));
        showResults(true);
    }

    private void updateQuery() {
        if (query.length() == 0) {
            queryView.setText("");
            queryView.setHint("Bei Google suchen …");
        } else {
            queryView.setText(results ? query : query + "|");
        }
    }

    private void showResults(boolean show) {
        if (show && web == null) show = false;
        int h = host.keysHeight();
        results = show;
        if (web != null) {
            web.setVisibility(show ? VISIBLE : GONE);
            if (show) {
                LayoutParams lp = (LayoutParams) web.getLayoutParams();
                lp.height = Math.max(dp(300), h);
                web.setLayoutParams(lp);
            }
        }
        insertBtn.setVisibility(show ? VISIBLE : GONE);
        openBtn.setVisibility(show ? VISIBLE : GONE);
        host.showKeys(!show);
        updateQuery();
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void ensureWeb() {
        if (web != null) return;
        web = new WebView(getContext());
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true); // Google braucht JavaScript
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setSupportMultipleWindows(false);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String scheme = r.getUrl().getScheme();
                if ("https".equals(scheme) || "http".equals(scheme)) return false;
                return true; // keine fremden Apps aus der Tastatur heraus starten
            }
        });
        addView(web, new LayoutParams(LayoutParams.MATCH_PARENT, dp(300)));
        web.setVisibility(GONE);
    }

    /** Markierten Text der Seite einfügen, sonst den Link der Seite. */
    private void insertFromPage() {
        if (web == null) return;
        web.evaluateJavascript("(function(){return window.getSelection().toString();})()", v -> {
            String sel = unquote(v);
            if (sel.trim().isEmpty()) {
                String url = web.getUrl();
                if (url == null || url.startsWith("about:")) return;
                host.insert(url);
            } else {
                host.insert(sel.trim());
            }
            close();
        });
    }

    /** JSON-String aus evaluateJavascript in normalen Text umwandeln. */
    static String unquote(String json) {
        if (json == null || json.equals("null") || json.length() < 2 || json.charAt(0) != '"') return "";
        try {
            return new org.json.JSONArray("[" + json + "]").getString(0);
        } catch (org.json.JSONException e) {
            return "";
        }
    }

    private void openInBrowser() {
        String url = web == null ? null : web.getUrl();
        if (url == null || url.startsWith("about:")) url = GlasIME.searchUrl(query.toString());
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            getContext().startActivity(i);
            close();
        } catch (RuntimeException ignored) {
        }
    }

    WebView webView() {
        return web;
    }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }
}

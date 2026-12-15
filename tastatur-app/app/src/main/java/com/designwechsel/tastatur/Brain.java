package com.designwechsel.tastatur;

import android.content.Context;

import java.io.File;

/** Eine gemeinsame KI für Tastatur und Einstellungen. Lädt das Wörterbuch einmal im Hintergrund. */
public final class Brain {
    private static Predictor predictor;
    private static volatile boolean ready = false;

    private Brain() {}

    public static synchronized Predictor get(Context c) {
        if (predictor == null) {
            predictor = new Predictor();
            final Context app = c.getApplicationContext();
            final Predictor p = predictor;
            loadAsync(app, p, true);
        }
        return predictor;
    }

    private static void loadAsync(final Context app, final Predictor p, final boolean learned) {
        new Thread(() -> {
            String[] langs = Store.languages(app);
            String first = Store.activeLanguage(app);
            // aktive Sprache zuerst: gilt am Anfang als die wahrscheinlichste
            String[] ordered = new String[langs.length];
            ordered[0] = first;
            int k = 1;
            for (String l : langs) if (!l.equals(first)) ordered[k++] = l;
            java.io.InputStream[] in = new java.io.InputStream[ordered.length];
            try {
                for (int i = 0; i < ordered.length; i++) in[i] = app.getAssets().open("words_" + ordered[i] + ".txt");
                p.load(ordered, in);
            } catch (Exception ignored) {
            }
            if (learned) p.loadLearned(file(app));
            ready = true;
        }, "woerterbuch").start();
    }

    /** Nach dem Ändern der Sprachen neu laden (Gelerntes bleibt). */
    public static synchronized void reloadLanguages(Context c) {
        if (predictor == null) {
            get(c);
            return;
        }
        ready = false;
        loadAsync(c.getApplicationContext(), predictor, false);
    }

    public static boolean ready() {
        return ready;
    }

    public static File file(Context c) {
        return new File(c.getApplicationContext().getFilesDir(), "gelernt.txt");
    }

    public static void save(Context c) {
        if (predictor != null && ready) {
            final Predictor p = predictor;
            final File f = file(c);
            new Thread(() -> p.saveLearned(f), "speichern").start();
        }
    }
}

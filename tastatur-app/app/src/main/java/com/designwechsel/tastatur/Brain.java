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
            new Thread(() -> {
                try {
                    p.load(app.getAssets().open("words_de.txt"), app.getAssets().open("words_en.txt"));
                } catch (Exception ignored) {
                }
                p.loadLearned(file(app));
                ready = true;
            }, "woerterbuch").start();
        }
        return predictor;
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

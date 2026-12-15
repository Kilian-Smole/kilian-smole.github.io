package com.designwechsel.tastatur;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Die KI der Tastatur. Läuft komplett auf dem Handy:
 * Wortvorschläge, Korrektur, nächstes Wort, Wischen zum Schreiben, Sprache erkennen und Mitlernen.
 */
public class Predictor {
    public static final int DE = 0, EN = 1;
    private static final Locale LOC = Locale.GERMAN;
    private static final String ALPHABET_BASE = "abcdefghijklmnopqrstuvwxyz";
    private String alphabet = ALPHABET_BASE + "äöüß";

    // Wörterbuch, sortiert nach Kleinschreibung
    private String[] lower = new String[0];
    private String[] form = new String[0];
    private int[] freq = new int[0];
    private byte[] lang = new byte[0];
    private final Map<String, Integer> firstIndex = new HashMap<>();

    // Gelerntes
    private final Map<String, Integer> userWords = new HashMap<>();
    private final Map<String, Map<String, Integer>> bigrams = new HashMap<>();
    private boolean dirty = false;

    /** Geladene Sprachen und wie wahrscheinlich gerade jede ist. */
    private String[] codes = {"de", "en"};
    private double[] weight = {0.75, 0.25};

    public static class Result {
        /** Bis zu drei Vorschläge: links, Mitte (der beste), rechts. Einträge können null sein. */
        public final String[] slots = new String[3];
        /** Wort, das beim Leerzeichen automatisch eingesetzt wird (oder null). */
        public String autoCorrect;
        /** Ob der getippte Text ein bekanntes Wort ist. */
        public boolean typedValid;
    }

    private static class Cand {
        final String word;
        final double score;

        Cand(String w, double s) {
            word = w;
            score = s;
        }
    }

    // ------------------------------------------------------------------ Laden

    public void load(InputStream de, InputStream en) throws IOException {
        load(new String[]{"de", "en"}, new InputStream[]{de, en});
    }

    /** Lädt beliebig viele Sprachen. Die erste gilt am Anfang als die wahrscheinlichste. */
    public void load(String[] langCodes, InputStream[] streams) throws IOException {
        List<Object[]> all = new ArrayList<>(30000 * streams.length);
        StringBuilder abc = new StringBuilder(ALPHABET_BASE);
        for (int l = 0; l < streams.length; l++) read(streams[l], l, all);
        for (Object[] e : all) {
            String w = (String) e[0];
            for (int k = 0; k < w.length(); k++) {
                char ch = w.charAt(k);
                if (Character.isLetter(ch) && abc.indexOf(String.valueOf(ch)) < 0) abc.append(ch);
            }
        }
        Collections.sort(all, (a, b) -> {
            int c = ((String) a[0]).compareTo((String) b[0]);
            if (c != 0) return c;
            return Integer.compare((Integer) b[2], (Integer) a[2]);
        });
        int n = all.size();
        String[] lo = new String[n], fo = new String[n];
        int[] fr = new int[n];
        byte[] la = new byte[n];
        Map<String, Integer> first = new HashMap<>(n * 2);
        for (int i = 0; i < n; i++) {
            Object[] e = all.get(i);
            lo[i] = (String) e[0];
            fo[i] = (String) e[1];
            fr[i] = (Integer) e[2];
            la[i] = (Byte) e[3];
            if (!first.containsKey(lo[i])) first.put(lo[i], i);
        }
        synchronized (this) {
            lower = lo;
            form = fo;
            freq = fr;
            lang = la;
            alphabet = abc.toString();
            corrCache.clear();
            resultCache.clear();
            double[] old = weight;
            String[] oldCodes = codes;
            codes = langCodes.clone();
            weight = new double[codes.length];
            for (int l = 0; l < codes.length; l++) {
                weight[l] = l == 0 ? 0.75 : 0.25 / Math.max(1, codes.length - 1);
                for (int o = 0; o < oldCodes.length; o++) if (oldCodes[o].equals(codes[l]) && old.length > o) weight[l] = old[o];
            }
            if (codes.length == 1) weight[0] = 1;
            normalize();
            firstIndex.clear();
            firstIndex.putAll(first);
        }
    }

    private static void read(InputStream in, int language, List<Object[]> out) throws IOException {
        if (in == null) return;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                int t = line.indexOf('\t');
                if (t <= 0) continue;
                String w = line.substring(0, t);
                int f;
                try {
                    f = Integer.parseInt(line.substring(t + 1).trim());
                } catch (NumberFormatException e) {
                    continue;
                }
                out.add(new Object[]{w.toLowerCase(LOC), w, f, (byte) language});
            }
        }
    }

    public synchronized int size() {
        return lower.length;
    }

    // ------------------------------------------------------------------ Bewerten

    private double langWeight(int l) {
        double p = l < weight.length ? weight[l] : 0.1;
        return Math.log(Math.max(0.12, p));
    }

    private void normalize() {
        double sum = 0;
        for (double v : weight) sum += v;
        if (sum <= 0) return;
        for (int l = 0; l < weight.length; l++) weight[l] /= sum;
    }

    /** Sprache, die gerade am wahrscheinlichsten ist (Kürzel). */
    public synchronized String currentLanguage() {
        int best = 0;
        for (int l = 1; l < weight.length; l++) if (weight[l] > weight[best]) best = l;
        return codes.length == 0 ? "de" : codes[best];
    }

    /** Sprache von Hand wählen (z.B. mit der Globus-Taste). */
    public synchronized void prefer(String code) {
        for (int l = 0; l < codes.length; l++) {
            if (codes[l].equals(code)) {
                for (int o = 0; o < weight.length; o++) weight[o] = o == l ? 0.8 : 0.2 / Math.max(1, codes.length - 1);
                if (codes.length == 1) weight[0] = 1;
                dirty = true;
                return;
            }
        }
    }

    public synchronized String[] languages() {
        return codes.clone();
    }

    private double dictScore(int i) {
        return Math.log(1 + freq[i]) + 2.0 * langWeight(lang[i]);
    }

    private double userBonus(String w, String prev) {
        double b = 0;
        Integer u = userWords.get(w);
        if (u != null) b += 2.5 * Math.log(1 + u);
        if (prev != null) {
            Map<String, Integer> m = bigrams.get(prev.toLowerCase(LOC));
            if (m != null) {
                Integer c = m.get(w);
                if (c != null) b += 3.5 * Math.log(1 + c);
            }
        }
        return b;
    }

    /** Bekanntes Wort (Wörterbuch oder oft genug selbst getippt)? */
    public synchronized boolean isKnown(String w) {
        String lw = w.toLowerCase(LOC);
        if (firstIndex.containsKey(lw)) return true;
        for (Map.Entry<String, Integer> e : userWords.entrySet()) {
            if (e.getValue() >= 2 && e.getKey().equalsIgnoreCase(w)) return true;
        }
        return false;
    }

    private boolean hasExactForm(String w) {
        Integer i = firstIndex.get(w.toLowerCase(LOC));
        if (i != null) {
            for (int j = i; j < lower.length && lower[j].equals(lower[i]); j++) if (form[j].equals(w)) return true;
        }
        Integer u = userWords.get(w);
        return u != null && u >= 2;
    }

    // ------------------------------------------------------------------ Vorschläge

    private final java.util.LinkedHashMap<String, Result> resultCache = new java.util.LinkedHashMap<String, Result>(32, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Result> e) {
            return size() > 32;
        }
    };

    private String resultKey(String typed, String prev) {
        return typed + "\u0000" + prev + "\u0000" + userWords.size() + "\u0000" + curLang();
    }

    /** Ist das Ergebnis schon berechnet (dann geht suggest sofort)? */
    public synchronized boolean hasResult(String typed, String prev) {
        return resultCache.containsKey(resultKey(typed, prev));
    }

    public synchronized Result suggest(String typed, String prev) {
        String key = resultKey(typed, prev);
        Result hit = resultCache.get(key);
        if (hit != null) return hit;
        Result r = computeSuggest(typed, prev);
        resultCache.put(key, r);
        return r;
    }

    private Result computeSuggest(String typed, String prev) {
        Result res = new Result();
        if (typed.isEmpty()) {
            List<String> next = nextWords(prev, 3);
            for (int i = 0; i < next.size() && i < 3; i++) res.slots[i == 0 ? 1 : (i == 1 ? 0 : 2)] = next.get(i);
            return res;
        }
        String lt = typed.toLowerCase(LOC);
        List<Cand> comp = completions(lt, prev, 6);
        boolean valid = isKnown(typed);
        res.typedValid = valid;

        // beste Schreibweise des getippten Wortes (z.B. "haus" -> "Haus")
        String bestExact = null;
        double bestExactScore = -1e9;
        Integer fi = firstIndex.get(lt);
        if (fi != null) {
            for (int j = fi; j < lower.length && lower[j].equals(lt); j++) {
                double s = dictScore(j) + userBonus(form[j], prev);
                if (s > bestExactScore) {
                    bestExactScore = s;
                    bestExact = form[j];
                }
            }
        }

        boolean fromVariant = false;
        // Umschreibungen wie "schoen" -> "schön", "strasse" -> "Straße"
        for (String v : new String[]{lt.replace("ae", "ä").replace("oe", "ö").replace("ue", "ü"), lt.replace("ss", "ß"),
                lt.replace("ae", "ä").replace("oe", "ö").replace("ue", "ü").replace("ss", "ß")}) {
            if (v.equals(lt)) continue;
            Integer vi = firstIndex.get(v);
            if (vi == null) continue;
            for (int j = vi; j < lower.length && lower[j].equals(v); j++) {
                double sc = dictScore(j) + userBonus(form[j], prev);
                if (sc > bestExactScore + 1) {
                    bestExactScore = sc;
                    bestExact = form[j];
                    valid = true;
                    fromVariant = true;
                }
            }
        }

        // zusammengesetzte Wörter: "rechtschreibfehler" -> "Rechtschreibfehler"
        if (bestExact == null && !valid && lt.length() >= 7) {
            String comp2 = compound(lt);
            // ein sehr ähnliches häufiges Wort ist wahrscheinlicher ("standart" -> "Standard", nicht "Stand-Art")
            if (comp2 != null) {
                List<Cand> near1 = corrections(lt, prev, 1);
                if (!near1.isEmpty() && near1.get(0).score >= 3.5 && rawFreq(near1.get(0).word.toLowerCase(LOC)) > 0 && editDist1(lt, near1.get(0).word.toLowerCase(LOC))) comp2 = null;
            }
            if (comp2 != null) {
                bestExact = comp2;
                valid = true;
                fromVariant = !comp2.equals(lt);
            }
        }

        // seltene Falschschreibung, die zufällig im Wörterbuch steht ("vieleicht" -> "vielleicht")
        if (valid && !fromVariant && bestExact != null && userWords.get(typed) == null && lt.length() >= 5) {
            int f = rawFreq(lt);
            List<Cand> alt = corrections(lt, prev, 1);
            if (!alt.isEmpty()) {
                String a = alt.get(0).word;
                int fa = rawFreq(a.toLowerCase(LOC));
                if (!a.equalsIgnoreCase(lt) && fa > 150L * Math.max(1, f) && editDist1(lt, a.toLowerCase(LOC))) {
                    bestExact = a;
                    fromVariant = true;
                }
            }
        }

        List<String> order = new ArrayList<>();
        if (valid) {
            String mid = bestExact != null ? applyCase(typed, bestExact) : typed;
            // automatische Großschreibung nur, wenn es die kleine Form nicht gibt
            if (bestExact != null && !mid.equals(typed) && (fromVariant || !hasExactForm(typed))) res.autoCorrect = mid;
            order.add(mid);
            if (!mid.equals(typed)) order.add(typed);
        } else {
            List<Cand> corr = corrections(lt, prev, 3);
            // Wenn das Getippte der Anfang eines häufigen Wortes ist, nicht korrigieren (z.B. "verst" -> "verstehen")
            boolean prefixOfWord = !comp.isEmpty() && comp.get(0).score >= (corr.isEmpty() ? 0 : corr.get(0).score) - 2;
            if (!corr.isEmpty() && typed.length() >= 2 && !prefixOfWord) {
                String best = applyCase(typed, corr.get(0).word);
                order.add(best);
                res.autoCorrect = best;
                for (int i = 1; i < corr.size(); i++) order.add(applyCase(typed, corr.get(i).word));
            }
        }
        for (Cand c : comp) {
            String w = applyCase(typed, c.word);
            if (!order.contains(w)) order.add(w);
        }
        if (order.isEmpty()) order.add(typed);
        // Reihenfolge in der Leiste: Mitte = bester Vorschlag, links = getippter Text
        String mid = order.isEmpty() ? null : order.get(0);
        res.slots[1] = mid;
        List<String> rest = new ArrayList<>();
        for (int i = 1; i < order.size(); i++) rest.add(order.get(i));
        if (!typed.equals(mid)) {
            res.slots[0] = typed;
            rest.remove(typed);
        } else if (!rest.isEmpty()) {
            res.slots[0] = rest.remove(0);
        }
        if (!rest.isEmpty()) res.slots[2] = rest.get(0);
        return res;
    }

    private List<Cand> completions(String prefix, String prev, int max) {
        List<Cand> out = new ArrayList<>();
        int lo = lowerBound(prefix);
        Set<String> seen = new HashSet<>();
        boolean hy = prefix.indexOf('-') >= 0;
        for (int i = lo; i < lower.length && lower[i].startsWith(prefix); i++) {
            if (!hy && lower[i].indexOf('-') >= 0) continue;
            double s = dictScore(i) + userBonus(form[i], prev);
            if (lower[i].length() == prefix.length()) s -= 0.5;
            out.add(new Cand(form[i], s));
            seen.add(form[i]);
        }
        for (Map.Entry<String, Integer> e : userWords.entrySet()) {
            String w = e.getKey();
            if (e.getValue() < 2 || seen.contains(w)) continue;
            if (w.toLowerCase(LOC).startsWith(prefix)) out.add(new Cand(w, 6 + userBonus(w, prev)));
        }
        Collections.sort(out, (a, b) -> Double.compare(b.score, a.score));
        return dedupe(out, max);
    }

    // ------------------------------------------------------------------ Tippfehler

    private static final String[] KEY_ROWS = {"qwertzuiopü", "asdfghjklöä", "yxcvbnm", "qwertyuiop", "asdfghjkl", "zxcvbnm"};
    private static final Map<Character, String> NEAR = new HashMap<>();

    static {
        for (int set = 0; set < 2; set++) {
            for (int r = 0; r < 3; r++) {
                String row = KEY_ROWS[set * 3 + r];
                for (int i = 0; i < row.length(); i++) {
                    StringBuilder nb = new StringBuilder();
                    if (i > 0) nb.append(row.charAt(i - 1));
                    if (i < row.length() - 1) nb.append(row.charAt(i + 1));
                    for (int dr = -1; dr <= 1; dr += 2) {
                        int rr = r + dr;
                        if (rr < 0 || rr > 2) continue;
                        String other = KEY_ROWS[set * 3 + rr];
                        int off = rr > r ? 0 : 0;
                        for (int j = i - 1 + off; j <= i + off; j++) if (j >= 0 && j < other.length()) nb.append(other.charAt(j));
                    }
                    char c = row.charAt(i);
                    String old = NEAR.get(c);
                    NEAR.put(c, old == null ? nb.toString() : old + nb);
                }
            }
        }
    }

    private static String near(char c) {
        String n = NEAR.get(c);
        return n == null ? "" : n;
    }

    /** Typische Rechtschreib-Verwechslungen (gelten wie ein einziger Fehler). */
    private static final String[][] SWAPS = {
            {"ie", "ei"}, {"ei", "ie"}, {"dt", "t"}, {"t", "dt"}, {"th", "t"}, {"ph", "f"}, {"f", "ph"}, {"v", "f"}, {"f", "v"},
            {"tz", "z"}, {"z", "tz"}, {"ck", "k"}, {"k", "ck"}, {"ä", "e"}, {"e", "ä"}, {"ss", "ß"}, {"ß", "ss"}, {"s", "ß"},
            {"ae", "ä"}, {"oe", "ö"}, {"ue", "ü"}, {"eu", "äu"}, {"äu", "eu"}, {"d", "t"}, {"t", "d"}, {"b", "p"}, {"g", "k"},
            {"ou", "u"}, {"y", "i"}, {"c", "k"}, {"k", "c"}, {"x", "chs"}, {"chs", "x"}, {"ahr", "ar"}, {"ar", "ahr"}, {"eh", "e"}, {"e", "eh"}};

    /** Mögliche Änderungen mit "Strafe" (kleiner = wahrscheinlicher). */
    private void edits(String w, double base, boolean full, Map<String, Double> out) {
        int n = w.length();
        for (int i = 0; i < n; i++) {
            char c = w.charAt(i);
            // Buchstabe zu viel (doppelt getippt ist sehr typisch)
            boolean dup = i > 0 && w.charAt(i - 1) == c;
            put(out, w.substring(0, i) + w.substring(i + 1), base + (dup ? 0.3 : 1.0));
            // Nachbartaste getroffen
            for (char x : near(c).toCharArray()) put(out, w.substring(0, i) + x + w.substring(i + 1), base + 0.5);
            if (full) for (int a = 0; a < alphabet.length(); a++) put(out, w.substring(0, i) + alphabet.charAt(a) + w.substring(i + 1), base + 1.2);
        }
        for (int i = 0; i < n - 1; i++) put(out, w.substring(0, i) + w.charAt(i + 1) + w.charAt(i) + w.substring(i + 2), base + 0.6);
        for (int i = 0; i <= n; i++) {
            // Buchstabe vergessen: doppelte Buchstaben und Nachbartasten zuerst
            if (i > 0) put(out, w.substring(0, i) + w.charAt(i - 1) + w.substring(i), base + 0.4);
            if (full) for (int a = 0; a < alphabet.length(); a++) put(out, w.substring(0, i) + alphabet.charAt(a) + w.substring(i), base + 1.0);
            else if (i < n) for (char x : near(w.charAt(i)).toCharArray()) put(out, w.substring(0, i) + x + w.substring(i), base + 1.0);
        }
        for (String[] sw : SWAPS) {
            int at = w.indexOf(sw[0]);
            while (at >= 0) {
                put(out, w.substring(0, at) + sw[1] + w.substring(at + sw[0].length()), base + 0.5);
                at = w.indexOf(sw[0], at + 1);
            }
        }
    }

    private static void put(Map<String, Double> m, String k, double v) {
        Double o = m.get(k);
        if (o == null || v < o) m.put(k, v);
    }

    /** Zwischenspeicher: dieselbe Korrektur wird beim Tippen oft mehrmals gebraucht. */
    private final java.util.LinkedHashMap<String, List<Cand>> corrCache = new java.util.LinkedHashMap<String, List<Cand>>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, List<Cand>> e) {
            return size() > 64;
        }
    };

    private List<Cand> corrections(String w, String prev, int max) {
        String key = w + "\u0000" + prev + "\u0000" + userWords.size() + "\u0000" + curLang();
        List<Cand> hit = corrCache.get(key);
        if (hit == null) {
            hit = computeCorrections(w, prev);
            corrCache.put(key, hit);
        }
        return hit.size() > max ? new ArrayList<>(hit.subList(0, max)) : hit;
    }

    private List<Cand> computeCorrections(String w, String prev) {
        int max = 5;
        Map<String, Double> e1 = new HashMap<>();
        edits(w, 0, true, e1);
        e1.put(w.replace("ae", "ä").replace("oe", "ö").replace("ue", "ü"), 0.3);
        e1.put(w.replace("ss", "ß"), 0.3);
        List<Cand> out = new ArrayList<>();
        collect(e1, prev, out, 0);
        boolean one = !out.isEmpty();
        // zwei Fehler: nur wenn nichts Gutes da ist und das Wort lang genug ist
        if (w.length() >= 5 && (out.isEmpty() || best(out) < 9)) {
            Map<String, Double> e2 = new HashMap<>();
            for (Map.Entry<String, Double> e : e1.entrySet()) {
                if (e.getValue() > 1.05) continue; // nur wahrscheinliche erste Fehler weiterverfolgen
                edits(e.getKey(), e.getValue(), false, e2);
            }
            for (String k : e1.keySet()) e2.remove(k);
            collect(e2, prev, out, 1.0);
        }
        // zusammengesetzte Wörter mit Fehler im letzten Teil
        if (w.length() >= 8 && !one) {
            Object[] c = fuzzyCompound(w);
            if (c != null) out.add(new Cand((String) c[0], 8.5 - (Double) c[1] * 2.2));
        }
        for (Map.Entry<String, Integer> u : userWords.entrySet()) {
            if (u.getValue() >= 2 && e1.containsKey(u.getKey().toLowerCase(LOC))) out.add(new Cand(u.getKey(), 8 + userBonus(u.getKey(), prev)));
        }
        Collections.sort(out, (a, b) -> Double.compare(b.score, a.score));
        return dedupe(out, max);
    }

    private int rawFreq(String lw) {
        Integer i = firstIndex.get(lw);
        if (i == null) return 0;
        int f = 0;
        for (int j = i; j < lower.length && lower[j].equals(lw); j++) f += freq[j];
        return f;
    }

    /** Genau ein Fehler (oder eine typische Verwechslung) Abstand? */
    private boolean editDist1(String a, String b) {
        if (a.equals(b)) return false;
        int la = a.length(), lb = b.length();
        if (Math.abs(la - lb) <= 1) {
            int i = 0;
            while (i < Math.min(la, lb) && a.charAt(i) == b.charAt(i)) i++;
            int ja = la, jb = lb;
            while (ja > i && jb > i && a.charAt(ja - 1) == b.charAt(jb - 1)) {
                ja--;
                jb--;
            }
            int da = ja - i, db = jb - i;
            if (da <= 1 && db <= 1) return true; // ein Buchstabe anders, zu viel oder zu wenig
            if (da == 2 && db == 2 && a.charAt(i) == b.charAt(i + 1) && a.charAt(i + 1) == b.charAt(i)) return true; // vertauscht
        }
        for (String[] sw : SWAPS) {
            int at = a.indexOf(sw[0]);
            while (at >= 0) {
                if ((a.substring(0, at) + sw[1] + a.substring(at + sw[0].length())).equals(b)) return true;
                at = a.indexOf(sw[0], at + 1);
            }
        }
        return false;
    }

    private static double best(List<Cand> l) {
        double b = -1e9;
        for (Cand c : l) b = Math.max(b, c.score);
        return b;
    }

    private void collect(Map<String, Double> edits, String prev, List<Cand> out, double extra) {
        for (Map.Entry<String, Double> e : edits.entrySet()) {
            Integer i = firstIndex.get(e.getKey());
            if (i == null) continue;
            double pen = (e.getValue() + extra) * 2.2;
            for (int j = i; j < lower.length && lower[j].equals(e.getKey()); j++) {
                double s = dictScore(j) + userBonus(form[j], prev);
                if (s < 5.5) continue; // zu seltene Wörter nicht als Korrektur
                out.add(new Cand(form[j], s - pen));
            }
        }
    }

    // ------------------------------------------------------------------ Zusammengesetzte Wörter

    private static final String[] JOINS = {"", "s", "es", "n", "en", "e", "er"};

    /** Beste Form eines Wortes, wenn es bekannt ist (oder null). */
    private int curLang() {
        int best = 0;
        for (int l = 1; l < weight.length; l++) if (weight[l] > weight[best]) best = l;
        return best;
    }

    /** Beste Form eines Wortes der aktuellen Sprache (zusammengesetzte Wörter mischen keine Sprachen). */
    private String bestForm(String lw) {
        Integer i = firstIndex.get(lw);
        if (i == null) return null;
        String best = null;
        double bs = -1e9;
        int cl = curLang();
        for (int j = i; j < lower.length && lower[j].equals(lw); j++) {
            if (lang[j] != cl) continue;
            double sc = dictScore(j);
            if (sc > bs) {
                bs = sc;
                best = form[j];
            }
        }
        return bs >= 4.5 ? best : null;
    }

    private boolean nounForm(String lw) {
        Integer i = firstIndex.get(lw);
        if (i == null) return false;
        int cl = curLang();
        for (int j = i; j < lower.length && lower[j].equals(lw); j++) if (lang[j] == cl && Character.isUpperCase(form[j].charAt(0))) return true;
        return false;
    }

    /** Zerlegt ein unbekanntes Wort in bekannte Teile. Die Großschreibung kommt vom letzten Teil. */
    String compound(String lw) {
        String last = compoundTail(lw, 0);
        if (last == null) return null;
        return nounForm(last) ? Character.toUpperCase(lw.charAt(0)) + lw.substring(1) : lw;
    }

    /** Taugt als Teil eines zusammengesetzten Wortes (kurze Füllwörter wie "und" nicht). */
    private boolean partOk(String x) {
        return bestForm(x) != null && (x.length() >= 4 || nounForm(x));
    }

    /** Vorderer Teil: auch ohne End-e ("Schul-bus" von "Schule"). */
    private boolean headOk(String h) {
        return partOk(h) || (h.length() >= 3 && partOk(h + "e") && nounForm(h + "e"));
    }

    /** Gibt den letzten Teil zurück, wenn sich das ganze Wort in bekannte Teile zerlegen lässt. */
    private String compoundTail(String w, int depth) {
        if (depth > 3) return null;
        for (int cut = w.length() - 3; cut >= 3; cut--) {
            String tail = w.substring(cut);
            if (!partOk(tail)) continue;
            String head = w.substring(0, cut);
            for (String j : JOINS) {
                if (!head.endsWith(j) || head.length() - j.length() < 3) continue;
                String h = head.substring(0, head.length() - j.length());
                if (headOk(h) || compoundTail(h, depth + 1) != null) return tail;
            }
        }
        return null;
    }

    /** Zusammengesetztes Wort mit einem Tippfehler im letzten Teil ("rechtschreibfeler"). Gibt Wort und Kosten zurück. */
    private Object[] fuzzyCompound(String w) {
        Object[] bestR = null;
        for (int cut = w.length() - 3; cut >= 4; cut--) {
            String head = w.substring(0, cut), tail = w.substring(cut);
            if (partOk(tail)) continue; // der letzte Teil ist schon richtig
            if (!headOk(head) && compoundTail(head, 1) == null) continue;
            Map<String, Double> e = new HashMap<>();
            edits(tail, 0, false, e);
            for (Map.Entry<String, Double> x : e.entrySet()) {
                if (x.getValue() > 0.65 || x.getKey().length() < 3 || !partOk(x.getKey()) || !nounForm(x.getKey())) continue;
                double cost = x.getValue();
                if (bestR == null || cost < (Double) bestR[1]) {
                    String all = head + x.getKey();
                    bestR = new Object[]{nounForm(x.getKey()) ? Character.toUpperCase(all.charAt(0)) + all.substring(1) : all, cost};
                }
            }
        }
        return bestR;
    }

    private static List<Cand> dedupe(List<Cand> in, int max) {
        List<Cand> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Cand c : in) {
            if (seen.add(c.word)) out.add(c);
            if (out.size() >= max) break;
        }
        return out;
    }

    private int lowerBound(String key) {
        int lo = 0, hi = lower.length;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (lower[mid].compareTo(key) < 0) lo = mid + 1;
            else hi = mid;
        }
        return lo;
    }

    /** Groß-/Kleinschreibung des Getippten übernehmen ("Hau" -> "Haus", "HAU" -> "HAUS"). */
    static String applyCase(String typed, String word) {
        if (typed.isEmpty() || word.isEmpty()) return word;
        if (typed.length() >= 2 && typed.equals(typed.toUpperCase(LOC)) && !typed.equals(typed.toLowerCase(LOC)))
            return word.toUpperCase(LOC);
        if (Character.isUpperCase(typed.charAt(0)) && !Character.isUpperCase(word.charAt(0)))
            return Character.toUpperCase(word.charAt(0)) + word.substring(1);
        return word;
    }

    /** Wahrscheinlichste nächste Wörter nach dem vorigen Wort (aus dem Gelernten). */
    public synchronized List<String> nextWords(String prev, int max) {
        List<String> out = new ArrayList<>();
        if (prev == null || prev.isEmpty()) return out;
        Map<String, Integer> m = bigrams.get(prev.toLowerCase(LOC));
        if (m == null) return out;
        List<Map.Entry<String, Integer>> l = new ArrayList<>(m.entrySet());
        Collections.sort(l, (a, b) -> b.getValue() - a.getValue());
        for (Map.Entry<String, Integer> e : l) {
            out.add(e.getKey());
            if (out.size() >= max) break;
        }
        return out;
    }

    /** Satz weiterschreiben: die wahrscheinlichste Wortkette nach dem vorigen Wort. */
    public synchronized String phrase(String prev, int words) {
        StringBuilder sb = new StringBuilder();
        String p = prev;
        Set<String> used = new HashSet<>();
        for (int i = 0; i < words; i++) {
            if (p == null) break;
            Map<String, Integer> m = bigrams.get(p.toLowerCase(LOC));
            if (m == null) break;
            String best = null;
            int bc = 1;
            for (Map.Entry<String, Integer> e : m.entrySet()) {
                if (e.getValue() > bc && !used.contains(e.getKey())) {
                    bc = e.getValue();
                    best = e.getKey();
                }
            }
            if (best == null) break;
            used.add(best);
            if (sb.length() > 0) sb.append(' ');
            sb.append(best);
            p = best;
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ Wischen zum Schreiben

    /** keys = Buchstaben, über die der Finger gewischt ist (in Reihenfolge, ohne direkte Wiederholungen). */
    public synchronized List<String> swipe(String keys, String prev, int max) {
        List<Cand> out = new ArrayList<>();
        if (keys.length() < 2) return new ArrayList<>();
        char first = keys.charAt(0), last = keys.charAt(keys.length() - 1);
        int lo = lowerBound(String.valueOf(first));
        for (int i = lo; i < lower.length && lower[i].charAt(0) == first; i++) {
            String w = lower[i];
            if (w.length() < 2 || w.indexOf('-') >= 0 || w.charAt(w.length() - 1) != last) continue;
            if (!subsequence(w, keys)) continue;
            double s = dictScore(i) + userBonus(form[i], prev);
            s -= 0.08 * Math.abs(keys.length() - 2.0 * w.length());
            out.add(new Cand(form[i], s));
        }
        for (Map.Entry<String, Integer> e : userWords.entrySet()) {
            String w = e.getKey().toLowerCase(LOC);
            if (e.getValue() >= 2 && w.length() >= 2 && w.charAt(0) == first && w.charAt(w.length() - 1) == last && subsequence(w, keys))
                out.add(new Cand(e.getKey(), 8 + userBonus(e.getKey(), prev)));
        }
        Collections.sort(out, (a, b) -> Double.compare(b.score, a.score));
        List<String> r = new ArrayList<>();
        for (Cand c : dedupe(out, max)) if (c.score >= out.get(0).score - 3.5) r.add(c.word);
        return r;
    }

    private static boolean subsequence(String word, String path) {
        int p = 0;
        char prev = 0;
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (c == prev) continue; // Doppelbuchstaben ("ll") liegen auf derselben Taste
            prev = c;
            while (p < path.length() && path.charAt(p) != c) p++;
            if (p >= path.length()) return false;
            p++;
        }
        return true;
    }

    // ------------------------------------------------------------------ Lernen

    public synchronized void learn(String word, String prev, boolean explicit) {
        if (word == null || word.isEmpty() || word.length() > 30) return;
        if (!Character.isLetter(word.charAt(0))) return;
        String lw = word.toLowerCase(LOC);
        Integer fi = firstIndex.get(lw);
        if (fi != null && codes.length > 1) {
            boolean[] in = new boolean[codes.length];
            int count = 0;
            for (int j = fi; j < lower.length && lower[j].equals(lw); j++) {
                if (lang[j] < in.length && !in[lang[j]]) {
                    in[lang[j]] = true;
                    count++;
                }
            }
            if (count > 0 && count < codes.length) {
                for (int l = 0; l < codes.length; l++) if (in[l]) weight[l] += 0.12 / count;
                normalize();
            }
        }
        Integer c = userWords.get(word);
        userWords.put(word, (c == null ? 0 : c) + (explicit ? 2 : 1));
        if (prev != null && !prev.isEmpty() && Character.isLetter(prev.charAt(0))) {
            String lp = prev.toLowerCase(LOC);
            Map<String, Integer> m = bigrams.get(lp);
            if (m == null) {
                m = new HashMap<>();
                bigrams.put(lp, m);
            }
            Integer b = m.get(word);
            m.put(word, (b == null ? 0 : b) + 1);
        }
        dirty = true;
        corrCache.clear();
        resultCache.clear();
    }

    /** Ein Wort wieder vergessen (z.B. nach einer rückgängig gemachten Korrektur). */
    public synchronized void unlearn(String word) {
        Integer c = userWords.get(word);
        if (c == null) return;
        if (c <= 1) userWords.remove(word);
        else userWords.put(word, c - 1);
        dirty = true;
    }

    public synchronized String languageName() {
        return Sprachen.name(currentLanguage());
    }

    public synchronized int learnedCount() {
        return userWords.size();
    }

    public synchronized void clearLearned() {
        userWords.clear();
        bigrams.clear();
        dirty = true;
    }

    public synchronized void loadLearned(File f) {
        userWords.clear();
        bigrams.clear();
        if (!f.exists()) return;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] p = line.split("\t");
                try {
                    if (p.length == 3 && p[0].equals("U")) userWords.put(p[1], Integer.parseInt(p[2]));
                    else if (p.length == 4 && p[0].equals("B")) {
                        Map<String, Integer> m = bigrams.get(p[1]);
                        if (m == null) {
                            m = new HashMap<>();
                            bigrams.put(p[1], m);
                        }
                        m.put(p[2], Integer.parseInt(p[3]));
                    } else if (p.length == 3 && p[0].equals("W")) {
                        for (int l = 0; l < codes.length; l++) if (codes[l].equals(p[1])) weight[l] = Double.parseDouble(p[2]);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        } catch (IOException ignored) {
        }
    }

    public synchronized void saveLearned(File f) {
        if (!dirty) return;
        File tmp = new File(f.getPath() + ".tmp");
        try (Writer w = new OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8)) {
            for (int l = 0; l < codes.length; l++) w.write("W\t" + codes[l] + "\t" + weight[l] + "\n");
            for (Map.Entry<String, Integer> e : userWords.entrySet()) w.write("U\t" + e.getKey() + "\t" + e.getValue() + "\n");
            for (Map.Entry<String, Map<String, Integer>> e : bigrams.entrySet())
                for (Map.Entry<String, Integer> b : e.getValue().entrySet())
                    w.write("B\t" + e.getKey() + "\t" + b.getKey() + "\t" + b.getValue() + "\n");
        } catch (IOException e) {
            return;
        }
        if (tmp.renameTo(f)) dirty = false;
    }

    /** Nur für Tests. */
    String[] debugSlots(String typed, String prev) {
        return Arrays.copyOf(suggest(typed, prev).slots, 3);
    }
}

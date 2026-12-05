package com.hufung.mathkeyboard;

import android.app.Activity;
import android.content.res.AssetManager;
import android.os.Bundle;
import android.util.Log;

import org.vosk.Model;
import org.vosk.Recognizer;

import java.io.File;
import java.io.FileWriter;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

/** Runs the full on-device pipeline headlessly and writes a report file. */
public final class SelfTestActivity extends Activity {

    private static final String TAG = "MATHKEY-SELFTEST";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final StringBuilder report = new StringBuilder();
        new Thread(new Runnable() {
            @Override public void run() {
                Model model = null;
                Recognizer rec = null;
                try {
                    line(report, "START package=" + getPackageName());
                    File dir = new File(getFilesDir(), "vosk-model");
                    AssetManager am = getAssets();
                    List<String> all = new ArrayList<String>();
                    collectAssets(am, "model", "", all);
                    for (String rel : all) {
                        File f = new File(dir, rel);
                        File parent = f.getParentFile();
                        if (parent != null) parent.mkdirs();
                        InputStream in = am.open("model/" + rel);
                        OutputStream out = new java.io.FileOutputStream(f);
                        byte[] buf = new byte[16384];
                        int n;
                        long total = 0;
                        while ((n = in.read(buf)) > 0) { out.write(buf, 0, n); total += n; }
                        in.close();
                        out.close();
                        line(report, "ASSET " + rel + " " + total + " bytes");
                    }
                    line(report, "EXTRACT OK (" + all.size() + " files)");
                    org.vosk.LibVosk.setLogLevel(org.vosk.LogLevel.DEBUG);
                    model = new Model(dir.getAbsolutePath());
                    line(report, "MODEL LOAD OK");
                    rec = new Recognizer(model, 16000);
                    rec.setPartialWords(true);
                    line(report, "RECOGNIZER OK");
                    short[] silence = new short[16000];
                    boolean inPhrase = rec.acceptWaveForm(silence, silence.length);
                    line(report, "WAVEFORM ACCEPTED inPhrase=" + inPhrase);
                    line(report, "PARTIAL " + safe(rec.getPartialResult()));
                    line(report, "FINAL " + safe(rec.getFinalResult()));
                    rec.close();
                    rec = null;
                    model.close();
                    model = null;
                    Grammar.Result g = Grammar.check("i is recieve teh adress  , he are wrong");
                    line(report, "GRAMMAR " + g.corrected + " fixes=" + g.issues.size());
                    line(report, "RESULT PASS");
                } catch (Throwable e) {
                    line(report, "FAIL " + e.getClass().getName() + ": " + e.getMessage());
                    Log.e(TAG, "failure", e);
                } finally {
                    try { if (rec != null) rec.close(); } catch (Throwable ignored) {}
                    try { if (model != null) model.close(); } catch (Throwable ignored) {}
                    String text = report.toString();
                    Log.i(TAG, text);
                    try {
                        File out = new File(getExternalFilesDir(null), "selftest.txt");
                        FileWriter w = new FileWriter(out);
                        w.write(text);
                        w.close();
                        Log.i(TAG, "REPORT " + out.getAbsolutePath());
                    } catch (Throwable e) {
                        Log.e(TAG, "report write failed", e);
                    }
                }
            }
        }, "selftest").start();
    }

    private static void collectAssets(AssetManager am, String folder, String prefix,
                                      List<String> out) throws Exception {
        String[] children = am.list(folder);
        if (children == null) return;
        for (String child : children) {
            String rel = prefix.isEmpty() ? child : prefix + "/" + child;
            String path = folder + "/" + child;
            String[] nested = am.list(path);
            if (nested != null && nested.length > 0) {
                collectAssets(am, path, rel, out);
            } else {
                out.add(rel);
            }
        }
    }

    private static String safe(String s) {
        return s == null ? "null" : s.replace("\n", " ");
    }

    private static void line(StringBuilder b, String s) {
        b.append(s).append('\n');
        Log.i(TAG, s);
    }
}

package com.hufung.mathkeyboard;

import android.content.Context;
import android.content.Intent;
import android.inputmethodservice.InputMethodService;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.InputConnection;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public final class MathKeyboard extends InputMethodService
        implements SpeechEngine.Callback {

    private static final String[][] MATH_LAYOUT = {
        {"x", "y", "z", "a", "b", "c", "f", "g", "(", ")"},
        {"sin", "cos", "tan", "log", "ln", "e", "π", "θ", "[", "]"},
        {"^", "√", "∫", "∑", "∞", "≠", "≤", "≥", "±", "×"},
        {"7", "8", "9", "÷", "d", "n", "k", "m", "Δ", "∂"},
        {"4", "5", "6", "−", "α", "β", "γ", "λ", "μ", "σ"},
        {"1", "2", "3", "+", "=", "<", ">", "%", "′", "″"}
    };

    private static final String[][] ENGLISH_LAYOUT = {
        {"q", "w", "e", "r", "t", "y", "u", "i", "o", "p"},
        {"a", "s", "d", "f", "g", "h", "j", "k", "l", "'"},
        {"⇧", "z", "x", "c", "v", "b", "n", "m", ",", "."},
        {"1", "2", "3", "4", "5", "6", "7", "8", "9", "0"},
        {"!", "?", "(", ")", "-", "+", "=", "/", ":", ";"},
        {"⌫", "␣", "@", "#", "$", "&", "*", "\"", "\n", "⇥"}
    };

    private View keyboard;
    private GridLayout grid;
    private LinearLayout suggestionBar;
    private TextView status;
    private LinearLayout grammarBar;
    private TextView grammarText;
    private Button layoutBtn;
    private Button micBtn;
    private SpeechEngine speech;
    private boolean mathMode = true;
    private boolean shift;
    private String lastText = "";
    private Grammar.Result pendingGrammar;
    private String lastSpoken = "";

    @Override
    public View onCreateInputView() {
        keyboard = getLayoutInflater().inflate(R.layout.keyboard, null);
        grid = (GridLayout) keyboard.findViewById(R.id.kb_grid);
        suggestionBar = (LinearLayout) keyboard.findViewById(R.id.kb_suggestions);
        status = (TextView) keyboard.findViewById(R.id.kb_status);
        grammarBar = (LinearLayout) keyboard.findViewById(R.id.kb_grammar_bar);
        grammarText = (TextView) keyboard.findViewById(R.id.kb_grammar_text);
        layoutBtn = (Button) keyboard.findViewById(R.id.btn_layout);
        micBtn = (Button) keyboard.findViewById(R.id.btn_mic);

        layoutBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleLayout(); }
        });
        micBtn.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { toggleMic(); }
        });
        ((Button) keyboard.findViewById(R.id.btn_grammar)).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { checkClipboardGrammar(); }
        });
        ((Button) keyboard.findViewById(R.id.btn_apply)).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { applyGrammar(); }
        });
        ((Button) keyboard.findViewById(R.id.btn_dismiss)).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hideGrammar(); }
        });

        speech = new SpeechEngine(this, this);
        buildKeys();
        speech.loadModel();
        status.setText("Math layout · loading speech");
        return keyboard;
    }

    private void toggleLayout() {
        mathMode = !mathMode;
        shift = false;
        buildKeys();
        layoutBtn.setText(mathMode ? "MATH" : "EN");
        status.setText(mathMode ? "Math layout" : "English layout");
    }

    private void buildKeys() {
        grid.removeAllViews();
        String[][] rows = mathMode ? MATH_LAYOUT : ENGLISH_LAYOUT;
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length; c++) {
                final String label = rows[r][c];
                grid.addView(makeKey(label));
            }
        }
        if (mathMode) {
            grid.addView(makeKey("⌫"));
            grid.addView(makeKey("␣"));
            grid.addView(makeKey("."));
            grid.addView(makeKey(","));
            grid.addView(makeKey("\n"));
        }
    }

    private Button makeKey(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(label.length() > 2 ? 11 : 16);
        b.setTextColor(getResources().getColor(R.color.kb_text));
        b.setBackgroundColor(getResources().getColor(R.color.kb_key));
        b.setMinimumHeight(0);
        GridLayout.LayoutParams p = new GridLayout.LayoutParams();
        p.width = 0;
        p.height = 0;
        p.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        p.rowSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
        p.setMargins(2, 2, 2, 2);
        b.setLayoutParams(p);
        final String value = label;
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { onKey(value); }
        });
        return b;
    }

    private void onKey(String key) {
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        if ("⌫".equals(key)) {
            ic.deleteSurroundingText(1, 0);
        } else if ("⇥".equals(key)) {
            ic.commitText("    ", 1);
        } else if ("␣".equals(key)) {
            ic.commitText(" ", 1);
        } else if ("\n".equals(key)) {
            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER));
            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER));
        } else if ("⇧".equals(key)) {
            shift = !shift;
            status.setText(shift ? "Shift on" : (mathMode ? "Math layout" : "English layout"));
        } else {
            String out = key;
            if ("x".equals(key) || "y".equals(key) || "z".equals(key)) {
                out = "√x".equals(key) ? key : key;
            }
            if (shift && !mathMode) out = key.toUpperCase();
            ic.commitText(out, 1);
            if (shift) shift = false;
        }
    }

    private boolean micPermissionPending;

    private void toggleMic() {
        if (speech == null) return;
        if (speech.isRecording()) {
            speech.stop();
            micBtn.setText("MIC");
        } else if (checkSelfPermission("android.permission.RECORD_AUDIO")
                != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            showPermissionDialog();
        } else if (speech.start()) {
            micBtn.setText("STOP");
        }
    }

    private void showPermissionDialog() {
        micPermissionPending = true;
        android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(this);
        b.setTitle("Microphone access");
        b.setMessage("MathKey needs mic access for offline speech-to-text.");
        b.setPositiveButton("Grant", new android.content.DialogInterface.OnClickListener() {
            @Override public void onClick(android.content.DialogInterface d, int w) {
                Intent i = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                i.setData(android.net.Uri.parse("package:" + getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(i);
            }
        });
        b.setNegativeButton("Cancel", null);
        android.app.AlertDialog d = b.create();
        d.getWindow().setType(android.view.WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY);
        d.show();
    }

    public void onRequestPermissionsResult(int code, String[] perms, int[] granted) {
        if (code == 100 && granted.length > 0 && granted[0] == 0 && speech.start()) {
            micBtn.setText("STOP");
        }
    }

    @Override public void onState(String state) {
        if (status != null) status.setText(state);
    }

    @Override public void onPartial(String text) {
        if (status != null) status.setText("… " + text);
    }

    @Override public void onResult(String text) {
        lastSpoken = text;
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) ic.commitText(text + " ", 1);
        if (status != null) status.setText("Heard: " + text);
    }

    @Override public void onGrammar(Grammar.Result result) {
        showGrammar(result);
    }

    @Override public void onError(String message) {
        if (status != null) status.setText(message);
    }

    private void checkClipboardGrammar() {
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager)
                    getSystemService(android.content.Context.CLIPBOARD_SERVICE);
            android.content.ClipData clip = cm.getPrimaryClip();
            String text = "";
            if (clip != null && clip.getItemCount() > 0) {
                CharSequence cs = clip.getItemAt(0).getText();
                if (cs != null) text = cs.toString();
            }
            if (text.trim().isEmpty()) {
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) {
                    CharSequence before = ic.getTextBeforeCursor(500, 0);
                    if (before != null) text = before.toString();
                }
            }
            if (text.trim().isEmpty()) {
                status.setText("Copy text first, or speak");
                return;
            }
            showGrammar(Grammar.check(text));
        } catch (Exception e) {
            status.setText("Grammar: " + e.getMessage());
        }
    }

    private void showGrammar(Grammar.Result result) {
        pendingGrammar = result;
        if (result.issues.isEmpty()) {
            grammarText.setText("Grammar OK ✓");
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < result.issues.size() && i < 3; i++) {
                if (i > 0) sb.append(" · ");
                sb.append(result.issues.get(i).label);
            }
            if (result.issues.size() > 3) sb.append(" +").append(result.issues.size() - 3);
            grammarText.setText(sb.toString());
        }
        grammarBar.setVisibility(View.VISIBLE);
    }

    private void hideGrammar() {
        grammarBar.setVisibility(View.GONE);
        pendingGrammar = null;
    }

    private void applyGrammar() {
        if (pendingGrammar == null) return;
        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            String current = lastSpoken;
            if (current.isEmpty()) {
                CharSequence before = ic.getTextBeforeCursor(400, 0);
                current = before == null ? "" : before.toString();
            }
            if (!current.isEmpty()) ic.deleteSurroundingText(current.length(), 0);
            ic.commitText(pendingGrammar.corrected, 1);
            status.setText("Grammar applied");
        }
        hideGrammar();
    }
}

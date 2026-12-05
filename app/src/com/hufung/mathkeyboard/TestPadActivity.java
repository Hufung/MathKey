package com.hufung.mathkeyboard;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

/** Manual test pad: focus the field, keyboard appears, tap keys / mic / grammar. */
public final class TestPadActivity extends Activity implements SpeechEngine.Callback {

    private EditText field;
    private TextView log;
    private SpeechEngine speech;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        android.widget.LinearLayout root = new android.widget.LinearLayout(this);
        root.setOrientation(android.widget.LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFF161922);

        field = new EditText(this);
        field.setHint("Tap here, then use MathKey");
        field.setTextColor(0xFFF0F3F9);
        field.setHintTextColor(0xFF8C94A8);
        field.setTextSize(16);
        root.addView(field, new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT, 120));

        log = new TextView(this);
        log.setTextColor(0xFF9ECE6A);
        log.setTextSize(12);
        log.setText("Test pad ready");
        root.addView(log, new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT));

        Button testGrammar = new Button(this);
        testGrammar.setText("RUN GRAMMAR SELF-TEST");
        testGrammar.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Grammar.Result r = Grammar.check("i recieve teh adress , he are wrong");
                log.setText("Grammar: " + r.corrected + " [" + r.issues.size() + " fixes]");
            }
        });
        root.addView(testGrammar);

        Button mic = new Button(this);
        mic.setText("TEST MIC");
        mic.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (speech == null) {
                    speech = new SpeechEngine(TestPadActivity.this, TestPadActivity.this);
                    speech.loadModel();
                    log.setText("Loading model…");
                } else if (speech.isRecording()) {
                    speech.stop();
                } else {
                    speech.start();
                }
            }
        });
        root.addView(mic);

        setContentView(root);
        field.requestFocus();
    }

    @Override public void onState(String s) { log.setText("State: " + s); }
    @Override public void onPartial(String s) { log.setText("Partial: " + s); }
    @Override public void onResult(String s) { field.setText(s); log.setText("Result: " + s); }
    @Override public void onGrammar(Grammar.Result r) {
        log.setText("Grammar fixes: " + r.issues.size() + " → " + r.corrected);
    }
    @Override public void onError(String s) { log.setText("Error: " + s); }
}

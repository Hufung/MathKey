package com.hufung.mathkeyboard;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

public final class SetupActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.setup);
        Button enable = (Button) findViewById(R.id.btn_enable_ime);
        Button english = (Button) findViewById(R.id.btn_switch_english);
        Button system = (Button) findViewById(R.id.btn_system_settings);
        TextView help = (TextView) findViewById(R.id.setup_help);

        enable.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
            }
        });
        english.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SUBTYPE_SETTINGS));
            }
        });
        system.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            }
        });
        help.setText("1. Tap ENABLE KEYBOARD, switch on MathKey.\n"
                + "2. Tap CHOOSE INPUT METHOD, select MathKey.\n"
                + "3. Open any text box (Notes, browser, WhatsApp).\n"
                + "4. Tap the mic key and speak. Grammar fix is offline.");
    }
}

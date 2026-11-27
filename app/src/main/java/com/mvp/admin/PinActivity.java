package com.mvp.admin;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;

/**
 * App lock screen.
 * - Pehli baar: naya 4-digit PIN set karo (do baar type karke).
 * - Uske baad: har baar PIN maangta hai.
 * PIN prefs mein save hota hai ("pin"). Badalna MainActivity ke menu se.
 */
public class PinActivity extends AppCompatActivity {

    private SharedPreferences prefs;
    private boolean setupMode = false;
    private String firstPin = "";

    private TextView tvTitle, tvHint;
    private TextInputEditText etPin;
    private Button btnOk;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_pin);

        prefs = getSharedPreferences("mvp_admin", MODE_PRIVATE);
        setupMode = !prefs.contains("pin");

        tvTitle = findViewById(R.id.tvPinTitle);
        tvHint = findViewById(R.id.tvPinHint);
        etPin = findViewById(R.id.etPin);
        btnOk = findViewById(R.id.btnPinOk);

        if (setupMode) {
            tvTitle.setText("🔐 Naya PIN Set Karein");
            tvHint.setText("4-digit PIN set karein (admin app lock ke liye)");
        } else {
            tvTitle.setText("🔐 App Locked");
            tvHint.setText("PIN daal kar app kholen");
        }
        etPin.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);

        btnOk.setOnClickListener(v -> onOk());
    }

    private void onOk() {
        String pin = etPin.getText() == null ? "" : etPin.getText().toString().trim();
        if (pin.length() < 4) {
            tvHint.setText("PIN kam se kam 4 digits ka hona chahiye");
            return;
        }
        if (setupMode) {
            if (firstPin.isEmpty()) {
                firstPin = pin;
                etPin.setText("");
                tvHint.setText("Ab PIN dobara type karein (confirm)");
                return;
            }
            if (!firstPin.equals(pin)) {
                firstPin = "";
                etPin.setText("");
                tvHint.setText("❌ PIN match nahi hua — dobara shuru karein");
                return;
            }
            prefs.edit().putString("pin", pin).apply();
            goMain();
        } else {
            if (pin.equals(prefs.getString("pin", ""))) {
                goMain();
            } else {
                etPin.setText("");
                tvHint.setText("❌ Galat PIN");
            }
        }
    }

    private void goMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}

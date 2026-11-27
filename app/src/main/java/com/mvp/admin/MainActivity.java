package com.mvp.admin;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Mvp Admin — Main dashboard.
 * Tabs: Keys / Devices / Logs
 */
public class MainActivity extends AppCompatActivity implements KeyAdapter.Listener {

    // UI
    private TextView tvTotal, tvActive, tvExpired, tvDevices;
    private Button tabKeys, tabDevices, tabLogs;
    private LinearLayout panelKeys, panelDevices, panelLogs;
    private ListView lvKeys, lvDevices;
    private Spinner spKeySelect;
    private TextView tvLogsResult;
    private MaterialButton btnCheckLogs;

    // Data
    private final List<KeyItem> keys = new ArrayList<>();
    private final Map<String, List<String>> devices = new LinkedHashMap<>();
    private KeyAdapter keyAdapter;
    private DeviceAdapter deviceAdapter;
    private SharedPreferences prefs;

    // ---------------------------------------------------------------
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences("mvp_admin", MODE_PRIVATE);

        // Saved API secret (menu → "🔑 API Secret") load karo, agar set hai toh.
        String savedSecret = prefs.getString("hash_secret", null);
        if (savedSecret != null && savedSecret.length() > 0) {
            Config.setSecret(savedSecret);
        }

        tvTotal = findViewById(R.id.tvTotal);
        tvActive = findViewById(R.id.tvActive);
        tvExpired = findViewById(R.id.tvExpired);
        tvDevices = findViewById(R.id.tvDevices);

        tabKeys = findViewById(R.id.tabKeys);
        tabDevices = findViewById(R.id.tabDevices);
        tabLogs = findViewById(R.id.tabLogs);

        panelKeys = findViewById(R.id.panelKeys);
        panelDevices = findViewById(R.id.panelDevices);
        panelLogs = findViewById(R.id.panelLogs);

        lvKeys = findViewById(R.id.lvKeys);
        lvDevices = findViewById(R.id.lvDevices);
        spKeySelect = findViewById(R.id.spKeySelect);
        tvLogsResult = findViewById(R.id.tvLogsResult);
        btnCheckLogs = findViewById(R.id.btnCheckLogs);

        findViewById(R.id.btnRefresh).setOnClickListener(v -> refreshAll());
        findViewById(R.id.btnAdd).setOnClickListener(v -> showCreateDialog());

        tabKeys.setOnClickListener(v -> showTab(0));
        tabDevices.setOnClickListener(v -> { showTab(1); });
        tabLogs.setOnClickListener(v -> { showTab(2); });

        keyAdapter = new KeyAdapter(this, keys, this);
        lvKeys.setAdapter(keyAdapter);

        deviceAdapter = new DeviceAdapter(this, device -> removeDevice(device));
        lvDevices.setAdapter(deviceAdapter);

        spKeySelect.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> p, View v, int pos, long id) { showSelectedDevices(); }
            @Override public void onNothingSelected(android.widget.AdapterView<?> p) { }
        });

        btnCheckLogs.setOnClickListener(v -> checkLogs());

        showTab(0);
        refreshAll();
    }

    // ---------------------------------------------------------------
    // Tabs
    private void showTab(int idx) {
        panelKeys.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
        panelDevices.setVisibility(idx == 1 ? View.VISIBLE : View.GONE);
        panelLogs.setVisibility(idx == 2 ? View.VISIBLE : View.GONE);
        tabKeys.setBackgroundColor(ContextCompat.getColor(this, idx == 0 ? R.color.card : R.color.background));
        tabDevices.setBackgroundColor(ContextCompat.getColor(this, idx == 1 ? R.color.card : R.color.background));
        tabLogs.setBackgroundColor(ContextCompat.getColor(this, idx == 2 ? R.color.card : R.color.background));
    }

    // ---------------------------------------------------------------
    // Loaders
    private void refreshAll() {
        loadKeys();
        loadDevices();
    }

    private void loadKeys() {
        ApiClient.call(Config.API_LOGIN, "root", null, null, (res, err) -> {
            if (err != null || res == null) {
                toast("Keys load fail: " + (err == null ? "null" : err));
                return;
            }
            keys.clear();
            try {
                JSONObject tree = nest(res);
                JSONObject login = tree.optJSONObject("LOGIN");
                JSONObject keyNode = login != null ? login.optJSONObject("KEY") : null;
                if (keyNode != null) {
                    Iterator<String> it = keyNode.keys();
                    while (it.hasNext()) {
                        String k = it.next();
                        JSONObject f = keyNode.optJSONObject(k);
                        if (f == null) continue;
                        KeyItem item = new KeyItem();
                        item.key = k;
                        item.status = f.optString("Status", "");
                        try { item.validityMs = Long.parseLong(f.optString("Validity", "0")); } catch (Exception ignored) {}
                        item.deviceLimit = f.optString("DeviceLimit", "1");
                        item.gun = "true".equalsIgnoreCase(f.optString("IsGunHolo"));
                        item.ch = "true".equalsIgnoreCase(f.optString("IsCharHolo"));
                        item.vip = "true".equalsIgnoreCase(f.optString("IsVip"));
                        item.createBy = f.optString("CreateBy", "");
                        item.expired = item.validityMs > 0 && item.validityMs < TimeUtil.nowMs();
                        item.expiryDate = TimeUtil.formatMs(item.validityMs);
                        item.daysLeft = item.expired ? 0 : (int) ((item.validityMs - TimeUtil.nowMs()) / 86400000L);
                        keys.add(item);
                    }
                }
            } catch (Exception e) {
                toast("Parse error: " + e.getMessage());
            }
            Collections.sort(keys, (a, b) -> {
                if (a.expired != b.expired) return a.expired ? 1 : -1;
                return a.key.compareTo(b.key);
            });
            renderStats();
            keyAdapter.notifyDataSetChanged();
        });
    }

    private void loadDevices() {
        ApiClient.call(Config.API_DEVICES, "root", null, null, (res, err) -> {
            if (err != null || res == null) return;
            devices.clear();
            try {
                JSONObject tree = nest(res);
                JSONObject all = tree.optJSONObject("ALLDEV");
                if (all != null) {
                    Iterator<String> it = all.keys();
                    while (it.hasNext()) {
                        String k = it.next();
                        JSONObject d = all.optJSONObject(k);
                        List<String> list = new ArrayList<>();
                        if (d != null) {
                            Iterator<String> dIt = d.keys();
                            while (dIt.hasNext()) list.add(dIt.next());
                        }
                        Collections.sort(list);
                        devices.put(k, list);
                    }
                }
            } catch (Exception ignored) {}

            List<String> withDev = new ArrayList<>(devices.keySet());
            Collections.sort(withDev);
            ArrayAdapter<String> ad = new ArrayAdapter<>(this,
                    android.R.layout.simple_spinner_item, withDev);
            ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spKeySelect.setAdapter(ad);

            int total = 0;
            for (List<String> l : devices.values()) total += l.size();
            tvDevices.setText(String.valueOf(total));
            showSelectedDevices();
        });
    }

    private void checkLogs() {
        tvLogsResult.setText("Checking...");
        ApiClient.call(Config.API_LOGS, "count", null, null, (res, err) -> {
            if (err != null || res == null) {
                tvLogsResult.setText("Error: " + (err == null ? "null" : err));
                return;
            }
            tvLogsResult.setText("UserLogs entries: " + res.optString("RootCount", "0"));
        });
    }

    /** {"A/B/C": val} flat JSON ko nested JSON banata hai. */
    private JSONObject nest(JSONObject flat) throws Exception {
        JSONObject root = new JSONObject();
        Iterator<String> it = flat.keys();
        while (it.hasNext()) {
            String path = it.next();
            String val = flat.optString(path);
            String[] parts = path.split("/");
            JSONObject node = root;
            for (int i = 0; i < parts.length - 1; i++) {
                JSONObject next = node.optJSONObject(parts[i]);
                if (next == null) {
                    next = new JSONObject();
                    node.put(parts[i], next);
                }
                node = next;
            }
            node.put(parts[parts.length - 1], val);
        }
        return root;
    }

    private void renderStats() {
        int active = 0, expired = 0;
        for (KeyItem k : keys) {
            if (k.expired) expired++; else active++;
        }
        tvTotal.setText(String.valueOf(keys.size()));
        tvActive.setText(String.valueOf(active));
        tvExpired.setText(String.valueOf(expired));
    }

    // ---------------------------------------------------------------
    // Devices
    private void showSelectedDevices() {
        Object sel = spKeySelect.getSelectedItem();
        if (sel == null) { deviceAdapter.setData(null); return; }
        deviceAdapter.setData(devices.get(sel.toString()));
    }

    private void removeDevice(String dev) {
        Object sel = spKeySelect.getSelectedItem();
        if (sel == null) return;
        String key = sel.toString();
        new AlertDialog.Builder(this)
                .setTitle("Device remove?")
                .setMessage("Key " + key + " se device " + dev + " hata di jayegi.")
                .setPositiveButton("Remove", (d, w) ->
                        ApiClient.call(Config.API_DEVICES, "delete", "ALLDEV/" + key + "/" + dev, null,
                                (r, e) -> {
                                    toast("Device remove: " + dev);
                                    loadDevices();
                                }))
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ---------------------------------------------------------------
    // KeyAdapter.Listener
    @Override
    public void onCopy(String key) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("key", key));
        toast("Copied: " + key);
    }

    @Override
    public void onExtend(String key, int days) {
        ApiClient.call(Config.API_LOGIN, "get", "LOGIN/KEY/" + key, null, (res, err) -> {
            if (err != null || res == null) { toast("Key nahi mili: " + key); return; }
            long old = 0;
            try { old = Long.parseLong(res.optString("Validity", "0")); } catch (Exception ignored) {}
            long newVal = Math.max(old, System.currentTimeMillis()) + days * 86400000L;
            try {
                res.put("Validity", String.valueOf(newVal));
                ApiClient.call(Config.API_LOGIN, "put", "LOGIN/KEY/" + key, res, (r2, e2) -> {
                    if (e2 == null) {
                        toast(key + " → valid till " + TimeUtil.formatMs(newVal));
                        refreshAll();
                    } else toast("Fail: " + e2);
                });
            } catch (Exception e) { toast("Error: " + e.getMessage()); }
        });
    }

    @Override
    public void onToggle(String key, String currentStatus) {
        final String newStatus = "active".equalsIgnoreCase(currentStatus) ? "inactive" : "active";
        ApiClient.call(Config.API_LOGIN, "get", "LOGIN/KEY/" + key, null, (res, err) -> {
            if (err != null || res == null) return;
            try {
                res.put("Status", newStatus);
                ApiClient.call(Config.API_LOGIN, "put", "LOGIN/KEY/" + key, res, (r2, e2) -> {
                    if (e2 == null) { toast(key + " → " + newStatus); refreshAll(); }
                    else toast("Fail: " + e2);
                });
            } catch (Exception e) { toast("Error: " + e.getMessage()); }
        });
    }

    @Override
    public void onDelete(String key) {
        new AlertDialog.Builder(this)
                .setTitle("Key delete karein?")
                .setMessage("Key " + key + " hamesha ke liye delete ho jayegi (LOGIN/KEY + ALLKEYS + devices). Wapas nahi aayegi!")
                .setPositiveButton("Delete", (d, w) ->
                        ApiClient.call(Config.API_LOGIN, "delete", "LOGIN/KEY/" + key, null, (r1, e1) ->
                                ApiClient.call(Config.API_ALLKEYS, "delete", "ALLKEYS/" + key, null, (r2, e2) ->
                                        ApiClient.call(Config.API_DEVICES, "delete", "ALLDEV/" + key, null, (r3, e3) -> {
                                            toast("Key delete: " + key);
                                            refreshAll();
                                        }))))
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ---------------------------------------------------------------
    // Create key
    private void showCreateDialog() {
        View v = getLayoutInflater().inflate(R.layout.dialog_create_key, null);
        TextInputEditText etKey = v.findViewById(R.id.etKey);
        TextInputEditText etDays = v.findViewById(R.id.etDays);
        TextInputEditText etLimit = v.findViewById(R.id.etLimit);
        SwitchMaterial swVip = v.findViewById(R.id.swVip);
        SwitchMaterial swGun = v.findViewById(R.id.swGun);
        SwitchMaterial swChar = v.findViewById(R.id.swChar);

        new AlertDialog.Builder(this)
                .setTitle("➕ Naya Key Generate")
                .setView(v)
                .setPositiveButton("Generate", (d, w) -> {
                    String key = etKey.getText() == null ? "" : etKey.getText().toString().trim().toUpperCase();
                    if (key.isEmpty()) key = randomKey();
                    final String finalKey = key;
                    if (!finalKey.matches("[A-Z0-9]{4,20}")) {
                        toast("Key sirf A-Z/0-9 (4-20 chars) ho sakti hai");
                        return;
                    }
                    int days = parseInt(etDays, 30);
                    int limit = parseInt(etLimit, 1);
                    long validity = System.currentTimeMillis() + (long) days * 86400000L;
                    try {
                        JSONObject fields = new JSONObject();
                        fields.put("LoginKey", key);
                        fields.put("Validity", String.valueOf(validity));
                        fields.put("DeviceLimit", String.valueOf(limit));
                        fields.put("IsKeyExpired", "false");
                        fields.put("Status", "active");
                        fields.put("IsGunHolo", swGun.isChecked() ? "true" : "false");
                        fields.put("IsCharHolo", swChar.isChecked() ? "true" : "false");
                        fields.put("CreateBy", "admin");
                        fields.put("IsVip", swVip.isChecked() ? "true" : "false");
                        ApiClient.call(Config.API_LOGIN, "put", "LOGIN/KEY/" + finalKey, fields, (r1, e1) -> {
                            if (e1 != null) { toast("Fail: " + e1); return; }
                            try {
                                JSONObject ak = new JSONObject();
                                ak.put("LoginKey", finalKey);
                                ApiClient.call(Config.API_ALLKEYS, "put", "ALLKEYS/" + finalKey, ak, (r2, e2) -> {
                                    toast("✅ Key ban gayi: " + finalKey + " (valid till " + TimeUtil.formatMs(validity) + ")");
                                    refreshAll();
                                });
                            } catch (Exception e) { toast("Error: " + e.getMessage()); }
                        });
                    } catch (Exception e) { toast("Error: " + e.getMessage()); }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private String randomKey() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        Random r = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 12; i++) sb.append(chars.charAt(r.nextInt(chars.length())));
        return sb.toString();
    }

    private int parseInt(TextInputEditText et, int def) {
        try {
            if (et.getText() == null) return def;
            int v = Integer.parseInt(et.getText().toString().trim());
            if (v < 1) return def;
            return Math.min(v, 9999);
        } catch (Exception e) { return def; }
    }

    // ---------------------------------------------------------------
    // Menu: PIN change / About
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "🔐 PIN Change");
        menu.add(0, 3, 0, "🔍 Server Test");
        menu.add(0, 4, 0, "🔑 API Secret");
        menu.add(0, 2, 0, "ℹ️ About");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == 1) { showChangePinDialog(); return true; }
        if (item.getItemId() == 3) { runServerTest(); return true; }
        if (item.getItemId() == 4) { showSecretDialog(); return true; }
        if (item.getItemId() == 2) {
            new AlertDialog.Builder(this)
                    .setTitle("Mvp Admin")
                    .setMessage("Mvp Hologram Pro — Key & License Manager\n\nServer: mvphack.in\n\n⚠️ Private tool — share na karein.")
                    .setPositiveButton("OK", null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ------------------------------------------------------------------
    // API Secret — runtime pe change karne ke liye.
    // Server ka secret rotate ho gaya ho toh naya secret yahan paste kar ke
    // turant test kar sakte hain — naya APK build karne ki zarurat nahi.
    // ------------------------------------------------------------------
    private void showSecretDialog() {
        final android.widget.EditText input = new android.widget.EditText(this);
        input.setSingleLine(true);
        input.setText(Config.secret());
        input.setSelection(input.getText().length());
        input.setHint("server ka hash secret");

        final android.widget.LinearLayout box = new android.widget.LinearLayout(this);
        box.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(pad, pad / 2, pad, 0);
        box.addView(input);

        final android.widget.TextView info = new android.widget.TextView(this);
        info.setText("Abhi: " + Config.secret().length() + " chars, byte-sum = "
                + Config.secretSum() + (Config.hasOverride() ? "  (saved)" : "  (default)"));
        info.setTextSize(12);
        info.setPadding(pad, pad / 2, pad, 0);
        box.addView(info);

        new AlertDialog.Builder(this)
                .setTitle("🔑 API Secret")
                .setMessage("Server ACCESS_DENIED de raha hai? Yahan sahi secret paste karein "
                        + "aur 'Test' dabayein. Sahi hone par turant data load hoga.")
                .setView(box)
                .setNegativeButton("Cancel", null)
                .setNeutralButton("Reset", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        prefs.edit().remove("hash_secret").apply();
                        Config.setSecret(null);
                        toast("Default secret par wapas");
                        runServerTest();
                    }
                })
                .setPositiveButton("Save & Test", new android.content.DialogInterface.OnClickListener() {
                    public void onClick(android.content.DialogInterface d, int w) {
                        String s = input.getText().toString().trim();
                        if (s.length() == 0) {
                            prefs.edit().remove("hash_secret").apply();
                            Config.setSecret(null);
                        } else {
                            prefs.edit().putString("hash_secret", s).apply();
                            Config.setSecret(s);
                        }
                        toast("Secret save ho gaya — test chal raha hai…");
                        runServerTest();
                    }
                })
                .show();
    }

    // ------------------------------------------------------------------
    // Server Test — har endpoint ka raw HTTP response dikhata hai.
    // ACCESS_DENIED aane pe yahi se pata chalega ki problem kahan hai.
    // ------------------------------------------------------------------
    private void runServerTest() {
        final StringBuilder out = new StringBuilder();
        out.append("Secret: ").append(Config.secret().length()).append(" chars")
           .append(", sum=").append(Config.secretSum())
           .append(Config.hasOverride() ? " (saved)" : " (default)").append("\n");
        out.append("Time: ").append(System.currentTimeMillis() / 1000L).append("\n\n");

        final String[][] targets = {
                {"LOGIN",   Config.API_LOGIN,   "root"},
                {"ALLKEYS", Config.API_ALLKEYS, "root"},
                {"DEVICES", Config.API_DEVICES, "root"},
                {"LOGS",    Config.API_LOGS,    "count"},
        };

        final android.app.ProgressDialog pd = new android.app.ProgressDialog(this);
        pd.setMessage("Server test chal raha hai...");
        pd.setCancelable(false);
        pd.show();

        new Thread(() -> {
            for (String[] t : targets) {
                final StringBuilder line = new StringBuilder();
                line.append("• ").append(t[0]).append("\n  ").append(t[1]).append("\n");
                final Object lock = new Object();
                final boolean[] done = {false};
                ApiClient.probe(t[1], t[2], null, (code, url, body, err) -> {
                    line.append("  HTTP ").append(code).append("\n  ");
                    if (err != null) line.append("ERR: ").append(err);
                    else if (body == null) line.append("(no body)");
                    else line.append(body.length() > 160 ? body.substring(0, 160) + "…" : body);
                    line.append("\n\n");
                    synchronized (lock) { done[0] = true; lock.notifyAll(); }
                });
                synchronized (lock) {
                    try { if (!done[0]) lock.wait(25000); } catch (InterruptedException ignored) {}
                }
                out.append(line);
            }
            final String report = out.toString();
            runOnUiThread(() -> {
                pd.dismiss();
                new AlertDialog.Builder(this)
                        .setTitle("🔍 Server Test")
                        .setMessage(report)
                        .setPositiveButton("Copy", (d, w) -> {
                            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                            cm.setPrimaryClip(ClipData.newPlainText("servertest", report));
                            toast("Report copy ho gaya");
                        })
                        .setNegativeButton("Band", null)
                        .show();
            });
        }).start();
    }

    private void showChangePinDialog() {
        View v = getLayoutInflater().inflate(R.layout.dialog_change_pin, null);
        TextInputEditText etCur = v.findViewById(R.id.etCurPin);
        TextInputEditText etNew = v.findViewById(R.id.etNewPin);
        TextInputEditText etConf = v.findViewById(R.id.etConfPin);
        new AlertDialog.Builder(this)
                .setTitle("PIN Change")
                .setView(v)
                .setPositiveButton("Save", (d, w) -> {
                    String cur = text(etCur), nw = text(etNew), cf = text(etConf);
                    if (!cur.equals(prefs.getString("pin", ""))) { toast("Current PIN galat hai"); return; }
                    if (nw.length() < 4) { toast("Naya PIN kam se kam 4 digits"); return; }
                    if (!nw.equals(cf)) { toast("Naya PIN match nahi hua"); return; }
                    prefs.edit().putString("pin", nw).apply();
                    toast("✅ PIN change ho gaya");
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private String text(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    // ---------------------------------------------------------------
    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}

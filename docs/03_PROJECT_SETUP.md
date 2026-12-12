# 03 — Project Setup

---

## 1. Repo & stack

| | |
|---|---|
| Repo (public) | https://github.com/kishank00172/mvp-admin-ui |
| Language | Java 100% |
| UI stack | AndroidX AppCompat + Material 3 (`appcompat:1.7.0`, `material:1.12.0`) |
| Build | Gradle 8.9 · AGP 8.5.2 |
| SDK | compileSdk **34**, targetSdk 34, minSdk **21** |
| Dependencies | sirf 2 (appcompat + material) — naya UI ke liye jo chahiye daal sakte ho |
| package | `com.mvp.admin` |

---

## 2. Build

```bash
git clone https://github.com/kishank00172/mvp-admin.git
cd mvp-admin

./gradlew assembleDebug      # → app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease    # → keystore se signed APK
```

Ya Android Studio: **File → Open** → folder select → sync → Run ▶
(JDK 17 chahiye, Android SDK 34, internet Gradle deps ke liye.)

---

## 3. Signing / APK banana

Is **public copy** me koi keystore nahi hai. Test build ke liye:

```bash
./gradlew assembleDebug
# → app/build/outputs/apk/debug/app-debug.apk
```

Release/update-able APK owner ke private repo se banti hai (wahan permanent keystore
configured hai, taaki naya APK purane ke upar install ho jaye).

### Aapka UI owner ke project me kaise jayega

Owner aapka UI code apne project me merge karke signed APK banayega. Isliye:

- `applicationId` (`com.mvp.admin`) aur package structure same rakhna aasan rehta hai
- naye files/layouts/drawables apne naam se add kar sakte ho — merge ho jayenge

## 4. CI / GitHub se test APK download

`.github/workflows/build-debug-apk.yml` har push aur `main` ke liye pull request par debug APK
build karta hai. Successful run ka `mvp-admin-debug-apk` artifact GitHub ke **Actions** tab se
30 din tak download kiya ja sakta hai. ZIP extract karne ke baad `app-debug.apk` install karein.
`workflow_dispatch` se workflow ko manually bhi run kiya ja sakta hai.

Ye sirf debug/test APK hai, production keystore se signed release nahi. App live server se
connect karti hai; sahi API secret configure karein aur delete/status/validity jaise actions
sirf test key par chalayein, kyunki changes live data par asar kar sakte hain.

Local build:

```bash
./gradlew assembleDebug
```

## 5. Code map

```
app/src/main/
├── AndroidManifest.xml
├── java/com/mvp/admin/
│   ├── Config.java          endpoints + signing secret + runtime secret override
│   ├── ApiClient.java       server calls (raw HTTP/1.1 + X-Hash signing + JSON parse)
│   ├── PinActivity.java     PIN lock screen (launcher activity)
│   ├── MainActivity.java    dashboard: stats + 3 tabs + dialogs + actions
│   ├── KeyAdapter.java      keys list ke rows
│   ├── DeviceAdapter.java   devices list ke rows
│   ├── KeyItem.java         key ka model (derived: daysLeft, expiryDate, expired)
│   ├── DeviceInfo.java      device ka model
│   └── TimeUtil.java        ms → date string, nowMs(), daysLeft()
└── res/
    ├── layout/   activity_main, activity_pin, dialog_create_key,
    │             dialog_change_pin, row_key, row_device
    ├── drawable/ bg_card, bg_badge_{green,red,blue,purple}, ic_app_icon
    └── values/   colors.xml, themes.xml, strings.xml
```

### Har file kya karti hai

| File | Kaam |
|---|---|
| `Config.java` | URLs, `HASH_SECRET`, `setSecret()` (runtime override) |
| `ApiClient.java` | `call(endpoint, action, path, data, callback)` + `probe()` (raw debug) |
| `PinActivity.java` | 4-digit PIN setup/verify → `MainActivity` |
| `MainActivity.java` | state, load, stats, tabs, saare actions, dialogs, menu |
| `KeyAdapter` / `DeviceAdapter` | row views bind karte hain |
| `KeyItem` | `key, status, validityMs, deviceLimit, vip, gun, ch, createBy, expired, daysLeft, expiryDate` |

### Data flow

```
PinActivity → MainActivity.onCreate()
                 ├─ ApiClient.call(LoginData.php, "root")      → nest() → List<KeyItem>
                 └─ ApiClient.call(DevicesListData.php, "root") → Map<key, List<deviceId>>
                                ↓
                       stats + tabs + dialogs
```

---

## 6. Naya UI plug karne ke liye

- Screens ki jagah: `PinActivity` (lock) aur `MainActivity` (dashboard) — inko replace /
  split / naye activities-fragments bana sakte ho.
- Manifest me `PinActivity` hi LAUNCHER hai; naya structure chahiye to manifest edit karo.
- Server calls ke liye `ApiClient.call(...)` ready hai — endpoint constants `Config` me hain.
- Models (`KeyItem`, `DeviceInfo`, `TimeUtil`) reuse kar sakte ho, ya apne banao.
- Naye drawables/layouts/fonts `res/` me add karo — koi restriction nahi.

---

## 7. Testing tips

- Emulator par bhi chalti hai (minSdk 21) — internet chahiye.
- Server data **asli** hai, isliye destructive actions (delete/extend) test karte waqt
  sochke — ya naya test key banao aur usi par test karo.
- `Server Test` (menu → 🔍) har endpoint ka raw response dikhata hai — API debugging ke liye
  sabse fast tareeka.
- PC se API check: `python3 tools/api_probe.py`

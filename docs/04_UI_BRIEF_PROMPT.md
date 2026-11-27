# 04 — UI Brief (ready to send)

Neeche wala block ek self-contained brief hai — kisi bhi developer ya AI ko bhej sakte ho.

---

```text
Ek Android app ka UI banana hai. Neeche pura context hai.

## App
"Mvp Admin" (com.mvp.admin) — ek private admin panel app. Java + Material 3, minSdk 21,
compileSdk 34, Gradle 8.9 / AGP 8.5.2. Dependencies abhi: appcompat 1.7.0, material 1.12.0.

App ka kaam: licence keys manage karna.
- 313 keys ki list dekhna (status, expiry, kitne din bache, kaunse features on hain)
- Nayi key banana (days + device limit + feature flags)
- Validity badhana (+7 din / +30 din)
- Key ko active/inactive karna, delete karna
- Har key par registered devices dekhna / hatana
- App-wide settings (notice, update message, maintenance on/off, links)

Ek doosri app ke paid users in keys ko use karte hain, so ye ek production tool hai —
data asli hai, users asli hain.

## Data jo available hai
Server: https://mvphack.in/MvpHologramPro/Php/Secure/SQLPro/<File>.php
POST JSON + headers X-Hash1 / X-Hash2. Actions: root / get / put / delete / count.

Endpoints: LoginData.php, AllKeyListData.php, DevicesListData.php, UserLogsData.php,
OthersData.php.

Data ka size: 313 keys, 8,412 key→device mappings, devices response ~440 KB.
Key ke fields: LoginKey, Validity (epoch ms), DeviceLimit, Status (active/inactive),
IsVip (all/true/false), IsGunHolo, IsCharHolo, IsKeyExpired, CreateBy, OrderId.

Project me ApiClient.java pehle se hai jo server communication, signing aur error handling
sambhalta hai — UI se seedha call ho jata hai. Config.java me endpoint constants hain.
KeyItem / DeviceInfo / TimeUtil models bhi hain.
Poora detail docs/02_API_AND_DATA.md me hai, real response samples docs ke samples/ folder me.

## Abhi ka UI (reference ke liye, replace karna hai)
PIN lock screen → dashboard jisme 4 numbers (Total/Active/Expired/Devices) aur 3 tabs
(Keys list, Devices, Logs). Dark Material 3 theme, UI text Hinglish me.

## Deliverable
Naya UI — aapka design, aapke hisaab se. Screens, layout, navigation, visual style, sab aapki
marzi. Jo chahiye (RecyclerView, Compose, naye fonts, animations, light/dark) daal sakte ho.

Sath me:
- buildable project (./gradlew assembleDebug chal jaye)
- ek short notes file: kya banaya, kaunse naye files, kya test kiya

Repo (public, isi ka pura code): https://github.com/kishank00172/mvp-admin-ui
```

---

## Package me kya kya hai

| Path | Kya |
|---|---|
| `docs/` | ye 4 docs |
| `project/` | pura Android source (build karne layak) |
| — | GitHub: https://github.com/kishank00172/mvp-admin-ui |
| `samples/` | server ke real response samples (JSON) |
| `tools/api_probe.py` | API test script |

Faat lo, zip bana ke bhej do — bas.

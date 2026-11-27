# 01 — App Overview

**App:** Mvp Admin · package `com.mvp.admin` · version `1.4` (versionCode `4`)
**Type:** Android app (Java, Material 3) — private admin panel
**Repo:** `github.com/kishank00172/mvp-admin`

---

## 1. App kya karti hai

Ye ek **license key manager** hai. Ek doosri Android app **Mvp Hologram Pro**
(`mvp.holo.pro.user`) hoti hai jiske **paid users** keys kharidte hain. Jise woh key
client app me daalte hain, aur uske features (VIP / Gun Hologram / Char Hologram) unlock
ho jaate hain — ek key ke sath limited devices.

**Mvp Admin** malik ka control panel hai: yahan se saari keys, unke users aur devices
manage hote hain.

Rozana ke 5 kaam:

1. Dekhna — kaunsi keys active hain, kis me kitne din bache
2. Nayi key banana (days + device limit + features)
3. Validity badhana (+7 din / +30 din)
4. Key ko active/inactive karna, ya delete karna
5. Kis key par kaunse devices registered hain — dekhna / hatana

---

## 2. Abhi app me kya hai (current state)

### Screens

**a) PIN lock screen** (`PinActivity`) — app khulte hi aata hai
- Pehli baar: naya 4-digit PIN set karne ko kehta hai (2 baar type)
- Uske baad: har launch par PIN maangta hai
- PIN phone me local save hota hai (SharedPreferences key `"pin"`)

**b) Dashboard** (`MainActivity`) — main screen
- Upar 4 numbers: **Total keys · Active · Expired · Total devices**
- 3 tabs:
  - **Keys** — list, har row me:
    - key (tap karne par clipboard me copy)
    - `ACTIVE` / `INACTIVE` badge, `EXPIRED` text
    - feature badges: `VIP`, `GUN`, `CH`
    - `Valid till: <date>`, `<N> din left`
    - buttons: `+7d`, `+30d`, status toggle (⏸/▶), delete (🗑)
  - **Devices** — ek dropdown se key chuno, us key ke devices ki list + per device `Remove`
  - **Logs** — ek button, dabane par user logs ka count dikhata hai

**c) Dialogs**
- **Naya Key Generate** — key (blank = auto 12 char), days (default 30), device limit
  (default 1), switches: VIP / Gun / Char
- **PIN Change** — purana PIN, naya PIN, confirm
- **API Secret** — server ka signing secret runtime me badalne ke liye (APK rebuild ke bina)

**d) Menu**

| Item | Kya karta hai |
|---|---|
| 🔐 PIN Change | PIN badlo |
| 🔍 Server Test | har endpoint ko hit karke **raw HTTP code + response** dikhata hai (debugging) |
| 🔑 API Secret | secret override |
| ℹ️ About | app info |

### Look (jo abhi use ho raha hai)

Dark theme, Material 3. Colors: bg `#0B0F1C`, surface `#151C38`, card `#1B2447`,
primary `#38BDF8`, secondary `#A78BFA`, green `#22C55E`, red `#EF4444`,
text `#E8ECFF`, dim `#8B95C9`.

UI text **Hinglish** me hai (jaise "Naya Key Generate", "12 din left", "Keys load fail").

---

## 3. Data — kitna bada hai (asli numbers)

| Cheez | Count |
|---|---|
| Keys (`ALLKEYS`) | **313** |
| Keys ke detail records (`LOGIN/KEY`) | **191** |
| Key → device mappings (`ALLDEV`) | **8,412** |
| Devices endpoint ka response size | **~440 KB** |
| Login endpoint ka response size | **~98 KB** |

Ye live server se aaj ka data hai. UI banate waqt ye scale dhyan me rakhna useful rahega
(313 rows scroll, 8,412 device rows, 4.4 lakh character ka JSON response).

Data ke kuch interesting patterns jo asli data me hain:

- **8 keys** ki `Validity` me timestamp nahi, duration mili hai (`86400000` = 1 din) — purana data
- `3232`, `6767`, `5678`, `9339`, `3333` jaise keys hain jinke paas **1,700+ devices** hain
- `IsVip` ki value `all`, `true`, ya `false` — teeno server par maujood hain
- `OrderId` field sirf 185/191 records me hai

---

## 4. Server & client app — kaun kya hai

```
Client app (users)  ──►  mvphack.in (PHP API)  ◄──  Mvp Admin (ye app)
   mvp.holo.pro.user                                 com.mvp.admin
```

Dono apps **same server** se baat karte hain, same protocol se. Server par keys ka data
ek key/value tree me hai. Poora API `02_API_AND_DATA.md` me hai (endpoints, signing,
sample responses, ready snippets).

---

## 5. Kaam ka scope

**UI (design + screen code)** — naya look, naye screens, better layout, apni marzi ka
visual style. Data aur API already ready hai, aur `ApiClient.java` saara server
communication handle karta hai.

Aage ka detail (API, project setup, build) agli files me hai.

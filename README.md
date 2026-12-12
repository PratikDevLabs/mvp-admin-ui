# Mvp Admin — UI Handover Pack

> ℹ️ **PUBLIC UI-DEV COPY** — secrets/keystore/asli user-data nahi hai (samples anonymized).
>
> 🔗 **Repo:** https://github.com/PratikDevLabs/mvp-admin-ui
> (yahi content GitHub par bhi hai — zip ya repo, jo aasan lage)


Ye folder app ka pura context deta hai — app kya karti hai, kaunsa data available hai,
project kaise build hota hai. UI ka faisla aapka hai.

| File | Andar kya |
|---|---|
| [`01_APP_OVERVIEW.md`](docs/01_APP_OVERVIEW.md) | app kya karti hai, abhi ke screens & features, data ka size, real numbers |
| [`02_API_AND_DATA.md`](docs/02_API_AND_DATA.md) | server endpoints, auth, saare actions, data model, samples, code snippets |
| [`03_PROJECT_SETUP.md`](docs/03_PROJECT_SETUP.md) | repo, build commands, signing, CI, code map |
| [`04_UI_BRIEF_PROMPT.md`](docs/04_UI_BRIEF_PROMPT.md) | chhota ready-to-send brief (kisi AI/dev ko bhejne ke liye) |
| [`samples/`](samples/) | server responses ke samples (JSON) — **anonymized** |
| `app/`, `gradle/` | pura Android project source (buildable) |
| [`tools/api_probe.py`](tools/api_probe.py) | PC se API test karne ki script |

---

## 30-second summary

- **App:** *Mvp Admin* — ek private Android app (Java, Material 3) jisse license keys manage
  hoti hain: keys list, nayi key banana, validity badhana (+7d/+30d), active/inactive,
  delete, aur per-key devices dekhna/hatana.
- **Client app:** *Mvp Hologram Pro* (`mvp.holo.pro.user`) — uske paid users ye keys use karte hain.
- **Server:** `https://mvphack.in/MvpHologramPro/Php/Secure/SQLPro/*.php` — POST JSON +
  `X-Hash1`/`X-Hash2` headers, flat key/value data.
- **Data:** 313 keys · 191 key records · 8,412 device mappings · devices response ~440 KB.
- **Abhi ka UI:** PIN lock → dashboard (Total/Active/Expired/Devices + 3 tabs: Keys, Devices, Logs).
  Dark Material 3 theme, Hinglish text.
- **Kaam:** naya UI — design aur screen code.

---

## GitHub se preview APK download karein

Har push par GitHub Actions debug APK build karta hai. Is branch ka build successful ho jaane ke baad:

1. Repo ka **Actions** tab kholein aur **Build preview APK** ka sabse naya successful run select karein.
2. **Artifacts** ke neeche `mvp-admin-debug-apk` ZIP download karein.
3. ZIP extract karke phone par `app-debug.apk` install karein.

Artifact 30 din tak available rahega. Ye sirf debug/test build hai, Play Store ya production release nahi.
App live server se connect karti hai; source mein default API secret placeholder hai, isliye server
access ke liye app mein sahi secret set karna hoga. Delete, status ya validity badalne wale actions
live data par asar kar sakte hain — sirf test key par try karein.

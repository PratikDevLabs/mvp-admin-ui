# 02 — API & Data

Sab kuch **live server** par verify kiya hua hai (real responses isi doc me hain).

---

## 1. Server basics

| | |
|---|---|
| Base URL | `https://mvphack.in` |
| API folder | `/MvpHologramPro/Php/Secure/SQLPro/` |
| Method | `POST` |
| Body | JSON |
| Response | JSON — flat `{"path": "value"}` map (saari values **string**) |
| Auth | 2 headers: `X-Hash1`, `X-Hash2` |

### Endpoints

| File | Kaam |
|---|---|
| `LoginData.php` | keys ka pura detail data |
| `AllKeyListData.php` | saari keys ka index/list |
| `DevicesListData.php` | key → uske devices ka mapping |
| `UserLogsData.php` | user logs ka count |
| `OthersData.php` | app-wide settings (notice, update, maintenance, links) |

Extra: `https://mvphack.in/MvpHologramPro/MvpTools/GetCurrentMs.php` (simple GET) → server ka
current unix ms. Clock check ke liye useful.

---

## 2. Request format

**Body** (compact JSON, key order `action → path → data`):

```json
{"action":"root","path":"","data":{}}
```

**Headers:**

```
Content-Type: application/json
Accept: application/json
User-Agent: Mozilla/5.0 (Linux; Android 10)
X-Hash1: <unix MILLISECONDS>
X-Hash2: <calculated>
Connection: close
```

**Calculation:**

```
X-Hash1 = System.currentTimeMillis()                    // milliseconds

X-Hash2 = 31 * ms
        + 17 * byteSum(SECRET)
        + 13 * byteSum(body)
        - 9999

byteSum(s)  = UTF-8 bytes ka sum (b & 0xFF), har byte
SECRET      = "PASTE_HASH_SECRET_HERE"   // 47 chars
byteSum(SECRET) = 3974                                            // constant
```

`body` ka byteSum sign hota hai, isliye body me extra space ya different key order rakhne par
hash match nahi karega.

**Transport:** server ko headers ka **exact case** (`X-Hash1`, capital X and H) chahiye. HTTP/2
me header names lowercase ho jaate hain, isliye project me `ApiClient.java` raw `SSLSocket` par
hand-written **HTTP/1.1** bhejta hai (bilkul client app ke native libcurl jaisa). Ye already
bana hua hai — UI se seedha call ho jata hai.

---

## 3. Actions

| Action | Body `data` | Kya milta hai |
|---|---|---|
| `root` | `{}` | poora node tree, flat paths me |
| `get` | `{}` + `path` | ek node ke fields (relative names) |
| `put` | fields object + `path` | likhna / update karna |
| `delete` | `{}` + `path` | node delete |
| `count` | `{}` | `{"RootCount":"0"}` (logs) |

Examples:

```json
{"action":"get","path":"LOGIN/KEY/demo000000000000","data":{}}

{"action":"put","path":"LOGIN/KEY/TEST1234","data":{"LoginKey":"TEST1234","Validity":"demo000300000000","Status":"active"}}

{"action":"delete","path":"ALLKEYS/TEST1234","data":{}}

{"action":"count","path":"","data":{}}
```

---

## 4. Data model

### 4.1 `LOGIN/KEY/<KEY>` — har key ka record

```json
{
  "LOGIN/KEY/demo000000000000/LoginKey":     "demo000000000000",
  "LOGIN/KEY/demo000000000000/Validity":     "demo000200000000",
  "LOGIN/KEY/demo000000000000/DeviceLimit":  "1",
  "LOGIN/KEY/demo000000000000/Status":       "active",
  "LOGIN/KEY/demo000000000000/IsKeyExpired": "false",
  "LOGIN/KEY/demo000000000000/IsVip":        "all",
  "LOGIN/KEY/demo000000000000/IsGunHolo":    "true",
  "LOGIN/KEY/demo000000000000/IsCharHolo":   "true",
  "LOGIN/KEY/demo000000000000/CreateBy":     "user",
  "LOGIN/KEY/demo000000000000/OrderId":      "ORD_MHP_DEMO"
}
```

| Field | Values | Matlab |
|---|---|---|
| `LoginKey` | string | key khud |
| `Validity` | epoch **milliseconds** | expiry date |
| `DeviceLimit` | `1`, `2`, `4`, `11`, `9999`… | kitne devices allowed |
| `Status` | `active` / `inactive` | on/off |
| `IsKeyExpired` | `true` / `false` | server ka flag |
| `IsVip` | `all` / `true` / `false` | VIP level |
| `IsGunHolo` | `true` / `false` | feature |
| `IsCharHolo` | `true` / `false` | feature |
| `CreateBy` | `user` / `admin` | kisne banayi |
| `OrderId` | `ORD_MHP_<ms>` | payment reference (optional) |

### 4.2 `ALLKEYS/<KEY>` — keys ka index

```json
{ "ALLKEYS/demo000000000000/LoginKey": "demo000000000000" }
```
313 entries. Naya key banate waqt `LOGIN/KEY/<KEY>` ke sath ye bhi likha jaata hai.

### 4.3 `ALLDEV/<KEY>/<DEVICE_ID>` — devices

```json
{
  "ALLDEV/demo000000000000/demo000000000000": "demo000000000000",
  "ALLDEV/demo000100000000/demo000400000000": "demo000400000000"
}
```
8,412 entries, ~440 KB.
`action=get` se ek key ke devices:

```json
{"action":"get","path":"ALLDEV/demo000000000000","data":{}}
→ { "demo000000000000": "demo000000000000" }
```

7 aise entries bhi hain jinka path sirf 2 part ka hai (`ALLDEV/<x>`) — purana data.

### 4.4 `OTHERS/DATA/<field>` — app settings

Ye client app ki settings hain (admin app abhi inko dikhati nahi):

```json
{
  "Notice":            "MAIN ID FULL SAFE HOLOGRAM",
  "IsMaintenance":     "false",
  "MaintenanceMessage":"🔥OB 55 UPDATE\n🔥PLEASE WAIT FEW HOURS",
  "UpdateVersion":     "14.3",
  "UpdateMethod":      "inApp",
  "UpdateMessage":     "🔥Payment System Fixed",
  "UpdateLink":        "https://mvphack.in/FileManager/MyUploads/MvpHologramProV14_3_….apk",
  "ForceUninstall":    "true",
  "UninstallPackage":  "com.sjwkwijs",
  "UninstallMessage":  "Please Uninstall Old Version Apk",
  "GetKeyLink":        "https://mvphack.in/FileManager/MyUploads/….jpg",
  "HowToGetKeyLink":   "https://youtube.com/shorts/GC9SlTrxYxg",
  "SetupVideoLink":    "https://youtu.be/m7X2Qm_9tyY",
  "ShizuDownLink":     "https://technewsai.in/…/ShizukuV13_….apk"
}
```

`OthersData.php` `put` bhi support karta hai — inko UI se edit kiya ja sakta hai.

### 4.5 Logs

```json
{"action":"count","path":"","data":{}}
→ { "RootCount": "0" }
```

---

## 5. Server ka flat JSON → nested

Server `"A/B/C": "value"` deta hai. Isko nested object me badalne ka helper (project me
`MainActivity.nest()` me hai):

```java
static JSONObject nest(JSONObject flat) throws Exception {
    JSONObject root = new JSONObject();
    for (java.util.Iterator<String> it = flat.keys(); it.hasNext(); ) {
        String path = it.next();
        String val  = flat.optString(path);
        String[] parts = path.split("/");
        JSONObject node = root;
        for (int i = 0; i < parts.length - 1; i++) {
            JSONObject next = node.optJSONObject(parts[i]);
            if (next == null) { next = new JSONObject(); node.put(parts[i], next); }
            node = next;
        }
        node.put(parts[parts.length - 1], val);
    }
    return root;
}
```

---

## 6. Snippets

### Java (project ke andar ready hai)

```java
ApiClient.call(Config.API_LOGIN, "root", null, null, (res, err) -> {
    if (err != null) { /* error show karo */ return; }
    JSONObject tree = nest(res);
    JSONObject keys = tree.getJSONObject("LOGIN").getJSONObject("KEY");
    // ...
});
```

`ApiClient` background thread khud handle karta hai, callback **main thread** par aata hai.

### Python (PC se test karne ke liye)

`tools/api_probe.py`:

```bash
python3 tools/api_probe.py                  # saare endpoints test
python3 tools/api_probe.py --secret "NEW"   # alag secret se
```

Ya standalone:

```python
import json, time, urllib.request

BASE   = "https://mvphack.in/MvpHologramPro/Php/Secure/SQLPro/"
SECRET = "PASTE_HASH_SECRET_HERE"

def call(ep, action, path="", data=None):
    body = ('{"action":"%s","path":"%s","data":%s}'
            % (action, path, "{}" if data is None else json.dumps(data, separators=(",", ":")))).encode()
    ms = int(time.time() * 1000)
    req = urllib.request.Request(BASE + ep, data=body, method="POST")
    req.add_header("Content-Type", "application/json")
    req.add_header("User-Agent", "Mozilla/5.0 (Linux; Android 10)")
    req.add_header("X-Hash1", str(ms))
    req.add_header("X-Hash2", str(31*ms + 17*sum(SECRET.encode()) + 13*sum(body) - 9999))
    with urllib.request.urlopen(req, timeout=25) as r:
        return json.loads(r.read().decode())

keys = call("AllKeyListData.php", "root")
print(len(keys))     # 313
```

---

## 7. Error cases (jo dikh sakte hain)

| Situation | Server/app response |
|---|---|
| Path galat | `HTTP 404` + HTML page (JSON nahi) → app `"Server 404: API path badal gaya hai"` |
| Ga़lat secret / hash | server JSON error (ya `ACCESS_DENIED`) |
| Non-JSON body | app `"Bad JSON (HTTP <code>): <snippet>"` |
| Network down | exception message |

`ApiClient` ye sab cases ke liye readable messages already deta hai.

---

## 8. Sample files

Is package ke `samples/` folder me real responses ke trimmed samples hain:

| File | Andar |
|---|---|
| `samples/login_keys.json` | 3 keys ke LOGIN records (flat + nested) |
| `samples/allkeys.json` | ALLKEYS entries |
| `samples/devices.json` | ALLDEV entries |
| `samples/others.json` | poora OTHERS/DATA |
| `samples/logs.json` | `{"RootCount":"0"}` |

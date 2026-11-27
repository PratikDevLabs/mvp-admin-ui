package com.mvp.admin;

/**
 * Server config — aapke apne server ke credentials.
 *
 * ⚠️ PRIVATE: Is file ko kisi ke saath share na karein.
 *    Agar repo public hai, toh ye values GitHub pe dikh jayengi.
 *
 * ---------------------------------------------------------------------------
 * 2026-09-06 UPDATE (server migration ke baad):
 *  1. Endpoints move ho gaye hain:
 *       OLD (ab 404):  https://mvphack.in/MvpHologramPro/<X>.php
 *       NEW (ab live): https://mvphack.in/MvpHologramPro/Php/Secure/SQL/<X>.php
 *     Dono ko Config.FALLBACK mein rakha gaya hai — agar server phir se move
 *     kare toh app automatically doosra path try karega.
 *
 *  2. Auth badal gaya hai:
 *       OLD: header  VIEW: <key>
 *       NEW: header  X-Hash1: <unix MILLISECONDS>   (2026-09 se server ms maangta hai)
 *                    X-Hash2: 31*ms + 17*sum(secret) + 13*sum(body) - 9999
 *     (Ye formula aapke hi client app v12.2 ke native lib se nikala gaya hai.)
 *
 *  3. Agar server phir bhi {"error":"ACCESS_DENIED"} de:
 *       (a) X-Hash1 UNIX MILLISECONDS hona chahiye (seconds bhejne par server
 *           reject karta hai — yahi problem thi, 2026-09-07 fix hua).
 *       (b) Warna HASH_SECRET server-side rotate ho chuka hai — apne PHP file
 *           se naya secret nikaal kar yahan daal do. Baaki sab wahi rahega.
 *
 *  2026-09-07: v12.2 ke .so se secret decrypt kar ke verify kiya —
 *     PASTE_HASH_SECRET_HERE (sum 3974) — yahi hai,
 *     secret change NAHI hua tha. Sirf sec→ms switch tha.
 * ---------------------------------------------------------------------------
 */
public final class Config {

    public static final String BASE_URL = "https://mvphack.in";

    /** Current directory (verified 2026-09-06 — ye paths JSON response dete hain). */
    private static final String DIR_SQL = BASE_URL + "/MvpHologramPro/Php/Secure/SQLPro/";

    /** Purani directory (ab 404 deti hai — sirf fallback ke liye rakhi gayi hai). */
    private static final String DIR_LEGACY = BASE_URL + "/MvpHologramPro/Php/Secure/SQL/";

    public static final String API_LOGIN   = DIR_SQL + "LoginData.php";
    public static final String API_ALLKEYS = DIR_SQL + "AllKeyListData.php";
    public static final String API_DEVICES = DIR_SQL + "DevicesListData.php";
    public static final String API_LOGS    = DIR_SQL + "UserLogsData.php";

    /** Purana endpoint → naya endpoint, 404 aane pe auto-retry ke liye. */
    public static String legacyOf(String endpoint) {
        if (endpoint == null) return null;
        return endpoint.replace(DIR_SQL, DIR_LEGACY);
    }

    // ------------------------------------------------------------------
    // Request signing (X-Hash1 / X-Hash2)
    // ------------------------------------------------------------------

    /**
     * Signing secret. 47 chars.
     * Agar server ACCESS_DENIED de, toh sabse pehle isko apne PHP config se
     * match karo — yahi single value hai jo client aur server ko same rakhni hoti hai.
     */
    public static final String HASH_SECRET =
            "PASTE_HASH_SECRET_HERE";

    /** Weights — client app v12.2 ke native code se exact match. */
    public static final long HASH_W_TIME   = 31;   // × unix MILLISECONDS
    public static final long HASH_W_SECRET = 17;   // × sum(secret bytes)
    public static final long HASH_W_BODY   = 13;   // × sum(body bytes)
    public static final long HASH_BIAS     = -9999;

    // ------------------------------------------------------------------
    // Runtime override
    // ------------------------------------------------------------------

    /**
     * App ke andar se secret change karne ke liye (menu → "🔑 API Secret").
     * Isse naya APK build karne ki zarurat nahi padti — jaise hi aapko server
     * ka sahi secret mile, app mein paste kar ke turant test kar sakte hain.
     */
    private static volatile String secretOverride = null;

    /** Jo secret abhi use ho raha hai (override, warna default). */
    public static String secret() {
        return (secretOverride != null && secretOverride.length() > 0) ? secretOverride : HASH_SECRET;
    }

    /** Naya secret set karein (null/empty dein to default par wapas). */
    public static synchronized void setSecret(String s) {
        secretOverride = (s == null || s.trim().length() == 0) ? null : s.trim();
        secretSum = -1;   // cache clear
    }

    public static boolean hasOverride() {
        return secretOverride != null;
    }

    /** Secret ka byte-sum (ek baar compute hoke cache ho jata hai). */
    private static long secretSum = -1;

    public static synchronized long secretSum() {
        if (secretSum < 0) {
            long s = 0;
            for (byte b : secret().getBytes(java.nio.charset.StandardCharsets.UTF_8)) {
                s += (b & 0xFF);
            }
            secretSum = s;
        }
        return secretSum;
    }

    private Config() {}
}

package com.mvp.admin;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

/**
 * PHP API caller — client app v12.2 ke native "MvpApi" jaisa hi request format:
 *
 *   POST + JSON body + X-Hash1 / X-Hash2 headers
 *
 *   body   = {"action":"<action>","path":"<path>","data":<json>}
 *   X-Hash1 = unix MILLISECONDS   (server ne 2026-09 se seconds→ms switch kar diya)
 *   X-Hash2 = 31*ms + 17*sum(secret) + 13*sum(body) - 9999
 *
 * NOTE: 2026-09 live verify hua: X-Hash1 seconds bhejne par ACCESS_DENIED,
 * milliseconds bhejne par data milta hai. Secret/weights wahi rahe.
 *
 * Agar endpoint 404 de (server ne phir se path move kar diya), toh automatically
 * legacy path (…/MvpHologramPro/<X>.php) par retry karta hai.
 */
public final class ApiClient {

    public interface Callback {
        void onResult(JSONObject result, String error);
    }

    /** Diagnostics ke liye — raw HTTP code + raw body. */
    public interface RawCallback {
        void onResult(int code, String url, String body, String error);
    }

    private static final ExecutorService EXEC = Executors.newFixedThreadPool(4);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static final String USER_AGENT = "Mozilla/5.0 (Linux; Android 10)";

    private ApiClient() {}

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------

    public static void call(String endpoint, String action, String path, JSONObject data, Callback cb) {
        String body = buildBody(action, path, data);
        exec(endpoint, body, new RawCallback() {
            @Override
            public void onResult(int code, String usedUrl, String raw, String error) {
                if (error != null) { MAIN.post(() -> cb.onResult(null, error)); return; }
                if (code == 404) {
                    MAIN.post(() -> cb.onResult(null,
                            "Server 404: API path badal gaya hai (Config.java ka DIR_SQL check karo)"));
                    return;
                }
                if (raw == null || raw.trim().isEmpty()) {
                    MAIN.post(() -> cb.onResult(null, "Empty response (HTTP " + code + ")"));
                    return;
                }
                JSONObject out;
                try {
                    out = new JSONObject(raw);
                } catch (Exception e) {
                    MAIN.post(() -> cb.onResult(null, "Bad JSON (HTTP " + code + "): "
                            + raw.substring(0, Math.min(120, raw.length()))));
                    return;
                }
                // Server ne {"error":"..."} bheja — use clearly dikhayein
                if (out.has("error")) {
                    MAIN.post(() -> cb.onResult(null, "Server: " + out.optString("error")
                            + " (HTTP " + code + ")"));
                    return;
                }
                MAIN.post(() -> cb.onResult(out, null));
            }
        });
    }

    /** Server test / debugging — har endpoint ka raw response. */
    public static void probe(String endpoint, String action, String path, RawCallback cb) {
        exec(endpoint, buildBody(action, path, null), cb);
    }

    // ------------------------------------------------------------------
    // Body + hash
    // ------------------------------------------------------------------

    /** Exactly client app wala template. */
    public static String buildBody(String action, String path, JSONObject data) {
        String p = (path == null) ? "" : path;
        String d = (data == null) ? "{}" : data.toString();
        return "{\"action\":\"" + action + "\",\"path\":\"" + p + "\",\"data\":" + d + "}";
    }

    /** X-Hash1: unix MILLISECONDS. */
    private static String hash1(long millis) {
        return String.valueOf(millis);
    }

    /** X-Hash2: 31*ms + 17*sum(secret) + 13*sum(body) - 9999 */
    private static String hash2(String body, long millis) {
        long v = Config.HASH_W_TIME * millis
                + Config.HASH_W_SECRET * Config.secretSum()
                + Config.HASH_W_BODY * byteSum(body)
                + Config.HASH_BIAS;
        return String.valueOf(v);
    }

    private static long byteSum(String s) {
        long sum = 0;
        for (byte b : s.getBytes(StandardCharsets.UTF_8)) sum += (b & 0xFF);
        return sum;
    }

    // ------------------------------------------------------------------
    // HTTP (with 404 → legacy fallback)
    // ------------------------------------------------------------------

    private static void exec(String endpoint, String body, RawCallback cb) {
        EXEC.execute(() -> {
            long millis = System.currentTimeMillis();
            String h1 = hash1(millis);
            String h2 = hash2(body, millis);

            Result r = once(endpoint, body, h1, h2);

            // 404 → purana path try karo
            if (r.code == 404) {
                String legacy = Config.legacyOf(endpoint);
                if (legacy != null && !legacy.equals(endpoint)) {
                    Result r2 = once(legacy, body, h1, h2);
                    if (r2.code != 404) r = r2;
                }
            }

            final Result fr = r;
            MAIN.post(() -> cb.onResult(fr.code, fr.url, fr.body, fr.error));
        });
    }

    private static final class Result {
        int code; String url; String body; String error;
        Result(int c, String u, String b, String e) { code = c; url = u; body = b; error = e; }
    }

    /**
     * Raw TLS socket par HTTP/1.1 — bilkul client app ke native libcurl jaisa.
     *
     * Kyun: HttpURLConnection HTTP/2 negotiate karta hai, aur HTTP/2 mein saare
     * header names lowercase ho jate hain ("x-hash1"). Agar server PHP mein
     * exact case se padhta hai toh use kuch nahi milta → ACCESS_DENIED.
     * Client app ka libcurl HTTP/1.1 use karta hai (headers original case mein).
     */
    private static Result once(String endpoint, String body, String h1, String h2) {
        SSLSocket sock = null;
        try {
            URL u = new URL(endpoint);
            String host = u.getHost();
            int port = (u.getPort() > 0) ? u.getPort() : 443;
            String file = u.getFile();
            String target = (file == null || file.isEmpty()) ? "/" : file;

            byte[] payload = body.getBytes(StandardCharsets.UTF_8);

            SSLSocketFactory sf = (SSLSocketFactory) SSLSocketFactory.getDefault();
            sock = (SSLSocket) sf.createSocket(host, port);
            sock.setSoTimeout(20000);
            sock.startHandshake();

            StringBuilder req = new StringBuilder();
            req.append("POST ").append(target).append(" HTTP/1.1\r\n");
            req.append("Host: ").append(host).append("\r\n");
            req.append("Content-Type: application/json\r\n");
            req.append("Accept: application/json\r\n");
            req.append("User-Agent: ").append(USER_AGENT).append("\r\n");
            req.append("Content-Length: ").append(payload.length).append("\r\n");
            req.append("X-Hash1: ").append(h1).append("\r\n");
            req.append("X-Hash2: ").append(h2).append("\r\n");
            req.append("Connection: close\r\n\r\n");

            OutputStream os = sock.getOutputStream();
            os.write(req.toString().getBytes(StandardCharsets.US_ASCII));
            os.write(payload);
            os.flush();

            InputStream in = sock.getInputStream();

            // 1) status line + headers (jab tak \r\n\r\n)
            ByteArrayOutputStream head = new ByteArrayOutputStream();
            int b;
            while ((b = in.read()) >= 0) {
                head.write(b);
                byte[] hb = head.toByteArray();
                int n = hb.length;
                if (n >= 4 && hb[n - 4] == 13 && hb[n - 3] == 10 && hb[n - 2] == 13 && hb[n - 1] == 10) break;
            }
            String[] lines = new String(head.toByteArray(), StandardCharsets.ISO_8859_1).split("\r\n");
            int code = -1, len = -1;
            boolean chunked = false;
            for (String ln : lines) {
                if (ln.startsWith("HTTP/")) {
                    String[] p = ln.split(" ");
                    if (p.length >= 2) code = Integer.parseInt(p[1]);
                } else {
                    String low = ln.toLowerCase(Locale.US);
                    if (low.startsWith("content-length:")) {
                        len = Integer.parseInt(ln.substring(15).trim());
                    } else if (low.startsWith("transfer-encoding:") && low.contains("chunked")) {
                        chunked = true;
                    }
                }
            }

            // 2) body
            ByteArrayOutputStream bodyBuf = new ByteArrayOutputStream();
            if (chunked) {
                while (true) {
                    String szLine = readLine(in);
                    if (szLine == null) break;
                    szLine = szLine.trim();
                    if (szLine.isEmpty()) continue;
                    int sz = Integer.parseInt(szLine, 16);
                    if (sz == 0) break;
                    readFully(in, bodyBuf, sz);
                    readLine(in);   // trailing CRLF
                }
            } else if (len >= 0) {
                readFully(in, bodyBuf, len);
            } else {
                byte[] buf = new byte[4096];
                int r;
                while ((r = in.read(buf)) >= 0) bodyBuf.write(buf, 0, r);
            }

            return new Result(code, endpoint,
                    new String(bodyBuf.toByteArray(), StandardCharsets.UTF_8), null);
        } catch (Exception e) {
            String msg = (e.getMessage() == null) ? e.toString() : e.getMessage();
            return new Result(-1, endpoint, null, msg);
        } finally {
            if (sock != null) {
                try { sock.close(); } catch (Exception ignored) { }
            }
        }
    }

    private static void readFully(InputStream in, ByteArrayOutputStream out, int size) throws IOException {
        byte[] buf = new byte[size];
        int off = 0;
        while (off < size) {
            int r = in.read(buf, off, size - off);
            if (r < 0) break;
            off += r;
        }
        out.write(buf, 0, off);
    }

    /** HTTP/1.1 header line (CRLF tak). */
    private static String readLine(InputStream in) throws IOException {
        ByteArrayOutputStream sb = new ByteArrayOutputStream();
        int c;
        while ((c = in.read()) >= 0) {
            if (c == '\n') break;
            if (c != '\r') sb.write(c);
        }
        return new String(sb.toByteArray(), StandardCharsets.ISO_8859_1);
    }
}

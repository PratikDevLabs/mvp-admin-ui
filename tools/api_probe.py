#!/usr/bin/env python3
"""
Mvp Admin — API probe

Server (mvphack.in) ke SQL endpoints ko client app v12.2 wale protocol se test karta hai:
    POST + body {"action":"<a>","path":"<p>","data":<json>}
    X-Hash1 = unix MILLISECONDS   (server 2026-09 se ms maangta hai)
    X-Hash2 = 31*ms + 17*sum(secret) + 13*sum(body) - 9999

Usage:
    python3 tools/api_probe.py                          # saare endpoints test
    python3 tools/api_probe.py --secret "NEWSECRET"     # alag secret se test
    python3 tools/api_probe.py --action root --endpoint login
    python3 tools/api_probe.py --scan 500               # X-Hash2 ke aas-paas +/-500 try
                                                        # (SIRF apne hi server par chalayein)

Note: --scan sirf tab use karein jab aap server ke maalik hain — ye server par
      multiple auth attempts bhejta hai.
"""
import argparse
import json
import sys
import time
import urllib.error
import urllib.request

BASE = "https://mvphack.in/MvpHologramPro/Php/Secure/SQLPro"
ENDPOINTS = {
    "login":   ("LoginData.php",       "root"),
    "allkeys": ("AllKeyListData.php",  "root"),
    "devices": ("DevicesListData.php", "root"),
    "logs":    ("UserLogsData.php",    "count"),
}

# Client app v12.2 ke native lib se nikaala hua signing secret (47 chars)
DEFAULT_SECRET = "PASTE_HASH_SECRET_HERE"

W_TIME, W_SECRET, W_BODY, BIAS = 31, 17, 13, -9999
HEADERS_BASE = {
    "Content-Type": "application/json",
    "Accept": "application/json",
    "Connection": "keep-alive",
    "User-Agent": "Mozilla/5.0 (Linux; Android 10)",
}


def body_of(action: str, path: str = "", data=None) -> bytes:
    d = "{}" if data is None else json.dumps(data, separators=(",", ":"))
    return ('{"action":"%s","path":"%s","data":%s}' % (action, path, d)).encode()


def bsum(b: bytes) -> int:
    return sum(b)


def post(url: str, body: bytes, secret: str, offset: int = 0):
    ms = int(time.time() * 1000)
    h1 = str(ms)
    h2 = str(W_TIME * ms + W_SECRET * bsum(secret.encode()) + W_BODY * bsum(body) + BIAS + offset)
    req = urllib.request.Request(url, data=body, method="POST")
    for k, v in HEADERS_BASE.items():
        req.add_header(k, v)
    req.add_header("X-Hash1", h1)
    req.add_header("X-Hash2", h2)
    try:
        with urllib.request.urlopen(req, timeout=25) as r:
            return r.status, r.read().decode("utf-8", "replace")
    except urllib.error.HTTPError as e:
        return e.code, e.read().decode("utf-8", "replace")
    except Exception as e:                                   # noqa: BLE001
        return -1, str(e)


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--secret", default=DEFAULT_SECRET)
    ap.add_argument("--endpoint", default=None, choices=list(ENDPOINTS))
    ap.add_argument("--action", default=None)
    ap.add_argument("--path", default="")
    ap.add_argument("--scan", type=int, default=0,
                    help="X-Hash2 ke aas-paas +/- N values try karein (sirf apne server par)")
    args = ap.parse_args()

    targets = {k: v for k, v in ENDPOINTS.items()
               if args.endpoint is None or k == args.endpoint}

    print("secret: %d chars, byte-sum=%d" % (len(args.secret), bsum(args.secret.encode())))
    print("now   : %d\n" % int(time.time()))

    ok = False
    for name, (fname, default_action) in targets.items():
        action = args.action or default_action
        url = "%s/%s" % (BASE, fname)
        body = body_of(action, args.path)
        if args.scan:
            hit = None
            for off in range(0, args.scan + 1):
                for o in ({off, -off} if off else {0}):
                    code, txt = post(url, body, args.secret, o)
                    if '"error"' not in txt:
                        hit = (o, code, txt)
                        break
                if hit:
                    break
            if hit:
                o, code, txt = hit
                print("[%s] ✅ MATCH at offset %+d (HTTP %d)" % (name, o, code))
                print("      %s" % txt[:300])
                ok = True
            else:
                print("[%s] ❌ no match in +/-%d" % (name, args.scan))
        else:
            code, txt = post(url, body, args.secret)
            flag = "✅" if '"error"' not in txt else "❌"
            print("[%s] %s HTTP %s  %s" % (name, flag, code, url))
            print("      body   : %s" % body.decode())
            print("      resp   : %s\n" % txt[:300])
            ok = ok or '"error"' not in txt
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())

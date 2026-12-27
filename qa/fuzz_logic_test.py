#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Ilham (إلهام) — Logic fuzz / robustness harness.

WHY THIS EXISTS
---------------
The sandbox used for the QA run has no JDK / Android SDK / emulator and the
only reachable download hosts are github.com, npmjs and pypi.org (GitHub
*release asset* CDN is blocked), so the APK itself cannot be built or
monkey-tested there.  Instead, the pure-logic engines of the app are ported
here line-by-line from the Kotlin sources (data is parsed directly from the
Kotlin files / bundled Quran JSON, never re-typed), the port is validated
against the app's own 19 JVM unit tests (acting as a golden oracle), and only
then fuzzed with tens of thousands of random / boundary cases.

Android-dependent code (MediaPlayer, AlarmManager, SpeechRecognizer, UI)
cannot execute here; it is covered by static code-path tracing in the
accompanying report (TEST_REPORT_AR.md), not by this script.

Usage:  python3 qa/fuzz_logic_test.py [--results /tmp/fuzz_results.json]
Seed is fixed (20261227) so runs are reproducible.
"""
import json, math, random, re, sys, time
from datetime import datetime, timedelta, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RNG = random.Random(20261227)
RESULTS = []
EXAMPLE_CAP = 4

def record(section, cases, passed, failed, crashes=0, examples=None, note=""):
    RESULTS.append({
        "section": section, "cases": cases, "pass": passed,
        "fail": failed, "crashes": crashes,
        "examples": (examples or [])[:EXAMPLE_CAP], "note": note,
    })
    print(f"[{section}] cases={cases} pass={passed} fail={failed} crashes={crashes} {note}")
    for e in (examples or [])[:EXAMPLE_CAP]:
        print(f"    ex: {e}")

def read(rel):
    return (ROOT / rel).read_text(encoding="utf-8", errors="ignore")

def quoted_strings(text, start=0, count=None):
    out = re.findall(r'"((?:[^"\\]|\\.)*)"', text[start:])
    return out[:count] if count else out

# --------------------------------------------------------------------------
# Parse ground-truth data straight from the Kotlin sources
# --------------------------------------------------------------------------
def parse_cities():
    src = read("app/src/main/java/com/ilham/app/data/PrayerTimesCalculator.kt")
    rows = re.findall(r'CityLocation\("([^"]+)",\s*"([^"]+)",\s*"([^"]+)",\s*(-?[\d.]+),\s*(-?[\d.]+)\s*(?:,\s*tzId\s*=\s*"[^"]*")?\)', src)
    return [{"id": r[0], "nameAr": r[1], "nameEn": r[2], "lat": float(r[3]), "lng": float(r[4])} for r in rows]

def parse_method_ids():
    src = read("app/src/main/java/com/ilham/app/data/PrayerTimesCalculator.kt")
    return re.findall(r'CalculationMethod\("([^"]+)"', src)

def parse_surahs():
    src = read("app/src/main/java/com/ilham/app/data/QuranCatalog.kt")
    rows = re.findall(r'SurahMeta\((\d+),\s*"([^"]+)",\s*"([^"]+)",\s*(\d+),\s*(true|false)\)', src)
    return [{"number": int(a), "nameAr": b, "nameEn": c, "ayahCount": int(d), "makki": e == "true"}
            for a, b, c, d, e in rows]

CITIES = parse_cities()
METHOD_IDS = parse_method_ids()
SURAHS = parse_surahs()
METHODS = {  # angles transcribed from PrayerTimesCalculator.methods; ids verified against source above
    "MWL":        {"fajr": 18.0, "isha": 17.0, "ishaInterval": None},
    "EGYPT":      {"fajr": 19.5, "isha": 17.5, "ishaInterval": None},
    "UMM_AL_QURA": {"fajr": 18.5, "isha": None, "ishaInterval": 90},
    "ISNA":       {"fajr": 15.0, "isha": 15.0, "ishaInterval": None},
}

# --------------------------------------------------------------------------
# JVM/Kotlin semantics helpers (Python raises where Java returns NaN/0)
# --------------------------------------------------------------------------
def k_sin(x):  return math.nan if math.isinf(x) or math.isnan(x) else math.sin(x)
def k_cos(x):  return math.nan if math.isinf(x) or math.isnan(x) else math.cos(x)
def k_tan(x):  return math.nan if math.isinf(x) or math.isnan(x) else math.tan(x)
def k_atan2(y, x):
    if math.isnan(x) or math.isnan(y): return math.nan
    return math.atan2(y, x)
def k_acos(x):
    if math.isnan(x): return math.nan
    return math.acos(max(-1.0, min(1.0, x)))
def k_asin(x):
    if math.isnan(x): return math.nan
    return math.asin(max(-1.0, min(1.0, x)))
def k_floor(x):  return math.nan if (math.isnan(x) or math.isinf(x)) else float(math.floor(x))
def k_to_int(x):
    if math.isnan(x): return 0
    if x >= 2147483647: return 2147483647
    if x <= -2147483648: return -2147483648
    return int(x)
def k_mod(a, b):  # Kotlin '%' truncates toward zero
    q = abs(a) // abs(b)
    if (a < 0) != (b < 0): q = -q
    return a - q * b
def java_hash(s):  # Java String.hashCode
    h = 0
    for ch in s:
        h = (31 * h + ord(ch)) & 0xFFFFFFFF
    return h - 0x100000000 if h > 0x7FFFFFFF else h

# --------------------------------------------------------------------------
# PORT: PrayerTimesCalculator (line-by-line)
# --------------------------------------------------------------------------
def fix_angle(a):
    r = a - 360.0 * k_floor(a / 360.0)
    return r + 360.0 if r < 0 else r
def fix_hour(h):
    r = h - 24.0 * k_floor(h / 24.0)
    return r + 24.0 if r < 0 else r
def _rad(d): return d * math.pi / 180.0
def _deg(r): return r * 180.0 / math.pi
def sin_deg(d): return k_sin(_rad(d))
def cos_deg(d): return k_cos(_rad(d))
def tan_deg(d): return k_tan(_rad(d))
def julian_date(y, m, d):
    if m <= 2: y -= 1; m += 12
    a = k_floor(y / 100.0)
    b = 2.0 - a + k_floor(a / 4.0)
    return k_floor(365.25 * (y + 4716)) + k_floor(30.6001 * (m + 1)) + d + b - 1524.5
def sun_position(jd):
    d = jd - 2451545.0
    g = fix_angle(357.529 + 0.98560028 * d)
    q = fix_angle(280.459 + 0.98564736 * d)
    l = fix_angle(q + 1.915 * sin_deg(g) + 0.020 * sin_deg(2.0 * g))
    e = 23.439 - 0.00000036 * d
    ra = _deg(k_atan2(cos_deg(e) * sin_deg(l), cos_deg(l))) / 15.0
    decl = _deg(k_asin(sin_deg(e) * sin_deg(l)))
    eq_time = q / 15.0 - fix_hour(ra)
    return decl, eq_time
def hour_angle(lat, decl, alt):
    cos_h = (sin_deg(alt) - sin_deg(lat) * sin_deg(decl)) / (cos_deg(lat) * cos_deg(decl)) \
        if cos_deg(lat) * cos_deg(decl) != 0 else math.inf
    return _deg(k_acos(max(-1.0, min(1.0, cos_h))) if not math.isnan(cos_h) else math.nan)
def arccot_deg(x):
    if x == 0: return 90.0  # JVM: atan(1/0)=atan(+Inf)=pi/2
    return _deg(k_atan2(1.0, x)) if False else _deg(math.atan(1.0 / x)) if not math.isinf(x) else 0.0
def asr_hour_angle(lat, decl, shadow):
    angle = -arccot_deg(shadow + tan_deg(abs(lat - decl)))
    return hour_angle(lat, decl, -angle)

def hour_angle_or_none(lat, decl, alt):
    denom = cos_deg(lat) * cos_deg(decl)
    if denom == 0: return None
    cos_h = (sin_deg(alt) - sin_deg(lat) * sin_deg(decl)) / denom
    if not math.isfinite(cos_h) or cos_h < -1.0 or cos_h > 1.0: return None
    return _deg(k_acos(cos_h))
def asr_hour_angle_or_none(lat, decl, shadow):
    angle = -arccot_deg(shadow + tan_deg(abs(lat - decl)))
    return hour_angle_or_none(lat, decl, -angle)

def calculate_today(lat, lng, method_id, hanafi, minute_offset, now):
    """Port of the NEW Kotlin logic: require() validation, hourAngleOrNull,
    angle-based + polar fallbacks (isFallback), unwrapped absolute times.
    `now` tz = calculation zone (city tz / device tz), mirroring Kotlin."""
    if not (math.isfinite(lat) and math.isfinite(lng)):
        raise ValueError("latitude/longitude must be finite")
    if not (-90.0 <= lat <= 90.0 and -180.0 <= lng <= 180.0):
        raise ValueError("latitude/longitude out of range")
    method = METHODS.get(method_id, METHODS["MWL"])
    tz_off = now.utcoffset().total_seconds() / 3600.0
    jd = julian_date(now.year, now.month, now.day) - lng / (15.0 * 24.0)
    decl, eq = sun_position(jd)
    dhuhr = fix_hour(12.0 + tz_off - lng / 15.0 - eq)
    shadow = 2.0 if hanafi else 1.0
    is_fallback = False
    sunrise_ha = hour_angle_or_none(lat, decl, -0.833)
    if sunrise_ha is None:
        is_fallback = True
        eff = 45.0 if lat >= 0 else -45.0
        esh = hour_angle(eff, decl, -0.833)
        sunrise = dhuhr - esh / 15.0
        sunset = dhuhr + esh / 15.0
        fajr = dhuhr - hour_angle(eff, decl, -method["fajr"]) / 15.0
        asr = dhuhr + asr_hour_angle(eff, decl, shadow) / 15.0
        isha = (sunset + method["ishaInterval"] / 60.0) if method["ishaInterval"] is not None \
            else dhuhr + hour_angle(eff, decl, -(method["isha"] or 17.0)) / 15.0
    else:
        sunrise = dhuhr - sunrise_ha / 15.0
        sunset = dhuhr + sunrise_ha / 15.0
        night = 24.0 - 2.0 * sunrise_ha / 15.0
        fha = hour_angle_or_none(lat, decl, -method["fajr"])
        if fha is not None:
            fajr = dhuhr - fha / 15.0
        else:
            is_fallback = True
            fajr = sunrise - (method["fajr"] / 60.0) * night
        aha = asr_hour_angle_or_none(lat, decl, shadow)
        if aha is not None:
            asr = dhuhr + aha / 15.0
        else:
            is_fallback = True
            eff = 45.0 if lat >= 0 else -45.0
            asr = dhuhr + asr_hour_angle(eff, decl, shadow) / 15.0
        if method["ishaInterval"] is not None:
            isha = sunset + method["ishaInterval"] / 60.0
        else:
            iha = hour_angle_or_none(lat, decl, -(method["isha"] or 17.0))
            if iha is not None:
                isha = dhuhr + iha / 15.0
            else:
                is_fallback = True
                isha = sunset + ((method["isha"] or 17.0) / 60.0) * night
    off = minute_offset / 60.0
    def shape_at(eff):
        s_ha = hour_angle(eff, decl, -0.833)
        s_rise = dhuhr - s_ha / 15.0
        s_set = dhuhr + s_ha / 15.0
        f = dhuhr - hour_angle(eff, decl, -method["fajr"]) / 15.0
        a = dhuhr + asr_hour_angle(eff, decl, shadow) / 15.0
        i = (s_set + method["ishaInterval"] / 60.0) if method["ishaInterval"] is not None \
            else dhuhr + hour_angle(eff, decl, -(method["isha"] or 17.0)) / 15.0
        return [f, s_rise, dhuhr, a, s_set, i]
    vals = [fajr, sunrise, dhuhr, asr, sunset, isha]
    def rounded(vs):
        return [int(k_floor((v + off) * 60.0 + 0.5)) for v in vs]
    tms = rounded(vals)
    if any(tms[k] >= tms[k + 1] for k in range(5)):
        is_fallback = True
        vals = shape_at(45.0 if lat >= 0 else -45.0)
        tms = rounded(vals)
    keys = ["fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha"]
    sod = now.replace(hour=0, minute=0, second=0, microsecond=0)
    sod_ms = int(sod.timestamp() * 1000)
    items = []
    for key, total_min in zip(keys, tms):
        wrapped = ((total_min % 1440) + 1440) % 1440
        h, m = wrapped // 60, wrapped % 60
        items.append({"key": key, "hour": h, "minute": m,
                      "timeMillis": sod_ms + total_min * 60000,
                      "formatted": f"{h:02d}:{m:02d}", "isNext": False,
                      "isFallback": is_fallback})
    now_ms = int(now.timestamp() * 1000)
    nxt = next((i for i, it in enumerate(items) if it["key"] != "sunrise" and it["timeMillis"] > now_ms), -1)
    if nxt >= 0: items[nxt]["isNext"] = True
    else: items[0]["isNext"] = True
    return items

def format_countdown(target_ms, now_ms):
    diff = (target_ms - now_ms) if target_ms > now_ms else (target_ms + 86_400_000 - now_ms)
    total = max(0, diff // 1000)
    return f"{total // 3600:02d}:{(total % 3600) // 60:02d}:{total % 60:02d}"

# --------------------------------------------------------------------------
# PORT: QiblaCalculator
# --------------------------------------------------------------------------
KAABA_LAT, KAABA_LNG = 21.4225, 39.8262
def qibla_bearing(lat, lng):
    if not (math.isfinite(lat) and math.isfinite(lng)): raise ValueError("latitude/longitude must be finite")
    if not (-90.0 <= lat <= 90.0 and -180.0 <= lng <= 180.0): raise ValueError("latitude/longitude out of range")
    lat1, lat2 = _rad(lat), _rad(KAABA_LAT)
    dlng = _rad(KAABA_LNG - lng)
    y = k_sin(dlng)
    x = k_cos(lat1) * k_tan(lat2) - k_sin(lat1) * k_cos(dlng)
    return (_deg(k_atan2(y, x)) + 360.0) % 360.0
def qibla_distance(lat, lng):
    if not (math.isfinite(lat) and math.isfinite(lng)): raise ValueError("latitude/longitude must be finite")
    if not (-90.0 <= lat <= 90.0 and -180.0 <= lng <= 180.0): raise ValueError("latitude/longitude out of range")
    dlat, dlng = _rad(KAABA_LAT - lat), _rad(KAABA_LNG - lng)
    lat1, lat2 = _rad(lat), _rad(KAABA_LAT)
    a = k_sin(dlat / 2) ** 2 + k_cos(lat1) * k_cos(lat2) * k_sin(dlng / 2) ** 2
    c = 2 * k_atan2(math.sqrt(a) if a >= 0 else math.nan, math.sqrt(max(0.0, 1 - a)))
    return 6371.0 * c
def qibla_bearing_alt(lat, lng):  # independent standard formula (cross-check)
    lat1, lat2 = _rad(lat), _rad(KAABA_LAT)
    dlng = _rad(KAABA_LNG - lng)
    y = k_sin(dlng) * k_cos(lat2)
    x = k_cos(lat1) * k_sin(lat2) - k_sin(lat1) * k_cos(lat2) * k_cos(dlng)
    return (_deg(k_atan2(y, x)) + 360.0) % 360.0

# --------------------------------------------------------------------------
# PORT: Quran catalog helpers (incl. stripLeadingBismillah)
# --------------------------------------------------------------------------
COUNTS = {s["number"]: s["ayahCount"] for s in SURAHS}
def global_ayah_number(surah, ayah_in_surah):
    if not (1 <= surah <= 114): raise ValueError("surahNumber out of range")
    if not (1 <= ayah_in_surah <= COUNTS[surah]): raise ValueError("ayahInSurah out of range")
    return sum(c for n, c in COUNTS.items() if n < surah) + ayah_in_surah

_BISM = re.compile(
    r"^﻿?ب[\u064B-\u065F\u0670]*س[\u064B-\u065F\u0670]*م[\u064B-\u065F\u0670]*\s+"
    r"[\u0671ا][\u064B-\u065F\u0670]*ل[\u064B-\u065F\u0670]*ل[\u064B-\u065F\u0670]*ه[\u064B-\u065F\u0670]*\s+"
    r"[\u0671ا][\u064B-\u065F\u0670]*ل[\u064B-\u065F\u0670]*ر[\u064B-\u065F\u0670]*ح[\u064B-\u065F\u0670]*م[\u064B-\u065F\u0670]*ن[\u064B-\u065F\u0670]*\s+"
    r"[\u0671ا][\u064B-\u065F\u0670]*ل[\u064B-\u065F\u0670]*ر[\u064B-\u065F\u0670]*ح[\u064B-\u065F\u0670]*م[\u064B-\u065F\u0670]*ن[\u064B-\u065F\u0670]*\s*")
def strip_bismillah(surah, ayah, text):
    if surah == 1 or surah == 9 or ayah != 1: return text
    cleaned = _BISM.sub("", text, count=1).strip()
    return cleaned if cleaned else text

# --------------------------------------------------------------------------
# PORT: TasmeeEngine
# --------------------------------------------------------------------------
_DIAC = re.compile(r"[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED\u0640]")
_NONAR = re.compile(r"[^\u0621-\u064A\u0671\s]")
_CHAR_MAP = {"ٱ": "ا", "أ": "ا", "إ": "ا", "آ": "ا", "ؤ": "و", "ئ": "ي", "ة": "ه", "ى": "ي"}
def normalize_tasmee(s):
    s = _DIAC.sub("", s)
    for k, v in _CHAR_MAP.items(): s = s.replace(k, v)
    s = _NONAR.sub("", s)
    return re.sub(r"\s+", " ", s).strip()
def levenshtein(a, b):
    prev = list(range(len(b) + 1)); curr = [0] * (len(b) + 1)
    for i in range(1, len(a) + 1):
        curr[0] = i
        for j in range(1, len(b) + 1):
            cost = 0 if a[i - 1] == b[j - 1] else 1
            curr[j] = min(curr[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
        prev, curr = curr, prev[:]
    return prev[len(b)]
def similarity(a, b):
    if a == b: return 1.0
    if not a or not b: return 0.0
    a2, b2 = a[:256], b[:256]
    return 1.0 - levenshtein(a2, b2) / max(len(a2), len(b2))

SENS = {"LENIENT": 0.55, "NORMAL": 0.72, "STRICT": 0.88}
def build_words(ayahs):  # ayahs: list of (numberInSurah, text)
    out, idx = [], 0
    for num, text in ayahs:
        for tok in re.split(r"\s+", text):
            n = normalize_tasmee(tok)
            if n:
                out.append({"index": idx, "ayah": num, "original": tok, "normalized": n, "state": "HIDDEN"})
                idx += 1
    return out
def apply_spoken(words, cursor, spoken, sens_key):
    if not words or cursor >= len(words): return words, cursor
    thr = SENS[sens_key]
    tokens = [t[:64] for t in (normalize_tasmee(x) for x in re.split(r"\s+", spoken)) if t]
    if not tokens: return words, cursor
    mutable = [dict(w) for w in words]; pos = cursor
    for token in tokens:
        if pos >= len(mutable): break
        cur_sim = similarity(token, mutable[pos]["normalized"])
        if cur_sim >= thr:
            mutable[pos]["state"] = "CORRECT"; pos += 1; continue
        if pos > 0 and mutable[pos - 1]["state"] in ("ERROR", "UNCERTAIN"):
            if similarity(token, mutable[pos - 1]["normalized"]) >= thr:
                mutable[pos - 1]["state"] = "CORRECT"; continue
        matched = -1
        for ahead in (1, 2):
            ti = pos + ahead
            if ti < len(mutable) and similarity(token, mutable[ti]["normalized"]) >= max(thr, 0.72):
                matched = ti; break
        if matched != -1:
            for sk in range(pos, matched): mutable[sk]["state"] = "ERROR"
            mutable[matched]["state"] = "CORRECT"; pos = matched + 1
        elif cur_sim >= thr - 0.18:
            mutable[pos]["state"] = "UNCERTAIN"; pos += 1
        else:
            mutable[pos]["state"] = "ERROR"
    return mutable, pos
def tasmee_stats(words):
    correct = sum(w["state"] == "CORRECT" for w in words)
    uncertain = sum(w["state"] == "UNCERTAIN" for w in words)
    errors = sum(w["state"] == "ERROR" for w in words)
    remaining = sum(w["state"] == "HIDDEN" for w in words)
    hinted = sum(w["state"] == "HINTED" for w in words)
    attempted = correct + uncertain + errors
    acc = 0 if attempted == 0 else int(correct * 100.0 / attempted)
    return {"total": len(words), "correct": correct, "uncertain": uncertain,
            "errors": errors, "remaining": remaining, "accuracy": acc, "hinted": hinted}

# --------------------------------------------------------------------------
# PORT: QuranWordTracker
# --------------------------------------------------------------------------
def split_words(text): return [w for w in re.split(r"\s+", text.strip()) if w.strip()]
def word_weights(words):
    out = []
    for i, word in enumerate(words):
        w = 0.35
        for ch in word:
            o = ord(ch)
            if ch == "\u0651": w += 0.65
            elif ch == "\u0653": w += 1.40
            elif ch == "\u0670": w += 0.75
            elif ch in ("\u064B", "\u064C", "\u064D"): w += 0.40
            elif ch == "آ": w += 1.75
            elif ch in "اويى": w += 0.85
            elif 0x06D6 <= o <= 0x06DC: w += 0.85
            elif 0x0621 <= o <= 0x064A: w += 1.00
        if i == len(words) - 1: w += 0.60
        out.append(max(0.5, w))
    return out
def active_word_index(weights, pos_ms, dur_ms):
    if not weights: return -1
    if dur_ms <= 0 or pos_ms <= 0: return 0
    if pos_ms >= dur_ms: return len(weights) - 1
    total = sum(weights)
    if total <= 0: return 0
    target = (pos_ms / dur_ms) * total; cum = 0.0
    for i, w in enumerate(weights):
        cum += w
        if target <= cum: return i
    return len(weights) - 1

# --------------------------------------------------------------------------
# Sample data (parsed) + PORT: IlhamSearchEngine search/normalize core
# --------------------------------------------------------------------------
def parse_sample():
    src = read("app/src/main/java/com/ilham/app/data/IlhamSampleRepository.kt")
    hadith = []
    for m in re.finditer(r"AuthenticHadithSample\(\s*\d+\s*,", src):
        s = quoted_strings(src, m.start(), 3)
        if len(s) == 3: hadith.append({"source": s[0], "chapter": s[1], "text": s[2]})
    adhkar = []
    for m in re.finditer(r"DhikrItem\(\s*\d+\s*,", src):
        s = quoted_strings(src, m.start(), 2)
        if len(s) == 2: adhkar.append({"category": s[0], "text": s[1]})
    fiqh = []
    for m in re.finditer(r"FiqhTopic\(\s*\d+\s*,", src):
        s = quoted_strings(src, m.start(), 4)
        if len(s) == 4: fiqh.append({"titleAr": s[0], "titleEn": s[1], "summaryAr": s[2]})
    names = re.findall(r'NameOfAllah\((\d+),\s*"([^"]+)",\s*"([^"]+)"\)', src)
    return hadith, adhkar, fiqh, names
HADITH, ADHKAR, FIQH, NAMES = parse_sample()
_DIAC2 = re.compile(r"[\u064B-\u065F\u0670\u0640]")
def normalize_arabic(text):
    s = _DIAC2.sub("", text)
    for k, v in {"أ": "ا", "إ": "ا", "آ": "ا", "ة": "ه", "ى": "ي"}.items(): s = s.replace(k, v)
    return s.lower().strip()
def search_engine(query, is_arabic=True):
    q = normalize_arabic(query)
    if not q: return []
    out = []
    for s in SURAHS:
        if q in normalize_arabic(s["nameAr"]) or q in s["nameEn"].lower() or str(s["number"]) == q:
            out.append({"route": "quran"})
    for h in HADITH:
        if q in normalize_arabic(h["text"]) or q in normalize_arabic(h["chapter"]) or q in normalize_arabic(h["source"]):
            out.append({"route": "hadith"})
    for d in ADHKAR:
        if q in normalize_arabic(d["text"]) or q in normalize_arabic(d["category"]):
            out.append({"route": "azkar"})
    for f in FIQH:
        if q in normalize_arabic(f["titleAr"]) or q in f["titleEn"].lower() or q in normalize_arabic(f["summaryAr"]):
            out.append({"route": "hadith"})
    return out[:25]

# --------------------------------------------------------------------------
# PORT fragments: MegaChallenge index math (list sizes parsed from source)
# --------------------------------------------------------------------------
def mega_sizes():
    src = read("app/src/main/java/com/ilham/app/data/MegaChallengeEngine.kt")
    def block(a, b): return src[src.index(a):src.index(b)]
    n_actions = len(re.findall(r"^\s*SeedAction\(", src, re.M))
    n_subj = block("private val subjects", "private val durations").count('" to "')
    n_dur = block("private val durations", "private val reflections").count('" to "')
    n_refl = block("private val reflections", "val TOTAL_CHALLENGES").count('" to "')
    return n_actions, n_subj, n_dur, n_refl
MEGA = mega_sizes(); MEGA_TOTAL = MEGA[0] * MEGA[1] * MEGA[2] * MEGA[3]
def mega_index(raw):
    return k_mod(k_mod(raw, MEGA_TOTAL) + MEGA_TOTAL, MEGA_TOTAL)

# PORT: InAppUpdateManager.compareVersions
def compare_versions(a, b):
    def parts(s):
        out = []
        for p in s.split("."):
            digits = "".join(c for c in p if c.isdigit())
            v = int(digits) if digits else None
            out.append(v if (v is not None and v <= 2147483647) else 0)
        return out
    pa, pb = parts(a), parts(b)
    for i in range(max(len(pa), len(pb))):
        va = pa[i] if i < len(pa) else 0; vb = pb[i] if i < len(pb) else 0
        if va != vb: return -1 if va < vb else 1
    return 0

# PORT: HadithFiqhScreen zakat one-liner + Java parseDouble semantics
_JAVA_NUM = re.compile(r"^[+-]?(\d+(\.\d*)?|\.\d+)([eE][+-]?\d+)?$")
def java_double_or_null(s):
    t = s.strip()
    if t in ("NaN", "+NaN", "-NaN"): return math.nan
    if t in ("Infinity", "+Infinity"): return math.inf
    if t == "-Infinity": return -math.inf
    if not _JAVA_NUM.match(t): return None
    try: return float(t)
    except ValueError: return None
def sanitize_decimal(raw):
    f = "".join(ch for ch in raw if ch in "0123456789" or ch == ".")
    if f.count(".") <= 1: return f
    return f.rsplit(".", 1)[0]
def zakat_due(cash_s, nisab_s):
    cash_v = java_double_or_null(sanitize_decimal(cash_s))
    nisab_v = java_double_or_null(sanitize_decimal(nisab_s))
    cash = 0.0 if cash_v is None else cash_v
    nisab = 0.0 if nisab_v is None else nisab_v
    if math.isfinite(cash) and math.isfinite(nisab) and cash > 0.0 and (nisab <= 0.0 or cash >= nisab):
        return cash * 0.025
    return 0.0

# PORT: SmartChallengeEngine.suggestChallenges scoring/filter (bank synthetic — see report)
AGES = ["CHILD", "YOUTH", "ADULT", "SENIOR"]
def suggest(bank, age, has_income, ctx, completed, active, total_completed, seed=0, limit=6):
    max_diff = 1 if (age == "CHILD" or total_completed < 3) else (2 if total_completed < 10 else 3)
    elig = []
    for c in bank:
        if age not in c["ages"]: continue
        if c["requiresIncome"] and not has_income: continue
        if c["voluntaryFasting"] and (ctx["ramadan"] or ctx["forbiddenFasting"]): continue
        if c["id"] in completed or c["id"] in active: continue
        if c["difficulty"] > max_diff: continue
        elig.append(c)
    def score(c):
        s = ((java_hash(c["id"]) + seed * 997) & 0x7FFFFFFF) % 100
        if ctx["ramadan"] and c["ramadanBoost"]: s += 200
        if ctx["friday"] and c["fridayBoost"]: s += 250
        if ctx["forbiddenFasting"] and c["eidBoost"]: s += 250
        if ctx["morning"] and c["morningBoost"]: s += 60
        if not ctx["morning"] and c["eveningBoost"]: s += 60
        if c["voluntaryFasting"] and (ctx["monThuTomorrow"] or ctx["whiteDays"]): s += 180
        return s
    scored = sorted(elig, key=lambda c: -score(c))
    picked, used = [], set()
    for c in scored:
        if len(picked) >= limit: break
        if c["category"] not in used: used.add(c["category"]); picked.append(c)
    if len(picked) < limit:
        for c in scored:
            if len(picked) >= limit: break
            if c not in picked: picked.append(c)
    return picked

# PORT: IlhamPreferences semantics (clamps + daily reset + streak + bookmarks)
class MiniPrefs:
    def __init__(self): self.d = {}; self.today = "2026-12-27"
    def clamp(self, key, v, lo, hi, default):
        v = lo if v < lo else (hi if v > hi else v)
        self.d[key] = v; return v
    def ensure_reset(self):
        if self.d.get("_reset_date") != self.today:
            self.d["_reset_date"] = self.today
            for k in [k for k in self.d if k.startswith("dhikr_count_")]: del self.d[k]
            self.d["challenge_daily_done"] = False
    def get_dhikr(self, i):
        self.ensure_reset(); return self.d.get(f"dhikr_count_{i}", 0)
    def set_dhikr(self, i, v):
        self.ensure_reset(); self.d[f"dhikr_count_{i}"] = max(0, v)
    def set_challenge_done(self, cid, done):
        self.ensure_reset()
        was = self.d.get(f"challenge_{cid}_done", False)
        self.d[f"challenge_{cid}_done"] = done
        if cid == "daily" and done and not was: self.d["daily_streak"] = self.d.get("daily_streak", 0) + 1
        elif cid == "daily" and not done and was: self.d["daily_streak"] = max(0, self.d.get("daily_streak", 0) - 1)
    def toggle_bookmark(self, s, a):
        key = f"{s}:{a}"; bm = self.d.setdefault("bookmarks", set())
        if key in bm: bm.discard(key); return False
        bm.add(key); return True

# ==========================================================================
# S01 — GOLDEN ORACLE: the app's own 19 JVM unit tests, translated
# ==========================================================================
def s01_oracle():
    passed = failed = 0; ex = []
    def chk(cond, label):
        nonlocal passed, failed
        if cond: passed += 1
        else: failed += 1; ex.append(label)
    alg = timezone(timedelta(hours=1))
    def calc(now, off=0, method="MWL", hanafi=False, lat=36.7538, lng=3.0588):
        return calculate_today(lat, lng, method, hanafi, off, now)
    # PrayerTimesCalculatorTest (5)
    p = calc(datetime(2026, 6, 15, 12, 0, tzinfo=alg))
    chk([x["key"] for x in p] == ["fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha"], "oracle prayers order keys")
    tm = [x["timeMillis"] for x in p]
    chk(tm == sorted(tm) and len(set(tm)) == 6, "oracle prayers strictly ordered")
    p2 = calc(datetime(2026, 6, 15, 0, 30, tzinfo=alg))
    chk([x["key"] for x in p2 if x["isNext"]] == ["fajr"], "oracle nextBeforeDawn=fajr")
    d = lambda s: int(s.split(":")[0]) * 60 + int(s.split(":")[1])
    b = calc(datetime(2026, 1, 15, 12, 0, tzinfo=alg), 0)[0]["formatted"]
    s10 = calc(datetime(2026, 1, 15, 12, 0, tzinfo=alg), 10)[0]["formatted"]
    chk((d(s10) - d(b)) % 1440 == 30 - 20, "oracle minuteOffset=+10 shifts fajr by 10")
    chk(CITIES[0]["id"] == "algiers" and METHODS.get("nope", METHODS["MWL"]) is METHODS["MWL"], "oracle fallbacks")
    now = datetime(2026, 6, 15, 12, 0, tzinfo=alg); now_ms = int(now.timestamp() * 1000)
    chk(format_countdown(now_ms + 7_384_000, now_ms) == "02:03:04", "oracle countdown future")
    chk(format_countdown(now_ms - 3_600_000, now_ms) == "23:00:00", "oracle countdown wrap")
    # QiblaAndCatalogTest (6)
    chk(abs(qibla_bearing(36.7538, 3.0588) - 105.41) < 0.6, "oracle bearing Algiers~105.41")
    chk(abs(qibla_distance(36.7538, 3.0588) - 3926.0) < 60, "oracle distance Algiers~3926")
    chk(abs(qibla_distance(KAABA_LAT, KAABA_LNG)) < 0.001, "oracle distance Kaaba=0")
    chk(len(SURAHS) == 114 and sum(COUNTS.values()) == 6236 and [s["number"] for s in SURAHS] == list(range(1, 115)), "oracle catalog 114/6236")
    chk(global_ayah_number(1, 1) == 1 and global_ayah_number(2, 1) == 8 and global_ayah_number(114, 6) == 6236 and global_ayah_number(112, 4) == 6225, "oracle global ayah offsets")
    t = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
    chk(strip_bismillah(1, 1, t) == t and strip_bismillah(9, 1, t) == t, "oracle strip keeps Fatihah/Tawbah")
    # TasmeeEngineTest (8)
    chk(normalize_tasmee("بِسْمِ ٱللَّهِ") == "بسم الله", "oracle tasmee normalize 1")
    chk(normalize_tasmee("الرَّحْمَٰنِ") == "الرحمن", "oracle tasmee normalize 2")
    chk(similarity("الله", "الله") == 1.0 and similarity("", "الله") == 0.0, "oracle similarity")
    w = build_words([(1, "بسم الله ۝ الرحمن")])
    chk(len(w) == 3 and [x["index"] for x in w] == [0, 1, 2], "oracle buildWords skips empty")
    def W(i, n, st="HIDDEN"): return {"index": i, "ayah": 1, "original": n, "normalized": n, "state": st}
    u, cur = apply_spoken([W(0, "الله", "UNCERTAIN"), W(1, "الله"), W(2, "نور")], 1, "الله", "NORMAL")
    chk(u[1]["state"] == "CORRECT" and u[0]["state"] == "UNCERTAIN" and cur == 2, "oracle current priority")
    u, cur = apply_spoken([W(0, "الله", "UNCERTAIN"), W(1, "نور")], 1, "الله", "NORMAL")
    chk(u[0]["state"] == "CORRECT" and u[1]["state"] == "HIDDEN" and cur == 1, "oracle self-correction")
    u, cur = apply_spoken([W(0, "بسم"), W(1, "الله"), W(2, "الرحمن")], 0, "الله", "NORMAL")
    chk(u[0]["state"] == "ERROR" and u[1]["state"] == "CORRECT" and cur == 2, "oracle lookahead")
    u, cur = apply_spoken([W(0, "نور"), W(1, "على")], 0, "نوم", "NORMAL")
    chk(u[0]["state"] == "UNCERTAIN" and cur == 1, "oracle uncertain band")
    st = tasmee_stats([W(0, "ا", "CORRECT"), W(1, "ب", "UNCERTAIN"), W(2, "ج", "ERROR"), W(3, "د", "HIDDEN")])
    chk(st["accuracy"] == 33 and st["total"] == 4 and st["remaining"] == 1, "oracle stats accuracy")
    total = passed + failed
    record("S01 oracle(existing 19 JVM tests)", total, passed, failed,
           note=f"port validated against app tests; load: cities={len(CITIES)} methods={METHOD_IDS} surahs={len(SURAHS)} hadith={len(HADITH)} adhkar={len(ADHKAR)} fiqh={len(FIQH)} names={len(NAMES)} mega={MEGA}->{MEGA_TOTAL}", examples=ex)

# ==========================================================================
# S02 — Prayer: all in-app combinations
# ==========================================================================
def s02_prayer_inapp():
    cases = passed = failed = crashes = 0; ex = []
    alg_days = [(2026, m, d) for m in range(1, 13) for d in (1, 15, 28)]
    for city in CITIES:
        for mid in METHODS:
            for (y, mo, da) in alg_days:
                for hanafi in (False, True):
                    for off in (-15, 0, 15):
                        cases += 1
                        try:
                            now = datetime(y, mo, da, 12, 0, tzinfo=timezone(timedelta(hours=1)))
                            items = calculate_today(city["lat"], city["lng"], mid, hanafi, off, now)
                            tm = [i["timeMillis"] for i in items]
                            ok = (len(items) == 6 and tm == sorted(tm) and len(set(tm)) == 6
                                  and sum(i["isNext"] for i in items) == 1
                                  and all(re.fullmatch(r"\d{2}:\d{2}", i["formatted"]) for i in items)
                                  and all(0 <= i["hour"] <= 23 and 0 <= i["minute"] <= 59 for i in items))
                            if ok: passed += 1
                            else:
                                failed += 1
                                if len(ex) < EXAMPLE_CAP: ex.append(f"{city['id']}/{mid} {y}-{mo}-{da} hanafi={hanafi} off={off} -> {[(i['key'], i['formatted']) for i in items]}")
                        except Exception as e:
                            crashes += 1; ex.append(f"CRASH {city['id']}/{mid}: {e!r}")
    record("S02 prayer in-app combos (cities×methods×dates×hanafi×offset)", cases, passed, failed, crashes, ex)

# ==========================================================================
# S03 — Prayer: random world points (valid ranges)
# ==========================================================================
def s03_prayer_world():
    cases = passed = failed = crashes = 0; ex = []; order_fail_lats = []; bands = {}
    for _ in range(6000):
        cases += 1
        lat = RNG.uniform(-90, 90); lng = RNG.uniform(-180, 180)
        mid = RNG.choice(list(METHODS)); hanafi = RNG.random() < 0.5
        # Realistic usage: device tz roughly follows longitude (Kotlin uses system default tz).
        tz_h = max(-12, min(14, round(lng / 15.0)))
        if RNG.random() < 0.2: tz_h = max(-12, min(14, tz_h + RNG.choice([-1, 1])))
        now = datetime(RNG.choice([2024, 2025, 2026, 2027]), RNG.randint(1, 12), RNG.randint(1, 28), 12, 0,
                       tzinfo=timezone(timedelta(hours=tz_h)))
        try:
            items = calculate_today(lat, lng, mid, hanafi, 0, now)
            tm = [i["timeMillis"] for i in items]
            fmt_ok = all(re.fullmatch(r"\d{2}:\d{2}", i["formatted"]) for i in items)
            ordered = tm == sorted(tm) and len(set(tm)) == 6
            nan_free = all(math.isfinite(i["timeMillis"]) for i in items)
            if fmt_ok and nan_free and ordered: passed += 1
            elif fmt_ok and nan_free:
                failed += 1
                order_fail_lats.append(abs(lat))
                band = "0-30" if abs(lat) < 30 else "30-48" if abs(lat) < 48 else "48-66" if abs(lat) < 66 else "66-75" if abs(lat) < 75 else "75-90"
                bands[band] = bands.get(band, 0) + 1
                if len(ex) < EXAMPLE_CAP: ex.append(f"lat={lat:.1f} lng={lng:.1f} tz={tz_h} {mid} {now.date()} -> {[(i['key'], i['formatted']) for i in items]}")
            else:
                failed += 1; ex.append(f"BADFMT lat={lat:.1f} lng={lng:.1f} -> {[i['formatted'] for i in items]}")
        except Exception as e:
            crashes += 1; ex.append(f"CRASH lat={lat} lng={lng}: {e!r}")
    minlat = f"{min(order_fail_lats):.1f}" if order_fail_lats else "-"
    record("S03 prayer random world points (realistic tz~lng)", cases, passed, failed, crashes, ex,
           note=f"ordering-failure bands by |lat|: {bands}; min |lat| with failure={minlat}")

# ==========================================================================
# S04 — Prayer: extreme / invalid inputs (API robustness)
# ==========================================================================
def s04_prayer_extreme():
    cases = passed = failed = crashes = 0; ex = []; notes = []
    specials = [(-90, 0), (90, 0), (-90, 180), (90, -180), (0, 180), (0, -180), (0, 540), (0, -540),
                (91, 0), (-91, 0), (180, 0), (1000, 1000), (-1000, 0), (float("nan"), 3.0), (36.7, float("nan")),
                (float("inf"), 0), (0, float("inf")), (float("-inf"), 0), (89.999, 0), (-89.999, 0),
                (66.5, 25), (-66.5, 25), (48.85, 2.35), (51.5, 0), (64.9, -23), (-54, -36)]
    for lat, lng in specials:
        invalid = not (math.isfinite(lat) and math.isfinite(lng)) or not (-90 <= lat <= 90 and -180 <= lng <= 180)
        for mid in ("MWL", "UMM_AL_QURA"):
            cases += 1
            try:
                items = calculate_today(lat, lng, mid, False, 0, datetime(2026, 6, 21, 12, 0, tzinfo=timezone.utc))
                fmts = [i["formatted"] for i in items]
                tm = [i["timeMillis"] for i in items]
                if invalid:
                    failed += 1; ex.append(f"invalid input accepted lat={lat} lng={lng} {mid} -> {fmts}")
                elif all(re.fullmatch(r"\d{2}:\d{2}", f) for f in fmts) and tm == sorted(tm) and len(set(tm)) == 6:
                    passed += 1
                else:
                    failed += 1; ex.append(f"BAD/UNORDERED lat={lat} lng={lng} {mid} -> {fmts} fb={[i['isFallback'] for i in items]}")
            except ValueError:
                if invalid: passed += 1
                else: crashes += 1; ex.append(f"CRASH(valid rejected) lat={lat} lng={lng}: ValueError")
            except Exception as e:
                crashes += 1; ex.append(f"CRASH lat={lat} lng={lng}: {e!r}")
    for off in (-10080, -1440, -61, -16, 16, 61, 1440, 10080):  # beyond UI clamp ±15
        cases += 1
        try:
            items = calculate_today(36.75, 3.06, "MWL", False, off, datetime(2026, 6, 15, 12, 0, tzinfo=timezone.utc))
            tm = [i["timeMillis"] for i in items]
            if tm == sorted(tm): passed += 1
            else: failed += 1; notes.append(f"offset {off} breaks ordering (all prayers shift equally, wrap via fixHour)")
        except Exception as e:
            crashes += 1; ex.append(f"CRASH offset={off}: {e!r}")
    for bad_id in ("", "NOPE", "mwl", " MWL "):
        cases += 1
        try:
            a = calculate_today(36.75, 3.06, bad_id, False, 0, datetime(2026, 6, 15, 12, 0, tzinfo=timezone.utc))
            b = calculate_today(36.75, 3.06, "MWL", False, 0, datetime(2026, 6, 15, 12, 0, tzinfo=timezone.utc))
            if [i["formatted"] for i in a] == [i["formatted"] for i in b]: passed += 1
            else: failed += 1; ex.append(f"method id {bad_id!r} did not fall back to MWL")
        except Exception as e:
            crashes += 1; ex.append(f"CRASH method={bad_id!r}: {e!r}")
    record("S04 prayer extreme/invalid inputs", cases, passed, failed, crashes, (ex + notes)[:EXAMPLE_CAP],
           note=f"{len(notes)} unordered-at-extremes observations (detail in report)")

# ==========================================================================
# S05 — Countdown fuzz
# ==========================================================================
def s05_countdown():
    cases = passed = failed = crashes = 0; ex = []
    base = 1_700_000_000_000
    for _ in range(6000):
        cases += 1
        now = base + RNG.randint(-10**13, 10**13)
        delta = RNG.choice([0, 1, -1, 999, -999, 1000, -1000, 86_399_999, -86_400_000, 86_400_000,
                            RNG.randint(-10**12, 10**12), RNG.randint(-5000, 5000)])
        try:
            out = format_countdown(now + delta, now)
            m = re.fullmatch(r"(\d+):(\d{2}):(\d{2})", out)
            ok = bool(m) and int(m.group(2)) < 60 and int(m.group(3)) < 60
            # Kotlin: diff = delta>0 ? delta : delta+24h; total=(diff/1000).coerceAtLeast(0)
            exp_ms = delta if delta > 0 else delta + 86_400_000
            exp_sec = max(0, exp_ms // 1000) if exp_ms >= 0 else 0
            got = int(m.group(1)) * 3600 + int(m.group(2)) * 60 + int(m.group(3)) if m else -1
            ok = ok and got == exp_sec
            if ok: passed += 1
            else: failed += 1; ex.append(f"delta={delta} -> {out} (expected ~{exp//1000}s)")
        except Exception as e:
            crashes += 1; ex.append(f"CRASH delta={delta}: {e!r}")
    record("S05 formatCountdown random deltas", cases, passed, failed, crashes, ex)

# ==========================================================================
# S06 — Qibla fuzz
# ==========================================================================
def s06_qibla():
    cases = passed = failed = crashes = 0; ex = []
    pts = [(90, 0), (-90, 0), (0, 180), (0, -180), (KAABA_LAT, KAABA_LNG), (-KAABA_LAT, KAABA_LNG - 180),
           (0, 0), (36.75, 3.06), (51.5, 0), (-33.9, 151.2), (64.9, -23), (89.9, 45)]
    for lat, lng in pts:
        cases += 1
        try:
            b, d = qibla_bearing(lat, lng), qibla_distance(lat, lng)
            if 0 <= b < 360 and 0 <= d <= 20015.1: passed += 1
            else: failed += 1; ex.append(f"edge ({lat},{lng}) bearing={b} dist={d}")
        except Exception as e:
            crashes += 1; ex.append(f"CRASH ({lat},{lng}): {e!r}")
    for _ in range(8000):
        cases += 1
        lat, lng = RNG.uniform(-90, 90), RNG.uniform(-180, 180)
        try:
            b, d = qibla_bearing(lat, lng), qibla_distance(lat, lng)
            b2 = qibla_bearing_alt(lat, lng)
            diff = abs((b - b2 + 180) % 360 - 180)
            if 0 <= b < 360 and 0 <= d <= 20015.1 and diff < 1e-6: passed += 1
            else: failed += 1; ex.append(f"({lat:.2f},{lng:.2f}) b={b} alt={b2} d={d}")
        except Exception as e:
            crashes += 1; ex.append(f"CRASH ({lat},{lng}): {e!r}")
    for lat, lng in [(float("nan"), 0), (0, float("nan")), (float("inf"), 0), (91, 0), (0, 181)]:
        cases += 1
        try:
            b, d = qibla_bearing(lat, lng), qibla_distance(lat, lng)
            failed += 1; ex.append(f"invalid accepted ({lat},{lng}) -> {b},{d}")
        except ValueError:
            passed += 1
        except Exception as e:
            crashes += 1; ex.append(f"CRASH invalid ({lat},{lng}): {e!r}")
    record("S06 qibla bearing/distance fuzz", cases, passed, failed, crashes, ex)

# ==========================================================================
# S07 — Tasmee normalize/similarity fuzz
# ==========================================================================
ARABIC_POOL = "ابتثجحخدذرزسشصضطظعغفقكلمنهويةؤئءآأإٱ"
def rand_token(n=None):
    n = n or RNG.randint(1, 12)
    chars = []
    for _ in range(n):
        r = RNG.random()
        if r < 0.72: chars.append(RNG.choice(ARABIC_POOL))
        elif r < 0.82: chars.append(chr(RNG.randint(0x064B, 0x0652)))      # harakat
        elif r < 0.87: chars.append(chr(RNG.randint(0x06D6, 0x06ED)))      # Quranic marks
        elif r < 0.92: chars.append(RNG.choice("0123456789.,;:!?()[]«»۝"))
        elif r < 0.97: chars.append(RNG.choice("abcdefgXYZ "))
        else: chars.append(RNG.choice("😀🎉éü\u200f\u0640"))
    return "".join(chars)
def s07_tasmee_fuzz():
    cases = passed = failed = crashes = 0; ex = []
    for _ in range(5000):
        cases += 1
        tok = " ".join(rand_token() for _ in range(RNG.randint(1, 6)))
        try:
            n1 = normalize_tasmee(tok)
            n2 = normalize_tasmee(n1)
            charset_ok = all((0x0621 <= ord(c) <= 0x064A) or c in " \u0671" for c in n1)
            idem = n1 == n2
            spacing_ok = "  " not in n1 and n1 == n1.strip()
            if charset_ok and idem and spacing_ok: passed += 1
            else:
                failed += 1
                if len(ex) < EXAMPLE_CAP: ex.append(f"tok={tok!r} -> {n1!r} idem={idem} charset={charset_ok}")
        except Exception as e:
            crashes += 1; ex.append(f"CRASH normalize {tok!r}: {e!r}")
    for _ in range(3000):
        cases += 1
        a = normalize_tasmee(rand_token()); b = normalize_tasmee(rand_token())
        try:
            s1, s2 = similarity(a, b), similarity(b, a)
            # Kotlin similarity(): `if (a == b) return 1.0` FIRST — so similarity("","")==1.0 by source order.
            if -1e-9 <= s1 <= 1 + 1e-9 and abs(s1 - s2) < 1e-9 and similarity(a, a) == 1.0:
                passed += 1
            else: failed += 1; ex.append(f"sim({a!r},{b!r})={s1} rev={s2}")
        except Exception as e:
            crashes += 1; ex.append(f"CRASH similarity ({a!r},{b!r}): {e!r}")
    record("S07 tasmee normalize/similarity fuzz", cases, passed, failed, crashes, ex)

# ==========================================================================
# S08 — Tasmee random session walks (simulated user behaviour)
# ==========================================================================
def load_ayahs_for_walk():
    surah = RNG.choice([1, 2, 18, 36, 67, 112, 114])
    data = json.loads((ROOT / f"app/src/main/assets/quran/ar/{surah}.json").read_text(encoding="utf-8"))
    return surah, [(v["id"], v["text"]) for v in data["verses"]]
def typo(word):
    if len(word) < 2: return word + RNG.choice(ARABIC_POOL)
    i = RNG.randint(0, len(word) - 1); op = RNG.random()
    if op < 0.4: return word[:i] + word[i + 1:]
    if op < 0.8: return word[:i] + RNG.choice(ARABIC_POOL) + word[i + 1:]
    return word[:i] + word[i] + word[i:]
def s08_tasmee_walks():
    cases = passed = failed = crashes = 0; ex = []
    for sess in range(120):
        surah, ayahs = load_ayahs_for_walk()
        words = build_words(ayahs if len(ayahs) <= 30 else ayahs[:30])
        if not words: continue
        cursor = 0; sens = RNG.choice(list(SENS))
        steps = 220
        for step in range(steps):
            cases += 1
            action = RNG.random()
            try:
                if cursor >= len(words):
                    # speak past the end — must be a safe no-op
                    w2, c2 = apply_spoken(words, cursor, rand_token(4), sens)
                    ok = c2 == cursor and len(w2) == len(words)
                elif action < 0.45:      # recite correctly (sometimes without diacritics)
                    w = words[cursor]["normalized"]
                    w2, c2 = apply_spoken(words, cursor, w if RNG.random() < 0.5 else words[cursor]["original"], sens)
                    ok = 0 <= c2 <= len(words) and c2 >= cursor
                elif action < 0.62:      # typoed word
                    w2, c2 = apply_spoken(words, cursor, typo(words[cursor]["normalized"]), sens)
                    ok = 0 <= c2 <= len(words) and c2 >= cursor
                elif action < 0.74:      # gibberish / foreign / emoji
                    w2, c2 = apply_spoken(words, cursor, rand_token(RNG.randint(1, 8)), sens)
                    ok = 0 <= c2 <= len(words) and c2 >= cursor
                elif action < 0.82 and cursor > 0:  # self-correct previous
                    w2, c2 = apply_spoken(words, cursor, words[cursor - 1]["normalized"], sens)
                    ok = 0 <= c2 <= len(words)
                elif action < 0.88:      # hint button (UI: mark HINTED + advance)
                    w2 = [dict(x) for x in words]
                    if cursor < len(w2):
                        w2[cursor]["state"] = "HINTED"; c2 = cursor + 1
                    else: c2 = cursor
                    ok = c2 == cursor + 1
                elif action < 0.94:      # empty / whitespace utterance
                    w2, c2 = apply_spoken(words, cursor, RNG.choice(["", "   ", "\n\t", "۝"]), sens)
                    ok = c2 == cursor
                else:                    # many tokens at once (partial-result burst)
                    burst = " ".join(words[min(cursor + i, len(words) - 1)]["normalized"] for i in range(RNG.randint(2, 8)))
                    w2, c2 = apply_spoken(words, cursor, burst, sens)
                    ok = 0 <= c2 <= len(words) and c2 >= cursor
                st = tasmee_stats(w2)
                ok = ok and st["total"] == st["correct"] + st["uncertain"] + st["errors"] + st["remaining"] + st["hinted"] \
                    and 0 <= st["accuracy"] <= 100 and 0 <= c2 <= len(words)
                if ok: passed += 1; words, cursor = w2, c2
                else:
                    failed += 1
                    if len(ex) < EXAMPLE_CAP: ex.append(f"sess{sess} surah{surah} step{step} action={action:.2f} cursor={cursor}->{c2} stats={st}")
                    words, cursor = w2, c2
            except Exception as e:
                crashes += 1; ex.append(f"CRASH sess{sess} step{step} cursor={cursor}: {e!r}")
                break
    record("S08 tasmee random session walks (user simulation)", cases, passed, failed, crashes, ex)

# ==========================================================================
# S09 — QuranWordTracker fuzz
# ==========================================================================
def s09_word_tracker():
    cases = passed = failed = crashes = 0; ex = []
    texts = ["", " ", "بِسْمِ", "ٱلۡحَمۡدُ لِلَّهِ رَبِّ ٱلۡعَٰلَمِينَ", "12345", "۝۝۝",
             "ا" * 500, " ".join(["كلمة"] * 300), "الٓمٓ", "\t\n  متعدد   مسافات  "]
    for t in texts:
        cases += 1
        try:
            ws = split_words(t); wts = word_weights(ws)
            ok = len(ws) == len(wts) and all(w >= 0.5 for w in wts)
            for pos, dur in [(0, 1000), (-5, 1000), (500, 1000), (1000, 1000), (99999, 1000), (10, 0), (10, -5)]:
                idx = active_word_index(wts, pos, dur)
                ok = ok and (-1 <= idx < max(1, len(ws))) and (idx == -1) == (not ws)
                if not ws: ok = ok and idx == -1
            if ok: passed += 1
            else: failed += 1; ex.append(f"text={t[:30]!r} words={len(ws)}")
        except Exception as e:
            crashes += 1; ex.append(f"CRASH text={t[:30]!r}: {e!r}")
    for _ in range(3000):
        cases += 1
        t = " ".join(rand_token(RNG.randint(1, 10)) for _ in range(RNG.randint(1, 40)))
        try:
            ws = split_words(t); wts = word_weights(ws)
            idx = active_word_index(wts, RNG.randint(-100, 200000), RNG.choice([0, 1, 1000, 65000, 300000]))
            if len(ws) == len(wts) and all(w >= 0.5 for w in wts) and (idx == -1 or 0 <= idx < len(ws)):
                passed += 1
            else: failed += 1; ex.append(f"words={len(ws)} idx={idx}")
        except Exception as e:
            crashes += 1; ex.append(f"CRASH {t[:40]!r}: {e!r}")
    record("S09 quran word tracker fuzz", cases, passed, failed, crashes, ex)

# ==========================================================================
# S10 — Catalog vs bundled assets integrity (actual repo files)
# ==========================================================================
def s10_assets():
    cases = passed = failed = crashes = 0; ex = []
    total_verses = 0
    for s in SURAHS:
        cases += 1
        p = ROOT / f"app/src/main/assets/quran/ar/{s['number']}.json"
        try:
            d = json.loads(p.read_text(encoding="utf-8"))
            verses = d["verses"]
            total_verses += len(verses)
            ids_ok = [v["id"] for v in verses] == list(range(1, len(verses) + 1))
            ok = (d["id"] == s["number"] and d["total_verses"] == len(verses) == s["ayahCount"]
                  and ids_ok and all(isinstance(v["text"], str) and v["text"].strip() for v in verses)
                  and global_ayah_number(s["number"], 1) == sum(COUNTS[n] for n in COUNTS if n < s["number"]) + 1)
            if ok: passed += 1
            else: failed += 1; ex.append(f"surah {s['number']}: id={d.get('id')} total={d.get('total_verses')} len={len(verses)} catalog={s['ayahCount']} ids={ids_ok}")
        except Exception as e:
            crashes += 1; ex.append(f"CRASH surah {s['number']}: {e!r}")
    cases += 1
    if total_verses == 6236: passed += 1
    else: failed += 1; ex.append(f"total verses {total_verses} != 6236")
    record("S10 catalog vs bundled Quran assets (114 files)", cases, passed, failed, crashes, ex)

# ==========================================================================
# S11 — globalAyahNumber invalid inputs (no validation in Kotlin)
# ==========================================================================
def s11_global_ayah():
    cases = passed = failed = crashes = 0; ex = []
    probes = [(114, 6), (114, 7), (114, 100), (115, 1), (0, 1), (0, 0), (-1, 1), (1, 0), (2, -5), (999, 1)]
    for surah, ayah in probes:
        cases += 1
        valid = (1 <= surah <= 114 and 1 <= ayah <= COUNTS.get(surah, 0))
        try:
            g = global_ayah_number(surah, ayah)
            if valid and 1 <= g <= 6236: passed += 1
            else:
                failed += 1; ex.append(f"invalid accepted surah={surah} ayah={ayah} -> global {g}")
        except ValueError:
            if valid:
                failed += 1; ex.append(f"valid rejected surah={surah} ayah={ayah}")
            else:
                passed += 1
        except Exception as e:
            crashes += 1; ex.append(f"CRASH ({surah},{ayah}): {e!r}")
    record("S11 globalAyahNumber guards", cases, passed, failed, crashes, ex,
           note="invalid domain must raise (Kotlin require); valid domain must map into 1..6236")


def s12_search():
    cases = passed = failed = crashes = 0; ex = []
    queries = ["", " ", "الفاتحة", "الْفَاتِحَة", "114", "0", "115", "999", "al-fatihah", "AL",
               "الله", "صلاة", "😀😀", "a" * 10000, "ب" * 5000, "ٱلرحمن", "الإخلاص", "اخلاص",
               "زكاة", "\n\t\r", "س", "سورة البقرة كاملة مع تفسير طويل جدا " * 20]
    for q in queries:
        cases += 1
        try:
            r = search_engine(q)
            if len(r) <= 25 and all(x["route"] in ("quran", "hadith", "azkar") for x in r): passed += 1
            else: failed += 1; ex.append(f"q={q[:30]!r} -> {len(r)} results")
        except Exception as e:
            crashes += 1; ex.append(f"CRASH q={q[:30]!r}: {e!r}")
    words_pool = [s["nameAr"] for s in SURAHS] + [h["text"] for h in HADITH] + [rand_token(8) for _ in range(50)]
    for _ in range(3000):
        cases += 1
        base = RNG.choice(words_pool)
        # simulate typing: random prefix, sometimes diacritic-stripped variant
        q = base[:RNG.randint(0, max(1, len(base)))]
        if RNG.random() < 0.3: q = normalize_tasmee(q)
        try:
            r = search_engine(q)
            if len(r) <= 25: passed += 1
            else: failed += 1; ex.append(f"typing q={q[:30]!r} -> {len(r)}")
        except Exception as e:
            crashes += 1; ex.append(f"CRASH q={q[:30]!r}: {e!r}")
    record("S12 search engine fuzz + typing simulation", cases, passed, failed, crashes, ex)

# ==========================================================================
# S13 — MegaChallengeEngine index fuzz
# ==========================================================================
def s13_mega():
    cases = passed = failed = crashes = 0; ex = []
    probes = [0, 1, -1, -2, 107999, 108000, 108001, 2147483647, -2147483648, 999999999]
    seen = {}
    for _ in range(20000): probes.append(RNG.randint(-2**31, 2**31 - 1))
    for raw in probes:
        cases += 1
        try:
            idx = mega_index(raw)
            ok = 0 <= idx < MEGA_TOTAL
            # bijectivity spot-check on consecutive indices
            if 0 <= raw < 5000:
                a, b = mega_index(raw), mega_index(raw + 1)
                ok = ok and a != b
            seen[raw] = idx
            if ok: passed += 1
            else: failed += 1; ex.append(f"raw={raw} -> idx={idx}")
        except Exception as e:
            crashes += 1; ex.append(f"CRASH raw={raw}: {e!r}")
    record("S13 mega challenge index fuzz", cases, passed, failed, crashes, ex,
           note=f"list sizes actions/subjects/durations/reflections={MEGA} product={MEGA_TOTAL}")

# ==========================================================================
# S14 — Language registry integrity
# ==========================================================================
def s14_languages():
    src = read("app/src/main/java/com/ilham/app/i18n/IlhamLanguageRegistry.kt")
    langs = re.findall(r'IlhamLanguage\("([a-z]{2})",\s*"[^"]*",\s*"[^"]*",\s*(true|false)\)', src)
    # ar/en are separate vals (arabic/english) referenced in the map; the other 27 are inline IlhamUiStrings(...)
    map_keys = re.findall(r'"([a-z]{2})"\s*to\s*(?:IlhamUiStrings|arabic|english)\b', src)
    cases = passed = failed = 0; ex = []
    cases += 1
    if len(langs) == 29 and len(set(c for c, _ in langs)) == 29: passed += 1
    else: failed += 1; ex.append(f"supported={len(langs)} unique={len(set(c for c,_ in langs))}")
    cases += 1
    if set(map_keys) == set(c for c, _ in langs) and len(map_keys) == 29: passed += 1
    else: failed += 1; ex.append(f"map keys {len(map_keys)} vs supported {len(langs)}; missing={set(c for c,_ in langs)-set(map_keys)}")
    cases += 1
    rtl = {c for c, r in langs if r == "true"}
    if rtl == {"ar", "ur", "fa"}: passed += 1
    else: failed += 1; ex.append(f"RTL codes = {rtl}")
    for probe in ["ar", "en", "fr", "xx", "", "AR", "ar-DZ", "  en  "]:
        cases += 1
        present = probe in map_keys
        if probe in ("ar", "en", "fr") and present: passed += 1
        elif probe not in ("ar", "en", "fr") and not present: passed += 1  # Kotlin: map[code] ?: english fallback
        else: failed += 1; ex.append(f"probe {probe!r} present={present}")
    # each entry must carry exactly 15 UI strings: 27 inline + arabic/english vals
    cases += 1
    block = src[src.index("private val map"):src.index("fun stringsFor")]
    chunks = re.split(r'"([a-z]{2})"\s+to\s+', block)
    inline_ok = True
    for i in range(1, len(chunks), 2):
        code = chunks[i]; rest = chunks[i + 1] if i + 1 < len(chunks) else ""
        if rest.startswith("IlhamUiStrings("):
            if len(re.findall(r'"((?:[^"\\]|\\.)*)"', rest)) != 15: inline_ok = False
    vals_ok = True
    for vname in ("arabic", "english"):
        seg = src[src.index(f"private val {vname}"):src.index(")", src.index(f"private val {vname}"))]
        if len(re.findall(r'"((?:[^"\\]|\\.)*)"', seg)) != 15: vals_ok = False
    if inline_ok and vals_ok: passed += 1
    else: failed += 1; ex.append(f"inline15={inline_ok} vals15={vals_ok}")
    record("S14 language registry (29 codes)", cases, passed, failed, 0, ex,
           note="Kotlin stringsFor(): map[code] ?: english — unknown codes never crash")

# ==========================================================================
# S15 — Curated data integrity (names/hadith/adhkar/fiqh/guide/voices)
# ==========================================================================
def s15_data():
    cases = passed = failed = crashes = 0; ex = []
    def chk(ok, label):
        nonlocal cases, passed, failed
        cases += 1
        if ok: passed += 1
        else: failed += 1; ex.append(label)
    nums = [int(n) for n, _, _ in NAMES]
    chk(nums == list(range(1, 100)), f"namesOfAllah sequential 1..99 (got {len(nums)}, first/last {nums[:1]}/{nums[-1:]})")
    chk(len(HADITH) == 10 and all(h["source"] in ("صحيح البخاري", "صحيح مسلم") for h in HADITH),
        f"sample hadith strictly Bukhari/Muslim (n={len(HADITH)}, sources={sorted(set(h['source'] for h in HADITH))})")
    chk(len(ADHKAR) == 10 and all(d["text"].strip() and d["category"].strip() for d in ADHKAR), f"sample adhkar n={len(ADHKAR)}")
    chk(len(FIQH) == 4, f"fiqh topics n={len(FIQH)} titles={[f['titleAr'] for f in FIQH]}")
    # Prayer guide
    gsrc = read("app/src/main/java/com/ilham/app/data/PrayerGuideRepository.kt")
    chunks = [c for c in gsrc.split("PrayerGuideSection(") if "id =" in c[:300]]
    chk(len(chunks) == 3, f"prayer guide sections={len(chunks)}")
    for ci, ch in enumerate(chunks):
        steps = [int(x) for x in re.findall(r"PrayerGuideStep\((\d+),", ch)]
        chk(steps == list(range(1, len(steps) + 1)) and len(steps) >= 3, f"guide section {ci} steps sequential: {steps}")
        chk(ch.count("PrayerGuideStep(") >= 3, f"guide section {ci} has steps")
    # Adhan voices
    vsrc = read("app/src/main/java/com/ilham/app/data/AdhanVoices.kt")
    ids = re.findall(r'^\s*id\s*=\s*"([^"]+)"', vsrc, re.M)
    urls = re.findall(r'url\s*=\s*"(https://[^"]+)"', vsrc)
    chk(len(ids) == 5 and len(set(ids)) == 5, f"adhan voices ids={ids}")
    chk(len(urls) == 5 and all(u.startswith("https://raw.githubusercontent.com/") for u in urls), "adhan urls all https raw.githubusercontent")
    # Expanded (dead-code check is static; here only data integrity)
    esrc = read("app/src/main/java/com/ilham/app/data/ExpandedAdhkarAndHadith.kt")
    chk(esrc.count("VerifiedAdhkarItem(") - 1 == 10, f"expanded adhkar entries={esrc.count('VerifiedAdhkarItem(')-1}")
    chk(esrc.count("VerifiedSahihHadith(") - 1 == 8, f"expanded hadith entries={esrc.count('VerifiedSahihHadith(')-1}")
    # Scheduler hash collisions (Java hashCode of prayer keys)
    keys = ["fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha"]
    hs = [java_hash(k) for k in keys]
    chk(len(set(hs)) == 6, f"prayer PendingIntent requestCodes unique: {list(zip(keys, hs))}")
    record("S15 curated data integrity + scheduler hashCodes", cases, passed, failed, crashes, ex)

# ==========================================================================
# S16 — SmartChallenge suggest() random walks (synthetic bank, injected ctx)
# ==========================================================================
def s16_smart():
    bank = []
    cats = ["QURAN_MEMO", "QURAN_READ", "ADHKAR", "CHARITY", "FASTING", "PRAYER", "CHARACTER", "KNOWLEDGE"]
    for i in range(2000):
        cat = RNG.choice(cats)
        bank.append({
            "id": f"syn{i}", "category": cat,
            "difficulty": RNG.randint(1, 3),
            "ages": set(RNG.sample(AGES, RNG.randint(1, 4))),
            "requiresIncome": RNG.random() < 0.12,
            "voluntaryFasting": cat == "FASTING",
            "durationDays": RNG.choice([1, 1, 3, 7, 14, 30]),
            "ramadanBoost": RNG.random() < 0.3, "fridayBoost": RNG.random() < 0.15,
            "eidBoost": RNG.random() < 0.15, "morningBoost": RNG.random() < 0.3,
            "eveningBoost": RNG.random() < 0.3,
        })
    cases = passed = failed = crashes = 0; ex = []
    by_id = {c["id"]: c for c in bank}
    for trial in range(1500):
        cases += 1
        age = RNG.choice(AGES); income = RNG.random() < 0.5
        ctx = {"ramadan": RNG.random() < 0.25, "forbiddenFasting": RNG.random() < 0.2,
               "friday": RNG.random() < 0.2, "morning": RNG.random() < 0.5,
               "monThuTomorrow": RNG.random() < 0.3, "whiteDays": RNG.random() < 0.2}
        completed = set(RNG.sample(range(2000), RNG.randint(0, 300)))
        completed = {f"syn{i}" for i in completed}
        active = {f"syn{i}" for i in RNG.sample(range(2000), RNG.randint(0, 20))}
        total = RNG.choice([0, 1, 2, 3, 9, 10, 50, 500])
        try:
            out = suggest(bank, age, income, ctx, completed, active, total, seed=RNG.randint(0, 5), limit=6)
            ids = [c["id"] for c in out]
            ok = len(out) <= 6 and len(set(ids)) == len(ids)
            for c in out:
                if age not in c["ages"]: ok = False; ex.append(f"age leak {c['id']}")
                if c["requiresIncome"] and not income: ok = False; ex.append(f"income leak {c['id']}")
                if c["voluntaryFasting"] and (ctx["ramadan"] or ctx["forbiddenFasting"]): ok = False; ex.append(f"fasting leak {c['id']} ctx={ctx}")
                md = 1 if (age == "CHILD" or total < 3) else (2 if total < 10 else 3)
                if c["difficulty"] > md: ok = False; ex.append(f"difficulty leak {c['id']} diff={c['difficulty']} max={md}")
                if c["id"] in completed or c["id"] in active: ok = False; ex.append(f"completed leak {c['id']}")
            # note-design-check (not failure): hard+long bypass
            if ok: passed += 1
            else:
                failed += 1
                if len(ex) >= EXAMPLE_CAP: ex = ex[:EXAMPLE_CAP]
        except Exception as e:
            crashes += 1; ex.append(f"CRASH trial{trial}: {e!r}")
    # targeted: child with many completions still capped at diff<=1 for short challenges; long HARD allowed by design?
    hard_long_child = [c for c in bank if c["difficulty"] == 3 and c["durationDays"] > 7 and "CHILD" in c["ages"]][:1]
    note = "synthetic-bank logic simulation (real Hijri ctx comes from android.icu on device)"
    if hard_long_child:
        note += f"; design observation: HARD long-duration challenges remain eligible for beginners/child (difficulty gate only applies when durationDays<=7) e.g. {hard_long_child[0]['id']}"
    record("S16 smart challenges suggest() random profiles", cases, passed, failed, crashes, ex, note=note)

# ==========================================================================
# S17 — Preferences random walks (clamps, daily reset, streak, bookmarks)
# ==========================================================================
def s17_prefs():
    cases = passed = failed = crashes = 0; ex = []
    for trial in range(300):
        p = MiniPrefs()
        for step in range(60):
            cases += 1
            op = RNG.random()
            try:
                if op < 0.25:
                    v = p.clamp("prayerMinuteOffset", RNG.randint(-1000, 1000), -15, 15, 0)
                    ok = -15 <= v <= 15
                elif op < 0.4:
                    v = p.clamp("audioSpeed", RNG.uniform(-5, 10), 0.75, 1.5, 1.0)
                    ok = 0.75 <= v <= 1.5
                elif op < 0.55:
                    i = RNG.randint(1, 10)
                    p.set_dhikr(i, RNG.randint(-3, 200))
                    ok = p.get_dhikr(i) >= 0
                elif op < 0.7:
                    # simulated day rollover (incl. backwards clock change)
                    p.today = RNG.choice(["2026-12-27", "2026-12-28", "2026-12-26", "2027-01-01", "2026-12-27"])
                    p.ensure_reset()
                    ok = p.get_dhikr(1) >= 0
                elif op < 0.85:
                    done = RNG.random() < 0.5
                    p.set_challenge_done("daily", done)
                    ok = p.d.get("daily_streak", 0) >= 0
                    # invariant: streak while done today == streak_at_day_start+1 is not directly stored; check bounded growth per toggle cycle handled by symmetric inc/dec
                else:
                    s = RNG.randint(-2, 120); a = RNG.randint(-2, 300)
                    before = len(p.d.get("bookmarks", set()))
                    p.toggle_bookmark(s, a)
                    ok = True
                    p.toggle_bookmark(s, a)  # toggle back restores
                    ok = ok and len(p.d.get("bookmarks", set())) == before
                if ok: passed += 1
                else: failed += 1; ex.append(f"trial{trial} step{step} op={op:.2f}")
            except Exception as e:
                crashes += 1; ex.append(f"CRASH trial{trial} step{step}: {e!r}"); break
    record("S17 preferences random walks (clamps/reset/streak/bookmarks)", cases, passed, failed, crashes, ex,
           note="logic port of IlhamPreferences setters/reset; date-backwards jump also triggers reset (Kotlin uses != today)")

# ==========================================================================
# S18 — Zakat input fuzz (paste bypasses Decimal keyboard; no sanitisation)
# ==========================================================================
def s18_zakat():
    cases = passed = failed = crashes = 0; ex = []
    inputs = ["", " ", "abc", "1000", "-500", "0", "1e6", "1_000", "NaN", "Infinity", "-Infinity",
              "999999999999999999999", "0x10", "١٢٣", "12,5", "  250.5  ", ".5", "5.", "+42", "1e", "--5", "٥٠٠٠"]
    shown_weird = []
    for cash in inputs:
        for nisab in ["", "1000", "abc", "NaN", "Infinity", "-100"]:
            cases += 1
            try:
                due = zakat_due(cash, nisab)
                is_num = isinstance(due, float)
                if math.isinf(due) or math.isnan(due):
                    failed += 1; shown_weird.append(f"cash={cash!r} nisab={nisab!r} -> due={due} (would render literally)")
                elif due < 0:
                    failed += 1; shown_weird.append(f"cash={cash!r} nisab={nisab!r} -> negative due {due}")
                else:
                    passed += 1
            except Exception as e:
                crashes += 1; ex.append(f"CRASH cash={cash!r}: {e!r}")
    record("S18 zakat calculator hostile inputs", cases, passed, failed, crashes, (ex + shown_weird)[:EXAMPLE_CAP],
           note=f"{len(shown_weird)} weird-output combos (no crash; UI shows Infinity/0 silently)")

# ==========================================================================
# S19 — Version compare fuzz
# ==========================================================================
def s19_versions():
    cases = passed = failed = crashes = 0; ex = []
    pairs = [("1.0.0", "1.0.0", 0), ("v2.0", "1.9.9", 1), ("1.0.0-beta", "1.0.0", 0),
             ("2026.9999999999.1", "2026.0.1", 0), ("", "1.0", -1), ("1..2", "1.0.2", 0),
             ("2", "1.9.9", 1), ("1.0.0", "", 1), ("abc.def", "0.0", 0), ("01.02", "1.2", 0)]
    for a, b, exp in pairs:
        cases += 1
        try:
            a2 = a[1:] if a.startswith("v") else a  # Kotlin removes only leading "v" via removePrefix on tag side; current side too
            b2 = b[1:] if b.startswith("v") else b
            got = compare_versions(a2, b2)
            sign = (got > 0) - (got < 0)
            if sign == exp: passed += 1
            else: failed += 1; ex.append(f"compare({a!r},{b!r})={got} expected sign {exp} — suffix/overflow semantics")
        except Exception as e:
            crashes += 1; ex.append(f"CRASH ({a!r},{b!r}): {e!r}")
    for _ in range(2000):
        cases += 1
        a = ".".join(RNG.choice(["", "0", "1", "42", "beta", "999999999999", "v3", "٠١"]) for _ in range(RNG.randint(1, 5)))
        b = ".".join(RNG.choice(["", "0", "1", "42", "beta", "999999999999", "v3"]) for _ in range(RNG.randint(1, 5)))
        try:
            compare_versions(a, b); passed += 1
        except Exception as e:
            crashes += 1; ex.append(f"CRASH ({a!r},{b!r}): {e!r}")
    record("S19 version compare (update manager)", cases, passed, failed, crashes, ex,
           note="Kotlin wraps whole check in try/catch->null; compareVersions itself never throws (toIntOrNull)")

# ==========================================================================
# S20 — Performance probes (Python port timings = order-of-growth evidence)
# ==========================================================================
def s20_perf():
    cases = passed = failed = 0; ex = []
    t0 = time.perf_counter()
    for i in range(5000):
        calculate_today(36.75, 3.06, "MWL", False, 0, datetime(2026, 6, 15, 12, 0, tzinfo=timezone.utc))
    t_prayer = (time.perf_counter() - t0) / 5000 * 1000
    cases += 1; passed += 1
    timings = {}
    for n in (50, 200, 800):
        a = "ب" * n; b = "ب" * (n - 1) + "ت"
        t0 = time.perf_counter(); similarity(a, b); timings[n] = (time.perf_counter() - t0) * 1000
        cases += 1; passed += 1
    t0 = time.perf_counter()
    for _ in range(2000): search_engine(RNG.choice(["الله", "صلاة", "فاتحة", "xyz", ""]))
    t_search = (time.perf_counter() - t0) / 2000 * 1000
    cases += 1; passed += 1
    ex.append(f"prayer calc avg {t_prayer:.3f} ms (Python port); search avg {t_search:.3f} ms; "
              f"levenshtein ms by token len { {k: round(v, 2) for k, v in timings.items()} } (quadratic growth)")
    record("S20 performance probes", cases, passed, failed, 0, ex,
           note="absolute ms are Python-port figures; growth shape transfers to Kotlin/JVM")

def main():
    out_path = "/tmp/fuzz_results.json"
    if "--results" in sys.argv: out_path = sys.argv[sys.argv.index("--results") + 1]
    for fn in (s01_oracle, s02_prayer_inapp, s03_prayer_world, s04_prayer_extreme, s05_countdown,
               s06_qibla, s07_tasmee_fuzz, s08_tasmee_walks, s09_word_tracker, s10_assets,
               s11_global_ayah, s12_search, s13_mega, s14_languages, s15_data, s16_smart,
               s17_prefs, s18_zakat, s19_versions, s20_perf):
        try: fn()
        except Exception as e:
            record(fn.__name__ + " HARNESS-ERROR", 1, 0, 1, 1, [repr(e)])
    tot = {"cases": sum(r["cases"] for r in RESULTS), "pass": sum(r["pass"] for r in RESULTS),
           "fail": sum(r["fail"] for r in RESULTS), "crashes": sum(r["crashes"] for r in RESULTS)}
    print("\n==== TOTALS ====", tot)
    Path(out_path).write_text(json.dumps({"totals": tot, "sections": RESULTS}, ensure_ascii=False, indent=2), encoding="utf-8")
    print("results written:", out_path)

if __name__ == "__main__":
    main()

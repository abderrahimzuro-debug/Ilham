#!/usr/bin/env bash
set -euo pipefail

OUT_DIR="$(cd "$(dirname "$0")" && pwd)/downloaded"
mkdir -p "$OUT_DIR"/{quran,fonts,audio,hadith,azkar_duas,fiqh}

echo "=== Downloading Ilham Core Source Metadata & Repositories ==="

# 1. Quran text & fonts (KFGQPC)
if [[ ! -d "$OUT_DIR/quran/quran-data-kfgqpc" ]]; then
  git clone --depth 1 https://github.com/thetruetruth/quran-data-kfgqpc.git "$OUT_DIR/quran/quran-data-kfgqpc"
fi

# 2. Amiri font (SIL OFL)
curl -fL "https://raw.githubusercontent.com/google/fonts/main/ofl/amiri/Amiri-Regular.ttf" \
  -o "$OUT_DIR/fonts/Amiri-Regular.ttf"

# 3. Audio metadata (Al Quran Cloud & MP3Quran API v4)
curl -fL "https://api.alquran.cloud/v1/edition/format/audio" \
  -o "$OUT_DIR/audio/alquran_cloud_editions.json"
curl -fL "https://cdn.islamic.network/quran/info/by-surah/info.json" \
  -o "$OUT_DIR/audio/alquran_cloud_surah_audio_info.json"
curl -fL "https://api.mp3quran.net/v4/openapi.json" \
  -o "$OUT_DIR/audio/mp3quran_v4_openapi.json"

# 4. Hadith API editions index
curl -fL "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions.json" \
  -o "$OUT_DIR/hadith/hadith_api_editions.json"

# 5. Adhkar & Duas repositories
if [[ ! -d "$OUT_DIR/azkar_duas/Morning-And-Evening-Adhkar-DB" ]]; then
  git clone --depth 1 https://github.com/Seen-Arabic/Morning-And-Evening-Adhkar-DB.git \
    "$OUT_DIR/azkar_duas/Morning-And-Evening-Adhkar-DB"
fi
if [[ ! -d "$OUT_DIR/azkar_duas/HisnElMuslim" ]]; then
  git clone --depth 1 https://github.com/asellam/HisnElMuslim.git \
    "$OUT_DIR/azkar_duas/HisnElMuslim"
fi

# 6. Islamic library catalog (includes Bukhari, Muslim, Azkar/Duas, Fiqh catalog, 4 Adhan MP3s)
if [[ ! -d "$OUT_DIR/fiqh/islamic-library-data" ]]; then
  git clone --depth 1 https://github.com/mohammed-2-5/islamic-library-data.git \
    "$OUT_DIR/fiqh/islamic-library-data"
fi

# 7. Optional: Adhan MP3 collection (uncomment if needed)
# git clone --depth 1 https://github.com/Kiwifu/adhan-mp3.git "$OUT_DIR/audio/adhan-mp3"

echo "=== Done. Files saved under: $OUT_DIR ==="

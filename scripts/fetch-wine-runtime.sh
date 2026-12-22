#!/usr/bin/env bash
set -euo pipefail

# Unduh & bundel file asli Wine/Hangover, Box64, FEX-Emu, dan DXVK ke dalam proyek Android TinyPC.
# Digunakan oleh GitHub Actions (.github/workflows/build-apk.yml) atau dapat dijalankan manual di Linux/macOS.

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORK_DIR="$(mktemp -d)"
JNILIBS_DIR="$ROOT_DIR/app/src/main/jniLibs/arm64-v8a"
ASSETS_DIR="$ROOT_DIR/app/src/main/assets/runtime"
MANIFEST="$ASSETS_DIR/bundled-manifest.txt"

trap 'rm -rf "$WORK_DIR"' EXIT

mkdir -p "$JNILIBS_DIR" "$ASSETS_DIR"
rm -f "$MANIFEST"

AUTH_HEADER=()
if [ -n "${GITHUB_TOKEN:-}" ]; then
  AUTH_HEADER=(-H "Authorization: Bearer $GITHUB_TOKEN")
fi

log() { echo "[TinyPC Bundler] $*"; }

# Pilih URL aset terbaik dari GitHub Releases API
find_github_asset() {
  local repo="$1"
  local pattern="$2"
  local api_json="$WORK_DIR/api_${repo//\//_}.json"
  if ! curl -fsSL "${AUTH_HEADER[@]}" \
    -H "Accept: application/vnd.github+json" \
    -H "User-Agent: TinyPC-Bundler/2.5" \
    "https://api.github.com/repos/$repo/releases?per_page=5" -o "$api_json"; then
    return 1
  fi
  jq -r --arg pat "$pattern" '
    [ .[] | .assets[]? | select(.name | test($pat; "i")) ]
    | first // empty
    | "\(.browser_download_url)|\(.name)"
  ' "$api_json"
}

extract_archive() {
  local file="$1"
  local dest="$2"
  mkdir -p "$dest"
  local mime
  mime="$(file -b --mime-type "$file" 2>/dev/null || echo "")"
  case "$mime" in
    application/zip)
      unzip -q -o "$file" -d "$dest"
      ;;
    application/gzip|application/x-gzip)
      tar -xzf "$file" -C "$dest"
      ;;
    application/x-xz)
      tar -xJf "$file" -C "$dest"
      ;;
    application/zstd)
      tar --zstd -xf "$file" -C "$dest"
      ;;
    application/x-tar)
      tar -xf "$file" -C "$dest"
      ;;
    application/vnd.debian.binary-package|application/x-archive)
      dpkg-deb -x "$file" "$dest"
      ;;
    *)
      case "${file,,}" in
        *.zip) unzip -q -o "$file" -d "$dest" ;;
        *.tar.gz|*.tgz) tar -xzf "$file" -C "$dest" ;;
        *.tar.xz|*.txz|*.wcp.xz) tar -xJf "$file" -C "$dest" ;;
        *.tar.zst|*.wcp.zst) tar --zstd -xf "$file" -C "$dest" ;;
        *.tar) tar -xf "$file" -C "$dest" ;;
        *.deb) dpkg-deb -x "$file" "$dest" ;;
        *)
          # Coba ekstrak sebagai tar terkompresi otomatis
          if ! tar -xf "$file" -C "$dest" 2>/dev/null; then
            cp "$file" "$dest/"
          fi
          ;;
      esac
      ;;
  esac
}

copy_if_arm64_elf() {
  local src="$1"
  local dst_name="$2"
  [ -f "$src" ] || return 1
  if file -b "$src" 2>/dev/null | grep -qiE "ELF.*(aarch64|ARM aarch64|64-bit.*ARM)"; then
    cp -f "$src" "$JNILIBS_DIR/$dst_name"
    chmod 755 "$JNILIBS_DIR/$dst_name"
    log "  -> jniLibs/arm64-v8a/$dst_name ($(du -h "$JNILIBS_DIR/$dst_name" | cut -f1))"
    return 0
  fi
  return 1
}

bundle_component() {
  local comp_id="$1"
  local explicit_url="$2"
  local fallback_specs="$3"   # Format: "repo|regex;repo2|regex2"
  local bin_names="$4"        # Format: "wine:libwine.so wine64:libwine64.so"
  local pack_assets="${5:-0}" # 1 = ikut kemas seluruh folder ke assets/runtime/<id>-bundled.tar.gz

  local url="$explicit_url"
  local asset_name=""
  local source_label=""

  if [ -n "$url" ]; then
    asset_name="$(basename "${url%%\?*}")"
    source_label="custom:$asset_name"
  else
    IFS=';' read -ra SPECS <<< "$fallback_specs"
    for spec in "${SPECS[@]}"; do
      local repo="${spec%%|*}"
      local regex="${spec#*|}"
      local found
      found="$(find_github_asset "$repo" "$regex" || true)"
      if [ -n "$found" ]; then
        url="${found%%|*}"
        asset_name="${found#*|}"
        source_label="$repo ($asset_name)"
        break
      fi
    done
  fi

  if [ -z "$url" ]; then
    log "PERINGATAN: Tidak ditemukan aset rilis otomatis untuk '$comp_id'. Lewati."
    return 1
  fi

  local dl_path="$WORK_DIR/${comp_id}_${asset_name}"
  local ext_dir="$WORK_DIR/ext_${comp_id}"
  log "Mengunduh $comp_id dari $url ..."
  if ! curl -fSL --retry 3 --retry-delay 2 "${AUTH_HEADER[@]}" "$url" -o "$dl_path"; then
    log "GAGAL mengunduh $comp_id dari $url"
    return 1
  fi

  log "Mengekstrak $asset_name ($(du -h "$dl_path" | cut -f1))..."
  if ! extract_archive "$dl_path" "$ext_dir"; then
    log "GAGAL mengekstrak $asset_name"
    return 1
  fi

  local copied_bins=0
  for pair in $bin_names; do
    local bin="${pair%%:*}"
    local so_name="${pair#*:}"
    local found_bin
    found_bin="$(find "$ext_dir" -type f -name "$bin" | head -n 1 || true)"
    if [ -n "$found_bin" ] && copy_if_arm64_elf "$found_bin" "$so_name"; then
      copied_bins=$((copied_bins + 1))
    fi
  done

  if [ "$pack_assets" = "1" ]; then
    local out_tgz="$ASSETS_DIR/${comp_id}-bundled.tar.gz"
    log "Mengemas data runtime $comp_id ke assets/runtime/${comp_id}-bundled.tar.gz ..."
    tar -czf "$out_tgz" -C "$ext_dir" .
    log "  -> $out_tgz ($(du -h "$out_tgz" | cut -f1))"
  fi

  echo "$comp_id: $source_label (native_bins=$copied_bins)" >> "$MANIFEST"
  log "Selesai membundel $comp_id ($source_label, $copied_bins biner ARM64 native)."
  return 0
}

log "Memulai pengunduhan runtime Wine + Box64 + FEX + DXVK..."

WINE_OK=0
bundle_component \
  "wine" \
  "${WINE_URL:-}" \
  'alexvorxx/hangover-termux|hangover.*(tar\.xz|tar\.gz|tgz)$;AndreRH/hangover|hangover.*arm64.*\.(tar|tar\.xz|tar\.gz|deb)$;GameNative/proton-wine|(arm64|proton|wine).*\.(wcp|tar\.xz|tar\.gz)$' \
  "wine:libwine.so wine64:libwine64.so wineserver:libwineserver.so" \
  "${BUNDLE_WINE_ASSETS:-1}" && WINE_OK=1 || true

bundle_component \
  "box64" \
  "${BOX64_URL:-}" \
  'The412Banner/Nightlies|box64.*\.(wcp|zip|tar\.xz|tar\.gz)$' \
  "box64:libbox64.so" \
  "0" || true

bundle_component \
  "fex" \
  "${FEX_URL:-}" \
  'The412Banner/Nightlies|fex.*\.(wcp|zip|tar\.xz|tar\.gz)$' \
  "FEXLoader:libFEXLoader.so fex:libFEXLoader.so" \
  "0" || true

bundle_component \
  "dxvk" \
  "${DXVK_URL:-}" \
  'doitsujin/dxvk|dxvk-.*\.tar\.gz$' \
  "" \
  "1" || true

if [ -f "$MANIFEST" ]; then
  log "=== Manifest Runtime Terbundel ==="
  cat "$MANIFEST"
  log "=================================="
else
  log "Tidak ada komponen runtime yang berhasil dibundel."
fi

log "Isi app/src/main/jniLibs/arm64-v8a:"
ls -lh "$JNILIBS_DIR" || true
log "Isi app/src/main/assets/runtime:"
ls -lh "$ASSETS_DIR" || true

if [ "${REQUIRE_WINE:-0}" = "1" ] && [ "$WINE_OK" = "0" ]; then
  log "ERROR: REQUIRE_WINE=1 aktif tetapi Wine gagal diunduh/dibundel."
  exit 1
fi

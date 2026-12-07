#!/usr/bin/env bash
# Fetches the prebuilt ARM64 proot runtime from the Termux apt repository and
# installs it into app/src/main/jniLibs/arm64-v8a/ under lib*.so names.
#
# Android only extracts files matching lib*.so from an APK into nativeLibraryDir,
# and nativeLibraryDir is the only app-owned directory that stays executable on
# Android 10+. So every binary proot needs is renamed to a lib*.so here:
#
#   proot                -> libproot.so            (the executable)
#   libexec/proot/loader -> libprootloader.so      (PROOT_LOADER)
#   libexec/proot/loader32 -> libprootloader32.so  (PROOT_LOADER_32)
#   libtalloc.so.2       -> libtalloc.so           (restored at runtime)
#   libandroid-shmem.so  -> libandroidshmem.so     (restored at runtime)
#
# Proot.kt copies the last two back to their real SONAMEs in filesDir/linux/lib
# and points LD_LIBRARY_PATH at it.

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
OUT_DIR="$ROOT_DIR/app/src/main/jniLibs/arm64-v8a"
TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

TERMUX_REPO="https://packages.termux.dev/apt/termux-main"
DEB_ARCH="aarch64"

mkdir -p "$OUT_DIR"

fetch_pkg() {
  local pkg="$1"
  local dest="$TMP_DIR/$pkg"
  echo "--> $pkg"

  local filename
  filename=$(curl -fsSL "$TERMUX_REPO/dists/stable/main/binary-$DEB_ARCH/Packages" \
    | awk -v p="$pkg" '
        $1=="Package:" { current=$2 }
        $1=="Filename:" && current==p { print $2; exit }
      ')

  if [ -z "$filename" ]; then
    echo "ERROR: package $pkg not found in the Termux repository" >&2
    return 1
  fi

  local deb="$TMP_DIR/$pkg.deb"
  curl -fsSL "$TERMUX_REPO/$filename" -o "$deb"

  mkdir -p "$dest"
  ( cd "$dest" && ar x "$deb" )

  if [ -f "$dest/data.tar.xz" ]; then
    tar -xf "$dest/data.tar.xz" -C "$dest"
  elif [ -f "$dest/data.tar.gz" ]; then
    tar -xzf "$dest/data.tar.gz" -C "$dest"
  elif [ -f "$dest/data.tar.zst" ]; then
    zstd -d -q "$dest/data.tar.zst" -o "$dest/data.tar"
    tar -xf "$dest/data.tar" -C "$dest"
  elif [ -f "$dest/data.tar.bz2" ]; then
    tar -xjf "$dest/data.tar.bz2" -C "$dest"
  else
    echo "ERROR: unknown data archive format inside $pkg.deb" >&2
    ls -la "$dest" >&2
    return 1
  fi
}

install_as() {
  local src="$1" name="$2" required="$3"
  if [ -z "$src" ] || [ ! -e "$src" ]; then
    if [ "$required" = "required" ]; then
      echo "ERROR: could not locate $name source" >&2
      return 1
    fi
    echo "    skipped $name (not present in the package)"
    return 0
  fi
  cp -L "$src" "$OUT_DIR/$name"
  chmod 755 "$OUT_DIR/$name"
  echo "    $name  $(stat -c%s "$OUT_DIR/$name") bytes"
}

fetch_pkg proot
fetch_pkg libtalloc
fetch_pkg libandroid-shmem

PROOT_BIN=$(find "$TMP_DIR/proot" -type f -name proot -path '*/bin/*' | head -1)
LOADER=$(find "$TMP_DIR/proot" -type f -name loader | head -1)
LOADER32=$(find "$TMP_DIR/proot" -type f -name loader32 | head -1)
TALLOC=$(find "$TMP_DIR/libtalloc" \( -type f -o -type l \) -name 'libtalloc.so*' | sort | tail -1)
SHMEM=$(find "$TMP_DIR/libandroid-shmem" \( -type f -o -type l \) -name 'libandroid-shmem.so*' | sort | tail -1)

install_as "$PROOT_BIN" libproot.so required
install_as "$LOADER"   libprootloader.so required
install_as "$LOADER32" libprootloader32.so optional
install_as "$TALLOC"   libtalloc.so required
install_as "$SHMEM"    libandroidshmem.so required

echo
echo "proot runtime installed into app/src/main/jniLibs/arm64-v8a:"
ls -la "$OUT_DIR"

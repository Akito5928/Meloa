#!/usr/bin/env bash
# Builds the FFmpeg decoder libraries (static, LGPL, arm64-v8a) used by Meloa for WMA and other formats.
# Everything is pinned and reproducible; run in GitHub Actions (see .github/workflows/android.yml).
#
# Usage: scripts/build_ffmpeg_android.sh <ANDROID_NDK_ROOT> [OUTPUT_DIR]
set -euo pipefail

NDK_ROOT="${1:?Usage: $0 <ANDROID_NDK_ROOT> [OUTPUT_DIR]}"
OUT_DIR="${2:-$(pwd)/ffmpeg-android}"
API_LEVEL=29                              # = minSdk
FFMPEG_TAG="n6.0"
FFMPEG_COMMIT="ea3d24bbe3c58b171e55fe2151fc7ffaca3ab3d2"
ABI="arm64-v8a"

# Decoders compiled in. Only decoders that Meloa can actually reach through a container are listed.
DECODERS=(wmav1 wmav2 wmapro wmalossless alac ape ac3 eac3 dca)

HOST_TAG="linux-x86_64"
TOOLCHAIN="$NDK_ROOT/toolchains/llvm/prebuilt/$HOST_TAG/bin"
[ -d "$TOOLCHAIN" ] || { echo "NDK toolchain not found at $TOOLCHAIN"; exit 1; }

WORK="$(mktemp -d)"
trap 'rm -rf "$WORK"' EXIT

echo "==> Fetching FFmpeg $FFMPEG_TAG ($FFMPEG_COMMIT)"
git clone --depth 1 --branch "$FFMPEG_TAG" https://github.com/FFmpeg/FFmpeg.git "$WORK/src"
ACTUAL="$(git -C "$WORK/src" rev-parse HEAD)"
if [ "$ACTUAL" != "$FFMPEG_COMMIT" ]; then
  echo "FFmpeg tag $FFMPEG_TAG resolved to $ACTUAL, expected $FFMPEG_COMMIT. Refusing to build."; exit 1
fi

PREFIX="$OUT_DIR/$ABI"
rm -rf "$PREFIX"; mkdir -p "$PREFIX"

ENABLE=""
for d in "${DECODERS[@]}"; do ENABLE="$ENABLE --enable-decoder=$d"; done

echo "==> Configuring (LGPL, no GPL / nonfree components)"
cd "$WORK/src"
CONFIGURE_ARGS=(
  --prefix="$PREFIX"
  --target-os=android --arch=aarch64 --cpu=armv8-a --enable-cross-compile
  --cross-prefix="$TOOLCHAIN/aarch64-linux-android${API_LEVEL}-"
  --nm="$TOOLCHAIN/llvm-nm" --ar="$TOOLCHAIN/llvm-ar"
  --ranlib="$TOOLCHAIN/llvm-ranlib" --strip="$TOOLCHAIN/llvm-strip"
  --enable-static --disable-shared --enable-pic
  --disable-doc --disable-programs --disable-everything
  --disable-avdevice --disable-avformat --disable-swscale --disable-postproc --disable-avfilter
  --disable-symver --disable-network --disable-autodetect --disable-vulkan --disable-v4l2-m2m --disable-debug
  --enable-swresample
  --extra-cflags="-O2 -fPIC -ffile-prefix-map=$WORK=."
)
# shellcheck disable=SC2086
./configure "${CONFIGURE_ARGS[@]}" $ENABLE

echo "==> Building"
make -j"$(nproc)"
make install

LICENSE_LINE="$(grep -m1 'define FFMPEG_LICENSE' config.h || true)"
{
  echo "FFmpeg tag:        $FFMPEG_TAG"
  echo "FFmpeg commit:     $FFMPEG_COMMIT"
  echo "Android API level: $API_LEVEL"
  echo "ABI:               $ABI"
  echo "NDK:               $(basename "$NDK_ROOT")"
  echo "License:           $LICENSE_LINE"
  echo "Decoders:          ${DECODERS[*]}"
  echo "Configure options: ${CONFIGURE_ARGS[*]} $ENABLE"
} > "$OUT_DIR/BUILD_INFO.txt"
cp "$WORK/src/COPYING.LGPLv2.1" "$OUT_DIR/COPYING.LGPLv2.1"
cp "$WORK/src/LICENSE.md" "$OUT_DIR/FFMPEG_LICENSE.md"

if grep -qE 'define FFMPEG_LICENSE "(GPL|nonfree)' config.h; then
  echo "ERROR: build is not LGPL ($LICENSE_LINE)"; exit 1
fi
echo "==> Done: $PREFIX"
cat "$OUT_DIR/BUILD_INFO.txt"

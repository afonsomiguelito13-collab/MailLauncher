#!/usr/bin/env bash
set -Eeuo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORK="${ROOT}/.build/holy-gl4es"
OUT="${ROOT}/app/src/main/jniLibs/arm64-v8a"
REVISION="43cebcb94efede09c1bd0dadb0c49a7b3cec3de5"
REPOSITORY="https://github.com/FCL-Team/Holy-GL4ES.git"

if [[ -z "${ANDROID_NDK_HOME:-}" ]]; then
  echo "ANDROID_NDK_HOME não está definido. Instala o Android NDK r27d e exporta ANDROID_NDK_HOME." >&2
  exit 2
fi

NDK_BUILD="${ANDROID_NDK_HOME}/ndk-build"
if [[ ! -x "${NDK_BUILD}" ]]; then
  echo "ndk-build não encontrado em: ${NDK_BUILD}" >&2
  exit 2
fi

mkdir -p "${WORK}" "${OUT}"
if [[ ! -d "${WORK}/source/.git" ]]; then
  git clone --filter=blob:none "${REPOSITORY}" "${WORK}/source"
fi

git -C "${WORK}/source" fetch --depth 1 origin "${REVISION}"
git -C "${WORK}/source" checkout --detach "${REVISION}"

cd "${WORK}/source"
# Holy GL4ES supplies an Android.mk configured as a static library.
# Turn that upstream target into the shared object expected by Android loaders.
sed -i 's/^LOCAL_MODULE := GL$/LOCAL_MODULE := gl4es_114/' Android.mk
sed -i 's/^LOCAL_CFLAGS += -DSTATICLIB$/# STATICLIB disabled: MailLauncher needs a shared object/' Android.mk
sed -i 's/BUILD_STATIC_LIBRARY/BUILD_SHARED_LIBRARY/' Android.mk
grep -q '^LOCAL_MODULE := gl4es_114$' Android.mk
grep -q 'BUILD_SHARED_LIBRARY' Android.mk

"${NDK_BUILD}" \
  NDK_PROJECT_PATH=. \
  APP_BUILD_SCRIPT=./Android.mk \
  APP_ABI=arm64-v8a \
  APP_PLATFORM=android-26 \
  APP_OPTIM=release \
  APP_CFLAGS="-O3 -fvisibility=hidden"

BUILT="${WORK}/source/libs/arm64-v8a/libgl4es_114.so"
if [[ ! -s "${BUILT}" ]]; then
  echo "A compilação terminou sem produzir ${BUILT}" >&2
  exit 1
fi

install -m 0644 "${BUILT}" "${OUT}/libgl4es_114.so"
echo "Holy GL4ES ARM64 compilado: ${OUT}/libgl4es_114.so"

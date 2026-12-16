#!/data/data/com.termux/files/usr/bin/bash
set -Eeuo pipefail

APP_NAME="MailLauncher"
APP_DIR="$HOME/$APP_NAME"
mkdir -p "$APP_DIR"
cd "$APP_DIR"
SDK_ROOT="${MAILLAUNCHER_ANDROID_HOME:-$APP_DIR/android-sdk}"
CACHE_DIR="$APP_DIR/.cache/install"
LOG_FILE="$CACHE_DIR/install.log"
TOOLS_REVISION="9123335"
TOOLS_ARCHIVE="commandlinetools-linux-${TOOLS_REVISION}_latest.zip"
TOOLS_URL="https://dl.google.com/android/repository/$TOOLS_ARCHIVE"
TOOLS_SHA256="0bebf59339eaa534f4217f8aa0972d14dc49e7207be225511073c661ae01da0a"
TOTAL_STEPS=7
DONE_STEPS=0

mkdir -p "$CACHE_DIR"
: > "$LOG_FILE"

red='\033[1;31m'
green='\033[1;32m'
cyan='\033[1;36m'
yellow='\033[1;33m'
reset='\033[0m'

fail() {
  printf '\n%b[ERRO]%b %s\n' "$red" "$reset" "$*" >&2
  printf 'Log completo: %s\n' "$LOG_FILE" >&2
  exit 1
}

draw_progress() {
  local active="$1"
  local label="$2"
  local filled=$((DONE_STEPS * 24 / TOTAL_STEPS))
  local empty=$((24 - filled))
  local bar=""
  local i

  for ((i=0; i<filled; i++)); do bar+="#"; done
  for ((i=0; i<empty; i++)); do bar+="-"; done

  printf '\r\033[K%b[%s]%b %3d%%  %s' "$cyan" "$bar" "$reset" "$((DONE_STEPS * 100 / TOTAL_STEPS))" "$label"
  if [ "$active" = "done" ]; then
    printf ' %bOK%b\n' "$green" "$reset"
  fi
}

run_step() {
  local label="$1"
  shift
  local status

  printf '\n'
  draw_progress "active" "$label"
  if "$@" >> "$LOG_FILE" 2>&1; then
    DONE_STEPS=$((DONE_STEPS + 1))
    draw_progress "done" "$label"
  else
    status=$?
    printf '\n%b[FALHOU]%b %s (código %s)\n' "$red" "$reset" "$label" "$status" >&2
    printf 'Últimas linhas do log (%s):\n' "$LOG_FILE" >&2
    tail -n 45 "$LOG_FILE" >&2 || true
    exit "$status"
  fi
}

require_termux() {
  command -v pkg >/dev/null 2>&1 || fail "Este instalador precisa de Termux."
  [ "$(uname -m)" = "aarch64" ] || fail "Arquitetura não suportada por este setup: $(uname -m). É necessário ARM64/aarch64."
  command -v curl >/dev/null 2>&1 || true
}

update_packages() {
  pkg update -y
}

apt_install() {
  DEBIAN_FRONTEND=noninteractive apt-get -y -o 'Dpkg::Options::=--force-confold' "$@"
}

ensure_java() {
  if ! command -v java >/dev/null 2>&1; then
    printf 'Java não encontrado. A tentar instalar OpenJDK 21...\\n'
    apt_install install openjdk-21
  fi

  local java_bin
  local java_real
  java_bin="$(command -v java)" || {
    echo "OpenJDK 21 não ficou disponível no PATH."
    return 1
  }
  java_real="$(readlink -f "$java_bin")"
  export JAVA_HOME
  JAVA_HOME="$(dirname "$(dirname "$java_real")")"
  export PATH="$JAVA_HOME/bin:$PREFIX/bin:$PATH"

  if [ ! -x "$JAVA_HOME/bin/java" ]; then
    printf 'JAVA_HOME inválido: %s\\n' "$JAVA_HOME"
    return 1
  fi

  printf 'Java detetado: %s\\n' "$java_real"
  java -version
}

install_packages() {
  # Recupera instalações interrompidas e mantém configs locais sem prompts interativos.
  apt_install --fix-broken install
  apt_install install \
    git openjdk-21 curl wget unzip zip xz-utils \
    coreutils findutils grep sed file make cmake ninja \
    clang lld ndk-sysroot pkg-config android-tools
}

install_optional_android_tools() {
  local package
  local available=()
  for package in aapt aapt2 aidl apksigner zipalign d8; do
    if apt-cache show "$package" >/dev/null 2>&1; then
      available+=("$package")
    fi
  done

  if [ "${#available[@]}" -gt 0 ]; then
    apt_install install "${available[@]}"
  else
    printf 'Nenhum pacote Android auxiliar opcional foi encontrado nos índices atuais.\n'
  fi
}

install_command_line_tools() {
  local archive="$CACHE_DIR/$TOOLS_ARCHIVE"
  local unpack="$CACHE_DIR/cmdline-tools-unpack"
  local target="$SDK_ROOT/cmdline-tools/latest"

  mkdir -p "$SDK_ROOT/cmdline-tools"
  if [ ! -x "$target/bin/sdkmanager" ]; then
    curl -fL --retry 3 --retry-all-errors --retry-delay 2 "$TOOLS_URL" -o "$archive"
    printf '%s  %s\n' "$TOOLS_SHA256" "$archive" | sha256sum -c -
    rm -rf "$unpack"
    mkdir -p "$unpack"
    unzip -q "$archive" -d "$unpack"
    [ -x "$unpack/cmdline-tools/bin/sdkmanager" ] || {
      echo "O arquivo oficial não contém cmdline-tools/bin/sdkmanager."
      return 1
    }
    rm -rf "$target"
    mv "$unpack/cmdline-tools" "$target"
  fi

  if command -v termux-fix-shebang >/dev/null 2>&1; then
    termux-fix-shebang "$target/bin/"* || true
  fi
  chmod +x "$target/bin/"* 2>/dev/null || true
}

sdkmanager_path() {
  printf '%s\n' "$SDK_ROOT/cmdline-tools/latest/bin/sdkmanager"
}

install_android_platform() {
  local sdkmanager
  sdkmanager="$(sdkmanager_path)"
  ensure_java
  export ANDROID_HOME="$SDK_ROOT"
  export ANDROID_SDK_ROOT="$SDK_ROOT"

  set +o pipefail
  yes | "$sdkmanager" --sdk_root="$SDK_ROOT" --licenses
  set -o pipefail

  "$sdkmanager" --sdk_root="$SDK_ROOT" "platforms;android-36"
}

configure_environment() {
  local java_path
  local java_home
  local profile="$HOME/.bashrc"
  local gradle_props="$HOME/.gradle/gradle.properties"

  ensure_java
  java_home="$JAVA_HOME"

  mkdir -p "$HOME/.gradle" "$SDK_ROOT"/{cmdline-tools,platforms,build-tools,platform-tools,licenses,ndk,cmake}
  touch "$profile"

  sed -i '/^# >>> MAILLAUNCHER ANDROID ENV >>>$/,/^# <<< MAILLAUNCHER ANDROID ENV <<<$/{d;}' "$profile"
  cat >> "$profile" <<ENV_BLOCK

# >>> MAILLAUNCHER ANDROID ENV >>>
export JAVA_HOME="$PREFIX/lib/jvm/java-21-openjdk"
export ANDROID_HOME="$SDK_ROOT"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:\$PATH"
# <<< MAILLAUNCHER ANDROID ENV <<<
ENV_BLOCK

  if [ -x "$PREFIX/bin/aapt2" ]; then
    touch "$gradle_props"
    if ! grep -q '^android.aapt2FromMavenOverride=' "$gradle_props"; then
      printf '\nandroid.aapt2FromMavenOverride=%s/bin/aapt2\n' "$PREFIX" >> "$gradle_props"
    fi
  fi

  printf 'JAVA_HOME=%s\nANDROID_HOME=%s\n' "$java_home" "$SDK_ROOT" >> "$LOG_FILE"
}

verify_installation() {
  ensure_java
  export ANDROID_HOME="$SDK_ROOT"
  export ANDROID_SDK_ROOT="$SDK_ROOT"
  export PATH="$JAVA_HOME/bin:$SDK_ROOT/cmdline-tools/latest/bin:$SDK_ROOT/platform-tools:$PATH"

  java -version
  javac -version
  git --version
  cmake --version
  ninja --version
  clang --version
  adb version
  "$(sdkmanager_path)" --version

  [ -f "$SDK_ROOT/platforms/android-36/android.jar" ] || {
    echo "Android Platform 36 não foi encontrada."
    return 1
  }
  command -v ndk-build >/dev/null 2>&1 || echo "Aviso: ndk-build não está disponível. O NDK oficial do Google não fornece host ARM64 para Termux."
  command -v aapt2 >/dev/null 2>&1 || echo "Aviso: aapt2 nativo não foi encontrado; builds Android podem precisar de um pacote ARM64 adicional."
}

printf '%b' "$cyan"
printf '==============================================\n'
printf '          MAILLAUNCHER INSTALLER\n'
printf '==============================================\n'
printf '%b' "$reset"
printf 'Arquitetura: %s\n' "$(uname -m)"
printf 'Pasta MailLauncher: %s\n' "$APP_DIR"
printf 'SDK: %s\n' "$SDK_ROOT"
printf 'Log: %s\n\n' "$LOG_FILE"

require_termux
run_step "Atualizar repositórios Termux" update_packages
run_step "Instalar OpenJDK 21 e ferramentas" install_packages
run_step "Instalar auxiliares Android ARM64" install_optional_android_tools
run_step "Descarregar Android Command-line Tools" install_command_line_tools
run_step "Instalar Android SDK Platform 36" install_android_platform
run_step "Configurar SDK, Gradle e ambiente" configure_environment
run_step "Verificar ferramentas instaladas" verify_installation

printf '\n%b==============================================%b\n' "$green" "$reset"
printf '%b  INSTALAÇÃO CONCLUÍDA%b\n' "$green" "$reset"
printf 'Pasta MailLauncher: %s\n' "$APP_DIR"
printf 'Android SDK: %s\n' "$SDK_ROOT"
printf 'OpenJDK: %s\n' "$JAVA_HOME"
printf 'Log: %s\n' "$LOG_FILE"
printf '\nAbre uma nova sessão do Termux ou executa: source ~/.bashrc\n'
printf 'Os recursos do SDK ficam dentro de ~/MailLauncher/android-sdk.\n'
printf 'O código-fonte do projeto deve estar na pasta ~/MailLauncher para usar ./gradlew assembleDebug.\n'
printf '\nNota: o NDK oficial do Google inclui executáveis Linux x86_64; este instalador não os instala como se fossem ARM64. CMake, Ninja e Clang são instalados pelas versões nativas do Termux.\n'

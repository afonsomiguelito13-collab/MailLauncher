#!/data/data/com.termux/files/usr/bin/bash
set -Eeuo pipefail

APP_NAME="MailLauncher"
SDK_ROOT="${ANDROID_HOME:-$HOME/android-sdk}"
SDKMANAGER="$SDK_ROOT/cmdline-tools/latest/bin/sdkmanager"
PROJECT_DIR="$HOME/MailLauncher"

log() { printf '\n\033[1;36m[MailLauncher] %s\033[0m\n' "$*"; }
die() { printf '\n[ERRO] %s\n' "$*" >&2; exit 1; }
command -v pkg >/dev/null 2>&1 || die "Este instalador foi feito para Termux."
[ "$(uname -m)" = "aarch64" ] || log "Arquitetura detetada: $(uname -m). O runtime Java do launcher tem suporte ARM64 nesta fase."

log "A atualizar os índices do Termux..."
pkg update -y

log "A instalar ferramentas e OpenJDK 17..."
pkg install -y \
  git \
  openjdk-17 \
  curl \
  wget \
  unzip \
  zip \
  tar \
  xz-utils \
  coreutils \
  findutils \
  grep \
  sed \
  which \
  file \
  make \
  cmake \
  ninja \
  clang \
  pkg-config

log "A preparar as pastas do Android SDK..."
mkdir -p "$SDK_ROOT"/{cmdline-tools,platform-tools,platforms,build-tools,licenses,ndk}
mkdir -p "$HOME/.gradle/caches" "$HOME/.gradle/wrapper/dists"

export JAVA_HOME="$PREFIX/lib/jvm/java-17"
export ANDROID_HOME="$SDK_ROOT"
export ANDROID_SDK_ROOT="$SDK_ROOT"
export PATH="$JAVA_HOME/bin:$SDK_ROOT/platform-tools:$SDK_ROOT/cmdline-tools/latest/bin:$PATH"

[ -x "$JAVA_HOME/bin/java" ] || JAVA_HOME="$(dirname "$(dirname "$(readlink -f "$(command -v java)")")")"
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

log "A verificar Java e Git..."
java -version
git --version

if [ ! -x "$SDKMANAGER" ]; then
  die "Não encontrei sdkmanager em $SDKMANAGER. Instala primeiro as Android SDK Command-line Tools compatíveis com Termux e volta a executar Install.sh. O pacote oficial Linux pode incluir executáveis x86_64 que não correm nativamente em ARM64."
fi

log "A aceitar as licenças Android..."
yes | "$SDKMANAGER" --sdk_root="$SDK_ROOT" --licenses || true

log "A instalar Android Platform 36 e Platform Tools..."
"$SDKMANAGER" --sdk_root="$SDK_ROOT" \
  "platform-tools" \
  "platforms;android-36"

log "A configurar variáveis de ambiente persistentes..."
PROFILE="$HOME/.bashrc"
touch "$PROFILE"
if ! grep -q '### MAILLAUNCHER ANDROID ENV ###' "$PROFILE"; then
  cat >> "$PROFILE" <<'ENVVARS'

### MAILLAUNCHER ANDROID ENV ###
export JAVA_HOME="$PREFIX/lib/jvm/java-17"
export ANDROID_HOME="$HOME/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
ENVVARS
fi

log "A verificar o projeto..."
if [ -d "$PROJECT_DIR/.git" ]; then
  printf 'Projeto encontrado: %s\n' "$PROJECT_DIR"
else
  printf 'Projeto não encontrado em %s. Para o obter:\n' "$PROJECT_DIR"
  printf 'git clone https://github.com/afonsomiguelito13-collab/MailLauncher.git "$PROJECT_DIR"\n'
fi

log "Instalação base concluída."
printf '\nJava: '; java -version 2>&1 | head -n 1
printf 'SDK: %s\n' "$SDK_ROOT"
printf '\nPara compilar, entra na pasta do projeto e executa:\n'
printf 'cd "$HOME/MailLauncher" && ./gradlew assembleDebug\n'
printf '\nNota: este script prepara o ambiente Termux/SDK. Não instala um runtime Minecraft nem garante que ferramentas Android x86_64 funcionem nativamente em ARM64.\n'

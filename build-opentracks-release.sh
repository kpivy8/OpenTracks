#!/usr/bin/env bash
# 在 OpenTracks 工作区内运行。可选参数为已有 keystore 的路径和别名。
set -euo pipefail
die() { printf '错误：%s\n' "$*" >&2; exit 1; }

case "${1:-}" in
  -h|--help) echo "用法：bash $0 [签名密钥库文件 密钥别名]"; exit 0 ;;
esac
[[ $# == 0 || $# == 2 ]] || die "请同时提供密钥库文件和别名，或省略两者。"
if [[ $# == 2 ]]; then
  [[ -r "$1" && -f "$1" && -n "$2" ]] || die "请检查密钥库路径和别名。"
  keystore=$(realpath -- "$1")
  alias_name=$2
fi

root=$(git rev-parse --show-toplevel) || die "请先进入 OpenTracks 工作区。"
cd "$root"
[[ -f gradlew && -f build.gradle ]] || die "当前工作区缺少 gradlew 或 build.gradle。"
if [[ -z ${JAVA_HOME:-} && -x /usr/lib/jvm/java-21-openjdk-$(dpkg --print-architecture)/bin/javac ]]; then
  export JAVA_HOME="/usr/lib/jvm/java-21-openjdk-$(dpkg --print-architecture)"
fi
if [[ -n ${JAVA_HOME:-} ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
command -v javac >/dev/null || die "请安装 openjdk-21-jdk 或设置 JAVA_HOME 指向完整 JDK。"

# 保留项目 local.properties 的 sdk.dir，或使用环境变量、Android Studio 默认目录。
if [[ -z ${ANDROID_HOME:-} ]]; then
  if [[ -n ${ANDROID_SDK_ROOT:-} ]]; then export ANDROID_HOME="$ANDROID_SDK_ROOT"
  elif [[ -d "$HOME/Android/Sdk" ]]; then export ANDROID_HOME="$HOME/Android/Sdk"
  fi
fi
if [[ -z ${ANDROID_HOME:-} ]] && ! grep -Eq '^[[:space:]]*sdk\.dir[[:space:]]*[:=]' local.properties 2>/dev/null; then
  die "请安装 Android SDK，然后设置 ANDROID_HOME 或项目 local.properties 的 sdk.dir。"
fi

printf '工作区：%s\n提交：%s\n' "$root" "$(git log -1 --format='%h %d')"
bash ./gradlew :assembleIrreproducibleRelease --console=plain --stacktrace

output_dir="$root/build/outputs/apk/irreproducible/release"
# 使用本次变体的 Gradle 输出清单，避免选中上次构建留下的 APK。
apk=$(python3 - "$output_dir/output-metadata.json" <<'PY'
import json
import sys
from pathlib import Path

metadata = Path(sys.argv[1])
data = json.loads(metadata.read_text())
if data["variantName"] != "irreproducibleRelease" or len(data["elements"]) != 1:
    sys.exit("Gradle 输出与预期的单 APK irreproducibleRelease 不符。")
apk = metadata.parent / data["elements"][0]["outputFile"]
if not apk.is_file():
    sys.exit(f"找不到 APK：{apk}")
print(apk)
PY
)
printf 'Gradle 输出：%s\n' "$apk"
if [[ $# == 0 ]]; then
  echo '当前项目配置默认生成未签名 APK。提供密钥库路径和别名即可生成可安装版本。'
  exit 0
fi

signer=$(command -v apksigner || true)
if [[ -z $signer && -n ${ANDROID_HOME:-} && -d "$ANDROID_HOME/build-tools" ]]; then
  signer=$(find "$ANDROID_HOME/build-tools" -mindepth 2 -maxdepth 2 -name apksigner -executable | sort -V | tail -1)
fi
[[ -n $signer ]] || die "找不到 apksigner。请将 Android SDK Build Tools 的 apksigner 加入 PATH。"
dest="$root/build/outputs/local-release"
mkdir -p "$dest"
tmp=$(mktemp -d "$dest/.sign.XXXXXXXX")
trap 'rm -rf -- "$tmp"' EXIT
name="OpenTracks-irreproducible-release.apk"
"$signer" sign --ks "$keystore" --ks-key-alias "$alias_name" --v4-signing-enabled false --out "$tmp/$name" "$apk"
"$signer" verify --verbose --print-certs "$tmp/$name"
mv -f -- "$tmp/$name" "$dest/$name"
printf '已签名并验证：%s\n' "$dest/$name"

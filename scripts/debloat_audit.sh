#!/usr/bin/env bash
set -euo pipefail

# Lista de paquetes críticos protegidos (telefonía, red, sistema y launcher)
PROTECTED_PACKAGES=(
  "android"
  "com.android.phone"
  "com.android.providers.telephony"
  "com.android.server.telecom"
  "com.android.systemui"
  "com.android.settings"
  "com.android.dialer"
  "com.google.android.dialer"
  "com.android.mms"
  "com.android.mms.service"
  "com.android.networkstack"
  "com.google.android.networkstack"
  "com.android.connectivity.resources"
  "com.android.wifi.resources"
  "com.mediatek.ims"
  "com.mediatek.telephony"
  "com.rimtzg.seniorlauncher"
  "com.whatsapp"
)

usage() {
  cat <<EOF
Uso: $0 [comando] [argumento]

Comandos:
  audit [filtro]      Lista paquetes de terceros (-3) y de sistema/OEM (-s). Opcionalmente filtra por palabra clave.
  disable <paquete>   Deshabilita de forma segura un paquete para el usuario 0 (pm disable-user --user 0),
                      bloqueando la operación si pertenece a telefonía, red o servicios esenciales.
  enable <paquete>    Vuelve a habilitar un paquete previamente deshabilitado (pm enable).
EOF
}

check_adb() {
  if ! adb get-state 1>/dev/null 2>&1; then
    echo "ERROR: No se detectó ningún dispositivo o emulador Android conectado vía ADB." >&2
    exit 1
  fi
}

is_protected() {
  local target="$1"
  for pkg in "${PROTECTED_PACKAGES[@]}"; do
    if [[ "$pkg" == "$target" ]]; then
      return 0
    fi
  done
  return 1
}

CMD="${1:-audit}"

case "$CMD" in
  audit)
    check_adb
    FILTER="${2:-}"
    echo "=== Paquetes de terceros (pm list packages -3) ==="
    if [[ -n "$FILTER" ]]; then
      adb shell pm list packages -3 | tr -d '\r' | sed 's/^package://' | sort | grep -i "$FILTER" || true
    else
      adb shell pm list packages -3 | tr -d '\r' | sed 's/^package://' | sort
    fi

    echo ""
    echo "=== Paquetes de sistema / OEM (pm list packages -s) ==="
    if [[ -n "$FILTER" ]]; then
      adb shell pm list packages -s | tr -d '\r' | sed 's/^package://' | sort | grep -i "$FILTER" || true
    else
      adb shell pm list packages -s | tr -d '\r' | sed 's/^package://' | sort
    fi
    ;;
  disable)
    if [[ $# -lt 2 ]]; then
      echo "ERROR: Debes especificar el nombre del paquete a deshabilitar." >&2
      usage
      exit 1
    fi
    TARGET="$2"
    if is_protected "$TARGET"; then
      echo "BLOQUEADO: '$TARGET' está en la lista de paquetes esenciales protegidos (telefonía/red/sistema). No se deshabilitará." >&2
      exit 1
    fi
    check_adb
    echo "==> Deshabilitando paquete: $TARGET"
    adb shell pm disable-user --user 0 "$TARGET"
    ;;
  enable)
    if [[ $# -lt 2 ]]; then
      echo "ERROR: Debes especificar el nombre del paquete a habilitar." >&2
      usage
      exit 1
    fi
    TARGET="$2"
    check_adb
    echo "==> Habilitando paquete: $TARGET"
    adb shell pm enable "$TARGET"
    ;;
  -h|--help|help)
    usage
    ;;
  *)
    echo "ERROR: Comando desconocido '$CMD'." >&2
    usage
    exit 1
    ;;
esac

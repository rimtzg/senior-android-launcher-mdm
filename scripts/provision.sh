#!/usr/bin/env bash
set -euo pipefail

PKG="com.rimtzg.seniorlauncher"
ADMIN_RECEIVER="${PKG}/.DeviceAdminReceiver"
APK_PATH="${1:-app/build/outputs/apk/debug/app-debug.apk}"

echo "==> Verificando dispositivo conectado..."
if ! adb get-state 1>/dev/null 2>&1; then
  echo "ERROR: No se detectó ningún dispositivo o emulador Android conectado vía ADB." >&2
  echo "Conecta el equipo con Depuración USB habilitada o inicia el AVD y verifica con 'adb devices'." >&2
  exit 1
fi

echo "==> Aplicando calibración visual y táctil para pantalla compacta (4.0\")..."
adb shell settings put system font_scale 1.35
adb shell wm density 200
adb shell settings put secure long_press_timeout 1200
adb shell settings put secure screen_off_timeout 120000
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
adb shell settings put global animator_duration_scale 0
adb shell settings put secure incall_power_button_behavior 2 || true

echo "==> Desactivando MediaTek DuraSpeed (si existe en el firmware)..."
adb shell settings put global setting.duraspeed.enabled 0 || true

echo "==> Habilitando Wi-Fi antes de bloquear cambios de red..."
adb shell svc wifi enable || true

if [[ -f "$APK_PATH" ]]; then
  echo "==> Instalando APK: $APK_PATH"
  adb install -r -g "$APK_PATH"
  echo "==> Eximiendo al launcher de optimizaciones de batería (Doze)..."
  adb shell dumpsys deviceidle whitelist +"$PKG" || true
  echo "==> Asignando rol de filtro de llamadas (CALL_SCREENING)..."
  adb shell cmd role add-role-holder android.app.role.CALL_SCREENING "$PKG" || true
  echo "==> Asignando rol de marcador telefónico predeterminado (DIALER)..."
  adb shell cmd role add-role-holder android.app.role.DIALER "$PKG" || true
  echo "==> Asignando Device Owner (requiere dispositivo sin cuentas de Google)..."
  if ! adb shell dpm set-device-owner "$ADMIN_RECEIVER"; then
    echo "AVISO: No se pudo asignar Device Owner. Verifica que no haya cuentas de Google vinculadas o que el Device Owner no esté ya asignado." >&2
  fi
  echo "==> Iniciando Senior Launcher..."
  adb shell am start -n "$PKG/.MainActivity" || true
else
  echo "AVISO: No se encontró $APK_PATH. Compila el APK primero con ./gradlew assembleDebug"
fi

echo "==> Aprovisionamiento completado."

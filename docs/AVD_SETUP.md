# Guía de Configuración del Emulador AVD (4.0" — Android 14 API 34)

Esta guía detalla cómo replicar en **Android Studio** las condiciones de pantalla, densidad y sistema del dispositivo objetivo (**UNIWA Phonemax Q9**, 4.0", Android 14) para probar el Launcher y las políticas de **Device Owner (`dpm set-device-owner`)** antes de desplegar en hardware real.

---

## 1. Crear el Perfil de Hardware Virtual (4.0")

1. Abre **Android Studio** → **Device Manager** → **Create Virtual Device**.
2. Selecciona **New Hardware Profile** y configura los siguientes valores:
   - **Device Name:** `UNIWA_Phonemax_Q9_4in`
   - **Screen size:** `4.0` inches
   - **Resolution:** `540 x 1080` px *(alternativa compatible: `480 x 960` px)*
   - **RAM:** `2048 MB` o `3072 MB`
   - **Sensors:** Mantener habilitados Accelerometer, Gyroscope, GPS y Proximity.
   - **Camera:** Back = Emulated / Front = Emulated (necesario para probar el botón Cámara y la linterna).
3. Haz clic en **Finish** y selecciona el perfil recién creado.

---

## 2. Seleccionar Imagen del Sistema (Sin Play Store)

> **Importante:** Debes elegir una imagen **Google APIs** (sin Google Play Store preinstalada). Las imágenes con Play Store bloquean `adb root` y suelen dificultar las pruebas limpias de aprovisionamiento MDM.

1. En la pantalla **System Image**, selecciona la pestaña **x86 Images** (en Mac Apple Silicon usa **arm64-v8a**).
2. Elige:
   - **Release Name:** `UpsideDownCake` (Android 14.0)
   - **API Level:** `34`
   - **Target:** `Android 14.0 (Google APIs)` — **NO** `Google Play`.
3. Descarga la imagen si aún no está instalada y finaliza la creación del AVD.

---

## 3. Iniciar Limpio y Guardar Snapshot (`Base_Limpia_Sin_MDM`)

El comando `adb shell dpm set-device-owner` falla si el dispositivo tiene alguna cuenta de Google o usuario adicional configurado. Para evitar recrear el emulador en cada prueba:

1. Inicia el AVD recién creado y espera a que termine de arrancar el sistema operativo.
2. **NO inicies sesión** con ninguna cuenta de Google ni agregues cuentas en Ajustes.
3. Abre **Extended Controls** (`...` en la barra lateral del emulador) → **Snapshots**.
4. Haz clic en **Take Snapshot**, nómbralo exactamente:
   ```
   Base_Limpia_Sin_MDM
   ```
5. Cada vez que quieras repetir una prueba limpia de Device Owner o calibración ADB, carga el snapshot `Base_Limpia_Sin_MDM` para revertir el estado en segundos.

---

## 4. Comandos de Verificación y Aprovisionamiento

Con el emulador iniciado desde el snapshot limpio:

```bash
# 1. Verificar conexión ADB
adb devices

# 2. Comprobar resolución y densidad actuales
adb shell wm size
adb shell wm density

# 3. Compilar el APK de depuración
./gradlew assembleDebug

# 4. Ejecutar el script de aprovisionamiento completo (calibración + APK + Device Owner)
./scripts/provision.sh
```

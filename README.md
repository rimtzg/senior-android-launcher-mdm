# Senior Android Launcher & MDM (`senior-android-launcher-mdm`)

An open-source accessible Android Launcher, Device Owner (MDM) controller, and automated ADB provisioning toolkit designed to transform compact commercial smartphones (such as the **UNIWA Phonemax Q9**, 4.0", Android 14) into distraction-free, error-proof devices for seniors—without unlocking the bootloader or maintaining a custom ROM.

---

### Key Features

- **High-Contrast Accessible Launcher:** Simplified grid interface featuring oversized buttons for Phone Calls, Photo Speed-Dial Contacts, WhatsApp, Camera/Gallery, and a dedicated SOS emergency trigger.
- **Auditory & Haptic Feedback:** Optional Text-to-Speech (TTS) button readout and distinct vibration confirmation on touch.
- **Device Owner (MDM) Protection:** Uses native Android Enterprise APIs (`DevicePolicyManager`) to lock down system settings, prevent accidental app uninstallation or Wi-Fi/data toggles, auto-grant runtime permissions, and enforce persistent `HOME` launcher status (`LockTask` kiosk mode ready).
- **Automated ADB Provisioning:** One-command shell scripts to debloat OEM packages, adjust global `font_scale` and `wm density` (DPI), extend `long_press_timeout` for motor accessibility, disable animations, and neutralize aggressive OEM battery killers (e.g., MediaTek DuraSpeed).

---

### Repository Structure

```
senior-android-launcher-mdm/
├── app/                  # Kotlin Android application (Accessible Launcher + DeviceAdminReceiver)
├── scripts/              # ADB provisioning, debloating, and accessibility calibration scripts
│   └── provision.sh      # Automated setup script for clean Android 14 devices
├── docs/                 # AVD emulator setup guide, hardware notes, and MDM policies
└── README.md             # Project overview and quickstart instructions
```

---

### Target Hardware & Test Environment

- **Primary Target Device:** UNIWA Phonemax Q9 (4.0" display, 4G LTE, Android 14, MediaTek SoC).
- **Emulator Profile (Android Studio AVD):**
    - **Screen Size:** `4.0"` | **Resolution:** `540 x 1080 px` (or `480 x 960 px`)
    - **System Image:** `Android 14 (API 34) - Google APIs` (without Google Play Store for clean `dpm set-device-owner` testing)

---

### Quickstart: Provisioning a Clean Device

**Important:** Setting a Device Owner (`dpm set-device-owner`) requires a factory-reset device with **no Google accounts** added yet.

1. **Enable USB Debugging** on the target phone and connect it via ADB:

```bash
adb devices
```

2. **Apply visual & tactile accessibility baseline:**

```bash
adb shell settings put system font_scale 1.35
adb shell wm density 200
adb shell settings put secure long_press_timeout 1200
adb shell settings put secure screen_off_timeout 120000
adb shell settings put global window_animation_scale 0
adb shell settings put global transition_animation_scale 0
```

3. **Install the Launcher/MDM APK and assign Device Owner:**

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell dpm set-device-owner com.rimtzg.seniorlauncher/.DeviceAdminReceiver
```

4. **Disable MediaTek DuraSpeed (on MediaTek devices):**

```bash
adb shell settings put global setting.duraspeed.enabled 0
```

---

### Roadmap

- [x] Architecture definition & AVD 4.0" test profile specification
- [ ] Base Kotlin Launcher UI with high-contrast grid & TTS readout
- [ ] `DeviceAdminReceiver` & `DevicePolicyManager` lockdown policies
- [ ] Automated `scripts/provision.sh` with OEM package audit for UNIWA Phonemax Q9
- [ ] Real-world usability testing and UI/DPI refinement

---

### License

MIT License

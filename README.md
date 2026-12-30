# Orbit Buds 0.1

 **Experimental preview · No physical watch or earbuds tested yet.**

[Download the signed APK](https://github.com/bezthom/OrbitBuds/raw/refs/heads/main/OrbitBuds.apk) · [SHA-256](SHA256SUMS)

Check separate left, right and case battery readings, switch noise modes or choose an EQ preset from your wrist. For a first test, please report the watch model, Wear OS version, earbud firmware and whether readings match Nothing X. Please omit device addresses and serial numbers.

Experimental standalone Wear OS controller for CMF Buds Pro 2 (B172). No phone app, cloud connection, tracking or background service. Only Nearby devices access is requested. The watch must be paired directly with the buds using their original name. If the connection fails, disconnect your phone temporarily, take the buds out and retry. The case may need to be open for its battery reading. A dash means unavailable. Scroll vertically for all controls. Try demo uses fictional values and sends no commands.

## Install

Use current Android SDK Platform Tools and a trusted Wi-Fi network shared by the watch and computer. On the watch, tap Software version seven times under Settings → About watch → Software information to unlock Developer options. Enable ADB debugging and Wireless debugging. Choose Pair new device. Replace the placeholders below with the values on the watch. Enter the pairing code when prompted. Use the main Wireless debugging screen for the second port.

    adb pair WATCH_IP:PAIR_PORT
    adb connect WATCH_IP:CONNECT_PORT
    adb -s WATCH_IP:CONNECT_PORT install OrbitBuds.apk

Turn off debugging afterwards. See https://developer.android.com/training/wearables/get-started/debug-wifi

## Testing

Verify battery readings against Nothing X separately. Check that selecting Transparency updates the status after the device replies. Try Pop then restore your preferred EQ. Dirac may be unavailable with LDAC. No hardware validation has been performed. Find my buds sends a loud tone request. Remove both buds and keep them away from ears before testing. The app requests stop after five seconds, on leaving the screen or on Stop. Bluetooth interruptions may prevent delivery. Keep buds out of ears until silent and put them back into the case if needed.

## Build and test

On Linux with a JDK 17+, Android platform 35 and Build Tools 35, zip and openssl, from this directory run

    export ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
    export BUILD_TOOLS="$ANDROID_HOME/build-tools/35.0.0"
    bash build.sh
    javac -d checks Wire.java Test.java
    java -ea -cp checks dev.orbit.buds.Test

Build in a private folder. The script creates local.p12 and pass in the parent directory. Keep both private for future updates. A self-built APK uses a different signing key, so uninstall the distributed version before installing your own.

Protocol reference for framing, command IDs, presets and B172 behaviour
https://github.com/radiance-project/ear-web/tree/main/res/js
See bluetooth_socket.js, eq_espeon.js and MainControl_espeon.html in the adjacent MainControl directory. Independent Java implementation. Unofficial project, unaffiliated with Nothing or Samsung.

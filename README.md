# Orbit Buds 0.2

An experimental Wear OS remote for CMF Buds Pro 2 (B172). The earbuds stay connected to your Android phone. The watch uses the Wear OS Data Layer to ask the phone for battery readings and send controls. Audio stays on the phone.

**Install both apps.** Version 0.2 replaces the standalone watch connection from 0.1. Simulated protocol and command checks passed. Live watch, phone and earbud compatibility remains unverified.

| Device | Signed APK | First step |
| --- | --- | --- |
| Android phone, Android 12+ | [OrbitPhone.apk](https://github.com/bezthom/OrbitBuds/raw/refs/heads/main/OrbitPhone.apk) | Open Orbit Buds, tap Start relay and allow Nearby devices. |
| Galaxy Watch8 or nearby Wear OS device, API 31+ | [OrbitBuds.apk](https://github.com/bezthom/OrbitBuds/raw/refs/heads/main/OrbitBuds.apk) | Update the watch app, then open it after starting the phone relay. |

[SHA-256 checksums](SHA256SUMS)

## Setup

1. Keep the buds paired to the phone under the name CMF Buds Pro 2. Connect your watch to that phone normally. Both devices need Google Play services.
2. Install the phone APK on your phone. Start the relay and allow notifications if you want to see its ongoing status. You can leave the phone app in the background.
3. Sideload the watch APK onto the watch. No pairing between the watch and earbuds is needed. A v0.1 installation signed with the original certificate can be updated in place.
4. Open Orbit Buds on your watch. Look for VIA PHONE. Battery readings appear when the buds respond. A dash means unavailable. Open the case to check its reading. Swipe up for EQ and Find my buds. Demo readings are fictional.

For ADB installation use a trusted shared Wi-Fi network. On your watch tap Software version seven times in About watch → Software information. Enable ADB debugging and Wireless debugging in Developer options. The pairing port appears under Pair new device. The connection port appears on the main Wireless debugging screen.

    adb pair WATCH_IP:PAIR_PORT
    adb connect WATCH_IP:CONNECT_PORT
    adb -s WATCH_IP:CONNECT_PORT install -r OrbitBuds.apk

Turn off debugging afterwards. [Wear OS debugging guide](https://developer.android.com/training/wearables/get-started/debug-wifi)

## Troubleshooting

If the watch gets no reply, check that the phone says Ready for watch and the watch is nearby. Close Nothing X if it holds the earbud control connection, then retry. Open the case and wake the buds. If the relay stops after a restart, open the phone app and start it again. The phone releases its control socket after 45 seconds without requests. Tap Stop relay to shut down the service.

**Find my buds can be loud.** Remove both earbuds and keep them away from ears before testing. The phone requests a stop after five seconds, but a Bluetooth interruption can prevent delivery. Keep the earbuds out until silent.

## Development

The watch sends allow-listed commands and receives battery, noise control, EQ and firmware replies. The phone runs a user-started connected-device foreground service. No app account, analytics or custom backend. Please report the watch model, Android and Wear OS versions, firmware and what each screen displayed. Omit serial numbers and device addresses.

Build from a clean checkout on Linux with JDK 17+, curl, zip, unzip, openssl, Android SDK 35 and Build Tools 35. The dependency script downloads AndroidX and Google Play services from Google Maven. Both APKs must share the same application ID and signing key.

    export ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
    export BUILD_TOOLS="$ANDROID_HOME/build-tools/35.0.0"
    bash build.sh
    javac -d checks Wire.java Link.java Test.java
    java -ea -cp checks dev.orbit.buds.Test

Build inside a private parent directory. The script creates local.p12 and pass there if no key exists. Keep both private. Self-built versions use a different key, so remove distributed builds before installing your own pair.

[Protocol reference](https://github.com/radiance-project/ear-web/tree/main/res/js) · [Wear OS Data Layer](https://developer.android.com/training/wearables/data/overview)

Unofficial project, unaffiliated with Nothing, Samsung or Google.

# Orbit Buds · Free beta 0.4.0

Check CMF Buds Pro 2 battery levels, switch noise modes and change EQ from a Wear OS watch. The earbuds stay connected to your Android phone. The phone handles Bluetooth, and your watch acts as a remote.

**[Download the phone app](https://github.com/bezthom/OrbitBuds/raw/refs/heads/main/OrbitPhone.apk)**　·　**[Download the watch app](https://github.com/bezthom/OrbitBuds/raw/refs/heads/main/OrbitBuds.apk)**　·　[SHA-256](SHA256SUMS)

![Phone and watch interface with sample readings](design.png)

*Interface preview using sample data.* [Watch the 12-second mock-up](OrbitBuds-demo.mp4)

## Is my setup supported?

| Device | Beta status |
| --- | --- |
| CMF Buds Pro 2 (B172) | Battery readings reported working on an earlier build. Please check ANC, EQ and case reporting on your firmware. |
| Galaxy Watch8 | Primary target. The current build still needs on-device validation. |
| Other Wear OS watches | Experimental, Android API 31+ with Google Play services |
| Android phone | Android 12+, Google Play services and an already-paired watch |
| Other buds or iPhones | Outside this free beta |

The beta is free. No payment details or account required. The watch retries a missed connection twice. Android can restart the running phone relay after a process interruption. After reboot, open Orbit Buds and start it again. Current protocol tests cover battery, firmware, corrupted frames, case caching and command validation.

## Help test it

[Report a result](https://github.com/bezthom/OrbitBuds/issues/new?title=Beta%200.4.0%20test) with watch model, Android and Wear OS versions, earbud firmware, and the first step that worked or failed. Check whether both earbud percentages agree with Nothing X, then test opening the case, changing noise mode and reconnecting after walking away. Do not include names, account details, device addresses or serial numbers. Issues are public.

[Privacy and permissions](PRIVACY.md) · [Build notes and third-party references](NOTICES.md)

## Setup

1. Keep the buds paired to the phone under the name CMF Buds Pro 2. Connect your watch to that phone normally. Both devices need Google Play services.
2. Install the phone APK on your phone. Start the relay and allow notifications if you want to see its ongoing status. You can leave the phone app in the background.
3. Sideload the watch APK onto the watch. No pairing between the watch and earbuds is needed. A v0.1 installation signed with the original certificate can be updated in place.
4. Open Orbit Buds on your watch. Battery readings appear when the buds respond. A dash means unavailable. Open the case to check its reading. Swipe up for EQ and Find my buds. Demo readings are fictional.

For ADB installation use a trusted shared Wi-Fi network. On your watch tap Software version seven times in About watch → Software information. Enable ADB debugging and Wireless debugging in Developer options. The pairing port appears under Pair new device. The connection port appears on the main Wireless debugging screen.

    adb pair WATCH_IP:PAIR_PORT
    adb connect WATCH_IP:CONNECT_PORT
    adb -s WATCH_IP:CONNECT_PORT install -r OrbitBuds.apk

Turn off debugging afterwards. [Wear OS debugging guide](https://developer.android.com/training/wearables/get-started/debug-wifi)

## Troubleshooting

If the watch gets no reply, check that the phone says Ready for watch and the watch is nearby. Check the phone status code and retry. Open the case and wake the buds. If the relay stops after a restart, open the phone app and start it again. The phone releases its control socket after 45 seconds without requests. Tap Stop to shut down the service.

**Find my buds can be loud.** Remove both earbuds and keep them away from ears before testing. The phone requests a stop after five seconds, but a Bluetooth interruption can prevent delivery. Keep the earbuds out until silent.

## Development

The watch sends allow-listed commands and receives battery, noise control, EQ and firmware replies. The phone runs a user-started connected-device foreground service. No app account, analytics or custom backend. Please report the watch model, Android and Wear OS versions, firmware and what each screen displayed. Omit serial numbers and device addresses.

Build from a clean checkout on Linux with JDK 17+, curl, zip, unzip, openssl, Android SDK 35 and Build Tools 35. The dependency script downloads AndroidX and Google Play services from Google Maven. Both APKs must share the same application ID and signing key.

    export ANDROID_JAR="$ANDROID_HOME/platforms/android-35/android.jar"
    export BUILD_TOOLS="$ANDROID_HOME/build-tools/35.0.0"
    bash build.sh
    javac -d checks Wire.java Link.java Readings.java Test.java Capture.java CaseTest.java
    java -ea -cp checks dev.orbit.buds.Test
    java -ea -cp checks dev.orbit.buds.Capture
    java -ea -cp checks dev.orbit.buds.CaseTest

Build inside a private parent directory. The script creates local.p12 and pass there if no key exists. Keep both private. Self-built versions use a different key, so remove distributed builds before installing your own pair.

[Protocol reference](https://github.com/radiance-project/ear-web/tree/main/res/js) · [Wear OS Data Layer](https://developer.android.com/training/wearables/data/overview)

Unofficial project, unaffiliated with Nothing, Samsung or Google.

Version 0.2.2 fixes validation of incoming payload checksums. Battery and firmware test vectors from [nada-protocol 0.1.2](https://docs.rs/nada-protocol/0.1.2/nada_protocol/frame/index.html) for B172. The reply parser also supports whole-frame checksums.

When the buds omit the case, the relay reuses the latest measured case value for up to six hours within the same service session. The v0.4.0 watch shows Saved in the case slot for such readings. Older watch versions show the percentage without identifying saved values. A dash means no reading available. Try placing one earbud in the open case and tapping Refresh.

## Interface

The generated graphite illustrations are decorative and do not indicate your physical colour option. Studio.java renders three independent battery bars in left, case, right order. The lightning glyph is the reported status flag. Saved denotes a previous case value. Use the expandable help row for setup notes. The phone app manages the relay. The watch handles ANC, EQ and finding earbuds.

The design preview in preview.html is a visual mock-up with sample data, separate from the Android builds. Keep hardware.png next to it.

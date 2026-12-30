#!/bin/bash
set -eu
umask 077
B=${BUILD_TOOLS:-../android-15}
A=${ANDROID_JAR:-../android-35/android.jar}
mkdir -p out/classes out/res/drawable
cp orbit.xml out/res/drawable/
"$B/aapt2" compile --dir out/res -o out/res.zip
"$B/aapt2" link -I "$A" --manifest AndroidManifest.xml -o out/base.apk out/res.zip
if [ -f ../ecj.jar ]; then
 java -jar ../ecj.jar -proc:none -1.8 -classpath "$A" -d out/classes Main.java Wire.java
else
 javac --release 8 -classpath "$A" -d out/classes Main.java Wire.java
fi
"$B/d8" --min-api 31 --lib "$A" --output out out/classes/dev/orbit/buds/*.class
(cd out && zip -q base.apk classes.dex)
"$B/zipalign" -f 4 out/base.apk out/aligned.apk
if [ ! -f ../local.p12 ]; then
 openssl rand -hex 20 > ../pass
 keytool -genkeypair -keystore ../local.p12 -alias orbit -storepass "$(cat ../pass)" -keyalg RSA -validity 7000 -dname CN=Orbit
fi
"$B/apksigner" sign --ks ../local.p12 --ks-pass file:../pass --out OrbitBuds.apk out/aligned.apk
"$B/apksigner" verify --verbose OrbitBuds.apk

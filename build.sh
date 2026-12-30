#!/bin/bash
set -eu
umask 077
B=${BUILD_TOOLS:-../android-15}
A=${ANDROID_JAR:-../android-35/android.jar}
bash deps.sh
mkdir -p out/{res/drawable,libs,src,dex,classes}
cp orbit.xml out/res/drawable/
mkdir -p out/res/drawable-nodpi
cp hardware.png out/res/drawable-nodpi/
for d in deps/*/res;do
 "$B/aapt2" compile --dir "$d" -o "out/libs/$(basename "$(dirname "$d")").zip"
done
"$B/aapt2" compile --dir out/res -o out/res.zip
packages=$(sed -n 's/.*package="\([^"]*\)".*/\1/p' deps/*/AndroidManifest.xml|paste -sd:)
for name in OrbitBuds OrbitPhone;do
 m=AndroidManifest.xml
 if [ "$name" = OrbitPhone ];then m=PhoneManifest.xml;fi
 cp "$m" out/AndroidManifest.xml
 "$B/aapt2" link -I "$A" --manifest out/AndroidManifest.xml --java out/src --extra-packages "$packages" -o out/$name.apk out/libs/*.zip out/res.zip
done
jars=(deps/*/classes.jar deps/*.jar)
cpj=$(IFS=:;echo "${jars[*]}")
src=(Studio.java Readings.java Main.java Wire.java Link.java Phone.java Relay.java $(find out/src -name R.java))
if [ -f ../ecj.jar ];then
 java -jar ../ecj.jar -nowarn -proc:none -1.8 -classpath "$A:$cpj" -d out/classes "${src[@]}"
else
 javac --release 8 -classpath "$A:$cpj" -d out/classes "${src[@]}"
fi
(cd out/classes && zip -qr ../code.jar .)
"$B/d8" --min-api 31 --lib "$A" --output out/dex out/code.jar "${jars[@]}"
if [ ! -f ../local.p12 ];then
 openssl rand -hex 20 > ../pass
 keytool -genkeypair -keystore ../local.p12 -alias orbit -storepass "$(cat ../pass)" -keyalg RSA -validity 7000 -dname CN=Orbit
fi
for name in OrbitBuds OrbitPhone; do
 zip -qj out/$name.apk out/dex/*.dex
 "$B/zipalign" -f 4 out/$name.apk out/aligned.apk
 "$B/apksigner" sign --ks ../local.p12 --ks-pass file:../pass --out "$name.apk" out/aligned.apk
 "$B/apksigner" verify --print-certs "$name.apk"
done
sha256sum OrbitBuds.apk OrbitPhone.apk > SHA256SUMS

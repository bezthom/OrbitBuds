#!/bin/bash
set -eu
mkdir -p deps
get(){
 local file=${1##*/}
 file="${file}-$2"
 if [ ! -e deps/"$file"/classes.jar ]; then
 curl -fsSL --retry 3 "https://dl.google.com/dl/android/maven2/$1/$2/$file.aar" -o "deps/$file.aar"
 unzip -qo "deps/$file.aar" -d "deps/$file"
 fi
}
for spec in wearable:18.2.0 base:18.5.0 basement:18.4.0 tasks:18.2.0;do
 get com/google/android/gms/play-services-${spec%:*} ${spec#*:} &
done
get androidx/core/core 1.3.2 &
wait
jar(){
 local file=${1##*/}-$2.jar
 [ -s deps/"$file" ] || curl -fsSL --retry 3 "https://dl.google.com/dl/android/maven2/$1/$2/$file" -o "deps/$file"
}
jar androidx/collection/collection 1.1.0 &
jar androidx/lifecycle/lifecycle-common 2.2.0 &
jar androidx/arch/core/core-common 2.1.0 &
jar androidx/annotation/annotation 1.2.0 &
for s in fragment/fragment:1.1.0 activity/activity:1.0.0 savedstate/savedstate:1.0.0 lifecycle/lifecycle-runtime:2.2.0 lifecycle/lifecycle-viewmodel:2.2.0 lifecycle/lifecycle-livedata-core:2.2.0 arch/core/core-runtime:2.1.0 versionedparcelable/versionedparcelable:1.1.1 loader/loader:1.0.0 customview/customview:1.0.0 viewpager/viewpager:1.0.0;do
 get androidx/${s%:*} ${s#*:} &
done
wait

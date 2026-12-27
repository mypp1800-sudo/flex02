#!/bin/bash
# run inside the Capacitor project folder, after "npx cap add android"
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
cp "$HERE"/*.java android/app/src/main/java/com/example/flex02/
M=android/app/src/main/AndroidManifest.xml
sed -i 's|<application|<application android:requestLegacyExternalStorage="true"|' $M
sed -i 's|</manifest>|<uses-permission android:name="android.permission.READ_MEDIA_AUDIO"/><uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" android:maxSdkVersion="32"/></manifest>|' $M

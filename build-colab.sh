#!/bin/bash
set -e
HERE="$(cd "$(dirname "$0")" && pwd)"
W=/content/build; rm -rf $W; mkdir -p $W/app/www $W/sdk/cmdline-tools; cd $W
curl -fsSL https://deb.nodesource.com/setup_22.x | bash - >/dev/null
apt-get install -y nodejs openjdk-21-jdk-headless unzip >/dev/null
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ANDROID_HOME=$W/sdk
wget -q https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip -O c.zip
unzip -q c.zip -d sdk/cmdline-tools
mv sdk/cmdline-tools/cmdline-tools sdk/cmdline-tools/latest
SM=$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager
yes | $SM --licenses >/dev/null || true
$SM "platform-tools" "platforms;android-35" "build-tools;35.0.0" >/dev/null
cp "$HERE/index.html" app/www/; cd app
for u in $(grep -o 'https://cdn.jsdelivr.net[^"]*' www/index.html); do
  f=$(basename $u); curl -fsSL $u -o www/$f; sed -i "s|$u|$f|" www/index.html
done
npm init -y >/dev/null
npm i @capacitor/core@7 @capacitor/android@7 >/dev/null
npm i -D @capacitor/cli@7 >/dev/null
npx cap init "Flex 02" com.example.flex02 --web-dir=www
npx cap add android
bash "$HERE/native/setup.sh"
cd android && ./gradlew assembleDebug -q
cp app/build/outputs/apk/debug/app-debug.apk /content/flex02.apk
echo "APK ready: /content/flex02.apk"

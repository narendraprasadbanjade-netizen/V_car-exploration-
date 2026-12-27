#!/usr/bin/env bash
set -euo pipefail

echo "=== Wild World — Android Build Script ==="
./gradlew :app:compileDebugKotlin :app:testDebugUnitTest :app:assembleDebug
echo "Build complete. APK located under app/build/outputs/apk/debug/"

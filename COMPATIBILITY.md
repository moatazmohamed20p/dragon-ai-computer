# Infinix Smart 9 compatibility diagnosis
Upstream OpenMinis APK failed: App not installed as app isn't compatible with your phone.
Evidence: APK native libs only arm64-v8a (16 libs); source abiFilters arm64-v8a only; minSdk 26, targetSdk 35, extractNativeLibs true, largeHeap true, camera feature required=false. No required hardware feature found in manifest that explains it.
Smart 9: Helio G81 is 64-bit silicon, but Android 14 Go edition devices commonly ship a 32-bit (armeabi-v7a) userspace. An arm64-only APK is therefore incompatible despite the SoC. Do not force install.
32-bit OpenMinis port is major: build_proot.sh, prepare_android_sandbox.sh (Alpine aarch64 rootfs), build_rclone_android.sh (android/arm64), FFmpeg/LAME/ONNX/sherpa native deps are hardcoded aarch64/arm64. Porting needs armv7 PRoot+Alpine armv7 rootfs+rclone android/arm+all native libs and QA.
Fastest Smart 9 path: Dragon AI Computer Lite in lite/ (no native libs, universal 32/64-bit, minSdk 26) with terminal/browser/files/agent WebView, plus Rakazo Android client (universal APK includes armeabi-v7a) once hidden Rakazo server is hosted. Full OpenMinis Dragon APK remains for arm64 phones.

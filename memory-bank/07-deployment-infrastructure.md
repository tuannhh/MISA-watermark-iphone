# 07 — Build, chạy và phát hành

## Công cụ (đã cài 2026-12-28 qua Homebrew)

`openjdk@21`, `gradle`, `android-commandlinetools`; SDK ở `~/Library/Android/sdk`; máy ảo `misa_phone` (Android 14).

```bash
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
export ANDROID_HOME=$HOME/Library/Android/sdk
echo "sdk.dir=$ANDROID_HOME" > local.properties      # một lần, không vào git

$ANDROID_HOME/emulator/emulator -avd misa_phone      # mở máy ảo
./gradlew :core:testDebugUnitTest :app:lintDebug
./gradlew :core:connectedDebugAndroidTest
./gradlew :app:installDebug
./gradlew :app:assembleRelease                       # app/build/outputs/apk/release/app-release.apk
```

Mã Android nằm ở worktree `/Users/tuanbui/misa-watermark-android` của cùng repo với bản iOS.

## Cài thử cho đồng nghiệp

Tải APK ở [GitHub Releases](https://github.com/tuannhh/MISA-watermark-iphone/releases/tag/android-v1.0-ban-thu), mở trên máy Android, cho phép "Cài ứng dụng không rõ nguồn gốc". Không có hạn 7 ngày như bản cài thử trên iPad.

**APK này ký bằng khoá debug của máy build**, chỉ để thử. Bản chính thức ký khoá khác nên người dùng phải gỡ bản thử rồi cài lại (mất các mẫu watermark tự thêm).

Bộ cài không đưa vào lịch sử git (`.gitignore` chặn `*.apk`), mỗi bản đính kèm vào một GitHub Release:

```bash
gh release create <tag> <file.apk> --target android --prerelease --title "…" --notes "…"
```

## Trước khi lên Google Play

Danh sách việc cho bên mobile ở `12-release-handover.md`.

1. Tài khoản Google Play Console của **tổ chức MISA**.
2. Tạo và cất giữ **khoá ký chính thức**. Không đưa khoá vào git.
3. Xác nhận `applicationId` `vn.com.misa.watermark` (đang tạm đặt, lên Play rồi không đổi được).
4. Khai báo với Google lý do dùng foreground service `dataSync`.

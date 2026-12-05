# RCC Android 建置指南

一般安裝與使用請見 [專案 README](../README.md)。

## 開發環境

| 項目 | 版本 |
| --- | --- |
| JDK | 17 以上 |
| Android SDK Platform | 35 |
| Gradle | 8.9 |
| Android Gradle Plugin | 8.7.3 |
| 測試裝置的最低 Android 版本 | Android 8.0（API 26） |

## 建置 APK

使用 Android Studio 開啟 `Android/` 目錄，安裝 Android SDK Platform 35 後同步 Gradle。選擇 **Build → Build Bundle(s) / APK(s) → Build APK(s)**，或在 `Android/` 目錄執行：

~~~shell
gradle :app:assembleDebug
~~~

產物：`app/build/outputs/apk/debug/app-debug.apk`。這個開發版通常使用 Android Studio 的本機偵錯金鑰，不一定能覆蓋安裝官方 Releases 的 APK。若只是使用 RCC，請從 [Releases](https://github.com/YuNaiAFK/RCC/releases/latest) 下載。

## 發佈新版

1. 在 `app/build.gradle` 和 `build-apk.ps1` 同步更新版本名稱與版本代碼。
2. 用既有發佈金鑰簽署 APK，讓使用者能保留設定並覆蓋安裝。Windows 的 `build-apk.ps1` 會執行地址與版本比較測試、建置 APK 並驗證簽章；`-SdkKit` 指向已解壓縮的 Android SDK Platform 35 與 Windows Build Tools 35.0.0 套件所在目錄，`-DebugKeystore` 指向既有簽署金鑰。不要將金鑰提交到 Git。
3. 對應提交建立 `v<版本名稱>` 標籤，例如 `v1.5`；在 GitHub 建立正式 Release 並附上名為 `RCC-debug.apk` 的安裝檔。App 只會提示有 APK 附件的正式最新版，不會以 Git 標籤或預發行版當作更新。

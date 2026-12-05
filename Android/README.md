# RCC for Android

手機連上路由器的 Wi-Fi → 開啟 RCC → 輸入管理 IP（例如 192.168.1.1）→ 在 App 內的路由器管理頁面輸入管理員帳號與密碼。管理員密碼不一定和 Wi-Fi 密碼相同。

只輸入 IP 時，RCC 會使用 HTTP。若路由器支援 HTTPS，可輸入完整位址，例如 https://192.168.1.1:8443。無法驗證 HTTPS 憑證時，RCC 會停止連線。登入後可使用的功能由路由器提供。

## 用捷徑重新連線

首頁「最近使用」會列出最近十個不同的位址。點選捷徑即可開啟管理頁面；點選旁邊的「改名」可自訂別名，例如「客廳路由器」。設定別名後，捷徑仍會顯示原本的位址。

移除單一捷徑或清空「最近使用」，都不會刪除已儲存的登入資訊。

## 儲存並填入登入資訊

1. 在路由器管理頁面點選「登入資訊」，輸入管理員帳號與密碼，再點選「儲存」。
2. 下次登入時點選「登入資訊」→「填入網頁」，確認後自行點選網頁上的「登入」。

帳號與密碼會加密儲存在這支手機上，並依通訊協定、IP 與連接埠分開。HTTP 頁面會在填入前請你確認。可在「登入資訊」更新或刪除資料。填入功能適用於常見的網頁登入表單；若路由器使用系統驗證對話框或特殊表單，請手動登入。

## 切換亮色與暗色

使用首頁右上角的「暗色模式」開關。RCC 會記住你的設定。在 Android 13 以上，內建瀏覽器也會嘗試將管理網頁調暗，實際效果依網頁而異。

## 檢查更新

每次開啟 RCC 或回到 App 時，會在背景向 GitHub 檢查新版；沒有網路也能照常使用路由器管理功能。首頁也可點選「檢查更新」。有新版時可前往 GitHub 下載 APK，再自行覆蓋安裝。

## 安裝

從 [GitHub Releases](https://github.com/YuNaiAFK/RCC/releases/latest) 下載 RCC-debug.apk 並傳到 Android 手機，再開啟檔案安裝。若系統阻擋安裝，請依手機提示允許目前的檔案管理應用程式安裝此 APK。此 APK 使用偵錯簽署，適合在自己的裝置上試用。

介面參考 [JHenTai](https://github.com/jiangtian616/JHenTai) 的手機版清單設計；RCC 使用自己的程式碼、圖示和路由器操作介面。

## 從原始碼建置

使用 Android Studio 開啟本目錄，安裝 Android SDK Platform 35，並用 JDK 17 以上同步 Gradle。從 **Build → Build Bundle(s) / APK(s) → Build APK(s)** 產生偵錯安裝檔。APK 位於 app/build/outputs/apk/debug/app-debug.apk。也可以使用 Gradle 8.9 執行 gradle :app:assembleDebug。

支援 Android 8.0 以上。

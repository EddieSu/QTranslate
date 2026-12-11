# QTranslate 現況

上游開源桌面翻譯工具的 fork。最新公司版是 v1.5.0-sheico.2（2026-12-10）：除了中文輸入法修正，還收了上游「安裝版的資料放在各人 `%APPDATA%`」的修正，能整台電腦安裝一份、每位同仁設定分開。公司版從這個 fork 的 GitHub Release 建出，重新打包成內部包，再交給公司的軟體目錄安裝。待補：有誰在用。

更新：2026-12-11

## 線上
- 不是線上服務，是 Kotlin 寫的桌面翻譯工具：在任何程式選取文字按 `Ctrl+Q` 就跳出翻譯，翻譯引擎、OCR、語音都做成外掛（plugin）。
- 版本：最新 tag v1.5.0-sheico.2（指在 `sheico/1.5.0-machine-install`，PR 8），Release 2026-12-11 建好；上一版 v1.5.0-sheico.1（2026-10-26）。CHANGELOG 最上面只寫到 1.4.1（2026-08-18）。
- README 的下載連結指向上游 `ahatem/QTranslate` 的 Releases。公司版是在這個 fork 推 tag 後由 GitHub Actions 建出 Windows 套件、發在 fork 的 GitHub Release；再依公司政策拿掉會把文字送到外部的外掛，重新打包成內部包。1.5.0-sheico.1 由現場用佈署工具替每人各裝一份（ADR-0001）；1.5.0-sheico.2 起改由公司軟體目錄以 SYSTEM 裝到 `Program Files` 給整台電腦用，舊的每人一份會在同仁下次登入時搬走設定後移除（ADR-0002）。
- 軟體目錄：測試目錄已上架，並在測試電腦驗過安裝、移除，以及一般帳號登入後的設定搬移與啟動（2026-12-11）；正式目錄還沒上。

## 進行中
- PR 8（`sheico/1.5.0-machine-install` → `sheico/1.5.0-ime-fix`）待合併。
- 沒有進行中的 OpenSpec change，也沒有狀態是進行中的工單。

## 已知問題
- OpenProject 與 GitHub 上沒有未結案的錯誤回報（2026-12-10 查）。
- 剛裝好第一次啟動時，讀設定可能超過 5 秒而先用預設值，畫面跳出「Settings took too long to load」；設定讀完後會跟上，第二次啟動正常。上游原本的行為。
- 同一台電腦兩位使用者同時登入（快速切換使用者）時，後登入的人開不起自己那份：判斷「已經開著」用的是整台電腦共用的固定本機連接埠。上游原本的設計。

## 下一步
- 決定是否把 QTranslate 上公司正式軟體目錄。
- OP 1740（New）：處理 fork 的 develop 跟上游分岔；它帶著舊版輸入法修正，又要收中文文件，之後同步或回送上游會衝突。

---
🤖 claude-opus-5-5 · effort: xhigh · 2026-12-11

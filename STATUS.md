# QTranslate 現況

上游開源桌面翻譯工具的 fork，已出過公司版 v1.5.0-sheico.1（2026-10-26）；公司版從這個 fork 的 GitHub Release 建出，再重新打包成內部包安裝到現場電腦。待補：有誰在用。

更新：2026-12-10

## 線上
- 不是線上服務，是 Kotlin 寫的桌面翻譯工具：在任何程式選取文字按 `Ctrl+Q` 就跳出翻譯，翻譯引擎、OCR、語音都做成外掛（plugin）。
- 版本：最新 tag v1.5.0-sheico.1（2026-10-26）；但 CHANGELOG 最上面只寫到 1.4.1（2026-08-18）。
- README 的下載連結指向上游 `ahatem/QTranslate` 的 Releases。公司版是在這個 fork 推 tag 後由 GitHub Actions 建出 Windows 套件、發在 fork 的 GitHub Release；再依公司政策拿掉會把文字送到外部的外掛，重新打包成內部包放到檔案伺服器，由現場用佈署工具安裝（見 ADR-0001）。待補：檔案伺服器上的實際路徑。

## 進行中
- 沒有進行中的 OpenSpec change，也沒有狀態是進行中的工單。

## 已知問題
- OpenProject 與 GitHub 上沒有未結案的錯誤回報（2026-12-10 查）。

## 下一步
- OP 1740（New）：處理 fork 的 develop 跟上游分岔；它帶著舊版輸入法修正，又要收中文文件，之後同步或回送上游會衝突。

---
🤖 claude-opus-5-5 · effort: xhigh · 2026-12-10

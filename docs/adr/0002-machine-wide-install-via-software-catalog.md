# ADR-0002: 內部版改成整台電腦安裝：收上游 PR 335，安裝交給公司軟體目錄

2026-12-10 公司要把 QTranslate 放進自助軟體目錄：背景服務以 SYSTEM 身分裝到 `Program Files`，同一台電腦的每位同仁共用一份程式、設定各自分開。1.5.0 做不到，它把設定、歷史紀錄和外掛都放在程式旁邊，所以先前的佈署工具只能替每個人各裝一份到自己的 `%LOCALAPPDATA%\Programs\QTranslate`。直接裝到 `Program Files` 也不行：1.5.0 用 `File.canWrite()` 判斷程式資料夾能不能寫，這個方法在 Windows 只看唯讀屬性、不看權限，會誤判成可寫而存不進設定；就算退到 `%APPDATA%\QTranslate`，外掛、介面語言也只從資料目錄讀，會找不到內建外掛。上游在 1.5.0 之後已經修好，但還沒發行：PR 335（2026-10-04）改成「程式旁邊沒有 `portable.flag` 就是安裝版」，各人資料放在 `%APPDATA%\QTranslate`、內建外掛等從安裝資料夾讀；PR 476（2026-12-08）改成實際建一個檔案來判斷能不能寫。因此 `1.5.0-sheico.2` 在 `sheico/1.5.0-ime-fix` 上再 cherry-pick 這兩個 commit，程式碼和上游 `0fb4608b` 只差三個不相干、沒收的修正；另外收了上游的 CI 修正 `fbd0f405`（macOS 執行環境改用 `macos-15`），因為 GitHub 已停用 `macos-14`，不收就建不出 Release。安裝程式不放在 fork，由軟體目錄的套件腳本負責：拷到 `Program Files` 並拿掉 `portable.flag`、在「已安裝的程式」登記、建所有使用者的開始功能表捷徑、用 HKLM Run 開機常駐在系統匣；每位同仁第一次登入時（Active Setup）依 Windows 顯示語言給公司預設設定（中文給繁中那份，其他給翻譯目標高棉文那份），並把舊佈署工具裝的每人一份搬走設定後移除。這修改了 ADR-0001 的「分支除了輸入法修正沒有其他改動」；換回官方包的條件也變成「上游發行的版本同時收錄 PR 333 與 PR 335」，到時套件腳本照用，只換程式。代價：fork 又多帶了上游還沒發行的程式碼；上游 PR 335 的程式沒有在公司跑過單元測試（Release workflow 不跑測試），靠「與上游 commit 內容相同」沿用上游 CI 的結果，再加上測試電腦的實機驗證。

**否決的做法**：
- 收上游的 MSI 安裝程式（PR 336）：它是每使用者安裝；改成整台電腦安裝後，jpackage 產生的 MSI 仍做不到開機常駐和公司預設設定，還要在 fork 裡拿掉雲端外掛，公司專用的改動會一直留在 fork。
- 直接用上游 develop 建置：比 1.5.0 多兩百多個還沒發行的 commit，風險遠大於這兩個修正。
- 只把 `canWrite()` 換成實際寫入判斷：資料會退到 `%APPDATA%`，但外掛、介面語言仍只從資料目錄讀，裝在 `Program Files` 會找不到內建外掛。

**來源**：PR 8（分支 `sheico/1.5.0-machine-install`，commit `0aae390f`、`8bd7954c`、`6c6dcda1`、`bb0f2bce`）與 tag `v1.5.0-sheico.2`；上游 PR 335（`0fb4608b`）、PR 476（`9b0ac1da`）、CI 修正 `fbd0f405`；PR 8 留言的實機驗證結果（2026-12-11）；worklog 2026-W50「QTranslate 改成整台電腦安裝」那一筆

---
🤖 claude-opus-5-5 · effort: xhigh · 2026-12-11

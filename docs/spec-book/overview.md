# 桌面翻譯工具公司內部版（QTranslate）概要

## 系統概要

### 摘要

QTranslate 是一套開源的桌面翻譯工具：在任何程式裡選取文字、按 Ctrl+Q 就跳出譯文，另外有文字辨識、語音、拼字檢查、字典與文件翻譯，所有服務都做成外掛。這個 repo 是上游 ahatem/QTranslate 的 fork，公司用它建置內部版。

公司改的只有一件事：補上中文注音輸入時字會被吃掉的修正，並在版本號加上「-sheico.N」。上游正式版收錄這個修正後，就改回官方版。

### 這個軟體是什麼

上游 QTranslate 是原本 Questsoft 的 QTranslate 停止開發之後，由社群用 Kotlin 整個重寫的版本。它的核心設計是「每個服務都是外掛」：翻譯引擎、文字辨識、語音合成、拼字檢查、字典都是執行時才安裝的 JAR 檔，某個服務改了介面或停用時，換掉外掛就好，主程式照常運作。內建的外掛有 Google、Bing、AI（經 OpenRouter 或本機模型）、DeepL、Mozhi、MyMemory、Reverso、Yandex 等翻譯服務、維基百科與維基詞典查詢，以及可以指定自己 CSV 詞彙表的字典。主要用法是快速翻譯：選取文字按 Ctrl+Q，不必開主視窗就看得到譯文。

### 公司為什麼用它

公司把內部版裝在現場的電腦上，讓同仁在任何程式裡選取文字就能翻譯；2026-08-29 的輸入法問題就是現場用注音打字時回報的。實際有哪些單位、多少人在用，以及當初為什麼選這套工具，來源文件沒有寫，待補。

### 公司改了什麼

| 改動 | 內容 | 在哪裡 |
|---|---|---|
| 中文輸入法修正 | 用注音在主視窗輸入框打字時，還沒選字的注音會永久留在框裡（打「測試」變成「ㄘㄜ測ㄕ測試」）。原因是程式把狀態寫回輸入框時蓋掉了輸入法組字中的內容。修正後組字期間不動輸入框的文字，選完字才接著處理，半成品的注音也不會被拿去翻譯、拼字檢查或寫進歷史 | 內部版的建置分支；`develop` 上也有 1.4.1 時的版本與回歸測試 |
| 版本號後綴 | 內部版的版本字串是上游版號加 `-sheico.N`，「關於」視窗看得出是內部版 | 內部版的建置分支 |
| 公司的說明文件 | `CLAUDE.md`、`GLOSSARY.md`、`docs/adr/`、`STATUS.md`，以及 CHANGELOG 裡兩個內部版的段落 | `develop` |

輸入法修正先在 2026-08-29 做成內部版 1.4.1-sheico.1，同時以 PR 234 送回上游。上游作者把它改寫成 PR 333，2026-10-03 才合進上游的 develop，9 月 29 日發行的上游 1.5.0 沒有收錄。偏偏另一個翻譯失敗的問題（OP 1511：Google 主要網址被限流後，1.4.1 讀不懂備用網址的回應）只有 1.5.0 修好，沒有任何官方版本同時有兩個修正，所以 2026-10-26 出了內部版 1.5.0-sheico.1：上游 1.5.0 加上 PR 333 的修正，沒有其他改動。

### 範圍

| 做的事 | 說明 |
|---|---|
| 在上游正式版補輸入法修正 | 建置分支等於上游正式版的 tag，加上修正與版本號，沒有其他改動 |
| 建置內部版 | 推 tag 後由這個 fork 的 GitHub Actions 建出 Windows 套件 |
| 記錄公司的決定 | 詞彙表、決策紀錄、現況與版本紀錄 |

| 不做的事 | 說明 |
|---|---|
| 另外開發功能 | 功能都跟上游走，公司只補修正 |
| 長期維護分岔的版本 | 上游正式版收錄輸入法修正後就改回官方包，fork 只留著備查 |

### 角色與利害關係人

| 角色 | 是誰 | 跟系統的關係 |
|---|---|---|
| 使用者 | 裝了內部版的現場同仁 | 選取文字翻譯；不要自己升級到官方版 |
| IT 維護者 | 資訊管理處 | 建內部版、重新打包成內部包、用佈署工具安裝到現場電腦、追蹤上游進度 |
| 上游作者與社群 | 上游 QTranslate 專案 | 開發主程式與外掛；公司的修正送回上游 |

來源：`README.md`（上游）、`GLOSSARY.md`、`STATUS.md`、`CHANGELOG.md`（1.5.0-sheico.1、1.4.1-sheico.1 兩段）、`docs/adr/0001-sheico-internal-build-from-fork.md`、git log（commit 95d5bcc、6ac3feb、1db753d、8deea38）

## 系統全貌

### 摘要

QTranslate 是 Windows 上的桌面程式，Windows 套件自帶精簡過的 Java 執行環境。主程式分成外掛介面、商業邏輯、Swing 介面與組裝四層，服務都由外掛提供，各自連到外部的翻譯與查詢服務。

公司版的建置走 GitHub Actions：在這個 fork 推版本 tag，就建出 Windows 套件並發在 fork 的 Release；IT 再拿掉部分會把文字送到外部的外掛，重新打包成內部包。

### 程式的組成

```mermaid
flowchart TB
    APP["app<br/>組裝與啟動"]
    UI["ui-swing<br/>Swing 介面"]
    CORE["core<br/>商業邏輯、設定、歷史"]
    API["api<br/>外掛介面"]
    PLG["plugins<br/>Google、Bing、AI、DeepL 等外掛"]
    EXT["外部翻譯與查詢服務"]
    DATA[("資料目錄<br/>設定、外掛資料、翻譯歷史")]

    APP --> UI
    APP --> CORE
    UI --> CORE
    CORE --> API
    PLG --> API
    PLG -->|"經網路"| EXT
    CORE <--> DATA
```

| 組成 | 用途 |
|---|---|
| `api` | 外掛介面，外掛只依賴這一層 |
| `core` | 商業邏輯、設定、翻譯歷史、外掛管理 |
| `ui-swing` | 主視窗、快速翻譯視窗、設定頁等 Swing 介面；公司的輸入法修正在這一層的輸入框元件 |
| `app` | 組裝各層、啟動程式 |
| `plugins` | 各服務的實作，每個外掛是一個 JAR，執行時安裝；`plugins/common` 是共用的連線與語言工具 |
| 資料目錄 | 預設在程式旁邊，不能寫時退到 `%APPDATA%\QTranslate` |

### 內部版從哪裡來

```mermaid
flowchart LR
    UP["上游正式版 tag"] --> BR["建置分支<br/>sheico/上游版號-ime-fix"]
    FIX["輸入法修正"] -->|"cherry-pick"| BR
    BR --> VER["版本號改成<br/>上游版號-sheico.N"]
    VER --> TAG["推同名 tag"]
    TAG --> GA["fork 的 GitHub Actions<br/>建 Windows 套件"]
    GA --> REL["fork 的 GitHub Release"]
    REL --> PKG["IT 重新打包成內部包"]
    PKG --> PC["佈署工具安裝到現場電腦"]
```

| 分支或 tag | 內容 |
|---|---|
| `develop`（預設分支） | 上游 2026-08-26 的 develop，加上 1.4.1 時的輸入法修正與回歸測試，以及公司的說明文件；程式版本仍是 1.4.1 |
| `sheico/1.4.1-ime-fix`、tag `v1.4.1-sheico.1` | 上游 1.4.1 加上輸入法修正（2026-08-29） |
| `sheico/1.5.0-ime-fix`、tag `v1.5.0-sheico.1` | 上游 1.5.0 加上 PR 333 的修正與版本號（2026-10-26），目前的內部版 |
| `main` | 停在上游 1.4.1 正式版（2026-08-18） |

### 往來的外部系統

| 外部系統 | 方向 | 交換什麼 | 什麼時候 |
|---|---|---|---|
| 翻譯與查詢服務 | 送出、取回 | 選取的文字送到使用者選的服務，取回譯文、讀音、拼字建議或釋義 | 每次翻譯或查詢 |
| GitHub Actions | 建置 | 推 tag 後建出 Windows 套件並發在 fork 的 Release | 每次出內部版 |
| 上游 GitHub | 回送 | 公司的修正以 PR 送回上游 | 有修正時 |

來源：`README.md`（上游的 Architecture、Installation、Services & plugins）、`settings.gradle.kts`、`.github/workflows/release.yml`、`GLOSSARY.md`、`docs/adr/0001-sheico-internal-build-from-fork.md`、`STATUS.md`、git 分支與 tag

## 作業流程

### 摘要

使用者在任何程式選取文字、按 Ctrl+Q 看譯文，需要時開主視窗做較長的翻譯、文字辨識或文件翻譯。

IT 出內部版時，從上游正式版 tag 開建置分支、補上輸入法修正並改版本號，推 tag 讓 GitHub Actions 建出 Windows 套件，再重新打包成內部包、用佈署工具裝到現場。上游正式版收錄修正後，改回官方包。

### 流程一：使用者翻譯

```mermaid
flowchart LR
    A["在任何程式選取文字"] --> B["按 Ctrl+Q"]
    B --> C["快速翻譯視窗顯示譯文"]
    C -->|"需要更多"| D["開主視窗：<br/>回譯、文字辨識、文件翻譯"]
```

| 步驟 | 做什麼 | 說明 |
|---|---|---|
| 1 | 選取文字 | 在任何程式都可以 |
| 2 | 快速翻譯 | 按 Ctrl+Q 跳出小視窗顯示譯文；Ctrl+Shift+T 可以把譯文直接貼回原處（實驗性） |
| 3 | 主視窗 | 打字或貼上翻譯；可以看回譯、摘要或改寫，翻譯整份 DOCX、PDF、TXT、SRT、VTT，查翻譯歷史 |
| 4 | 不要自己升級 | 內部版的版本號在比較上會被當成比官方版舊，所以種子設定關掉了自動檢查更新，使用者也不要自己升級到官方版 |

### 流程二：IT 建置與發佈內部版

```mermaid
flowchart TD
    A["上游正式版缺輸入法修正"] --> B["從上游 tag 開建置分支"]
    B --> C["cherry-pick 輸入法修正<br/>改版本號"]
    C --> D["比對修正後的檔案與上游一致"]
    D --> E["推同名 tag"]
    E --> F["GitHub Actions 建 Windows 套件<br/>發在 fork 的 Release"]
    F --> G["拿掉部分外掛，重新打包成內部包"]
    G --> H["放到檔案伺服器<br/>用佈署工具安裝到現場電腦"]
```

| 步驟 | 做什麼 | 說明 |
|---|---|---|
| 1 | 開分支 | `sheico/<上游版號>-ime-fix`，起點等於上游正式版的 tag |
| 2 | 補修正 | cherry-pick 輸入法修正，把版本常數改成 `<上游版號>-sheico.N`，沒有其他改動 |
| 3 | 確認 | Release workflow 不跑單元測試，靠比對修正後的檔案與上游一致，沿用上游 CI 對 PR 333 的測試結果 |
| 4 | 建置 | 推同名 tag；1.5.0 起 workflow 要求 tag 與版本常數完全一致。本機沒有 JDK，所以一律走 CI |
| 5 | 打包與佈署 | 依公司政策拿掉部分會把文字送到外部的外掛，重新打包成 zip 放到檔案伺服器，現場用佈署工具安裝；打包腳本、佈署工具與預先設定不在這個 repo |

### 流程三：改回官方版

```mermaid
flowchart LR
    A["上游發行新版"] --> B{"該版有收錄<br/>輸入法修正？"}
    B -->|"沒有"| C["繼續用內部版"]
    B -->|"有"| D["改回官方包，fork 只留著備查"]
```

| 步驟 | 做什麼 | 說明 |
|---|---|---|
| 1 | 檢查上游新版 | 在該版 tag 的 `AdvancedTextPane.kt` 裡找 `isComposingText`，找得到就表示收錄了 PR 333 |
| 2 | 改回官方包 | 收錄之後內部包改用官方套件重新打包，不再建內部版 |

來源：`README.md`（上游的 What it does、Features）、`GLOSSARY.md`、`docs/adr/0001-sheico-internal-build-from-fork.md`、`CHANGELOG.md`、`.github/workflows/release.yml`

## 非功能需求

### 登入與權限

程式沒有登入。使用者選的翻譯服務會收到選取的文字，所以公司的內部包依政策拿掉了部分會把文字送到外部的外掛；拿掉哪幾個，這個 repo 沒有記載，待補。服務的 API 金鑰與代理伺服器的密碼存在程式的密鑰儲存區，不放在設定檔。外掛 JAR 的指紋跟上次正常結束時不同時，程式先暫停這個外掛，等使用者確認，防止外掛被悄悄換掉。

### 稽核紀錄

沒有稽核紀錄。程式在本機留翻譯歷史，內容包含原文、譯文與用了哪個服務。

### 備份

沒有備份機制。設定、外掛資料與翻譯歷史都在本機的資料目錄。

### 效能與容量

翻譯速度取決於外部服務。網路設定頁可以設定代理伺服器、逾時與重試，所有外掛共用。來源文件沒有公司內部的效能要求，待補。

### 多語系與時區

介面語言是 `languages/` 底下的 TOML 檔，上游 1.5.0 內建 18 個語系檔，包括繁體中文；沒設定時跟著作業系統。Windows 上沒有一個字型同時涵蓋中文與高棉文，編輯器的主字型與備用字型要配成互補的一對，否則譯文會變成方框。

來源：`README.md`（上游）、`GLOSSARY.md`、`CHANGELOG.md`（1.4.0、1.5.0）、`docs/adr/0001-sheico-internal-build-from-fork.md`

## 環境與部署

### 執行環境

| 項目 | 內容 |
|---|---|
| 作業系統 | 現場的 Windows 電腦 |
| 執行環境 | Windows 套件自帶精簡過的 Java 執行環境，不必另外安裝 Java |
| 語言與建置 | Kotlin、Gradle；GitHub Actions 建 Windows 套件用 Java 21，建其他版本用 Java 17 |
| 目前的內部版 | 1.5.0-sheico.1（2026-10-26） |
| 授權 | 上游 1.5.0 起程式碼改用 Mozilla Public License 2.0，先前的版本是 MIT；`develop` 上的 LICENSE 仍是 MIT |

### 怎麼部署

在 fork 推版本 tag，GitHub Actions 建出 Windows 套件並發在 fork 的 GitHub Release；IT 拿這份套件依公司政策重新打包成內部包，放到檔案伺服器，由佈署工具安裝到現場電腦。打包腳本、佈署工具與預先設定放在另外的佈署套件資料夾，不在這個 repo。

### 待補與尚未決定的事項

- 實際使用的單位與人數、當初選這套工具的理由。
- 內部包拿掉了哪些外掛、檔案伺服器上的位置。
- OP 1740：`develop` 跟上游已經分岔，它帶著 1.4.1 時的輸入法修正、又收了公司的中文文件，之後同步上游或回送修正會衝突，處理方式尚未決定。
- 上游哪一版正式收錄輸入法修正，收錄後改回官方包。

來源：`STATUS.md`、`GLOSSARY.md`、`README.md`（上游的 Installation）、`.github/workflows/release.yml`、`LICENSE`、`CHANGELOG.md`（1.5.0）、`docs/adr/0001-sheico-internal-build-from-fork.md`

---
🤖 claude-opus-5-5 · effort: xhigh · 2026-12-10

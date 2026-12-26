# tokaDisplay

畫面顯示服務：管理血條 BossBar、固定與單次訊息、側邊記分板、MOTD 輪播與廣播公告。

[English](#english)

## 主要功能

- **血條**：顯示在畫面頂部，支援八種顏色與自訂顏色別名。
- **訊息區**：血條下方的文字。第一行是基本資訊狀態列（線上人數、時間、名稱標籤），其下是固定訊息與單次訊息，多個插件的內容會依優先序疊在一起，不會互相覆蓋。
- **側邊記分板**：依版面設定組合各插件的區段；插件直接送出的記分板優先顯示，多份直接送出的內容再依優先序選取。
- **名稱標籤**：依設定組合遊戲模式顏色、稱號等片段，用於頂部、頭頂與聊天；片段由其他插件提供。
- **MOTD 與廣播**：伺服器名稱輪播與定時廣播，由管理員用指令增修，不必改檔。

畫面配置（由上到下）：

```
        [線上]12  21:30  玩家名稱     第一行：基本資訊（置中，只有擁有者能改）
  ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓     血條（顏色、填充度可變）
  = 傳送冷卻 12 秒                      固定訊息（= 開頭，直到被移除）
  - 歡迎回來                            單次訊息（- 開頭，時間到消失）
```

## 管理指令

| 指令 | 用法 | 說明 | 權限 |
| --- | --- | --- | --- |
| `/display` | `/display` | 顯示插件簡介與入口；`/display help` 查看說明 | `tokaDisplay.use` |
| `/display admin` | `/display admin` | 在遊戲內開啟公告管理視窗 | `tokaDisplay.motd.manage` 或 `tokaDisplay.broadcast.manage` |
| `/display status` | `/display status` | 查看服務狀態 | `tokaDisplay.admin` |
| `/display list` | `/display list [玩家]` | 列出固定與單次訊息，不指定玩家則列出全部 | `tokaDisplay.admin` |
| `/display reload` | `/display reload` | 重讀設定與語言 | `tokaDisplay.admin` |
| `/display resync` | `/display resync [玩家或*] [範圍]` | 重送玩家的頂部條與側邊欄；範圍是往回清除幾個舊畫面編號，通常不必填 | `tokaDisplay.admin` |
| `/display unpin` | `/display unpin <玩家或*> <訊息id或編號>` | 移除指定訊息，`*` 代表所有玩家 | `tokaDisplay.admin` |
| `/display clear` | `/display clear <玩家或*>` | 清除固定與單次訊息（基本資訊不受影響） | `tokaDisplay.admin` |
| `/display testbar` | `/display testbar [顏色] [填充度]` | 在自己的血條顯示 10 秒測試，填充度 0–100 | `tokaDisplay.admin` |
| `/display motd` | `list`、`add <文字>`、`set <ID> <文字>`、`remove <ID>` | 管理 MOTD | `tokaDisplay.motd.manage` |
| `/display broadcast` | 用法同 `motd` | 管理廣播；一則為一行，最多 100 字且 200 位元組 | `tokaDisplay.broadcast.manage` |

以上管理權限預設都是 OP。MOTD 與廣播分別檢查各自的管理權限，其他管理操作檢查 `tokaDisplay.admin`。玩家沒有需要輸入的指令。

## 設定 config.yml

變更後用 `/display reload` 套用；`storage.backend` 需重新啟動，訊息區設定對已在線上的玩家要重新進服後生效。

| key | 預設 | 說明 |
| --- | --- | --- |
| `language` | `zh-TW` | 訊息語言 |
| `update-ticks` | `5` | 畫面更新間隔 tick |
| `max-sources` | `32` | 每位玩家、每種顯示管道的來源上限 |
| `storage.backend` | `sqlite` | 公告儲存格式：`sqlite`、`json`、`yaml`；切換前需搬遷資料 |
| `announcements.enabled` | `true` | 是否發布 MOTD 與廣播 |
| `announcements.motd-seconds` | `10` | MOTD 輪播間隔（秒） |
| `announcements.broadcast-seconds` | `25` | 廣播間隔（秒） |
| `bossbar.enabled`、`sidebar.enabled` | `true` | 關閉後對應畫面不會出現 |
| `sidebar.title` | 空白標題 | 側欄標題，可用色碼 |
| `sidebar.refresh-ticks` | `20` | 組合並更新側欄的間隔 tick，內容沒變不會重送 |
| `sidebar.item-max-width` | `24` | 手持物品那行的最大寬度，超過時名稱改放下一行 |
| `sidebar.layout` | 下列版面範例 | 側欄由上而下的內容，項目是區段 id 或 `-`（空白行） |

### 側欄版面

側欄由 tokaDisplay 組合，各插件註冊一行文字作為區段。`sidebar.layout` 預設：

```yaml
sidebar:
  layout: [region, position, bearing, "-", money, coin, "-", item, "-", tps, ping, area]
```

內建區段有 座標 `position`、方位 `bearing`、手持物品 `item`、`tps`、`ping`；`region`、`money`、`coin`、`area` 由其他插件註冊。用 `+` 連接區段 id（例如 `tps+ping`）可放在同一行。沒有註冊或當下沒內容的區段會略過，連續或頭尾的空白行自動收斂，最多 15 行，超過的略過。插件用 `sidebar` 直接送出記分板時，優先於這個版面。

### 血條與訊息設定

| key | 預設 | 說明 |
| --- | --- | --- |
| `default-color` | `white` | 沒指定顏色時的血條顏色 |
| `colors` | cooldown: red、ready: green、notice: yellow | 顏色別名 |
| `messages.flash-seconds` | `15` | 單次訊息預設停留秒數 |
| `messages.max-flash-lines`、`messages.max-pinned` | `4`、`8` | 單次訊息同時行數／每人固定訊息上限 |
| `messages.pinned-max-seconds` | `0` | 固定訊息最長停留秒數，`0` 不限；需要自動清除時可設如 `21600` |
| `messages.flash-prefix`、`messages.pinned-prefix` | `§8- §r`、`§8= §r` | 單次／固定訊息的開頭，可用色碼 |
| `messages.trim-blank-lines` | `true` | 清掉空白行，血條下方不留空位 |
| `messages.bar-gap-lines` | `1` | 第一行下方有內容時，為血條預留的行數 |
| `messages.status-min-width` | `60` | 第一行置中用的最小寬度 |
| `messages.wrap-width` | `60` | 訊息超過這個寬度自動換行，`0` 不換行 |

### 基本資訊與名稱標籤

| key | 預設 | 說明 |
| --- | --- | --- |
| `baseline.enabled` | `true` | 由本插件產生第一行；關閉時由其他插件以 `baseBar` 提供 |
| `baseline.format` | 見檔案 | 可用 `${online}`、`${time}`、`${light}`、`${nametag}` |
| `baseline.time-format`、`baseline.refresh-ticks`、`baseline.fill` | `HH:mm`、`20`、`100` | 時間格式、更新間隔 tick、血條填充度 |
| `baseline.overhead` | `true` | 頭頂名牌是否與頂部相同 |
| `light.here`、`light.away` | 綠燈、紅燈 | 在線與閒置的標記 |
| `nametag.format` | 見檔案 | 可用 `${name}`、`${mode}` 與其他插件註冊的片段 `${id}` |
| `nametag.mode-colors`、`nametag.fallback-mode-color` | 見檔案 | 各遊戲模式的顏色；離線或其他模式的顏色 |

## 串接

請將 tokaDisplay 列為選用依賴 softdepend，以 `Main.ready()` 確認服務已啟用，再於主執行緒呼叫 `dev.toka.display.Main` 的靜態方法。

| 方法 | 參數 | 用途 |
| --- | --- | --- |
| `baseBar` | 玩家、文字、填充度、顏色、存活 tick | 設定第一行基本資訊；`baseline.enabled` 開啟時由本插件產生，不要呼叫 |
| `baselineActive` | 無 | 第一行是否由本插件產生 |
| `flash` | 玩家、文字、秒數、填充度、顏色 | 送出單次訊息，時間到自動消失 |
| `pin` | 玩家、id、文字、秒數、優先序、填充度、顏色 | 固定訊息；同 id 再送會更新，秒數 0 代表直到移除 |
| `unpin` | 玩家、id | 移除自己送出的固定訊息 |
| `bossBar` | 玩家、來源、文字、進度、優先序、存活 tick | 舊版血條介面，相容用 |
| `sidebar` | 玩家、來源、標題、行、分數、優先序、存活 tick | 顯示側邊記分板（最多 15 行，行文字不可重複） |
| `registerSection` | id、函式（玩家 → 一行文字，null 或空字串代表不顯示）；可在前面加 owner 名稱 | 註冊側欄區段，位置由 `sidebar.layout` 決定；函式丟例外時該區段本輪略過 |
| `unregisterSection`、`unregisterSections` | id／owner 名稱 | 移除區段；插件停用時用 owner 名稱一次移除自己註冊的區段 |
| `registerNameTagPart`、`unregisterNameTagParts` | owner、id、函式（UUID、玩家或 null → 文字）／owner | 提供名稱標籤的片段 `${id}`；插件停用時一次移除 |
| `nameTag`、`light` | UUID、名稱、玩家或 null／玩家 | 取得名稱標籤／在線或閒置標記 |
| `broadcasts` | 無 | 取得已儲存的廣播，每則一行 |
| `remove`、`removeSource` | 玩家與來源／來源 | 移除自己建立的血條訊息與記分板 |
| `listMessages`、`removeMessage`、`clearMessages` | 玩家（與 id 或編號） | 查看、移除、清除訊息（管理指令即用這些） |

顏色可填 `pink`、`blue`、`red`、`green`、`yellow`、`purple`、`white`、`rebecca_purple` 或 `colors` 別名，留空使用預設色。

## 疑難排解

- **畫面沒有血條或記分板？** 確認 `bossbar.enabled`、`sidebar.enabled` 為 `true`。
- **MOTD 與廣播沒有出現？** 確認 `announcements.enabled` 為 `true`，並用 `/display broadcast list` 確認已有內容。
- **某則固定訊息一直留著？** 用 `/display list` 找到後以 `/display unpin` 移除。

## 依賴

### 必要

| 項目 | 用途 |
| --- | --- |
| Nukkit | 伺服器核心 |

### 選用

| 項目 | 用途 |
| --- | --- |
| tokaAnchor | 判斷玩家是否閒置 |

jar 內已包含，不需另外安裝：tokaStorage（GPL-3.0）、tokaI18n（GPL-3.0）、Gson（Apache-2.0）、SnakeYAML（Apache-2.0）、SQLite JDBC（Apache-2.0）、SLF4J（MIT）。

Java 版本見 `pom.xml`。建置：`build.ps1`。

## 授權

以 [GNU General Public License v3.0](LICENSE) 授權。

Copyright © zisunny104 與貢獻者。

---

# English

Shared screen display service for Nukkit: boss bar, pinned and temporary messages, sidebar scoreboard, MOTD rotation and broadcasts. Messages from several plugins stack by priority.

Set `language: en-US` in `config.yml` for English in-game text.

| Command | Purpose | Permission |
|---|---|---|
| `/display list [player]` | List messages | `tokaDisplay.admin` |
| `/display reload`, `resync [player\|*] [range]` | Reread settings; resend boss bar and sidebar | `tokaDisplay.admin` |
| `/display unpin <player\|*> <id>`, `clear <player\|*>` | Remove messages | `tokaDisplay.admin` |
| `/display testbar [color] [fill]` | Test the boss bar | `tokaDisplay.admin` |
| `/display status`, `admin` | Service status; MOTD and broadcast window | `tokaDisplay.admin`; the manage permissions |
| `/display motd list\|add\|set\|remove` | Manage MOTD | `tokaDisplay.motd.manage` |
| `/display broadcast list\|add\|set\|remove` | Manage broadcasts | `tokaDisplay.broadcast.manage` |

Plugins call the static methods of `dev.toka.display.Main` on the main thread after `Main.ready()`: `flash`, `pin`, `unpin`, `sidebar`, `registerSection`. See the Chinese section for parameters and configuration keys.

## Dependencies

**Required**

| Item | Used for |
|---|---|
| Nukkit | Server core |

**Optional**

| Item | Used for |
|---|---|
| tokaAnchor | Idle detection |

Bundled libraries are listed in the Chinese section above. Java version: see `pom.xml`. Build: `build.ps1`.

## License

[GNU General Public License v3.0](LICENSE). Copyright © zisunny104 and contributors.

[授權沿革與致謝](ACKNOWLEDGMENTS.md)


## 指令入口

`/display` 顯示插件簡介與可用入口，`/display help` 查看完整指令說明。
`/display admin` 開啟管理視窗，需具備對應管理權限。
後台使用文字指令；視窗需在遊戲內開啟。

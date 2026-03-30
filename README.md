# AesDecrptyApplication

這是一個 **AES-GCM 解密驗證工具**，用來批次讀取資料庫中的密文欄位，解密後輸出成 Excel 報告，方便你和舊系統/人工結果做比對。

## 適合誰使用

- 剛接手此專案的新同仁
- 需要快速驗證資料庫加密欄位是否可正確解密的人
- 想用 CSV 設定就完成多資料表比對的人

## 專案在做什麼

- 從 CSV 讀取「表名、加密欄位、主鍵欄位」
- 連線 PostgreSQL 查詢資料
- 使用 AES/GCM/NoPadding 解密密文
- 產出 Excel (`report/`) 與執行 Log (`logs/`)

## 專案結構

```text
AesDecrptyApplicationdemo/
├─ csv/                      # 資料表與欄位定義
├─ src/main/java/            # 主程式與解密邏輯
├─ src/main/resources/       # Spring profile 與加密設定
├─ run_verify.sh             # Linux 一鍵執行腳本
├─ EXECUTION_GUIDE.md        # 詳細執行指南
├─ logs/                     # 執行後產生（已忽略）
└─ report/                   # 執行後產生（已忽略）
```

## 先備需求

- JDK 8
- Maven 3.6+
- PostgreSQL 可連線權限

## 第一次上手（5 分鐘）

1. 複製範本設定檔（請填入自己的 DB 與金鑰）

```powershell
Copy-Item src/main/resources/crypto.properties.example src/main/resources/crypto.properties
Copy-Item src/main/resources/application-dev.properties.example src/main/resources/application-dev.properties
```

2. 編輯 `src/main/resources/crypto.properties`，設定 `crypto.aes.key`（Base64、16 bytes）
3. 編輯 `src/main/resources/application-dev.properties`，填入 DB 連線資訊
4. 以 Maven 執行

```powershell
.\mvnw.cmd spring-boot:run -Dspring-boot.run.arguments="--csv csv/fm_table.csv" -Dspring-boot.run.profiles=dev
```

5. 完成後查看：
   - `report/verify_<table>_<timestamp>.xlsx`
   - `logs/verify_<table>_<timestamp>.log`

## CSV 格式

每個 CSV 一張表，格式如下：

```csv
table,column,key1,key2
fm_if,ofc_tel,fm_no,eff_date_from
fm_if,mobile_no,fm_no,eff_date_from
```

- `table`: 資料表名稱
- `column`: 要解密欄位
- `key1/key2...`: 排序與識別用 key 欄位（可多個）

## 切換環境

可使用 Spring profile：`dev`、`uat`、`uat2`、`prod`、`dr`。

```powershell
.\mvnw.cmd spring-boot:run -Dspring-boot.run.arguments="--csv csv/user_table.csv" -Dspring-boot.run.profiles=uat
```

## 安全提醒（重要）

- `crypto.properties` 與 `application-*.properties` 可能含有密鑰/密碼，**不要上傳**。
- 專案已提供 `*.properties.example` 作為範本，可安全提交。
- `logs/`、`report/`、`target/` 已在 `.gitignore` 排除。

## 常見問題

- 問：為什麼啟動時顯示 `crypto.aes.key 不可為空`？
  - 答：尚未建立或填寫 `src/main/resources/crypto.properties`。
- 問：執行時找不到 CSV？
  - 答：請確認檔案在 `csv/`，並用 `--csv csv/<檔名>.csv` 傳入。
- 問：解密有 ERROR？
  - 答：先檢查金鑰、AES 參數與資料來源密文格式是否一致。

---

如需完整示範與各資料表範例，請看 `EXECUTION_GUIDE.md`。


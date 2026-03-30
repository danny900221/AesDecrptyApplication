# AES 解密驗證程式 - 執行指南與模擬紀錄

## 一、檔案結構（部署到 Linux）

```
/edb/report/Decrypt/
├── run_verify.sh                                  ← Shell 腳本
├── AesDecrptyApplicationdemo-0.0.1-SNAPSHOT.jar   ← JAR 執行檔
├── csv/                                           ← CSV 定義檔目錄
│   ├── fm_table.csv
│   ├── user_table.csv
│   ├── vendor_detail_table.csv
│   ├── vendor_contact_table.csv
│   ├── vendor_m_table.csv
│   └── pfs_vendor_table.csv
├── report/                                        ← Excel 報告產出目錄（自動建立）
└── logs/                                          ← Log 產出目錄（自動建立）
```

---

## 二、CSV 格式說明

每個 CSV 代表一張表，格式固定為：

```
table,column,key1,key2
表名,加密欄位名,PK欄位,eff_date欄位
```

同一表多個加密欄位，寫多列即可，程式自動合併。

---

## 三、各表 CSV 內容與對應指令

### 1. fm_table.csv（fm_if 表 - 2 個加密欄位）

**CSV 內容：**
```csv
table,column,key1,key2
fm_if,ofc_tel,fm_no,eff_date_from
fm_if,mobile_no,fm_no,eff_date_from
```

**執行指令（dev 環境）：**
```bash
./run_verify.sh fm_table.csv
```

**程式讀取後合併為：**
- 表名：`fm_if`
- PK：`fm_no`
- EFF_DATE：`eff_date_from`
- 加密欄位：`[ofc_tel, mobile_no]`

**產生 SQL：**
```sql
SELECT "fm_no", "eff_date_from", "ofc_tel", "mobile_no" FROM "fm_if" ORDER BY "fm_no", "eff_date_from"
```

**產出檔案：**
- `report/verify_fm_if_20260312_xxxxxx.xlsx`
- `logs/verify_fm_if_20260312_xxxxxx.log`

---

### 2. user_table.csv（user_if 表 - 1 個加密欄位）

**CSV 內容：**
```csv
table,column,Key1,Key2
user_if,email,emp_no,eff_date_from
```

**執行指令：**
```bash
./run_verify.sh user_table.csv
```

**程式讀取後：**
- 表名：`user_if`
- PK：`emp_no`
- EFF_DATE：`eff_date_from`
- 加密欄位：`[email]`

**產生 SQL：**
```sql
SELECT "emp_no", "eff_date_from", "email" FROM "user_if" ORDER BY "emp_no", "eff_date_from"
```

**產出檔案：**
- `report/verify_user_if_20260312_xxxxxx.xlsx`
- `logs/verify_user_if_20260312_xxxxxx.log`

---

### 3. vendor_detail_table.csv（vendor_detail_if 表 - 1 個加密欄位）

**CSV 內容：**
```csv
table,column,Key1,Key2
vendor_detail_if,contact_phone_number,vendor_detail_no,eff_date_from
```

**執行指令：**
```bash
./run_verify.sh vendor_detail_table.csv
```

**程式讀取後：**
- 表名：`vendor_detail_if`
- PK：`vendor_detail_no`
- EFF_DATE：`eff_date_from`
- 加密欄位：`[contact_phone_number]`

**產生 SQL：**
```sql
SELECT "vendor_detail_no", "eff_date_from", "contact_phone_number" FROM "vendor_detail_if" ORDER BY "vendor_detail_no", "eff_date_from"
```

**產出檔案：**
- `report/verify_vendor_detail_if_20260312_xxxxxx.xlsx`
- `logs/verify_vendor_detail_if_20260312_xxxxxx.log`

---

### 4. vendor_contact_table.csv（vendor_contact_if 表 - 2 個加密欄位）

**CSV 內容：**
```csv
table,column,Key1,Key2
vendor_contact_if,phone_number,vendor_no,eff_date_from
vendor_contact_if,email,vendor_no,eff_date_from
```

**執行指令：**
```bash
./run_verify.sh vendor_contact_table.csv
```

**程式讀取後合併為：**
- 表名：`vendor_contact_if`
- PK：`vendor_no`
- EFF_DATE：`eff_date_from`
- 加密欄位：`[phone_number, email]`

**產生 SQL：**
```sql
SELECT "vendor_no", "eff_date_from", "phone_number", "email" FROM "vendor_contact_if" ORDER BY "vendor_no", "eff_date_from"
```

**產出檔案：**
- `report/verify_vendor_contact_if_20260312_xxxxxx.xlsx`
- `logs/verify_vendor_contact_if_20260312_xxxxxx.log`

---

### 5. vendor_m_table.csv（vendor_m_if 表 - 1 個加密欄位）

**CSV 內容：**
```csv
table,column,Key1,Key2
vendor_m_if,contact_phone_number,vendor_no,eff_date_from
```

**執行指令：**
```bash
./run_verify.sh vendor_m_table.csv
```

**程式讀取後：**
- 表名：`vendor_m_if`
- PK：`vendor_no`
- EFF_DATE：`eff_date_from`
- 加密欄位：`[contact_phone_number]`

**產生 SQL：**
```sql
SELECT "vendor_no", "eff_date_from", "contact_phone_number" FROM "vendor_m_if" ORDER BY "vendor_no", "eff_date_from"
```

**產出檔案：**
- `report/verify_vendor_m_if_20260312_xxxxxx.xlsx`
- `logs/verify_vendor_m_if_20260312_xxxxxx.log`

---

### 6. pfs_vendor_table.csv（pfs_vendor_if 表 - 4 個加密欄位）

**CSV 內容：**
```csv
table,column,Key1,Key2
pfs_vendor_if,liaisons_tel,vendor_no,eff_date_from
pfs_vendor_if,liaisons_email,vendor_no,eff_date_from
pfs_vendor_if,accountant_tel,vendor_no,eff_date_from
pfs_vendor_if,accountant_email,vendor_no,eff_date_from
```

**執行指令：**
```bash
./run_verify.sh pfs_vendor_table.csv
```

**程式讀取後合併為：**
- 表名：`pfs_vendor_if`
- PK：`vendor_no`
- EFF_DATE：`eff_date_from`
- 加密欄位：`[liaisons_tel, liaisons_email, accountant_tel, accountant_email]`

**產生 SQL：**
```sql
SELECT "vendor_no", "eff_date_from", "liaisons_tel", "liaisons_email", "accountant_tel", "accountant_email" FROM "pfs_vendor_if" ORDER BY "vendor_no", "eff_date_from"
```

**產出檔案：**
- `report/verify_pfs_vendor_if_20260312_xxxxxx.xlsx`
- `logs/verify_pfs_vendor_if_20260312_xxxxxx.log`

---

## 四、模擬執行流程（以 fm_table.csv 為例）

### Step 1：執行指令
```bash
cd /edb/report/Decrypt
./run_verify.sh fm_table.csv
```

### Step 2：Shell 腳本輸出
```
START - AES 解密驗證程式
============================================
開始執行 AES 解密驗證...
時間: 2026-03-12 14:30:00
JAR:  AesDecrptyApplicationdemo-0.0.1-SNAPSHOT.jar
CSV:  /edb/report/Decrypt/csv/fm_table.csv
環境: dev
============================================
```

### Step 3：JAR 程式執行
```
============================================
  AES 解密驗證程式啟動
  時間: 2026-03-12 14:30:01.123
  CSV: /edb/report/Decrypt/csv/fm_table.csv
  表: fm_if
============================================
  欄位: [ofc_tel, mobile_no]  PK: fm_no  EFF_DATE: eff_date_from

▶ 處理表: fm_if
  查詢到 1500 筆 DB 資料
  ✅ 完成: DB 1500 筆, 寫入 OK=2100, ERROR=0, 跳過 NULL=900

============================================
  驗證完成！
  報告檔案: report/verify_fm_if_20260312_143001.xlsx
  Log 檔案: logs/verify_fm_if_20260312_143001.log
============================================
📊 報告已儲存: report/verify_fm_if_20260312_143001.xlsx
```

### Step 4：Shell 腳本結束
```
============================================
驗證完成 - 2026-03-12 14:30:05
============================================
```

### Step 5：產出 Excel 內容（verify_fm_if_20260312_143001.xlsx）

**Sheet 1: fm_if**

| # | fm_no | eff_date_from | 欄位名 | 密文 | 明文 | 狀態 | 備註 |
|---|-------|---------------|--------|------|------|------|------|
| 1 | FM001 | 2026-01-01 | ofc_tel | AeS3x...密文... | 02-12345678 | OK | |
| 2 | FM001 | 2026-01-01 | mobile_no | BkT7y...密文... | 0912345678 | OK | |
| 3 | FM002 | 2026-01-01 | ofc_tel | | | SKIP | 欄位為NULL或空值 |
| 4 | FM002 | 2026-01-01 | mobile_no | CdR9z...密文... | 0923456789 | OK | |

**Sheet 2: Summary**

| 項目 | 筆數 |
|------|------|
| 解密欄位總筆數 | 3000 |
| 解密成功 (OK) | 2100 |
| 解密錯誤 (ERROR) | 0 |
| 空值跳過 (SKIP) | 900 |

| 表名 | 寫入筆數 | 加密欄位 |
|------|---------|---------|
| fm_if | 3000 | ofc_tel, mobile_no |

---

## 五、各環境執行指令總整理

### DEV 環境（預設，不需指定環境）

```bash
./run_verify.sh fm_table.csv
./run_verify.sh user_table.csv
./run_verify.sh vendor_detail_table.csv
./run_verify.sh vendor_contact_table.csv
./run_verify.sh vendor_m_table.csv
./run_verify.sh pfs_vendor_table.csv
```

### UAT 環境

```bash
./run_verify.sh fm_table.csv uat
./run_verify.sh user_table.csv uat
./run_verify.sh vendor_detail_table.csv uat
./run_verify.sh vendor_contact_table.csv uat
./run_verify.sh vendor_m_table.csv uat
./run_verify.sh pfs_vendor_table.csv uat
```

### UAT2 環境

```bash
./run_verify.sh fm_table.csv uat2
./run_verify.sh user_table.csv uat2
./run_verify.sh vendor_detail_table.csv uat2
./run_verify.sh vendor_contact_table.csv uat2
./run_verify.sh vendor_m_table.csv uat2
./run_verify.sh pfs_vendor_table.csv uat2
```

### PROD 環境

```bash
./run_verify.sh fm_table.csv prod
./run_verify.sh user_table.csv prod
./run_verify.sh vendor_detail_table.csv prod
./run_verify.sh vendor_contact_table.csv prod
./run_verify.sh vendor_m_table.csv prod
./run_verify.sh pfs_vendor_table.csv prod
```

---

## 六、注意事項

1. **SQL 保留字**：表名/欄位名統一加雙引號，避免 `user`、`order` 等保留字衝突
2. **大小寫**：CSV 中欄位名須與 DB 實際欄位名大小寫一致（PostgreSQL 雙引號會區分大小寫）
3. **空值處理**：加密欄位為 NULL 或空值時，不解密但仍寫入 Excel（狀態為 SKIP），確保筆數與 DB 一致
4. **資源消耗**：每次只處理一表，減少 DB 與 JVM 記憶體壓力
5. **重複執行**：同一表重複執行會產出新的報告檔（時間戳記不同），不會覆蓋舊檔


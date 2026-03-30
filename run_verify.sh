#!/bin/bash
# ============================================
# AES 解密驗證程式 - Shell 腳本
# 用途：撈出 DB 加密欄位解密成明文，產出 Excel 報告
#
# 使用方式:
#   ./run_verify.sh <CSV檔名>              # 預設 dev 環境
#   ./run_verify.sh <CSV檔名> <環境>        # 指定環境
#
# 範例:
#   ./run_verify.sh fm_table.csv
#   ./run_verify.sh fm_table.csv uat
#   ./run_verify.sh user_table.csv prod
#
# CSV 放在 csv/ 目錄下，格式:
#   table,column,key1,key2
#   fm_if,ofc_tel,fm_no,eff_date_from
#   fm_if,mobile_no,fm_no,eff_date_from
# ============================================
echo "START - AES 解密驗證程式"

# ====== 基本配置 ======
export java=/usr/local/lib/zulu8.20.0.5-jdk8.0.121-linux_x64/bin/java
WORK_DIR=/edb/report/Decrypt
JAR_FILE=AesDecrptyApplicationdemo-0.0.1-SNAPSHOT.jar

# ====== 參數解析 ======
if [ -z "$1" ] || [ "$1" == "-h" ] || [ "$1" == "--help" ]; then
    echo "============================================"
    echo "AES 解密驗證程式"
    echo "============================================"
    echo ""
    echo "使用方式:"
    echo "  ./run_verify.sh <CSV檔名>              # 預設 dev 環境"
    echo "  ./run_verify.sh <CSV檔名> <環境>        # 指定環境"
    echo ""
    echo "範例:"
    echo "  ./run_verify.sh fm_table.csv"
    echo "  ./run_verify.sh fm_table.csv uat"
    echo "  ./run_verify.sh user_table.csv prod"
    echo ""
    echo "CSV 放在 csv/ 目錄下，格式:"
    echo "  table,column,key1,key2"
    echo "  fm_if,ofc_tel,fm_no,eff_date_from"
    echo "  fm_if,mobile_no,fm_no,eff_date_from"
    echo ""
    echo "輸出:"
    echo "  report/verify_表名_YYYYMMDD_HHmmss.xlsx"
    echo "  logs/verify_表名_YYYYMMDD_HHmmss.log"
    echo ""
    echo "環境: dev, uat, uat2, prod, dr"
    echo ""
    echo "可用 CSV 檔案:"
    ls -1 ${WORK_DIR}/csv/*.csv 2>/dev/null || echo "  (csv/ 目錄下無 CSV 檔案)"
    exit 0
fi

CSV_NAME="$1"
ENV="dev"
if [ -n "$2" ] && [[ "$2" =~ ^(dev|uat|uat2|prod|dr)$ ]]; then
    ENV="$2"
fi

cd ${WORK_DIR} || exit 1

CSV_PATH="${WORK_DIR}/csv/${CSV_NAME}"

# ====== 檢查檔案 ======
if [ ! -f "$JAR_FILE" ]; then
    echo "❌ 找不到 JAR: ${WORK_DIR}/${JAR_FILE}"
    exit 1
fi

if [ ! -f "$CSV_PATH" ]; then
    echo "❌ 找不到 CSV: ${CSV_PATH}"
    echo ""
    echo "可用 CSV 檔案:"
    ls -1 ${WORK_DIR}/csv/*.csv 2>/dev/null || echo "  (csv/ 目錄下無 CSV 檔案)"
    exit 1
fi

mkdir -p logs
mkdir -p report

echo "============================================"
echo "開始執行 AES 解密驗證..."
echo "時間: $(date '+%Y-%m-%d %H:%M:%S')"
echo "JAR:  ${JAR_FILE}"
echo "CSV:  ${CSV_PATH}"
echo "環境: ${ENV}"
echo "============================================"

$java -Dspring.profiles.active=${ENV} -jar ${JAR_FILE} --csv "${CSV_PATH}"

if [ $? -ne 0 ]; then
    echo "ERROR: 程式執行失敗"
    exit 1
fi

echo ""
echo "============================================"
echo "驗證完成 - $(date '+%Y-%m-%d %H:%M:%S')"
echo "============================================"

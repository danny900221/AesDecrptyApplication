package com.pic.aesdecrptyapplicationdemo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 一張表的解密定義（同一張表的多個加密欄位合併在一起）
 *
 * Excel 中可能有多列指向同一張表，例如：
 *   | fm | ofc_tel     | fm_no | eff_date_from |
 *   | fm | mobile      | fm_no | eff_date_from |
 *
 * 會被合併成一個 TableColumnDef:
 *   table=fm, columns=[ofc_tel, mobile], keys=[fm_no, eff_date_from]
 */
public class TableColumnDef {

    private final String tableName;              // 表名
    private final List<String> encryptedColumns; // 加密欄位清單（同一表可能有多個）
    private final List<String> keyColumns;       // key 欄位清單（key1..keyN）

    public TableColumnDef(String tableName, List<String> keyColumns) {
        this.tableName = tableName;
        this.keyColumns = new ArrayList<>(keyColumns != null ? keyColumns : Collections.emptyList());
        this.encryptedColumns = new ArrayList<>();
    }

    // 保留舊建構子，讓舊程式（key1,key2）仍可直接使用
    public TableColumnDef(String tableName, String primaryKey, String effDateFrom) {
        this(tableName, buildLegacyKeys(primaryKey, effDateFrom));
    }

    public void addColumn(String columnName) {
        if (!encryptedColumns.contains(columnName)) {
            encryptedColumns.add(columnName);
        }
    }

    public String getTableName() {
        return tableName;
    }

    public List<String> getEncryptedColumns() {
        return encryptedColumns;
    }

    public List<String> getKeyColumns() {
        return keyColumns;
    }

    public boolean hasKeys() {
        return !keyColumns.isEmpty();
    }

    public String getPrimaryKey() {
        return keyColumns.size() > 0 ? keyColumns.get(0) : "";
    }

    public String getEffDateFrom() {
        return keyColumns.size() > 1 ? keyColumns.get(1) : "";
    }

    public boolean hasEffDateFrom() {
        return keyColumns.size() > 1 && keyColumns.get(1) != null && !keyColumns.get(1).trim().isEmpty();
    }

    public boolean hasPrimaryKey() {
        return keyColumns.size() > 0 && keyColumns.get(0) != null && !keyColumns.get(0).trim().isEmpty();
    }

    /**
     * 用於合併判斷：同一張表 + 同一組 key 欄位
     */
    public String groupKey() {
        return tableName + "|" + String.join("|", keyColumns);
    }

    @Override
    public String toString() {
        return String.format("TableColumnDef{table='%s', columns=%s, keys=%s}",
                tableName, encryptedColumns, keyColumns);
    }

    private static List<String> buildLegacyKeys(String primaryKey, String effDateFrom) {
        List<String> keys = new ArrayList<>();
        if (primaryKey != null && !primaryKey.trim().isEmpty()) {
            keys.add(primaryKey);
        }
        if (effDateFrom != null && !effDateFrom.trim().isEmpty()) {
            keys.add(effDateFrom);
        }
        return keys;
    }
}


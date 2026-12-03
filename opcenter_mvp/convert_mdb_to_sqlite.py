"""
Convert InSiteSemi_latest.mdb (Microsoft Access) to SQLite.
Uses pyodbc to read MDB, then creates equivalent SQLite database.
"""
import os
import sys
import sqlite3
import pyodbc

MDB_PATH = r"C:\Users\a1274603\Downloads\opcenter_mcp-master@5842954a585\data\database\InSiteSemi_latest.mdb"
SQLITE_PATH = r"C:\Users\a1274603\Downloads\opcenter_mcp-master@5842954a585\data\database\InSiteSemi_latest.sqlite"

# MDB connection string (Access driver)
MDB_CONN_STR = (
    r"DRIVER={Microsoft Access Driver (*.mdb, *.accdb)};"
    f"DBQ={MDB_PATH};"
    "PWD=;"
)

def main():
    print(f"Opening MDB: {MDB_PATH}")
    try:
        mdb_conn = pyodbc.connect(MDB_CONN_STR)
    except Exception as e:
        print(f"Failed to open MDB: {e}")
        print("\nTips:")
        print("  - Ensure Microsoft Access Database Engine is installed")
        print("  - Try 32-bit Python if 64-bit driver is missing")
        return

    mdb_cursor = mdb_conn.cursor()

    # Get all table names
    print("Fetching table list...")
    tables = []
    for row in mdb_cursor.tables(tableType='TABLE'):
        table_name = row.table_name
        if not table_name.startswith('MSys') and not table_name.startswith('~'):
            tables.append(table_name)

    print(f"Found {len(tables)} tables")

    # Remove existing SQLite
    if os.path.exists(SQLITE_PATH):
        os.remove(SQLITE_PATH)
        print(f"Removed existing {SQLITE_PATH}")

    sqlite_conn = sqlite3.connect(SQLITE_PATH)
    sqlite_cursor = sqlite_conn.cursor()

    total_rows = 0
    for i, table_name in enumerate(tables):
        print(f"[{i+1}/{len(tables)}] Converting: {table_name}")

        # Get column info
        mdb_cursor.execute(f"SELECT * FROM [{table_name}] WHERE 1=0")
        columns = [desc[0] for desc in mdb_cursor.description]

        # Create table in SQLite (all TEXT for simplicity, can refine later)
        col_defs = ", ".join([f'"{col}" TEXT' for col in columns])
        sqlite_cursor.execute(f'CREATE TABLE IF NOT EXISTS "{table_name}" ({col_defs})')

        # Copy data
        mdb_cursor.execute(f"SELECT * FROM [{table_name}]")
        rows = mdb_cursor.fetchall()
        if rows:
            placeholders = ", ".join(["?" for _ in columns])
            sqlite_cursor.executemany(
                f'INSERT INTO "{table_name}" VALUES ({placeholders})',
                rows
            )
            total_rows += len(rows)
            print(f"  {len(rows):,} rows")

    sqlite_conn.commit()
    sqlite_conn.close()
    mdb_conn.close()

    print(f"\n✓ Conversion complete!")
    print(f"  SQLite: {SQLITE_PATH}")
    print(f"  Tables: {len(tables)}")
    print(f"  Total rows: {total_rows:,}")
    print(f"  Size: {os.path.getsize(SQLITE_PATH):,} bytes")

if __name__ == "__main__":
    main()
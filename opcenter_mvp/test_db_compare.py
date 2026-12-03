import os
import sqlite3
import json

db_dir = r"C:\Users\a1274603\Downloads\opcenter_mcp-master@5842954a585\data\database"

# List all files with sizes
print("=== Database Files ===")
for f in os.listdir(db_dir):
    fpath = os.path.join(db_dir, f)
    size = os.path.getsize(fpath)
    print(f"  {f}: {size:,} bytes ({size / 1024 / 1024:.2f} MB)")

# Check SQLite database
sqlite_path = os.path.join(db_dir, "InSiteSemi_new.sqlite")
print(f"\n=== SQLite Schema: {sqlite_path} ===")
conn = sqlite3.connect(sqlite_path)
cursor = conn.cursor()
cursor.execute("SELECT name FROM sqlite_master WHERE type='table' ORDER BY name")
tables = cursor.fetchall()
print(f"Tables: {len(tables)}")
for t in tables[:20]:
    print(f"  - {t[0]}")
if len(tables) > 20:
    print(f"  ... and {len(tables) - 20} more")

# Get row counts for key tables
for t in tables[:10]:
    tname = t[0]
    try:
        cursor.execute(f"SELECT COUNT(*) FROM {tname}")
        count = cursor.fetchone()[0]
        print(f"    {tname}: {count:,} rows")
    except:
        pass

conn.close()

# Check if MDB file exists
mdb_path = os.path.join(db_dir, "InSiteSemi_latest.mdb")
print(f"\n=== MDB File ===")
print(f"  Path: {mdb_path}")
print(f"  Exists: {os.path.exists(mdb_path)}")
if os.path.exists(mdb_path):
    print(f"  Size: {os.path.getsize(mdb_path):,} bytes")
    print("  Note: .mdb is Microsoft Access format, not directly readable by SQLite")

# Check current settings.json
settings_path = r"C:\Users\a1274603\Downloads\opcenter_mcp-master@5842954a585\config\settings.json"
print(f"\n=== Current Settings ===")
with open(settings_path) as f:
    settings = json.load(f)
print(json.dumps(settings.get("database", {}), indent=2))
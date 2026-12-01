import pyodbc
import os

mdb_path = os.path.abspath('InSiteSemi_2024Feb20-0700.mdb')
print(f"MDB path: {mdb_path}")
print(f"Exists: {os.path.exists(mdb_path)}")

conn_str = f'DRIVER={{Microsoft Access Driver (*.mdb, *.accdb)}};DBQ={mdb_path};'
print(f"Connection string: {conn_str}")

try:
    conn = pyodbc.connect(conn_str)
    cursor = conn.cursor()
    tables = [t.table_name for t in cursor.tables(tableType='TABLE') if not t.table_name.startswith('MSys')]
    print(f'Tables found: {len(tables)}')
    if tables:
        print('Sample tables:', tables[:10])
    conn.close()
    print("SUCCESS: MDB connection works!")
except Exception as e:
    print(f"ERROR: {e}")
import sys
sys.path.insert(0, 'src')

from opcenter_mcp.core.db import Database

db = Database.get_instance('data/database/InSiteSemi.sqlite')
print('DB connected')

cursor = db.execute('SELECT COUNT(*) FROM CDODefinition')
print('CDOs:', cursor.fetchone()[0])

cursor = db.execute('SELECT COUNT(*) FROM CLFDefinition')
print('CLFs:', cursor.fetchone()[0])

cursor = db.execute('SELECT COUNT(*) FROM FunctionDefinition')
print('Functions:', cursor.fetchone()[0])

cursor = db.execute('SELECT COUNT(*) FROM CDOFields')
print('Fields:', cursor.fetchone()[0])

cursor = db.execute('SELECT COUNT(*) FROM QueryDefinition')
print('Queries:', cursor.fetchone()[0])

cursor = db.execute('SELECT name FROM sqlite_master WHERE type="table"')
tables = cursor.fetchall()
print(f'Total tables: {len(tables)}')
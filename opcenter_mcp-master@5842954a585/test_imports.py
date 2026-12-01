import sys
sys.path.insert(0, 'src')

print("1. Python OK")
from opcenter_mcp.config import settings
print("2. Settings OK:", settings.sqlite_path)
print("   MDB path:", settings.mdb_path)
print("   Watcher enabled:", settings.enable_watcher)

from opcenter_mcp.core.db import Database
db = Database.get_instance(settings.sqlite_path, allow_missing=True)
print("3. DB OK (allow_missing=True)")

# Test watcher
if settings.enable_watcher and settings.mdb_path:
    import os
    if os.path.exists(settings.mdb_path):
        print("4. MDB file exists:", settings.mdb_path)
        from opcenter_mcp.db_sync import MdbWatcherService
        watcher = MdbWatcherService.get_instance(settings.mdb_path, settings.sqlite_path)
        print("5. Watcher created")
    else:
        print("4. MDB file NOT found:", settings.mdb_path)

print("All imports successful!")
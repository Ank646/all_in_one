# Configuration Guide

Copy `settings.template.json` to `settings.json` and configure for your environment.

---

## Quick Start

1. Copy template: `cp settings.template.json settings.json`
2. Set your `database.mdb_path` to point to your Designer's InSiteSemi.mdb
3. Run the MDB extract script to generate the SQLite database
4. Enable tool groups as needed (`designer`, `api`)

---

## Settings Reference

### tool_groups

Controls which tool categories are available to Claude.

| Setting | Type | Description |
|---------|------|-------------|
| `designer` | bool | **Designer Import Tools** - Create/modify CDOs, fields, methods, CLFs in Opcenter Designer. Enable when you need to generate metadata. |
| `api` | bool | **API Execution Tools** - Call Opcenter service transactions directly. Enable when testing or executing live API calls. |

**When to enable:**
- `designer: true` - You're creating new CDOs, fields, or CLFs and want to import them
- `api: true` - You want to test transactions against a running Opcenter server

---

### database

Configuration for the metadata source.

| Setting | Type | Description |
|---------|------|-------------|
| `sqlite_path` | string | Path to SQLite database (relative to project root). This is the read-only source for all metadata queries. |
| `mdb_path` | string | **Absolute path** to Designer's InSiteSemi.mdb file. |
| `enable_watcher` | bool | Auto-regenerate SQLite when MDB changes. |

**Notes:**
- The SQLite file is generated from the MDB using the extract script
- Set `enable_watcher: false` if MDB is on a network drive or causes performance issues
- `mdb_path` must be an absolute Windows path (e.g., `C:\\Users\\...`)

---

### output

| Setting | Type | Description |
|---------|------|-------------|
| `path` | string | Directory for generated files (XML exports, reports). Relative to project root. |

---

### jobs

| Setting | Type | Description |
|---------|------|-------------|
| `path` | string | Storage file for async job tracking (CLF generation, etc.). |

---

### designer

Required when `tool_groups.designer` is `true`.

| Setting | Type | Description |
|---------|------|-------------|
| `import_metadata_exe` | string | Full path to `ImportMetaData.exe` from Opcenter Designer installation. |
| `username` | string | Designer username with import privileges (e.g., `CamstarAdmin`). |
| `password` | string | Password for the Designer user. |
| `backup_mdb` | string | Path to MDB file where imports will be written. Usually same as `database.mdb_path`. |
| `site_info_mdb` | string | Path to `SiteInfo.mdb` containing site configuration. |

**Typical paths:**
```
import_metadata_exe: C:\Program Files (x86)\Camstar\InSite Administration\Designer\ImportMetaData.exe
site_info_mdb: C:\ProgramData\Camstar\InSite\SiteInfo.mdb
```

---

### api

Required when `tool_groups.api` is `true`.

| Setting | Type | Description |
|---------|------|-------------|
| `servers` | object | Named server configurations (see below). |
| `default_server` | string | Which server key to use by default. |
| `token` | string | Base64-encoded credentials for authentication. |
| `timeout_seconds` | int | Request timeout. Increase for slow transactions. |
| `verify_ssl` | bool | SSL certificate verification. Set `false` for self-signed certs. |
| `save_successful_calls` | bool | Save successful API calls to `learned_calls.json` for reference. |
| `log_requests` | bool | Log detailed request/response for debugging. |
| `min_match_score` | int | Fuzzy matching threshold (0-100) for API name matching. |

#### servers

Define multiple environments:

```json
"servers": {
  "dev": {
    "base_url": "http://localhost/Shopfloor",
    "description": "Development server"
  },
  "test": {
    "base_url": "https://test-server/Shopfloor",
    "description": "Test environment"
  },
  "prod": {
    "base_url": "https://prod-server/Shopfloor",
    "description": "Production (read-only)"
  }
}
```

#### Generating the token

The token is Base64-encoded `username:password`:

**PowerShell:**
```powershell
[Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes("username:password"))
```

**Bash:**
```bash
echo -n 'username:password' | base64
```

---

## Example Configurations

### Read-Only Research (Default)

```json
{
  "tool_groups": {
    "designer": false,
    "api": false
  },
  "database": {
    "sqlite_path": "data/database/InSiteSemi.sqlite",
    "mdb_path": "C:\\Designer\\InSiteSemi.mdb",
    "enable_watcher": true
  }
}
```

### Development with Designer Import

```json
{
  "tool_groups": {
    "designer": true,
    "api": false
  },
  "database": {
    "sqlite_path": "data/database/InSiteSemi.sqlite",
    "mdb_path": "C:\\Designer\\InSiteSemi.mdb",
    "enable_watcher": true
  },
  "designer": {
    "import_metadata_exe": "C:\\Program Files (x86)\\Camstar\\InSite Administration\\Designer\\ImportMetaData.exe",
    "username": "CamstarAdmin",
    "password": "YourPassword",
    "backup_mdb": "C:\\Designer\\InSiteSemi.mdb",
    "site_info_mdb": "C:\\ProgramData\\Camstar\\InSite\\SiteInfo.mdb"
  }
}
```

### Full Development with API Testing

```json
{
  "tool_groups": {
    "designer": true,
    "api": true
  },
  "database": {
    "sqlite_path": "data/database/InSiteSemi.sqlite",
    "mdb_path": "C:\\Designer\\InSiteSemi.mdb",
    "enable_watcher": true
  },
  "designer": {
    "import_metadata_exe": "C:\\Program Files (x86)\\Camstar\\InSite Administration\\Designer\\ImportMetaData.exe",
    "username": "CamstarAdmin",
    "password": "YourPassword",
    "backup_mdb": "C:\\Designer\\InSiteSemi.mdb",
    "site_info_mdb": "C:\\ProgramData\\Camstar\\InSite\\SiteInfo.mdb"
  },
  "api": {
    "servers": {
      "dev": {
        "base_url": "http://localhost/Shopfloor",
        "description": "Local development"
      }
    },
    "default_server": "dev",
    "token": "Q2Ftc3RhckFkbWluOlBhc3N3b3Jk",
    "timeout_seconds": 30,
    "verify_ssl": false,
    "save_successful_calls": true,
    "log_requests": true,
    "min_match_score": 70
  }
}
```

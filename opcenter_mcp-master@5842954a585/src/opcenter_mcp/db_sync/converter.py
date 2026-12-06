"""
MDB to SQLite Converter

Converts Microsoft Access MDB files to SQLite for cross-platform compatibility.
Supports both Windows (pyodbc) and Unix (mdb-tools) environments.
"""

import sqlite3
import os
import platform
import subprocess
import csv
import io
import re
import logging

logger = logging.getLogger(__name__)


class MdbToSqliteConverter:
    """
    Converts Microsoft Access MDB database to SQLite.

    Supports:
    - Windows: Uses pyodbc with Microsoft Access ODBC driver
    - Unix/Mac: Uses mdb-tools command line utilities
    """

    def __init__(self, mdb_file: str, sqlite_file: str):
        """
        Initialize the converter.

        Args:
            mdb_file: Path to the source MDB file
            sqlite_file: Path to the destination SQLite file
        """
        # Convert to absolute paths for pyodbc
        self.mdb_file = os.path.abspath(mdb_file)
        self.sqlite_file = os.path.abspath(sqlite_file)
        self.is_windows = platform.system().lower() == 'windows'

        if self.is_windows:
            self._check_windows_dependencies()
        else:
            self._check_unix_dependencies()

    def _check_windows_dependencies(self):
        """Check if required Windows dependencies are available."""
        try:
            import pyodbc
            self.pyodbc = pyodbc
        except ImportError:
            raise ImportError(
                "pyodbc is required for MDB file processing on Windows. "
                "Install it using: pip install pyodbc"
            )

    def _check_unix_dependencies(self):
        """Check if required Unix dependencies are available."""
        try:
            subprocess.run(['mdb-tables', '--help'],
                         stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=True)
        except (subprocess.CalledProcessError, FileNotFoundError):
            raise RuntimeError(
                "mdb-tools is required for MDB file processing on Unix/Linux/Mac. "
                "Install it using:\n"
                "- Ubuntu/Debian: sudo apt-get install mdb-tools\n"
                "- macOS: brew install mdb-tools\n"
                "- CentOS/RHEL: sudo yum install mdb-tools"
            )

    def _get_access_connection_string(self):
        """Get the appropriate connection string for Access database (Windows only)."""
        if not self.is_windows:
            raise RuntimeError("ODBC connection only available on Windows")

        # Get available drivers from pyodbc
        available_drivers = self.pyodbc.drivers()
        access_drivers = [d for d in available_drivers if 'access' in d.lower() and '*.mdb' in d]

        # Prefer the one that supports both .mdb and .accdb
        preferred = "Microsoft Access Driver (*.mdb, *.accdb)"
        drivers = [preferred] + [d for d in access_drivers if d != preferred]

        for driver in drivers:
            try:
                conn_str = f"DRIVER={{{driver}}};DBQ={self.mdb_file};"
                conn = self.pyodbc.connect(conn_str)
                conn.close()
                logger.info(f"Using Access driver: {driver}")
                return conn_str
            except Exception as e:
                logger.debug(f"Driver '{driver}' failed: {e}")
                continue

        raise RuntimeError(
            "No compatible Microsoft Access ODBC driver found. "
            "Available drivers: " + ", ".join(available_drivers) + ". "
            "Please install the Microsoft Access Database Engine Redistributable from: "
            "https://www.microsoft.com/en-us/download/details.aspx?id=54920"
        )

    def read_tables(self):
        """Read table names from MDB file."""
        logger.info("Reading tables from MDB...")

        if self.is_windows:
            return self._read_tables_windows()
        else:
            return self._read_tables_unix()

    def _read_tables_windows(self):
        """Read table names using Windows ODBC."""
        conn_str = self._get_access_connection_string()

        try:
            conn = self.pyodbc.connect(conn_str)
            cursor = conn.cursor()

            tables = []
            for table_info in cursor.tables(tableType='TABLE'):
                table_name = table_info.table_name
                if not table_name.startswith('MSys'):
                    tables.append(table_name)

            conn.close()
            logger.info(f"Tables found: {len(tables)}")
            return tables

        except Exception as e:
            raise RuntimeError(f"Error reading MDB file: {e}")

    def _read_tables_unix(self):
        """Read table names using mdb-tools."""
        try:
            result = subprocess.run(
                ["mdb-tables", "-1", self.mdb_file],
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                text=True,
                check=True
            )

            tables = result.stdout.strip().split("\n")
            tables = [t.strip() for t in tables if t.strip()]
            tables = [t for t in tables if not t.startswith('MSys')]

            logger.info(f"Tables found: {len(tables)}")
            return tables

        except subprocess.CalledProcessError as e:
            raise RuntimeError(f"Error reading MDB file with mdb-tools: {e.stderr}")

    def _get_table_schema_unix(self, table):
        """Get table schema using mdb-schema (Unix only)."""
        try:
            result = subprocess.run(
                ["mdb-schema", self.mdb_file, "-T", table],
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                text=True,
                check=True
            )

            schema_sql = result.stdout
            return self._parse_access_schema(schema_sql, table)

        except subprocess.CalledProcessError:
            return {}

    def _parse_access_schema(self, schema_sql, table):
        """Parse Access schema SQL to determine column types."""
        column_types = {}

        create_pattern = rf'CREATE TABLE \[{re.escape(table)}\]\s*\((.*?)\);'
        match = re.search(create_pattern, schema_sql, re.IGNORECASE | re.DOTALL)

        if not match:
            return column_types

        columns_def = match.group(1)
        col_pattern = r'\[([^\]]+)\]\s+(\w+)'

        for col_match in re.finditer(col_pattern, columns_def):
            col_name = col_match.group(1)
            col_type = col_match.group(2).upper()

            if col_type in ['LONG', 'INTEGER', 'SMALLINT', 'TINYINT', 'COUNTER', 'AUTOINCREMENT']:
                column_types[col_name] = 'INTEGER'
            elif col_type in ['SINGLE', 'DOUBLE', 'REAL', 'FLOAT', 'DECIMAL', 'CURRENCY', 'NUMBER']:
                column_types[col_name] = 'REAL'
            elif col_type in ['BIT', 'YESNO', 'LOGICAL', 'BOOLEAN']:
                column_types[col_name] = 'INTEGER'
            elif col_type in ['DATETIME', 'DATE', 'TIME']:
                column_types[col_name] = 'TEXT'
            else:
                column_types[col_name] = 'TEXT'

        return column_types

    def _get_sqlite_type_windows(self, pyodbc_type_info):
        """Convert pyodbc data type to SQLite type (Windows)."""
        type_name = pyodbc_type_info[1].__name__ if pyodbc_type_info[1] else 'str'

        if type_name in ['int', 'long'] or 'int' in str(type_name).lower():
            return 'INTEGER'
        elif type_name in ['float', 'double', 'decimal'] or 'float' in str(type_name).lower():
            return 'REAL'
        elif type_name in ['bool', 'boolean'] or 'bool' in str(type_name).lower():
            return 'INTEGER'
        elif 'date' in str(type_name).lower() or 'time' in str(type_name).lower():
            return 'TEXT'
        else:
            return 'TEXT'

    def create_sqlite_db(self):
        """Create a new SQLite database."""
        # Ensure parent directory exists
        parent_dir = os.path.dirname(self.sqlite_file)
        if parent_dir and not os.path.exists(parent_dir):
            os.makedirs(parent_dir, exist_ok=True)

        if os.path.exists(self.sqlite_file):
            os.remove(self.sqlite_file)
            logger.debug(f"Removed existing SQLite file: {self.sqlite_file}")

        return sqlite3.connect(self.sqlite_file)

    def convert_table(self, sqlite_conn, table):
        """Convert a single table from MDB to SQLite."""
        logger.debug(f"Converting table: {table}")

        if self.is_windows:
            self._convert_table_windows(sqlite_conn, table)
        else:
            self._convert_table_unix(sqlite_conn, table)

    def _convert_table_windows(self, sqlite_conn, table):
        """Convert table using Windows ODBC."""
        conn_str = self._get_access_connection_string()
        access_conn = self.pyodbc.connect(conn_str)
        access_cursor = access_conn.cursor()

        try:
            access_cursor.execute(f"SELECT * FROM [{table}]")

            if not access_cursor.description:
                logger.debug(f"Skipping empty table: {table}")
                return

            columns = []
            column_types = []
            for column_info in access_cursor.description:
                column_name = column_info[0]
                column_type = self._get_sqlite_type_windows(column_info)
                columns.append(column_name)
                column_types.append(column_type)

            col_defs = []
            for i, col in enumerate(columns):
                col_defs.append(f'"{col}" {column_types[i]}')
            col_defs_str = ", ".join(col_defs)

            sqlite_cursor = sqlite_conn.cursor()
            sqlite_cursor.execute(f'CREATE TABLE IF NOT EXISTS "{table}" ({col_defs_str});')

            placeholders = ",".join("?" * len(columns))
            rows = access_cursor.fetchall()

            for row in rows:
                row_data = []
                for i, value in enumerate(row):
                    if value is None:
                        row_data.append(None)
                    elif column_types[i] == 'INTEGER':
                        if isinstance(value, bool):
                            row_data.append(1 if value else 0)
                        else:
                            try:
                                row_data.append(int(value))
                            except (ValueError, TypeError):
                                row_data.append(None)
                    elif column_types[i] == 'REAL':
                        try:
                            row_data.append(float(value))
                        except (ValueError, TypeError):
                            row_data.append(None)
                    else:
                        row_data.append(str(value) if value is not None else None)

                sqlite_cursor.execute(f'INSERT INTO "{table}" VALUES ({placeholders})', row_data)

            logger.debug(f"Converted {len(rows)} rows for table: {table}")

        except Exception as e:
            logger.error(f"Error converting table {table}: {e}")
        finally:
            access_conn.close()

    def _convert_table_unix(self, sqlite_conn, table):
        """Convert table using mdb-tools (Unix)."""
        try:
            column_types_map = self._get_table_schema_unix(table)

            export = subprocess.run(
                ["mdb-export", self.mdb_file, table],
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                text=True,
                check=True
            )

            csv_data = export.stdout.splitlines(keepends=True)
            if len(csv_data) < 2:
                logger.debug(f"Skipping empty table: {table}")
                return

            reader = csv.reader(io.StringIO(export.stdout))
            columns = next(reader)

            column_types = []
            for col in columns:
                column_types.append(column_types_map.get(col, 'TEXT'))

            col_defs = []
            for i, col in enumerate(columns):
                col_defs.append(f'"{col}" {column_types[i]}')
            col_defs_str = ", ".join(col_defs)

            sqlite_cursor = sqlite_conn.cursor()
            sqlite_cursor.execute(f'CREATE TABLE IF NOT EXISTS "{table}" ({col_defs_str});')

            placeholders = ",".join("?" * len(columns))
            row_count = 0

            for row in reader:
                if not row or not any(row):
                    continue

                row_data = []
                for i, value in enumerate(row):
                    if i >= len(columns):
                        break

                    if not value or value.strip() == '':
                        row_data.append(None)
                    elif column_types[i] == 'INTEGER':
                        try:
                            if value.lower() in ('true', 'yes', '1', 'on'):
                                row_data.append(1)
                            elif value.lower() in ('false', 'no', '0', 'off'):
                                row_data.append(0)
                            else:
                                row_data.append(int(float(value)))
                        except (ValueError, TypeError):
                            row_data.append(None)
                    elif column_types[i] == 'REAL':
                        try:
                            row_data.append(float(value))
                        except (ValueError, TypeError):
                            row_data.append(None)
                    else:
                        row_data.append(value.strip() if value else None)

                while len(row_data) < len(columns):
                    row_data.append(None)

                sqlite_cursor.execute(f'INSERT INTO "{table}" VALUES ({placeholders})', row_data[:len(columns)])
                row_count += 1

            logger.debug(f"Converted {row_count} rows for table: {table}")

        except subprocess.CalledProcessError as e:
            logger.error(f"Error converting table {table} with mdb-export: {e.stderr}")
        except Exception as e:
            logger.error(f"Error converting table {table}: {e}")

    def _is_valid_sqlite_file(self):
        """Check if SQLite file exists and has proper tables with correct structure."""
        if not os.path.exists(self.sqlite_file):
            return False

        try:
            conn = sqlite3.connect(self.sqlite_file)
            cursor = conn.cursor()

            cursor.execute("SELECT COUNT(*) FROM sqlite_master WHERE type='table'")
            table_count = cursor.fetchone()[0]

            if table_count == 0:
                conn.close()
                return False

            required_tables = ['CLFDefinition', 'FunctionDefinition', 'CDODefinition']

            for table in required_tables:
                cursor.execute("SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name=?", (table,))
                if cursor.fetchone()[0] == 0:
                    logger.warning(f"Required table '{table}' not found in SQLite file")
                    conn.close()
                    return False

                try:
                    cursor.execute(f"SELECT COUNT(*) FROM [{table}]")
                    row_count = cursor.fetchone()[0]
                    if row_count == 0:
                        logger.warning(f"Required table '{table}' is empty in SQLite file")
                        conn.close()
                        return False
                except Exception as e:
                    logger.warning(f"Cannot query table '{table}': {e}")
                    conn.close()
                    return False

            conn.close()
            return True
        except Exception as e:
            logger.warning(f"SQLite file validation failed: {e}")
            return False

    def verify_conversion(self):
        """Verify that the SQLite conversion preserved data types correctly."""
        if not os.path.exists(self.sqlite_file):
            logger.error("SQLite file does not exist")
            return False

        try:
            conn = sqlite3.connect(self.sqlite_file)
            cursor = conn.cursor()

            test_queries = [
                ("CLFDefinition", "SELECT COUNT(*) FROM CLFDefinition WHERE CLFID > 0"),
                ("FunctionDefinition", "SELECT COUNT(*) FROM FunctionDefinition WHERE FunctionID > 0"),
                ("CDODefinition", "SELECT COUNT(*) FROM CDODefinition WHERE CDODefID > 0")
            ]

            for table_name, query in test_queries:
                try:
                    cursor.execute(query)
                    result = cursor.fetchone()[0]
                    logger.debug(f"{table_name}: {result} records with valid numeric IDs")
                except Exception as e:
                    logger.error(f"{table_name}: Numeric query failed - {e}")
                    conn.close()
                    return False

            conn.close()
            logger.info("Conversion verification passed")
            return True

        except Exception as e:
            logger.error(f"Conversion verification failed: {e}")
            return False

    def convert(self, force: bool = False):
        """
        Convert MDB file to SQLite.

        Args:
            force: If True, always convert even if valid SQLite exists
        """
        try:
            platform_name = "Windows" if self.is_windows else f"{platform.system()}"
            logger.info(f"Platform: {platform_name}")

            if not force and self._is_valid_sqlite_file():
                logger.info(f"Valid SQLite file already exists: {self.sqlite_file}")
                return

            tables = self.read_tables()
            sqlite_conn = self.create_sqlite_db()

            for table in tables:
                self.convert_table(sqlite_conn, table)

            sqlite_conn.commit()
            sqlite_conn.close()
            logger.info(f"Conversion complete! SQLite saved at: {self.sqlite_file}")

            self.verify_conversion()

        except Exception as e:
            logger.error(f"Conversion failed: {e}")
            raise

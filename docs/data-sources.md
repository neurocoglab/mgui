# The database data sources

Status: surveyed on 2026-12-14 (1.2a-1). **They stay (decided 2026-12-15).** This reverses the decision of 2026-12-03 to remove them ([plan](plan.md#open-decisions)). Phase 1 replaces only their password code. In phase 2, **CSV and Excel files become data sources too**, for reading and writing ([below](#csv-and-excel-files-decided-2026-12-15), decided 2026-12-15).

"Data source" means two things in ModelGUI. This document is about the **database connections** (JDBC): `mgui.datasources` and `mgui.interfaces.datasources`, and the code built on them. The data sources of plots and models (`InterfaceDataSource`, `PlotXYDataSource` and the like) are something else.

## Why they stay
- **The reasons for removing them have mostly gone.** The decision of 2026-12-03 gave two:
  - `mgui-security`'s published keys. From 2026-12-08 this was moot: `mgui-security` was experimental and protected nothing real ([security.md](security.md#the-problems-are-moot-2026-12-08)).
  - Drivers from 2008 and 2010. Current versions replace them (1.2a-4).
- **Users keep working features**, listed below. Among them is linking vertex data to tables, which puts subject-level and region-level data onto surfaces. That fits the planned plotting, which links variables to surfaces through selection.
- **Phases 0–1 change no behaviour.** Keeping the data sources follows that rule; removing them was an exception to it.
- **Removing is cheap now, and expensive to undo.** Git keeps the old code, but restoring it after the refactoring of phases 2 to 4 would be close to a rewrite.

What keeping them costs:
- 74 files, about 15,800 lines, that phases 2 to 4 refactor with the rest.
- Database passwords to handle, following [security.md](security.md#principles-for-modelguis-security).
- No tests yet. Nobody has yet checked, in this revision, that connecting works.

## What phase 1 changes
- **The password code is replaced (1.2a-2, done on 2026-12-15).** `mgui-security` isn't on Maven Central and isn't vendored, so the Maven build (1.3-3) can't use it. Its replacement follows [security.md](security.md#the-design-for-phase-12a-adopted-2026-12-15):
  - ModelGUI asks for a database password when it connects, and keeps it in memory until it exits.
  - Data-source files and driver files keep the URL and login. A password that 1.0.32 or earlier stored in them is ignored, so it is typed once more.
  - It changes the 7 core files that called `mgui-security`, and 10 more that read, write or pass on passwords. It drops the `setDataSourceKey` init command. The shipped init files had that command commented out, and an init file that still has it starts as before, because ModelGUI ignores commands it doesn't know.
  - This is a behaviour change, made under phase 1's exception for security.
- **The ODBC driver goes (1.2a-3, done on 2026-12-15).** It needs the JDBC-ODBC bridge, which Java 8 removed. It couldn't load in 1.0.32 either, and the start-up log says so on every run. Nobody loses a working connection. Its default setting was Microsoft's driver for CSV files: CSV files come back in phase 2, on every system.
- **The build adds current drivers (1.2a-4),** once the Maven build exists. MySQL Connector/J 5.1.7 (2008) and the PostgreSQL driver 9.0 (2010) have published vulnerabilities.
  - ModelGUI loads them by name at run time, so no code compiles against them. The build adds them as run-time dependencies.
  - MySQL's driver class is now `com.mysql.cj.jdbc.Driver`. `MySQLDriver` and `DataTypes` name the old one.
  - MySQL Connector/J is under GPL 2 with Oracle's exception for open-source software, and ModelGUI is under GPL 3. [Licence question 6](../THIRD-PARTY.md#open-licence-questions) checks that they fit. If they don't, MariaDB's driver, under LGPL 2.1, also connects to MySQL servers.
  - Then check that connecting works, against a local test server, with TLS.
- **Apache POI 3.10.1 stays,** for the Excel export of data tables, its only user. It is upgraded with the other old libraries (6-1).

## CSV and Excel files (decided 2026-12-15)
A CSV file, a folder of CSV files, or an Excel workbook opens as a data source, and can be edited and saved. This comes in phase 2, straight after the test setup (2-1), so that it has tests from the start.

How it works:
- **An in-memory HSQLDB database holds the tables while they are open.**
  - HSQLDB is a database written in Java, under a BSD-style licence. It is on Maven Central as `org.hsqldb:hsqldb` (2.7.4, released in October 2024).
  - It is a full SQL database, so every feature of the Datasource Panel works on it: creating and editing tables, and importing text into a table.
- **Opening** reads each file into a table:
  - a CSV file becomes one table, and a folder of CSV files one table each;
  - an Excel workbook becomes one table per sheet;
  - CSV goes through ModelGUI's text import, and Excel through POI.
- **Saving** writes each table back, through ModelGUI's text and Excel exports.
  - Each file is first written to a temporary file, which then replaces it, and the previous version is kept as a backup ([concepts](concepts.md#save-a-file-by-writing-a-new-one-and-swapping-it-in)).
- **Link columns stay text,** for the reason the test below found.
- **The same driver gives a local database,** for anyone without a database server.

The plan: a spike (2-9), the HSQLDB driver (2-10), CSV files (2-11) and Excel workbooks (2-12). About 3.25 days.

### The options considered

| Option | CSV | Excel | Why it wasn't chosen |
|---|---|---|---|
| CsvJdbc, a JDBC driver for CSV files | Read only | Through a reader class on POI | Read-only |
| HSQLDB's "text tables", whose data lives in the CSV file | Read and write, in the file itself | No | No Excel. ModelGUI must declare each table's columns, files outside the database's folder need a start-up setting, and adding a column means disconnecting the file first. A crash can leave the file half-written. |
| SQLSheet, a JDBC driver for Excel files | No | Read and write, without `UPDATE` | Existing cells can't be edited; a small project |
| DuckDB | Read and write | `.xlsx` only | A large jar with a native library. Its Excel support is downloaded on first use, unless bundled. |
| Commercial drivers, such as CData's | Yes | Yes | Paid and proprietary, so they can't ship with ModelGUI |

Editing a copy and saving it handles CSV and Excel the same way, never leaves a data file half-written, and reuses ModelGUI's import and export.

### What a test with CsvJdbc showed (2026-12-15)
CsvJdbc 1.0.46 was run, outside ModelGUI, on the queries ModelGUI sends. The findings apply to any data source made from files.
- Listing the tables through JDBC's metadata worked. So did the Data Table window's query (`SELECT * FROM t ORDER BY f`) and the link query (`SELECT * FROM t WHERE (f = 'key')`).
- **A quoted key never matches a numeric column.** With the link column declared `Int`, `WHERE (label = '3')` returned no rows, and no error. Vertices would get no values, with nothing to say why. So link columns stay text, until the link query stops quoting numeric keys.
- Excel worked through a reader class that hands each sheet over as CSV text. Each sheet was a table, empty ones included.
- **1.0.32's `.xlsx` export fails,** with `NoClassDefFoundError: org/apache/xmlbeans/XmlException`.
  - POI needs `xmlbeans` for `.xlsx`, and no 1.0.32 bundle has it.
  - The Maven build gets POI from Central, which brings `xmlbeans`. That fixes the export (1.3-3).

### Still to check (the spike, 2-9)
- ModelGUI's SQL against HSQLDB: the quoting, the column types in `CREATE TABLE`, and the forms of `ALTER TABLE`.
- Whether ModelGUI's text import works unchanged against HSQLDB.
- Whether a quoted key matches a numeric column in HSQLDB.

## What they do
- **The Datasource Panel:**
  - connecting to MySQL or PostgreSQL databases (ODBC was offered too, but couldn't load, and was removed on 2026-12-15);
  - browsing their tables and fields, and running queries;
  - creating and editing tables;
  - importing a text file into a table, and exporting a table or query as text or Excel.
- **The Data Table window**, which shows a table or a query.
- **Linking vertex data to a database table**, in the Shapes panel. A column read through a link, named like `column.{link}`, gives each vertex the value its key matches in the table. Links aren't saved with shapes.
- **The "Data sources" section of the Cortical Thickness Panel.** It adds subject tables from a database, and filters a Data Table window by subject.
- **The Data Sources node** in the workspace tree.
- **Three file types:** `ImportDataTableText`, `ExportDataTableText` and `Data_table_out_excel`.
- **Six init-file commands:** `setDataSourceKey`, `addKnownDataSourceDrivers`, `addKnownDataSourceDriver`, `addDataSourceDriver`, `loadDataSource` and `loadDataSources`.

## Where they live: 74 Java files, and more
This section and the next describe the code as surveyed on 2026-12-14. Since then, 1.2a-2 has added three files (`CredentialStore` and `SessionCredentialStore` in `mgui.datasources`, `PasswordDialog` in `mgui.interfaces.datasources`) and removed the `setDataSourceKey` command. 1.2a-3 has removed the ODBC driver: `mgui.datasources.odbc`, with its one class, and `jdbc_odbc.driver`.


| Where | Files | What it is |
|---|---|---|
| `mgui.datasources`, except `DataType` and `DataTypes` | 28 | Connections, tables, fields, queries, record sets and linked data, and the drivers for MySQL, PostgreSQL, ODBC and TinySQL |
| `mgui.interfaces.datasources` | 20 | The Datasource Panel and its dialogs |
| `mgui.io.domestic.datasources` | 18 | Reading and writing data-source and driver files; importing text tables, exporting them as text or Excel |
| `mgui.interfaces.shapes.datasources` | 2 | The dialog that links vertex data to a table |
| `mgui.interfaces.tools.datasources` | 1 | `ToolDataSource`, the Data Table window's tool |
| `mgui.interfaces.tables` | 3 | `InterfaceDataTable` (the Data Table window), its title window, and `DataTableException`, which nothing uses |
| `mgui.interfaces.events.DataSourceEvent` | 1 | A data-source event |
| `mgui-neuro`: `CorticalThicknessDataTableDialogBox` | 1 | The Cortical Thickness Panel's dialog for choosing a table |

`InterfaceTableModel`, in `mgui.interfaces.tables`, isn't counted: the variables tables use it too.

Also:
- `mgui-exec/data_sources/`: the three driver files.
- In `mgui.default.init`, `mgui.linux.init` and `mgui.mac.init`: the commands above, the Datasource Panel, the Data Table window and the three file types. The VolumeViewer init files have none of them.
- 11 icons: 10 that only this code uses (`data_connection_17`, `data_query_17`, `data_source_17`, `data_source_20`, `data_table_17`, `data_table_20`, `linked_data_20`, `socket_connected_17`, `socket_disconnected_18` and `table_set_20`), and `data_source_set_20`, which `InterfaceWorkspace` uses for the Data Sources node.
- **Libraries:**
  - `mgui-security`, replaced in 1.2a-2;
  - MySQL Connector/J and the PostgreSQL driver, loaded by name;
  - Apache POI (`poi`, `poi-ooxml`, `poi-ooxml-schemas`), for the Excel export.

## What else refers to them: 11 files

| File | What it holds for the data sources |
|---|---|
| `InterfaceEnvironment` | The driver registry, the six init commands, two class loaders for drivers and their dialogs, and the call to `mgui-security` that sets the password key |
| `InterfaceWorkspace` | Its list of data sources, their tree node, and the `<DataSources>` element it writes |
| `SessionFrame` | Connecting the data sources at start-up |
| `InterfaceShape` | Linked vertex data: `getLinkedVertexDatum`, `getLinkedVertexData`, `getDataLink`, `addDataLink`, and the `column.{link}` names |
| `VertexDataColumn` | Its links to tables |
| `InterfaceShapesPanel` | The link dialog's buttons, and the list of links |
| `InterfaceMeshPanel` | Three fields that nothing uses |
| `InterfaceGraphic` | The Data Table window type |
| `InterfaceGraphicTextBox` | Three cases for Data Table windows |
| `DataTypes` | `getInstanceForValue`, which converts a database field's value; its only caller is `DataField` |
| `InterfaceCorticalThicknessPanel` (mgui-neuro) | Its data-sources section |

## `DataType` and `DataTypes`
- They describe value types (integer, float, RGB and so on) for volumes, vertex data, colours, and the NIfTI, FSL and MINC readers. 20 other files use them, as do `InterfaceShape` and `VertexDataColumn`.
- They also map each type to an SQL type, through the JDK's `java.sql.Types`. That is part of Java, not a database driver.
- Their package suggests they belong to the database code, though most of their users don't. Phase 3, which untangles the packages, is the place to reconsider that.

## How the survey was checked
It was done to plan the removal, before the decision changed. The map stays useful.
- **References.** A script listed every Java file that imports a class of the two packages or names one in full. It found 48 outside them. Repeated for the packages built on them, it found the rest of the first table.
- **A trial deletion.** In a scratch copy of the repository, the 74 files were deleted, and everything compiled without `mgui-security`, the database drivers or POI. The 118 errors were in the 11 files of the second table and nowhere else.
  - `DataTypes` was found only this way. It uses `DataSourceException` from its own package, which needs no import, so the script couldn't see it.
- **Names loaded at run time.** The compiler can't see classes loaded by name. The init files, the pipeline libraries, the resources and the strings in the Java code name no class of this code, apart from the init-file lines and driver files listed above.
- **Tests.** None use the data sources.

## Later
- **Tests for MySQL and PostgreSQL connections** need a server that the tests start themselves. The HSQLDB tests (2-10 to 2-12) cover the code that every database shares.
- **Typed link columns** need the link query to stop quoting numeric keys. That is a change to `LinkedDataStream`.

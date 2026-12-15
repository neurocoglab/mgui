# The database data sources

Status: surveyed on 2026-12-14 (1.2a-1). **They stay (decided 2026-12-15).** This reverses the decision of 2026-12-03 to remove them ([plan](plan.md#open-decisions)). Phase 1 replaces only their password code. Phase 3 decides what the feature becomes ([plan](plan.md#features-under-consideration)).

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
- **The password code is replaced (1.2a-2).** `mgui-security` isn't on Maven Central and isn't vendored, so the Maven build (1.3-3) can't use it. Its replacement follows [security.md](security.md#the-design-for-phase-12a-adopted-2026-12-15):
  - ModelGUI asks for a database password when it connects, and keeps it in memory until it exits.
  - Data-source files and driver files keep the URL and login. A password that 1.0.32 or earlier stored in them is ignored, so it is typed once more.
  - It changes the 7 core files that call `mgui-security`, and drops the `setDataSourceKey` init command. The shipped init files have that command commented out, and an init file that still has it starts as before, because ModelGUI ignores commands it doesn't know.
  - This is a behaviour change, made under phase 1's exception for security.
- **The ODBC driver goes (1.2a-3).** It needs the JDBC-ODBC bridge, which Java 8 removed. It couldn't load in 1.0.32 either, and the start-up log says so on every run. Nobody loses a working connection.
- **The build adds current drivers (1.2a-4),** once the Maven build exists. MySQL Connector/J 5.1.7 (2008) and the PostgreSQL driver 9.0 (2010) have published vulnerabilities.
  - ModelGUI loads them by name at run time, so no code compiles against them. The build adds them as run-time dependencies.
  - MySQL's driver class is now `com.mysql.cj.jdbc.Driver`. `MySQLDriver` and `DataTypes` name the old one.
  - MySQL Connector/J is under GPL 2 with Oracle's exception for open-source software, and ModelGUI is under GPL 3. [Licence question 6](../THIRD-PARTY.md#open-licence-questions) checks that they fit. If they don't, MariaDB's driver, under LGPL 2.1, also connects to MySQL servers.
  - Then check that connecting works, against a local test server, with TLS.
- **Apache POI 3.10.1 stays,** for the Excel export of data tables, its only user. It is upgraded with the other old libraries (6-1).

## What they do
- **The Datasource Panel:**
  - connecting to MySQL, PostgreSQL or ODBC databases;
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
- **What the feature becomes** is decided with the other considered features, before phase 3 ([dec-features](plan.md#open-decisions)). The options include:
  - keeping it as it is;
  - tables read from files, such as CSV;
  - an embedded database, such as SQLite or DuckDB, which works on local files without a server. ModelGUI's driver classes are small: `MySQLDriver` is about 100 lines.
- **Tests** need a database that the tests start themselves, such as an embedded one. They come with that decision.

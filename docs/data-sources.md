# Removing the database data sources (1.2a)

Status: survey, 2026-12-14 (1.2a-1). The removal itself is 1.2a-2. It was decided on 2026-12-03 ([plan](plan.md#open-decisions)), because the code carries public keys ([security.md](security.md)) and drivers from 2008 to 2010.

"Data source" means two things in ModelGUI. This document is about the **database connections** (JDBC): `mgui.datasources` and `mgui.interfaces.datasources`, and the code built on them. The data sources of plots and models (`InterfaceDataSource`, `PlotXYDataSource` and the like) are something else, and stay.

## What users lose

This is also the CHANGELOG's text, for when the removal lands.

- **The Datasource Panel:**
  - connecting to MySQL, PostgreSQL or ODBC databases;
  - browsing their tables and fields, and running queries;
  - creating and editing tables;
  - importing a text file into a table, and exporting a table or query as text or Excel.
- **The Data Table window**, which showed a table or a query.
- **Linking vertex data to a database table**, in the Shapes panel. A column read through a link, named like `column.{link}`, gave each vertex the value its key matched in the table.
- **The "Data sources" section of the Cortical Thickness Panel.** It added subject tables from a database, and filtered a Data Table window by subject. The rest of the panel stays.
- **The Data Sources node** in the workspace tree.
- **Three file types:** `ImportDataTableText`, `ExportDataTableText` and `Data_table_out_excel`.
- **Six init-file commands:** `setDataSourceKey`, `addKnownDataSourceDrivers`, `addKnownDataSourceDriver`, `addDataSourceDriver`, `loadDataSource` and `loadDataSources`. ModelGUI ignores commands it doesn't know, so an init file that still has them starts as before.

What users don't lose:
- **Saved files.** Links from vertex data to tables were never saved with shapes. Workspace files will no longer contain a `<DataSources>` element, but ModelGUI has no reader for workspace files.
- **A working ODBC connection.** The JDBC-ODBC driver couldn't load in 1.0.32, because Java 8 removed it, and 1.0.32 needs Java 8 to 11. ModelGUI's start-up log says so on every run.

## What goes: 74 Java files, and more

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

Also:
- `mgui-exec/data_sources/`: the three driver files.
- In `mgui.default.init`, `mgui.linux.init` and `mgui.mac.init`: the commands above, the Datasource Panel, the Data Table window and the three file types. The VolumeViewer init files have none of them.
- 10 icons that only this code uses: `data_connection_17`, `data_query_17`, `data_source_17`, `data_source_20`, `data_table_17`, `data_table_20`, `linked_data_20`, `socket_connected_17`, `socket_disconnected_18` and `table_set_20`. `InterfaceWorkspace` uses an 11th, `data_source_set_20`, for the node it loses.
- **Libraries no longer needed:**
  - `mgui-security`;
  - MySQL Connector/J 5.1.7 and the PostgreSQL driver 9.0;
  - **Apache POI 3.10.1** (`poi`, `poi-ooxml`, `poi-ooxml-schemas`). Its only user is the Excel export of data tables. So the POI upgrade the plan had in mind is no longer needed.

## What changes: 11 files

| File | What goes from it |
|---|---|
| `InterfaceEnvironment` | The driver registry, the six init commands, two class loaders for drivers and their dialogs, and the call to `mgui-security` that set the password key |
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

## What stays

- **`DataType` and `DataTypes`, in `mgui.datasources`.** They describe value types (integer, float, RGB and so on) for volumes, vertex data, colours, and the NIfTI, FSL and MINC readers.
  - 20 other files use them and stay unchanged. Two of the files that change, `InterfaceShape` and `VertexDataColumn`, keep using them too.
  - They also map each type to an SQL type, through the JDK's `java.sql.Types`. That is part of Java, not a database driver.
  - They stay where they are for now. Moving them changes the imports of those 22 files, which is refactoring, so phase 3 does it (3-5). The package's description is rewritten to say what is left.
- **`InterfaceTableModel`**, in `mgui.interfaces.tables`, which the variables tables use too.

## How this was checked

- **References.** A script listed every Java file that imports a class of the two packages or names one in full. It found 48 outside them. Repeated for the packages built on them, it found the rest of the table above.
- **A trial deletion.** In a scratch copy of the repository, the 74 files were deleted, and everything compiled without `mgui-security`, the database drivers or POI. The 118 errors were in the 11 files above and nowhere else.
  - `DataTypes` was found only this way. It uses `DataSourceException` from its own package, which needs no import, so the script couldn't see it.
- **Names loaded at run time.** The compiler can't see classes loaded by name. The init files, the pipeline libraries, the resources and the strings in the Java code name no class of this code, apart from the init-file lines and driver files listed above.
- **Tests.** None use the data sources.

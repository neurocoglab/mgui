# ModelGUI: class structure and logic flow (first pass)

Written 2026-12-03 from the local sources: mgui-core and mgui-exec at GitHub master, and mgui-neuro at GitHub master plus 3 untracked MINC files. The numbers come from scripted scans of the source, and the flows from reading the key classes. Treat everything here as a working map, not a specification.

## 1. Modules and how they depend on each other

```
mgui-exec   (7 classes: launchers, startup dialog, launcher-script generator)
   │
mgui-neuro  (196 files, 35k lines: neuroimaging formats, neuro panels, neuron and network models)
   │        (mgui-minc's 3 MINC volume classes are duplicated here, untracked)
mgui-core   (1,077 files, 230k lines: everything else)
```

- **The code layering is clean.** No class in core imports a class from neuro. Neuro extends core by subclassing core types and by registering itself in the init file (§3).
- **The configuration is not cleanly layered.** Core's `mgui.default.init` names 51 classes that exist only in mgui-neuro. It is effectively the configuration for the full application, not for core alone.
- **No split packages in the code.** Core and neuro add packages under the same prefixes (core has `mgui.io.foreign.wavefront`, neuro has `mgui.io.foreign.amira`), but no package name appears in both, so a later move to Java modules (JPMS) needs no renaming. (Corrected 2026-12-03: this line first said they were split.) Duplicated icon folders shared by exec, core and neuro do overlap. Step 1.3 removes them.
- **No build tool.** Each module is an Eclipse project that relies on per-machine "user libraries" (java3d, jogl, mgui-lib) and JDK 1.8.0_202. `mgui.build.Build` only writes launcher scripts (`java -cp jar/* mgui.interfaces.exec.MguiStart`). Releases were assembled by hand.
- **No automated tests.** There are no JUnit files. mgui-minc has two ad-hoc test classes.

## 2. Startup flow

```
MguiStart.main(args)                   MguiExec.main()
   │                                      └─ InitFrame (user picks an init file) ─┐
   └──────────────► InterfaceSession.start(initFile) ◄──────────────────────────────┘
                      1. new SessionFrame()                       (main JFrame)
                      2. InterfaceEnvironment.init(frame, file)   (reads the init file line by line;
                                                                   handleLine() dispatches each command)
                      3. set look and feel (NimROD in the default init)
                      4. workspace = InterfaceEnvironment.getWorkspaceInstance()
                      5. session_frame.init()                     (builds the display panel and side panels)
                      6. InterfaceEnvironment.ready()
```

`InterfaceSession.start_no_gui()` is a headless variant. It is a copy-paste of `start()` without steps 1 and 5.

## 3. The init file is the plugin registry

`InterfaceEnvironment.handleLine()` understands about 28 commands. Every class it names is loaded by reflection, so adding a feature means putting a jar on the classpath and adding a line to the init file.

| Command in the default init | Count | Registers |
|---|---|---|
| `loadIOType` | 55 | A file format: IO class, dialog class, options class, file filter and extensions |
| `loadInterfacePanelClass` | 15 | Side panels (Shapes, Volume, Mesh, Pipelines, Datasource, …) |
| `loadInterfaceGraphicClass` | 6 | Window types (Graphic3D, Graphic2D, Graph, Data Table, Console, Plot) |
| `loadVideoTaskType` | 3 | Animation steps for 3D videos |
| `loadInterfacePlotClass` | 2 | SGT plot types |
| `addUnit`, `loadColourMaps`, `loadGraphNodeShapes`, `loadDataSources`, `addKnownDataSourceDrivers`, `loadPipelineProcessLibraries`, `setLocale`, `setLookAndFeel`, `setLogging…`, `setVersion` | 1–5 each | Settings and resource folders (`cmaps/`, `node_shapes/`, `data_sources/`, `pipeline_process_libraries/`) |

Six commented-out entries point to classes that no longer exist: the geology panel, the BrainBrowser writer, the X3D loader and `InterfaceGraphPanel`. The init file says `setVersion 1.0.29 [dev]`. The GitHub tag is 1.0.32 and the javadoc says 1.0.33.

## 4. Global state

Two classes hold all of the session's state in static fields:

- **`InterfaceSession`** holds the session frame, the workspace, the UID factory, the clipboard, logging and exception handling.
- **`InterfaceEnvironment`** (2,500 lines) holds every registry: panel, window and plot classes, IO types, data source drivers, colour maps, name maps, units, pipeline libraries, video tasks and settings.

Core and neuro make **2,171 static calls** into these two classes. Of those, 1,072 are `log`, 408 are `getSessionFrame`, 148 are `getDisplayPanel` and 131 are `getWorkspace`. This is the strongest coupling in the code base: almost any class can reach the whole application.

## 5. The object model

The 1,510 class and interface declarations form a single hierarchy built around one base type, plus a set of capability interfaces ("mixins"):

```
InterfaceObject  =  TreeObject + NamedObject + CleanableObject + destroy()/isDestroyed()
   └─ AbstractInterfaceObject      (name, tree-node issuing, destroy; 53 direct subclasses)
```

| Capability interface | Descendants | Meaning |
|---|---|---|
| `InterfaceObject` | ~390 | Can appear in the object tree and has an explicit lifecycle (`destroy`) |
| `IconObject` | 312 | Has a tree or menu icon |
| `XMLObject` | 236 | Persists itself through SAX callbacks (`handleXMLElementStart/End`, `writeXML`) |
| `AttributeObject` / `AttributeListener` | 209 / 178 | Exposes its state as an `AttributeList` and reacts to changes in it |
| `PopupMenuObject` | 181 | Provides a right-click menu |
| `InterfaceTransferable` | 49 | Supports drag and drop |
| `PersistentObject`, `VariableObject`, `InterfaceShapeQueryObject` | 47–52 | Persistence, use in math expressions, queries |

**Attributes are the main way state reaches the UI.** An `AttributeList` holds `Attribute<V>` entries named by convention, for example `"3D.Colour"` or `"2D.LineWidth"`. Generic `AttributeDialogBox` and attribute panels edit them. A shape set can *override* its children's attributes, and inheritance between 2D and 3D attributes is worked out from the `2D.`/`3D.` prefixes.

**Every object builds its own tree nodes.** The object tree in the UI is built by asking objects for nodes (`issueTreeNode()`), and objects push updates to the nodes they issued.

## 6. The data model: workspace, shape models, shapes

```
InterfaceWorkspace
 ├─ ShapeModel3D* ── modelSet: ShapeSet3DInt ── tree of Shape3DInt
 ├─ DataSource*, InterfaceAbstractGraph*, InterfacePlot*, VariableInt*, InterfaceQuery*
 ├─ View3D*, Video*, ShapeSelectionSet*, InterfaceProject*, InterfacePipeline*, DynamicModel*
 └─ InterfaceDisplayPanel (the views; see §7)
```

Shapes come in **two parallel hierarchies**:

1. **Geometry** (`mgui.geometry`) is plain data: `Shape` → `Shape2D` / `Shape3D` (`Mesh3D`, `Polygon3D`, `PointSet3D`, `Box3D`/`Grid3D`, `Plane3D`, …). Most algorithms live in very large static utility classes: `MeshFunctions` (6.2k lines), `GeometryFunctions` (3.8k), `NeuroMeshFunctions` (3.3k), `VolumeFunctions` (3.1k) and `ShapeFunctions` (2.7k).
2. **Interface shapes ("ShapeInts")** each wrap a geometry object and add attributes, per-vertex data (`VertexDataColumn`), colour and name maps, node selection, listeners, XML persistence and **their own rendering**:
   - `InterfaceShape` (2.7k lines, implements 12 interfaces)
     - `Shape3DInt` owns Java3D scene-graph nodes (`BranchGroup`s, bounds, vertex glyphs). Subclasses:
       - `Mesh3DInt`, with the neuro subclasses `CorticalSurfaceSet3DInt` and `CorticalHemisphereSet3DInt`
       - `PointSet3DInt`, `Graph3DInt`
       - `Polygon3DInt`, `PolygonSet3DInt`
       - `Volume3DInt`, with `Volume4DInt`, `TensorVolume3DInt` and `VolumeSet3DInt`
       - `SectionSet3DInt`, with `MorphSections3DInt`
       - `ShapeSet3DInt`
       - `Rect3DInt`, `Image3DInt`
       - `Plane3DInt`, `Box3DInt`
       - `Vector3DInt`, `VectorSet3DInt`
       - `X3DScene3DInt`
     - `Shape2DInt` draws itself through a Java2D `DrawingEngine`. Subclasses:
       - `Polygon2DInt` (with 3 variants), `Mesh2DInt`
       - `Image2DInt`, `Volume2DInt`
       - `PointSet2DInt`, `Graph2DInt`
       - `Text2DInt`, `Ellipse2DInt`, `Circle2DInt`, `Rect2DInt`, `Line2DInt`, `Vector2DInt`
       - `ShapeSet2DInt`, `SectionSet2DInt`

**2D views are slices through the 3D model.** A `SectionSet3DInt` defines a stack of parallel planes. Each 3D shape can produce its 2D intersection with a plane (`Shape3DInt.getShape2DInt(plane, above, below)`), and an `InterfaceGraphic2D` shows one section of the current section set.

## 7. Views, panels and tools

```
SessionFrame
 ├─ InterfaceDisplayPanel          split panes of InterfaceGraphicWindows; current tool; selection
 │    └─ InterfaceGraphic<T extends Tool>
 │         ├─ InterfaceGraphic3D   Java3D canvas, lights, picking, camera, axes
 │         ├─ InterfaceGraphic2D   Java2D; shows one section of a SectionSet3DInt
 │         ├─ InterfaceGraphDisplay (JUNG), InterfacePlotDisplay (SGT), InterfaceDataTable,
 │         └─ InterfaceConsoleDisplay, InterfaceLayoutWindow
 └─ side panels (InterfacePanel, 43 direct subclasses) chosen from a combo box; the list comes from the init file
```

**Tools** are interaction modes, each typed to a kind of window:

- `Tool2D`: create polygon, ellipse or image; select; zoom; pan; query
- `Tool3D`: mouse orbit, select shape, select nodes with polygon, query
- `ToolGraph`, `ToolPlot`, `ToolLayout2D`
- `DialogTool`: mesh operations such as cut with plane, convex hull, and mesh from polylines

Mouse input goes from a `ToolInputAdapter` to the current tool.

## 8. Logic flow when something changes

Example: a user changes `3D.Colour` on a mesh in an attribute dialog.

```
Attribute.setValue(v)  ─► fireAttributeListeners()
  └─ Shape3DInt.attributeUpdated(e)
       ├─ if needsRedraw: setScene3DObject()            (rebuild this shape's Java3D nodes)
       ├─ fireShapeListeners(ShapeEvent.AttributeModified)
       │    ├─ parent ShapeSet3DInt.shapeUpdated ─► fires up to ShapeModel3D.shapeUpdated
       │    │      └─ re-fires to its listeners: InterfaceGraphic3D, InterfaceGraphic2D, tree nodes
       │    └─ own Shape3DTreeNodes
       └─ updateChildren2D(attribute)                   (push to this shape's 2D section shapes)
```

- **Events:** `ShapeEvent` has 17 types, including ShapeAdded, Modified, Removed, Destroyed, AttributeModified, VertexColumn*, SectionAdded and ClipModified.
- **Synchronous and loop-prone:** every listener is called synchronously in the same call stack. Handlers guard themselves with `e.alreadyResponded(this)`, which means the listener graph has cycles.
- **Manual lifecycle:** objects must be `destroy()`ed explicitly. Every `fire…` method first copies its listener list and removes destroyed listeners.
- **Workarounds:** there are special cases such as "Texture3D rendering issue → `updatePanels()`". There are also redraw flags in 2D (`needs_update`, `needs_regen`, `section_changed`).
- This structure fits the open GitHub issues, nearly all of which are stale or missing redraws after an object is deleted, regenerated or changes visibility.

## 9. I/O framework

An `InterfaceIOType` (registered with `loadIOType`) ties together a **loader or writer**, an **options class** and a **dialog class**.

```
User picks a type and file ─► IODialogBox fills in IOOptions ─► FileLoader.loadObject(progress, options)
                                                                FileWriter.write(...)
```

- `FileLoader` has 29 direct subclasses and `FileWriter` has 22.
- Shape formats go through `InterfaceShapeLoader`:
  - `SurfaceFileLoader`: Mesh3D, Wavefront and Duff in core; FreeSurfer, FSL, Caret, GIFTI and MINC in neuro.
  - `VolumeFileLoader`: NIfTI and Vol in core; FSL, MINC, Interfile and WUNIL in neuro.
- Each format needs 3–6 small classes (loader, options, dialog, and the same again for writing). This explains much of the class count in `io/` (147 files in `io.domestic` alone).
- The whole workspace is saved as XML through the `XMLObject` methods (`WorkspaceWriter`).

## 10. Other subsystems

- **Pipelines** (`mgui.pipelines`): an `InterfacePipeline` is a sequence of `PipelineTask`s. Tasks are `PipelineProcessInstance`s of a `PipelineProcess` (`JavaProcess` or `NativeProcess`), and `PipelineFork` allows branching. Process definitions come from XML libraries in `pipeline_process_libraries/`. This is how external tools such as Camino and FSL are run.
- **Data sources** (`mgui.datasources`): JDBC-based. `DataSource` (1.2k lines) and `DataSourceDriver` support MySQL, PostgreSQL, ODBC and TinySQL, with `DataTable`, `DataQuery` and `DataRecordSet`. Shapes link to data through data links.
- **Dynamic models** (`mgui.models.dynamic`): `DynamicModel`, `DynamicModelEngine`, components, environment, sensors and `TimeStepListener`. They are the basis for the neuro models: neurons, compartments, synapses, cortical regions, and Kohonen and Perceptron networks.
- **Projects**: `InterfaceProject`, `ProjectDirectory` and `ProjectInstance` organise collections of subject datasets.
- **Neuro-specific** code includes Camino diffusion-MRI integration (`neuro.imaging`), a cortical thickness panel and dialog (1.5k and 1k lines), and a neuro mesh panel.
- **Videos**: `VideoTask` steps (set view, rotate view, change an attribute) are rendered into 3D animations.

## 11. Threading

Most work runs on the Swing event thread. Long operations report through `ProgressUpdater`, and Java3D renders on its own thread. Concurrency is ad hoc: core has 19 raw `new Thread(`, 10 `SwingWorker`, 17 `invokeLater` and 34 `synchronized`, and no executors.

## 12. Code health

- **Very large classes:**
  - `MeshFunctions`: 6.2k lines
  - `InterfaceVolumePanel`: 4.3k lines
  - `GeometryFunctions`: 3.8k lines
  - `InterfaceShape`: 2.7k lines
  - `InterfaceEnvironment`: 2.5k lines
  - `ShapeSet3DInt`, `InterfaceShapesPanel`, `Volume3DInt` and `InterfaceGraphicPanel`: 2k+ lines each
- **Clutter:** 26 `.bak*` files in core's source tree and 1 in neuro. They still use `ar.*`, an earlier package name for the project. Core also has 805 TODO, FIXME or workaround markers.
- **Third-party libraries, by number of files that import them:**
  - Java3D 1.7 (`org.jogamp.java3d`): ~380 files
  - vecmath: 389
  - SAX: 214
  - JUNG 2 (`edu.uci.ics`): 94
  - NOAA SGT plots: 50
  - Apache Commons: 45
  - Smaller users: JAI, OSP numerics, jep-lite, HDF5 (`ncsa.hdf`), POI, gson, jarchivelib and javagl-obj
- **Small bugs found while reading:**
  - `InterfaceSession.start(boolean show_gui)` ignores its argument.
  - The look-and-feel fallback has a duplicated `"java"` test, so one branch is dead.
  - `start()` and `start_no_gui()` are near-duplicates.

## 13. What this means for planning

These are not decisions, just facts about the code that will shape any plan:

1. **Geometry is the most separable layer.** `mgui.geometry` plus the `*Functions` classes are mostly plain data and algorithms. They are a natural first candidate for a standalone, testable library.
2. **Rendering is built into the model classes.** `Shape3DInt` owns its Java3D nodes and `Shape2DInt` draws itself. Replacing or upgrading Java3D, or separating the model from the view, touches every ShapeInt. This is the central refactor of any core overhaul.
3. **Static globals have to go before modularisation.** The 2,171 static calls into `InterfaceSession` and `InterfaceEnvironment` need a context or dependency-injection seam first. Logging alone (1,072 calls) could move to a standard logging API mechanically.
4. **The init-file registry is already a plugin system.** It could be mapped to `ServiceLoader` or a module system with little conceptual change, once the build is under Maven or Gradle.
5. **The event model is the likely root of the open rendering bugs.** It is synchronous and cyclic, with a manual `destroy()` lifecycle. That is worth bearing in mind before fixing those bugs one by one.
6. **Prerequisites for everything else:** a reproducible build (Maven or Gradle with the 38 jars resolved or vendored), a minimal test suite and removal of the backup files.

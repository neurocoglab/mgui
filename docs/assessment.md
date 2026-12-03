# Assessment: what needs refactoring and what is strong

Status: first pass, 2026-12-03. This builds on [architecture-notes.md](architecture-notes.md). The numbers come from scripted scans of mgui-core and mgui-neuro (see the table at the end).

## Most in need of refactoring

The order reflects **what blocks what**, not only how bad each part is.

### 1. Build and project setup (blocks everything else)
- There is no build tool. The projects compile only in a hand-configured Eclipse, with per-machine "user libraries" and JDK 1.8.0_202.
- Releases were assembled by hand, and 38 third-party jars are copied around in tarballs.
- There are no automated tests, so no change can currently be checked except by clicking through the GUI.
- The target is still Java 8.

**Direction:** a Maven or Gradle multi-module build, dependencies from Maven Central where possible, a current LTS Java, and continuous integration that at least compiles the code.

### 2. Global state
`InterfaceSession` and `InterfaceEnvironment` keep the whole application in static fields, and the code reaches into them 2,171 times. As a result:
- nothing can be tested in isolation
- running without a GUI is a copy-paste hack
- two sessions can't exist side by side

**Direction:** move logging to a standard logging API first (1,072 of the calls, a mechanical change). Then pass a session or context object explicitly, or look it up through one well-defined point.

### 3. Shapes do too much (model and view are tangled)
- `InterfaceShape` is 2,700 lines and implements 12 interfaces. It is at once data, attribute store, tree node, XML serializer, popup-menu provider and drag-and-drop source.
- `Shape3DInt` builds and owns its own Java3D objects, and `Shape2DInt` paints itself.
- In `mgui.interfaces.shapes`, 62% of files import Swing/AWT and 29% import Java3D.
- This is why changing the 3D library means touching every shape class.

**Direction:** separate *what a shape is* (geometry, attributes, per-vertex data) from *how it is drawn* (one renderer per window type) and *how it is edited* (UI). This is the central refactor of the overhaul.

### 4. The update and event system
- Change notifications travel synchronously through chains of listeners: attribute, then shape, then parent set, then shape model, then windows and tree nodes.
- The chains have cycles, so handlers carry "already responded" guards.
- Objects must be `destroy()`ed by hand, and every `fire…` method prunes dead listeners.
- Java3D keeps a *second* copy of the scene that must be kept in step with ModelGUI's own shape tree.
- The open GitHub issues are nearly all symptoms of this: stale or missing redraws after deletion, regeneration or visibility changes.

**Direction:** a single, simpler change-notification mechanism with batched redraws, and one source of truth for the scene.

### 5. File formats are tied to the GUI
- Each format consists of 3–6 classes: loader, options, Swing dialog, and the same again for writing.
- In `mgui.io.domestic`, 58% of files import Swing and 63% call the globals.
- Format readers therefore can't be used or tested without the application.

**Direction:** pure reader and writer classes (file in, data out) with no UI, plus options as plain data. Dialogs become a thin layer on top.

### 6. Very large classes
| Class | Lines |
|---|---|
| `MeshFunctions` | 6.2k |
| `InterfaceVolumePanel` | 4.3k |
| `GeometryFunctions` | 3.8k |
| `NeuroMeshFunctions` | 3.3k |
| `VolumeFunctions` | 3.1k |
| `InterfaceShape` | 2.7k |
| `InterfaceEnvironment` | 2.5k |

**Direction:** split them gradually, once tests are in place. This is low risk but not urgent.

### 7. Ageing dependencies
- **No longer developed:** JUNG 2 (graphs), the NOAA SGT plotting toolkit, and JAI (Java Advanced Imaging, discontinued).
- **Old versions:** two versions of Apache Commons Math (1.2 and 3.2), plus jep-lite, Open Source Physics numerics, Foxtrot, the NimROD look-and-feel and the old `ncsa.hdf` HDF5 bindings.
- The 3D stack (Java3D 1.7 on JOGL) is current but in maintenance mode (see [3d-options.md](3d-options.md)).

**Direction:** replace these one by one, behind the refactors above. Candidates: JGraphT or JUNG 3 for graphs, a maintained plotting library, Commons Math 3 or Hipparchus, and FlatLaf for the look-and-feel.

### 8. Persistence (lower priority)
236 classes write and read themselves as XML through hand-written SAX callbacks. This works, but it is fragile and spread across the whole code base. Revisit it after the model and view are separated, perhaps as a separate serialization layer.

### Not on the list: Swing
Swing is still part of the JDK and still maintained, and a modern look-and-feel (FlatLaf) makes it look current. Moving the UI to JavaFX would be a very large job with little gain. **Recommendation: keep Swing.** Refactor the large panels, not the toolkit.

## Strong parts worth keeping

1. **Breadth of domain functionality.** There are readers and writers for FreeSurfer, FSL, GIFTI, NIfTI, MINC, Caret, TrackVis, Camino, Interfile and WUNIL, and more. The app also supports per-vertex data with colour and name maps, graphs and networks, sections, projects and pipelines. Years of domain work sit in here.
2. **Linked 2D and 3D views through sections.** Showing a 3D model as a stack of 2D slices, each computed from the 3D shapes, is an unusual and genuinely useful feature, and the design behind it is sound.
3. **The geometry and algorithms layer.**
   - `mgui.geometry` has 0% Swing imports, and 42 of its files use only vecmath while 4 touch Java3D.
   - Its ties to the rest of the code are mostly logging, progress reporting and XML helpers, all easy to cut.
   - It is also the best-documented part: about 9–20 javadoc blocks per file in `geometry.util`, `.volume` and `.mesh`.
   - It is the natural first candidate for a standalone, tested library.
4. **Clean layering between core and neuro.** No core class imports anything from neuro, which is a good basis for proper modules.
5. **An extension mechanism already exists.** Window types, panels, file formats, plots and tools are registered by name in the init file. The idea maps directly onto Java's standard plugin mechanism (`ServiceLoader`) once there is a build.
6. **Consistent conventions.**
   - The same base types appear everywhere (`InterfaceObject`, attributes, `XMLObject`).
   - Naming patterns are predictable (`…Loader`, `…Options`, `…DialogBox`, `…Int`).
   - This regularity means many refactors can be systematic, even partly automated, rather than case by case.
7. **The attribute system as a concept.** Named, typed properties that any object exposes and a generic dialog can edit, with inheritance through shape sets. This is a good idea worth keeping, perhaps re-implemented more simply.
8. **The pipeline framework.** Defining external tools (FSL, Camino and others) as XML process libraries and chaining them is still relevant for neuroimaging work.
9. **Self-contained model code.** `mgui.models.dynamic` and `mgui.neuro.components` use no Swing and almost no globals. Whether they are still wanted is a separate question (see [plan.md](plan.md)).

## Evidence: coupling by area

Each column gives the share of files in that area that import Swing/AWT, import Java3D, or call `InterfaceSession`/`InterfaceEnvironment`. "Doc/file" is the number of javadoc blocks per file.

| Area | Files | k lines | Swing | Java3D | Globals | Doc/file |
|---|---|---|---|---|---|---|
| interfaces.shapes | 132 | 52.0 | 62% | 29% | 32% | 5.4 |
| io.domestic | 151 | 24.0 | 58% | 0% | 63% | 1.3 |
| io.foreign | 82 | 13.1 | 31% | 2% | 37% | 1.0 |
| interfaces.graphics | 50 | 12.1 | 38% | 12% | 28% | 2.5 |
| interfaces.tools | 62 | 7.3 | 58% | 14% | 43% | 0.9 |
| geometry (base) | 30 | 6.6 | 0% | 3% | 16% | 5.2 |
| geometry.mesh | 16 | 9.6 | 12% | 6% | 31% | 8.7 |
| geometry.util | 9 | 5.0 | 22% | 11% | 11% | 20.7 |
| datasources | 20 | 5.9 | 35% | 0% | 45% | 5.5 |
| pipelines | 21 | 5.0 | 42% | 0% | 42% | 4.0 |
| models.dynamic | 23 | 1.2 | 0% | 0% | 4% | 0.9 |
| neuro.components | 61 | 5.2 | 1% | 0% | 0% | 0.8 |

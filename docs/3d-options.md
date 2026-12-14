# 3D graphics: should ModelGUI change its 3D library?

Status: draft for discussion, 2026-12-03. This is not a decision. Release facts were checked on the web on that date (see Sources).

## Short answer

- **Yes, eventually.** Java3D still works and was updated recently. But only a few volunteers keep it alive, its design dates from the late 1990s, and some open ModelGUI bugs trace back to it.
- **Not first.** Every shape class builds its own Java3D objects, so switching now means rewriting all of them at once. The first step is a clean boundary between *shapes* and *drawing* (see [assessment.md](assessment.md), item 3). Once that boundary exists, swapping the 3D library is a contained job, and the choice can rest on a small prototype rather than on guesswork.
- **Meanwhile:** move to Java3D 1.7.2 on JOGL 2.6.0, both on Maven Central, so the current code runs on modern Java.

## What ModelGUI needs from a 3D library

- Triangle meshes with per-vertex colours (data mapped through colour maps) and transparency
- Lines, polylines and points: sections, graphs, vectors, vertex markers
- Volumes: textured slices at least, ideally true volume rendering
- Clipping planes
- Picking: clicking on a shape or a vertex
- **Several 3D windows side by side inside a Swing window**
- Off-screen snapshots and video frames
- Text labels and axes
- Windows, macOS (including Apple Silicon) and Linux

## A few terms

- **Binding:** a thin Java layer for calling the graphics card's own interface (OpenGL or Vulkan). You get full control but write everything yourself.
- **Scene graph:** a library that keeps a tree of objects (meshes, lights, camera) and draws them for you. Java3D is one.
- **Shader:** a small program that runs on the graphics card and decides how things look. All modern graphics is built on shaders.
- **OpenGL and Vulkan** are the two cross-platform graphics-card interfaces.
  - OpenGL is older and simpler. On macOS it is frozen at version 4.1; it still works but gets no new features.
  - Vulkan is newer and more complex. On macOS it runs through a translation layer called MoltenVK.

## The options

### 1. Stay on Java3D (1.7.2, running on JOGL 2.6)
What ModelGUI uses today.
- **Good:**
  - No rewrite at all.
  - Version 1.7.2 was updated so it runs on newer Java versions, and it is on Maven Central.
  - The JOGL 2.6.0 underneath (August 2025) supports Apple Silicon.
- **Bad:**
  - It is in maintenance mode: fixes to keep it running, no new features, and very few people involved.
  - It keeps its own copy of the scene, which must be kept in step with ModelGUI's shape tree. That is a source of update bugs.
  - Transparency and 3D textures are weak spots, which matches the open issues about screen-door transparency and disappearing volumes.
  - If JOGL stops, Java3D stops.

### 2. JOGL directly (write a slim renderer on OpenGL)
JOGL is the layer underneath Java3D today. ModelGUI would call it directly and draw its own shape tree.
- **Good:**
  - It is already a dependency.
  - It has the best Swing story of all the options: its panels drop into normal Swing layouts, and several windows can share data on the graphics card.
  - Modern shaders give full control over transparency, colour mapping and volumes.
  - **ModelGUI already has its own scene tree** (shape models and shape sets), so no second scene graph needs to be kept in sync. The renderer just draws what is there.
- **Bad:**
  - You write the renderer yourself: buffers, shaders, camera, picking, transparency and volume rendering. That is probably the biggest single work item of the overhaul, though the current code shows which features are needed.
  - JogAmp depends heavily on one lead developer, which is a continuity risk.
  - OpenGL on macOS gets no new features.

### 3. LWJGL 3 (OpenGL or Vulkan from Java)
The most widely used low-level graphics binding for Java. Minecraft, libGDX and jMonkeyEngine are built on it.
- **Good:**
  - Large user base and frequent releases (3.4.x in 2026).
  - Supports both OpenGL and Vulkan.
  - The "slim own renderer" approach is the same as in option 2. Plain OpenGL code could even be written so it runs on either binding.
- **Bad:**
  - The renderer work is the same as in option 2.
  - Embedding in Swing is not part of LWJGL itself. It relies on a community add-on (lwjgl3-awt) that has no formal releases.
  - LWJGL is designed around owning a window, not living inside a Swing panel.

### 4. jMonkeyEngine 3
An open-source **game engine** on top of LWJGL, with its own scene graph, materials, shaders and picking.
- **Good:**
  - Lots of ready-made machinery.
  - An active project: 3.8 in May 2025 and 3.9 in January 2026, with Vulkan planned for a future 4.0.
- **Bad:**
  - Being a game engine, it wants to own the main loop and the window. Embedding in Swing is possible but a side path, and it can slow down when Swing updates often.
  - Several 3D windows in one application is awkward, because each canvas is essentially its own engine.
  - The scientific features (volumes, colour-mapped data, sections) would still have to be built.
  - Its scene graph would again duplicate ModelGUI's shape tree.

### 5. JavaFX 3D
The 3D part of JavaFX (OpenJFX), Java's other UI toolkit.
- **Good:**
  - Well maintained and simple to use, with picking built in.
  - It has a new Metal backend on macOS (JavaFX 25).
  - It can be embedded in Swing.
- **Bad:**
  - Its 3D is basic: triangle meshes only, with no real lines or points.
  - There are no custom shaders in the official API, and only a few lights.
  - There are no 3D textures, so **no volume rendering**.
  - Mixing JavaFX into Swing means coordinating two UI threads.
  - It would cover the easy parts of ModelGUI and none of the hard ones.

### 6. VTK (the Visualization Toolkit), through its Java bindings
Kitware's C++ toolkit, the engine behind 3D Slicer and ParaView, and the standard for scientific 3D visualization.
- **Good:**
  - Nearly everything ModelGUI needs is built in and well tested: meshes with data colouring, volume rendering, clipping, isosurfaces, picking and many file formats.
  - It renders inside Swing through JOGL, and that integration was improved alongside JOGL 2.6 in 2025.
  - It is a large, long-lived project.
- **Bad:**
  - It is a large native C++ library, so platform-specific native files have to ship with ModelGUI.
  - The Java packages on Maven Central are reported to be incomplete. Forum posts describe load failures on Windows and having to build VTK yourself.
  - Java is a minority use of VTK, so fewer people find and fix Java-specific problems.
  - Errors that cross the Java/C++ boundary are harder to debug.
  - Its way of working (pipelines of filters) would reshape ModelGUI's drawing code rather than slot in.

### 7. scenery (the engine behind sciview in Fiji/ImageJ)
A scene graph for scientific visualization on the JVM, written in Kotlin, with Vulkan and OpenGL renderers.
- **Good:**
  - Built for science: large out-of-core volume rendering, meshes and VR.
  - It runs on the JVM, so Java can call it.
- **Bad:**
  - A small academic team maintains it. The latest release I could confirm is 0.11.2 from April 2024.
  - It is Kotlin-first, with a heavier set of dependencies.
  - Swing embedding is not its main use.

### Also worth knowing
- **Jzy3d** draws 3D charts (surfaces, scatter plots) on JOGL. It is not a main viewer. ModelGUI's own plotting is to draw 3D plots in its 3D windows (decided 2026-12-14), so Jzy3d is at most a reference. Its last release I found is 2.2 (2022).
- **Outside Java: a web viewer.** Drawing could happen with WebGL/WebGPU in an embedded browser, or the front end could become a local web app. NiiVue, for example, is a WebGL neuroimaging viewer that already reads many of the same formats. The web has the most active graphics ecosystem, but this means two languages and a different architecture. It is a strategic choice, not a library swap, and is listed only for completeness.

## Side by side

| | Rewrite effort | Science features included | Several 3D windows in Swing | Maintenance outlook | Installing and packaging |
|---|---|---|---|---|---|
| 1. Java3D | none | some | yes | weak (maintenance only) | easy |
| 2. JOGL, own renderer | large | none (built to fit) | **yes, best** | fair (small team) | easy |
| 3. LWJGL, own renderer | large | none (built to fit) | via add-on | **strong** | easy |
| 4. jMonkeyEngine | large | some (game-oriented) | awkward | good | easy |
| 5. JavaFX 3D | medium | few (no volumes or lines) | via bridge | good | easy |
| 6. VTK | large (different model) | **most** | yes (via JOGL) | good for C++, weaker for Java | **hard** (native files) |
| 7. scenery | large | many (volumes) | unclear | uncertain | moderate |

## Recommendation (draft)

1. **Now:** upgrade to Java3D 1.7.2 and JOGL 2.6.0 to get running on modern Java. Write no new 3D code.
2. **During the overhaul:** define a small internal *renderer interface* between shapes and drawing, and implement it first by wrapping Java3D. This is worth doing whichever library wins.
3. **Then, a short prototype with two finalists.** Each should draw a colour-mapped cortical mesh, a volume slice and a polyline, in two Swing windows at once.
   - **(a) A slim renderer on OpenGL through JOGL. This is my current favourite.**
     - It fits Swing best.
     - It draws ModelGUI's own shape tree, with no second scene graph to keep in sync.
     - If it is written as plain OpenGL, LWJGL stays available as a fallback should JogAmp falter.
   - **(b) VTK.** If the prototype shows that packaging is manageable, its ready-made features could save a lot of work.
4. **Not recommended as the main viewer:**
   - JavaFX 3D lacks volumes and lines.
   - jMonkeyEngine's game-engine model makes several windows awkward.
   - scenery's maintenance outlook is uncertain.

## Sources

- Java3D 1.7.2 on Maven Central: [central.sonatype.com/artifact/org.jogamp.java3d/java3d-core](https://central.sonatype.com/artifact/org.jogamp.java3d/java3d-core) and [forum.jogamp.org: Java3D released on Maven Central](https://forum.jogamp.org/Java3D-released-on-Maven-Central-tp4044018.html)
- JOGL 2.6.0 (August 2025): [Wikipedia: Java OpenGL](https://en.wikipedia.org/wiki/Java_OpenGL), [JogAmp bug 1512: 2.6.0 Release](https://jogamp.org/bugzilla/show_bug.cgi?id=1512), [jausoft.com blog: Improved JOGL integration in VTK](https://jausoft.com/blog/2025/09/)
- LWJGL 3.4.x: [Wikipedia: LWJGL](https://en.wikipedia.org/wiki/LWJGL), [LWJGL releases](https://github.com/lwjgl/lwjgl3/releases), [lwjgl3-awt](https://github.stncp.dns-dynamic.net/LWJGLX/lwjgl3-awt)
- jMonkeyEngine: [3.8.0 announcement](https://opencollective.com/jmonkeyengine/updates/jmonkeyengine-3-8-0-stable-has-been-released1), [3.9.0 announcement](https://opencollective.com/jmonkeyengine/updates/jmonkeyengine-3-9-0-stable-released1), [jME canvas in Swing](https://wiki.jmonkeyengine.org/docs/3.4/tutorials/how-to/java/swing_canvas.html)
- JavaFX: [JavaFX 25 release notes](https://docs.oracle.com/en/java/java-components/javafx/25/release-notes/javafx-release-notes.pdf), [JFXShader (third-party shaders)](https://github.com/Teragam/JFXShader)
- VTK Java: [VTK 9.1 as a Maven dependency](https://discourse.vtk.org/t/vtk-9-1-available-as-maven-dependency/9371), [Loading VTK in Java fails](https://discourse.vtk.org/t/loading-vtk-in-java-fails/15467), [VTK + Java + Mac + Swing](https://discourse.vtk.org/t/vtk-java-mac-swing/2794)
- scenery and sciview: [imagej.net: scenery](https://imagej.net/libs/scenery), [scenery 0.11.2 on Zenodo](https://zenodo.org/records/1292006/latest), [scenery paper (arXiv)](https://arxiv.org/abs/1906.06726v3)
- Jzy3d: [jzy3d-api](https://www.github.com/jzy3d/jzy3d-api), [2.2 announcement](https://groups.google.com/g/jzy3d/c/GmfcxtNyptY)

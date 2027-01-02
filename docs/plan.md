# Revision plan (living document)

Status: 2026-12-08. The phase 0–1 decisions are confirmed. Phase 0 is done: the repository is public, with its security features on, and the old repositories are archived. Details are in [plan-phase-0-1.md](plan-phase-0-1.md).

The action items, their status and the timetable are in the [tracker](tracker/index.html), online at https://neurocoglab.github.io/mgui/tracker/ (see [Timetable](#timetable)).

The repository is `Documents\java\mgui`, outside OneDrive. Its GitHub copy is [neurocoglab/mgui](https://github.com/neurocoglab/mgui), public since 2026-12-08. Engineering concepts are explained as they come up, in [concepts.md](concepts.md).

## Aim
Gradually revive and reorganize ModelGUI, then overhaul the core code and return to active development.

## Direction (draft phases)
Each phase leaves a working application behind it.

0. **Housekeeping.**
   - Set up one base folder (this one) and a decision on the repository layout.
   - Commit the pending local fixes and remove the `.bak` files.
   - Absorb mgui-minc into mgui-neuro's MINC package.
   - Review `mgui-security` ([security.md](security.md)).
1. **Build and run.**
   - ~~Create a Maven multi-module build with a current LTS OpenJDK (D3; why Maven: [concepts.md](concepts.md#maven-not-gradle)).~~ Done on 2026-12-15.
   - ~~Take Java3D 1.7.2 and JOGL 2.6.0 from Maven Central.~~ Done on 2026-12-15, with the build.
   - Make the application start and run on Windows, macOS and Linux.
   - ~~Add continuous integration that compiles the code.~~ Done on 2027-01-01: every pull request is built and tested on Windows, macOS and Linux, with JDK 21 and 25.
   - Keep the database data sources, but replace their password code, `mgui-security`, which the build can't use (decided 2026-12-15, reversing 2026-12-03: [data-sources.md](data-sources.md#why-they-stay)). The password code was replaced on 2026-12-15.
   - ~~Remove the Camino integration, which 1.0.32 can't reach (decided 2026-12-14).~~ Done on 2026-12-14.
   - ~~Remove SGT and its two plot types, whose licence doesn't fit the GPL (decided 2026-12-14).~~ Done on 2026-12-14.
   - ~~Upgrade POI before the first release, which removes dom4j, whose licence may not fit the GPL (2-22, decided 2027-01-01).~~ Done on 2027-01-01: POI 6.0.1, with Commons Compress 1.28.0 and Commons IO 2.22.0.
   - ~~Fix `.smodz` saving on Windows before the first release, since the CHANGELOG lists it as added (2-24, decided 2027-01-01).~~ Done on 2027-01-01.
   - ~~Import the JUNG fork (neurocoglab/jung) as a module.~~ Done in phase 0.
   - Replace the 3D convex-hull code with ModelGUI's own, before the first release (decided 2026-12-16). Its author's terms don't cover distribution ([THIRD-PARTY.md](../THIRD-PARTY.md#open-licence-questions)), and three of its four methods are wrong. Tests against an independent implementation (SciPy's Qhull) come first. A behaviour change in phase 1, like SGT's removal, because of the licence. What was found wrong, on 2026-12-03:
     - `ConvexHullFunctions.getFacesToMesh` keeps triangles that the algorithms deleted along the way (the demo kept them for its animation). Keeping only the triangles never deleted makes incremental match Qhull exactly.
     - Divide-and-conquer returns part of its result in nested lists, which `getFacesToMesh` skips.
     - QuickHull's surviving triangles form a closed hull, but through only 21 of the 44 hull points. The algorithm itself is wrong.
2. **Safety net.**
   - Write tests for the geometry algorithms and the file readers, using sample data files.
   - Separate the cortical networks from the dynamic-model simulations, then remove the simulations, and with them the 4 files of Open Source Physics' ODE solver (decided 2026-12-14). The code is an unfinished prototype; simulations themselves stay an aim, designed anew after phase 4 (2026-12-17, [simulations.md](simulations.md)).
   - Deal with the alerts code scanning raised that phase 1 leaves: at first, 35 narrowing conversions ([github.md](github.md#code-scanning-on-since-2026-12-15)).
   - Fix the compiler warnings that can break on a future JDK, 230 of 3,509, then make them errors ([concepts.md](concepts.md#compiler-warnings-report-them-now-fail-on-them-later)).
   - Early in the phase, upgrade Gson, the last library Dependabot raised an alert on ([github.md](github.md#dependabot)). POI, Commons Compress and Commons IO moved before the first release (2027-01-01).
   - Straight after the test setup, the first new feature: CSV and Excel files as data sources, for reading and writing, through an in-memory HSQLDB database (decided 2026-12-15; [data-sources.md](data-sources.md#csv-and-excel-files-decided-2026-12-15)).
   - ~~Start with the convex hull, which has known bugs: on 200 random points, only GiftWrap matches SciPy's Qhull.~~ Moved to phase 1 on 2026-12-16, as a replacement.
   - Add a smoke test that the application starts.
3. **Decouple.**
   - Move logging to a standard API.
   - Replace the static globals with an explicit context.
   - Let each module register its own file types and panels (Java's `ServiceLoader`), so the init file no longer lists neuro's classes.
   - Split file readers and writers from their dialogs.
4. **Separate model and view.**
   - Introduce a renderer interface, implemented first by wrapping Java3D.
   - Simplify the event and update model.
   - This phase is where the open rendering bugs should be fixed.
5. **New 3D backend.**
   - Prototype the finalists (see [3d-options.md](3d-options.md)), decide, then migrate one window type at a time.
6. **Modernize and develop.**
   - Replace the ageing dependencies and refresh the UI (FlatLaf).
   - Then build new features: see [Features under consideration](#features-under-consideration).

## Features under consideration
Noted on 2026-12-08. Plotting goes ahead (decided 2026-12-14), not yet scheduled. Simulations on spatial models are an aim (decided 2026-12-17), after phase 4. CSV and Excel data sources go ahead in phase 2 (decided 2026-12-15). Several could be plugins, so that users can put together their own configuration.
- **Command-line utilities**, for work without the GUI.
- **Web functionality:** fetch and push data, atlases and other assets, and read remote streams.
- **Pipeline and project support.** Core's `mgui.pipelines` is a starting point.
- **Plugins** for custom configurations. They build on phase 3, where each module registers its own parts through `ServiceLoader`.
- **VolumeViewer:** a simplified neuroimage viewer, already written on mgui-core, with mgui as its framework.
  - Proposed: bring it into this repository as a module before phase 3. Then every change to core has to keep it compiling, as [D1](plan-phase-0-1.md#decisions-to-confirm-before-starting) does for neuro ([concepts.md](concepts.md#one-repository-for-several-modules-a-monorepo)).
  - **Its source is missing** (2026-12-08): it isn't in any repository, on GitHub, or in the old working copies. The maintainer is checking an external drive.
  - Fallback: the 1.0.32 release has it compiled, in `mgui-core-neuro-1.0.31.jar`: 172 classes in `mgui.interfaces.volumeviewer`, built on 2020-11-10 for Java 8. They keep their line numbers and variable names, so decompiling them would recover readable code, though not its comments.
  - What the classes show: a 2D Swing viewer that uses core only. It uses neither neuro nor Java 3D, so it doesn't depend on the 1.4 spike. It already fetches data from NeuroVault and ANIMA, which the web functionality could build on. Those clients use plain `http://` and `org.json`, and no jar in the 1.0.32 bundle provides `org.json`, so they probably failed there. ANIMA has since moved to a new domain, so its addresses in the code need updating.
- **Plotting, as ModelGUI's own code** (decided 2026-12-14). One plot model, drawn in dedicated plot windows, on 2D sections and in 3D windows. It works with ModelGUI's variables, attributes, colour maps and selection, so that, for example, points selected in a scatter plot can light up on a surface. It replaces the SGT plots removed in phase 1, and is meant to become a central part of ModelGUI.
  - It builds on the plot framework that phase 1 kept: `InterfacePlot`, the Plot window's class, the data sources, and `mgui.interfaces.plots.mgui`, whose `PlotMap2D` already maps data units to a 2D window's coordinates.
  - The generic parts, such as choosing axis ticks, number formats, legends and SVG or PDF export, can be borrowed from other plotting libraries: as algorithms, or as libraries whose licences fit ([concepts.md](concepts.md#build-or-borrow)).
  - Stages: a design note before phase 4's renderer interface, so that it allows for plot renderers; the plot model and a Java 2D renderer, for plot windows and 2D sections, any time after phase 2; the 3D renderer after phase 5 chooses the backend.
  - Why not a charting library such as JFreeChart: it would serve plot windows well, but it can't place a plot in a section's own coordinates, nor in a 3D scene.
- **Tables of data.** The database data sources stay (decided 2026-12-15).
  - **CSV and Excel files go ahead** as data sources, for reading and writing (decided 2026-12-15), in phase 2 ([data-sources.md](data-sources.md#csv-and-excel-files-decided-2026-12-15)). An in-memory HSQLDB database holds their tables while they are open, and saving writes them back. It also gives a local database without a server.
  - Linking vertex data to tables could feed the plotting above.
- **Simulations on spatial models: an aim** (decided 2026-12-17). Spatial models built in ModelGUI as the basis for (bio)physical simulations, with the results shown on the models: for example diffusion on a cortical surface, or networks of brain regions with delays from distances. A new layer after phase 4; heavy physics can go to established simulators through pipelines ([simulations.md](simulations.md)).
- **Better node shapes** (noted 2026-12-17). The shapes that mark points and graph nodes in 2D views come from `node_shapes/default.shapes`: a circle, a square and two crosses. They could be better designed, or drawn from an open set of markers. The file already takes SVG-like paths, so markers drawn in SVG could be converted.
- **Perceptually uniform colour maps** (noted 2026-12-17), such as matplotlib's viridis family, Peter Kovesi's CET maps or Fabio Crameri's Scientific colour maps, with their licences checked first.
  - ColorBrewer's schemes, ten of ModelGUI's maps since 2024, are designed for perception, but ModelGUI keeps only 2 to 8 of each scheme's colours, and its continuous maps blend between them in RGB. Taking each scheme's full set of colours would follow them more closely.

What they mean for the plan:
- **The build:** they add modules and libraries, but no custom build logic, so Maven still fits (D3, reconfirmed: see [concepts.md](concepts.md#maven-not-gradle)). Reconsider at phase 6 if installers for several applications turn out clumsy.
- **Phases 3 and 4** make core usable as a framework, by VolumeViewer and by plugins. Their designs should allow for both.
  - They should also allow for simulations: models that step through time, and results that are data over time ([simulations.md](simulations.md#when)).
- **Phase 4's renderer interface** should allow for plot renderers, in 2D and 3D windows.
- **Web functionality** will handle logins and tokens, so it follows the principles in [security.md](security.md#principles-for-modelguis-security).
  - It also makes network data one of ModelGUI's main inputs. Code scanning treats that data as untrusted, so its alerts on the new code matter, and its threat model should be checked again then ([github.md](github.md#code-scanning-on-since-2026-12-15)).

## Timetable
Suggested 2026-12-08. The action items, their status, dependencies and estimates are in the [tracker](tracker/index.html). It is online at https://neurocoglab.github.io/mgui/tracker/, or open `docs/tracker/index.html` from a clone in a browser. It projects the dates below from the estimates, and shows when the projection drifts from the targets.

**Assumptions.**
- Work happens on 1 to 2 days a week. The targets assume 1.5.
- Each task has an estimate in working days, including review. Every estimate gets a 25% buffer, because estimates of software work are usually too low.
- Less time from 7 to 18 December 2026. No time over Christmas and New Year, or for three weeks each summer (a guess).
- One task at a time, in dependency order. The riskiest step, starting the app on JDK 21 (the 1.4 spike), comes as early as it can.

**Work left** on 2027-01-01, in days before the buffer: phase 0 under 1, phase 1 about 7, phase 2 about 19 (with CSV and Excel data sources), phase 3 19, phase 4 23, phase 5 about 28, phase 6 15 plus new features. About 112 in all. The tracker has the current figures.

| Milestone | Target (1.5 days a week) | At 2 days a week | At 1 day a week |
|---|---|---|---|
| M0 The repository is public, with secret scanning on | Reached 8 Dec 2026 | | |
| M1 It builds with Maven from a clean clone | Mar 2027 | Feb 2027 | Apr 2027 |
| M2 It runs on Windows with one command | Apr 2027 | Mar 2027 | May 2027 |
| M3 Phase 1 done: the 2.0.0-alpha.1 pre-release | May 2027 | Apr 2027 | Jul 2027 |
| M4 Phase 2 done: the safety net | Aug 2027 | Jun 2027 | Nov 2027 |
| M5 Phase 3 done: decoupled | Dec 2027 | Sep 2027 | May 2028 |
| M6 Phase 4 done: model and view separated | May 2028 | Jan 2028 | Feb 2029 |
| M7 Phase 5 done: the new 3D backend | Nov 2028 | May 2028 | Nov 2029 |

Phase 6's planned part (the dependencies, FlatLaf, the installers) ends about March 2029 at 1.5 days a week.

**What the numbers say.**
- The pace matters most. Between 1 and 2 days a week, phase 1 moves by three months and phase 5 by eighteen.
- Phase 1 is the best estimated: its tasks are small and known. Phases 3 to 5 are rough: each is estimated again when it gets a detailed plan, as phases 0 and 1 did.
- Estimates get checked against what tasks actually take: record `spent` on each finished task in the tracker. After a few tasks the tracker shows the ratio, which is a better buffer than a guess.

## Open decisions
- [x] **Phases 0–1:** decisions D1–D7 were confirmed as recommended on 2026-12-03 ([plan-phase-0-1.md](plan-phase-0-1.md#decisions-to-confirm-before-starting)).
- [x] **mgui-security source:** found inside the jar. Phase 1.2a replaced it on 2026-12-15, as the data sources stay, and its problems are moot: it was experimental ([security.md](security.md#the-problems-are-moot-2026-12-08)).
- [x] **jung-fork-2.3.2:** the source is [neurocoglab/jung](https://github.com/neurocoglab/jung). It will be imported as a module (phase 1.2).
- [x] **mgui-exec:** kept as the thin application module on top of core and neuro, rather than absorbed into core (2026-12-03). See [1.3](plan-phase-0-1.md#13-modules-and-build-files) and [concepts.md](concepts.md).
- [x] **Scope:** which subsystems are still wanted? Decided on 2026-12-14:
  - **Data sources (JDBC databases): kept** (2026-12-15). Dropped on 2026-12-03, but the main reason, `mgui-security`'s published keys, was moot from 2026-12-08, and users would lose working features. Phase 1.2a replaces only their password code ([data-sources.md](data-sources.md#why-they-stay)).
  - **Camino integration: dropped** in phase 1. Its panel is commented out in all three init files, so 1.0.32 can't reach it, and `camino.jar` (14 MB) need not be vendored. It could return as a plugin (phase 3). **Removed** on 2026-12-14, with its pipeline library, which listed Camino's programs but couldn't run them: 1.0.32 didn't include `camino.jar`.
  - **Videos: kept.** They are reachable, and write PNG frames with Java's own image library.
  - **Dynamic models and neuron components: the simulations go in phase 2.** Nothing opens the model panel, so simulations can't be run from the app. Reconsidered on 2026-12-17: the code is an unfinished prototype, which fails on its first time step, so it still goes; but simulations on spatial models stay an aim, designed anew after phase 4 ([simulations.md](simulations.md)). But the cortical network loader and the network graphs are built on these classes, so they stay through phase 1. Phase 2 separates what the networks use, then removes the simulation code, and Open Source Physics with it.
  - the geology panel (already gone)
- [ ] **Require two-factor authentication in neurocoglab?** **Postponed** on 2026-12-08. It protects every repository in the organisation. But GitHub removes members who haven't set it up, so the 8 other members should be warned first. See [github.md](github.md).
- [ ] **Which considered features go ahead**, in which phase, and which as plugins? Decide before phase 3 designs how modules register their parts (3-3). See [Features under consideration](#features-under-consideration).
  - Plotting goes ahead, as ModelGUI's own code (decided 2026-12-14). Its phase is open.
  - Simulations on spatial models are an aim, as a new layer after phase 4 (decided 2026-12-17, [simulations.md](simulations.md)).
  - The database data sources stay, and CSV and Excel files become data sources in phase 2, through HSQLDB (both decided 2026-12-15).
- [ ] **Bring VolumeViewer into this repository as a module, before phase 3?** Proposed: yes. Its source is missing; the compiled classes in 1.0.32 are the fallback.
- [ ] **Where do the files of `resources.modelgui.org` go?**
  - **Its host is settled** (2026-12-09): the maintainer's own server, from a folder of its own, over HTTPS with a Let's Encrypt certificate. Old addresses keep their paths, and HTTP redirects to HTTPS.
  - In place: the old release archives, in `release-latest/`. The search for the rest was closed as is on 2026-12-14, and can be revisited: the Javadoc and the sample data weren't found. The build will make the Javadoc (1.3-6).
  - From the wiki's links, it held:
    - the Javadoc
    - the latest release (`release-latest/`) and the sample data (`mgui-sample-data-1.0.1.zip`)
    - the wiki's logo, screenshots and tutorial images, about 50
  - The program itself doesn't use the subdomain. The Internet Archive has only the logo, so the files have to come from the maintainer's own copy.
  - Proposed:
    - **Releases:** GitHub Releases (1.6-2). Their `releases/latest` address always points to the newest one.
    - **Sample data:** an asset of a GitHub release, which keeps it out of the git history.
    - **Javadoc:** this repository's GitHub Pages, published by CI once the build makes it (1.3-6).
    - **The subdomain** links to them, wherever they live, and keeps the old paths working ([concepts.md](concepts.md#keep-old-addresses-working)). It could also become the stable address for what the planned web functionality fetches, such as atlases.
- [ ] **The wiki** (`www.modelgui.org`) is old, and the maintainer will retire it soon. Its broken images don't need fixing.
- [x] **SGT's licence** (found 2026-12-14): add a permission to ModelGUI's licence for combining it with SGT, or replace SGT? Its terms allow redistribution, but add conditions the GPL doesn't have ([THIRD-PARTY.md](../THIRD-PARTY.md#resolved-licence-questions)).
  - **Decided** on 2026-12-14: remove SGT and its two plot types now, and write ModelGUI's own plotting code later, as a feature ([Features under consideration](#features-under-consideration)). Plotting is little used today, but should become central, with control over how plots are organised and drawn.
  - **Done** the same day (1.2-13).
- [ ] **3D library:** decide after phase 4, through a prototype (see [3d-options.md](3d-options.md)).
- [x] **Assets found only in the 1.0.32 bundle** (`OneDrive\java\bin\mgui-1.0.32`). Should they be committed to `mgui-exec`? **Decided** on 2026-12-17 (the maintainer): yes, in `mgui-exec`, the one place for the runtime assets. **Done** the same day.
  - `node_shapes/default.shapes` (2015): it centres the `cross` shape on 0,0, and adds `cross2`. The repository's file (2020) has the off-centre cross.
  - `cmaps/regional_map.cmap` (2013) and `cmaps/seeds.cmap` (2015).
  - The bundle also has `data/` and `atlases/`, which are sample data and stay outside the repository.
- [x] **The pipeline libraries' broken entries** (found 2026-12-14, both older than the revision). **Decided** on 2026-12-14: remove them, and remove `minc-tools.proclib`. **Done** the same day (1.4-6).
  - The libraries in `mgui-exec/pipeline_process_libraries` are loaded at startup. Their files listed 95 processes; on Windows, the Pipelines panel showed 84 of them.
  - **40 of the 42 Java processes can't run.** They name classes that aren't in this repository or its history, the 1.0.32 jar, the old working copies and archives (including `mgui-minc.jar` from the 1.0.31 libraries), or the organisation's other repositories:
    - `minc.MincFunctions` (24 processes), `mgui.command.CivetFunctions` (6), `mgui.command.MguiFunctions` (3) and `fsl.FslFunctions` (3)
    - `mgui.command.ImagingFunctions`, `ShapeFunctions`, `StatisticsFunctions` and `mgui.command.neuro.MguiNeuroFunctions` (1 each)
    - Only `image.convert-raw-to-png` and `tests.timed-test` work.
  - **Two files declare the library `minc-tools`.** `civet-tools.proclib` holds the 8 processes of `minc-tools.proclib`, identical, plus `mincaverage`, `minccalc` and `mincconvert`.
    - The library loaded last replaces the other, and they load in the order the system lists the files ([concepts.md](concepts.md#dont-depend-on-the-order-of-a-directory-listing)).
    - On Windows, `minc-tools.proclib` comes last, so those 3 processes are missing. No saved pipeline in the repository or the 1.0.32 bundle uses them.
  - The other 53 processes run outside programs (FSL, MINC, FreeSurfer and Unix tools). They weren't checked: that needs the programs installed.
  - Options for the 40: restore the classes, if their source turns up; remove the entries in phase 1, as was done for Camino, since a list entry goes, not a working feature; or leave them until the pipeline feature is decided (phase 3).
  - Proposed: restore them if the source exists; otherwise remove them. Remove `minc-tools.proclib`, so that `civet-tools.proclib` provides `minc-tools` on every system, with all 11 processes.
  - **Result:** 8 libraries with 47 processes, the same on every system. Both Java processes left can run.
- [x] **Purge a second stored password from history before the first push?** Yes: done on 2026-12-03. See problem 2 in [security.md](security.md).

## Log
- 2026-12-03: Created `mgui-revision/docs`. Wrote the architecture notes, the [assessment](assessment.md) and the [3D options](3d-options.md).
- 2026-12-03: Wrote the detailed plan for phases 0–1. A trial compile with JDK 17 needed only a two-line fix (`AttributeList`). Inventoried the 38 library jars and found that two of them have no source.
- 2026-12-03: D1–D7 were confirmed. Created the repository at `Documents\java\mgui` and moved the docs into it.
  - Imported the full history of core, exec and neuro, minus the credential files.
  - Absorbed mgui-minc into mgui-neuro.
  - Applied the pending fixes and cleaned up, one commit each. The repository compiles with JDK 17.
  - Found the mgui-security source inside its jar. Its review is in [security.md](security.md).
  - Started [concepts.md](concepts.md).
- 2026-12-03: Decided to drop the database data sources. Found the JUNG fork's source (neurocoglab/jung), which matches the jar class for class.
- 2026-12-03: Finished the phase 0 cleanup.
  - The runtime assets are kept once, in mgui-exec. There were three copies, and the init files were merged.
  - The applet demos are gone, together with the hull classes' VRML export. No code uses the Applet API or `Thread.stop`.
  - Imported the JUNG fork as `jung/`, with its history, without its jars and its JAI package. Everything compiles from source with JDK 17: 1,595 files, 0 errors.
  - Found that three of the four convex-hull methods return wrong meshes, with the causes (phase 2), and a second stored password in history ([security.md](security.md)).
- 2026-12-03: Removed the second stored password (`mysql.driver`) from the whole history. 25 commits got new IDs; their files and dates are otherwise unchanged.
- 2026-12-03: Decided to keep mgui-exec as the application module instead of absorbing it into core. Its slimming is part of 1.3.
- 2026-12-03: Made the imported tag `mgui-core-v1.0.32` an annotated tag. Created neurocoglab/mgui on GitHub, private until 0.5, and pushed `main` and the tag.
- 2026-12-04: Changes now go through branches and pull requests ([CONTRIBUTING.md](../CONTRIBUTING.md)). Secured the GitHub repository: rulesets for `main` and the tags, merge commits only, locked-down Actions, Dependabot alerts ([github.md](github.md)).
  - The project has no budget, so no paid GitHub add-ons. Secret scanning waits for the repository to be public (0.5).
- 2026-12-04: Wrote the first public docs (0.5): README, CHANGELOG, THIRD-PARTY.md and SECURITY.md, with one LICENSE at the top. The licence review found six open questions, listed in [THIRD-PARTY.md](../THIRD-PARTY.md#open-licence-questions) and resolved in 1.2.
- 2026-12-04: Resolved two of the licence questions by removing code. `WindowedColourModel` uses the JDK's `BandedSampleModel` instead of a copy of it, and the five JUNG classes that needed Colt are gone, so Colt is no longer needed.
  - A comparison test ran the copy and the JDK's class side by side: about 380,000 checks over every data type, and the images `WindowedColourModel` makes. The images were identical. The only differences were in calls ModelGUI never makes.
- 2026-12-04: Decided to drop the `.vol` volume format of Sun's VolRend demo, and removed its code. None of it was reachable: the reader was reached only through an unused class, and the volume panel never created the dialog that offered `.vol` for saving. Two files under Sun's example licence remain; they go with Java 3D.
- 2026-12-04: The target JDK is OpenJDK (e.g. Eclipse Temurin), not Oracle's builds. Recorded in D4, the README and THIRD-PARTY.md.
  - The trial compiles and the `GridSampleModel` test ran on Oracle JDK 17.0.12. Its code is OpenJDK's: the classes the test relied on are identical to OpenJDK 17.0.12's, except for their licence headers.
- 2026-12-08: Added the [tracker](tracker/index.html): 77 action items with their status, dependencies and estimates, from the plans, security.md, github.md and THIRD-PARTY.md. Added a [timetable](#timetable) for 1 to 2 days a week: phase 1 done about May 2027, phase 5 about November 2028.
- 2026-12-08: Made the repository public (the maintainer). Turned on secret scanning, with non-provider patterns and validity checks, push protection and private vulnerability reporting ([github.md](github.md)). Code scanning (CodeQL) is not on yet.
- 2026-12-08: Retired the old repositories (the maintainer): mgui-core, mgui-neuro, mgui-exec and the JUNG fork. Their 13 open issues moved here (#8 to #20), each README points here, each last code commit is tagged `legacy-final`, and all four are archived. D7 now says "right after going public" instead of "once the new one builds".
- 2026-12-08: Turned on GitHub Pages for the `docs` folder: the tracker is online at https://neurocoglab.github.io/mgui/tracker/ ([github.md](github.md#github-pages-on-since-2026-12-08)).
- 2026-12-08: Marked the security review's problems moot (the maintainer): `mgui-security` was experimental and never protected real credentials, so the published passwords need no change. Its principles are the basis for ModelGUI's security from here on ([security.md](security.md#the-problems-are-moot-2026-12-08)).
- 2026-12-08: Installed Eclipse Temurin 21.0.13.1 with winget (1.1). It is now the default JDK, and the sources compile with it, 0 errors. Oracle JDK 17 stays installed for now, but is off the `PATH`.
- 2026-12-08: Postponed the decision on requiring two-factor authentication in neurocoglab (the maintainer). The tracker shows it as blocked, outside the timetable.
- 2026-12-08: Recorded the [features under consideration](#features-under-consideration), VolumeViewer among them, with two open decisions. Maven stays the build tool (D3), reconfirmed with them in mind ([concepts.md](concepts.md#maven-not-gradle)).
- 2026-12-08: `resources.modelgui.org` points at a host that is gone; the maintainer will reconfigure it. Where its files go is an [open decision](#open-decisions). The wiki at `www.modelgui.org` is to be retired.
- 2026-12-09: `resources.modelgui.org` runs again, on the maintainer's own server, over HTTPS. The old release archives are back; the Javadoc and the sample data are still to come.
- 2026-12-13: Did the 1.4 spike. ModelGUI compiles, starts and renders a surface in 3D on Temurin 21 with Java3D 1.7.2 and JOGL 2.6.0. It needs two startup flags ([plan-phase-0-1.md](plan-phase-0-1.md#14-make-it-run)).
- 2026-12-13: The sources are UTF-8, and one root `.gitattributes` sets the line endings. Only 31 JUNG HTML files needed converting; the class files are unchanged ([plan-phase-0-1.md](plan-phase-0-1.md#13-modules-and-build-files)).
- 2026-12-13: The sources are in the Maven layout, each file an exact rename, and each icon is in one module only. The build gives the same classes as before ([plan-phase-0-1.md](plan-phase-0-1.md#13-modules-and-build-files)).
- 2026-12-13: Checked every library on Maven Central by checksum. The rest come from Central at the same version, except Camino, OSP, SGT and JEP Lite, which are vendored, and the libraries phase 1 upgrades or replaces. ModelGUI's JEP Lite is a modified build, with `max` and `min` added ([THIRD-PARTY.md](../THIRD-PARTY.md#where-each-library-comes-from-checked-2026-12-13)).
- 2026-12-13: Added the Maven wrapper, pinned to Maven 3.9.16 by version and checksum ([plan-phase-0-1.md](plan-phase-0-1.md#11-toolchain)).
- 2026-12-14: Decided the scope: the Camino integration goes in phase 1, the videos stay, and the dynamic-model simulations go in phase 2, once the cortical networks no longer depend on them ([open decisions](#open-decisions)).
- 2026-12-14: Removed the Camino integration: 26 files, their resources, and the `camino` pipeline library. The build no longer needs `camino.jar`, and gives the same classes as before, less Camino's. The library was loaded by 1.0.32, but none of its processes could run without the jar ([plan-phase-0-1.md](plan-phase-0-1.md#12-dependencies)).
- 2026-12-14: Found two older problems in the pipeline libraries: 40 of their 42 Java processes name classes that exist nowhere we have, and two files declare the same library, so which one is used depends on the order the system lists them. What to do is an open decision ([open decisions](#open-decisions)).
- 2026-12-14: Decided to remove the 40 broken pipeline processes, as their source wasn't found, and the duplicate `minc-tools.proclib`; done the same day. The Pipelines panel now lists 8 libraries and 47 processes, the same on every system ([plan-phase-0-1.md](plan-phase-0-1.md#14-make-it-run)).
- 2026-12-14: Closed the search for the old files of `resources.modelgui.org` as is (1.6-3): the release archives are back, and the Javadoc and the sample data can be revisited ([open decisions](#open-decisions)).
- 2026-12-14: Vendored SGT and OSP in `third-party/`, a Maven repository the build declares like Central. Found SGT's licence in the Internet Archive, and that JEP Lite is GPL 2 or later. ModelGUI's JEP Lite is a modified build whose source is lost, so it will be built from source (1.2-11) ([THIRD-PARTY.md](../THIRD-PARTY.md#open-licence-questions)).
- 2026-12-14: Decided to remove SGT, whose licence doesn't fit the GPL, with its two plot types, and to write ModelGUI's own plotting later, for plot windows, 2D sections and 3D windows. A charting library would serve only the first. Removed the same day, with the Plot window, which had nothing left to show ([open decisions](#open-decisions), [features](#features-under-consideration)).
- 2026-12-14: JEP Lite is built from source, in `jeplite/`: Central's 0.8.7a source, with ModelGUI's changes rewritten from the old jar. Compiled with the kind of compiler that built the jar, it gives the same classes, and ModelGUI's build no longer needs `jeplite.jar` ([plan-phase-0-1.md](plan-phase-0-1.md#12-dependencies)).
- 2026-12-14: Corrected the tracker. The Maven build (1.3-3) can't pass until JAI, `mgui-security` and HDF Java are gone, as none is on Central or in `third-party/`, so it now needs 1.2-4, 1.2a-2 and 1.2-6. jHDF (1.2-6) no longer waits for the build, and needs MINC2 sample files from you (1.2-14) ([plan-phase-0-1.md](plan-phase-0-1.md#12-dependencies)).
- 2026-12-14: Dropped JAI (1.2-4). Its one use was a method that nothing called and that never worked, so it was removed rather than ported to Java 2D. The build no longer needs JAI's jars, and the classes are otherwise unchanged ([plan-phase-0-1.md](plan-phase-0-1.md#12-dependencies)).
- 2026-12-14: Surveyed the data sources (1.2a-1), to plan their removal: 74 files, and 11 more that refer to them, checked by a trial deletion. 20 other files use only `DataType` and `DataTypes`. Apache POI's only user is the Excel export of data tables ([data-sources.md](data-sources.md)).
- 2026-12-15: Decided to keep the database data sources (the maintainer), reversing 2026-12-03. The main reason for dropping them, `mgui-security`'s published keys, was moot from 2026-12-08; the old drivers can be upgraded; and users keep working features, such as linking vertex data to tables. Phase 1.2a now replaces `mgui-security` (1.2a-2), removes the ODBC driver, which couldn't load (1.2a-3), and adds current drivers after the Maven build (1.2a-4). What the feature becomes is decided with the other considered features ([data-sources.md](data-sources.md#why-they-stay)).
- 2026-12-15: Decided that CSV and Excel files become data sources, for reading and writing (the maintainer). An in-memory HSQLDB database holds their tables while they are open, and saving writes them back through ModelGUI's own export, keeping a backup. It comes in phase 2, straight after the test setup (2-9 to 2-12, about 3.25 days). A test of CsvJdbc found two things: a quoted key never matches a numeric column, so link columns stay text; and 1.0.32's `.xlsx` export fails, which the Maven build fixes ([data-sources.md](data-sources.md#csv-and-excel-files-decided-2026-12-15)).
- 2026-12-15: Replaced `mgui-security` (1.2a-2). ModelGUI asks for a database password when it connects with a login, and keeps it in memory until it exits; data-source and driver files no longer hold passwords, and those stored by 1.0.32 are ignored. Built without the jar, only the changed classes differ, and a test with a stand-in database driver passed 33 checks. The Maven build (1.3-3) now waits only for jHDF (1.2-6), which needs MINC2 sample files from you (1.2-14) ([plan-phase-0-1.md](plan-phase-0-1.md#12a-keep-the-database-data-sources-decided-2026-12-15), [security.md](security.md#the-design-for-phase-12a-adopted-2026-12-15)).
- 2026-12-15: Removed the ODBC driver (1.2a-3). It named the JDBC-ODBC bridge, which Java 8 removed, so it couldn't load in 1.0.32 either; the driver lists now offer MySQL and PostgreSQL, and the start-up log no longer reports the failure. `jdeps` found no other use of the JDK's internal classes in ModelGUI's own code ([plan-phase-0-1.md](plan-phase-0-1.md#12a-keep-the-database-data-sources-decided-2026-12-15), [concepts.md](concepts.md#the-jdks-internal-classes-can-disappear)).
- 2026-12-15: Turned on code scanning (CodeQL), with GitHub's default setup: on every pull request, every push to `main` and weekly ([github.md](github.md#code-scanning-on-since-2026-12-15)). Its first scan raised 38 alerts. 3 point to a security bug, fixed in phase 1 under the exception for security (1.5-6) and described with the fix. 35 are narrowing conversions, for phase 2 (2-13).
- 2026-12-15: Fixed Zip Slip (1.5-6), the security bug code scanning found. Unpacking a compressed shape model (`.smodz`) wrote each file to the folder plus the name stored in the archive, so a crafted archive could write anywhere the user can. Each extracting function now refuses a name that leaves its folder. jarchivelib had the same bug, and nothing called the one method that used it, so both went. Testing found two older `.smodz` bugs, for phase 2 (2-14, 2-15).
- 2026-12-15: MINC volumes are read in pure Java (1.2-6), so ModelGUI no longer needs HDF Java's native files, the HDF5 1.8.12 and HDF4 4.2.9 C libraries from 2013. MINC 2.0 is read with jHDF. The old reader also read MINC 1.0, through HDF4, so a small netCDF reader keeps that. On 36 sample files the new readers give the same output as the old, apart from one value the old reader got wrong. Commons Lang 3 moves to 3.22.0, which jHDF needs, an exception to D6. Four older MINC problems found on the way are for phase 2 (2-16 to 2-19) ([plan-phase-0-1.md](plan-phase-0-1.md#12-dependencies), [concepts.md](concepts.md#keep-the-interface-change-whats-behind-it-an-adapter)).
- 2026-12-15: ModelGUI builds with Maven (1.3-3): `./mvnw verify` builds the five modules from a fresh clone, with JDK 21, in about 25 s. The classes match a `javac` build of the same sources against 1.0.32's jars, and every build of a commit gives the same jars. POI now brings the library its `.xlsx` export lacked in 1.0.32, so that export works. Found on the way: licence question 7, on Apache 1.1-style terms in JOGL, GlueGen and dom4j, to resolve before the first release (1.2-15); and 3,509 compiler warnings, of which phase 2 fixes the 230 that can break on a future JDK first (2-20) ([plan-phase-0-1.md](plan-phase-0-1.md#13-modules-and-build-files), [concepts.md](concepts.md#one-parent-pom-one-pom-per-module)).
- 2026-12-15: Confirmed for the POMs (the maintainer): the group ID `org.modelgui`, which D5 hadn't fixed; JUnit 6 rather than 5 for the tests (2-1); and checking out the POMs and resources with LF on every system, so that every system builds the same jars ([concepts.md](concepts.md#reproducible-builds)).
- 2026-12-16: Checked Dependabot's first alerts, 14 on 5 libraries, raised once the POMs merged. Most concern code ModelGUI doesn't call, or reading workbooks, which it doesn't do yet. Decided (the maintainer): close its 5 security-update pull requests, as two didn't compile and one needed a newer Commons IO; dismiss collections-generic's alert, whose flaw ModelGUI can't reach; and upgrade the libraries early in phase 2 (2-21, 2-22, 2-23). Dependabot sees only the libraries the POMs name; automatic dependency submission would show the rest (1.5-7) ([github.md](github.md#dependabot), [concepts.md](concepts.md#security-alerts-on-libraries)).
- 2026-12-16: Stopped tracking the Eclipse project files (1.3-4). They described the old setup, and editors now set the projects up from the POMs; local copies stay on disk ([concepts.md](concepts.md#generated-files-dont-belong-in-version-control)).
- 2026-12-16: Found the convex-hull code's terms (1.2-7), in the Internet Archive's copy of Tim Lambert's pages: "You can copy the code and modify it for your own purposes if you want, just let me know if you do" (1998). They don't mention distributing it, so licence question 1 stays open: ask him to confirm the GPL, or replace the package before the first release (1.2-16). His archived sources show that ModelGUI's 23 files are his, apart from Sun's `Matrix3D`, whose notice allows distribution. Their headers now say so ([THIRD-PARTY.md](../THIRD-PARTY.md#open-licence-questions)).
- 2026-12-16: Decided (the maintainer) to replace the 3D convex-hull code with ModelGUI's own before the first release, instead of asking its author for permission. It is written from the published QuickHull algorithm, not from his code, with tests against SciPy's Qhull first (1.2-16, 1.2-17). This replaces phase 2's hull fixes (2-2 to 2-4): phase 1 grows by about 2.5 days and phase 2 shrinks by 4 ([concepts.md](concepts.md#write-a-replacement-from-the-specification-not-the-code-clean-room)).
- 2026-12-16: Wrote the convex-hull tests (1.2-16), ModelGUI's first tests. 11 point sets, with hulls from Qhull, check that a hull has exactly the extreme points, is closed, holds every point behind outward normals, and has Qhull's volume and area. Of the old methods, only GiftWrap is right, and only on points in general position; and the menus' default method, "Maven", isn't accepted at all. The tests the old code fails are skipped, with their reasons, until 1.2-17 replaces it ([plan-phase-0-1.md](plan-phase-0-1.md#12-dependencies), [concepts.md](concepts.md#tests-that-say-whats-right)).
- 2026-12-16: Replaced the 3D convex hull with ModelGUI's own (1.2-17), written from the QuickHull paper (Barber, Dobkin and Huhdanpaa, 1996), and removed Tim Lambert's package, which settles licence question 1. All 91 hull tests pass; four new cases, found by planting bugs in the new code, test its handling of ties and its exact arithmetic. Every method name in the menus now gives the right hull, "Maven" included, and points with no 3D hull are refused: behaviour changes, for the licence, recorded in the CHANGELOG ([THIRD-PARTY.md](../THIRD-PARTY.md#resolved-licence-questions), [concepts.md](concepts.md#exact-arithmetic-for-geometric-decisions)).
- 2026-12-17: Decided (the maintainer) to commit the assets found only in the 1.0.32 bundle, in `mgui-exec`, where the runtime assets are kept: the node shapes with a centred cross and a filled one, and two colour maps. Ten of the colour maps added in 2024 use ColorBrewer's colours, which are under the Apache License 2.0 with an attribution; THIRD-PARTY.md now gives it (1.2-18). Noted two features: better node shapes, and perceptually uniform colour maps ([plan.md](#features-under-consideration), [concepts.md](concepts.md#licences-and-code-by-others)).
- 2026-12-17: Dropped removing Oracle JDK 17 (1.1-4) (the maintainer): another project on this machine uses it. ModelGUI can't pick it up by mistake, since its build refuses JDKs older than 21.
- 2026-12-17: The project imports cleanly in VS Code (1.1-3): the six projects come from the POMs, with 0 errors, and the 91 tests pass in its test runner. The same check in Eclipse is postponed (1.1-5).
- 2026-12-17: Replaced the Open Source Physics jar with the 4 source files ModelGUI uses, its ODE solver, from OSP 6.3.5 (1.2-12). The source of the 2009 build wasn't found: GitHub's history starts in 2013, the Internet Archive's source releases in 2007. A test recorded the old solver's results first, and the new files give the same, to the bit. Two unused OSP plot classes are removed, and `third-party/`, now empty. This settles licence question 5 ([THIRD-PARTY.md](../THIRD-PARTY.md#resolved-licence-questions), [concepts.md](concepts.md#pin-the-results-before-swapping-an-implementation)).
- 2026-12-17: Decided (the maintainer) that simulations on spatial models stay one of ModelGUI's aims: models built in ModelGUI as the basis for (bio)physical simulations, with the results shown on them. The old simulation code turned out to be an unfinished prototype: the app can't reach it, it fails on its first time step, and space plays no part in it. So phase 2 still removes it (2-8), and a new layer is designed after phase 4. A design note records the old code's ideas, what a new design needs, and three first targets ([simulations.md](simulations.md)).
- 2027-01-01: Resolved licence question 7 (1.2-15). Of the Apache 1.1 and BSD 4-clause terms that JogAmp's POMs list, only Apache 1.1 reaches a jar ModelGUI ships: 40 font files in JOGL, which came from Apache Batik. Their copyright holder, the Apache Software Foundation, publishes its own versions under Apache 2.0, so the maintainer decided to treat them as Apache 2.0. dom4j's licence has Apache 1.1-style clauses, so POI is upgraded before the first release, which removes dom4j (2-22) ([THIRD-PARTY.md](../THIRD-PARTY.md#resolved-licence-questions), [concepts.md](concepts.md#a-licence-list-covers-a-project-not-each-file)).
- 2027-01-01: Upgraded POI from 3.10.1 to 6.0.1 (2-22), which removes dom4j and POI's published vulnerabilities. POI 6 needed newer Commons IO and Compress than the build pinned, so those moved too (1.4 to 2.22.0, 1.9 to 1.28.0). Commons Math stays at 3.2: 3.6.1 breaks ModelGUI's tricubic spline. Characterisation tests of the Excel export, the `.smodz` archives and the spline ran before and after. They found two older bugs: `.smodz` saving on Windows keeps absolute paths (2-24), and a gzip helper cuts its output short, though nothing uses it (2-25) ([concepts.md](concepts.md#an-upgrade-can-move-more-than-one-library)).
- 2027-01-01: Fixed `.smodz` saving on Windows (2-24), before the first release (decided by the maintainer): the archive's entries kept their absolute paths, because the code removed the root folder followed by "/" while Windows paths use "\". Names are now made relative with Java's path API. A round trip through the writer's and the loader's calls now runs on every system ([concepts.md](concepts.md#build-paths-with-the-path-api-not-strings)).
- 2027-01-01: Added continuous integration (1.5-1): the workflow *Build* runs `./mvnw verify` on every pull request and every push to `main`, on Linux with JDK 21 ([github.md](github.md#github-actions), [concepts.md](concepts.md#continuous-integration-ci)). Its two actions are pinned to commit IDs, and its token is read-only. The first run passed all 102 tests in 34 seconds. Windows, macOS and JDK 25 are next (1.5-3).
- 2027-01-01: CI now runs on Windows, macOS (Apple Silicon) and Linux, each with JDK 21 and 25 (1.5-3). Its first run found two problems that Linux couldn't show. The RK4 test pinned a result of `Math.sin`, which may differ in the last bit between processors: it now uses `StrictMath`, and the old OSP jar and the source files still agree ([concepts.md](concepts.md#the-same-bits-on-every-machine-arithmetic-yes-math-not-always)). And the Maven wrapper can't install Maven where Git Bash has no `unzip`, as on GitHub's Windows runners, so CI on Windows runs `mvnw.cmd`. Wrapper 3.4 fixes that; the upgrade waits until it has settled (1.3-8). All 102 tests pass in all six jobs.
- 2027-01-02: The `main` ruleset now requires CI and code scanning (1.5-4, the maintainer's go-ahead). A pull request can't be merged until the six *Build* jobs pass, or while CodeQL finds that it adds a security alert rated high or critical, or any error ([github.md](github.md#required-checks-since-2027-01-02)). The branch needn't be up to date with `main` first: with one maintainer, and pull requests that seldom touch the same code, that would mostly add waiting.
- 2027-01-02: The README has a build-status badge (1.5-5): it shows the latest *Build* result on `main`.
- 2027-01-02: Added `.github/dependabot.yml` (1.3-5). Once a month, one pull request updates the workflows' pinned actions, each release a week old. For the libraries, only security updates come, one pull request per library: version updates stay off while D6 keeps the versions, and until the libraries are current (6-1) ([github.md](github.md#dependabot), [concepts.md](concepts.md#let-a-new-release-settle-before-adopting-it)).
- 2027-01-02: Postponed automatic dependency submission (1.5-7, the maintainer) until the libraries are upgraded (6-1). For Maven it runs an action from outside the repository's allowed list, and it would find nothing new today: of the 37 libraries the build resolves, only Gson and collections-generic have published vulnerabilities, and the POMs name both. Instead, the full list is checked against OSV before each release (1.6-2) ([github.md](github.md#dependabot)).
- 2027-01-02: ModelGUI runs from a clone with one command (1.4-2): `./mvnw -q -pl mgui-exec -am compile exec:exec` ([README](../README.md#running-from-source)). It starts the app in `mgui-exec/`, with the JVM flags and each system's init file as 1.0.32's launchers had them, and JOGL's native files for Windows, Linux and macOS, now dependencies of the build ([concepts.md](concepts.md#native-code-in-a-java-program)). Checked on Windows: the app starts, draws, and exits cleanly.

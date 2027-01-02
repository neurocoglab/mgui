# Detailed plan: phases 0 (housekeeping) and 1 (build and run)

Status: decisions D1–D7 confirmed 2026-12-03. Phase 0 is in progress: 0.3 and 0.4 are done, 0.1's tags and 0.5 remain. Part of [plan.md](plan.md).

Each task below is also in the [tracker](tracker/index.html), with its status, what it needs first, an estimate and a projected week. When a task's status changes, change both.

**Goal of these two phases:** one tidy repository that anyone can clone, build with one command and run on a current Java, *with no change in behaviour*. Refactoring starts in phase 2.

---

## Starting point (checked 2026-12-03)

**The code is in better shape than expected.**
- A trial compile of core, neuro and exec (1,280 files) with the installed JDK 17 (`--release 17`) failed on only **2 errors**. Both are in `AttributeList.java`: `Collections.sort` on `ArrayList<Attribute<?>>`, which Eclipse's compiler accepts and standard `javac` rejects.
- With a two-line fix (`list.sort(null)`), everything compiled into 1,794 classes, 0 errors. That fix was tried in a scratch copy only; the repos are untouched.
- What remains are deprecation warnings: `new Integer(…)`, the old AWT `Event` API, `Class.newInstance()` and `finalize()`. None block the build.
- No removed JDK APIs are used: no JAXB, no `sun.*` internals.
  - The only Java-8-era leftovers are 3 demo applets (`au.edu.unsw.cse` and `Texture3DTest`) and `Thread.stop` in the same demo code.
  - `InterfaceCaminoPanel` only *checks* for a SecurityManager, which is harmless on new JDKs.

**Libraries (`lib/`, 38 jars plus the `java3d/` and `jogl/` folders).**
- JOGL is **2.4.0-rc-20200306**, a 2020 release candidate, and Java3D is the unlabelled 1.7.0-era build. No code uses JOGL directly; it is only used through Java3D.
- 9 jars are not imported by any code. Some are still needed at runtime, either by other jars or because they are loaded by name (the JDBC drivers). See the table in step 1.2.
- **`mgui-security.jar` carries its own source.** The `.java` files sit next to the classes: 4 classes from 2014, used by 7 core files for data-source password encryption. A review found serious problems, including keys that are already public. See [security.md](security.md).
- **`jung-fork-2.3.2.jar` is a fork of the JUNG graph library; its source is [neurocoglab/jung](https://github.com/neurocoglab/jung).** mgui-neuro's old Eclipse classpath pointed at a `/jung` source project. 18 core files use it.
- `camino.jar` (14 MB) bundles the Jama matrix library. Core uses only Jama from it (20 files). The Camino classes themselves are used only by neuro's Camino integration.
- JAI is used for exactly one call, an image overlay in `VolumeFunctions`, which is easy to replace with Java2D.
- The MINC/HDF5 code needs native libraries (`bin/amd64`, `bin/i586`: HDF 2.10.1, Windows/Linux/Intel macOS, no Apple Silicon).

**Repository contents.**
- Runtime assets (`init/`, `cmaps/`, `data_sources/`, `node_shapes/`, `pipeline_process_libraries/`) exist **twice**: in `mgui-core/trunk/src` and in the `mgui-exec` root. The two `mgui.default.init` files differ.
- The app finds its init file **relative to the working directory**, so it must be started from a folder that holds these assets.
- "Volume Viewer" is not separate code. It is an init-file variant (`volumeviewer.default.init`).
- Clutter:
  - mgui-core's git tracks 26 `.bak` files and the generated javadoc HTML (`doc/`, about 3,000 files).
  - mgui-exec's git tracks 11 files of a leftover Bazaar checkout (`trunk/.bzr`).
  - mgui-minc exists only as a Bazaar branch, and Bazaar isn't installed.
- `bin/src.zip` is the JDK's own source, not ModelGUI's, so it can be ignored.

**Tools on this machine:** Eclipse Temurin 21 (21.0.13.1, the default since 2026-12-08), Oracle JDK 8 (1.8.0_202), 17 (17.0.12) and 24, and OpenLogic's OpenJDK 8, plus git, the GitHub CLI and Python. No Maven or Gradle.

---

## Decisions to confirm before starting

All seven were confirmed as recommended on 2026-12-03. The repository lives at `Documents\java\mgui`, a local folder outside OneDrive.

| # | Decision | Recommended | Why |
|---|---|---|---|
| D1 | Repository layout | **One new multi-module repository**, with the full git history of mgui-core, mgui-exec and mgui-neuro imported, plus the mgui-minc sources | During the overhaul, changes to core ripple into neuro. One repository lets them land together, with one build and one CI. |
| D2 | Where the repository lives | The repository *is* the base folder. Keep the working copy at a local, non-synced path (confirmed: `Documents\java\mgui`), with GitHub as the backup, and move `docs/` into the repository. | git and OneDrive can conflict. If you'd rather stay in OneDrive, it is workable on a single machine. |
| D3 | Build tool | **Maven**, with the Maven wrapper (`mvnw`) committed | It is declarative and conventional, Eclipse imports it natively, and nothing needs installing because the wrapper downloads Maven. Reconfirmed on 2026-12-08 with the features under consideration in mind ([concepts](concepts.md#maven-not-gradle)). |
| D4 | Java version | **OpenJDK 21 LTS** as the target, e.g. Eclipse Temurin, with CI also run on 25 LTS. Not Oracle's JDK builds (confirmed 2026-12-04). | Java3D and JOGL are widely used on 21. Moving to 25 later is trivial. JDK 17, already installed, works for the first steps. OpenJDK builds are free for any use, and may be bundled with ModelGUI; Oracle's terms are not ([concepts](concepts.md#openjdk-not-oracles-jdk)). |
| D5 | Version and naming | `2.0.0-SNAPSHOT`, with the group ID `org.modelgui` (added on 2026-12-15, with the POMs). **Keep the `mgui.*` package names** for now. | 2.0 signals the reorganization. Renaming packages would touch every file for no functional gain, so it is deferred. |
| D6 | Library versions in phase 1 | **The same versions as today** wherever they are on Maven Central, then upgrade one at a time in later phases. Exceptions: Java3D and JOGL must move to 1.7.2 and 2.6.0, and Commons Lang 3 to 3.22.0, which jHDF needs (2026-12-15). | Keeps "it builds" separate from "it behaves differently". |
| D7 | GitHub | Create a new repository, e.g. `neurocoglab/mgui`. Archive the three old repositories, with a pointer in their READMEs, right after the new one goes public (changed 2026-12-08 from "once the new one builds"). | The old history stays readable, and there is one place for issues. The 13 open issues would move over. Waiting for the build gained nothing: the old repositories don't build on current Java either. |

---

## Phase 0: housekeeping

**Done when:** one repository holds all the modules with their history. Every local change and missing source is accounted for, and the junk is gone.

### 0.1 Secure the current state
- [x] Decide what to do with each pending local change. The old working copies in OneDrive are untouched, so nothing is lost.

  | Repository | Change | Outcome |
  |---|---|---|
  | core | init-file line split | kept, as its own commit |
  | core | `StringTokenizer(params, " ")` | kept, as its own commit. No init line uses tabs, so it changes nothing today |
  | core | deleted `.DS_Store` files | done in the cleanup (0.4) |
  | core | `.project` | dropped |
  | exec | experimental init edit (`?`, `#`) | discarded. It was a debugging edit for the same run-together line |
  | exec | session logs | not versioned; `logs/` is ignored |
  | neuro | `.classpath` / `.gitignore` | dropped |
  | neuro | untracked MINC files | added to mgui-neuro's MINC package (0.4) |

- [x] Retire the old repositories (D7), done 2026-12-08: mgui-core, mgui-neuro, mgui-exec, and the JUNG fork too.
  - Their 13 open issues, all in mgui-core, moved to neurocoglab/mgui (now #8 to #20).
  - Each README points here.
  - Each last code commit is tagged `legacy-final`, with the matching commit in neurocoglab/mgui named in the tag's message.
  - All four are archived.
  - No `v1.0.33` for core: there never was such a release, and a version tag would suggest one.

### 0.2 Recover missing sources
- [x] **mgui-security:** the source is inside the jar itself. It won't be copied as is, because it holds hard-coded keys. It gets reworked instead: see [security.md](security.md).
- [x] **jung-fork-2.3.2:** the source is [neurocoglab/jung](https://github.com/neurocoglab/jung).
  - It is a fork of JUNG 2.0.1, with 358 Java files and no build file.
  - Licence: JUNG's own files keep their BSD licence header (320 of the 358). The fork's repository adds a GPLv3 `LICENSE`, but not the `license.txt` those headers refer to. `THIRD-PARTY.md` must include JUNG's licence text (0.5).
  - The source matches the jar in all 524 classes. A member-by-member comparison found only compiler-generated differences.
  - Imported as the `jung` module in phase 0 (0.3).
- [x] **mgui-minc history:** not needed. The current files were imported into mgui-neuro (0.4).
- [x] **Sample data:** you provide test files as needed (FreeSurfer, GIFTI, NIfTI, MINC). The 1.0.32 bundle's `data/` and `atlases/` folders are a start.

### 0.3 Create the repository
- [x] Create the repository at the agreed location (D2) and move `docs/` into it.
- [x] Import each old repository's history into its own subfolder.
  - Done: 74 commits. Every file matches the old repository's `master`, except the removed credential files.
  - The key files (`.dbkey`) and a data-source file holding a stored password were removed from the imported history.
  - Core's `v1.0.32` tag became `mgui-core-v1.0.32`.
  - Use `git filter-repo --to-subdirectory-filter <module>` on a fresh clone, then merge with `--allow-unrelated-histories`.
  - `git log --follow` keeps working on every file.
- [x] Add the mgui-minc sources as a commit, into mgui-neuro (see 0.4).
- [x] Import the JUNG fork into `jung/`, with its history, the same way.
  - Left out of its history: `lib/` (four third-party jars) and the `.DS_Store` files. The repository holds no binaries.
  - Every other file matches the fork's `master`.
  - Dropped its `visualization/jai` package (9 files), which nothing uses. So JUNG no longer needs JAI.
  - Everything compiles with JUNG from source, without `jung-fork-2.3.2.jar`.
- [x] Add a `.gitignore` covering `target/`, the Eclipse files (`.classpath`, `.project`, `.settings/`), `bin/`, `logs/` and `*.bak*`.
- [x] Create [neurocoglab/mgui](https://github.com/neurocoglab/mgui) on GitHub, **private** for now, and push `main` and the annotated tag `mgui-core-v1.0.32` (2026-12-03).

### 0.4 Clean up
Make each item its own commit, so any one can be reverted.
- [x] Delete the 28 `.bak*` files (26 in core, 1 in exec, 1 in neuro), the 4 `.DS_Store` files and the leftover `trunk/.bzr` in core and exec. Also stop tracking a session log.
- [x] Remove the generated javadoc (`doc/`) from version control. The build will generate it (1.3).
- [x] **Keep one copy of the runtime assets**, in mgui-exec.
  - There were three copies:
    - mgui-exec's root, which is byte for byte what the 1.0.32 release shipped
    - mgui-core's `src/`
    - a stale 2020 copy in mgui-exec's `src/mgui/resources/init`
  - The init files now hold core's newer content (Wavefront OBJ and `.smodz`, which the code supports) with the release's version line. The Linux file's run-together line is fixed. A developer's startup test load on macOS is dropped.
  - Core's `default.shapes` was in an old format the parser rejects, so mgui-exec's copy stays.
  - The stale copy held another stored `root` password. It is now removed from the whole history too. See [security.md](security.md).
  - Running from an IDE now needs what the release launcher does: start in `mgui-exec`, with that folder on the classpath (1.4).
  - The 1.0.32 bundle had three assets that were never committed: the node shapes and two colour maps. They are committed now (decided 2026-12-17; see [plan.md](plan.md#open-decisions)).
- [x] **MINC in one place:** the volume classes joined mgui-neuro's existing `mgui.io.foreign.minc` package, next to the MINC surface and transform I/O.
  - MINC is now registered like any other format, and there is no separate mgui-minc module.
  - mgui-neuro now needs the HDF5 library (see 1.2). Since 2026-12-15 it reads MINC in pure Java (1.2-6).
  - The two test programs wait in `mgui-neuro/src/test/java/tests/`.
- [x] Apply the known fixes, each as its own commit. The repository now compiles with JDK 17's `javac`: 1,282 files, 0 errors.
  - the init-line split
  - the tokenizer change
  - the `AttributeList` sort fix, which makes the code compile with standard `javac`
- [x] Remove the dead demo code, in three commits. The convex-hull package `au.edu.unsw.cse` went from 56 classes to 23.
  - The 22 hull-package classes ModelGUI never reaches: the applets `AppletHull`, `AppletDepth`, `AppletPatch` and `FakeAppletStub`, four command-line demos, and what only they used.
  - `Texture3DTest`.
  - The hull classes' VRML export. It was all that tied them to the applet viewer, so `Applet3d`, `Viewer`, `AnimationWidget` and eight more classes could go with it.
  - No code uses the Applet API or `Thread.stop` any more.
  - The four hull methods return identical meshes before and after. That check found that three of them were already wrong ([plan.md](plan.md#direction-draft-phases)); the package is to be replaced in 1.2.

### 0.5 Document
- [x] Root `README.md`: what ModelGUI is, the module map, where to get the last release, and how to compile. It grows in phase 1.
- [x] Start a `CHANGELOG.md`. It begins at 1.0.32 and lists what users would notice since, including a note on stored database passwords.
- [x] `THIRD-PARTY.md` replaces `thirdparty.txt`. It lists the code by others in the repository and the libraries, each with its licence.
  - JUNG's BSD licence is now `jung/license.txt`, the file its headers point to.
  - The review found more code by others than `thirdparty.txt` credited, and six open licence questions: the hull code (no licence on record), 12 files under Sun's old example licence, a Kodak file most likely adapted from the JDK, Colt's `hep.aida`, JEP Lite (GPL 2 only?) and SGT (no licence found). They are resolved in 1.2.
- [x] Keep one copy of the GPL text, as `LICENSE` at the top. There were seven.
- [x] Add a `SECURITY.md` that says how to report a vulnerability privately.
- [x] Then make neurocoglab/mgui public (2026-12-08). Until then a visitor would find no README or licence at the top, and GitHub's free secret scanning doesn't run on it.
  - [x] Straight afterwards, turn on secret scanning, push protection and private vulnerability reporting, and update [github.md](github.md).

---

## Phase 1: build and run

**Done when:**
- `mvnw verify` passes in CI on Windows, macOS and Linux with OpenJDK 21.
- The app starts from a fresh clone with one command and passes the smoke checklist (1.4) on Windows and at least one other OS.
- Every dependency either comes from Maven Central or is a documented, vendored third-party jar. Since 2026-12-17 none is vendored: the rest are built from source in the repository.
- A downloadable zip is attached to a GitHub pre-release.

### 1.1 Toolchain
- [x] Install OpenJDK 21, e.g. Eclipse Temurin.
  - Done on 2026-12-08: Temurin 21.0.13.1, through winget (`EclipseAdoptium.Temurin.21.JDK`). Its installer also set `JAVA_HOME` and put it first on the `PATH`, so it is the default.
  - The sources compile with it as with JDK 17: 1,573 files, 0 errors. Its `javac` writes 16 fewer class files, without changing behaviour (see [concepts.md](concepts.md#same-source-different-bytecode)).
- ~~Remove Oracle JDK 17.0.12.~~ **Dropped** on 2026-12-17 (the maintainer): another project uses it. ModelGUI doesn't: Temurin 21 is the default, JDK 17 is off the system `PATH` (2026-12-08), and the build refuses JDKs older than 21.
- [x] Commit the Maven wrapper (`mvnw`, `mvnw.cmd`), so Maven never needs installing.
  - Done on 2026-12-13: wrapper 3.3.4, script-only (no jar in the repository), pinned to Maven 3.9.16, the latest stable release. Maven 4.0.0 is still a release candidate.
  - `distributionSha256Sum` pins the download. Both scripts were tested on Windows: they fetch Maven and run, and refuse a zip with a wrong checksum.
  - To move to a newer Maven: change the version in `distributionUrl` and its checksum in `.mvn/wrapper/maven-wrapper.properties`, together.
- [x] Check that the project imports cleanly in VS Code (the Java extension pack reads Maven) (1.1-3). **Done** on 2026-12-17: the six projects come from the POMs, with 0 errors, and the 91 tests pass in its test runner.
  - The editor shows over 4,000 warnings, more than `javac`'s 3,509, because it compiles with Eclipse's compiler ([concepts](concepts.md#editors-compile-with-their-own-compiler)).
  - Its stored setup from before the POMs had to be cleared first ("Java: Clean Java Language Server Workspace"). Until then it showed "Java: Warning".
- [ ] Check that it imports cleanly in Eclipse (m2e) too (1.1-5). Postponed on 2026-12-17 (the maintainer).

### 1.2 Dependencies
**Principle:** same version, from Maven Central where it exists. Jars not on Central go into an **in-repository Maven folder** (`third-party/`) with their licence files. They are declared like any other dependency, so later replacements are one-line changes. Since 2026-12-17 there are none, and the folder is gone.

Notes on the table:
- The coordinates and versions were checked on Maven Central on 2026-12-13, by checksum. The confirmed sources are in [THIRD-PARTY.md](../THIRD-PARTY.md#where-each-library-comes-from-checked-2026-12-13).
- **The POMs (1.3) come after three of these.** A Maven build takes every library from Central or `third-party/`. JAI, `mgui-security` and HDF Java are in neither, and code that is compiled still uses them. So they go first: JAI (1.2-4, done), `mgui-security` (replaced in 1.2a-2, done) and HDF Java (1.2-6, done on 2026-12-15). Found on 2026-12-14; the tracker had shown the POMs as ready. The POMs followed on 2026-12-15 (1.3-3).

| Current jar | Used by | Phase 1 action |
|---|---|---|
| `java3d/` (j3dcore, j3dutils, vecmath) | core 63+19+157 files, neuro, minc | Central `org.jogamp.java3d` **1.7.2**. It brings JOGL 2.6.0's Java jars, but not their native files: the POM adds those (checked 2026-12-13). |
| `jogl/` (2.4.0-rc, about 130 jars) | only through Java3D | Comes in through Java3D. Delete the folder. |
| Jama (inside `camino.jar`, plus `Jama-1.0.2_2.jar`) | core 20 files | Central (`gov.nist.math:jama`) |
| `camino.jar` | neuro (Camino integration) only | **Removed** with the Camino integration (2026-12-14). The 1.0.32 release didn't include it. |
| `jung-fork-2.3.2.jar` | core 18 files | **Done in phase 0:** imported as the `jung` module, with its history, minus its unused `visualization/jai` package (9 files). Its POM needs collections-generic, and Java3D because core uses `visualization3d`. The five classes that needed Colt are gone (2026-12-04). Replacing JUNG with a maintained graph library comes later. |
| `collections-generic-4.01` | core 15 files (and JUNG) | Central |
| `foxtrot-core-4.0` | core 26, neuro 9 | Central |
| `sgt_v30.jar` (NOAA plots) | core 10 | **Removed** on 2026-12-14, with the two plot types it drew. Its licence adds conditions the GPL doesn't have ([THIRD-PARTY.md](../THIRD-PARTY.md#resolved-licence-questions)). ModelGUI gets its own plotting code later. |
| `osp.jar` (Open Source Physics) | core 4, neuro 3 | Not on Central. Vendored in `third-party/` (2026-12-14), then **replaced** on 2026-12-17 (1.2-12) by the 4 source files ModelGUI uses, from OSP 6.3.5. Phase 2 removes them with the dynamic-model simulations (decided 2026-12-14). |
| `jeplite.jar` | core 4 | **Built from source** in `jeplite/` (2026-12-14). ModelGUI's jar was Central's `org.cheffo:jeplite:0.8.7a` plus `max`, `min` and `JEP.setVarValue`, and the modified source wasn't found. |
| `commons-compress`, `commons-io`, `commons-lang3`, `commons-math3`, `gson`, `obj` (javagl) | 1–3 files each | Central, same versions, except `commons-lang3` at 3.22.0, which jHDF needs (1.2-6). `commons-compress` moved to 1.28.0 and `commons-io` to 2.22.0 with POI (2-22, 2027-01-01) |
| `jarchivelib-0.6.0` | core 1 method, which nothing called | **Removed** on 2026-12-15 (1.5-6), with the method. It extracts archives without checking their file names, the bug 1.5-6 fixed in ModelGUI's own code, and it bundled a second copy of Commons Compress (1.8). |
| `poi`, `poi-ooxml` (3.10.1) | core 1 | Central, same version. **Upgraded** to 6.0.1 on 2027-01-01, before the first release (2-22). Its one user is the Excel export of data tables (found 2026-12-14). In 1.0.32 the `.xlsx` export fails, because POI's `xmlbeans` isn't in the bundles; from Central, POI brings it, which fixes the export (found 2026-12-15). |
| `jai_core`, `jai_codec` | core 1 call (image overlay) | **Removed** on 2026-12-14 (1.2-4). The call was in a method that nothing called and that never worked, so the method went rather than being ported to Java 2D. JAI isn't on Central and is discontinued. |
| `jhdf*` (HDF 2.10.1, plus native files) | neuro's MINC volume reader (MINC2 is HDF5) | **Replaced** on 2026-12-15 (1.2-6): pure-Java **jHDF** 0.16.0 (`io.jhdf`) reads MINC 2.0, and ModelGUI's own reader reads MINC 1.0 (netCDF). No native files are needed. |
| `mgui-minc.jar` | — | Replaced by the MINC classes now in mgui-neuro |
| `mgui-security.jar` | core 7 | **Replaced** on 2026-12-15 (1.2a-2): ModelGUI asks for database passwords when it connects. It is not vendored, because it contains public keys. |
| `mysql-connector 5.1.7`, `postgresql 9.0` | loaded by name at runtime | **Kept**, at current versions from Central (1.2a-4), after the Maven build. MySQL's driver class has a new name, and its licence is [question 6](../THIRD-PARTY.md#open-licence-questions). |
| `niftijlib`, `commons-math-1.2`, `commons-math3` javadoc jar | nothing | Drop. Core has its own `Nifti1Dataset`. |
| `colt` | nothing, since 2026-12-04 | Drop. Its only users were five JUNG classes that nothing used; they are gone, because part of Colt's jar has a licence the GPL doesn't allow. |
| `commons-codec`, `commons-collections`, `commons_logging` | nothing directly | Drop. Maven pulls them in automatically wherever another library needs them: POI brings Commons Codec, at 1.5 (1.0.32 had 1.4). Nothing needs the other two. |
| `miglayout15-swing.jar`, `java3d/j3dexamples.jar` | nothing | Drop. They were in the 1.0.32 bundles, but not in `lib/` (found 2026-12-15). |

- [ ] Complete [THIRD-PARTY.md](../THIRD-PARTY.md): confirm each library's version and source, and resolve its open licence questions. Code whose terms don't allow GPLv3 is replaced or rewritten.
  - [x] Each library's version and source, checked on Maven Central on 2026-12-13.
  - [x] `GridSampleModel` and Colt, resolved on 2026-12-04 by removing code. Four questions remain.
  - [x] Sun's example licence: the 10 files for the `.vol` format are removed (2026-12-04). The other 2 wait for the move away from Java 3D.
  - [x] Apache 1.1-style terms in JOGL, GlueGen and dom4j (question 7, 1.2-15), resolved on 2027-01-01. Only JOGL ships code under Apache 1.1: 40 font files from Apache Batik, which their copyright holder publishes under Apache 2.0, so they are treated as Apache 2.0. POI is upgraded before the first release, which removes dom4j (2-22) ([THIRD-PARTY.md](../THIRD-PARTY.md#resolved-licence-questions)).
  - [x] ColorBrewer (1.2-18, 2026-12-17): ten colour maps added in 2024 use its colours, under the Apache License 2.0, which asks for an attribution. THIRD-PARTY.md lists it, and the release zip must carry the attribution.
  - [x] JEP Lite (question 3), resolved on 2026-12-14: GPL 2 or later. SGT's terms (question 4) were found the same day, and SGT was then removed (below).
  - [x] OSP's source (question 5, 1.2-12), resolved on 2026-12-17. The source of the 2009 build wasn't found, so the jar is replaced by the 4 files ModelGUI uses, OSP's ODE solver, as source from OSP 6.3.5 ([THIRD-PARTY.md](../THIRD-PARTY.md#resolved-licence-questions)).
    - A characterisation test ran the 2009 jar's `RK4` first, then the source files: the same results, to the bit ([concepts](concepts.md#pin-the-results-before-swapping-an-implementation)).
    - The two plot classes that drew with OSP are removed: nothing used them. `third-party/` held only the jar, so it is removed too.
  - [x] The convex-hull code's terms (question 1, 1.2-7), **found** on 2026-12-16 in the Internet Archive: Tim Lambert's notes of 1998 allowed copying and changing the code "for your own purposes", but don't mention distributing it. The 23 files' headers now say where they come from; the classes are unchanged.
  - [x] Settle question 1 by replacing the package with ModelGUI's own code, before the first release (decided 2026-12-16; [THIRD-PARTY.md](../THIRD-PARTY.md#resolved-licence-questions)). **Done** on 2026-12-16. A behaviour change in phase 1, like SGT's removal, because of the licence; the CHANGELOG records it.
    - [x] Tests first (1.2-16). **Done** on 2026-12-16: `ConvexHullFunctionsTest`, ModelGUI's first test, runs with `./mvnw verify`.
      - **The cases:** 8 point sets with a hull (a tetrahedron; a cube with points on its faces, edges and inside; 200 random points; 100 on a sphere; repeated points; a thin slab; 2,000 points the size of a brain; 5,000 in a ball) and 3 without (flat, collinear, one point repeated). Qhull, through SciPy, gives each hull's extreme points, volume and area. A script makes them from fixed seeds, so they can be made again (`mgui-core/src/test/scripts/convex_hull_cases.py`).
      - **What a right hull is:** its vertices are exactly the extreme points, each once; its triangles close it up, none degenerate; each normal, (B − A) × (C − A), points outward, with every point behind it; its volume and area are Qhull's. Points with no 3D hull, three or fewer included, are refused with `MeshFunctionException`. The progress bar is optional, and cancelling gives no hull.
      - **The old code:** each method was run on each case in a JVM of its own. GiftWrap is right on points in general position, but loops forever on coplanar points, runs out of memory on repeated ones, and fails without a progress bar. QuickHull and Incremental are wrong even for a tetrahedron; Divide & Conquer is right only for one. None refuses flat or collinear points. And **"Maven", the default of the convex-hull menus, isn't a method the code accepts**: choosing it fails with "Invalid method". The name points to O'Rourke's hull code, which ModelGUI no longer has.
      - **Known failures are skipped, not failed:** 59 of the 71 tests, each with its reason. 1.2-17 empties the list ([concepts](concepts.md#tests-that-say-whats-right)).
    - [x] Then the new hull (1.2-17): QuickHull, written from the paper (Barber, Dobkin and Huhdanpaa, 1996), not from the old code ([concepts](concepts.md#write-a-replacement-from-the-specification-not-the-code-clean-room)), behind `ConvexHullFunctions`. The menu's three methods keep their names and all give the right hull. Then remove `au.edu.unsw.cse`, Sun's `Matrix3D` included. **Done** on 2026-12-16:
      - **The code:** `mgui.geometry.util.QuickHull`, about 500 lines. Its tests of which side of a plane a point lies on are exact: a quick floating-point answer when it is clearly right, otherwise exact arithmetic ([concepts](concepts.md#exact-arithmetic-for-geometric-decisions)). Each point is kept with every face it lies above, so only extreme points become vertices, even with many points on the hull's faces.
      - **The tests:** all 91 pass, none skipped. Four new cases: two shuffled grids, with many points on the hull's faces, and two sets at full precision on planes, which need the exact arithmetic. The flat and collinear cases now have coordinates that are exact in `float`, so they really are flat and collinear.
      - **Testing the tests:** bugs planted in the new code, one at a time, were each caught, after the four cases were added ([concepts](concepts.md#test-the-tests-by-planting-bugs-mutation-testing)).
      - **Speed:** 300,000 points on a sphere, all of them on the hull, take about 2 s; 300,000 in a ball, or on a cortex-like surface, about 0.2 s.
      - **Behaviour changes,** recorded in the CHANGELOG: every method name gives the right hull, "Maven" included; points on one line or plane, and fewer than four distinct points, are refused.
- [x] Vendor the jars not on Central in `third-party/`, a Maven repository with checksums and licence files ([its README](../third-party/README.md)). **Done** on 2026-12-14, for SGT and OSP. SGT was removed the same day, and OSP replaced by source on 2026-12-17, so the folder is gone.
- [x] Build JEP Lite from source, with ModelGUI's changes, and check it against the old jar (1.2-11). **Done** on 2026-12-14, in [jeplite/](../jeplite/README.md):
  - Central's 0.8.7a source, imported unchanged. Then ModelGUI's changes, rewritten from the old jar: `JEP.setVarValue`, the functions `max` and `min`, and a variable named `enum` renamed, since `enum` is a keyword from Java 5 on. Each changed file says so in its header, as the GPL asks.
  - The old jar was built by Eclipse's compiler. Built the same way, the source gives the same 49 classes, apart from their line numbers. 75 expressions give the same results with both.
  - ModelGUI built with `jeplite/` in place of the jar: the rest of its classes and resources are unchanged.
- [x] Remove the Camino integration (decided 2026-12-14). **Done** on 2026-12-14:
  - 26 files in mgui-neuro, in `mgui.neuro.imaging.camino`, `mgui.interfaces.neuro.imaging.camino` and `mgui.io.foreign.camino`; their 3 icons and 2 init resources; and the commented-out panel line in each init file.
  - The pipeline library `camino.proclib`. 1.0.32 loaded it at startup, so its 20 processes appeared in the Pipelines panel, but the release didn't include `camino.jar`, so none of them could run. Run without the jar, each fails with `NoClassDefFoundError`. The CHANGELOG records it.
  - `TimedTest`, the `tests` library's one process, needed nothing from Camino. It moved to `mgui.neuro.imaging.tasks`. Saved pipelines name a process as `library.process`, not by class, so they still load.
  - `ConvertRawToPNG` imported `CaminoFunctions` only for a comment. The import is gone.
  - Built without `camino.jar`, the classes match the previous build's, less Camino's 45. `ConvertRawToPNG`'s bytecode is unchanged; only its recorded line numbers moved.
- [x] Remove SGT and its two plot types (decided 2026-12-14). **Done** on 2026-12-14 (1.2-13):
  - `mgui.interfaces.plots.sgt`, 18 files: the plot types Multiline Plot and XY Scatter Plot, and their dialogs.
  - In the init files, those two plot types and the Plot window. With no plot types, its "Set plot..." dialog would have listed nothing, and cancelling it throws a `NullPointerException`.
  - The plot framework stays, for ModelGUI's own plotting ([plan](plan.md#features-under-consideration)): `InterfacePlot`, the Plot window's class, the data sources and `mgui.interfaces.plots.mgui`. Plots weren't saved with sessions, so no saved file refers to them.
  - SGT is out of `third-party/`. Its jar stays in the history, from #46, which was merged before the decision.
  - Built without `sgt_v30.jar`, the classes match the previous build's, less SGT's 23. The application starts and closes as before. The CHANGELOG records the removal.
- [x] Drop JAI (1.2-4). **Done** on 2026-12-14:
  - Its one use was `VolumeFunctions.getOverlayImage`. Nothing called it: not the code, the init files or the pipeline libraries.
  - Run with JAI, it never overlaid anything. With one or two images it returns an input unchanged, and with none it throws. With three or more it throws too, because JAI's "overlay" fails on ModelGUI's colour model. So the method was removed, not ported to Java 2D as planned: a port would have copied a method that doesn't work.
  - Built without `jai_core` and `jai_codec`, the classes match the previous build's. The one difference in the code is the missing method; only recorded line numbers moved otherwise. The application starts and closes as before.
- [x] Read MINC volumes without HDF Java's native files (1.2-6). **Done** on 2026-12-15:
  - **MINC 1.0 too.** The old reader also read MINC 1.0 files, which are netCDF, through HDF Java's HDF4 library. jHDF reads only HDF5, so a small netCDF reader in ModelGUI's MINC package keeps them readable (`MincNetcdfFile`). It reads only the classic format, as HDF4 did. Found while testing; the tracker had said ModelGUI doesn't read MINC 1.0.
  - **The class's logic is unchanged.** `MincFile` presents a file the way HDF Java did: members in the same order, attribute values as one-dimensional arrays of the same types, unsigned integers in the signed type of their size, and the same hyperslab selection. `MincVolumeMetadata` changed only in how it opens and closes the file. Its old bugs are in phase 2 (2-16 to 2-19).
  - **Equivalence test** ([concepts](concepts.md#pin-the-behaviour-before-changing-code-characterisation-tests)): the old reader, with the 1.0.32 bundle's native files, and the new one read 36 files, each six ways. The files: the ICBM 2009 linear templates as MINC 2.0 and as MINC 1.0, the CerebrA atlas (MINC 2.0, float), and 25 synthetic variants of other types, orders and layouts. All 422 reported lines are the same, including the old errors, but for one value: in a MINC 1.0 file whose last record ends mid-way through a 4-byte word, HDF4 read the file's last value as 0.
  - **The netCDF reader reads untrusted files.** Every count and offset in the header is checked against the file's length before anything is allocated. Of 10,000 files with corrupted headers, read with a 256 MB heap, each either read or failed with an `IOException` ([concepts](concepts.md#feed-a-parser-broken-files-fuzzing)).
  - The file is now closed after a volume is read; it was left open. Reading is faster than before: 25 s instead of 42 s for the MINC 2.0 test files, as the new reader keeps the chunks around the slice being read.
  - **Commons Lang 3 moves from 3.2 to 3.22.0,** an exception to D6: jHDF needs 3.5 or later. ModelGUI's one use, `StringUtils` in one file, compiles to the same bytecode. jHDF also brings SLF4J, Compress-LZF and lz4-java ([THIRD-PARTY.md](../THIRD-PARTY.md#libraries)). With no SLF4J provider, it prints a 3-line warning once; 1.3 decides whether to add `slf4j-nop`.
  - Built without the five `jhdf*.jar`, only `MincVolumeMetadata` changed among the existing classes. The application starts and closes as before. The test tool `Hdf5Tests` prints HDF5 files with jHDF; its HDF4 and write modes are gone.

### 1.2a Keep the database data sources (decided 2026-12-15)
Their removal was decided on 2026-12-03 and reversed on 2026-12-15: they stay, and only their password code is replaced. [data-sources.md](data-sources.md#why-they-stay) explains why.
- [x] Survey the data sources: what they do, and every file that refers to them. **Done** on 2026-12-14 (1.2a-1), in [data-sources.md](data-sources.md), to plan the removal:
  - 74 files, and 11 more that refer to them. 20 other files use only `DataType` and `DataTypes`, which describe value types.
  - A trial deletion compiled with errors in those 11 files only. It found one the text search had missed.
  - Apache POI's only user is the Excel export of data tables.
- [x] Replace `mgui-security` (1.2a-2), as [security.md](security.md#the-design-for-phase-12a-adopted-2026-12-15) describes. **Done** on 2026-12-15:
  - ModelGUI asks for a database password the first time it connects with a login, and keeps it in memory until it exits. A password the database refuses is forgotten, so the next try asks again.
  - A password typed in the data-source or driver dialog is kept the same way. The dialogs no longer show stored passwords.
  - Data-source files and driver files hold the URL and login only. Passwords stored by 1.0.32 and earlier are ignored, so they are typed once more.
  - New in core: the `CredentialStore` interface, `SessionCredentialStore`, and `PasswordDialog`, which asks. 17 files changed, including the 7 that called `mgui-security`. The `setDataSourceKey` init command is gone, and so is its commented-out line in the three init files.
  - This is a behaviour change, under the exception for security. The CHANGELOG records it.
  - Checked:
    - Built without `mgui-security.jar`, only the changed classes differ from the previous build.
    - A test with a stand-in JDBC driver made 33 checks. It asks once, forgets a refused password and keeps it through other failures, writes no password, and still reads 1.0.32's files.
    - A second test drove the password dialog. The application starts and closes as before.
  - The Maven build (1.3-3) no longer waits for this.
- [x] Remove the ODBC driver (1.2a-3). It needs the JDBC-ODBC bridge, which Java 8 removed, so it couldn't load in 1.0.32 either. Its default setting was for CSV files, which come back in phase 2 through HSQLDB ([data-sources.md](data-sources.md#csv-and-excel-files-decided-2026-12-15)). **Done** on 2026-12-15:
  - Removed: the class `JdbcOdbcDriver` with its package, its driver file `jdbc_odbc.driver`, an unused import of it, and its commented-out line in the three init files.
  - The driver lists now offer MySQL and PostgreSQL. The start-up log no longer reports that JDBC-ODBC couldn't load.
  - Checked: against the previous build, only `JdbcOdbcDriver` is gone, and `MySQLDriver` changed only in its line numbers. The application starts and closes as before.
  - Also checked with `jdeps`, which lists uses of the JDK's internal classes. ModelGUI's own code uses none; two libraries do, and neither needs action ([concepts.md](concepts.md#the-jdks-internal-classes-can-disappear)).
- [ ] Add current MySQL and PostgreSQL drivers to the build (1.2a-4), after 1.3-3.
  - Settle [licence question 6](../THIRD-PARTY.md#open-licence-questions), about MySQL's driver, first.
  - Check that connecting works, against a local test server, with TLS.

### 1.3 Modules and build files
```
mgui/                      ← repository root (the base folder)
├─ pom.xml                 parent: Java release, dependency versions, plugins
├─ mgui-core/              jar: src/main/java, src/main/resources (icons, *.p2d, …)
├─ jung/                   jar: the JUNG 2.0.1 fork (neurocoglab/jung), imported with history
├─ jeplite/                jar: JEP Lite 0.8.7a, an expression parser, with ModelGUI's changes
├─ mgui-neuro/             jar, depends on core (+ jHDF for MINC)
├─ mgui-exec/              the application: entry point, launchers, runtime assets (init/, cmaps/, …); depends on core and neuro
└─ docs/
```
- **mgui-exec stays, as the application module** (decided 2026-12-03). It sits on top of core and neuro and holds only what assembles the application: the entry point, the init files and assets, the launchers (1.4) and later an installer.
  - It is not absorbed into core, because the init files name classes from both core (114) and neuro (51). In core, they would make core depend on neuro.
- [x] Add a root `.gitattributes`, and convert the sources to UTF-8 (2026-12-13).
  - Every Java file was already ASCII or UTF-8. The only other encoding was Latin-1, in 31 of JUNG's `package.html` files, for the `©` in their copyright line.
  - The two UTF-8 Java files have their non-ASCII characters in comments only. Builds with `-encoding windows-1252` and `-encoding UTF-8` give identical class files: 2,240 of them, byte for byte.
- [ ] Slim mgui-exec down to that job:
  - Delete the empty placeholder `mgui.resources.Resources`. Done (2026-12-13).
  - Delete `mgui.build.Build`, which writes a `.bat` launcher, once the launcher scripts (1.4) replace it.
  - Remove the icons that belong elsewhere, as below. Done (2026-12-13).
- [x] Move the sources into the standard Maven layout with `git mv`, in a separate commit, so history follows the files.
  - Done on 2026-12-13: 1,752 files, each an exact rename, in one commit. The `trunk/` level, a leftover from Subversion, is gone, and the test programs are in `mgui-neuro/src/test/java`.
  - Checked: built from the new folders, the 2,239 class files and 178 resources match the earlier build byte for byte, apart from the files removed on purpose. The app starts and closes cleanly.
  - On the way: the `logs/` rule in `.gitignore` also matched the package `mgui.interfaces.logs`, so it is now anchored to `/mgui-exec/logs/`. `DEADJOE`, an editor's crash dump from 2011, and two Bazaar `.bzrignore` files are deleted.
  - Non-Java files in the source tree (icons, `*.p2d` point shapes) become *resources* in the same package paths.
  - The code loads these through `getResource` (160 places), so they keep working.
  - mgui-exec's sources repeat 19 icons from core and neuro, all identical. Keep one copy of each, since two jars holding the same resource path is ambiguous.
  - Four more icons exist only in mgui-exec. Core's `PipelineFork` loads one of them (`pipelines/pipeline_ns_20.png`), so it moves to core. Nothing loads the other three, so they are deleted.
- [x] Write the parent POM and one POM per module (1.3-3). **Done** on 2026-12-15: `./mvnw verify` builds the five modules from a clean clone ([README](../README.md#building-from-source)). The parent POM sets:
  - `maven.compiler.release=21`
  - the encoding, UTF-8 (converted on 2026-12-13, above)
  - `-Xlint:all` warnings reported but not failing the build. There are 3,509; Maven shows the first 100 of each module. Phase 2 starts with the 230 that can break on a future JDK (2-20) ([concepts](concepts.md#compiler-warnings-report-them-now-fail-on-them-later)).
  - surefire with JUnit 6, JUnit 5's successor with the same API, for every module's tests (confirmed on 2026-12-15; the plan had said 5). The javadoc plugin's version is fixed; generating the javadoc is 1.3-6.
  - the version of every library and plugin, in one place ([concepts](concepts.md#one-parent-pom-one-pom-per-module)); `third-party/` as a repository that fails on a wrong checksum (removed on 2026-12-17, once empty); and a check that the JDK is 21 or later.
  - one date for every file in the jars, so the same commit gives the same jars. With `.gitattributes` checking out the POMs and resources with LF everywhere, builds on Windows and with Linux's line endings give identical jars ([concepts](concepts.md#reproducible-builds)).
  - **Checked:**
    - **The classes** match a `javac` build of the same sources against 1.0.32's jars, but for the debug names of one constructor that `javac` generates. The 144 resources are copied unchanged.
    - **The libraries** are those of the table in 1.2. The libraries' own POMs add 3 more: POI brings XMLBeans and dom4j, and Java 3D's utilities bring JOAL (1.0.32's `jogl/` folder had it too). POI's copies of the JDK's XML APIs (xml-apis, stax-api) and GlueGen's ANTLR are excluded, as nothing uses them ([concepts](concepts.md#what-a-library-brings-along-transitive-dependencies)).
    - **The app** starts and closes, run from the jars and the build's classpath, with JOGL's Windows native files and the two `--add-opens` flags (1.4). The log is as before, but MySQL's and PostgreSQL's drivers aren't found: they come back in 1.2a-4.
- [x] POI from Central brings `xmlbeans`, which 1.0.32 lacked, so the `.xlsx` export starts working. **Checked** on 2026-12-15, with the POI calls the export makes: on the build's classpath, the `.xlsx` file is written and an independent reader (openpyxl) reads the same values back. On 1.0.32's jars, the same calls fail with `NoClassDefFoundError: org/apache/xmlbeans/XmlException`. The `.xls` export worked in both. The CHANGELOG records it.
- [x] Once the POMs exist, remove the Eclipse files from the repository with `git rm --cached`: `.project` and `.classpath` in core and neuro, and `.settings/` in core and exec. **Done** on 2026-12-16 (1.3-4).
  - They came in with the imported history. `.gitignore` already lists them, but an ignore rule doesn't remove files git already has ([concepts](concepts.md#generated-files-dont-belong-in-version-control)).
  - They described the old setup: Java 1.8, a `trunk/src` source folder and per-machine user libraries. Nothing in them was worth keeping.
  - Eclipse and VS Code then set the projects up from the POMs. `--cached` keeps the local copies on disk. `.gitignore` also gains `.factorypath`, which Eclipse writes.
- [x] Add `.github/dependabot.yml` for Maven and GitHub Actions, so Dependabot proposes library updates, and updates of the CI workflow's pinned actions, as pull requests. Its alerts are already on ([github.md](github.md#dependabot)). **Done** on 2027-01-02 (1.3-5): the actions monthly, in one pull request, each release a week old; the libraries' security updates only, with version updates off until the libraries are current (6-1).
  - Most libraries are years out of date, and D6 keeps their versions through phase 1. So group the updates, or limit them to security fixes, until each library's upgrade is planned.
- [ ] Generate javadoc in the build, replacing the committed HTML.
- [ ] Add a check that **every class named in the init files exists**. It is a small test that reads the init files. A plain compile can't catch these, because they are loaded by name. A first manual check found only the 6 commented-out entries.
  - The pipeline libraries (`.proclib`) name classes too, so the test reads them as well. Since 2026-12-14, every class they name exists (1.4).
- [ ] Upgrade the Maven wrapper to 3.4 (1.3-8), which installs Maven with a small Java program, without `unzip` or `curl`. Without `unzip`, as in the Git Bash of GitHub's Windows runners, 3.3.4's `mvnw` fails its checksum check (1.5-3). 3.4.0 came out on 2026-12-25, so wait until it has settled, say a month.

### 1.4 Make it run
- [x] **Start with a short spike:** launch the current code on JDK 21 with Java3D 1.7.2 and JOGL 2.6.0. This is the riskiest step, so it goes first.
  - JOGL on JDK 17+ needs extra JVM flags (`--add-exports`/`--add-opens` for `java.desktop` internals). JDK 24+ also wants `--enable-native-access=ALL-UNNAMED`.
  - Record the exact list in the launcher scripts.
  - **Result** (2026-12-13, on Windows with Temurin 21.0.13): it works. A surface renders properly in a 3D window.
    - The sources compile against Java3D 1.7.2 and JOGL 2.6.0 from Maven Central, with `--release 21`: 1,573 files, 0 errors. The code needs no changes.
    - It needs two flags ([concepts.md](concepts.md#strong-encapsulation-and---add-opens)):
      - `--add-opens java.desktop/sun.awt=ALL-UNNAMED`, for JOGL. Without it, creating a `Canvas3D` fails.
      - `--add-opens java.desktop/java.awt=ALL-UNNAMED`, for Foxtrot, which runs file loading in the background. Without it, loading a surface kills Swing's event thread, and the window stops responding.
    - The icons and other resources (200 files) sit next to the sources, so the build has to copy them (1.3).
    - The init files ask for the NimROD look and feel, which isn't found. The 1.0.32 bundle doesn't ship it either, so the release fell back to Java's look and feel too.
    - A `.tri` surface loads, and renders properly in 3D, with shading, lighting and highlights.
    - Found on the way, both older than the revision (phase 2), with a file that was not a surface (a web page saved as `.obj`): the MNI loader failed, with the error only in the log; and the Wavefront loader reported it loaded, with 0 nodes and 0 faces, without a warning. Neither tells the user the file holds no surface.
    - Once, closing the window hung: `System.exit` waited on AWT's shutdown, which waited on the Windows message thread, blocked in native code. It did not happen again in five more runs, including the same steps. Watch for it in 1.4-2; if it comes back, the likely fix is to free Java3D's resources before exiting.
- [x] Add a one-command run that uses mgui-exec's assets as the working directory, e.g. `mvnw -pl mgui-exec exec:exec`, or a `run` script that does the same.
  - Also put that folder on the classpath, as the release launcher does with `.`. The init file is looked up on the classpath first, then in the working directory.
  - **Done** on 2027-01-02 (1.4-2): `./mvnw -q -pl mgui-exec -am compile exec:exec`, from the repository's root ([README](../README.md#running-from-source)).
    - The exec plugin (`exec-maven-plugin` 3.8.0) starts `MguiStart` in `mgui-exec/`, with that folder on the classpath. That matters beyond the init file: writing a data-source driver looks up `/data_sources/` on the classpath.
    - It passes the spike's two `--add-opens` flags, and `--enable-native-access=ALL-UNNAMED`. Without that, JDK 24 warns when JOGL loads its native files ([concepts.md](concepts.md#native-code-in-a-java-program)).
    - The init file is chosen per system, as 1.0.32's launchers chose it: none on Windows, so the app uses `mgui.default.init`; `mgui.linux.init` on Linux; `mgui.mac.init` on macOS. The three differ: macOS's sets Java's look and feel and the screen-capture snapshot mode. `-Dmgui.init=<file>` picks another.
    - JOGL's native files are now dependencies of mgui-exec, for Windows, Linux (x64 and ARM) and macOS: 1.4 MB in all. JOGL finds the jar for its system next to its own, in the Maven cache as in a zip's `lib/`.
    - Left to the zip (1.6-1): the memory. The run uses Java's default, a quarter of the computer's memory; 1.0.32's launchers set 2 to 5 GB. Also left out, as in the spike, is the Windows launcher's `-Dsun.java2d.dpiaware=false`: since Java 9, Swing scales to the screen by itself (JEP 263). The Windows smoke test (1.4-3) checks how it looks.
    - **Checked on Windows** with Temurin 21.0.13: the main window opened and drew properly, and the log matched the earlier runs: no MySQL or PostgreSQL driver (1.2a-4), and no NimROD look and feel. Closing the window ended the app and the command, with no hang. A probe on the same classpath loaded JOGL's native files and got hardware OpenGL 4. `./mvnw verify` passes all 102 tests.
  - Moving the assets onto the classpath and into a per-user settings folder belongs to phase 3.
- [ ] **Smoke checklist** (manual for now):
  1. The app starts and the main window and side panels appear.
  2. Load a FreeSurfer or GIFTI surface and a NIfTI volume.
  3. Show them in a 3D window and a 2D section window.
  4. Change a colour or transparency attribute; both windows update.
  5. Load vertex data and apply a colour map.
  6. Save the workspace, restart and load it again.
  7. Load a MINC volume. This checks the pure-Java MINC readers (1.2-6).
- [ ] Run the checklist on Windows, then on macOS (Apple Silicon is the most likely to have problems) and Linux.
- [x] Remove the pipeline processes that can't run, and the duplicate `minc-tools` library (decided 2026-12-14, [open decisions](plan.md#open-decisions)). **Done** on 2026-12-14:
  - 40 Java processes named classes that exist nowhere. 19 were in `image.proclib` and `mgui_civet.proclib`, which keep their other entries. Five libraries had nothing else, and are gone: `fsl.proclib` (`mgui-fsl`), `mgui-core.proclib`, `mgui_adni.proclib`, `mgui_fsl.proclib` and `mgui_stats.proclib`.
  - `minc-tools.proclib` is gone. `civet-tools.proclib` declares the same library, with its 8 processes and 3 more, so `minc-tools` has all 11 on every system.
  - Checked with ModelGUI's own loader: 8 libraries and 47 processes, every Java process's class loads, and the other entries are unchanged. On Windows, the panel showed 13 libraries and 84 processes before. No saved pipeline in the repository or the 1.0.32 bundle used what was removed.

### 1.5 Continuous integration
- [x] GitHub Actions: `mvnw verify` on `windows-latest`, `macos-latest` and `ubuntu-latest`, with OpenJDK 21 and 25 (Temurin, through GitHub's own `actions/setup-java`). **Done** on 2027-01-01 (1.5-1, 1.5-3).
  - CI machines have no screen, so CI compiles and runs the non-GUI tests only.
  - A Linux startup smoke test under a virtual display (`xvfb`) can come later.
  - Pin every action to a full commit ID; the repository requires it ([github.md](github.md)). Dependabot keeps the pins current (1.3-5).
  - This matrix is free once the repository is public (0.5). While it is private, CI time comes out of the Team plan's included $18 a month, and a macOS minute costs about 10 Linux minutes. So run only Linux on each pull request until then ([github.md](github.md#actions-minutes)). The repository went public on 2026-12-08, so the matrix is free.
  - **Linux with JDK 21 since 2027-01-01 (1.5-1):** the workflow *Build*, in `.github/workflows/build.yml` ([github.md](github.md#github-actions)). It runs on every pull request and every push to `main`, with its two actions pinned to commit IDs and a read-only token. Its first run built everything and passed all 102 tests, in 34 seconds. Windows, macOS and JDK 25 are 1.5-3.
  - **Windows, macOS and Linux, JDK 21 and 25, since 2027-01-01 (1.5-3):** six jobs, with macOS on Apple Silicon. The first run failed on Windows and macOS, with two findings:
    - **A test that wasn't portable.** The RK4 test pinned a result of `Math.sin` to the bit, and `Math.sin` may differ in the last bit between processors. It now uses `StrictMath`, which doesn't, and one pinned value moved by a bit. The 2009 OSP jar, from the history, and the source files still agree with each other ([concepts.md](concepts.md#the-same-bits-on-every-machine-arithmetic-yes-math-not-always)).
    - **The Maven wrapper on the Windows runners.** Their Git Bash has no `unzip`, so `mvnw` downloaded Maven as a `.tar.gz` and checked it against the `.zip`'s checksum. CI on Windows runs `mvnw.cmd` in PowerShell instead. Wrapper 3.4 doesn't need `unzip`; the upgrade waits until it has settled (1.3-8).
    - After the fixes, all 102 tests pass in every job.
- ~~Run a secret scan (gitleaks) on every pull request.~~ Not needed: GitHub's own secret scanning and push protection are on (2026-12-08).
- [x] Code scanning (CodeQL) on every pull request, every push to `main` and once a week. **Turned on** on 2026-12-15, with GitHub's default setup, which needs no build ([github.md](github.md#code-scanning-on-since-2026-12-15)). Its first scan raised 38 alerts.
- [x] Fix the security bug behind 3 of those alerts (1.5-6). **Done** on 2026-12-15:
  - **The bug ("Zip Slip"):** `IoFunctions`' three extracting functions wrote each file to the target folder plus the name stored in the archive, unchecked. A crafted archive with a name such as `../../file` could write anywhere the user can. Opening a compressed shape model (`.smodz`) reached it.
  - **The fix:** a new helper joins the name to the folder as before, normalises the path, and refuses a name that doesn't land on a file inside the folder. Extraction stops with an `IOException`, which the callers already report. Names that stay inside go exactly where they went before.
  - **The same bug in a library:** jarchivelib 0.6.0 extracts without checking names. Its one use, `IoFunctions.extractTar`, was called by nothing, so both are removed ([concepts.md](concepts.md#static-analysis-finding-bugs-without-running-the-code)).
  - This is a behaviour change, under the exception for security. The CHANGELOG records it.
  - Checked:
    - Built without jarchivelib, only `IoFunctions` changed from the previous build.
    - A test ran 17 cases through the three functions and the shape-model loader, on 10 zip and `.smodz` archives: 2 well-formed, 5 crafted to escape their folder, and 3 with names that fail either way. On the previous build, every crafted archive wrote a file outside its folder, also through the loader. Now each is refused and nothing is written outside. The well-formed archives give the same files as before.
    - The application starts and closes as before.
  - Found while testing, for phase 2: `.smodz` files written on Windows hold full paths, so saving one fails when a path is long (2-14); and extraction reads each file with a single `read` call, which isn't promised to read it all (2-15).
  - The other 35 alerts are narrowing conversions, such as a `double` added to a `float`. They wait for phase 2 (2-13).
- [x] Make the CI checks required in the `main` ruleset, so a pull request can't be merged until they pass. Code scanning's results can be required the same way. **Done** on 2027-01-02 (1.5-4), with both ([github.md](github.md#required-checks-since-2027-01-02)):
  - the six *Build* jobs, each reported by GitHub Actions. The branch needn't be up to date with `main` first.
  - code scanning: CodeQL blocks a pull request that adds a security alert rated high or critical, or any alert of severity "error". The 35 alerts already open block nothing.
- [ ] Turn on GitHub's automatic dependency submission (1.5-7), so Dependabot sees the libraries that other libraries bring along. Today it sees only those the POMs name, and misses XMLBeans and dom4j, which POI brings and which have published vulnerabilities ([github.md](github.md#dependabot)). It runs Maven on Actions: check that its action fits the repository's rule on allowed actions. A settings change, so it needs the maintainer's go-ahead.
  - **Postponed** on 2027-01-02 (the maintainer) until the libraries are upgraded (6-1), and moved to phase 6. For Maven it runs `advanced-security/maven-dependency-submission-action`, which the repository's rule on actions doesn't allow. And a check of all 37 libraries the build resolves found published vulnerabilities only in the two the POMs name, Gson and collections-generic. XMLBeans is now 5.4.1, and dom4j went with POI 6. Instead, the full list is checked against OSV before each release ([github.md](github.md#dependabot)).
- [x] Add a build-status badge to the README. **Done** on 2027-01-02 (1.5-5): under the title, it shows the latest *Build* result on `main`, and links to `main`'s runs.

### 1.6 Packaging (minimal)
- [ ] The build produces a zip (maven-assembly) with `lib/`, the runtime assets and start scripts for Windows, macOS and Linux, including the JVM flags from 1.4.
  - The flags and each system's init file are in mgui-exec's POM (1.4-2), and the native files for all four systems are its dependencies, so one zip can serve every system. The scripts also decide the memory.
  - This replaces `mgui.build.Build` and the hand-made bundles.
- [ ] Attach the zip to a GitHub **pre-release** (`2.0.0-alpha.1`). This replaces `resources.modelgui.org`, which is offline.
  - Before publishing, check every library the build resolves against OSV, as [github.md](github.md#dependabot) describes (2027-01-02).
- [ ] Later (phase 6): native installers with a bundled OpenJDK runtime via `jpackage`. OpenJDK's licence allows that; the installer ships the licence with it.

---

## Risks and how they are handled

| Risk | Mitigation |
|---|---|
| Java3D 1.7.2 / JOGL 2.6.0 misbehaves on modern JDKs: HiDPI scaling on Windows, threading on macOS | This is the first task of 1.4. Fallback: temporarily stay on JDK 17 with the current JOGL. |
| A removal takes away a feature someone still uses | Each removal in phase 1 is decided with you, and the CHANGELOG records it; the 1.0.32 release keeps the old features. The data sources, once due to go, stay (2026-12-15) |
| HDF5 natives are old (2.10.1) and missing for Apple Silicon | **Resolved** on 2026-12-15 (1.2-6): MINC volumes are read in pure Java, with jHDF and ModelGUI's own netCDF reader. |
| Licence problems in vendored jars | Covered by `THIRD-PARTY.md` (1.2) before the first public pre-release |
| Classes loaded by name that compile fine but are missing | The init-file check (1.3) |
| git and OneDrive sync conflicts | Decision D2 |

## Suggested order of work
1. ~~Your input on D1–D7 and 0.2~~ Done 2026-12-03. This includes the JUNG source, and dropping the data sources, reversed on 2026-12-15.
2. 0.1, then 0.3 and 0.4: the repository is created, history imported and cleaned up.
3. 1.1 to 1.3: it builds with Maven from a clean clone.
4. 1.4: it runs (spike first) and passes the smoke checklist.
5. 1.5, 1.6 and 0.5: CI, the zip and the README. Phase 1 is done.

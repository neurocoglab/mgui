# Detailed plan: phases 0 (housekeeping) and 1 (build and run)

Status: proposal, 2026-12-03. Part of [plan.md](plan.md).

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
- **`mgui-security.jar`: no source anywhere.** It holds 3 classes (`StringEncrypter`, its `EncryptionException` and `SecureDataSourceFunctions`) used by 7 core files for data-source password encryption.
- **`jung-fork-2.3.2.jar` is a fork of the JUNG graph library, origin unknown.** mgui-neuro's old Eclipse classpath pointed at a `/jung` source project. 18 core files use it.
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

**Tools on this machine:** JDK 8, 17 and 24 (17 is on the PATH), plus git, the GitHub CLI and Python. No Maven or Gradle.

---

## Decisions to confirm before starting

Each has a recommended default. Change any you disagree with.

| # | Decision | Recommended | Why |
|---|---|---|---|
| D1 | Repository layout | **One new multi-module repository**, with the full git history of mgui-core, mgui-exec and mgui-neuro imported, plus the mgui-minc sources | During the overhaul, changes to core ripple into neuro. One repository lets them land together, with one build and one CI. |
| D2 | Where the repository lives | The repository *is* the base folder. Keep the working copy at a local, non-synced path (e.g. `C:\Users\atypi\dev\mgui-revision`), with GitHub as the backup, and move `docs/` into the repository. | git and OneDrive can conflict. If you'd rather stay in OneDrive, it is workable on a single machine. |
| D3 | Build tool | **Maven**, with the Maven wrapper (`mvnw`) committed | It is declarative and conventional, Eclipse imports it natively, and nothing needs installing because the wrapper downloads Maven. |
| D4 | Java version | **Java 21 LTS** as the target, with CI also run on 25 LTS | Java3D and JOGL are widely used on 21. Moving to 25 later is trivial. JDK 17, already installed, works for the first steps. |
| D5 | Version and naming | `2.0.0-SNAPSHOT`. **Keep the `mgui.*` package names** for now. | 2.0 signals the reorganization. Renaming packages would touch every file for no functional gain, so it is deferred. |
| D6 | Library versions in phase 1 | **The same versions as today** wherever they are on Maven Central, then upgrade one at a time in later phases. Exception: Java3D and JOGL must move to 1.7.2 and 2.6.0. | Keeps "it builds" separate from "it behaves differently". |
| D7 | GitHub | Create a new repository, e.g. `neurocoglab/mgui`. Archive the three old repositories, with a pointer in their READMEs, once the new one builds. | The old history stays readable, and there is one place for issues. The 13 open issues would move over. |

---

## Phase 0: housekeeping

**Done when:** one repository holds all the modules with their history. Every local change and missing source is accounted for, and the junk is gone.

### 0.1 Secure the current state
- [ ] Decide what to do with each pending local change:

  | Repository | Change | Proposal |
  |---|---|---|
  | core | init-file line split | keep |
  | core | `StringTokenizer(params, " ")` | keep |
  | core | deleted `.DS_Store` files | keep |
  | core | `.project` | drop |
  | exec | experimental init edit (`?`, `#`) | discard unless you remember why it was made |
  | exec | session logs | not versioned |
  | neuro | `.classpath` / `.gitignore` | drop: Maven generates these |
  | neuro | untracked MINC files | move to the mgui-minc module (0.4) |

- [ ] Tag the current `master` of each old repository as `legacy-final`.
  - The core repository could additionally get `v1.0.33`, matching the javadoc.
  - Pushing the tags is an outward-facing step and waits for your go-ahead.

### 0.2 Recover missing sources (needs your input)
- [ ] **mgui-security:**
  - Do you have the source somewhere: another machine, a Launchpad branch, or a private repository?
  - If not, decompile the jar (your own code; 12 class files) with a decompiler such as Vineflower or CFR, review it and add it as source.
  - Note: the key handling (`setDataSourceKey` in the init file) and the cipher should be reviewed in a later phase. This is likely old-style encryption.
- [ ] **jung-fork-2.3.2:**
  - Is this your fork, and is the source available?
  - If not, vendor the jar for now (see 1.2) and plan the move to a maintained graph library later.
- [ ] **mgui-minc history:**
  - The Launchpad Bazaar branch may hold history.
  - If it matters, convert it with Breezy (`pip install breezy`, then `brz fast-export`).
  - Otherwise, import the current files only: 3 classes and 2 `main()`-style test programs.
- [ ] **Sample data** for testing. The wiki's sample-data download is offline.
  - The 1.0.32 bundle has `data/` and `atlases/` folders.
  - Do you have other test data: FreeSurfer, GIFTI, NIfTI, MINC?

### 0.3 Create the repository
- [ ] Create the repository at the agreed location (D2) and move `docs/` into it.
- [ ] Import each old repository's history into its own subfolder.
  - Use `git filter-repo --to-subdirectory-filter <module>` on a fresh clone, then merge with `--allow-unrelated-histories`.
  - `git log --follow` keeps working on every file.
- [ ] Add the mgui-minc sources as a commit, or as converted history (0.2).
- [ ] Add a `.gitignore` covering `target/`, the Eclipse files (`.classpath`, `.project`, `.settings/`), `bin/`, `logs/` and `*.bak*`.

### 0.4 Clean up
Make each item its own commit, so any one can be reverted.
- [ ] Delete the `.bak*` files (26 in core, 1 in neuro), `.DS_Store` and exec's leftover `trunk/.bzr`.
- [ ] Remove the generated javadoc (`doc/`) from version control. The build will generate it (1.3).
- [ ] **Keep one copy of the runtime assets**, in mgui-exec.
  - Diff the two `mgui.default.init` files first and merge any real differences.
  - Also bring in core's init-line fix.
- [ ] **MINC in one place:** put the volume classes in the mgui-minc module only and remove the untracked copies from neuro.
  - The MINC classes depend only on core, so mgui-minc depends on core plus HDF5.
- [ ] Apply the known fixes:
  - the init-line split
  - the tokenizer change
  - the `AttributeList` sort fix, which makes the code compile with standard `javac`
- [ ] Remove the dead demo code:
  - the `au.edu.unsw.cse` applet demos (`Applet3d`, `AppletHull`, `AnimationWidget`, `FakeAppletStub`), keeping the convex-hull algorithm itself
  - `Texture3DTest`

### 0.5 Document
- [ ] Root `README.md`: what ModelGUI is, the module map, and how to build and run. It starts small and grows in phase 1.
- [ ] Start a `CHANGELOG.md`.
- [ ] Bring `thirdparty.txt` into a `THIRD-PARTY.md` with each library's licence (see 1.2).

---

## Phase 1: build and run

**Done when:**
- `mvnw verify` passes in CI on Windows, macOS and Linux with JDK 21.
- The app starts from a fresh clone with one command and passes the smoke checklist (1.4) on Windows and at least one other OS.
- Every dependency either comes from Maven Central or is a documented, vendored third-party jar.
- A downloadable zip is attached to a GitHub pre-release.

### 1.1 Toolchain
- [ ] Install JDK 21, e.g. Eclipse Temurin. JDK 17 is fine until then.
- [ ] Commit the Maven wrapper (`mvnw`, `mvnw.cmd`), so Maven never needs installing.
- [ ] Check that the project imports cleanly in Eclipse (m2e) and in VS Code (the Java extension pack reads Maven).

### 1.2 Dependencies
**Principle:** same version, from Maven Central where it exists. Jars not on Central go into an **in-repository Maven folder** (`third-party/`) with their licence files. They are declared like any other dependency, so later replacements are one-line changes.

Notes on the table:
- "Not on Central?" means I believe the jar isn't published there; confirm in 1.2.
- Every Maven coordinate below comes from memory and needs checking as the first task of 1.2.

| Current jar | Used by | Phase 1 action |
|---|---|---|
| `java3d/` (j3dcore, j3dutils, vecmath) | core 63+19+157 files, neuro, minc | Central `org.jogamp.java3d` **1.7.2**. Check that it brings JOGL 2.6.0 and its native files correctly. |
| `jogl/` (2.4.0-rc, about 130 jars) | only through Java3D | Comes in through Java3D. Delete the folder. |
| Jama (inside `camino.jar`, plus `Jama-1.0.2_2.jar`) | core 20 files | Central (`gov.nist.math:jama`) |
| `camino.jar` | neuro (Camino integration) only | Not on Central? Vendor it, as a neuro-only dependency. |
| `jung-fork-2.3.2.jar` | core 18 files | Vendor it, or build from source if found (0.2) |
| `collections-generic-4.01` | core 15 files (and JUNG) | Central |
| `foxtrot-core-4.0` | core 26, neuro 9 | Central |
| `sgt_v30.jar` (NOAA plots) | core 10 | Not on Central? Vendor it. |
| `osp.jar` (Open Source Physics) | core 4, neuro 3 | Not on Central? Vendor it. |
| `jeplite.jar` | core 4 | Not on Central? Vendor it. |
| `colt`, `commons-compress`, `commons-io`, `commons-lang3`, `commons-math3`, `gson`, `jarchivelib`, `obj` (javagl) | 1–3 files each | Central, same versions |
| `poi`, `poi-ooxml` (3.10.1) | core 1 | Central, same version. The upgrade comes later. |
| `jai_core`, `jai_codec` | core 1 call (image overlay) | **Replace that call with Java2D** and drop JAI, which isn't on Central and is discontinued. |
| `jhdf*` (HDF 2.10.1, plus native files) | mgui-minc and neuro's MINC readers | Vendor it, within the mgui-minc module only. Natives are shipped per platform. |
| `mgui-minc.jar` | — | Replaced by the mgui-minc module |
| `mgui-security.jar` | core 7 | Replaced by recovered source (0.2) |
| `mysql-connector 5.1.7`, `postgresql 9.0` | loaded by name at runtime | Central, as *runtime* dependencies of mgui-exec |
| `niftijlib`, `commons-math-1.2`, `commons-math3` javadoc jar | nothing | Drop. Core has its own `Nifti1Dataset`. |
| `commons-codec`, `commons-collections`, `commons_logging` | nothing directly | Drop. Maven pulls them in automatically wherever another library needs them. |

- [ ] Write `THIRD-PARTY.md`: each library, its version, licence and source. Check that the licences are compatible with GPLv3, especially Camino, SGT, OSP and jeplite.

### 1.3 Modules and build files
```
mgui/                      ← repository root (the base folder)
├─ pom.xml                 parent: Java release, dependency versions, plugins
├─ mgui-core/              jar: src/main/java, src/main/resources (icons, *.p2d, …)
├─ mgui-neuro/             jar, depends on core (+ camino)
├─ mgui-minc/              jar, depends on core (+ HDF5, natives); optional
├─ mgui-exec/              launchers + runtime assets (init/, cmaps/, …); depends on core and neuro (minc optional)
├─ third-party/            vendored jars as a file-based Maven repository
└─ docs/
```
- [ ] Move the sources into the standard Maven layout with `git mv`, in a separate commit, so history follows the files.
  - Non-Java files in the source tree (icons, `*.p2d` point shapes) become *resources* in the same package paths.
  - The code loads these through `getResource` (160 places), so they keep working.
- [ ] The parent POM sets:
  - `maven.compiler.release=21`
  - the encoding: verify what the sources are (likely Windows-1252 or Latin-1) and convert them to UTF-8 in one commit
  - `-Xlint` warnings reported but not failing the build
  - surefire (JUnit 5) and the javadoc plugin
- [ ] Generate javadoc in the build, replacing the committed HTML.
- [ ] Add a check that **every class named in the init files exists**. It is a small test that reads the init files. A plain compile can't catch these, because they are loaded by name. A first manual check found only the 6 commented-out entries.

### 1.4 Make it run
- [ ] **Start with a short spike:** launch the current code on JDK 21 with Java3D 1.7.2 and JOGL 2.6.0. This is the riskiest step, so it goes first.
  - JOGL on JDK 17+ needs extra JVM flags (`--add-exports`/`--add-opens` for `java.desktop` internals). JDK 24+ also wants `--enable-native-access=ALL-UNNAMED`.
  - Record the exact list in the launcher scripts.
- [ ] Add a one-command run that uses mgui-exec's assets as the working directory, e.g. `mvnw -pl mgui-exec exec:exec`, or a `run` script that does the same.
  - Moving the assets onto the classpath and into a per-user settings folder belongs to phase 3.
- [ ] **Smoke checklist** (manual for now):
  1. The app starts and the main window and side panels appear.
  2. Load a FreeSurfer or GIFTI surface and a NIfTI volume.
  3. Show them in a 3D window and a 2D section window.
  4. Change a colour or transparency attribute; both windows update.
  5. Load vertex data and apply a colour map.
  6. Save the workspace, restart and load it again.
  7. Optional: load a MINC volume (the HDF5 natives load).
- [ ] Run the checklist on Windows, then on macOS (Apple Silicon is the most likely to have problems) and Linux.

### 1.5 Continuous integration
- [ ] GitHub Actions: `mvnw verify` on `windows-latest`, `macos-latest` and `ubuntu-latest`, with JDK 21 and 25.
  - CI machines have no screen, so CI compiles and runs the non-GUI tests only.
  - A Linux startup smoke test under a virtual display (`xvfb`) can come later.
- [ ] Add a build-status badge to the README.

### 1.6 Packaging (minimal)
- [ ] The build produces a zip (maven-assembly) with `lib/`, the runtime assets and start scripts for Windows, macOS and Linux, including the JVM flags from 1.4.
  - This replaces `mgui.build.Build` and the hand-made bundles.
- [ ] Attach the zip to a GitHub **pre-release** (`2.0.0-alpha.1`). This replaces `resources.modelgui.org`, which is offline.
- [ ] Later (phase 6): native installers with a bundled Java runtime via `jpackage`.

---

## Risks and how they are handled

| Risk | Mitigation |
|---|---|
| Java3D 1.7.2 / JOGL 2.6.0 misbehaves on modern JDKs: HiDPI scaling on Windows, threading on macOS | This is the first task of 1.4. Fallback: temporarily stay on JDK 17 with the current JOGL. |
| mgui-security source can't be found | Decompile it (12 classes, your own code) |
| HDF5 natives are old (2.10.1) and missing for Apple Silicon | Keep mgui-minc optional. Later candidate: **jHDF** (`io.jhdf`), a pure-Java HDF5 reader that needs no native files. MINC2 is HDF5-based. |
| Licence problems in vendored jars | Covered by `THIRD-PARTY.md` (1.2) before the first public pre-release |
| Classes loaded by name that compile fine but are missing | The init-file check (1.3) |
| git and OneDrive sync conflicts | Decision D2 |

## Suggested order of work
1. **Your input:** the decisions D1–D7, and the 0.2 questions (security source, JUNG fork, minc history, sample data).
2. 0.1, then 0.3 and 0.4: the repository is created, history imported and cleaned up.
3. 1.1 to 1.3: it builds with Maven from a clean clone.
4. 1.4: it runs (spike first) and passes the smoke checklist.
5. 1.5, 1.6 and 0.5: CI, the zip and the README. Phase 1 is done.

// The revision's action items: status, dependencies and effort. index.html reads this file
// (and rereads it every 20 s, so an open page picks up edits).
//
// One task per row. Fields:
//   id       unique: <section>-<n> (1.4-2), or dec-<topic> for an open decision
//   phase    0–6, as in plan.md;  section  one of `sections` below
//   title    what gets done, in a line;  notes  anything worth knowing (backticks and **bold** work)
//   type     task (the default) | decision | ask (an outward-facing step that needs your go-ahead,
//            see CLAUDE.md) | you (hands-on: only you can do it, e.g. test on your Mac)
//   status   open | progress | blocked | done
//            An open task whose needs aren't all done shows as "blocked" by them; don't set
//            blocked for that. Set blocked only for something outside the list, and say what
//            in `blockedBy`.
//   needs    ids of the tasks that must be done first
//   effort   estimated working days (yours, including review); null = open-ended, not scheduled
//   left     days still to go on a task in progress (default: its effort)
//   spent    days it actually took, once done (a day is 8 working hours). Done tasks with
//            both effort and spent show how good the estimates are, which tells you what
//            buffer to use.
//   prio     lower is scheduled sooner among tasks that are ready (default 0)
//   doneOn   when it was finished (ISO date);  pr  its pull request number
//   ref      the plan section it comes from: a path under docs/, with an optional #anchor
window.TRACKER_DATA = {
  asOf: "2026-12-15",
  repo: "https://github.com/neurocoglab/mgui",

  // The timetable's assumptions. The page lets you try 1, 1.5 or 2 days a week, and other buffers.
  capacity: {
    daysPerWeek: 1.5,
    buffer: 0.25,       // added to every estimate: estimates are usually optimistic
    // Weeks with less time. A break covers every week whose Monday to Friday it touches.
    // Dates are YYYY-MM-DD, or MM-DD for a break that comes back every year.
    breaks: [
      { from: "2026-12-07", to: "2026-12-18", daysPerWeek: 0.5, what: "Other deadlines" },
      { from: "12-21", to: "01-03", daysPerWeek: 0, what: "Christmas and New Year" },
      { from: "07-27", to: "08-14", daysPerWeek: 0, what: "Summer, three weeks (a guess: change it to yours)" },
    ],
  },

  phases: ["Housekeeping", "Build and run", "Safety net", "Decouple", "Separate model and view", "New 3D backend", "Modernize and develop"],

  // In the order the timetable shows them
  sections: [
    ["0.1", "Secure the current state"],
    ["0.2", "Recover missing sources"],
    ["0.3", "Create the repository"],
    ["0.4", "Clean up"],
    ["0.5", "Document"],
    ["dec", "Open decisions"],
    ["1.1", "Toolchain"],
    ["1.2", "Dependencies"],
    ["1.2a", "Keep the data sources"],
    ["1.3", "Modules and build files"],
    ["1.4", "Make it run"],
    ["1.5", "Continuous integration"],
    ["1.6", "Packaging"],
    ["2", "Safety net"],
    ["2a", "CSV and Excel data sources"],
    ["3", "Decouple"],
    ["4", "Separate model and view"],
    ["5", "New 3D backend"],
    ["6", "Modernize and develop"],
  ],

  // Milestones: done when every task in `needs` is done. `target` is the month the timetable in
  // plan.md aims for; the page compares it with the projection.
  milestones: [
    { id: "M0", what: "The repository is public, with secret scanning on", needs: ["0.5-3", "0.5-4"], target: "2026-12" },
    { id: "M1", what: "It builds with Maven from a clean clone", needs: ["1.3-3"], target: "2027-03" },
    { id: "M2", what: "It runs on Windows with one command", needs: ["1.4-3"], target: "2027-04" },
    { id: "M3", what: "Phase 1 done: 2.0.0-alpha.1 pre-release", needs: ["1.6-2"], target: "2027-05" },
    { id: "M4", what: "Phase 2 done: tests for the geometry and the file readers", needs: ["2-3", "2-4", "2-5", "2-6", "2-7", "2-8"], target: "2027-08" },
    { id: "M5", what: "Phase 3 done: decoupled", needs: ["3-1", "3-2", "3-3", "3-4"], target: "2027-12" },
    { id: "M6", what: "Phase 4 done: model and view separated", needs: ["4-1", "4-2", "4-3"], target: "2028-05" },
    { id: "M7", what: "Phase 5 done: on the new 3D backend", needs: ["5-1", "dec-3d", "5-3"], target: "2028-11" },
  ],

  tasks: [
    // ---------- Phase 0: housekeeping ----------
    { id: "0.1-1", phase: 0, section: "0.1", title: "Decide what to do with each pending local change", status: "done", doneOn: "2026-12-03", ref: "plan-phase-0-1.md#01-secure-the-current-state" },
    { id: "0.1-2", phase: 0, section: "0.1", type: "ask", title: "Archive the old repositories: a pointer in each README, a `legacy-final` tag, then archive (D7)", status: "done", doneOn: "2026-12-08", needs: ["0.1-3"], effort: 0.5,
      notes: "The JUNG fork too. Done right after going public, not once the new repository builds: D7 changed. No `v1.0.33` for core.", ref: "plan-phase-0-1.md#01-secure-the-current-state" },
    { id: "0.1-3", phase: 0, section: "0.1", type: "ask", title: "Move the 13 open issues from the old repositories to neurocoglab/mgui", status: "done", doneOn: "2026-12-08", needs: ["0.5-3"], effort: 0.5,
      notes: "All 13 moved, without closing any first: now #8 to #20.", ref: "plan-phase-0-1.md#decisions-to-confirm-before-starting" },
    { id: "0.1-4", phase: 0, section: "0.1", type: "you", title: "Settle the two published passwords (moot: they protected nothing real)", status: "done", doneOn: "2026-12-08",
      notes: "The CoCoMac `root` password and the one in `mysql.driver`. **Moot**: `mgui-security` was experimental and never protected real credentials, so neither needs changing.", ref: "security.md#the-problems-are-moot-2026-12-08" },
    { id: "0.2-1", phase: 0, section: "0.2", title: "Find the missing sources: mgui-security (inside its jar), the JUNG fork, mgui-minc", status: "done", doneOn: "2026-12-03", ref: "plan-phase-0-1.md#02-recover-missing-sources" },
    { id: "0.3-1", phase: 0, section: "0.3", title: "Create the repository and import the history of core, exec and neuro", status: "done", doneOn: "2026-12-03", ref: "plan-phase-0-1.md#03-create-the-repository" },
    { id: "0.3-2", phase: 0, section: "0.3", title: "Import the JUNG fork as `jung/`, with its history", status: "done", doneOn: "2026-12-03", ref: "plan-phase-0-1.md#03-create-the-repository" },
    { id: "0.3-3", phase: 0, section: "0.3", title: "Remove the second stored password from the whole history", status: "done", doneOn: "2026-12-03", ref: "security.md" },
    { id: "0.3-4", phase: 0, section: "0.3", title: "Create neurocoglab/mgui (private); push `main` and the tag", status: "done", doneOn: "2026-12-03", ref: "plan-phase-0-1.md#03-create-the-repository" },
    { id: "0.3-5", phase: 0, section: "0.3", title: "Work through branches and pull requests; rulesets, locked-down Actions, Dependabot alerts", status: "done", doneOn: "2026-12-04", pr: 1, ref: "github.md" },
    { id: "0.4-1", phase: 0, section: "0.4", title: "Delete the backups, `.DS_Store` files, Bazaar leftovers and generated javadoc", status: "done", doneOn: "2026-12-03", ref: "plan-phase-0-1.md#04-clean-up" },
    { id: "0.4-2", phase: 0, section: "0.4", title: "Keep one copy of the runtime assets, in mgui-exec", status: "done", doneOn: "2026-12-03", ref: "plan-phase-0-1.md#04-clean-up" },
    { id: "0.4-3", phase: 0, section: "0.4", title: "Move the MINC classes into mgui-neuro", status: "done", doneOn: "2026-12-03", ref: "plan-phase-0-1.md#04-clean-up" },
    { id: "0.4-4", phase: 0, section: "0.4", title: "Apply the known fixes: it compiles with JDK 17's `javac`", status: "done", doneOn: "2026-12-03", ref: "plan-phase-0-1.md#04-clean-up" },
    { id: "0.4-5", phase: 0, section: "0.4", title: "Remove the dead demo code: the applets, `Texture3DTest`, the VRML export", status: "done", doneOn: "2026-12-03", ref: "plan-phase-0-1.md#04-clean-up" },
    { id: "0.5-1", phase: 0, section: "0.5", title: "README, CHANGELOG, THIRD-PARTY.md, SECURITY.md and one LICENSE", status: "done", doneOn: "2026-12-04", pr: 3, ref: "plan-phase-0-1.md#05-document" },
    { id: "0.5-2", phase: 0, section: "0.5", title: "Record OpenJDK, not Oracle's JDK, as the target (D4)", status: "done", doneOn: "2026-12-08", pr: 6, effort: 0.25,
      notes: "In plan-phase-0-1.md (D4), THIRD-PARTY.md, the README and concepts.md.", ref: "plan-phase-0-1.md#decisions-to-confirm-before-starting" },
    { id: "0.5-5", phase: 0, section: "0.5", title: "This tracker, and the timetable in plan.md", status: "done", doneOn: "2026-12-08", pr: 21, effort: 1, spent: 0.14,
      notes: "Built and reviewed in 67 minutes (15:03 to 16:10).", ref: "plan.md#timetable" },
    { id: "0.5-3", phase: 0, section: "0.5", type: "ask", title: "Make neurocoglab/mgui public", status: "done", doneOn: "2026-12-08", needs: ["0.5-1"], effort: 0.1, ref: "plan-phase-0-1.md#05-document" },
    { id: "0.5-4", phase: 0, section: "0.5", type: "ask", title: "Turn on secret scanning, push protection and private vulnerability reporting", status: "done", doneOn: "2026-12-08", pr: 7, needs: ["0.5-3"], effort: 0.25,
      notes: "Non-provider patterns and validity checks are on too. The first scan of the whole history found no secrets.", ref: "github.md#security-features-on-since-2026-12-08" },

    // ---------- Open decisions ----------
    { id: "dec-2fa", phase: 0, section: "dec", type: "decision", title: "Require two-factor authentication in neurocoglab?", status: "blocked", effort: null,
      blockedBy: "the maintainer to take it up again (postponed on 2026-12-08)",
      notes: "Postponed on 2026-12-08; about 0.25 days when taken up. It protects every repository in the organisation, but GitHub removes members who haven't set it up: warn the 8 other members first.", ref: "github.md" },
    { id: "dec-scope", phase: 1, section: "dec", type: "decision", title: "Which subsystems stay: dynamic models and neuron components, Camino integration, videos?", status: "done", doneOn: "2026-12-14", effort: 0.25, spent: 0.03,
      notes: "Camino goes in phase 1 (1.2-10); videos stay; the dynamic-model simulations go in phase 2, with OSP (2-8).", ref: "plan.md#open-decisions" },
    { id: "dec-codeql", phase: 1, section: "dec", type: "decision", title: "Turn on code scanning (CodeQL): now, or once the password code is replaced (1.2a-2)?", status: "done", doneOn: "2026-12-15", pr: 53, effort: 0.1, spent: 0.02,
      notes: "Turned on on 2026-12-15, once the password code was replaced: GitHub's default setup, on every pull request, every push to `main` and weekly. The first scan raised 38 alerts: 3 for a security bug (1.5-6) and 35 narrowing conversions (2-13).", ref: "github.md#code-scanning-on-since-2026-12-15" },
    { id: "dec-assets", phase: 1, section: "dec", type: "decision", title: "Commit the assets found only in the 1.0.32 bundle to mgui-exec?", status: "open", effort: 0.25,
      notes: "`node_shapes/default.shapes` (centred `cross`, plus `cross2`) and two colour maps. Needed before the zip (1.6) ships the assets.", ref: "plan.md#open-decisions" },
    { id: "dec-pipelines", phase: 1, section: "dec", type: "decision", title: "The pipeline libraries: restore or remove the 40 processes whose classes don't exist, and remove the duplicate `minc-tools` library?", status: "done", doneOn: "2026-12-14", effort: 0.25, spent: 0.02,
      notes: "Remove both (1.4-6): the missing classes weren't found anywhere. Both problems were older than the revision.", ref: "plan.md#open-decisions" },
    { id: "dec-sgt", phase: 1, section: "dec", type: "decision", title: "SGT's licence adds conditions the GPL doesn't have: add a permission to ModelGUI's licence, or replace SGT?", status: "done", doneOn: "2026-12-14", pr: 48, needs: ["1.2-9"], effort: 0.25, spent: 0.07,
      notes: "Decided: remove SGT and its two plot types now (1.2-13), and write ModelGUI's own plotting later, for plot windows, 2D sections and 3D windows. JFreeChart was considered: it would serve plot windows only.", ref: "../THIRD-PARTY.md#open-licence-questions" },
    { id: "dec-datasources", phase: 1, section: "dec", type: "decision", title: "Keep the database data sources after all, reversing their removal (decided 2026-12-03)?", status: "done", doneOn: "2026-12-15", pr: 50, needs: ["1.2a-1"], spent: 0.03,
      notes: "Kept. The main reason for the removal, `mgui-security`'s published keys, was moot from 2026-12-08, and the old drivers can be upgraded. 1.2a-2 now replaces only the password code. CSV and Excel files followed (dec-csvexcel).", ref: "data-sources.md#why-they-stay" },
    { id: "dec-csvexcel", phase: 1, section: "dec", type: "decision", title: "Connect to CSV and Excel files as databases: read-only, or read and write?", status: "done", doneOn: "2026-12-15", pr: 50, needs: ["dec-datasources"], spent: 0.06,
      notes: "Read and write, in phase 2 (2a): an in-memory HSQLDB database holds the tables while they are open, and saving writes them back, keeping a backup. CsvJdbc (read-only) was tested; HSQLDB's text tables, SQLSheet, DuckDB and commercial drivers were considered.", ref: "data-sources.md#csv-and-excel-files-decided-2026-12-15" },

    // ---------- Phase 1: build and run ----------
    { id: "1.1-1", phase: 1, section: "1.1", type: "you", title: "Install OpenJDK 21 (Eclipse Temurin)", status: "done", doneOn: "2026-12-08", effort: 0.15, spent: 0.05,
      notes: "Temurin 21.0.13.1, through winget. Its installer also set `JAVA_HOME` and put it first on the `PATH`. The sources compile with it, 0 errors.", ref: "plan-phase-0-1.md#11-toolchain" },
    { id: "1.1-2", phase: 1, section: "1.1", title: "Commit the Maven wrapper (`mvnw`, `mvnw.cmd`)", status: "done", doneOn: "2026-12-13", pr: 36, effort: 0.25, spent: 0.02,
      notes: "Script-only wrapper 3.3.4, pinned to Maven 3.9.16 by version and SHA-256.", ref: "plan-phase-0-1.md#11-toolchain" },
    { id: "1.1-3", phase: 1, section: "1.1", type: "you", title: "Check that the project imports cleanly in Eclipse and in VS Code", status: "open", needs: ["1.3-3"], effort: 0.5, ref: "plan-phase-0-1.md#11-toolchain" },
    { id: "1.1-4", phase: 1, section: "1.1", type: "you", title: "Remove Oracle JDK 17", status: "open", needs: ["1.1-1"], effort: 0.1,
      notes: "Oracle JDK 17.0.12 has had no security fixes since October 2024. Kept installed for now; its `PATH` entry was removed on 2026-12-08.", ref: "plan-phase-0-1.md#11-toolchain" },
    { id: "1.2-1", phase: 1, section: "1.2", title: "Replace `GridSampleModel` with the JDK's class, and drop Colt", status: "done", doneOn: "2026-12-04", pr: 4, ref: "plan-phase-0-1.md#12-dependencies" },
    { id: "1.2-2", phase: 1, section: "1.2", title: "Drop the unreachable `.vol` volume format", status: "done", doneOn: "2026-12-04", pr: 5, ref: "plan-phase-0-1.md#12-dependencies" },
    { id: "1.2-3", phase: 1, section: "1.2", title: "Check every library's Maven coordinates and version on Maven Central", status: "done", doneOn: "2026-12-13", pr: 35, effort: 0.5, spent: 0.02,
      notes: "Checked by checksum; recorded in THIRD-PARTY.md. The rest come from Central at the same version, except Camino, OSP, SGT and JEP Lite, which are vendored.", ref: "plan-phase-0-1.md#12-dependencies" },
    { id: "1.2-4", phase: 1, section: "1.2", title: "Drop JAI: remove its one use, the image overlay in `VolumeFunctions`", status: "done", doneOn: "2026-12-14", pr: 49, effort: 0.5, spent: 0.02,
      notes: "Planned as a port to Java 2D. But nothing called the method, and run with JAI it never overlaid anything, so it was removed. Built without JAI's jars, the classes are unchanged apart from the missing method.", ref: "plan-phase-0-1.md#12-dependencies" },
    { id: "1.2-5", phase: 1, section: "1.2", title: "Vendor the jars not on Central in `third-party/`, with their licence files", status: "done", doneOn: "2026-12-14", pr: 46, needs: ["1.2-3", "dec-scope"], effort: 0.5, spent: 0.03,
      notes: "SGT and OSP, as a Maven repository with checksums and licence files. Maven 3.9.16 resolves them, and fails on a checksum mismatch. JEP Lite is built from source instead (1.2-11).", ref: "plan-phase-0-1.md#12-dependencies" },
    { id: "1.2-6", phase: 1, section: "1.2", title: "Read MINC2 volumes with pure-Java jHDF instead of the native HDF5 library", status: "open", needs: ["1.2-14"], effort: 1.5,
      notes: "One class, `MincVolumeMetadata`, and the test `Hdf5Tests`. Check it with an equivalence test: the old reader, with the 1.0.32 bundle's native files, and jHDF on the same files. It doesn't wait for the POMs: the trial build can take jHDF's jar from Central. Fallback: vendor HDF 2.10.1 with its native files (no Apple Silicon).", ref: "plan-phase-0-1.md#12-dependencies" },
    { id: "1.2-14", phase: 1, section: "1.2", type: "you", title: "Find a few MINC2 volumes to test 1.2-6 with", status: "open", effort: 0.25,
      notes: "MINC 2.0 files (`.mnc`, HDF5 inside): ModelGUI doesn't read MINC 1.0. The 1.0.32 bundle has none. A few data types and sizes help. If none of your own can be used, the MNI publishes its ICBM 2009 templates as MINC2: check their terms before any goes into the repository.", ref: "plan-phase-0-1.md#12-dependencies" },
    { id: "1.2-7", phase: 1, section: "1.2", title: "Licence question 1: the convex-hull code's terms", status: "open", effort: 0.5,
      notes: "Look for Tim Lambert's terms in web archives, or ask him (asking is outward-facing: your go-ahead). Correct the headers. Without terms, the hull code is replaced in phase 2 (2-4).", ref: "../THIRD-PARTY.md#open-licence-questions" },
    { id: "1.2-8", phase: 1, section: "1.2", title: "Licence question 3: JEP Lite, GPL 2 only?", status: "done", doneOn: "2026-12-14", effort: 1, spent: 0.01,
      notes: "No: its source headers say GPL 2 or later. The issue is ModelGUI's modified build, whose source is lost: 1.2-11 builds it from source.", ref: "../THIRD-PARTY.md#open-licence-questions" },
    { id: "1.2-9", phase: 1, section: "1.2", title: "Licence question 4: the Scientific Graphics Toolkit (SGT)", status: "done", doneOn: "2026-12-14", effort: 0.5, spent: 0.01,
      notes: "Found in the Internet Archive: the U.S. Department of Commerce's Software License for EPIC Software. It allows redistribution; whether its conditions fit the GPL is dec-sgt.", ref: "../THIRD-PARTY.md#open-licence-questions" },
    { id: "1.2-10", phase: 1, section: "1.2", title: "Remove the Camino integration (mgui-neuro) and its pipeline library", status: "done", doneOn: "2026-12-14", pr: 40, needs: ["dec-scope"], effort: 0.25, spent: 0.05,
      notes: "26 files, 5 resources and `camino.proclib`. The library's processes couldn't run in 1.0.32, which didn't include `camino.jar`. `TimedTest` moved out of the package. The build no longer needs the jar.", ref: "plan-phase-0-1.md#12-dependencies" },
    { id: "1.2-13", phase: 1, section: "1.2", title: "Remove SGT, its two plot types and the Plot window", status: "done", doneOn: "2026-12-14", pr: 48, needs: ["dec-sgt"], effort: 0.25, spent: 0.02,
      notes: "18 files in `mgui.interfaces.plots.sgt`, the init-file lines, and SGT in `third-party/`. The plot framework stays for the new code. Built without the jar, the other classes are unchanged.", ref: "plan-phase-0-1.md#12-dependencies" },
    { id: "1.2-11", phase: 1, section: "1.2", title: "Build JEP Lite from source: Central's 0.8.7a, with ModelGUI's `max`, `min` and `JEP.setVarValue`", status: "done", doneOn: "2026-12-14", pr: 47, needs: ["1.2-8"], effort: 0.5, spent: 0.15,
      notes: "In `jeplite/`. A fourth change came to light: a variable named `enum`, renamed so the source compiles. Built with Eclipse's compiler, as the old jar was, the classes match it apart from line numbers; 75 expressions give the same results.", ref: "plan-phase-0-1.md#12-dependencies" },
    { id: "1.2-12", phase: 1, section: "1.2", title: "Licence question 5: find the source of OSP's 2009 build", status: "open", effort: 0.25,
      notes: "GPL 2 or later asks for the source with a compiled copy. GitHub's OSP repository starts in 2013. Phase 2 removes OSP, but the release ships it first.", ref: "../THIRD-PARTY.md#open-licence-questions" },
    { id: "1.2a-1", phase: 1, section: "1.2a", title: "Survey the data sources: what they do, and every file that refers to them", status: "done", doneOn: "2026-12-14", pr: 50, effort: 0.5, spent: 0.02,
      notes: "In `docs/data-sources.md`: 74 files, and 11 more that refer to them; 20 others use only `DataType` and `DataTypes`. A trial deletion confirmed the list. Done to plan the removal, it led to keeping them (dec-datasources).", ref: "data-sources.md" },
    { id: "1.2a-2", phase: 1, section: "1.2a", title: "Replace `mgui-security`: ask for database passwords when connecting, and keep them in memory only", status: "done", doneOn: "2026-12-15", pr: 51, needs: ["1.2a-1", "dec-datasources"], effort: 1, spent: 0.06,
      notes: "Done: `CredentialStore`, `SessionCredentialStore` and `PasswordDialog`, as `security.md` designed. 17 files changed, and the `setDataSourceKey` init command is gone. Passwords stored by 1.0.32 are ignored, so they are typed once more: a behaviour change under the exception for security, recorded in the CHANGELOG. Checked with a stand-in JDBC driver (33 checks).", ref: "plan-phase-0-1.md#12a-keep-the-database-data-sources-decided-2026-12-15" },
    { id: "1.2a-3", phase: 1, section: "1.2a", title: "Remove the ODBC driver: the JDBC-ODBC bridge it needs left Java in version 8", status: "done", doneOn: "2026-12-15", pr: 52, needs: ["dec-datasources"], effort: 0.1, spent: 0.02,
      notes: "It couldn't load in 1.0.32 either: the start-up log said so on every run. Done: its class and package, its driver file, an unused import and the init-file lines that named it. `jdeps` found no other use of the JDK's internal classes in ModelGUI's own code. Its default setting was for CSV files, which come back in phase 2 (2-11).", ref: "plan-phase-0-1.md#12a-keep-the-database-data-sources-decided-2026-12-15" },
    { id: "1.2a-4", phase: 1, section: "1.2a", title: "Add current MySQL and PostgreSQL drivers to the build; check that connecting works", status: "open", needs: ["1.3-3"], effort: 0.75,
      notes: "Run-time dependencies: ModelGUI loads them by name. Settle licence question 6 (MySQL Connector/J, GPL 2 with an exception) first; MariaDB's driver is the fallback. MySQL's driver class has a new name. Check against a local test server, with TLS.", ref: "plan-phase-0-1.md#12a-keep-the-database-data-sources-decided-2026-12-15" },
    { id: "1.3-1", phase: 1, section: "1.3", title: "Add a root `.gitattributes`; convert the sources to UTF-8 in one commit", status: "done", doneOn: "2026-12-13", pr: 33, effort: 0.5, spent: 0.02,
      notes: "The Java files were already ASCII or UTF-8. Only 31 of JUNG's HTML files were Latin-1. The class files are unchanged.", ref: "plan-phase-0-1.md#13-modules-and-build-files" },
    { id: "1.3-2", phase: 1, section: "1.3", title: "Move the sources into the Maven layout with `git mv`; keep one copy of each icon", status: "done", doneOn: "2026-12-13", pr: 34, effort: 1, spent: 0.02,
      notes: "1,752 files, each an exact rename. The classes and resources build as before, apart from the 4 files removed on purpose.", ref: "plan-phase-0-1.md#13-modules-and-build-files" },
    { id: "1.3-3", phase: 1, section: "1.3", title: "Write the parent and module POMs: it builds with `mvnw verify` from a clean clone", status: "open", needs: ["1.1-1", "1.1-2", "1.2-3", "1.2-4", "1.2-5", "1.2-6", "1.2-10", "1.2-11", "1.2a-2", "1.3-1", "1.3-2"], effort: 2,
      notes: "Release 21, UTF-8, `-Xlint` warnings that don't fail the build, JUnit 5, javadoc. Every library must come from Central or `third-party/`, so JAI (1.2-4), mgui-security (1.2a-2) and HDF Java (1.2-6) go first. POI from Central brings `xmlbeans`, which fixes 1.0.32's `.xlsx` export: check it, and record it in the CHANGELOG.", ref: "plan-phase-0-1.md#13-modules-and-build-files" },
    { id: "1.3-4", phase: 1, section: "1.3", title: "Stop tracking the Eclipse files (`git rm --cached`)", status: "open", needs: ["1.3-3"], effort: 0.1, ref: "plan-phase-0-1.md#13-modules-and-build-files" },
    { id: "1.3-5", phase: 1, section: "1.3", title: "Add `.github/dependabot.yml` for Maven", status: "open", needs: ["1.3-3"], effort: 0.1, ref: "plan-phase-0-1.md#13-modules-and-build-files" },
    { id: "1.3-6", phase: 1, section: "1.3", title: "Generate the javadoc in the build", status: "open", needs: ["1.3-3"], effort: 0.25, ref: "plan-phase-0-1.md#13-modules-and-build-files" },
    { id: "1.3-7", phase: 1, section: "1.3", title: "Test that every class named in the init files and pipeline libraries exists", status: "open", needs: ["1.3-3"], effort: 0.5,
      notes: "The compiler can't catch these: they are loaded by name. Since 1.4-6, every class the pipeline libraries name exists.", ref: "plan-phase-0-1.md#13-modules-and-build-files" },
    { id: "1.4-1", phase: 1, section: "1.4", title: "Spike: start the app on JDK 21 with Java3D 1.7.2 and JOGL 2.6.0", status: "done", doneOn: "2026-12-13", pr: 32, needs: ["1.1-1"], effort: 1.5, spent: 0.06, prio: -1,
      notes: "It works on Windows with Temurin 21: a surface renders in 3D. Two flags: `--add-opens java.desktop/sun.awt=ALL-UNNAMED` (JOGL) and `--add-opens java.desktop/java.awt=ALL-UNNAMED` (Foxtrot).", ref: "plan-phase-0-1.md#14-make-it-run" },
    { id: "1.4-2", phase: 1, section: "1.4", title: "One command to run the app from a clone, using mgui-exec's assets", status: "open", needs: ["1.3-3", "1.4-1"], effort: 0.5, ref: "plan-phase-0-1.md#14-make-it-run" },
    { id: "1.4-3", phase: 1, section: "1.4", type: "you", title: "Smoke checklist on Windows", status: "open", needs: ["1.4-2", "1.2-6"], effort: 0.5,
      notes: "Seven checks: start, load a surface and a volume, 3D and 2D windows, attributes, colour maps, save and reload a workspace, MINC.", ref: "plan-phase-0-1.md#14-make-it-run" },
    { id: "1.4-4", phase: 1, section: "1.4", type: "you", title: "Smoke checklist on Linux (WSLg or a Linux machine)", status: "open", needs: ["1.4-2", "1.2-6"], effort: 1, ref: "plan-phase-0-1.md#14-make-it-run" },
    { id: "1.4-5", phase: 1, section: "1.4", type: "you", title: "Smoke checklist on macOS, ideally Apple Silicon", status: "open", needs: ["1.4-2", "1.2-6"], effort: 1,
      notes: "Needs a Mac. Not required for phase 1, which asks for Windows and one other system.", ref: "plan-phase-0-1.md#14-make-it-run" },
    { id: "1.4-6", phase: 1, section: "1.4", title: "Remove the 40 pipeline processes that can't run, and the duplicate `minc-tools` library", status: "done", doneOn: "2026-12-14", pr: 42, needs: ["dec-pipelines"], effort: 0.25, spent: 0.02,
      notes: "5 libraries had nothing else and are gone. The panel lists 8 libraries and 47 processes, the same on every system, and both Java processes left can run.", ref: "plan-phase-0-1.md#14-make-it-run" },
    { id: "1.5-1", phase: 1, section: "1.5", title: "CI: `mvnw verify` on each pull request, with every action pinned to a commit ID", status: "open", needs: ["1.3-3"], effort: 1,
      notes: "Add `github-actions` to `dependabot.yml`.", ref: "plan-phase-0-1.md#15-continuous-integration" },
    { id: "1.5-3", phase: 1, section: "1.5", title: "Full CI matrix: Windows, macOS and Linux, OpenJDK 21 and 25", status: "open", needs: ["1.5-1", "0.5-3"], effort: 0.25,
      notes: "Free, now that the repository is public.", ref: "plan-phase-0-1.md#15-continuous-integration" },
    { id: "1.5-4", phase: 1, section: "1.5", type: "ask", title: "Make the CI checks required in the `main` ruleset", status: "open", needs: ["1.5-1"], effort: 0.1,
      notes: "A GitHub setting: update github.md in the same pull request. Code scanning's results can be required the same way.", ref: "plan-phase-0-1.md#15-continuous-integration" },
    { id: "1.5-5", phase: 1, section: "1.5", title: "Build-status badge in the README", status: "open", needs: ["1.5-1"], effort: 0.1, ref: "plan-phase-0-1.md#15-continuous-integration" },
    { id: "1.5-6", phase: 1, section: "1.5", title: "Fix Zip Slip, the security bug behind 3 of code scanning's first alerts: extracting an archive could write outside its folder", status: "done", doneOn: "2026-12-15", pr: 54, needs: ["dec-codeql"], effort: 0.25, spent: 0.05, prio: -1,
      notes: "Each extracting function in `IoFunctions` now refuses a name that leaves its folder. jarchivelib had the same bug, and its one use was a method nothing called: both removed. Tested with crafted zip and `.smodz` archives, also through the shape-model loader. A behaviour change under the exception for security, in the CHANGELOG.", ref: "plan-phase-0-1.md#15-continuous-integration" },
    { id: "1.6-1", phase: 1, section: "1.6", title: "Build a zip: `lib/`, the assets, and start scripts with the JVM flags", status: "open", needs: ["1.4-2", "dec-assets", "1.4-6", "1.2-13", "1.2-12", "1.2a-4"], effort: 1.5,
      notes: "maven-assembly. Replaces `mgui.build.Build`, which is then deleted, and the hand-made bundles.", ref: "plan-phase-0-1.md#16-packaging-minimal" },
    { id: "1.6-3", phase: 1, section: "1.6", type: "you", title: "Find a copy of the files of `resources.modelgui.org`", status: "done", doneOn: "2026-12-14", effort: 0.25, spent: 0.1,
      notes: "Closed as is on 2026-12-14; it can be revisited. The old release archives are back, in `release-latest/`. The Javadoc and the sample data weren't found; the build will make the Javadoc (1.3-6). The wiki's images aren't needed, as the wiki is to be retired.", ref: "plan.md#open-decisions" },
    { id: "1.6-4", phase: 1, section: "1.6", type: "you", title: "Point `resources.modelgui.org` at its new host", status: "done", doneOn: "2026-12-09", effort: 0.1, spent: 0.06,
      notes: "The maintainer's own server, from a folder of its own, with HTTPS (Let's Encrypt). HTTP redirects to HTTPS, keeping the path.", ref: "plan.md#open-decisions" },
    { id: "1.6-2", phase: 1, section: "1.6", type: "ask", title: "Publish 2.0.0-alpha.1: a GitHub pre-release with the zip", status: "open",
      needs: ["1.6-1", "1.4-3", "1.4-4", "1.5-3", "1.2-7", "1.2-8", "1.2-9"], effort: 0.25,
      notes: "The licence questions are settled first. Pushing the tag waits for your go-ahead.", ref: "plan-phase-0-1.md#16-packaging-minimal" },

    // ---------- Phase 2: safety net ----------
    { id: "2-1", phase: 2, section: "2", title: "Test setup: JUnit 5 in each module, and a folder of small sample files", status: "open", needs: ["1.3-3"], effort: 1,
      notes: "Only sample files whose licence allows sharing go into the repository.", ref: "plan.md#direction-draft-phases" },
    { id: "2-2", phase: 2, section: "2", title: "Convex hull: tests with known right answers", status: "open", needs: ["2-1"], effort: 1,
      notes: "Expected hulls computed independently, e.g. with SciPy's Qhull.", ref: "plan.md#direction-draft-phases" },
    { id: "2-3", phase: 2, section: "2", title: "Fix `getFacesToMesh`, so incremental and divide-and-conquer return the right hull", status: "open", needs: ["2-2"], effort: 1,
      notes: "Keep only the triangles never deleted, and read the nested lists.", ref: "plan.md#direction-draft-phases" },
    { id: "2-4", phase: 2, section: "2", title: "QuickHull: fix it, or replace the hull code", status: "open", needs: ["2-2", "1.2-7"], effort: 2,
      notes: "The algorithm itself is wrong. If the code's licence can't be settled (1.2-7), replace the whole package.", ref: "plan.md#direction-draft-phases" },
    { id: "2-5", phase: 2, section: "2", title: "Tests for the other geometry algorithms", status: "open", needs: ["2-1"], effort: 3, ref: "plan.md#direction-draft-phases" },
    { id: "2-6", phase: 2, section: "2", title: "Tests for the file readers, on sample files", status: "open", needs: ["2-1", "dec-scope"], effort: 4,
      notes: "FreeSurfer, GIFTI, NIfTI, MINC, and the other formats in scope.", ref: "plan.md#direction-draft-phases" },
    { id: "2-7", phase: 2, section: "2", title: "Smoke test that the app starts, in CI under a virtual display", status: "open", needs: ["2-1", "1.5-1"], effort: 1, ref: "plan.md#direction-draft-phases" },
    { id: "2-8", phase: 2, section: "2", title: "Separate the cortical networks from the dynamic-model simulations; remove the simulations and OSP", status: "open", needs: ["2-6"], effort: 2,
      notes: "Decided 2026-12-14. The network loader and graphs build on `mgui.models` and `mgui.neuro.components`; nothing in the app runs the simulations.", ref: "plan.md#open-decisions" },
    { id: "2-13", phase: 2, section: "2", title: "Code scanning's 35 narrowing-conversion alerts: write each cast out, or dismiss it with a reason", status: "open", needs: ["dec-codeql"], effort: 0.25,
      notes: "From the first scan (2026-12-15): `x += y` where `y` is the wider type, such as a `double` added to a `float`. Those checked so far are deliberate. A written-out cast compiles to the same bytecode, so comparing the classes checks the change. One is in JUNG code ModelGUI doesn't call.", ref: "github.md#code-scanning-on-since-2026-12-15" },
    { id: "2-14", phase: 2, section: "2", title: "`.smodz` files written on Windows hold full paths: make the names relative to the model's folder", status: "open", effort: 0.25,
      notes: "Found on 2026-12-15 (1.5-6). `gzipAndTarFiles` strips `root_dir + \"/\"`, which never matches a Windows path, so each name keeps its full path. Saving fails once a name passes tar's 100 bytes; whether a shorter one loads wasn't checked.", ref: "plan-phase-0-1.md#15-continuous-integration" },
    { id: "2-15", phase: 2, section: "2", title: "`.smodz` extraction: read each file until its entry ends, not with a single `read` call", status: "open", effort: 0.1,
      notes: "Found on 2026-12-15 (1.5-6). `InputStream.read` may return fewer bytes than asked for; `IOUtils.copy` reads to the end.", ref: "plan-phase-0-1.md#15-continuous-integration" },
    { id: "2-9", phase: 2, section: "2a", title: "Spike: ModelGUI's data-source code on an in-memory HSQLDB database", status: "open", needs: ["1.3-3", "dec-csvexcel"], effort: 0.5, prio: -1,
      notes: "Check the quoting, the column types in `CREATE TABLE`, the forms of `ALTER TABLE`, the text import, and whether a quoted key matches a numeric column.", ref: "data-sources.md#still-to-check-the-spike-2-9" },
    { id: "2-10", phase: 2, section: "2a", title: "An HSQLDB driver: an in-memory database as a data source, with tests", status: "open", needs: ["2-1", "2-9"], effort: 0.5, prio: -1,
      notes: "Adds `org.hsqldb:hsqldb` (BSD-style licence) to the build and to THIRD-PARTY.md. It also gives users a local database without a server. Its tests cover the code that every database shares.", ref: "data-sources.md#csv-and-excel-files-decided-2026-12-15" },
    { id: "2-11", phase: 2, section: "2a", title: "Open a CSV file, or a folder of them, as a data source, and save it back", status: "open", needs: ["2-10"], effort: 1.25, prio: -1,
      notes: "Read through ModelGUI's text import, and write through its text export: to a temporary file that replaces the original, keeping a backup. Link columns stay text; a test checks that a link finds its values.", ref: "data-sources.md#csv-and-excel-files-decided-2026-12-15" },
    { id: "2-12", phase: 2, section: "2a", title: "Open an Excel workbook as a data source, one table per sheet, and save it back", status: "open", needs: ["2-11"], effort: 1, prio: -1,
      notes: "`.xls` and `.xlsx`. Read with POI; write with the existing Excel export, as for CSV.", ref: "data-sources.md#csv-and-excel-files-decided-2026-12-15" },

    // ---------- Phase 3: decouple ----------
    { id: "3-1", phase: 3, section: "3", title: "Move logging to a standard API", status: "open", needs: ["2-7", "dec-volumeviewer"], effort: 2, ref: "plan.md#direction-draft-phases" },
    { id: "3-2", phase: 3, section: "3", title: "Replace the static globals with an explicit context", status: "open", needs: ["2-5", "2-6", "2-7", "dec-volumeviewer"], effort: 8,
      notes: "The biggest step of phase 3: most classes reach for the globals.", ref: "plan.md#direction-draft-phases" },
    { id: "3-3", phase: 3, section: "3", title: "Each module registers its own file types and panels (`ServiceLoader`)", status: "open", needs: ["3-2", "1.3-7", "dec-features"], effort: 4,
      notes: "The init file then no longer names neuro's classes.", ref: "plan.md#direction-draft-phases" },
    { id: "3-4", phase: 3, section: "3", title: "Split the file readers and writers from their dialogs", status: "open", needs: ["2-6"], effort: 5, ref: "plan.md#direction-draft-phases" },

    // ---------- Phase 4: separate model and view ----------
    { id: "4-1", phase: 4, section: "4", title: "A renderer interface, implemented first by wrapping Java3D", status: "open", needs: ["3-2"], effort: 10,
      notes: "Allow for plot renderers: ModelGUI's own plotting is to draw in 2D and 3D windows.", ref: "plan.md#direction-draft-phases" },
    { id: "4-2", phase: 4, section: "4", title: "Simplify the event and update model", status: "open", needs: ["3-2"], effort: 8, ref: "plan.md#direction-draft-phases" },
    { id: "4-3", phase: 4, section: "4", title: "Fix the open rendering bugs", status: "open", needs: ["4-1", "4-2"], effort: 5,
      notes: "Most of the issues moved from the old repositories (#8 to #20) are rendering bugs.", ref: "plan.md#direction-draft-phases" },

    // ---------- Phase 5: new 3D backend ----------
    { id: "5-1", phase: 5, section: "5", title: "Prototype the finalists", status: "open", needs: ["4-1"], effort: 8, ref: "3d-options.md" },
    { id: "dec-volumeviewer", phase: 2, section: "dec", type: "decision", title: "Bring VolumeViewer into this repository as a module, before phase 3?", status: "open", effort: 0.1,
      notes: "Proposed: yes, so that refactoring core keeps it compiling. Its source is missing: the maintainer is checking an external drive. Fallback: decompile the 172 classes in the 1.0.32 jar, which keep line numbers and variable names.", ref: "plan.md#features-under-consideration" },
    { id: "dec-features", phase: 3, section: "dec", type: "decision", title: "Which considered features go ahead, in which phase, and which as plugins?", status: "open", effort: 0.25,
      notes: "Command-line utilities; web functionality (fetch and push data, atlases, assets); pipeline and project support; plugins for custom configurations. Plotting goes ahead, as ModelGUI's own code (decided 2026-12-14); its phase is open. The database data sources stay, and CSV and Excel files become data sources in phase 2 (2a), through HSQLDB (both decided 2026-12-15). Needed before 3-3 designs how modules register their parts.", ref: "plan.md#features-under-consideration" },
    { id: "dec-resources", phase: 1, section: "dec", type: "decision", title: "Where do new releases, the sample data and the Javadoc go?", status: "open", effort: 0.25,
      notes: "The subdomain's host is settled: the maintainer's server (1.6-4). Proposed: releases and sample data on GitHub Releases; the Javadoc on GitHub Pages, from CI; `resources.modelgui.org` links to them.", ref: "plan.md#open-decisions" },
    { id: "dec-3d", phase: 5, section: "dec", type: "decision", title: "Choose the 3D library", status: "open", needs: ["5-1"], effort: 0.5, ref: "3d-options.md" },
    { id: "5-3", phase: 5, section: "5", title: "Migrate to the new backend, one window type at a time", status: "open", needs: ["dec-3d"], effort: 20,
      notes: "Also settles licence question 2: the last two files under Sun's example licence go with Java 3D.", ref: "plan.md#direction-draft-phases" },

    // ---------- Phase 6: modernize and develop ----------
    { id: "6-1", phase: 6, section: "6", title: "Replace the ageing dependencies, one at a time", status: "open", needs: ["2-6"], effort: 8,
      notes: "POI 3.10.1, JUNG, Jama and the rest. Each is a one-line change in the POM, plus its fixes.", ref: "plan.md#direction-draft-phases" },
    { id: "6-2", phase: 6, section: "6", title: "Refresh the UI with FlatLaf", status: "open", effort: 4, ref: "plan.md#direction-draft-phases" },
    { id: "6-3", phase: 6, section: "6", title: "Native installers with a bundled OpenJDK runtime (`jpackage`)", status: "open", needs: ["1.6-1"], effort: 3, ref: "plan-phase-0-1.md#16-packaging-minimal" },
    { id: "6-4", phase: 6, section: "6", title: "New features", status: "open", effort: null, notes: "Open-ended, so not scheduled. The candidates are in plan.md.", ref: "plan.md#features-under-consideration" },
  ],
};

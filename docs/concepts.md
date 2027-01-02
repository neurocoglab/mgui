# Engineering concepts, as they come up

A running guide. Each entry says what the practice is, why it matters, and what it changed in ModelGUI. Newest last.

## Phase 0: the repository

### One repository for several modules (a "monorepo")
- **What it is.** mgui-core, mgui-neuro and mgui-exec now live in one git repository, each in its own folder.
- **Why.** A change to core that breaks neuro can be fixed in the *same commit*. With separate repositories you'd make one change in each and hope someone pairs them up correctly.
- **What else it gives.** One build, one CI run and one issue tracker. The modules still stay separate as code: phase 1 gives each its own Maven module with declared dependencies, so core still can't import neuro.
- **Programs built on core, too.** That is why VolumeViewer, a viewer written on mgui-core, is proposed as a module here (2026-12-08).
  - Built elsewhere, it would break unnoticed whenever phases 3 and 4 change core's API.
  - Built here, every change to core has to keep it compiling, and CI checks that.
  - Once core's API settles, it can move out again and use published versions of core.

### History is documentation
- **What it is.** `git log` and `git blame` answer "why is this line like this?" long after everyone has forgotten. So the import *kept* every commit.
- **How the import kept it.** `git filter-repo --to-subdirectory-filter` rewrote each old history so that every file was under its module folder from the first commit (`mgui-core/…`). The three histories were then joined with `git merge --allow-unrelated-histories`. That flag tells git the histories share no common ancestor.
- **What you get.** `git log --follow` on a file shows its whole life, across the move into the Maven layout (2026-12-13). The move had a commit of its own, holding only renames, so git recognises each file as moved.
- **One cost.** Rewriting changes the commit IDs, which are fingerprints of their content and their past. The old IDs still identify the old repositories, and the merge messages record which old commit each import came from.

### Secrets never go into version control
- **The rule.** Anything committed stays in the history forever, and pushing it publishes it.
- **What the import did.** It removed the key files and a data-source file with a stored password from *all* history, which is cheap before the first push.
- **A second one, found later.** It was removed the same way, after the import. Rewriting history is hard to undo, so it was checked before and after:
  - A backup of the whole repository came first (`git bundle create … --all`).
  - Afterwards, every rewritten commit was compared with its original. The files differed only by the removed one, and the authors and dates were unchanged.
  - `git filter-repo` also updates commit IDs quoted in commit messages, so references between commits still point to the right place.
- **The other half.** Once something has been published, deleting it doesn't take it back. You change ("rotate") the secret instead. See [security.md](security.md).
- **Weigh what the secret protects.** A leak matters as much as what the secret unlocks. ModelGUI's published passwords came from an experiment and unlocked nothing real, so on 2026-12-08 they were marked moot rather than rotated. Rotation is for secrets that still guard something.
- **Prevention.** `.gitignore` blocks key files. Since the repository went public, GitHub's secret scanning checks every push and the whole history, and push protection refuses a push that contains a recognised secret. Its first scan found nothing, which confirms the purge.

### One purpose per commit
- **What it is.** Each cleanup is its own commit: backups, Bazaar leftovers, the log file, the generated javadoc and the compile fix.
- **Easy to revert.** If one turns out wrong, `git revert <commit>` undoes exactly that and nothing else.
- **Easy to review.** A reviewer, or you in a year, can read a single-purpose change in seconds.
- **Easy to search.** `git bisect` finds which commit introduced a bug by testing commits halfway between a good and a bad one. That only works when each commit is one coherent step.

### Generated files don't belong in version control
- **What they are.** The javadoc HTML (about 3,300 files), `.bak` copies, logs and IDE settings are all *outputs*, made from sources or by tools.
- **The problem with committing them.** They go stale and bloat every diff. Backups duplicate what git already keeps.
- **What replaces them.** `.gitignore` keeps them out, and the build regenerates the javadoc whenever it is needed.
- **An ignore rule doesn't remove what git already has.** `.gitignore` only stops *untracked* files being added. A file committed earlier stays tracked, and every change to it shows up, as the Eclipse files did once VS Code rewrote them from the POMs. `git rm --cached` takes such a file out of the repository but leaves it on disk; from then on the ignore rule applies (1.3-4, 2026-12-16). Anyone who pulls that commit loses their copy, and their editor makes a new one from the POMs.

### Line endings
- **The difference.** Windows ends text lines with CRLF, macOS and Linux with LF.
- **What we did.** The repository stores LF, and git converts to CRLF on checkout on Windows. That is why git warns "LF will be replaced by CRLF".
- **Why bother.** Without a fixed rule, a single save in a different editor can change every line of a file, which buries the real change in the diff.
- **The rule, written down.** Since 2026-12-13, one root `.gitattributes` states it for every file, instead of relying on each person's git settings:
  - text is stored as LF, and checked out with the platform's own ending;
  - scripts keep one ending everywhere, because a shell can't run a script with the other platform's endings;
  - images and jars are marked binary, so git never converts them.
  - since 2026-12-15, the POMs and the files in `src/main/resources` are checked out with LF on every system, because the build copies them into the jars ([Reproducible builds](#reproducible-builds)).

### Text encodings
- **What an encoding is.** A file holds bytes. The encoding says which character each byte, or group of bytes, means. ASCII's 128 characters have the same bytes in nearly every encoding; the others don't. Windows-1252 writes `©` as one byte, and UTF-8 as two.
- **Why it matters for Java.** `javac` has to be told the encoding of the sources (`-encoding`). Read with the wrong one, a `©` in a string becomes two wrong characters, without any error.
- **UTF-8 is the standard.** It covers every character, and since Java 18 it is Java's default ([JEP 400](https://openjdk.org/jeps/400)); before that, Java on Windows defaulted to Windows-1252.
- **Here.** The old build said Windows-1252, but on checking (2026-12-13), the Java files were ASCII apart from two UTF-8 files, with their few other characters in comments. Builds with either setting gave identical class files, which showed that the switch changes nothing ([Verify, don't assume](#verify-dont-assume)).

### Verify, don't assume
- **What it is.** After the import, the file trees were compared with the old repositories, and the whole codebase was compiled with the standard `javac`.
- **Why.** It is quick, and it turns "should be fine" into "is fine".
- **What's next.** Phase 1 makes this automatic: [continuous integration](#continuous-integration-ci) builds and tests every change.

### Continuous integration (CI)
- **What it is.** A server builds and tests every change, on a clean machine, before it is merged. *Integration* means merging everyone's work often; CI checks each merge, so problems show up one change at a time.
- **Why a clean machine.** A developer's machine hides things: a library already in the local Maven cache, a file that was never committed, an editor that compiles with its own compiler. A fresh machine has only what the repository holds, so "it builds on my machine" becomes "it builds".
- **Why several systems.** Code can depend on its system without meaning to. `.smodz` saving broke on Windows because the code assumed "/" between folders (2-24, [Build paths with the path API](#build-paths-with-the-path-api-not-strings)). A matrix of Windows, macOS and Linux catches that kind of bug on the pull request that brings it.
- **A result, not a promise.** The reviewer sees a green or red check on the pull request, with the log behind it. A visitor sees `main`'s latest result on the README's badge, which GitHub updates after each run: unlike a sentence saying "it builds", it can't go stale. The checks are *required* (since 2027-01-02), so GitHub won't merge a pull request until they pass ([Let the server enforce the rules](#let-the-server-enforce-the-rules)).
- **Here.** The *Build* workflow (`.github/workflows/build.yml`, since 2027-01-01) runs `./mvnw verify` on each pull request and each push to `main`: the same command as on a developer's machine, through the same [Maven wrapper](#the-build-tool-comes-with-the-repository-the-maven-wrapper). It runs on Windows, macOS and Linux, each with JDK 21 and 25 (1.5-3). On its first run, the two new systems found two problems that Linux couldn't show: a test that pinned `Math.sin` to the bit ([below](#the-same-bits-on-every-machine-arithmetic-yes-math-not-always)), and a Maven wrapper that can't install Maven where Git Bash has no `unzip`. CI machines have no screen, so checking that the app starts waits for a virtual display (2-7).

### Assume the attacker has the code (Kerckhoffs's principle)
- **What it is.** A system must stay secure even when everything about it except the key is public.
- **What it rules out.** Hiding keys inside the program ("security through obscurity") fails as soon as the program is shared. That is what happened to `mgui-security`.
- **See also.** The rework principles in [security.md](security.md).

### Keep the project's state in the repository
- **What it is.** The plan, the decisions, the open questions and the working rules live in files in the repository (`docs/`, `CONTRIBUTING.md`), not in anyone's head or in a chat history.
  - `CLAUDE.md`, the instructions for Claude Code, is the exception: it stays local to each machine and is not committed (2026-12-04).
- **Why.** Anyone can pick up where the work stopped by reading them: a collaborator, you in a year, or a fresh Claude session. If they can't, the docs have a gap worth fixing.
- **What it changed.** The move to the new folder starts a new session that knows only what the repository says. That makes it a first test of the docs.

### One copy of everything ("single source of truth")
- **What it is.** Each file or setting lives in exactly one place, and everything else refers to it.
- **Why.** Copies drift apart, and then nobody knows which one counts.
  - The init files existed three times, each slightly different.
  - Which copy a run used depended on how it was started: an IDE run read core's copy through the classpath, and the release read mgui-exec's.
  - Core's node-shapes file was in a format the parser no longer reads. Nobody noticed, because the other copy always won.
- **What it changed.** The runtime assets live only in mgui-exec now.
- **The same goes for code.** Use a library's class; don't copy it into your own code.
  - A copy misses the original's later fixes. ModelGUI's `GridSampleModel` was a copy of the JDK's `BandedSampleModel`; since it was made, the JDK's version gained stricter bounds checks and a fix to the size of the buffers it creates.
  - A copy also needs a licence that allows copying. Using the JDK is allowed; copying its source isn't. So `GridSampleModel` is gone, and the JDK's class is used.

### Dead code: find it by reachability, confirm it with the compiler
- **What it is.** Code is dead when nothing the program runs can reach it.
  - Start from what the program actually uses (here, `ConvexHullFunctions` for the hull package).
  - Follow every reference from there. Whatever you never reach is dead.
- **Confirm it.** Delete it and compile. If the compile still succeeds, nothing referred to it.
  - One gap: classes loaded by name, e.g. from the init files, are invisible to the compiler. They were searched for separately, and the init-file check (1.3) will automate that.
- **Why remove it.** Dead code still has to compile on every new Java, and it misleads readers about what the program does.
  - The applet demos tied the build to the Applet API, which current JDKs deprecate for removal.
- **Reachable from the app, too.** For features, the starting point is what a user can open. The Camino panel was commented out in every init file. The model panel was never opened by anything, but the network loader still builds on the models' classes, so those wait until phase 2.
  - **Check every way in.** Besides the init files, the pipeline libraries (`.proclib`) name classes to run. 1.0.32 loaded `camino.proclib` at startup, so Camino's programs appeared in the Pipelines panel. The release didn't include `camino.jar`, so none of them could run. Removing them (2026-12-14) took away a list entry, not a working feature, and the CHANGELOG says so.
  - **For a large removal, delete in a scratch copy and compile first.** The compile errors list every file that needs editing, which a text search can only estimate.
    - `git worktree add` makes the scratch copy: a second working folder of the same repository, on its own commit. Deleting files there leaves the branch alone, and `git worktree remove` throws it away.
    - For the data sources (2026-12-14), the trial confirmed the 10 files a search had found, and added an 11th. `DataTypes` uses `DataSourceException`, from its own package, which needs no import, so the search for imports couldn't see it.
  - **Look before you port.** The plan was to rewrite JAI's one use, an image overlay, in Java 2D. Nothing called it, and run on test images it never overlaid anything: it returned an input unchanged or threw. Deleting it changed nothing a user could see. A port would have kept a broken method, and an equivalence test would have checked that the new version is broken in the same way.
  - **Compare the builds class by class.** Deleting a line, even an unused import, moves the line numbers a class file records for stack traces, so the class differs byte for byte. `javap -c` prints the bytecode without them, and shows whether the code itself changed.

### Don't depend on the order of a directory listing
- **What it is.** Java's `File.list()` returns a folder's files in whatever order the file system keeps them. Windows lists them alphabetically, but Linux and macOS may not, and the order can change when files are added.
- **The rule.** When the order matters, sort the list. Better still, make the order not matter: refuse two entries with the same name instead of letting the last one win.
- **Here.** ModelGUI loads every pipeline library in a folder, and stores each by its name. Two files declared `minc-tools`, so the second one loaded replaced the first. On Windows the smaller library won, and 3 processes went missing. The duplicate file is gone (2026-12-14). With one file per name, the order no longer matters.

### Pin the behaviour before changing code ("characterisation tests")
- **What it is.** Before changing code you don't fully know, record what it does now: run it on fixed inputs and keep the outputs. After the change, run it again and compare.
  - The test doesn't claim the output is *right*, only that it hasn't changed. Another name is a "golden master" test.
- **What it did here.** Removing the hull classes' VRML export meant editing them. A short program ran all four hull methods on three fixed sets of random points, before and after. The outputs were identical.
- **The catch, and a bonus.** A characterisation test freezes the bugs as well.
  - A check against an independent implementation (SciPy's Qhull) showed that three of the four methods were already wrong.
  - Phase 2 turns checks like this into permanent tests with known right answers.
- **When old and new can run side by side.** Give both the same inputs and compare every output: an *equivalence test*.
  - Replacing `GridSampleModel` with the JDK's `BandedSampleModel` was checked this way. A short program ran both on random data, through every read and write method, for every data type, and compared the images `WindowedColourModel` makes with each.
  - About 380,000 comparisons found identical images. The only differences were in calls ModelGUI never makes: an empty region starting exactly at the edge, where the JDK's class throws an exception.
- **Test the test.** A test that finds no differences proves nothing unless it *could* find one.
  - So plant a known fault and check that the test catches it. This is the idea behind *mutation testing*, which tools can automate.
  - Here, masking a single pixel in the old version showed up as 26 differences.
- **Here again (1.2-6): replacing a library.** HDF Java and its native files read MINC volumes; jHDF and a small netCDF reader replace them. Both readers read 36 files six ways each, and every one of the 422 reported lines matched but one, which turned out to be a quirk of the old HDF4 library. The test also caught a real difference during the work: an old object that the old library let ModelGUI read after closing its file.
  - The files mixed real data (the ICBM 2009 templates, the CerebrA atlas) with synthetic variants made to reach paths that real files don't: other data types, dimension orders, record layouts, missing attributes. A test is only as good as the cases it covers.

### Tests that say what's right
- **What they are.** Where a characterisation test records what the code does now, a *specification test* states what it must do, and checks the code against an answer worked out independently.
  - Checking properties catches more than comparing outputs. Two correct convex hulls can be triangulated differently, so the test checks what every correct hull shares: its vertices, that it is closed, that every point is inside, its volume and area.
- **Written before the code they test.** The hull tests (1.2-16) came before the new hull (1.2-17), so they say what "right" means without leaning on either implementation. This is the idea behind *test-driven development*.
- **Known failures are skipped, not deleted.** The old code fails most of the cases. A test it fails is marked as an *assumption* that doesn't hold: JUnit reports it as skipped, with the reason, and the build passes. When the new code lands, the list of known failures is emptied, and every test must pass.
- **Run risky cases on their own.** One old method looped forever, another ran out of memory. A test timeout can't stop an out-of-memory error, which brings down the whole test run. So each case was first run in a JVM of its own, with limits, to find which ones to mark.
- **Test the test, again.** The tests pass for the one old method that is right on ordinary points, and fail for the wrong ones. So they can tell the difference.

### Pin the results before swapping an implementation
- **What it is.** Before replacing code whose behaviour must not change, record what the old code gives, and test the new code against that record. This is a *characterisation test*: it records what the code does, not what would be right.
- **Here (2026-12-17).** Before the OSP jar was replaced, a test ran its `RK4` solver and recorded the results; the test then ran unchanged against the new source files, and passed. So the two give the same results.
- **To the bit.** The test compares with no tolerance at all. Java's hexadecimal literals, such as `0x1.999999999999ap-4` for 0.1, state each `double` exactly, as decimals rarely can. And it solves the Lorenz equations, which are chaotic: any change in the arithmetic, even in the order of two additions, would grow until it showed.

### The same bits on every machine: arithmetic yes, `Math` not always
- **What it is.** Since Java 17, `+`, `-`, `*` and `/` on `double` give exactly the same bits on every processor ([JEP 306](https://openjdk.org/jeps/306)). `Math.sin`, `Math.exp` and the rest are only promised to within one *ulp*, one unit in the last place, so the JVM can use each processor's fastest version. `StrictMath` gives the same bits everywhere, a little more slowly.
- **Here (1.5-3).** The RK4 test pinned its results to the bit, and one of its rate functions called `Math.sin`. On Apple Silicon one value came out one bit higher than on x86, so the test failed there. It now uses `StrictMath`. The old OSP jar and the new source files agree with each other either way, so the test still shows that the swap changed nothing.
- **In ModelGUI.** `Math` is right for results people look at, where the last bit doesn't matter. A test that pins bits uses `StrictMath` in its own code, or compares within a tolerance.

### Test the tests by planting bugs ("mutation testing")
- **What it is.** Change the code on purpose, one small bug at a time (a `>` made `>=`, a check left out), and run the tests. A test that fails has *killed* the bug. A bug that survives shows a gap in the tests. Tools such as PIT do this automatically; for the new hull (1.2-17) it was done by hand, for the handful of decisions that matter most.
- **What it found.** All the tests passed with the tie-break removed, and with the exact arithmetic removed: the cases had no ties, and no points close enough to a plane to need exactness. So four cases were added: shuffled grids, full of points on the hull's faces, and points at full precision on planes. Each planted bug then failed between 5 and 25 tests.
- **Some changes aren't bugs.** Counting a point that lies exactly on a face as "visible" still gives the right hull, by a different route. No test can catch such an *equivalent mutant*, and none should. Deciding that a surviving change is one takes an argument, not another test.
- **A survivor can point at the design, not the tests.** One change survived because the code had two ways to the same answer. The fix was to simplify the code (each point is now kept with every face it lies above), so that there is only one way.

### Exact arithmetic for geometric decisions
- **The problem.** A hull is built from yes-or-no questions: is this point above this face? With floating point, a point very close to a plane can get the wrong answer, and two questions about the same points can contradict each other. Code that trusts both can build a broken mesh, or loop.
- **What ModelGUI does.** Answer quickly in `double`, together with a bound on the rounding error. If the answer is further from zero than the bound, it is certainly right, which is almost always. Otherwise compute it again exactly, with `BigDecimal`. This is the idea of Shewchuk's *adaptive predicates* (1997), in a simpler form. The answers are then always right and consistent, so the hull's vertices are exactly the extreme points, whatever order the points come in.
- **Why it is cheap.** The exact path runs only for points within a rounding error of a plane, a tiny share of the questions in ordinary data.

### A small cost per step can add up
- **What happened.** The first version of the new hull removed the deleted faces from its list after every step. That is quick each time, but the list grows with the hull, so the total grows with the square of the number of points: 150,000 points on a sphere took 346 s. Leaving the deleted faces in the list, and skipping them at the end, brought it to 1 s.
- **The lesson.** Time code on inputs as large as real ones (here, the size of a cortical surface), not just on test cases. The tests checked the answers, which were right; only the timing showed the problem.

### Libraries come from a package repository, not from the history
- **What it is.** The build file names each library and its version. The build tool (Maven) downloads them from a package repository such as Maven Central.
- **Why not commit the jars.** A committed jar stays in every clone forever, even after it is deleted. It also hides which version you have and where it came from.
- **What it changed.** The JUNG fork's repository held four jars. They were left out of its history when it was imported.

### Identify a jar by its checksum
- **What it is.** A checksum (here SHA-1) is a fingerprint of a file's bytes. Maven Central publishes one beside every jar, and its search finds a jar by checksum.
- **Why it beats the name.** A file name like `jeplite.jar` says nothing about the version or who built it. A matching checksum proves the jar is exactly that artifact.
- **When the bytes differ.** The same version can be packaged differently, for example with another manifest. Then compare the classes inside: if they match, the code is the same.
- **Here (2026-12-13).** Ten of ModelGUI's old jars matched Central's byte for byte, and three more class for class. JEP Lite matched neither: ModelGUI's copy is a modified build, with two functions Central's lacks. Taking Central's would have removed `max` and `min` from ModelGUI's expressions without any error.

### Vendored jars: a Maven repository inside the repository
- **What it is.** A jar that no public repository has is committed to `third-party/`, laid out the way Maven lays out Central (`group/artifact/version/`), with a POM and checksums. The build lists the folder as one more repository.
- **Why not a plain `lib/` folder.** Declared this way, the jar is a dependency like any other: the POMs name it by its coordinates, and replacing it later changes one line.
- **Checksums and line endings.** Maven compares each file with its `.sha1`. On Windows, git would give the POMs CRLF line endings, which changes their bytes, so `.gitattributes` stores the folder byte for byte. The build is set to fail on a mismatch, rather than warn: tried on 2026-12-15 with a wrong `.sha1`, it stopped with "Checksum validation failed".
- **Emptied, and removed (2026-12-17).** SGT was removed, and OSP replaced by the source files ModelGUI uses, so the folder and its declaration are gone. Every library now comes from Central, or is built from source.

### The GPL's other half: shipping the source
- **What it is.** The GPL lets anyone copy and change a program. In return, whoever distributes it in compiled form must also make its source available, including their own changes.
- **Here.** ModelGUI's JEP Lite is a modified build whose source is lost. Publishing that jar would publish GPL code without its source. So ModelGUI builds JEP Lite from source, in `jeplite/`: the published 0.8.7a source, plus ModelGUI's changes, rewritten from the jar and checked against it (2026-12-14).
- **And OSP.** Its jar was a 2009 build of a release that isn't recorded, and the matching source wasn't found. ModelGUI used 4 of its 1,450 files, so those now come as source, from OSP's current release, and the jar is gone (2026-12-17).
- **Keep only what you use.** A whole library brings its licence duties, and its security flaws, for code you never call. When a program uses a small, stable part of a library, keeping that part as source can be simpler than finding, building and shipping the rest.

### Build or borrow
- **The rule of thumb.** Use a library for what is generic, which many programs need in the same form. Write your own where a feature sets the program apart and has to fit deeply into it.
- **Borrowing needn't mean a dependency.** A well-known algorithm can be written afresh from its published description, and a small library can cover one generic part. Code copied from another project brings its licence along, so check that it fits.
- **Here (2026-12-14).** ModelGUI's plots are to appear in plot windows, on 2D sections and in 3D windows, working with its own data and selection.
  - A charting library such as JFreeChart serves plot windows well. But it decides where data lands on screen, so it can't place a plot in a section's own coordinates, nor in a 3D scene.
  - So ModelGUI writes its own plotting, and borrows the generic parts: choosing axis ticks, number formats, export to SVG and PDF.

### Write a replacement from the specification, not the code ("clean room")
- **What it is.** To replace code whose terms don't fit, write the new code from a description of what it must do, such as a published algorithm, a file format's specification, or the old code's inputs and outputs. Don't work from the old code itself.
- **Why.** Copyright covers how code is written, not the idea behind it. New code that follows the old code's structure, names and steps can still count as a modified copy, and the old terms come back with it. An algorithm, the mathematics and the interface aren't anyone's to own.
- **Here (2026-12-16).** The convex-hull code's terms don't cover distribution, so ModelGUI writes its own hull from the QuickHull paper (Barber, Dobkin and Huhdanpaa, 1996), with tests against SciPy's Qhull. It keeps only what `ConvexHullFunctions` takes and returns. The old code is a poor guide anyway: three of its four methods are wrong.

### Maven, not Gradle
- **What a build tool does.** It compiles the modules in order, downloads their libraries from Maven Central, runs the tests and packages the result. Maven and Gradle both do all of this. They share the folder layout (`src/main/java`) and the libraries, and both have a wrapper script, so nothing needs installing.
- **How they differ.**
  - Maven's `pom.xml` *declares* what the project is, and a fixed sequence of steps builds it.
  - Gradle's build file is a *program* that says how to build. It is more flexible, and faster on big projects, through incremental builds and a build cache.
  - Maven 3 has been current since 2010, and old builds keep working. Each major Gradle version removes deprecated features, so a Gradle build needs regular upkeep.
- **Why Maven here** (D3, reconfirmed on 2026-12-08 with the [features under consideration](plan.md#features-under-consideration) in mind).
  - ModelGUI went untouched from 2022 to 2026. Its build has to survive gaps like that.
  - It needs no custom build logic. Command-line utilities, web access, pipelines, plugins and VolumeViewer add modules and libraries, which is what Maven does best.
  - How plugins are found is a run-time question (`ServiceLoader`, phase 3). It works the same with either tool.
  - Plugin authors can use either tool, because both read the libraries ModelGUI would publish to Maven Central.
  - The repository allows only GitHub-owned Actions. Maven needs only `actions/setup-java`. Gradle's recommended setup uses Gradle's own actions, one of them to check the committed `gradle-wrapper.jar`.
- **When to reconsider.** At phase 6, if installers for several applications on three platforms turn out clumsy in Maven: Gradle's `jpackage` plugins are more polished. Switching then means rewriting the build files only.

### The build tool comes with the repository: the Maven wrapper
- **What it is.** Two small scripts, `mvnw` (macOS, Linux, Git Bash) and `mvnw.cmd` (Windows), and a settings file, `.mvn/wrapper/maven-wrapper.properties`. Run `./mvnw` instead of `mvn`: the first run downloads the Maven version the settings name, and later runs reuse it.
- **Why.** No one installs Maven, and everyone, CI included, builds with the same version. Changing Maven's version is a one-line change, reviewed like any other.
- **The checksum.** The settings also pin the download's SHA-256 checksum, so the scripts refuse a Maven zip that was tampered with or corrupted on the way. Changing the version means changing the checksum with it.
- **Script-only.** The wrapper can also come as a small jar. The script-only type needs no jar, keeping binaries out of the repository ([Libraries come from a package repository](#libraries-come-from-a-package-repository-not-from-the-history)).

### Convention over configuration: the Maven layout
- **The convention.** Maven expects code in `src/main/java`, files the code loads (icons, point shapes) in `src/main/resources`, and tests in `src/test/java`. A project that follows it needs no settings to say where things are.
- **Why it helps.** Every tool that knows Maven, from IDEs and CI to Dependabot and a new contributor, knows where to look without reading the build files.
- **Resources.** The build copies `src/main/resources` into the jar at the same paths, so `getResource("/mgui/resources/icons/…")` finds each icon as before. Two jars holding the same path make it unclear which copy loads, so each icon now lives in one module only.
- **How the move was done.** One commit held only the 1,752 renames, with no content changes. Builds from before and after gave identical class files and resources, apart from the four files removed on purpose.

### Libraries at the bottom, one application module on top
- **What it is.** The modules of a multi-module build form layers.
  - The library modules (jung, core, neuro) hold the code.
  - One thin *application module* sits on top and depends on all of them. It turns them into a program: the entry point, the default configuration, the launchers and the release.
- **Why.** Dependencies point one way, downward. Core never needs to know that neuro exists, so it can be built and tested on its own. Only the application module knows the whole application.
- **What it decided here.** Absorbing mgui-exec into core was considered and turned down. The init files name 51 classes from neuro, so moving them into core would make core depend on neuro. mgui-exec stays as the application module, cut down to that job (1.3).
- **A leak found on the way.** Core's `PipelineFork` loads an icon that only mgui-exec had: a dependency pointing upward. It worked only because the release puts every module on one classpath.
  - Maven builds and tests each module with only the dependencies it declares, which makes leaks like this easier to catch.

### One parent POM, one POM per module
- **What it is.** The root `pom.xml` is the *parent*. Each module's `pom.xml` names it, and inherits its settings: the Java release, the encoding, the compiler's options. The parent also lists the modules, so `./mvnw verify` at the root builds all five, in dependency order (Maven calls this the *reactor*).
- **Versions in one place.** The parent's `dependencyManagement` fixes the version of every library, and `pluginManagement` that of every Maven plugin. A module names a library without a version, so the whole build uses one version of each, and an upgrade is a one-line change.
- **Why pin the plugins.** Maven picks a default version of its plugins for the steps a build always runs: compiling, testing, packaging. The defaults change with Maven's version. Pinned, the build behaves the same until someone changes it on purpose.
- **Fail early, with a clear message.** The build starts by checking the JDK (21 or later) and Maven's version (the Maven Enforcer plugin). On JDK 17 it stops at once and says to use JDK 21, instead of failing later with a puzzling compiler error.
- **Here (2026-12-15, 1.3-3).** Built from a fresh clone, with no libraries downloaded, the five modules gave the same classes as `javac` on the same sources with 1.0.32's jars. The one difference was the debug names of a constructor that `javac` generates. Compiled against JUNG's jar rather than its source, `javac` doesn't know the parameters' names, and writes `arg0`.

### What a library brings along (transitive dependencies)
- **What it is.** Each library on Maven Central has a POM that names the libraries *it* needs. Maven reads them and adds those too, level by level: `./mvnw dependency:tree` shows the result.
- **Why it beats a hand-made `lib/` folder.** ModelGUI 1.0.32's folder was collected by hand, and it missed XMLBeans, which POI needs to write `.xlsx` files. So that export failed, with `NoClassDefFoundError`. Declared through Maven, POI brings XMLBeans, and the export works.
- **Scopes.** A dependency is needed to compile (*compile*), only to run (*runtime*: jHDF's compression libraries), or only for tests (*test*: JUnit). Each scope puts the library on the right classpaths, and keeps test libraries out of the release.
- **Exclusions.** A library's POM can name more than it needs. An *exclusion* leaves such a dependency out.
  - GlueGen's runtime POM names ANTLR, which only GlueGen's code generator uses.
  - POI brings copies of XML APIs that the JDK has had since Java 6. Java 9 and later ignore such copies on the classpath anyway, and one of them, xml-apis, is under a licence that doesn't fit the GPL.
  - Leave something out only after checking it isn't used: here, the `.xlsx` export wrote the same file without them.
- **The parent's versions apply to them too.** `dependencyManagement` sets the version of a library wherever it turns up, including when another library brings it. That keeps the build predictable, but raising one library can mean raising another: Commons Compress 1.26 needs Commons IO 2.15.1, and the parent POM set 1.4, so Compress would have compiled and then failed when run.

### Security alerts on libraries
- **What they are.** Dependabot compares the libraries in the POMs with GitHub's database of published vulnerabilities, and raises an alert for each match. With *security updates* on, it also opens a pull request that raises the version.
- **Check before merging.** An alert says a library has a flaw, not that ModelGUI is exposed to it. For each one, read the advisory and find whether ModelGUI's code reaches the flawed part. Here (2026-12-16), most of the first 14 concerned code ModelGUI never calls.
  - **An alert that doesn't apply** can be *dismissed*, with a reason that others can check, such as "vulnerable code is not used".
  - **Dependabot's pull request raises one library at a time,** and changes no code. Two of its first five didn't compile, because POI 4 removed methods ModelGUI uses; nothing built pull requests then. CI builds them now (1.5), so such a pull request shows red. A planned upgrade, with tests, does the code changes too.
- **What it misses.** GitHub reads the POMs without running Maven, so it sees only the libraries they name, not those that libraries bring along. A vulnerability database such as [OSV](https://osv.dev) can be asked about the full list from `./mvnw dependency:list`. GitHub's *automatic dependency submission* does that on each push.
  - **Here,** the full list is checked against OSV before each release (2027-01-02). Automatic submission waits: for Maven it runs an action from outside the repository's allowed list, and turning it on would mean widening that rule. A new tool's permissions are part of its cost.

### Let a new release settle before adopting it
- **What it is.** Wait some days after a release before moving to it, unless it fixes a security problem that affects you.
- **Why.** A release's problems are mostly found in its first days.
  - **Bugs.** Maven Wrapper 3.4.0 came out on 2026-12-25, and 3.4.1 followed a week later with security fixes to its new installer. So ModelGUI's wrapper upgrade waits about a month (1.3-8).
  - **Attacks.** Someone who takes over a project's account can publish a malicious release, and whoever updates first is hit. Such releases are often found and withdrawn quickly: in 2025, malicious releases of widely used packages on npm, JavaScript's registry, were withdrawn within hours.
- **Security fixes don't wait.** There the risk is the other way round: the flaw is already published.
- **Here.** Dependabot proposes a release of an action only once it is a week old (its `cooldown`, 1.3-5). Its security updates come straight away ([github.md](github.md#dependabot)).

### Build paths with the path API, not strings
- **The problem.** Code that treats paths as text bakes in one system's conventions: "/" between folders on macOS and Linux, "\" on Windows, and a drive letter there too. `.smodz` saving made names relative by removing the folder followed by "/", which never matched on Windows, so its archives kept absolute paths and couldn't be opened (2-24, 2027-01-01).
- **The fix.** Java's `Path` knows the system's rules: `root.relativize(path)` gives the part of `path` under `root`, and `path.startsWith(root)` compares folders, not characters. Only where a format fixes the separator, as archives fix "/", convert at the end.
- **Test on each system.** The bug showed only on Windows. A test run only on macOS or Linux would have passed. CI on all three systems (1.5-3) makes this routine.

### An upgrade can move more than one library
- **Shared dependencies.** POI uses Commons IO and Compress, as ModelGUI does, and the parent POM pins one version of each for the whole build. POI 6 needs versions far newer than the pins (Commons IO 2.22 against 1.4), so upgrading POI meant upgrading them too, with their own tests.
- **Check which classes are missing.** A library's POM says which version it was built with, not what it really needs. Searching its class files for the classes it uses, and checking each against the pinned jar, shows what is missing: 11 of 17 in Commons IO, 2 of 8 in Compress, 1 of 18 in Commons Math (here, 2027-01-01).
- **A copy of a library's code can break when the library changes.** ModelGUI's tricubic spline is a modified copy of Commons Math 3.2's. Math 3.4 began computing a spline's derivatives only on request, so with 3.6.1 the copy fails. The characterisation test, written first, caught it, and Math stays at 3.2 until the copy is reworked.
- **Builds can clash with the editor.** VS Code's Java extension rebuilds into the same `target/` folders as Maven whenever a POM changes. A Maven build at the same moment can find classes missing, or fail to clean. Wait for the editor to finish, then build again.

### Reproducible builds
- **What it is.** The same source gives the same jars, byte for byte, whoever builds it and wherever.
- **Why it matters.** Anyone can then check that a released jar was built from the published source, by building it again and comparing checksums. A difference means something was added along the way. Phase 1.6 can publish the jars' checksums with each release.
- **What usually spoils it.**
  - *Timestamps.* A jar is a zip file, and each entry records when it was written. The parent POM sets one fixed date for every entry (`project.build.outputTimestamp`).
  - *Line endings.* The build copies the POMs and resources into the jars as they are checked out: CRLF on Windows, LF elsewhere. So `.gitattributes` checks those files out with LF on every system ([Line endings](#line-endings)).
- **Here (2026-12-15).** The working copy, a fresh clone checked out the Windows way and one checked out with LF throughout, as on Linux, gave identical jars.

### Compiler warnings: report them now, fail on them later
- **What they are.** With `-Xlint:all`, `javac` reports code that compiles but is suspect: raw generic types, unchecked casts, methods the JDK has deprecated or will remove.
- **Here.** The sources give 3,509 warnings. Making them fail the build would stop everything, so the build reports them and phase 2 works through them. 230 come first, because they can break on a future JDK: constructors such as `new Integer(5)`, `finalize()`, `Class.newInstance()` and old mouse-event masks, all deprecated or due for removal.
- **Then turn them into errors, a kind at a time,** once a kind is down to zero (`-Werror` with `-Xlint:` naming only those kinds). The count can then only go down.
- Maven shows the first 100 warnings of each module, the compiler's default. The full count comes from running `javac` with a higher `-Xmaxwarns`.

### Editors compile with their own compiler
- **What it is.** VS Code's Java extension and Eclipse both compile with Eclipse's compiler (ECJ), not the JDK's `javac`, so that they can recompile one file as you type. They read the POMs for the libraries and the Java version, but each compiler has its own checks.
- **Here (2026-12-17).** The build reports 3,509 warnings; VS Code shows over 4,000, adding checks such as unused variables and labels. The build's count is the one the plan tracks (2-20). In the editor, the Problems panel's filter can hide warnings.
- **An editor's setup can go stale.** It keeps its own record of the projects. VS Code's still held the setup from before the POMs, a plain folder of Java files with no libraries, and showed "Java: Warning" until "Java: Clean Java Language Server Workspace" cleared it. A fresh import shows what someone cloning the repository sees.

### Java modules (JPMS), and why they wait
- **What it is.** Since Java 9, a jar can carry a `module-info.java` that gives it a name and states two things:
  - `requires`: which other modules it uses.
  - `exports`: which of its packages others may use. Everything else is private to the module, even `public` classes.
- **How it differs from the classpath.** The classpath is one big pile of classes, where anything can reach anything. The *module path* checks the declarations, at compile time and again at startup. A missing module stops the program at launch, instead of failing later with `ClassNotFoundException`.
- **How it differs from Maven modules.** A Maven module is a unit of the *build*: it decides what is on the compile classpath. A JPMS module is a unit of the *runtime*: the JVM itself enforces the boundaries. Phase 1 brings the first. The second is optional and comes later, if at all.
- **What it costs.**
  - **Split packages are forbidden.** No package may appear in two modules. A check on 2026-12-03 found none between core, neuro and exec once 1.3 removes the duplicated icons. Folders of resources count as packages too.
  - **Reflection must be allowed.** Code that loads classes by name, as the init file does, needs the target packages to be exported or `opens`'d.
  - **Every library must be a module.** None of the 35 jars in the old `lib/` has a `module-info` or an `Automatic-Module-Name`. Several bundle copies of others (camino holds Jama, and jarchivelib holds commons-compress), and the HDF and POI jars split packages among themselves. Newer versions from Maven Central fix most of this.
  - JOGL also needs `--add-opens` flags into the JDK (1.4).
- **What it would give ModelGUI.** Core could hide its internals from neuro and from plugins. `ServiceLoader` registration (phase 3) is built into module declarations (`provides` and `uses`). `jlink` can build a slimmed-down Java runtime to bundle with the installer.
- **When.** After phase 3 at the earliest, once the init-file registry has moved to `ServiceLoader` and the old libraries are replaced. Until then the classpath is fine, and Maven's per-module dependencies already catch most layering leaks.

### Tags mark releases
- **What it is.** A tag is a fixed name for one commit, such as `v1.0.32`. Unlike a branch, it never moves, so it always answers "which code was this release?".
- **Two kinds.**
  - A *lightweight* tag is only the name.
  - An *annotated* tag is an object of its own. It records who made it, when, and a message, so it documents itself. `git describe` and most release tools only consider annotated tags by default, so releases get annotated ones.
- **What it changed.** The tag imported from mgui-core was lightweight. It is now annotated, and its message records where it came from: the old repository, the old commit ID and the GitHub release.
- **Tag names are a namespace.** The imported tag is called `mgui-core-v1.0.32`, because it marks a commit in core's own history, from before the modules were joined. Plain `v…` names stay free for releases of the whole repository, starting with 2.0.0-alpha.1 (1.6).

### Retire a repository by archiving it
- **What it is.** Archiving makes a GitHub repository read-only: no pushes, issues or pull requests. It stays visible, its links and clone URLs keep working, and its releases stay downloadable. It can be undone.
- **Why not delete it.** Deleting would break every link to it, from papers, other projects and old clones, and lose its issues and releases.
- **The order matters.** An archived repository takes no changes, so everything else comes first:
  - Move the open issues. GitHub moves issues between repositories of the same owner, and the old links redirect.
  - Add a pointer to the README, and tag the final state.
  - Archive last.
- **The final tag.** `legacy-final` marks where each old repository ended. This repository holds the same history under different commit IDs, because the import rewrote them, so each tag's message names the matching commit here.
- **Here.** mgui-core, mgui-neuro, mgui-exec and the JUNG fork were archived on 2026-12-08, right after neurocoglab/mgui went public.

### Branches and pull requests
- **What it is.** Every change is made on a short-lived branch and reaches `main` through a *pull request*: a request to merge the branch. It shows the diff, says what changes and why, and collects review comments.
- **Why.** `main` only receives changes someone has looked at. Mistakes are caught on the branch, where they cost nothing. The discussion stays next to the commits it led to.
- **With one maintainer.** The review is you checking the work, much of it Claude's, before it lands. From phase 1.5, CI also builds and tests every pull request on three operating systems before you merge.
- **How it is merged here.** With a merge commit, so the branch's single-purpose commits arrive unchanged. The reasons are in [github.md](github.md#merging).
- **The steps** are in [CONTRIBUTING.md](../CONTRIBUTING.md).

### Stacked pull requests
- **What it is.** A pull request whose branch starts from another open pull request's branch, not from `main`. Its base is that branch, so it shows only its own commits.
- **Why.** Work can go on while the first one waits for review, and the second can build on what the first adds.
- **The order matters.** Merge the first one first. GitHub then deletes its branch and moves the second one's base to `main`. Because merges here keep the commits' IDs, the second still shows only its own commits.
- **Here.** The pull request that removed `GridSampleModel` and Colt updates THIRD-PARTY.md, which the 0.5 pull request adds, so it is stacked on that one.

### Let the server enforce the rules
- **What it is.** GitHub *rulesets* apply rules to branches and tags on the server, whoever pushes. A rule that lives only in a document relies on everyone remembering it, every time.
- **What it protects.** A force push to `main` can erase history for everyone. A moved tag would make "which code was 1.0.32?" unanswerable. The rulesets make both impossible, even by accident, and even for an admin.
- **Least privilege for automation.** CI workflows run code, so they get only what they need: a read-only token, and only GitHub's own actions, each pinned to a commit ID.
  - Pinning matters because a tag such as `@v4` can be moved. In March 2025, attackers moved the tags of the widely used `tj-actions/changed-files` action to malicious code. Every workflow that used it by tag printed its secrets into its logs, which are public for public repositories.
- **Required checks.** The same idea for tests. A red check that can be merged past is easy to overlook; one that blocks the merge can't be. Since 2027-01-02, GitHub won't merge a pull request into `main` until CI passes and code scanning finds nothing new and serious ([github.md](github.md#required-checks-since-2027-01-02)).
  - Each check is tied to the app that reports it, GitHub Actions, so nothing else can post a passing result under its name.
  - GitHub can also require each pull request to be tested against the latest `main` (*up to date*). That catches two changes that each pass but break the build together, at the cost of running CI again after every merge. It's off here: with one maintainer, and pull requests that seldom touch the same code, such a pair is rare, and the build after each merge would show it.

### Licences, and code by others
- **What a licence is.** The permission to copy, change and share code. Code without one is "all rights reserved": nobody may redistribute it, however freely it was once handed around.
- **ModelGUI's licence is the GPL, version 3 or later.** Anyone may use, change and share ModelGUI, but what they distribute must stay under the GPL, with its source. This is called *copyleft*.
- **Compatibility.** Code combined with GPL code must allow at least what the GPL allows, and demand nothing more.
  - Permissive licences fit: BSD, MIT, Apache 2.0, public domain, and the LGPL.
  - Extra conditions don't: "no military use", "don't disparage the author", "promise not to use it in nuclear facilities". Nor does "GPL version 2 only", because the two versions' conditions differ.
- **Notices.** Permissive licences ask for one thing: keep the copyright notice and the licence text with the code. That is why `jung/license.txt` and [THIRD-PARTY.md](../THIRD-PARTY.md) exist.
- **What the review found.** The repository holds more code by others than was credited, and some of it carried ModelGUI's own header. A header records who owns the code, so it must never be replaced. Six open questions go to phase 1.2.
- **Read what a permission covers.** A licence names each thing it allows. The convex-hull code's author wrote "You can copy the code and modify it for your own purposes" (1998). That covers using it in your own work, but says nothing about *distributing* it, which every ModelGUI release does. So ModelGUI replaced the code with its own (1.2-17, 2026-12-16, [THIRD-PARTY.md](../THIRD-PARTY.md#resolved-licence-questions)).
- **Data and designs have licences too.** Ten of ModelGUI's colour maps use the colours of ColorBrewer's schemes. A handful of colour values may not be protected on their own, but ColorBrewer publishes them under the Apache License 2.0 and asks for an attribution, and giving it costs nothing. So THIRD-PARTY.md lists them, like code by others (2026-12-17).

### A licence list covers a project, not each file
- **What it is.** A library's POM lists every licence that appears anywhere in the project: in its build tools, its tests, optional parts. What matters for ModelGUI is which code is in the jars it ships, and under which terms.
- **How to find out.** The project's licence file, here JogAmp's `LICENSE.txt`, says which folders each licence covers. The jar's contents say which of those folders ship. And the files' own headers say what each file carries.
- **Here (2027-01-01).** JOGL's and GlueGen's POMs list the Apache License 1.1 and BSD 4-clause, which don't fit the GPL. GlueGen's 4-clause code is a parser used only at build time, not in its runtime jar. JOGL's Apache 1.1 code is 40 font files that ship in its jar.
- **Old headers can outlive a licence change.** Those 40 files came from Apache Batik before 2004, when the Apache Software Foundation moved its projects to Apache 2.0. The Foundation publishes its own versions of them under 2.0; copies made earlier kept the old headers.

### OpenJDK, not Oracle's JDK
- **What it is.** Java is developed in the open as *OpenJDK*, under the GPL version 2 with the Classpath exception. Several vendors build it and give it away for any use: Eclipse Temurin, Microsoft, Amazon Corretto, Azul Zulu, Red Hat. *Oracle JDK* is Oracle's own build of the same code, under Oracle's licence.
- **Same code, different terms.** The classes that the `GridSampleModel` test relied on are identical in Oracle JDK 17.0.12 and OpenJDK 17.0.12. Only the header differs.
  - Oracle's reads "ORACLE PROPRIETARY/CONFIDENTIAL. Use is subject to license terms".
  - OpenJDK's gives the GPL.
- **Why Oracle's terms are a problem.** They have changed several times, and each version's free updates end.
  - Oracle JDK 8 updates after 1.8.0_202 (January 2019), and Oracle JDK 17 updates after 17.0.12 (July 2024), come under Oracle's OTN licence. It is free for personal use and development, but production use needs a paid subscription.
  - A free program shouldn't make its users check terms like these.
- **The trap of the last free update.** Staying on it means no more security fixes.
  - The old Eclipse setup used Oracle JDK 1.8.0_202, and this machine's JDK 17 is Oracle's 17.0.12: in each case the last update under free terms.
  - 17.0.12 has had no security fixes since October 2024. OpenJDK builds get them, free.
- **What it changes here.** ModelGUI targets OpenJDK 21 (decision D4 in the [plan](plan-phase-0-1.md)), CI builds with Temurin, and installers (phase 6) bundle an OpenJDK runtime, whose licence allows that.

### Same source, different bytecode
- **What `--release` fixes.** `javac --release 17` compiles against Java 17's API and writes Java 17 class files. The result runs on Java 17 and later, whichever JDK compiled it.
- **What it doesn't.** How the compiler turns code into bytecode can change between JDKs. On 2026-12-08 the sources gave 2,256 class files with JDK 17's `javac` and 2,240 with JDK 21's.
  - The 16 missing files are `$SwitchMap$` helpers. JDK 17 writes one for a `switch` over an enum, so that the switch still works if the enum is changed and recompiled on its own.
  - When the enum is declared in the same class as the switch, the two are always compiled together. So JDK 21 switches on the enum's position directly, and writes no helper.
- **Why it matters.** The same behaviour doesn't mean the same bytes. Tests show that a change kept the behaviour; comparing class files only works when both builds use the same JDK.
- **And the same compiler.** Eclipse has its own compiler (ECJ), and its bytecode differs from `javac`'s. It builds a string with `new StringBuilder("text")` where `javac` writes `new StringBuilder().append("text")`, and Eclipse, by default, keeps local variables that are never read. To check that some source matches an old jar, compile it the way the jar was compiled.
  - **Here (2026-12-14).** Compiled with `javac`, the rebuilt JEP Lite differed from ModelGUI's old jar in 23 of its 49 classes. Compiled with Eclipse's compiler of 2014–2016, for Java 7 and keeping unused variables, all 49 matched, apart from their line numbers. That match shows the changes rewritten from the jar are the ones it contains.

### Strong encapsulation, and `--add-opens`
- **What it is.** Since Java 16, the JDK's internal packages, such as `sun.awt`, are closed to other code (JEP 396; Java 17 removed the way around it, JEP 403). Libraries written before then sometimes reach into them.
- **The fix.** `--add-opens module/package=ALL-UNNAMED` opens one internal package to the code on the classpath. It is a startup flag, so it goes in the launcher, not in the code.
- **Here.** The 1.4 spike (2026-12-13) found two. JOGL needs `--add-opens java.desktop/sun.awt=ALL-UNNAMED`, and Foxtrot, which runs file loading in the background, needs `--add-opens java.desktop/java.awt=ALL-UNNAMED`. Each flag opens a small gap in the JDK's protection, so the launcher lists only the flags a test showed are needed.

### Native code in a Java program
- **What it is.** Some libraries call code compiled for one system and processor, through JNI, the Java Native Interface. JOGL does, to reach OpenGL, which draws ModelGUI's 3D windows. The compiled files are `.dll` on Windows, `.so` on Linux and `.dylib` on macOS.
- **How JOGL ships it.** Beside each Java jar, JOGL publishes one *natives* jar per system. At run time, JOGL finds the one for its system next to its own jar, unpacks it to a temporary folder and loads it. All four desktop systems' jars come to 1.4 MB, so ModelGUI includes them all, and one build runs everywhere (1.4-2).
- **Java is tightening access.** Since JDK 24, loading native code prints a warning, and a later release will refuse it unless the program is started with `--enable-native-access` (JEP 472). As with [`--add-opens`](#strong-encapsulation-and---add-opens), the launcher says what the program needs, and the JDK can refuse everything else.
- **The cost.** Native files must exist for each system. JOGL publishes none for Windows on ARM, for example, and HDF Java's were missing for Apple Silicon: one reason MINC volumes are now read in pure Java (1.2-6).

### A changelog for people, a history for developers
- **What it is.** `CHANGELOG.md` lists, per release, what changed for the people who *use* ModelGUI: Added, Changed, Fixed, Removed, Security. The git history records every change for the people who *work on* it.
- **Why both.** Someone deciding whether to upgrade wants "what changes for me?", not two hundred commit messages.
- **How it is kept.** Each pull request that users would notice adds a line under "Unreleased". A release renames that section to its version number.
- **Version numbers.** From 2.0.0, MAJOR.MINOR.PATCH ([Semantic Versioning](https://semver.org)): the major number rises when something stops working the old way, the minor for new features, the patch for fixes.

### Keep old addresses working
- **The idea.** A published address ends up in places you can't edit: papers, emails, bookmarks, old READMEs. When content moves, the old address should still lead to it. Tim Berners-Lee's note "Cool URIs don't change" (1998) made the case.
- **How.** Keep the name and change only what serves it. A domain you own can point anywhere, so `resources.modelgui.org` can move to a new host and forward its old paths, and nothing that links to it needs to change.
- **The risk it avoids.** A dead link is the mild failure. The worse one is a domain that lapses: whoever registers it next controls every old link, and every program that still fetches from it.
- **Here.** `resources.modelgui.org` pointed at a host that was gone. On 2026-12-09 the maintainer, who owns `modelgui.org`, pointed it at a new server under the same name. Its old paths work again as their files come back ([plan.md](plan.md#open-decisions)).

### Report security problems privately
- **What it is.** `SECURITY.md` asks people to report a vulnerability privately, not in a public issue. The maintainer fixes it, and only then is it published, as a security advisory. This is called *coordinated disclosure*.
- **Why.** A public report tells attackers about the problem before users can install the fix.
- **The same goes for problems the project finds itself,** for example through code scanning. The public docs and the tracker say that there is one, and when it will be fixed; its details are published with the fix, in the CHANGELOG's Security section.

### Static analysis: finding bugs without running the code
- **What it is.** A tool reads the source code, without running it, and flags code that looks like a known kind of bug. Compiler warnings are a simple form. GitHub's *code scanning* runs a thorough one, CodeQL: it turns the code into a database, then runs queries over it, each written for one kind of bug.
- **Following the data.** Many security queries trace data from a *source* an attacker could control to a *sink* where it can do harm: an SQL statement, a file path, an XML parser. Data that reaches a sink without being checked raises an alert. This is called *taint tracking*.
  - Which sources count is the *threat model*. GitHub's default counts only data from a network; the other choice adds local sources, such as files.
  - The right choice follows what the program reads, and that changes. Today ModelGUI mostly reads files the user opens, so adding local sources may suit it, at the cost of more alerts. But it is meant to become web-enabled, fetching data and reading remote streams, and then much of what it reads comes from a network.
- **An alert is a lead, not a verdict.** Some are real bugs; some are false alarms, or risks that don't apply here. Each one is looked at (*triaged*): fixed, or dismissed with a reason that GitHub keeps.
- **Why on every pull request.** A new problem is flagged on the lines that bring it in, while they are fresh, instead of years later.
- **What it can't see.** It analyses the repository's own code, not the libraries it calls. Known bugs in libraries are Dependabot's job, once the build lists them (1.3). The rest are found by reading, as below.
- **Here (2026-12-15).** Code scanning was turned on with GitHub's default setup ([github.md](github.md#code-scanning-on-since-2026-12-15)). Its first scan raised 38 alerts:
  - 3 were *Zip Slip* ([below](#a-name-from-a-file-isnt-a-safe-path)). CodeQL traced the name of each file in an archive (the source) to the file ModelGUI wrote (the sink). Fixed the same day (1.5-6), and described in the CHANGELOG then, as [above](#report-security-problems-privately).
  - Checking the fix turned up the same bug in a library, jarchivelib, where CodeQL doesn't look. Nothing called the one method that used it, so both were removed.
  - 35 flag `x += y` where `y` is the wider type, such as a `double` added to a `float`. Java converts the result back silently, so it can lose precision or overflow, which is why CodeQL rates them highly. In geometry code that works in `float`, it is usually deliberate. Phase 2 looks at each one: writing the cast out changes nothing in the compiled code, but says it is meant.

## Planning the work

### Action items as a dependency graph
- **What it is.** Each action item lists the items that must be finished before it can start: its *dependencies*. Together the items and their dependencies form a graph.
- **What the graph answers.**
  - What can start now: an item whose dependencies are all done. Everything else is blocked, and the graph says by what.
  - What a delay holds up: the items that depend on a late one, directly or through others. The POMs (1.3) are an example: CI, the run command, the tests and the archiving of the old repositories all wait for them.
  - In what order to work: with one person doing the work, the total effort sets the finish date. The dependencies set the order.
- **What it changed.** The [tracker](tracker/index.html) holds the items, in `docs/tracker/data.js`. An open item shows as blocked until its dependencies are done, without anyone having to mark it.
- **The graph is only as good as its dependencies.** A missing one makes an item look ready, and the timetable look shorter, than they are.
  - Here, the tracker showed the POMs (1.3-3) as ready. But a Maven build takes every library from Central or `third-party/`, and three that compiled code still used were in neither: JAI, `mgui-security` and HDF Java. The items that remove them now come first (2026-12-14).
  - One dependency pointed the wrong way: jHDF (1.2-6) waited for the POMs, which in fact need it.
  - So before starting an item, check what it really needs, not only what the graph says.
- **One cost.** The plan's checkboxes and the tracker's statuses say the same thing twice. This duplication is accepted for now: the plan explains, the tracker counts. A pull request that finishes a task updates both.

### Do the riskiest step first
- **What it is.** When one step could overturn the plan, take it as early as its dependencies allow. A short, throwaway experiment that answers one question is called a *spike*.
- **Why.** Whether Java3D and JOGL run on JDK 21 decides how phase 1 goes. It is better to find out in January, before the build is written around them, than in April.
- **Here.** The spike (1.4) is scheduled straight after the JDK is installed, ahead of the Maven build. It needs only the jars, not the build.

### Estimates: add a buffer, then check them
- **The problem.** Estimates of software work are usually too low. People estimate the work they can foresee, and the surprises come on top.
- **What the timetable does about it.**
  - Every estimate gets a buffer: 25% by default.
  - The timetable gives a range, at 1 and at 2 days a week, not a single date.
  - The rough estimates, phases 3 to 5, are estimated again when each phase gets its detailed plan.
- **Checking them.** When a task is done, record the days it took (`spent`) next to its estimate. After a few tasks, the tracker shows the ratio. A ratio of 1.4 means the buffer should be +40%. Measured this way, the timetable gets more accurate as the work goes on.

### A baseline stays put; the projection moves
- **What it is.** The timetable has two sets of dates.
  - The *baseline* is the plan as agreed: the milestone targets set on 2026-12-08, at 1.5 days a week with a 25% buffer.
  - The *projection* is the tracker's current estimate. It is worked out again from what is done and what is left each time the page opens.
- **Why keep them apart.** The gap between them is the news. A milestone projected after its target is slipping; one projected before it is ahead. If the targets moved with the projection, every milestone would always look on track, and the drift would be hidden.
- **When the baseline does change.** When the plan changes, not when the estimates do: a change of scope (a subsystem dropped, a phase split), or of the time available (a different number of days a week). The plan's log then records the old and the new targets.
- **What it decided here.** The last phase 0 tasks were done on 2026-12-08, and phases 2 and 3 were then projected a month ahead of their targets. The targets were kept: being ahead is what the tracker should show.

### Record why a decision was made, so it can be revisited
- **What it is.** A decision is written down with its reasons and its date: here, in the plan's log and in the document it concerns. Larger projects keep *architecture decision records* (ADRs), one short file per decision, for the same purpose.
- **Why.** A decision rests on what was known when it was made. When one of its reasons stops holding, the decision deserves a second look. Without the reasons written down, nobody notices.
- **What it changed here.** The database data sources were to be removed (2026-12-03), for two reasons: `mgui-security`'s published keys, and drivers from 2008 and 2010. On 2026-12-08 the keys turned out to be moot, but the removal stayed on the list. The survey for it (2026-12-14) prompted a second look, and the decision was reversed (2026-12-15): the data sources stay, and only the password code is replaced.
- **Reversing is cheaper before the work is done.** The survey cost a little time and still serves as a map of the code. The removal itself would have cost more to undo.

## Designing features

### Keep the ideas, not the prototype
- **What it is.** Old code can hold a good idea in a form that isn't worth keeping. Before removing it, write down what it did and what it got right, in a design note. The note carries the idea forward; the code stays in the git history.
- **Here (2026-12-17).** ModelGUI's simulation code had sound ideas: models stepped by an engine, an environment with inputs and outputs, delayed connections. But it was unfinished: a test run failed on the first time step. [simulations.md](simulations.md) records its ideas and what a new design needs, so phase 2 can remove the code without losing the aim.
- **Try it before judging.** Reading the code suggested it was only hidden: no menu opened its panel. Running it showed it had never worked. A short run with a small example settled what reading couldn't.

### Save a file by writing a new one and swapping it in
- **What it is.** To change a file, write the new version to a temporary file in the same folder. Then move it over the original in one step: in Java, `Files.move` with `ATOMIC_MOVE`. Keep the previous version as a backup.
- **Why.** Writing over a file in place leaves it half-written if the program crashes, the disk fills up or the power fails part-way. A move within one folder happens completely or not at all, so the file is always either the old version or the new one.
- **Here.** CSV and Excel files opened as data sources (2-11, 2-12) hold users' own data. Their tables are edited in a copy, in an in-memory database, and saving uses this pattern, with a backup. HSQLDB's text tables, which write into the CSV file directly, weren't chosen partly because a crash can leave the file half-written.

### Test for failures that give no error
- **What it is.** Some mistakes don't throw an exception: they just give an empty or wrong result. A test that checks only that nothing failed misses them. A good test uses data with a known answer, and checks that the answer comes back.
- **Here.** In a test of a CSV driver (2026-12-15), ModelGUI's link query, `WHERE (label = '3')`, found nothing once `label` was declared a number. The key is quoted, so it is text, and text never equals a number. There was no error: in the app, the vertices would simply have got no values. So link columns stay text, and the tests for CSV and Excel data sources check that a link finds its values.

### Let the model say what it needs, and the UI supply it
- **What it is.** When code in the model needs something from the user interface, it doesn't call the interface. It defines a small interface of its own that says what it needs, and the application hands it something that does that. This is *dependency inversion*: the detail (a Swing dialog) depends on the model's interface, not the other way round.
- **Why.** The model can then run without a screen: in a test, in a script, on a server. And the way of asking can change without touching the model, for example to a console prompt or the operating system's keyring.
- **Here (1.2a-2).** `SessionCredentialStore`, in `mgui.datasources`, needs a way to ask for a password. It defines `PasswordPrompt`, with one method, `askPassword(url, login)`. The application passes it `PasswordDialog`, which shows a dialog; a test passes a prompt that answers from a script. Phase 4 separates model and view throughout ModelGUI, and this is the pattern it uses.

### A name from a file isn't a safe path
- **What it is.** A file name that comes from data, such as the files listed in an archive, a link in a model file or a download, is untrusted input. Joined to a folder, a name with `..` in it, or an absolute one, can point anywhere. Before using it, normalise the joined path and check that it is still inside the folder. The attack is called *path traversal*; with archives, *Zip Slip*.
- **Why normalise first.** `folder/a/../../x` starts with `folder/` as text, but leads outside it. Java's `Path.normalize()` removes the `..` steps, so the check sees where the path really goes.
- **Here (1.5-6).** ModelGUI unpacked compressed shape models (`.smodz`) by writing each file to the folder plus the name stored in the archive. A crafted archive with a name such as `../../file` could write that file anywhere the user can, for example where it would run at the next login. Since 2026-12-15 every extracting function refuses such a name, and stops.
- **Why it matters more later.** The planned web features bring in names from other people's servers, which need the same check.

### Feed a parser broken files ("fuzzing")
- **What it is.** A *parser* turns bytes from a file into data structures. Fuzzing feeds it many files with random damage, and watches for anything worse than a clean error: a crash, a hang, running out of memory. Tools such as AFL and Jazzer automate it, guided by which code each input reaches.
- **Why.** A file can come from anywhere. In C, a parser bug on a crafted file can overwrite memory, and attackers use that: the HDF5 C library that ModelGUI 1.0.32 used has published bugs of exactly this kind. In Java, the same bug ends in an exception, but a size read from the file can still make the program allocate gigabytes or loop for ever.
- **Here (1.2-6).** ModelGUI's new netCDF reader checks every count and offset in a header against the file's length before using it. A short program then damaged the headers of two small MINC 1.0 files at random, 10,000 times, with a 256 MB heap. Every damaged file either read or failed with an `IOException`. Through the whole volume reader, 6,000 more took at most 130 ms each.

### Keep the interface, change what's behind it (an adapter)
- **What it is.** When a library is replaced, the code that used it can stay as it is if something new presents the old library's interface, built on the new one. That something is an *adapter*.
- **Why.** The code that used the library is then unchanged, so its behaviour can't have changed, and a reviewer reads a small diff. Cleaning up the interface can come later, as its own change.
- **Here (1.2-6).** `MincVolumeMetadata` used HDF Java's groups, datasets and attributes, and HDF Java's habits: members in name order, values always as arrays, unsigned numbers in signed types. `MincFile` gives it the same, read by jHDF or by the netCDF reader. Its diff is the imports, how the file is opened, and two lines that close it. Phase 2 can then give MINC reading a cleaner design, with tests.

### Test with stand-ins ("test doubles")
- **What it is.** To test code that talks to something you can't or don't want to use in a test, such as a database server or a person at a dialog, replace that thing with a small stand-in that behaves in a known way. Stand-ins are called *test doubles*. A *stub* gives fixed answers; a *fake* is a simple working version; a *mock* also checks how it was called.
- **Why.** The test runs anywhere, in a second, and can make things happen that are hard to arrange for real: a refused password, a server that is down.
- **Here (1.2a-2).** The password code was tested with two stand-ins, and no database server:
  - A JDBC driver for `jdbc:stub:` addresses, which accepts one password and records what it was given. Java's `Proxy` makes its connections, with every method returning an empty answer.
  - A password prompt that answers from a list and counts the questions.

  So the test could check the things that matter: that ModelGUI asks once, asks again after a refusal but not after a server failure, and sends the password it was given. Phase 2's tests use the same idea.

### The JDK's internal classes can disappear
- **What it is.** Java's supported API is the `java.*` and `javax.*` packages. The JDK also contains internal classes, in packages such as `sun.*` and `com.sun.*`, that its own code uses. They carry no promise: any release can change or remove them. Since Java 9, most are also locked away unless a flag such as `--add-opens` opens them ([above](#strong-encapsulation-and---add-opens)).
- **How to find them.** The JDK's `jdeps` tool reads compiled classes and lists what they use. `jdeps --jdk-internals` lists uses of internal classes, with a suggested replacement where there is one.
- **What it can't see.** A class named in a string and loaded with `Class.forName` doesn't show up in the compiled code, so no tool flags it. It fails only when it runs.
- **Here (1.2a-3).** ModelGUI's ODBC driver named the JDBC-ODBC bridge, `sun.jdbc.odbc.JdbcOdbcDriver`, in a string. Oracle removed the bridge in Java 8, so the driver couldn't load in 1.0.32 either: only the start-up log showed it. It was removed on 2026-12-15. `jdeps` was then run on the whole build:
  - ModelGUI's own code uses no internal classes.
  - Foxtrot uses `sun.awt`, which the flag JOGL needs already opens.
  - OSP's encryption tool used `sun.misc.BASE64Decoder`, removed in Java 9. ModelGUI never called that tool, which went with the OSP jar (2026-12-17).

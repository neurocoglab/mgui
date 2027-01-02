# Third-party code and libraries

ModelGUI is licensed under the GNU General Public License, version 3 or later ([LICENSE](LICENSE)). Parts of this repository were written by others, and the application uses libraries written by others. This file lists both, with their licences.

Status: first version, 2026-12-04. Items marked **open** are listed with what needs doing under [Open licence questions](#open-licence-questions). The library versions and Maven coordinates are confirmed in phase 1.2 ([plan](docs/plan-phase-0-1.md#12-dependencies)).

## Code by others in this repository

| Code | Where | Copyright | Licence |
|---|---|---|---|
| JUNG 2.0.1, as forked by neurocoglab | `jung/` | Regents of the University of California and the JUNG Project, 2003–2009 | BSD: [jung/license.txt](jung/license.txt). The fork's repository added a GPLv3 `LICENSE` ([jung/LICENSE](jung/LICENSE)). |
| JEP Lite 0.8.7a, with ModelGUI's changes | `jeplite/` | Nathan Funk, 2001 (JEP), and Stefan Kolarov, 2002 (JEP Lite) | GPL 2 or later, in each file. Built from source because ModelGUI's copy is modified: [jeplite/README.md](jeplite/README.md) |
| Java 3D mouse behaviours, inside JUNG | `jung/src/main/java/edu/uci/ics/jung/visualization3d/control/` (8 files) | Sun Microsystems, 2006 | BSD, in each file |
| `LocalToWindow`, `ScreenSizeCalculator`, from Sun's Java 3D VolRend example | `mgui-core/src/main/java/mgui/interfaces/shapes/util/` | Sun Microsystems, 1996–2000 | **Deferred:** Sun's example licence, in each file (2) |
| `AbstractTreeCellEditor`, `TreeTableModelAdapter`, from Sun's Swing TreeTable example | `mgui-core/src/main/java/mgui/interfaces/trees/` | Sun Microsystems, 1997–1998 | BSD, in each file |
| Part of `PostRenderingCanvas3D` | `mgui-core/src/main/java/mgui/interfaces/graphics/` | Sun Microsystems, 1996–2002 | BSD, in the file |
| ColorBrewer's colour schemes, in 10 colour maps (2024) | `mgui-exec/cmaps/`: BuGn, BuPu, OrRd, OrRd_trans, Pastel2, PuBu, RdBu, YlGnBu, YlOrBr and YlOrRd | Cynthia Brewer ([colorbrewer2.org](https://colorbrewer2.org)) | Apache 2.0 ([its repository](https://github.com/axismaps/colorbrewer)), which asks for this attribution: "This product includes color specifications and designs developed by Cynthia Brewer (http://colorbrewer.org/)." Each map keeps 2 to 8 of a scheme's colours. |
| Open Source Physics' ODE solver: `ODE`, `ODESolver`, `AbstractODESolver` and `RK4` | `mgui-core/src/main/java/org/opensourcephysics/numerics/` (4 files) | The Open Source Physics project | GPL 2 or later, in each file. Copied unchanged from [OSP 6.3.5](https://github.com/OpenSourcePhysics/osp/tree/version_6.3.5) (commit `d56207b`) on 2026-12-17, in place of the 2009 jar (5). Phase 2 removes them, with the dynamic-model simulations. |
| `StrokeSample`, from JCommon | `mgui-core/src/main/java/mgui/interfaces/shapes/util/` | Object Refinery Limited and contributors, 2000–2005 | LGPL 2.1 or later, in the file |

## The Java runtime

ModelGUI runs on OpenJDK, for example Eclipse Temurin. OpenJDK is under the GPL version 2 with the Classpath exception, which lets programs under any licence run on it. Oracle's own JDK builds are the same code under Oracle's terms, and are not the target. Installers that bundle a runtime (phase 6) bundle an OpenJDK build, with its licence.

## Libraries

The versions are those of the 1.0.32 release, unless the table says otherwise. JEP Lite is built from source, in [jeplite/](jeplite/README.md). Phase 1.2 takes the others from Maven Central.

| Library | Version | Licence | Fits GPLv3? |
|---|---|---|---|
| Java 3D: core, vecmath | 1.7.0 | GPLv2 with the Classpath exception | Yes: the exception covers linking |
| Java 3D: utils | 1.7.0 | Simplified BSD | Yes |
| JOGL and GlueGen, through Java 3D | 2.4.0-rc | A mix: BSD 2- and 3-clause, SGI Free Software License B, Apache 1.1 and 2.0, Ubuntu Font Licence (as listed for 2.6.0, the version phase 1 moves to). GlueGen's runtime lists BSD 2-, 3- and 4-clause | Yes (7, resolved 2027-01-01): the Apache 1.1 code is also available under Apache 2.0, and GlueGen's BSD 4-clause code isn't in its runtime |
| JOAL, through Java 3D's utilities | 2.6.0 (1.0.32 had it in `jogl/`) | BSD 2- and 3-clause, by its `LICENSE.txt`; its POM copies JOGL's list | Yes (7) |
| Jama | 1.0.2 | Public domain (NIST) | Yes |
| collections-generic | 4.01 | Apache 2.0 | Yes |
| Foxtrot | 4.0 | BSD | Yes |
| JEP Lite (`jeplite.jar`) | 0.8.7a, modified | GPL 2 or later | Yes (3, resolved). Built from source, in `jeplite/` |
| Apache Commons Compress, IO, Lang 3, Math 3 | 1.28.0, 2.22.0, 3.22.0, 3.2. 1.0.32 had Compress 1.9, IO 1.4 and Lang 3 3.2: jHDF needs Lang 3.5 or later (2026-12-15), and POI 6 the newer Compress and IO (2027-01-01) | Apache 2.0 | Yes |
| Apache POI, POI-OOXML, POI-OOXML-Lite | 6.0.1 (1.0.32 had 3.10.1; upgraded on 2027-01-01) | Apache 2.0 | Yes |
| Apache XMLBeans, through POI | 5.4.1 (1.0.32 lacked it, so its `.xlsx` export failed) | Apache 2.0 | Yes |
| Apache Commons Codec, through Compress and POI | 1.23.0 (1.0.32 had 1.4) | Apache 2.0 | Yes |
| Apache Commons Collections 4, through POI | 4.6.0 | Apache 2.0 | Yes |
| Apache Log4j API, through POI | 2.26.1 | Apache 2.0 | Yes |
| SparseBitSet, through POI | 1.3 | Apache 2.0 | Yes |
| curvesapi, through POI-OOXML | 1.08 | BSD | Yes |
| MySQL Connector/J | 5.1.7 | GPL 2 with Oracle's exception for open-source software (the jar holds no licence file) | To check: **open** (6) |
| PostgreSQL JDBC driver | 9.0-801 | BSD | Yes |
| Gson | 2.3 | Apache 2.0 | Yes |
| Obj (de.javagl) | 0.3.0 | MIT | Yes |
| jHDF (`io.jhdf:jhdf`), for MINC 2.0 volumes | 0.16.0 | MIT | Yes |
| SLF4J API, through jHDF | 2.0.20 | MIT | Yes |
| Compress-LZF, through jHDF | 1.2.1 | Apache 2.0 | Yes |
| lz4-java, through jHDF | 1.14.1 | Apache 2.0 | Yes. Its jar also holds native files, which jHDF doesn't use: it asks for the pure-Java implementation |

Not listed, because ModelGUI doesn't need them: dom4j, since 2027-01-01, as POI 6 doesn't use it (licence question 7); Colt, since 2026-12-04; the Scientific Graphics Toolkit (SGT), since 2026-12-14 (see [Resolved licence questions](#resolved-licence-questions)); Java Advanced Imaging (JAI), whose licence isn't open source, since 2026-12-14; `mgui-security`, ModelGUI's old password encryption, since 2026-12-15; jarchivelib, whose one use was a method nothing called, since 2026-12-15; HDF Java and its native files, replaced by jHDF and ModelGUI's own reader for MINC 1.0, since 2026-12-15; and the jars phase 1 drops: `mgui-minc`, niftijlib, Commons Math 1.2, the Commons Collections and Logging jars, which nothing uses, and MigLayout and Java 3D's examples jar, which the 1.0.32 bundles held and nothing used. Also not listed: libraries named in other libraries' POMs that the build leaves out, because nothing uses them (2026-12-15): ANTLR 2.7.7, named by GlueGen's runtime, and xml-apis 1.0.b2 and the StAX API 1.0.1, POI's copies of XML APIs that the JDK has. xml-apis is under the Apache License 1.1.

### Where each library comes from (checked 2026-12-13)

Each jar of the 1.0.32 release was looked up on Maven Central by its SHA-1 checksum, or compared class by class with the jar of the same version there. "Identical" means the same file; "same classes" means the same compiled classes in a differently packaged jar.

| Library | Source for phase 1 | Checked |
|---|---|---|
| Java 3D core, utils, vecmath | Central: `org.jogamp.java3d:java3d-core`, `java3d-utils`, `vecmath` 1.7.2 | Phase 1 moves from 1.7.0 to 1.7.2 (the 1.4 spike). The utilities bring JOAL 2.6.0. |
| JOGL, GlueGen | Central: `org.jogamp.jogl:jogl-all`, `org.jogamp.gluegen:gluegen-rt` 2.6.0, and their `natives-*` jars | Java 3D 1.7.2's POM brings the Java jars of 2.6.0, but not the native files: mgui-exec adds those for Windows, Linux (x64 and ARM) and macOS, 1.4 MB in all (1.4-2). |
| Jama | Central: `gov.nist.math:jama:1.0.2` | Same classes |
| collections-generic | Central: `net.sourceforge.collections:collections-generic:4.01` | Identical |
| Foxtrot | Central: `foxtrot:foxtrot-core:4.0` | Same classes |
| Commons Compress, IO, Lang 3, Math 3 | Central: `org.apache.commons:commons-compress:1.9`, `commons-io:commons-io:1.4`, `org.apache.commons:commons-lang3:3.2`, `org.apache.commons:commons-math3:3.2` | Identical. Lang 3 moves to 3.22.0 for jHDF (below). Compress moves to 1.28.0 and IO to 2.22.0 for POI 6 (2027-01-01). Math 3 stays at 3.2: 3.6.1 breaks ModelGUI's tricubic spline (2-22) |
| POI, POI-OOXML | Central: `org.apache.poi:poi`, `poi-ooxml` 3.10.1, which bring `poi-ooxml-schemas`, XMLBeans 2.6.0, dom4j 1.6.1 and Commons Codec 1.5 | Identical. XMLBeans, dom4j and Codec come in through POI's POMs (1.3-3, 2026-12-15). **Upgraded** to 6.0.1 on 2027-01-01 (2-22): it brings `poi-ooxml-lite`, XMLBeans 5.4.1, Commons Collections 4.6.0, the Log4j API 2.26.1, SparseBitSet 1.3 and curvesapi 1.08, and no dom4j. Codec is pinned at 1.23.0 |
| MySQL Connector/J, PostgreSQL JDBC driver | Central, at current versions (1.2a-4) | Not checked by checksum: the build adds current versions, because those of 2008 and 2010 have published vulnerabilities. No code compiles against them; ModelGUI loads them by name. |
| Gson | Central: `com.google.code.gson:gson:2.3` | Identical |
| Obj | Central: `de.javagl:obj:0.3.0` | Identical |
| JEP Lite | Built from source, in `jeplite/` | Central has `org.cheffo:jeplite:0.8.7a`, but ModelGUI's jar is a modified build. It adds `max` and `min` functions to expressions, and the method `JEP.setVarValue`, which ModelGUI calls. The modified source wasn't found, so `jeplite/` holds Central's 0.8.7a source with the changes, rewritten from the jar and checked against it (question 3). |
| Open Source Physics | not needed | Not on Central: no jar with the same checksum, and none by name. Vendored in `third-party/` on 2026-12-14, then replaced on 2026-12-17 (1.2-12) by the 4 source files ModelGUI uses (see [Code by others](#code-by-others-in-this-repository)). |
| SGT | not needed | Not on Central. Vendored on 2026-12-14, and removed the same day, with the two plot types it drew. |
| Camino | not needed | Not on Central. Removed with the Camino integration (2026-12-14). The 1.0.32 release didn't include it either. |
| jHDF, and what it needs | Central: `io.jhdf:jhdf:0.16.0`, which brings `org.slf4j:slf4j-api:2.0.20`, `org.apache.commons:commons-lang3:3.22.0`, `com.ning:compress-lzf:1.2.1` and `at.yawk.lz4:lz4-java:1.14.1` | Checked by checksum on 2026-12-15 (1.2-6) |
| HDF Java | not needed | Not on Central. Replaced on 2026-12-15 (1.2-6) by jHDF, for MINC 2.0, and ModelGUI's own reader for MINC 1.0, which is netCDF. |
| Java Advanced Imaging | not needed | Central has its POMs, without jars. Its one use was a method nothing called, removed on 2026-12-14. |
| jarchivelib | not needed | Central has `org.rauschig:jarchivelib:0.6.0`, with the same classes. Its one use was a method nothing called, removed on 2026-12-15. Version 0.6.0 extracts archives without checking their file names ("Zip Slip"), and bundles its own copy of Commons Compress. |

**For releases (phase 1.6):** the release zip must include each library's licence, and the `NOTICE` files of the Apache-licensed libraries. It must also include ColorBrewer's attribution, quoted above, and the Apache License 2.0.

## Open licence questions

1. **The convex-hull code.** **Resolved** on 2026-12-16, by replacing it with ModelGUI's own. See [Resolved licence questions](#resolved-licence-questions).
2. **Sun's Java 3D example licence** (2 files). **Deferred** (2026-12-04) until ModelGUI moves away from Java 3D.
   - The licence allows use, change and redistribution, but adds two conditions the GPL doesn't allow: the code may not be used "in a manner which is disparaging to Sun", and the user "represents and warrants that it will not use or redistribute the Software" for aircraft control or nuclear facilities.
   - It still applies. Sun's copyrights passed to Oracle in 2010, which doesn't end a licence. Sun re-released the Java 3D examples under BSD in 2007 ([java3d-examples](https://github.com/philjord/java3d-examples)), but VolRend isn't among them.
   - `LocalToWindow` and `ScreenSizeCalculator` are Java 3D window helpers, used by one selection tool. They go with Java 3D. Their Sun version stamps date from the same day as VolRend's other files.
   - It covered 10 more files, which read VolRend's `.vol` format. They are removed (see [Resolved licence questions](#resolved-licence-questions)).
3. **JEP Lite.** **Resolved** on 2026-12-14: GPL 2 or later. See [Resolved licence questions](#resolved-licence-questions).
4. **The Scientific Graphics Toolkit (SGT).** **Resolved** on 2026-12-14, by removing SGT. See [Resolved licence questions](#resolved-licence-questions).
5. **OSP's source.** **Resolved** on 2026-12-17, by replacing the jar with the source files ModelGUI uses. See [Resolved licence questions](#resolved-licence-questions).
6. **MySQL Connector/J.** It is under GPL 2 with Oracle's exception for open-source software, and ModelGUI is under GPL 3. GPL 2 alone doesn't fit GPL 3.
   - Check that the exception covers shipping the driver with ModelGUI, for the version the build adds (1.2a-4).
   - If it doesn't, MariaDB's Connector/J, under LGPL 2.1, also connects to MySQL servers.
7. **Apache 1.1-style terms: JOGL and GlueGen, and dom4j.** **Resolved** on 2027-01-01. See [Resolved licence questions](#resolved-licence-questions).

## Resolved licence questions

- **Apache 1.1-style terms: JOGL and GlueGen, and dom4j** (2027-01-01, 1.2-15). Found on 2026-12-15: JOGL's and JOAL's POMs list the Apache License 1.1 among six licences, and GlueGen's runtime the BSD licence with the advertising clause (4-clause). The FSF counts both as incompatible with the GPL. A POM's list covers the whole project, so the question was which files each licence covers, and whether those are in the jars ModelGUI ships. JogAmp's `LICENSE.txt` for 2.6.0 says which parts are under which licence.
  - **GlueGen:** the BSD 4-clause code is CGRAM, a C parser that GlueGen uses only when generating code. The runtime jar, `gluegen-rt`, contains none of it.
  - **JOAL:** its `LICENSE.txt` lists only BSD terms. Its POM copies JOGL's list.
  - **JOGL:** the Apache 1.1 code is in Typecast, a font library that came from Apache Batik: 40 files in `jogamp/graph/font/typecast/ot/table`, which are in `jogl-all`. ModelGUI never uses this code, but it ships the jar.
    - The copyright holder those 40 headers name, the Apache Software Foundation, moved its projects to the Apache License 2.0 in 2004, and publishes its own versions of all 40 files under it, in [Batik](https://github.com/apache/xmlgraphics-batik/tree/main/batik-svggen/src/main/java/org/apache/batik/svggen/font/table). Typecast itself is under Apache 2.0 ([dcsch/typecast](https://github.com/dcsch/typecast)), and JogAmp's own changes are under BSD 2-clause. JOGL's `LICENSE.txt` lists Apache 2.0 for the same folders too.
    - So the code is available from its copyright holders under Apache 2.0, which fits GPLv3. The 1.1 headers are left over from before 2004. **Decided** (the maintainer): treat it as Apache 2.0.
  - **JOGL's other terms fit:** the SGI Free Software License B 2.0, which the FSF counts as compatible; Khronos's header terms, which are MIT-style; and Sun's BSD, whose line about nuclear facilities is an acknowledgement, not a condition, unlike Sun's example licence (question 2). The Ubuntu fonts, the NVIDIA Cg headers and the Oculus VR code aren't in `jogl-all`.
  - **dom4j:** its licence has clauses on the name "DOM4J" and on giving credit, like those of the Apache License 1.1. POI 3.11 and later don't use dom4j. **Decided** (the maintainer): upgrade POI before the first release (2-22), which removes dom4j, and also XMLBeans 2.6.0 and POI's own published vulnerabilities. **Done** on 2027-01-01, with POI 6.0.1.
- **OSP's source** (2026-12-17), by replacing the jar.
  - ModelGUI shipped a build of Open Source Physics dated 2009-07-17, compiled locally from a release that wasn't recorded. OSP is under GPL 2 or later, which asks anyone distributing it in compiled form to make its source available.
  - The matching source wasn't found. The OSP repository on GitHub, [OpenSourcePhysics/osp](https://github.com/OpenSourcePhysics/osp), starts in 2013, and the Internet Archive has OSP's source releases only up to July 2007.
  - ModelGUI used 4 of the jar's 1,450 files, OSP's solver for differential equations. They are now in `mgui-core` as source, copied unchanged from [OSP 6.3.5](https://github.com/OpenSourcePhysics/osp/tree/version_6.3.5), with the same package and class names. A test shows they give the same results as the 2009 jar, to the bit (`RK4CharacterisationTest`).
  - The jar is removed, and `third-party/` with it. So are two unused plot classes that drew with OSP.
- **The convex-hull code** (2026-12-16), by replacing it.
  - Tim Lambert wrote it at UNSW, as a convex hull applet. `mgui-core/thirdparty.txt` credited him, but no licence was recorded, and his pages at `cse.unsw.edu.au/~lambert/java/3d/` are no longer readable.
  - His terms were found in the Internet Archive's copy of his implementation notes (last changed 23 September 1998): "You can look at the source code if you wish … You can copy the code and modify it for your own purposes if you want, just let me know if you do." They allow copying and changing the code, but don't mention distributing it, which ModelGUI does in every release, under the GPL.
  - The archive also kept his sources of 1998–99. All 23 of ModelGUI's files, in `au.edu.unsw.cse`, were among them, and 80–100% of each file's lines were his. One, `Matrix3D`, was Sun's, under a notice that allowed distribution.
  - The maintainer chose to replace the package rather than ask him. ModelGUI's own hull (`mgui.geometry.util.QuickHull`, 1.2-17) is written from the published algorithm (Barber, Dobkin and Huhdanpaa, 1996), not from his code ([clean room](docs/concepts.md#write-a-replacement-from-the-specification-not-the-code-clean-room)). His package, and `Matrix3D` with it, is removed.
- **The Scientific Graphics Toolkit (SGT)** (2026-12-14). Its terms were found in the Internet Archive's copies of NOAA's EPIC pages: the U.S. Department of Commerce's *Software License for EPIC Software* ([licence](http://web.archive.org/web/20081221150409/http://www.epic.noaa.gov/java/license.html), [disclaimer](http://web.archive.org/web/20170729171046/http://www.epic.noaa.gov:80/java/disclaimer.html)).
  - They allow reproducing, changing and redistributing SGT, but add conditions the GPL doesn't have: the licence isn't transferable, users must comply with U.S. export law, U.S. federal law governs it, and users may not put their own name or logo in place of the Department's.
  - A program combined with GPL code must be distributable under the GPL's terms alone. The options were to add a permission to ModelGUI's licence (GPLv3's section 7), or to stop using SGT.
  - SGT drew ModelGUI's only two plot types, which were little used. The maintainer chose to remove them, and to write ModelGUI's own plotting code later ([plan](docs/plan.md#features-under-consideration)). That also settles `com.keypoint.PngEncoder`, which came inside SGT's jar.
- **JEP Lite** (2026-12-14). Its source headers, in Central's source jar for 0.8.7a, say GPL "version 2 of the License, or (at your option) any later version", which fits GPLv3. SourceForge's listing had left out "or later".
  - ModelGUI's jar is a modified build, compiled for Java 7: 0.8.7a plus `max` and `min` functions and the method `JEP.setVarValue`, which ModelGUI calls 7 times. Its source wasn't found.
  - Distributing a modified GPL build means publishing its source too. So ModelGUI builds JEP Lite from source instead, in `jeplite/`: Central's 0.8.7a source, with the changes rewritten from the jar. Compiled the way the jar was, it gives the same classes (2026-12-14).
- **`GridSampleModel`** (2026-12-04). It was the JDK's own `java.awt.image.BandedSampleModel`, copied from an older Java: 367 of its 413 lines of code were identical, and the JDK file carries the same Kodak notice. The Classpath exception of OpenJDK's licence covers linking to the JDK, not copying its source.
  - The copy added a pixel mask, but no code ever set it.
  - `WindowedColourModel`, its one user, now creates the JDK's `BandedSampleModel`, and the copy is deleted. A comparison of the two found identical images.
- **Colt** (2026-12-04). Its jar also holds the `hep.aida` packages, whose licence (the LGPL) adds an exception excluding military use: a restriction the GPL doesn't allow.
  - Only five JUNG classes used Colt: `MarkovCentrality`, `RandomWalkBetweenness`, `RandomWalkSTBetweenness`, `GraphMatrixOperations` and `MatrixFile`. Nothing used them, so they are deleted.
  - ModelGUI's own code had one Colt import, referenced only in a comment. It is removed too, and everything compiles without Colt.
- **The `.vol` volume format** (2026-12-04). Ten of the files under Sun's example licence (question 2) read the `.vol` format of Sun's VolRend demo.
  - None of that code was reachable: the reader was reached only through `VolumeFileInterface`, which nothing used, and the volume panel never created the dialog that offered `.vol` for saving.
  - The maintainer judged the format irrelevant to ModelGUI's uses, so it was dropped rather than replaced. The 10 files are removed, along with ModelGUI's own `.vol` classes and the unused dialog.

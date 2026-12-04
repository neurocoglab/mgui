# Third-party code and libraries

ModelGUI is licensed under the GNU General Public License, version 3 or later ([LICENSE](LICENSE)). Parts of this repository were written by others, and the application uses libraries written by others. This file lists both, with their licences.

Status: first version, 2026-12-04. Items marked **open** are listed with what needs doing under [Open licence questions](#open-licence-questions). The library versions and Maven coordinates are confirmed in phase 1.2 ([plan](docs/plan-phase-0-1.md#12-dependencies)).

## Code by others in this repository

| Code | Where | Copyright | Licence |
|---|---|---|---|
| JUNG 2.0.1, as forked by neurocoglab | `jung/` | Regents of the University of California and the JUNG Project, 2003–2009 | BSD: [jung/license.txt](jung/license.txt). The fork's repository added a GPLv3 `LICENSE` ([jung/LICENSE](jung/LICENSE)). |
| Java 3D mouse behaviours, inside JUNG | `jung/src/edu/uci/ics/jung/visualization3d/control/` (8 files) | Sun Microsystems, 2006 | BSD, in each file |
| 3D convex hull | `mgui-core/trunk/src/au/edu/unsw/cse/` (23 files) | Tim Lambert, University of New South Wales | **Open:** no licence on record (1) |
| `Matrix3D`, inside the hull code | as above | Sun Microsystems, 1994–1996 | Permissive: "Permission to use, copy, modify, and distribute this software … for NON-COMMERCIAL or COMMERCIAL purposes and without fee is hereby granted" |
| Volume file reader, from Sun's Java 3D VolRend example | `mgui-core/trunk/src/mgui/io/foreign/vol/` (10 files) | Sun Microsystems, 1996–2000 | **Deferred:** Sun's example licence, in each file (2) |
| `LocalToWindow`, `ScreenSizeCalculator` | `mgui-core/trunk/src/mgui/interfaces/shapes/util/` | Sun Microsystems, 1996–2000 | **Deferred:** Sun's example licence, in each file (2) |
| `AbstractTreeCellEditor`, `TreeTableModelAdapter`, from Sun's Swing TreeTable example | `mgui-core/trunk/src/mgui/interfaces/trees/` | Sun Microsystems, 1997–1998 | BSD, in each file |
| Part of `PostRenderingCanvas3D` | `mgui-core/trunk/src/mgui/interfaces/graphics/` | Sun Microsystems, 1996–2002 | BSD, in the file |
| `GridSampleModel`, a copy of the JDK's `BandedSampleModel` | `mgui-core/trunk/src/mgui/interfaces/shapes/util/` | Oracle (Sun), and Eastman Kodak Company, 1997 | **Open:** not ours to copy (3) |
| `StrokeSample`, from JCommon | `mgui-core/trunk/src/mgui/interfaces/shapes/util/` | Object Refinery Limited and contributors, 2000–2005 | LGPL 2.1 or later, in the file |

## Libraries

The versions are those of the 1.0.32 release. None of these jars is in the repository; phase 1.2 takes them from Maven Central, or from a `third-party/` folder with their licence files.

| Library | Version | Licence | Fits GPLv3? |
|---|---|---|---|
| Java 3D: core, vecmath | 1.7.0 | GPLv2 with the Classpath exception | Yes: the exception covers linking |
| Java 3D: utils | 1.7.0 | Simplified BSD | Yes |
| JOGL and GlueGen, through Java 3D | 2.4.0-rc | A mix: BSD 2- and 3-clause, SGI Free Software License B, Apache 1.1 and 2.0, Ubuntu Font Licence (as listed for 2.6.0, the version phase 1 moves to) | Check in 1.2: Apache 1.1 is not GPL-compatible, so find which part it covers |
| Jama | 1.0.2 | Public domain (NIST) | Yes |
| Camino (`camino.jar`) | not recorded | Artistic License 2.0, University College London. Intended for research use, not clinical use. | Yes |
| collections-generic | 4.01 | Apache 2.0 | Yes |
| Colt (`cern.*`) | not recorded | Permissive (CERN) | Yes |
| Colt (`hep.aida.*`, in the same jar) | not recorded | LGPL, with an exception excluding military use | **Open** (4); Colt can go |
| Foxtrot | 4.0 | BSD | Yes |
| Open Source Physics (`osp.jar`) | not recorded | GPL 2 or later | Yes |
| JEP Lite (`jeplite.jar`) | not recorded | GPL 2 | **Open** (5) |
| Scientific Graphics Toolkit, NOAA PMEL (`sgt_v30.jar`) | 3.0 | not found | **Open** (6) |
| Apache Commons Compress, IO, Lang 3, Math 3 | 1.9, 1.4, 3.2, 3.2 | Apache 2.0 | Yes |
| Apache POI, POI-OOXML | 3.10.1 | Apache 2.0 | Yes |
| Gson | 2.3 | Apache 2.0 | Yes |
| jarchivelib | 0.6.0 | Apache 2.0 | Yes |
| Obj (de.javagl) | 0.3.0 | MIT | Yes |
| HDF Java (`jhdf*.jar`), for MINC volumes | 2.10.1 | BSD-style, The HDF Group (text not yet checked) | Yes. Phase 1.2 replaces it with jHDF. |
| Java Advanced Imaging (`jai_core`, `jai_codec`) | 1.1.3 | Sun's Java Distribution Licence; not open source | No: phase 1.2 replaces its one use with Java 2D |

Not listed, because phase 1 drops them: the database drivers (MySQL, PostgreSQL), `mgui-security`, `mgui-minc`, niftijlib, Commons Math 1.2, and the Commons Codec, Collections and Logging jars, which no code uses directly.

**For releases (phase 1.6):** the release zip must include each library's licence, and the `NOTICE` files of the Apache-licensed libraries.

## Open licence questions

1. **The convex-hull code.** Tim Lambert wrote it at UNSW. `mgui-core/thirdparty.txt` credited him, but no licence was recorded, and his pages at `cse.unsw.edu.au/~lambert/java/3d/` are no longer readable. The 23 files also carry ModelGUI's 2020 GPL header, which doesn't reflect their origin.
   - Find his terms (web archives, or ask him), and correct the headers.
   - Without terms, replace the code. Phase 2 tests the hull anyway, because three of its four methods are wrong ([plan](docs/plan.md)).
2. **Sun's Java 3D example licence** (12 files). **Deferred** (2026-12-04) until ModelGUI moves away from Java 3D.
   - The licence allows use, change and redistribution, but adds two conditions the GPL doesn't allow: the code may not be used "in a manner which is disparaging to Sun", and the user "represents and warrants that it will not use or redistribute the Software" for aircraft control or nuclear facilities.
   - It still applies. Sun's copyrights passed to Oracle in 2010, which doesn't end a licence. Sun re-released the Java 3D examples under BSD in 2007 ([java3d-examples](https://github.com/philjord/java3d-examples)), but VolRend isn't among them.
   - `LocalToWindow` and `ScreenSizeCalculator` are Java 3D window helpers, used by one selection tool. They go with Java 3D.
   - The other 10 files read the `.vol` volume format of Sun's VolRend demo, through `VolumeFileInterface`; three of them also use Java 3D. Whether to keep the `.vol` format is decided with the move.
3. **`GridSampleModel`.** It is the JDK's own `java.awt.image.BandedSampleModel`, copied from an older Java: 367 of its 413 lines of code are identical, and the JDK file carries the same Kodak notice. The Classpath exception of OpenJDK's licence covers linking to the JDK, not copying its source.
   - The copy adds a pixel mask, but no code ever sets it, so it behaves exactly like `BandedSampleModel`.
   - Its one use, in `WindowedColourModel`, can create a `BandedSampleModel` instead, and the file can be deleted.
4. **Colt's `hep.aida` packages.** ModelGUI doesn't use them, but they ship in the same jar, and excluding military use is a restriction the GPL doesn't allow. ModelGUI can drop Colt altogether:
   - ModelGUI's own code doesn't use it. Its one import is referenced only in a comment, in data-source code that 1.2a removes.
   - Only five JUNG classes use it: `MarkovCentrality`, `RandomWalkBetweenness`, `RandomWalkSTBetweenness`, `GraphMatrixOperations` and `MatrixFile`. ModelGUI uses none of them, and nothing else uses them either. Deleting them removes the need for Colt.
5. **JEP Lite.** SourceForge lists it under GPL version 2, without "or later". Code under GPL 2 only can't be combined with GPLv3 code. Check its source headers; if it is GPL 2 only, replace it (4 files in core use it).
6. **The Scientific Graphics Toolkit (SGT).** No licence was found; its NOAA pages are gone. Find its terms, or replace it (10 files in core).

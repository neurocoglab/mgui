# Vendored libraries

ModelGUI needs these libraries, and Maven Central doesn't have them. This folder is a Maven repository in the standard layout (`groupId/artifactId/version/`), so the build declares them like any other dependency ([plan](../docs/plan-phase-0-1.md#12-dependencies)).

Each jar is the one the 1.0.32 release shipped, byte for byte, renamed to Maven's `artifactId-version.jar`. Next to it are a POM, their `.sha1` and `.md5` checksums, and the library's licence in `LICENSE.txt`.

| Library | Coordinates | 1.0.32 jar | Licence | Notes |
|---|---|---|---|---|
| Scientific Graphics Toolkit (SGT), NOAA PMEL | `gov.noaa.pmel:sgt:3.0` | `sgt_v30.jar` | U.S. Department of Commerce Software License for EPIC Software | Also contains `com.keypoint.PngEncoder`. Whether the licence's conditions sit with the GPL is open: [THIRD-PARTY.md](../THIRD-PARTY.md#open-licence-questions), question 4. |
| Open Source Physics (OSP) core library | `org.opensourcephysics:osp:20090717` | `osp.jar` | GPL 2 or later | The release isn't recorded; its files are dated 2009-07-17, hence the version. Also contains 3 classes of `org.jibble.epsgraphics`. Phase 2 removes OSP, with the dynamic-model simulations. |

JEP Lite, the third library missing from Central, isn't here. ModelGUI uses a modified version of it, which is built from source in [jeplite/](../jeplite/README.md).

## Source for the GPL libraries

The GPL asks anyone who distributes a program in compiled form to make its source available too.
- **OSP:** its source is at [OpenSourcePhysics/osp](https://github.com/OpenSourcePhysics/osp), from 2013 on. The source of this 2009 build hasn't been identified: [THIRD-PARTY.md](../THIRD-PARTY.md#open-licence-questions), question 5.

## Declaring it in a POM

The parent POM declares the folder as a repository. `maven.multiModuleProjectDirectory` is the folder holding `.mvn/`, the root of the checkout, so the same path works from every module.

```xml
<repositories>
  <repository>
    <id>third-party</id>
    <url>file:///${maven.multiModuleProjectDirectory}/third-party</url>
    <releases><checksumPolicy>fail</checksumPolicy></releases>
    <snapshots><enabled>false</enabled></snapshots>
  </repository>
</repositories>
```

`checksumPolicy` `fail` stops the build when a file doesn't match its checksum. Maven's default only warns.

## Adding a library

Only for jars that aren't on Maven Central: check by checksum first ([concepts.md](../docs/concepts.md#identify-a-jar-by-its-checksum)).
1. Choose coordinates: the library's own group, if it has one, and its version.
2. Create `groupId/artifactId/version/` (the group's dots become folders), with:
   - the jar, as `artifactId-version.jar`;
   - a POM with the same coordinates, its name and licence (copy one of the others);
   - `LICENSE.txt`.
3. Write each checksum file with just the hex digest of its file: `sha1sum` and `md5sum` give it as their first word.
4. Add the library to [THIRD-PARTY.md](../THIRD-PARTY.md).

Git stores this folder byte for byte (see [.gitattributes](../.gitattributes)), so the checksums match on every system.

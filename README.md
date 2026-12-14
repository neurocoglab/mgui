# ModelGUI

ModelGUI (mgui) is a desktop application, written in Java, for viewing and analysing 3D models, with a focus on neuroimaging. It shows brain surfaces and volumes in linked 3D windows and 2D section windows, colours surfaces by the data on them, and works with graphs, networks and processing pipelines.

**Status:** ModelGUI is being revived and reorganised in phases, starting in 2026. The plan, the decisions and the progress are in [docs/plan.md](docs/plan.md). Until phase 1 is done, use the last release (see below).

## Modules

| Folder | What it holds |
|---|---|
| `mgui-core/` | The framework: 3D and 2D windows (Java 3D), shapes, meshes and volumes, graphs, file input and output, pipelines, and the command interpreter |
| `mgui-neuro/` | Neuroimaging: FreeSurfer, GIFTI, MINC, Caret and other formats, cortical surfaces, and neuron and network models |
| `mgui-exec/` | The application: the entry point, the init files, colour maps and other runtime assets |
| `jung/` | A fork of the JUNG 2.0.1 graph library |
| `jeplite/` | JEP Lite 0.8.7a, a parser for maths expressions, with ModelGUI's changes |
| `docs/` | The revision plan, its decisions, and explanations of the practices used |

mgui-neuro builds on mgui-core, and mgui-exec puts the two together into the application. mgui-core uses `jung/` for graphs, and `jeplite/` for maths expressions.

## Using ModelGUI today

The last release is **1.0.32** (2021): [download it from GitHub](https://github.com/neurocoglab/mgui-core/releases/tag/v1.0.32). It needs Java 8 to 11; newer versions of Java can't run it. Its README explains how to start it.

Phase 1 makes ModelGUI build and run on OpenJDK 21, on Windows, macOS and Linux.

## Building from source

There is no build tool yet; the Maven build arrives in phase 1.3. Until then, the sources compile with `javac` from an OpenJDK build, version 17 or later, such as [Eclipse Temurin](https://adoptium.net):

1. Take the jars from the 1.0.32 release's `lib/` folder, including its `java3d/` and `jogl/` subfolders. Leave out `jung-fork-2.3.2.jar` and `jeplite.jar`: the `jung/` and `jeplite/` modules replace them.
2. List every `.java` file under the modules' `src/main/java` folders in `sources.txt`.
3. Compile. The sources are encoded as UTF-8.
   ```
   javac --release 17 -encoding UTF-8 -proc:none -cp "<the jars, separated by ; or :>" -d out @sources.txt
   ```

Running from source comes with phase 1.4.

## Contributing and security

- How changes are made: [CONTRIBUTING.md](CONTRIBUTING.md).
- How to report a security problem: [SECURITY.md](SECURITY.md).
- What has changed: [CHANGELOG.md](CHANGELOG.md).

## Licence

ModelGUI is free software under the GNU General Public License, version 3 or later: see [LICENSE](LICENSE). Code and libraries by others, and their licences, are listed in [THIRD-PARTY.md](THIRD-PARTY.md).

## History

This repository joins three earlier ones, [mgui-core](https://github.com/neurocoglab/mgui-core), [mgui-neuro](https://github.com/neurocoglab/mgui-neuro) and [mgui-exec](https://github.com/neurocoglab/mgui-exec), with their full history, and the JUNG fork, [neurocoglab/jung](https://github.com/neurocoglab/jung). Release 1.0.32 is tagged here as `mgui-core-v1.0.32`.

The four old repositories are archived: they stay readable, but take no changes. Their last state is tagged `legacy-final`, and their open issues moved here.

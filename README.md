# ModelGUI

[![Build status on main](https://github.com/neurocoglab/mgui/actions/workflows/build.yml/badge.svg?branch=main)](https://github.com/neurocoglab/mgui/actions/workflows/build.yml?query=branch%3Amain)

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

ModelGUI builds with Maven. You need only an OpenJDK build, version 21 or later, such as [Eclipse Temurin](https://adoptium.net): the Maven wrapper in the repository downloads Maven itself. From the repository's root folder:

```
./mvnw verify
```

On Windows, run `.\mvnw.cmd verify` in PowerShell, or `mvnw verify` in the Command Prompt. `./mvnw` works in Git Bash if it has `unzip`. Without it, the wrapper stops with a checksum error the first time it downloads Maven, so use `.\mvnw.cmd` instead.

- The first run downloads Maven and the libraries, from Maven Central. Later runs reuse them.
- The build compiles the five modules in order, runs their tests, and leaves each module's jar in its `target/` folder.

## Running from source

From the repository's root folder:

```
./mvnw -q -pl mgui-exec -am compile exec:exec
```

On Windows, run `.\mvnw.cmd -q -pl mgui-exec -am compile exec:exec` in PowerShell.

- It compiles what has changed, then starts ModelGUI in `mgui-exec/`, where its init files, colour maps and other assets are. Closing ModelGUI ends the command.
  - `-pl mgui-exec` picks the application's module, and `-am` ("also make") adds the modules it needs.
- It runs on the JDK that runs Maven, with the flags that JOGL, the 3D library, needs on Java 21 and later.
- It uses your system's init file, as the 1.0.32 launchers did: `mgui.default.init` on Windows, `mgui.linux.init` on Linux and `mgui.mac.init` on macOS. For another, add `-Dmgui.init=<file>`, such as `-Dmgui.init=volumeviewer.default.init` for the volume viewer.

## Contributing and security

- How changes are made: [CONTRIBUTING.md](CONTRIBUTING.md).
- How to report a security problem: [SECURITY.md](SECURITY.md).
- What has changed: [CHANGELOG.md](CHANGELOG.md).

## Licence

ModelGUI is free software under the GNU General Public License, version 3 or later: see [LICENSE](LICENSE). Code and libraries by others, and their licences, are listed in [THIRD-PARTY.md](THIRD-PARTY.md).

## History

This repository joins three earlier ones, [mgui-core](https://github.com/neurocoglab/mgui-core), [mgui-neuro](https://github.com/neurocoglab/mgui-neuro) and [mgui-exec](https://github.com/neurocoglab/mgui-exec), with their full history, and the JUNG fork, [neurocoglab/jung](https://github.com/neurocoglab/jung). Release 1.0.32 is tagged here as `mgui-core-v1.0.32`.

The four old repositories are archived: they stay readable, but take no changes. Their last state is tagged `legacy-final`, and their open issues moved here.

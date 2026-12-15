# JEP Lite, as ModelGUI uses it

JEP Lite parses and evaluates maths expressions. ModelGUI uses it for the expressions users enter in the shape and mesh panels, for example to select vertices by their attributes (`mgui.interfaces.math`). Stefan Kolarov wrote it as a simplified version of Nathan Funk's JEP.

## Where it comes from

- **Version:** 0.8.7a. The source is the one published on Maven Central with `org.cheffo:jeplite:0.8.7a`, in its sources jar. The first commit in this folder imports it unchanged.
- **Licence:** the GNU General Public License, version 2 or (at your option) any later version, as each file's header says. The licence text is in [src/main/resources/org/cheffo/jeplite/Doc/LICENSE.txt](src/main/resources/org/cheffo/jeplite/Doc/LICENSE.txt).
- **ModelGUI's changes,** made by the second commit. Each changed file says so in its header.
  - `JEP.setVarValue(String, double)`, which ModelGUI calls to evaluate one expression for many values.
  - The functions `max(a, b)` and `min(a, b)`, in `PostfixMathCommand`.
  - In `Parser`, a variable named `enum` is renamed `enumm`. `enum` has been a keyword since Java 5, so the published source doesn't compile without this.

## Why it is built from source

ModelGUI 1.0.32 shipped a modified build of JEP Lite, `lib/jeplite.jar`, and its source was lost. The GPL asks whoever distributes a modified build to make its source available too. So the changes were rewritten from that jar's compiled classes, and ModelGUI builds JEP Lite from this folder.

## How it was checked (2026-12-14)

- **The classes.** The old jar was compiled for Java 7 by Eclipse's compiler (ECJ), which writes different bytecode from `javac`. Compiled the same way, the source here gives the same 49 classes:
  - 20 are identical byte for byte;
  - 29 differ only in their line-number tables, because the change notices and the new methods moved the lines.

  The compiler was ECJ 4.4.2 or 4.6.1, with `-1.7 -g -preserveAllLocals`, against Java 8's class library.
- **The behaviour.** 75 expressions were run through the old jar and through this source compiled with `javac`, using the calls ModelGUI makes: `addVariable`, `addStandardConstants`, `addStandardFunctions`, `parseExpression`, `setVarValue` and `getValue`. Both gave the same results and the same error messages.
  - The expressions cover arithmetic, every function, comparisons, logic, `max` and `min`, and parse errors.
  - The 61 that parse were each evaluated for 6 sets of variable values.
- **ModelGUI.** Built with this folder in place of `jeplite.jar`, the rest of ModelGUI's classes and resources are identical byte for byte: 2,337 files.

## Building

JEP Lite is a module of ModelGUI's Maven build, and builds with the rest: see [Building from source](../README.md#building-from-source). ModelGUI's other modules use it as `org.modelgui:jeplite`.

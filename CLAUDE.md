# Notes for Claude Code

ModelGUI is being revived and reorganized in phases.
- **The plan** is [docs/plan.md](docs/plan.md), a living document with open decisions and a log.
- **The current detail** is [docs/plan-phase-0-1.md](docs/plan-phase-0-1.md).
- Read both before starting work, and update their checkboxes and log as work lands.

## Working with the maintainer
- **Explain engineering concepts as they come up:** what the practice is, and how the step improves ModelGUI. The maintainer is using the revision to learn current practice.
- Add lasting explanations to [docs/concepts.md](docs/concepts.md).

## Rules
- **Phases 0–1 change no behaviour.** Refactoring starts in phase 2. Exceptions (security) are called out in the plan.
- **One purpose per commit**, so each can be reverted on its own.
- **Never commit secrets:** keys, passwords, or data-source files with credentials. See [docs/security.md](docs/security.md).
- **Work through branches and pull requests,** as [CONTRIBUTING.md](CONTRIBUTING.md) describes. Never commit to `main` or push it.
  - Pushing your own branch and opening its pull request is part of the workflow.
  - **Never merge a pull request.** The maintainer reviews and merges.
- **Ask first** before any other outward-facing step:
  - changing GitHub settings, or making the repository public
  - pushing tags, or deleting remote branches
  - creating GitHub repositories
  - tagging and archiving the old `neurocoglab/mgui-*` repositories

## Building, until the Maven build lands (phase 1.3)
- There is no build tool yet.
- The sources compile with `javac --release 17 -encoding windows-1252` against the jars in the old `lib/` folder, which sits next to the old clones outside this repository.
- Include `jung/` in the sources and leave `lib/jung-fork-2.3.2.jar` off the classpath, so the build uses the imported source.

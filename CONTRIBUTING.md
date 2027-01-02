# Contributing to ModelGUI

ModelGUI is being revived and reorganised in phases. The plan is in [docs/plan.md](docs/plan.md).

## How a change gets in
1. **Start a branch** from an up-to-date `main`:
   ```
   git switch main
   git pull
   git switch -c <type>/<topic>
   ```
   - Types: `docs/`, `build/`, `fix/`, `refactor/`, `test/`, and `setup/` for the repository and its tooling.
   - One topic per branch.
2. **Commit in small steps.** Each commit has one purpose, so it can be reverted on its own.
   - The subject line says what the commit does, in the imperative and in under 72 characters: "Remove the applet demos". The body says why.
   - Moves and renames (`git mv`) get a commit of their own, with no edits, so that `git log --follow` can trace the files.
   - If the change is something users would notice, add a line under "Unreleased" in [CHANGELOG.md](CHANGELOG.md).
   - If it starts or finishes an action item, update the item in [docs/tracker/data.js](docs/tracker/data.js): its `status`, and once done its `doneOn`, `pr` and the days it took (`spent`).
   - Code by others needs its licence checked first, and an entry in [THIRD-PARTY.md](THIRD-PARTY.md). Keep its copyright notice as it is.
3. **Check that it builds** from the repository's root folder: `./mvnw verify` (in PowerShell, `.\mvnw.cmd verify`). It compiles every module and runs the tests.
4. **Open a pull request** against `main`:
   ```
   git push -u origin <type>/<topic>
   gh pr create
   ```
   - The description says what changes, why, and how it was checked.
   - In phases 0–1 nothing may change behaviour, so also say how that was verified.
5. **The maintainer reviews and merges.**
   - A merge commit joins the branch to `main`. The branch's commits keep their IDs, and `git log --first-parent main` lists one entry per pull request.
   - GitHub then deletes the branch. Locally:
     ```
     git switch main
     git pull
     git branch -d <type>/<topic>
     ```

## What GitHub enforces
- `main` changes only through pull requests: no direct pushes, no force pushes, no deletion.
- Every review conversation must be resolved before merging.
- Tags can't be moved or deleted.
- A push that contains a recognised secret, such as a key or a token, is refused (push protection).
- Each pull request is built and tested by CI, the *Build* workflow, and scanned by CodeQL. It can't be merged until all six *Build* jobs pass and CodeQL has found no new serious alert in it.

The settings, and the reasons for them, are in [docs/github.md](docs/github.md).

## Never commit secrets
Keys, passwords, tokens, or files that hold them. See [docs/security.md](docs/security.md).
GitHub refuses pushes that contain a secret it recognises, but it can't recognise every secret, so the rule still matters.
If one gets into a commit, deleting it again isn't enough: tell the maintainer, because the secret has to be changed.

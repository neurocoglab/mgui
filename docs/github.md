# GitHub: repository settings, and why

Status: 2026-12-04. The settings live on GitHub, not in the repository, so this file records them. When a setting changes, change this file in the same pull request.

## Access
- The repository is [neurocoglab/mgui](https://github.com/neurocoglab/mgui). The organisation is on the GitHub Team plan.
- It is **private**, which here means visible to the organisation's 9 members: the organisation's base permission gives every member read access. Only the maintainer (admin) can write.
- The organisation does not require two-factor authentication. That is an open decision in [plan.md](plan.md#open-decisions).

## Rules for branches and tags (rulesets)
Nobody can bypass these, not even an admin.
- **`main`** (the default branch):
  - changes arrive only through pull requests: no direct pushes, no force pushes, no deletion
  - every review conversation must be resolved before merging
  - merge commits only
  - no approving review is required, because GitHub doesn't let the author of a pull request approve it, and there is one maintainer
- **`tags`** (every tag): can't be deleted, moved or changed.
- In an emergency, an admin can switch a ruleset off (Settings → Rules → Rulesets). Switch it back on straight afterwards.

## Merging
- **Merge commits only;** squash and rebase merging are off.
  - Commits keep their single purposes. Squashing would combine a `git mv` with edits, and `git log --follow` would lose the trail.
  - Commits keep their IDs, so IDs quoted in the docs stay valid. GitHub's rebase merging rewrites every commit.
  - `git log --first-parent main` shows one entry per pull request, and `git revert -m 1 <merge>` undoes a whole pull request.
- The merge commit takes the pull request's title and description.
- The branch is deleted after merging. The "Update branch" button is on.

## GitHub Actions
No workflows yet; CI arrives in phase 1.5.
- Only GitHub's own actions (`actions/*`) may run. Any other action must be allowed by name.
- Every action must be **pinned to a full commit ID**, not a tag such as `@v4`. A tag can be moved to other code; a commit ID can't. Dependabot keeps the pins up to date.
- The token that workflows receive is **read-only** by default. A workflow that needs more asks for it in its own `permissions:` block.
- Workflows can't approve pull requests.

## Dependabot
- **Alerts and security updates are on.** They start to work once the build files exist (1.3), because Dependabot learns the libraries from them.
- **Version updates** need a `.github/dependabot.yml` covering Maven and GitHub Actions (1.3 and 1.5).

## Waiting for the repository to go public (0.5)
These are free for public repositories, but need a paid add-on for private ones:
- **Secret scanning and push protection:** GitHub checks every push for keys and passwords, and blocks the push if it finds one. Until then, CI runs gitleaks (1.5).
- **Code scanning (CodeQL):** static analysis that flags security bugs in the code.
- **Private vulnerability reporting:** lets people report a security problem without making it public. `SECURITY.md` will point to it.

## Turned off
- The wiki and Projects: the docs live in the repository.

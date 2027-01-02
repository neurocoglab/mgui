# GitHub: repository settings, and why

Status: 2027-01-02. The settings live on GitHub, not in the repository, so this file records them. When a setting changes, change this file in the same pull request.

## Access
- The repository is [neurocoglab/mgui](https://github.com/neurocoglab/mgui). The organisation is on the GitHub Team plan.
- It is **public** since 2026-12-08: anyone can read it. Only the maintainer (admin) can write. Before then it was private, and visible to the organisation's 9 members through the organisation's base permission, which gives every member read access.
- The organisation does not require two-factor authentication. That decision is postponed (2026-12-08): see [plan.md](plan.md#open-decisions).

## Rules for branches and tags (rulesets)
Nobody can bypass these, not even an admin.
- **`main`** (the default branch):
  - changes arrive only through pull requests: no direct pushes, no force pushes, no deletion
  - every review conversation must be resolved before merging
  - merge commits only
  - no approving review is required, because GitHub doesn't let the author of a pull request approve it, and there is one maintainer
  - **the six *Build* jobs must pass** (since 2027-01-02, 1.5-4)
  - **code scanning must find nothing new and serious** (since 2027-01-02): no new security alert rated high or critical, and no new alert of severity "error"
  - the last two are explained under [Required checks](#required-checks-since-2027-01-02)
- **`tags`** (every tag): can't be deleted, moved or changed.
- In an emergency, an admin can switch a ruleset off (Settings → Rules → Rulesets). Switch it back on straight afterwards.

## Required checks (since 2027-01-02)
The `main` ruleset won't merge a pull request until its checks pass (1.5-4). Before, a red check was a warning that could be merged past.
- **The six *Build* jobs,** each by its name, such as `verify (ubuntu-latest, JDK 21)`.
  - Each must be reported by GitHub Actions. Otherwise another app, or anyone who can write to the repository, could post a passing result under the same name.
  - The names come from the workflow's matrix. Renaming the job, or changing the matrix (for a new JDK, say), means changing the required checks in the ruleset too: a required check that never reports leaves every pull request waiting. For the same reason, *Build* has no path filters and runs on every pull request.
  - **The branch needn't be up to date with `main`:** GitHub's option for that is off.
    - With it on, every open pull request would need `main` merged in, and CI run again, after each merge.
    - What it would catch: two pull requests that each pass, but break the build together. *Build* runs after each merge to `main`, so that would show within minutes.
    - With one maintainer, and pull requests that seldom touch the same code, it's rare. Turn it on if they start to overlap.
- **Code scanning (CodeQL).** It must have analysed the pull request, and it blocks one that adds a security alert rated high or critical, or any alert of severity "error".
  - Alerts already on `main`, such as the 35 narrowing conversions, block nothing.
  - Moving code that has an alert can count as adding one. Fix it in the pull request, or dismiss it there, with a reason.
- **When a check fails:**
  - for a real failure, push a fix to the branch, and the checks run again
  - for one that isn't the pull request's fault, such as a runner or download problem, re-run the failed jobs from the pull request's *Checks* tab

## Merging
- **Merge commits only;** squash and rebase merging are off.
  - Commits keep their single purposes. Squashing would combine a `git mv` with edits, and `git log --follow` would lose the trail.
  - Commits keep their IDs, so IDs quoted in the docs stay valid. GitHub's rebase merging rewrites every commit.
  - `git log --first-parent main` shows one entry per pull request, and `git revert -m 1 <merge>` undoes a whole pull request.
- The merge commit takes the pull request's title and description.
- The branch is deleted after merging. The "Update branch" button is on.

## GitHub Actions
One workflow of our own, **Build** ([`.github/workflows/build.yml`](../.github/workflows/build.yml), since 2027-01-01). GitHub also runs two workflows of its own, for [Pages](#github-pages-on-since-2026-12-08) and [code scanning](#code-scanning-on-since-2026-12-15).
- **Build** runs `./mvnw verify` on every pull request, every push to `main`, and by hand from the Actions tab. It runs six jobs: Windows, macOS (Apple Silicon) and Linux, each with JDK 21 and 25 (1.5-3). Each takes under a minute and a half, and they run at once.
  - On Windows it runs `.\mvnw.cmd` in PowerShell. The runners' Git Bash has no `unzip`, and without it the wrapper (3.3.4) downloads Maven as a `.tar.gz` and checks it against the `.zip`'s checksum, so it stops. Wrapper 3.4 doesn't need `unzip` (1.3-8).
  - Each job reports its own result, even when another fails.
  - All six must pass before a pull request can be merged ([Required checks](#required-checks-since-2027-01-02)).
  - The badge at the top of the README shows the latest result on `main`, and links to `main`'s runs (1.5-5). It changes by itself with each run.
  - A new push to a pull request cancels that pull request's run in progress.
  - The libraries Maven downloads are cached between runs, keyed on the POMs. A pull request can use `main`'s cache, but not another pull request's.
  - A run that takes over 30 minutes is stopped. That would be a hung test, such as one waiting on a window.
- Only GitHub's own actions (`actions/*` and `github/*`) may run. Any other action must be allowed by name.
- Every action must be **pinned to a full commit ID**, not a tag such as `@v4`. A tag can be moved to other code; a commit ID can't. A comment after each pin gives its version.
  - Dependabot keeps the pins up to date (since 2027-01-02, 1.3-5): see [Dependabot](#dependabot). To update one sooner, look up the new release's tag, and pin the commit it points to.
  - The rule covers the workflows in the repository. Code scanning's workflow, which GitHub manages, names its actions by tag and still runs.
- The token that workflows receive is **read-only** by default. A workflow that needs more asks for it in its own `permissions:` block.
- Workflows can't approve pull requests.

## Dependabot
- **Alerts and security updates are on.** They started to work with the POMs (1.3-3, merged 2026-12-16), because Dependabot learns the libraries from them.
  - **The first alerts:** 14, on collections-generic, Commons Compress, Commons IO, Gson and POI. Most concern code ModelGUI doesn't call, or reading workbooks, which it doesn't do yet (2-12 will). The upgrades come early in phase 2: Compress, Commons IO and Gson together (2-21), and POI before workbooks are read (2-22). POI, with Compress and Commons IO, moved before the first release instead (2-22, 2027-01-01), which leaves Gson (2-21).
  - **collections-generic's alert was dismissed** on 2026-12-16 as "vulnerable code is not used". It needs ModelGUI to read serialized Java objects from an untrusted source; the two places that could are never called, and phase 2 removes them (2-23). No fixed version exists: the library goes when JUNG is replaced (6-1).
  - **Its security-update pull requests (#57–#61) were closed,** with a comment on each. Library versions stay as they are through phase 1 (D6), and nothing builds pull requests until CI (1.5). Two of them didn't compile, and one needed a newer Commons IO than the parent POM sets ([concepts.md](concepts.md#security-alerts-on-libraries)). The alerts stay open until the planned upgrades land.
- **It sees only the libraries the POMs name.** GitHub reads the POMs without running Maven, so it misses the libraries that others bring along.
  - On 2026-12-16 that hid XMLBeans and dom4j, which POI 3.10.1 brought, and which had published vulnerabilities. POI 6 brings XMLBeans 5.4.1, which has none, and no dom4j (2-22).
  - **Checked on 2027-01-02:** all 37 libraries the build resolves, tests included, against [OSV](https://osv.dev). Only Gson 2.3 and collections-generic have published vulnerabilities, and the POMs name both, so Dependabot already shows them.
  - **Check again before each release** (1.6-2). From the repository's root, list the libraries into a file outside it, then send the list to OSV's batch query (`https://api.osv.dev/v1/querybatch`, ecosystem `Maven`):
    `./mvnw -q package -DskipTests dependency:list -DincludeScope=test -DappendOutput=true -DoutputFile=<file>`
- **Automatic dependency submission** would send Dependabot the full list on each change to a POM on `main`. **Postponed** on 2027-01-02 (the maintainer) until the libraries are upgraded (6-1), because:
  - for Maven it runs `advanced-security/maven-dependency-submission-action`, from outside the actions allowed here, so it would need allowing by name, with a token that can write
  - it is switched on only in the repository's settings, not through the API
  - the check above found no vulnerability it would add today
- **What it updates** is set in [`.github/dependabot.yml`](../.github/dependabot.yml) (since 2027-01-02, 1.3-5):
  - **The workflows' actions:** once a month, one pull request moves every pin to its new release's commit, and updates the version comment. A release is proposed only once it is a week old (a *cooldown*, [concepts.md](concepts.md#let-a-new-release-settle-before-adopting-it)).
  - **The libraries:** security updates only, one pull request per library. Version updates are off (`open-pull-requests-limit: 0`). D6 keeps the versions through phase 1, most are years behind, and each upgrade is planned on its own (2-21, 6-1). Turn them on once the libraries are current.
  - **Not the Maven wrapper.** GitHub's documentation lists Gradle's wrapper, but not Maven's, so it is upgraded by hand (1.3-8).
  - Its pull requests must pass the same [required checks](#required-checks-since-2027-01-02) as any other. Their titles start with `CI:` or `Deps:`.

## Security features (on since 2026-12-08)
The repository went public on 2026-12-08, which makes these free.
- **Secret scanning:** GitHub checks the whole history, and every new push, for keys, tokens and passwords, and raises an alert on the Security tab. Its first scan of the full history found none.
  - **Non-provider patterns** are on too. They catch generic secrets, such as private keys and passwords in connection strings, beyond the token formats of known services. The key files ModelGUI once committed were of this kind.
  - **Validity checks** are on: for a token it finds, GitHub asks the issuer whether it still works, so a live secret stands out.
- **Push protection:** a push that contains a recognised secret is refused. The person pushing can override it by giving a reason, and that raises an alert.
- **Private vulnerability reporting:** people report a security problem on the Security tab without making it public, as `SECURITY.md` asks.

While the repository was private, secret scanning and code scanning would have been paid add-ons (GitHub Secret Protection, $19, and GitHub Code Security, $30, a month per active committer, as of December 2026). **Decided 2026-12-04: nothing is bought**, so they waited for the repository to go public.

## Code scanning (on since 2026-12-15)
CodeQL, GitHub's static analysis, reads the code without running it and raises an alert for code that looks like a known kind of bug, security bugs above all ([concepts.md](concepts.md#static-analysis-finding-bugs-without-running-the-code)). It is free for public repositories.
- **GitHub's default setup:** GitHub keeps the configuration, so there is no workflow file in the repository. It is changed in the repository's settings, under code scanning.
  - It analyses the Java code (CodeQL's `java-kotlin`), the Python script that makes the convex-hull test cases (since 2026-12-16), and, since 2027-01-02, the workflows (`actions`).
    - Nobody turned the workflows on: default setup added them by itself, the day after the first workflow reached `main` (1.5-1).
  - It needs no build: CodeQL reads the Java sources directly (build mode `none`). It asks Maven for the libraries the POMs list, so it sees their classes and understands calls into them. That started with the POMs (1.3-3): #56's scan ran the Maven wrapper and found every library, OSP from `third-party/` included. Before, it saw only ModelGUI's own sources.
  - It runs on every push to `main`, on every pull request into `main`, and once a week. The weekly run applies CodeQL's newest queries to code that hasn't changed.
  - **Queries:** the `default` suite, which gives few false alarms. The `security-extended` suite adds more queries, with more false alarms.
  - **Threat model:** `remote`. Only data from a network counts as untrusted.
    - Today ModelGUI mostly reads files the user opens. The other choice, `remote and local`, would count those too, and find more, with more noise: worth a look once the first alerts are dealt with.
    - ModelGUI is meant to become web-enabled: fetching data and atlases, and reading remote streams ([plan.md](plan.md#features-under-consideration)). Network data then becomes one of its main inputs, so the `remote` checks matter more as that work lands. Keep them in either choice.
- **On a pull request** it adds a check, "CodeQL", and marks new alerts on the lines changed. Since 2027-01-02, a pull request that adds a serious alert can't be merged ([Required checks](#required-checks-since-2027-01-02)).
- **Alerts** are listed on the Security tab. Each one is fixed, or dismissed with a reason, which GitHub keeps.
- **The first scan** (2026-12-15, CodeQL 2.27.7, 76 queries, under 3 minutes) raised 38 alerts:
  - 3 were *Zip Slip*: extracting an archive could write files outside its folder. **Fixed** on 2026-12-15, under the exception for security (1.5-6). The details went public with the fix, in the CHANGELOG's Security section, as for any security problem ([concepts.md](concepts.md#report-security-problems-privately)).
  - 35 flag a *narrowing conversion* in a compound assignment: `x += y` where `y` is the wider type, such as a `double` added to a `float`. Java converts the result silently, so it can lose precision or overflow. Those checked so far are deliberate. They are looked at in phase 2 (2-13).

## GitHub Pages (on since 2026-12-08)
- Pages serves the `docs` folder of `main` at https://neurocoglab.github.io/mgui/, so the [tracker](tracker/index.html) is online at https://neurocoglab.github.io/mgui/tracker/.
- GitHub's own workflow, `pages-build-deployment`, publishes it after every push to `main`. A merged change is online a minute or two later.
  - Its first run passed the rule that actions be pinned to commit IDs, so no workflow of our own is needed.
- GitHub also runs Jekyll over the folder, so the Markdown docs become pages too, such as `plan.html`. That publishes nothing new, because the repository is public. To link to a doc, link to it in the repository.
- HTTPS is enforced.

## Actions minutes
- In a private repository, workflows use the Team plan's included compute: $18 worth a month, about 3,000 minutes on Linux.
- Windows minutes cost about 1.7 times as much as Linux minutes, and macOS minutes about 10 times. (Per minute: Linux $0.006, Windows $0.010, macOS $0.062, as of December 2026.)
- Standard runners are free for public repositories, so the full CI matrix of 1.5 (Windows, macOS and Linux) costs nothing now.

## Turned off
- The wiki and Projects: the docs live in the repository.

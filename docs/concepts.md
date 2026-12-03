# Engineering concepts, as they come up

A running guide. Each entry says what the practice is, why it matters, and what it changed in ModelGUI. Newest last.

## Phase 0: the repository

### One repository for several modules (a "monorepo")
- **What it is.** mgui-core, mgui-neuro and mgui-exec now live in one git repository, each in its own folder.
- **Why.** A change to core that breaks neuro can be fixed in the *same commit*. With separate repositories you'd make one change in each and hope someone pairs them up correctly.
- **What else it gives.** One build, one CI run and one issue tracker. The modules still stay separate as code: phase 1 gives each its own Maven module with declared dependencies, so core still can't import neuro.

### History is documentation
- **What it is.** `git log` and `git blame` answer "why is this line like this?" long after everyone has forgotten. So the import *kept* every commit.
- **How the import kept it.** `git filter-repo --to-subdirectory-filter` rewrote each old history so that every file was under its module folder from the first commit (`mgui-core/…`). The three histories were then joined with `git merge --allow-unrelated-histories`. That flag tells git the histories share no common ancestor.
- **What you get.** `git log mgui-core/trunk/src/...` shows a file's whole life. When phase 1 moves files into the Maven layout, `git log --follow` traces them across the move.
- **One cost.** Rewriting changes the commit IDs, which are fingerprints of their content and their past. The old IDs still identify the old repositories, and the merge messages record which old commit each import came from.

### Secrets never go into version control
- **The rule.** Anything committed stays in the history forever, and pushing it publishes it.
- **What the import did.** It removed the key files and a data-source file with a stored password from *all* history, which is cheap before the first push.
- **The other half.** Once something has been published, deleting it doesn't take it back. You change ("rotate") the secret instead. See [security.md](security.md).
- **Prevention.** `.gitignore` now blocks key files. Secret scanning in CI will catch the rest.

### One purpose per commit
- **What it is.** Each cleanup is its own commit: backups, Bazaar leftovers, the log file, the generated javadoc and the compile fix.
- **Easy to revert.** If one turns out wrong, `git revert <commit>` undoes exactly that and nothing else.
- **Easy to review.** A reviewer, or you in a year, can read a single-purpose change in seconds.
- **Easy to search.** `git bisect` finds which commit introduced a bug by testing commits halfway between a good and a bad one. That only works when each commit is one coherent step.

### Generated files don't belong in version control
- **What they are.** The javadoc HTML (about 3,300 files), `.bak` copies, logs and IDE settings are all *outputs*, made from sources or by tools.
- **The problem with committing them.** They go stale and bloat every diff. Backups duplicate what git already keeps.
- **What replaces them.** `.gitignore` keeps them out, and the build regenerates the javadoc whenever it is needed.

### Line endings
- **The difference.** Windows ends text lines with CRLF, macOS and Linux with LF.
- **What we did.** The repository stores LF, and git converts to CRLF on checkout on Windows. That is why git warns "LF will be replaced by CRLF".
- **Why bother.** Without a fixed rule, a single save in a different editor can change every line of a file, which buries the real change in the diff.
- **What's next.** A root `.gitattributes` (phase 1.3) will make the rule explicit for every module.

### Verify, don't assume
- **What it is.** After the import, the file trees were compared with the old repositories, and the whole codebase was compiled with the standard `javac`.
- **Why.** It is quick, and it turns "should be fine" into "is fine".
- **What's next.** Phase 1 makes this automatic: continuous integration (CI) builds and tests every change on Windows, macOS and Linux.

### Assume the attacker has the code (Kerckhoffs's principle)
- **What it is.** A system must stay secure even when everything about it except the key is public.
- **What it rules out.** Hiding keys inside the program ("security through obscurity") fails as soon as the program is shared. That is what happened to `mgui-security`.
- **See also.** The rework principles in [security.md](security.md).

### Keep the project's state in the repository
- **What it is.** The plan, the decisions, the open questions and the working rules live in files in the repository (`docs/`, `CLAUDE.md`), not in anyone's head or in a chat history.
- **Why.** Anyone can pick up where the work stopped by reading them: a collaborator, you in a year, or a fresh Claude session. If they can't, the docs have a gap worth fixing.
- **What it changed.** The move to the new folder starts a new session that knows only what the repository says. That makes it a first test of the docs.

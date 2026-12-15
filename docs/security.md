# Security review: data-source credentials (`mgui-security`)

Status: review, 2026-12-03. **Decision: the data sources stay, and this code is replaced** (2026-12-15, reversing 2026-12-03: see the end). **Replaced** on 2026-12-15 (1.2a-2), by [the design below](#the-design-for-phase-12a-adopted-2026-12-15). **Since 2026-12-08 its problems are moot**: see the next section. Linked from [plan.md](plan.md) and step 1.2 of [plan-phase-0-1.md](plan-phase-0-1.md).

## The problems are moot (2026-12-08)
- **`mgui-security` was experimental.** The maintainer confirms that it was never used to protect real credentials. Its published keys and passwords unlock nothing that matters.
- **So nothing needs doing.** No password needs changing, and nothing published needs taking back. The code is still replaced in phase 1.2a, because the Maven build can't use it.
- **The review stays as a record** of what to avoid. Its [principles](#principles-for-modelguis-security) are the basis for ModelGUI's security from here on.

## What the code does today
The source was never lost: `mgui-security.jar` (2014) holds its `.java` files next to the compiled classes.

| Class | Job | Used? |
|---|---|---|
| `StringEncrypter` | Encrypts and decrypts a string with DES or Triple DES, output in Base64 | Through the two classes below |
| `SecureDataSourceFunctions` | Encrypts a database password for storage in a data-source file; decrypts it to open the JDBC connection. The key is hard-coded, or read from a key file if the init file says `setDataSourceKey` (commented out in the shipped init files) | Yes: 7 core files (data-source dialogs, `DataSource`, `DataSourceDriver`, the data-source commands, `InterfaceEnvironment`) |
| `SecurityFunctions` | A password hash (unsalted SHA-1) and a second hard-coded key | No caller |
| `GenerateDataSourceKey` | Command-line tool that writes a random key file | Run by hand |

## Problems, most serious first
They would be serious for real credentials. Here they are moot ([see above](#the-problems-are-moot-2026-12-08)), but they show what to avoid.
1. **The keys are public.**
   - The hard-coded keys sit in the class files, and in the `.java` files, inside `mgui-security.jar`. That jar ships in every 1.0.32 bundle.
   - The key file `data_sources/.dbkey` is committed to the public mgui-core and mgui-exec repositories and is in the bundles too.
   - So anyone can decrypt any password stored this way. The design relied on keeping the code secret, and a comment in `SecurityFunctions` says as much. That approach is called *security through obscurity*, and it fails as soon as the code is published.
2. **Two stored passwords are public.** Both are in mgui-exec's `trunk/src/mgui/resources/init/data_sources/`, and both are encrypted under the public key, so anyone can decrypt them. Neither protected anything real.
   - `cocomac.src` holds the password of a `root` account on a local MySQL database (CoCoMac).
   - `mysql.driver` (found 2026-12-03) held another password for a `root` login. It names a driver class that no longer exists, so it is a leftover from before 2020. The maintainer thinks it was a throwaway test password.
3. **Broken cipher.**
   - Single DES uses a 56-bit key and has been breakable by brute force since 1998.
   - It runs in ECB mode, where equal inputs give equal outputs and nothing detects tampering.
   - Only the first 8 characters of the key are used.
4. **Predictable keys.** `GenerateDataSourceKey` uses `RandomStringUtils.randomAscii`, which in commons-lang3 versions of that era draws from `java.util.Random`. That generator is predictable. Keys need `java.security.SecureRandom`.
5. **Weak and broken hashing.**
   - `SecurityFunctions` hashes passwords with unsalted SHA-1, which is fast to brute-force.
   - It uses `sun.misc.BASE64Encoder`, which was removed in Java 9, so the method fails on any current Java. Nothing calls it.
6. **Smaller issues.**
   - The decrypted password ends up in a `String`, which can't be wiped from memory.
   - An empty stored password causes a `NullPointerException` when connecting.
   - The ISO-8859-1 encoding mangles non-Latin passwords.
   - The JDBC drivers (MySQL 5.1.7, PostgreSQL 9.0) date from 2008–2010 and have published vulnerabilities that later versions fix.

**Already done (2026-12-03).**
- The key files, `cocomac.src` and `mysql.driver` were removed from the *entire history* of the new repository, before anything was published.
  - The first two went during the import.
  - `mysql.driver` was found later and removed with `git filter-repo`. That gave new IDs to mgui-exec's own commits and to every commit after its import, 25 of 96. Each rewritten commit was compared with its original: the files differ only by `mysql.driver`, and the authors and dates are unchanged.
- `.gitignore` now blocks `*.dbkey`.
- The old repositories and bundles still contain them. Removing the files can't take back what was already published. Here that needs no action, because the passwords protected nothing real.

## Principles for ModelGUI's security
They come from the problems above, and apply to any secret ModelGUI handles from here on.
- **Assume the attacker has the code** (Kerckhoffs's principle). Only the keys may be secret, and keys never live in the code or the repository.
- **Don't store a secret you don't need.** A password that is never written to disk can't leak from disk.
- **Use the platform's protected store.** Windows Credential Manager, the macOS Keychain and the Linux Secret Service are already protected by the user's login.
- **Don't design your own cryptography.** If a file must hold secrets, use authenticated encryption, which detects any tampering:
  - AES-256-GCM, through the JDK's `javax.crypto`
  - a key derived from a master password with PBKDF2 or Argon2, using a random salt
  - a fresh random nonce from `SecureRandom` for every encryption
- **Protect the connection too:**
  - TLS to the database server, with the server's certificate checked
  - accounts with only the rights they need, never `root`
- **Keep secrets out of the repository automatically:** `.gitignore`, plus GitHub's secret scanning and push protection, on since 2026-12-08.
- **Check the code automatically:** GitHub's code scanning (CodeQL) looks for security bugs in every pull request, on since 2026-12-15 ([github.md](github.md#code-scanning-on-since-2026-12-15)).
- **Check paths built from data:** a file name taken from an archive, a model file or a download must not lead outside the folder it belongs in. Done for archives on 2026-12-15 ([concepts.md](concepts.md#a-name-from-a-file-isnt-a-safe-path)).
- **Read files defensively:** check every size and offset a file gives before using it, test parsers with damaged files, and prefer Java code to native libraries for reading them. Done for MINC volumes on 2026-12-15, which also retired HDF's 2013 C libraries ([concepts](concepts.md#feed-a-parser-broken-files-fuzzing)).
- **Keep dependencies current:** automated alerts (Dependabot) flag libraries with known vulnerabilities.

## The design for phase 1.2a (adopted 2026-12-15)
Proposed on 2026-12-03 and kept for reference while the data sources were due to go. Now that they stay, it replaces `mgui-security` (1.2a-2).
- **A small `CredentialStore` interface in core:** get, store or forget the password for one data source. Two implementations:
  - `SessionCredentialStore` (default, in 1.2a-2): asks for the password when connecting and remembers it in memory until the program exits.
  - `KeyringCredentialStore` (optional, later if wanted): saves it in the operating system's store, for example through the `java-keyring` library. Check that it is still maintained when this is built.
- **Data-source files and driver files keep the URL and login, never a password.**
- **Old stored passwords are not migrated:** you re-enter them once. They are exposed already, so migrating them would carry no benefit.
- **Delete:**
  - the jar itself, with all four classes
  - the `setDataSourceKey` init command
- **Upgrade the JDBC drivers** and turn on TLS by default (1.2a-4, once the Maven build exists).

**Built on 2026-12-15 (1.2a-2),** except the optional keyring store and the drivers:
- `CredentialStore` and `SessionCredentialStore` are in `mgui.datasources`. The store doesn't show the dialog itself: it is given a `PasswordPrompt`, and the application passes it `PasswordDialog`, in `mgui.interfaces.datasources`. So the store works, and can be tested, without a screen ([concepts.md](concepts.md#let-the-model-say-what-it-needs-and-the-ui-supply-it)).
- Every connection goes through one method, `DataSourceDriver.openConnection(url, login)`:
  - With no login, it connects with the URL only, as before.
  - With a login, it takes the password from the store, which asks the first time. OK with an empty field means an empty password.
  - If the database refuses the login, the store forgets the password, so the next try asks again. A refusal is an `SQLException` whose SQLState starts with `28`, or that has no SQLState. Other failures, such as a server that is down, keep it.
- Passwords are kept as `char[]` and wiped after use where the code can. JDBC itself takes a `String`, so a copy lives on until Java's garbage collector clears it.
- A typed password in the data-source and driver dialogs goes into the store, under that URL and login. The dialogs never show a stored password.
- The readers ignore a password in files from 1.0.32 and earlier, and the writers write none.

## Decisions
- **2026-12-03: the database data sources are dropped,** and this code with them. **Reversed** on 2026-12-15.
- **2026-12-15: the data sources stay,** and this code is replaced by the design above. The main reason for dropping them, the published keys, was moot from 2026-12-08, and the old drivers can be upgraded ([data-sources.md](data-sources.md#why-they-stay)).
- The principles apply to any secret ModelGUI handles.
- **The jar is not vendored.** Committing it would publish the keys again.

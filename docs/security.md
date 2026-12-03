# Security review: data-source credentials (`mgui-security`)

Status: review and proposal, 2026-12-03. Linked from [plan.md](plan.md) and step 1.2 of [plan-phase-0-1.md](plan-phase-0-1.md).

## What the code does today
The source was never lost: `mgui-security.jar` (2014) holds its `.java` files next to the compiled classes.

| Class | Job | Used? |
|---|---|---|
| `StringEncrypter` | Encrypts and decrypts a string with DES or Triple DES, output in Base64 | Through the two classes below |
| `SecureDataSourceFunctions` | Encrypts a database password for storage in a data-source file; decrypts it to open the JDBC connection. The key is hard-coded, or read from a key file if the init file says `setDataSourceKey` (commented out in the shipped init files) | Yes: 7 core files (data-source dialogs, `DataSource`, `DataSourceDriver`, the data-source commands, `InterfaceEnvironment`) |
| `SecurityFunctions` | A password hash (unsalted SHA-1) and a second hard-coded key | No caller |
| `GenerateDataSourceKey` | Command-line tool that writes a random key file | Run by hand |

## Problems, most serious first
1. **The keys are public.**
   - The hard-coded keys sit in the class files, and in the `.java` files, inside `mgui-security.jar`. That jar ships in every 1.0.32 bundle.
   - The key file `data_sources/.dbkey` is committed to the public mgui-core and mgui-exec repositories and is in the bundles too.
   - So anyone can decrypt any password stored this way. The design relied on keeping the code secret, and a comment in `SecurityFunctions` says as much. That approach is called *security through obscurity*, and it fails as soon as the code is published.
2. **A stored password is public.** mgui-exec's `trunk/src/mgui/resources/init/data_sources/cocomac.src` holds the encrypted password of a `root` account on a local MySQL database (CoCoMac). **If that password is used anywhere, change it.**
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
- The key files and `cocomac.src` were removed from the *entire imported history* of the new repository, before anything was published.
- `.gitignore` now blocks `*.dbkey`.
- The old repositories and bundles still contain them. Removing the files can't take back what was already published, which is why problem 2 asks you to change the password.

## Principles for the rework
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
- **Keep secrets out of the repository automatically:** `.gitignore`, plus secret scanning in CI (GitHub push protection or gitleaks).
- **Keep dependencies current:** automated alerts (Dependabot) flag libraries with known vulnerabilities.

## Proposed design (to confirm)
- **A small `CredentialStore` interface in core:** get, store or forget the password for one data source. Two implementations:
  - `SessionCredentialStore` (default): asks for the password when connecting and remembers it in memory until the program exits.
  - `KeyringCredentialStore` (optional): saves it in the operating system's store, for example through the `java-keyring` library. Check that it is still maintained when this is built.
- **Data-source files keep the URL and login, never a password.**
- **Old stored passwords are not migrated:** you re-enter them once. They are exposed already, so migrating them would carry no benefit.
- **Delete:**
  - `StringEncrypter`, `SecurityFunctions` and `GenerateDataSourceKey`
  - the `setDataSourceKey` init command
  - the jar itself
- **Upgrade the JDBC drivers** and turn on TLS by default.

## When
**This depends on the open scope question: are JDBC data sources still wanted?**
- **If yes:** do the core of the rework in phase 1.2, in place of vendoring the jar. That core is `SessionCredentialStore` plus the deletions. It is a deliberate exception to "no behaviour change" in phase 1. The keyring option can follow in phase 3, when data sources are separated from the GUI.
- **If no:** remove the data-source subsystem and this code together in phase 1.2.

Either way, **the jar is not vendored**: committing it would publish the keys again.

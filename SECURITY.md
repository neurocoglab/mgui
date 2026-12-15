# Security policy

## Supported versions

ModelGUI is being revised. Security fixes go into the `main` branch, and from 2.0.0 into the latest release. Release 1.0.32 and earlier get no fixes.

## Reporting a vulnerability

Please **don't** report a security problem in a public issue: that tells everyone before it can be fixed.

Report it privately through GitHub instead: on this repository's **Security** tab, choose **Report a vulnerability**. Only the maintainers can see the report. Please include:
- what the problem is, and which part of ModelGUI it affects
- how to reproduce it
- what an attacker could do with it

ModelGUI is maintained in spare time, so a reply may take a while, but every report is read. Once a fix is ready, the problem is published as a security advisory, crediting you if you wish.

## Known issues

- **Stored database passwords (1.0.32 and earlier).** The encryption of data-source passwords was experimental, and was never used to protect real credentials. Its key is published with the program, so it offers no protection: don't rely on it. The revision has replaced it (2026-12-15, in `main`; first released in 2.0.0): ModelGUI asks for a database password when it connects, keeps it only in memory, and writes no password to files. See [docs/security.md](docs/security.md).

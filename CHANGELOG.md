# Changelog

Notable changes to ModelGUI, for the people who use it. The details of every change are in the git history.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). From 2.0.0 on, version numbers follow [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

The revision that started in 2026 leads to version 2.0.0 ([plan](docs/plan.md)). Its first two phases are meant to change no behaviour; the exceptions are listed here.

### Added
- Wavefront OBJ surfaces can be loaded and saved. The code existed, but the 1.0.32 init files didn't register it.
- Shape models can also be saved and loaded as `.smodz`.
- Twelve colour maps: BuGn, BuPu, OrRd, OrRd_trans, Pastel2, PuBu, RdBu, YlGnBu, YlOrBr, YlOrRd, bleg and red_inv_trans2 (2024). The first ten use colours from Cynthia Brewer's ColorBrewer ([colorbrewer2.org](https://colorbrewer2.org)).

### Changed
- **ModelGUI needs Java 21 or later.** 1.0.32 needed Java 8 to 11.
- On macOS, the NIfTI volume dialogs list `.nii` before `.hdr`, and saving no longer offers `.hdr`. Windows and Linux are unchanged.
- **Database passwords are asked for, not stored.** ModelGUI asks for a database password the first time it connects with a login, and remembers it until it exits. If the database refuses it, ModelGUI asks again next time.
  - Data-source files and driver files no longer hold passwords. A password stored by 1.0.32 or earlier is ignored, so you type it once more.
  - A password typed in the data-source or driver dialogs is remembered the same way. The dialogs no longer show stored passwords.
  - A data source with a login but no stored password used to connect without the login. It now asks for the password; leave it empty to connect with no password.
  - The `setDataSourceKey` init command, which set the key for stored passwords, is gone. The shipped init files had it commented out, and an init file that still uses it starts as before.
- **MINC volumes are read in pure Java,** both MINC 2.0 and MINC 1.0. ModelGUI no longer needs the HDF library's native files (`bin/amd64` and `bin/i586` in 1.0.32), so MINC volumes can be read on every platform Java runs on, including Macs with Apple silicon. The values read are the same.
  - ModelGUI closes a MINC file once it has read the volume; it used to leave it open.
- **The 3D convex hull is ModelGUI's own code,** written in 2026 from the published QuickHull algorithm. It replaces code written by Tim Lambert in 1998, whose terms didn't cover distributing it.
  - Every method in the convex-hull menus gives the right hull, and they all give the same one. "Maven", the menus' default, used to fail with "Invalid method", and the other methods gave wrong hulls, or none, for many sets of points.
  - Points that have no 3D hull, because they lie on one line or plane, or because there are fewer than four distinct ones, are refused with a message. They used to give a wrong hull, or no answer.

### Fixed
- A bug in the surface input dialog (2024).
- Creating or deleting a database through a driver with no stored password failed with an error (a `NullPointerException`). ModelGUI now asks for the password.
- The `minc-tools` pipeline library lists all 11 of its processes on every system. Two files declared it, and which one was used depended on the order the system listed them. On Windows, `mincaverage`, `minccalc` and `mincconvert` were missing.
- In a MINC 1.0 volume stored as netCDF records, which is rare, the file's very last value could be read as 0. It is now read as stored.
- Exporting a data table as an Excel `.xlsx` file works. In 1.0.32 it failed with an error (`NoClassDefFoundError`), because a library it needs, XMLBeans, was missing. The `.xls` export worked, and still does.

### Removed
None of this was used by the application:
- the applet demos in the convex-hull code, and that code's VRML export
- `Texture3DTest`, a Java 3D sample program
- the JUNG graph library's JAI-based visualisation package
- `VolumeFunctions.getOverlayImage`, which never worked. It was the last use of the Java Advanced Imaging (JAI) library, which ModelGUI no longer needs.
- five JUNG classes that needed the Colt library: `MarkovCentrality`, `RandomWalkBetweenness`, `RandomWalkSTBetweenness`, `GraphMatrixOperations` and `MatrixFile`. ModelGUI no longer needs Colt.
- the code for the `.vol` volume format of Sun's Java 3D VolRend demo. No menu or command reached it.
- the Camino integration, for diffusion MRI. Its panel was switched off in every init file.
- the dom4j library, which POI 6 doesn't need. Its licence may not fit the GPL.
- nearly all of the Open Source Physics (OSP) library, and two plot types drawn with it. ModelGUI keeps OSP's RK4 solver for differential equations, which its dynamic models use, with unchanged results. A saved model that names another OSP solver can no longer use it; RK4 was the default.

The `camino` pipeline process library is removed too. It appeared in the Pipelines panel, but none of its 20 processes could run, because 1.0.32 didn't include Camino itself (`camino.jar`). A saved pipeline that uses one of them now fails when it loads, rather than when it runs.

For the same reason, 40 more pipeline processes are removed: they named program code that isn't part of ModelGUI, so they could never run. They were in the libraries `image`, `mgui-civet`, `mgui-core`, `mgui-adni`, `mgui-fsl`, `mgui_fsl` and `mgui-stats`. The last five had nothing else, and are gone.

The JDBC-ODBC data-source driver is removed. It was in the driver lists, but couldn't connect: it needs the JDBC-ODBC bridge, which Java 8 removed, and the start-up log reported the failure on every run. If your ModelGUI folder still has `data_sources/jdbc_odbc.driver` from 1.0.32, delete it; otherwise the start-up log reports an error for it, though the other drivers load. CSV files, its default use, are planned as data sources, with Excel files ([details](docs/data-sources.md#csv-and-excel-files-decided-2026-12-15)).

The two plot types, Multiline Plot and XY Scatter Plot, are removed, with the Plot window that showed them. They were drawn with NOAA's Scientific Graphics Toolkit (SGT), whose licence adds conditions that ModelGUI's licence, the GPL, doesn't allow. ModelGUI is to get its own plotting later. Until then, 1.0.32 still has them.

### Security
- Stored database passwords in 1.0.32 and earlier offer no protection: the key that encrypts them is published with the program. The encryption was experimental, and was never used to protect real credentials. Details: [docs/security.md](docs/security.md).
- ModelGUI no longer stores database passwords, encrypted or not: it keeps them in memory only (see Changed). The old encryption code, `mgui-security`, is gone. Delete passwords from data-source and driver files you made with 1.0.32: ModelGUI ignores them now, but anyone who can read the files can decrypt them.
- The key files, and two stored passwords, are removed from the repository and its history.
- Libraries with published vulnerabilities are upgraded: Apache POI from 3.10.1 to 6.0.1, Commons Compress from 1.9 to 1.28.0, and Commons IO from 1.4 to 2.22.0. Among the flaws fixed: a crafted `.smodz` shape model could make ModelGUI run out of memory while opening it. The Excel export writes the same workbooks as before.
- Opening a compressed shape model (`.smodz`) can no longer write files outside its temporary folder. In 1.0.32 and earlier, a crafted archive with a file name such as `../../file` could write that file anywhere the user can write ("Zip Slip"). ModelGUI now stops extracting at such a name and reports an error. The same check covers its other archive functions. Found by code scanning (2026-12-15).
  - Only open `.smodz` files from people you trust with 1.0.32 and earlier.
- MINC files are no longer read by the HDF5 and HDF4 C libraries that came with 1.0.32 (versions 1.8.12 and 4.2.9, from 2013). Security bugs in how HDF5 1.8 reads crafted files have been published since, some of them heap overflows (for example CVE-2016-4330 and CVE-2018-13872). ModelGUI now reads MINC files with Java code, where such a bug can't overwrite memory.

## [1.0.32] - 2022-02-15

The last release before the revision, as published on GitHub. Its notes give the release date as 11/1/2021. It needs Java 8 to 11. It is tagged here as `mgui-core-v1.0.32`. Earlier releases have no changelog.

[Unreleased]: https://github.com/neurocoglab/mgui/compare/mgui-core-v1.0.32...main
[1.0.32]: https://github.com/neurocoglab/mgui-core/releases/tag/v1.0.32

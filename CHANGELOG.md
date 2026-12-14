# Changelog

Notable changes to ModelGUI, for the people who use it. The details of every change are in the git history.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). From 2.0.0 on, version numbers follow [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

The revision that started in 2026 leads to version 2.0.0 ([plan](docs/plan.md)). Its first two phases are meant to change no behaviour; the exceptions are listed here.

### Added
- Wavefront OBJ surfaces can be loaded and saved. The code existed, but the 1.0.32 init files didn't register it.
- Shape models can also be saved and loaded as `.smodz`.
- Twelve colour maps: BuGn, BuPu, OrRd, OrRd_trans, Pastel2, PuBu, RdBu, YlGnBu, YlOrBr, YlOrRd, bleg and red_inv_trans2 (2024).

### Changed
- On macOS, the NIfTI volume dialogs list `.nii` before `.hdr`, and saving no longer offers `.hdr`. Windows and Linux are unchanged.

### Fixed
- A bug in the surface input dialog (2024).
- The `minc-tools` pipeline library lists all 11 of its processes on every system. Two files declared it, and which one was used depended on the order the system listed them. On Windows, `mincaverage`, `minccalc` and `mincconvert` were missing.

### Removed
None of this was used by the application:
- the applet demos in the convex-hull code, and that code's VRML export
- `Texture3DTest`, a Java 3D sample program
- the JUNG graph library's JAI-based visualisation package
- `VolumeFunctions.getOverlayImage`, which never worked. It was the last use of the Java Advanced Imaging (JAI) library, which ModelGUI no longer needs.
- five JUNG classes that needed the Colt library: `MarkovCentrality`, `RandomWalkBetweenness`, `RandomWalkSTBetweenness`, `GraphMatrixOperations` and `MatrixFile`. ModelGUI no longer needs Colt.
- the code for the `.vol` volume format of Sun's Java 3D VolRend demo. No menu or command reached it.
- the Camino integration, for diffusion MRI. Its panel was switched off in every init file.

The `camino` pipeline process library is removed too. It appeared in the Pipelines panel, but none of its 20 processes could run, because 1.0.32 didn't include Camino itself (`camino.jar`). A saved pipeline that uses one of them now fails when it loads, rather than when it runs.

For the same reason, 40 more pipeline processes are removed: they named program code that isn't part of ModelGUI, so they could never run. They were in the libraries `image`, `mgui-civet`, `mgui-core`, `mgui-adni`, `mgui-fsl`, `mgui_fsl` and `mgui-stats`. The last five had nothing else, and are gone.

The two plot types, Multiline Plot and XY Scatter Plot, are removed, with the Plot window that showed them. They were drawn with NOAA's Scientific Graphics Toolkit (SGT), whose licence adds conditions that ModelGUI's licence, the GPL, doesn't allow. ModelGUI is to get its own plotting later. Until then, 1.0.32 still has them.

### Security
- Stored database passwords in 1.0.32 and earlier offer no protection: the key that encrypts them is published with the program. The encryption was experimental, and was never used to protect real credentials. Details: [docs/security.md](docs/security.md).
- The key files, and two stored passwords, are removed from the repository and its history.

## [1.0.32] - 2022-02-15

The last release before the revision, as published on GitHub. Its notes give the release date as 11/1/2021. It needs Java 8 to 11. It is tagged here as `mgui-core-v1.0.32`. Earlier releases have no changelog.

[Unreleased]: https://github.com/neurocoglab/mgui/compare/mgui-core-v1.0.32...main
[1.0.32]: https://github.com/neurocoglab/mgui-core/releases/tag/v1.0.32

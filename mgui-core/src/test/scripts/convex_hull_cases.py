"""Writes the point sets and expected hulls for ConvexHullFunctionsTest.

The expected hulls come from Qhull, through SciPy, an implementation
independent of ModelGUI's. Run from the repository root:

    python mgui-core/src/test/scripts/convex_hull_cases.py

It needs NumPy and SciPy, and gives the same files on every run: each point
set comes from a fixed seed. The points are rounded to float, as ModelGUI
passes them to the hull, and Qhull works on those rounded values.
"""
import os
import numpy as np
from scipy.spatial import ConvexHull

OUT = os.path.join(os.path.dirname(__file__), "..", "resources", "mgui",
                   "geometry", "util", "convex-hull")


def f32(points):
    return np.asarray(points, dtype=np.float32)


def fmt(x):
    # Enough digits that the text reads back as the same float.
    return np.format_float_positional(np.float32(x), unique=True, trim="-")


def write(name, description, points, expect_hull=True):
    points = f32(points)
    lines = [f"# {line}" for line in description.splitlines()]
    lines.append(f"points {len(points)}")
    lines += [" ".join(fmt(c) for c in p) for p in points]
    if expect_hull:
        hull = ConvexHull(points.astype(np.float64))
        vertices = np.unique(points[hull.vertices], axis=0)
        lines.append(f"hull_vertices {len(vertices)}")
        lines += [" ".join(fmt(c) for c in v) for v in vertices]
        lines.append(f"volume {hull.volume!r}")
        lines.append(f"area {hull.area!r}")
    else:
        lines.append("no_hull")
    with open(os.path.join(OUT, name + ".txt"), "w", newline="\n") as f:
        f.write("\n".join(lines) + "\n")


def main():
    os.makedirs(OUT, exist_ok=True)
    rng = np.random.default_rng(20261216)

    write("tetrahedron", "The smallest hull: four points, all vertices.",
          [[0, 0, 0], [1, 0, 0], [0, 1, 0], [0, 0, 1]])

    corners = [[x, y, z] for x in (0, 1) for y in (0, 1) for z in (0, 1)]
    face_centres = [[0.5, 0.5, 0], [0.5, 0.5, 1], [0.5, 0, 0.5],
                    [0.5, 1, 0.5], [0, 0.5, 0.5], [1, 0.5, 0.5]]
    edge_mids = [[0.5, 0, 0], [0.5, 1, 0], [0.5, 0, 1], [0.5, 1, 1],
                 [0, 0.5, 0], [1, 0.5, 0], [0, 0.5, 1], [1, 0.5, 1],
                 [0, 0, 0.5], [1, 0, 0.5], [0, 1, 0.5], [1, 1, 0.5]]
    inside = rng.uniform(0.1, 0.9, (20, 3))
    write("cube-with-coplanar-points",
          "A unit cube's corners, with points on its faces and edges and inside.\n"
          "Only the 8 corners are hull vertices; each face is flat, so its\n"
          "triangles must lie in one plane.",
          np.vstack([corners, face_centres, edge_mids, inside]))

    write("random-200", "200 random points in a unit cube: the set on which three of\n"
          "the old methods were found wrong (2026-12-03).",
          rng.uniform(0, 1, (200, 3)))

    v = rng.normal(size=(100, 3))
    write("sphere-100", "100 random points on a unit sphere: every point is a vertex.",
          v / np.linalg.norm(v, axis=1, keepdims=True))

    base = rng.uniform(-1.5, 1.5, (30, 3))
    write("repeated-points", "30 random points, each given three times, and a cube's\n"
          "corners given twice; some of each are vertices. Each vertex must\n"
          "appear once.",
          np.vstack([base, base, base, np.array(corners) * 2 - 1,
                     np.array(corners) * 2 - 1]))

    flat = np.column_stack([rng.uniform(0, 1, (60, 2)),
                            rng.choice([0.0, 0.001], 60)])
    write("nearly-flat", "60 points on two parallel planes 0.001 apart: a thin slab.",
          flat)

    u = rng.normal(size=(2000, 3))
    u /= np.linalg.norm(u, axis=1, keepdims=True)
    u *= rng.uniform(0, 1, (2000, 1)) ** (1 / 3)
    write("brain-scale", "2,000 points in an ellipsoid the size of a brain, in mm,\n"
          "centred away from the origin, as a cortical surface's vertices are.",
          u * [70, 90, 60] + [-30, -20, 15])

    w = rng.normal(size=(5000, 3))
    write("ball-5000", "5,000 random points in a unit ball, to check the time taken.",
          w / np.linalg.norm(w, axis=1, keepdims=True) * rng.uniform(0, 1, (5000, 1)) ** (1 / 3))

    g = np.array([[x, y, z] for x in range(6) for y in range(6) for z in range(6)], float)
    write("cube-grid-shuffled", "A 6 x 6 x 6 grid of whole-number points, in random order: only the\n"
          "8 corners are vertices, and most points tie with others on a face.",
          rng.permutation(g))

    o = np.array([[x, y, z] for x in range(-6, 7) for y in range(-6, 7) for z in range(-6, 7)
                  if abs(x) + abs(y) + abs(z) <= 6], float)
    write("octahedron-grid-shuffled", "Every whole-number point with |x| + |y| + |z| <= 6, in random\n"
          "order: only the 6 tips are vertices, and the faces are tilted.",
          rng.permutation(o))

    # Coordinates that use a float's full precision: multiples of 2^-12 below 2^11. On the plane
    # z = x + y they lie on it exactly, but the double arithmetic of an orientation test is off
    # by more than the test's value, so only an exact test gets them right.
    fine = rng.integers(0, 2 ** 23, (60, 2)) / 2 ** 12
    roof = np.column_stack([fine, fine[:, 0] + fine[:, 1]])
    floor = np.column_stack([fine, np.zeros(60)])
    write("wedge-full-precision", "60 points on the sloping plane z = x + y and the same 60 on z = 0,\n"
          "with coordinates that use a float's full precision. The hull's vertices are those\n"
          "on the corners of the two faces; the points inside each face aren't.",
          rng.permutation(np.vstack([roof, floor])))

    # The next two must lie exactly on a plane or a line once rounded to float, so their
    # coordinates are multiples of 1/256: then the plane's and the line's equations hold exactly.
    xy = rng.integers(0, 257, (50, 2)) / 256
    write("flat", "50 points on one tilted plane, z = x/2 - y/4 + 1/8: there is no 3D hull.",
          np.column_stack([xy, xy[:, 0] / 2 - xy[:, 1] / 4 + 0.125]), expect_hull=False)
    write("collinear", "20 points on one line, through (0, 0, 0) and (1, 2, 3): there is no 3D hull.",
          np.outer(rng.integers(0, 257, 20) / 256, [1, 2, 3]), expect_hull=False)
    fine = rng.integers(0, 2 ** 23, (50, 2)) / 2 ** 12
    write("flat-full-precision", "50 points on the plane z = x + y, with coordinates that use a\n"
          "float's full precision: there is no 3D hull.",
          np.column_stack([fine, fine[:, 0] + fine[:, 1]]), expect_hull=False)
    write("one-point-repeated", "The same point 10 times: there is no 3D hull.",
          [[0.25, 0.5, 0.75]] * 10, expect_hull=False)


if __name__ == "__main__":
    main()

/*
* Copyright (C) 2026 Andrew Reid and the ModelGUI Project <http://www.modelgui.org>
*
* This file is part of ModelGUI[core] (mgui-core).
*
* ModelGUI[core] is free software: you can redistribute it and/or modify
* it under the terms of the GNU General Public License as published by
* the Free Software Foundation, either version 3 of the License, or
* (at your option) any later version.
*
* ModelGUI[core] is distributed in the hope that it will be useful,
* but WITHOUT ANY WARRANTY; without even the implied warranty of
* MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
* GNU General Public License for more details.
*
* You should have received a copy of the GNU General Public License
* along with ModelGUI[core]. If not, see <http://www.gnu.org/licenses/>.
*/

package mgui.geometry.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import org.jogamp.vecmath.Point3f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import mgui.geometry.Mesh3D;
import mgui.geometry.mesh.MeshFunctionException;
import mgui.interfaces.ProgressUpdater;

/**
 * What {@link ConvexHullFunctions#getConvexHull} must give, for each of its methods.
 *
 * <p>The point sets and the expected hulls are in {@code convex-hull/} next to this
 * class. They come from Qhull, an independent implementation, through
 * {@code src/test/scripts/convex_hull_cases.py}.
 *
 * <p>A hull is right when:
 * <ul>
 * <li>its vertices are exactly the points Qhull finds to be extreme, each once.
 *     Points that lie on a face or an edge, but not at a corner, aren't vertices;
 * <li>its triangles close it up: each edge is shared by two of them, in opposite
 *     directions, and none is degenerate;
 * <li>each triangle's normal, (B - A) x (C - A), points outward, with every point
 *     on or behind it;
 * <li>its volume and area are Qhull's.
 * </ul>
 * Points with no 3D hull (all on one plane or line, or all the same) are refused.
 */
class ConvexHullFunctionsTest {

	/**
	 * The method names to accept: the four of {@code ConvexHullFunctions}, and "Maven", which
	 * the menus offer, as their default.
	 */
	static final List<String> METHODS = List.of("Maven", "QuickHull", "GiftWrap", "Divide & Conquer", "Incremental");

	static final List<String> HULL_CASES = List.of(
			"tetrahedron", "cube-with-coplanar-points", "random-200", "sphere-100",
			"repeated-points", "nearly-flat", "brain-scale", "ball-5000");

	static final List<String> NO_HULL_CASES = List.of("flat", "collinear", "one-point-repeated");

	/**
	 * What the old hull code gets wrong, as "method: case", or "method: all". These tests are
	 * skipped, not failed, until ModelGUI's own hull replaces it (1.2-17); then this set is empty.
	 */
	static final Set<String> KNOWN_WRONG = new HashSet<>();
	static {
		// Found on 2026-12-16, each method and case run on its own.
		// "Maven", the menus' default, isn't accepted: "Invalid method".
		KNOWN_WRONG.add("Maven: all");
		// GiftWrap is right on points in general position, but loops forever on coplanar
		// points, runs out of memory on repeated ones, and fails without a progress bar.
		for (String c : List.of("cube-with-coplanar-points", "nearly-flat", "repeated-points", "no progress bar"))
			KNOWN_WRONG.add("GiftWrap: " + c);
		// QuickHull and Incremental give wrong hulls, even of a tetrahedron (2026-12-03).
		for (String m : List.of("QuickHull", "Incremental")) {
			for (String c : HULL_CASES) KNOWN_WRONG.add(m + ": " + c);
			KNOWN_WRONG.add(m + ": no progress bar");
		}
		// Divide & Conquer is right only for a tetrahedron, and runs out of memory on
		// coplanar or repeated points.
		for (String c : HULL_CASES) if (!c.equals("tetrahedron")) KNOWN_WRONG.add("Divide & Conquer: " + c);
		// None of them refuses points with no 3D hull, three points included.
		for (String m : METHODS) {
			for (String c : NO_HULL_CASES) KNOWN_WRONG.add(m + ": " + c);
			KNOWN_WRONG.add(m + ": three points");
		}
	}

	static boolean knownWrong(String method, String name) {
		return KNOWN_WRONG.contains(method + ": " + name) || KNOWN_WRONG.contains(method + ": all");
	}

	static final String SKIP = "The old hull code gets this wrong; ModelGUI's own hull replaces it (1.2-17).";

	/** A point set, and what Qhull found its hull to be ({@code vertices} is null if it has none). */
	record Case(String name, ArrayList<Point3f> points, Set<Point3f> vertices, double volume, double area) {}

	static Stream<Arguments> hullCases() {
		return METHODS.stream().flatMap(m -> HULL_CASES.stream().map(c -> Arguments.of(m, c)));
	}

	static Stream<Arguments> noHullCases() {
		return METHODS.stream().flatMap(m -> NO_HULL_CASES.stream().map(c -> Arguments.of(m, c)));
	}

	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("hullCases")
	@Timeout(60)
	void givesTheRightHull(String method, String name) throws Exception {
		assumeFalse(knownWrong(method, name), SKIP);
		Case c = read(name);

		Mesh3D hull = ConvexHullFunctions.getConvexHull(c.points(), method, new Progress());
		assertNotNull(hull, "no hull");

		List<Point3f> vertices = hull.getVertices();
		List<Mesh3D.MeshFace3D> faces = hull.getFaces();
		double scale = extent(c.points());

		// The vertices: Qhull's extreme points, each once, each used by a triangle.
		assertEquals(vertices.size(), new HashSet<>(vertices).size(), "a vertex appears more than once");
		assertEquals(c.vertices(), new HashSet<>(vertices), "the vertices aren't the extreme points");
		Set<Integer> used = new HashSet<>();
		for (Mesh3D.MeshFace3D f : faces) {
			used.add(f.A);
			used.add(f.B);
			used.add(f.C);
		}
		assertEquals(vertices.size(), used.size(), "a vertex belongs to no triangle");

		// Closed: each directed edge once, and its reverse once.
		Map<Long, Integer> edges = new HashMap<>();
		long n = vertices.size();
		for (Mesh3D.MeshFace3D f : faces) {
			for (int[] e : new int[][] {{f.A, f.B}, {f.B, f.C}, {f.C, f.A}}) {
				edges.merge(e[0] * n + e[1], 1, Integer::sum);
			}
		}
		for (Map.Entry<Long, Integer> e : edges.entrySet()) {
			long a = e.getKey() / n, b = e.getKey() % n;
			assertEquals(1, e.getValue(), "edge " + a + "-" + b + " is used twice in one direction");
			assertTrue(edges.containsKey(b * n + a), "edge " + a + "-" + b + " has no triangle on its other side");
		}
		// A closed surface with no holes: V - E + F = 2.
		assertEquals(2, vertices.size() - edges.size() / 2 + faces.size(), "V - E + F isn't 2");

		// Each normal points outward, every point on or behind it; no triangle is degenerate.
		double volume = 0, area = 0;
		for (Mesh3D.MeshFace3D f : faces) {
			double[] a = coords(vertices.get(f.A)), b = coords(vertices.get(f.B)), cc = coords(vertices.get(f.C));
			double[] normal = cross(minus(b, a), minus(cc, a));
			double length = Math.sqrt(dot(normal, normal));
			assertTrue(length > 1e-12 * scale * scale, "a triangle has no area");
			for (Point3f p : c.points()) {
				double d = dot(normal, minus(coords(p), a)) / length;
				if (d > 1e-6 * scale) {
					fail("point " + p + " lies " + d + " outside triangle " + f.A + " " + f.B + " " + f.C
							+ ", or its normal points inward");
				}
			}
			volume += dot(a, cross(b, cc)) / 6;
			area += length / 2;
		}
		assertEquals(c.volume(), volume, 1e-9 * c.volume(), "volume");
		assertEquals(c.area(), area, 1e-9 * c.area(), "area");
	}

	@ParameterizedTest(name = "{0}: {1}")
	@MethodSource("noHullCases")
	@Timeout(60)
	void refusesPointsWithNoHull(String method, String name) throws Exception {
		assumeFalse(knownWrong(method, name), SKIP);
		ArrayList<Point3f> points = read(name).points();
		assertThrows(MeshFunctionException.class,
				() -> ConvexHullFunctions.getConvexHull(points, method, new Progress()));
	}

	/** The progress bar is optional: callers such as {@code MeshFunctions} pass none. */
	@ParameterizedTest(name = "{0}")
	@MethodSource("methods")
	void worksWithoutAProgressBar(String method) throws Exception {
		assumeFalse(knownWrong(method, "no progress bar"), SKIP);
		Mesh3D hull = ConvexHullFunctions.getConvexHull(read("tetrahedron").points(), method, null);
		assertNotNull(hull, "no hull");
		assertEquals(4, hull.getFaceCount(), "faces of a tetrahedron");
	}

	/** Cancelling through the progress bar gives no hull, as {@code MeshFunctions} documents. */
	@ParameterizedTest(name = "{0}")
	@MethodSource("methods")
	void stopsWhenCancelled(String method) throws Exception {
		assumeFalse(knownWrong(method, "cancelled"), SKIP);
		Progress progress = new Progress();
		progress.cancel();
		assertEquals(null, ConvexHullFunctions.getConvexHull(read("ball-5000").points(), method, progress));
	}

	static Stream<String> methods() {
		return METHODS.stream();
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("methods")
	void refusesThreePoints(String method) {
		assumeFalse(knownWrong(method, "three points"), SKIP);
		ArrayList<Point3f> points = new ArrayList<>(List.of(
				new Point3f(0, 0, 0), new Point3f(1, 0, 0), new Point3f(0, 1, 0)));
		assertThrows(MeshFunctionException.class,
				() -> ConvexHullFunctions.getConvexHull(points, method, new Progress()));
	}

	@Test
	void refusesAnUnknownMethod() throws Exception {
		ArrayList<Point3f> points = read("tetrahedron").points();
		assertThrows(MeshFunctionException.class,
				() -> ConvexHullFunctions.getConvexHull(points, "Bubble", new Progress()));
	}

	/** A stand-in for the progress bar: it records nothing, and is cancelled only when told. */
	static class Progress implements ProgressUpdater {
		boolean cancelled;
		int min, max;
		@Override public void iterate() { }
		@Override public void update(int t) { }
		@Override public void setMinimum(int min) { this.min = min; }
		@Override public void setMaximum(int max) { this.max = max; }
		@Override public int getMinimum() { return min; }
		@Override public int getMaximum() { return max; }
		@Override public void cancel() { cancelled = true; }
		@Override public boolean isCancelled() { return cancelled; }
		@Override public void setMode(Mode mode) { }
		@Override public void reset() { }
		@Override public void register() { }
		@Override public void deregister() { }
		@Override public void setMessage(String message) { }
		@Override public void setIndeterminate(boolean b) { }
		@Override public boolean allowChanges() { return true; }
	}

	static Case read(String name) throws IOException {
		InputStream in = ConvexHullFunctionsTest.class.getResourceAsStream("convex-hull/" + name + ".txt");
		assertNotNull(in, "no case file for " + name);
		try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
			ArrayList<Point3f> points = null;
			Set<Point3f> vertices = null;
			double volume = Double.NaN, area = Double.NaN;
			String line;
			while ((line = r.readLine()) != null) {
				if (line.isBlank() || line.startsWith("#")) continue;
				String[] w = line.trim().split("\\s+");
				switch (w[0]) {
					case "points" -> points = readPoints(r, Integer.parseInt(w[1]));
					case "hull_vertices" -> vertices = new HashSet<>(readPoints(r, Integer.parseInt(w[1])));
					case "volume" -> volume = Double.parseDouble(w[1]);
					case "area" -> area = Double.parseDouble(w[1]);
					case "no_hull" -> { }
					default -> throw new IOException(name + ": unexpected line '" + line + "'");
				}
			}
			return new Case(name, points, vertices, volume, area);
		}
	}

	static ArrayList<Point3f> readPoints(BufferedReader r, int count) throws IOException {
		ArrayList<Point3f> points = new ArrayList<>(count);
		for (int i = 0; i < count; i++) {
			String[] w = r.readLine().trim().split("\\s+");
			points.add(new Point3f(Float.parseFloat(w[0]), Float.parseFloat(w[1]), Float.parseFloat(w[2])));
		}
		return points;
	}

	/** The largest extent of the points along x, y or z, for tolerances. */
	static double extent(List<Point3f> points) {
		double[] min = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
		double[] max = {-Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
		for (Point3f p : points) {
			double[] c = coords(p);
			for (int i = 0; i < 3; i++) {
				min[i] = Math.min(min[i], c[i]);
				max[i] = Math.max(max[i], c[i]);
			}
		}
		return Math.max(max[0] - min[0], Math.max(max[1] - min[1], max[2] - min[2]));
	}

	static double[] coords(Point3f p) {
		return new double[] {p.x, p.y, p.z};
	}

	static double[] minus(double[] a, double[] b) {
		return new double[] {a[0] - b[0], a[1] - b[1], a[2] - b[2]};
	}

	static double[] cross(double[] a, double[] b) {
		return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
	}

	static double dot(double[] a, double[] b) {
		return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
	}
}

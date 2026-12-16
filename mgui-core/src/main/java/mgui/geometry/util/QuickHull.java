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

import java.math.BigDecimal;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.jogamp.vecmath.Point3f;

import mgui.geometry.Mesh3D;
import mgui.geometry.mesh.MeshFunctionException;
import mgui.interfaces.ProgressUpdater;

/**
 * The convex hull of a set of 3D points, by the QuickHull algorithm: C. B. Barber, D. P. Dobkin
 * and H. Huhdanpaa, "The Quickhull algorithm for convex hulls", <i>ACM Transactions on
 * Mathematical Software</i> 22(4), 469&ndash;483, 1996.
 *
 * <p>It starts from a tetrahedron of four extreme points. Each point outside the hull is kept
 * with every face it lies above. While any are left, it takes a face, finds the point farthest
 * above it, deletes the faces that point can see, and joins the point to the edge of that
 * region (the horizon) with new faces. The points of the deleted faces go with the new faces
 * they lie above; a point above a new face always lay above a deleted one. Points left inside
 * are dropped.
 *
 * <p>The result is exact for the points it is given:
 * <ul>
 * <li>Whether a point is above, on or below a face's plane is decided exactly. Double
 *     arithmetic decides when its error can't change the sign; otherwise the same expression
 *     is evaluated exactly with {@link BigDecimal}, as in J. R. Shewchuk's adaptive predicates.
 *     A point exactly on a face is never taken for one outside it.
 * <li>Every point added to the hull is an extreme point. A point is chosen as the farthest
 *     above a face among <em>all</em> points above it, which are the ones kept with it,
 *     comparing exactly, and ties go to the largest in (x, y, z) order. Such a point can't lie
 *     between others: one of those would be as far or farther. So the hull's
 *     vertices are exactly the extreme points: points on a face or an edge, and repeated
 *     points, never become vertices, and no triangle is degenerate.
 * </ul>
 *
 * <p>Faces that lie in one plane, such as a cube's, are left as triangles in that plane.
 * Each triangle (A, B, C) is ordered so that its normal, (B - A) x (C - A), points outward.
 */
final class QuickHull {

	/** The points, once each: x, y, z of point i at 3i. */
	private final double[] xyz;
	/** The points as given, once each, for the result. */
	private final List<Point3f> points;

	/** Every face made, deleted ones included: removing them as they go would take time that
	 *  grows with the square of the hull's size. */
	private final List<Face> faces = new ArrayList<>();
	/** For each point, how many faces keep it; points kept by none are inside, or vertices. */
	private int[] keptBy;
	/** How many points are kept by some face. */
	private int outsideCount;
	/** Marks for gathering each point once: point p is marked when mark[p] == stamp. */
	private int[] mark;
	private int stamp;

	private QuickHull(List<Point3f> input) {
		// Repeated points count once.
		Map<Point3f, Integer> unique = new LinkedHashMap<>();
		for (Point3f p : input) {
			unique.putIfAbsent(p, unique.size());
		}
		points = new ArrayList<>(unique.keySet());
		xyz = new double[3 * points.size()];
		for (int i = 0; i < points.size(); i++) {
			Point3f p = points.get(i);
			xyz[3 * i] = p.x;
			xyz[3 * i + 1] = p.y;
			xyz[3 * i + 2] = p.z;
		}
	}

	/**
	 * Returns the convex hull of {@code input}, or {@code null} if {@code progress} is cancelled.
	 *
	 * @param input the points; repeated points count once
	 * @param progress optional: it is told how many points are left, and checked for cancelling
	 * @throws MeshFunctionException if the points have no 3D hull: fewer than four distinct
	 *         points, or all on one plane or line
	 */
	static Mesh3D build(List<Point3f> input, ProgressUpdater progress) throws MeshFunctionException {
		return new QuickHull(input).run(progress);
	}

	private Mesh3D run(ProgressUpdater progress) throws MeshFunctionException {
		int n = points.size();
		if (n < 4) {
			throw new MeshFunctionException("Convex hull: needs at least four distinct points, not on one plane.");
		}
		int[] simplex = initialSimplex();
		makeSimplex(simplex);

		// Each other point goes with every face it is above; the rest are inside.
		keptBy = new int[n];
		mark = new int[n];
		boolean[] inSimplex = new boolean[n];
		for (int v : simplex) inSimplex[v] = true;
		for (int p = 0; p < n; p++) {
			if (!inSimplex[p]) assign(p, faces);
		}

		if (progress != null) {
			progress.setMinimum(0);
			progress.setMaximum(outsideCount);
			progress.update(0);
		}
		int total = outsideCount;

		ArrayDeque<Face> pending = new ArrayDeque<>(faces);
		while (!pending.isEmpty()) {
			if (progress != null) {
				if (progress.isCancelled()) return null;
				progress.update(total - outsideCount);
			}
			Face face = pending.poll();
			if (!face.alive || face.outside.isEmpty()) continue;
			int eye = farthestAbove(face);
			List<Face> created = addPoint(eye, face);
			pending.addAll(created);
		}
		return toMesh();
	}

	// ---------------------------------------------------------------- faces

	/** A triangle of the hull, with its vertices in outward order and its three neighbours. */
	private static final class Face {
		final int[] v = new int[3];
		/** neighbour[i] is across the edge from v[i] to v[(i + 1) % 3]. */
		final Face[] neighbour = new Face[3];
		/** Points above this face that are kept with it. */
		final IntList outside = new IntList();
		boolean alive = true;
		boolean visible;

		Face(int a, int b, int c) {
			v[0] = a;
			v[1] = b;
			v[2] = c;
		}

		/** The index i of the edge from a to b, or -1. */
		int edge(int a, int b) {
			for (int i = 0; i < 3; i++) {
				if (v[i] == a && v[(i + 1) % 3] == b) return i;
			}
			return -1;
		}
	}

	/** Four extreme points that don't lie on one plane. */
	private int[] initialSimplex() throws MeshFunctionException {
		int n = points.size();
		// The smallest and the largest point in (x, y, z) order are extreme, and differ.
		int p0 = 0, p1 = 0;
		for (int i = 1; i < n; i++) {
			if (lexCompare(i, p0) < 0) p0 = i;
			if (lexCompare(i, p1) > 0) p1 = i;
		}
		// A third: the point farthest along a direction across the line p0-p1, either way.
		double[] u = {x(p1) - x(p0), y(p1) - y(p0), z(p1) - z(p0)};
		double[] d1 = anyPerpendicular(u);
		double[] d2 = cross(u, d1);
		int p2 = -1;
		for (double[] d : new double[][] {d1, d2, neg(d1), neg(d2)}) {
			int c = farthestAlong(d);
			if (!collinear(p0, p1, c)) {
				p2 = c;
				break;
			}
		}
		if (p2 < 0) {
			throw new MeshFunctionException("Convex hull: the points lie on one line, so they have no 3D hull.");
		}
		// A fourth: the point farthest above or below the plane of the first three.
		int above = farthestFromPlane(p0, p1, p2, 1);
		if (above >= 0) return new int[] {p0, p1, p2, above};
		int below = farthestFromPlane(p0, p1, p2, -1);
		if (below >= 0) return new int[] {p0, p1, p2, below};
		throw new MeshFunctionException("Convex hull: the points lie on one plane, so they have no 3D hull.");
	}

	/** The four outward faces of the tetrahedron, linked to each other. */
	private void makeSimplex(int[] s) {
		int[][] tri = {{s[0], s[1], s[2]}, {s[0], s[1], s[3]}, {s[1], s[2], s[3]}, {s[2], s[0], s[3]}};
		int[] opposite = {s[3], s[2], s[0], s[1]};
		for (int i = 0; i < 4; i++) {
			int[] t = tri[i];
			// Turn each face so that the fourth vertex lies below it.
			Face f = orient(t[0], t[1], t[2], opposite[i]) > 0 ? new Face(t[0], t[2], t[1]) : new Face(t[0], t[1], t[2]);
			faces.add(f);
		}
		for (Face f : faces) {
			for (int i = 0; i < 3; i++) {
				int a = f.v[i], b = f.v[(i + 1) % 3];
				for (Face g : faces) {
					if (g != f && g.edge(b, a) >= 0) f.neighbour[i] = g;
				}
			}
		}
	}

	/** Keeps point p with every face in the list that it lies above. */
	private void assign(int p, List<Face> candidates) {
		for (Face f : candidates) {
			if (orient(f.v[0], f.v[1], f.v[2], p) > 0) {
				f.outside.add(p);
				if (keptBy[p]++ == 0) outsideCount++;
			}
		}
	}

	/**
	 * The point farthest above {@code face}, among all points above it, which are the ones kept
	 * with it; ties go to the largest in (x, y, z) order. Such a point is always an extreme point
	 * (see the class description).
	 */
	private int farthestAbove(Face face) {
		int a = face.v[0], b = face.v[1], c = face.v[2];
		int best = -1;
		for (int k = 0; k < face.outside.size; k++) {
			int p = face.outside.data[k];
			if (best < 0) {
				best = p;
				continue;
			}
			// Compare heights above the face: the sign of ((b - a) x (c - a)) . (p - best).
			int s = sign(det(a, b, c, best, p));
			if (s > 0 || (s == 0 && lexCompare(p, best) > 0)) best = p;
		}
		return best;
	}

	/**
	 * Adds the extreme point {@code eye}, which lies above {@code start}: deletes the faces it
	 * can see, and joins it to the horizon with new faces. Returns the new faces.
	 */
	private List<Face> addPoint(int eye, Face start) throws MeshFunctionException {
		// The faces eye lies strictly above form one connected region.
		List<Face> visible = new ArrayList<>();
		ArrayDeque<Face> stack = new ArrayDeque<>();
		start.visible = true;
		stack.push(start);
		while (!stack.isEmpty()) {
			Face f = stack.pop();
			visible.add(f);
			for (Face g : f.neighbour) {
				if (!g.visible && orient(g.v[0], g.v[1], g.v[2], eye) > 0) {
					g.visible = true;
					stack.push(g);
				}
			}
		}

		// The horizon: edges between a visible face and one that isn't, in the visible face's order.
		List<Face> created = new ArrayList<>();
		Map<Integer, Face> byStart = new HashMap<>();
		for (Face f : visible) {
			for (int i = 0; i < 3; i++) {
				Face g = f.neighbour[i];
				if (g.visible) continue;
				int a = f.v[i], b = f.v[(i + 1) % 3];
				Face h = new Face(a, b, eye);
				// h's edge a-b borders g.
				h.neighbour[0] = g;
				g.neighbour[g.edge(b, a)] = h;
				if (byStart.put(a, h) != null) {
					throw new MeshFunctionException("Convex hull: the horizon crosses itself (internal error).");
				}
				created.add(h);
			}
		}
		// Each new face's edge b-eye borders the new face that starts at b.
		for (Face h : created) {
			Face next = byStart.get(h.v[1]);
			if (next == null) {
				throw new MeshFunctionException("Convex hull: the horizon isn't closed (internal error).");
			}
			h.neighbour[1] = next;
			next.neighbour[2] = h;
		}

		// The points kept with the deleted faces go with the new faces they lie above; those
		// above none of them, and not kept by another face, are inside now.
		stamp++;
		IntList moving = new IntList();
		for (Face f : visible) {
			f.alive = false;
			for (int k = 0; k < f.outside.size; k++) {
				int p = f.outside.data[k];
				if (--keptBy[p] == 0) outsideCount--;
				if (p != eye && mark[p] != stamp) {
					mark[p] = stamp;
					moving.add(p);
				}
			}
			f.outside.clear();
		}
		faces.addAll(created);
		for (int k = 0; k < moving.size; k++) {
			assign(moving.data[k], created);
		}
		return created;
	}

	/** The hull's faces and the vertices they use, in the order first used. */
	private Mesh3D toMesh() {
		Mesh3D mesh = new Mesh3D();
		Map<Integer, Integer> index = new HashMap<>();
		ArrayList<Mesh3D.MeshFace3D> result = new ArrayList<>();
		for (Face f : faces) {
			if (!f.alive) continue;
			int[] w = new int[3];
			for (int i = 0; i < 3; i++) {
				Integer k = index.get(f.v[i]);
				if (k == null) {
					k = index.size();
					index.put(f.v[i], k);
					mesh.addVertex(new Point3f(points.get(f.v[i])));
				}
				w[i] = k;
			}
			result.add(new Mesh3D.MeshFace3D(w[0], w[1], w[2]));
		}
		mesh.addFaces(result);
		return mesh;
	}

	// ---------------------------------------------------------------- choosing points

	/** The point farthest along direction d; ties go to the largest in (x, y, z) order. */
	private int farthestAlong(double[] d) {
		int best = 0;
		for (int p = 1; p < points.size(); p++) {
			int s = sign(dotDifference(d, p, best));
			if (s > 0 || (s == 0 && lexCompare(p, best) > 0)) best = p;
		}
		return best;
	}

	/**
	 * The point farthest above (side 1) or below (side -1) the plane through a, b and c, with the
	 * normal (b - a) x (c - a); ties go to the largest in (x, y, z) order. -1 if none is off it.
	 */
	private int farthestFromPlane(int a, int b, int c, int side) {
		int best = -1;
		for (int p = 0; p < points.size(); p++) {
			if (side * orient(a, b, c, p) <= 0) continue;
			if (best < 0) {
				best = p;
				continue;
			}
			int s = side * sign(det(a, b, c, best, p));
			if (s > 0 || (s == 0 && lexCompare(p, best) > 0)) best = p;
		}
		return best;
	}

	/** Whether c lies on the line through a and b, decided exactly. */
	private boolean collinear(int a, int b, int c) {
		// c is on the line if (b - a) x (c - a) = 0: test it against three independent directions.
		return orientWith(a, b, c, new double[] {1, 0, 0}) == 0
				&& orientWith(a, b, c, new double[] {0, 1, 0}) == 0
				&& orientWith(a, b, c, new double[] {0, 0, 1}) == 0;
	}

	private int lexCompare(int p, int q) {
		for (int k = 0; k < 3; k++) {
			int c = Double.compare(xyz[3 * p + k], xyz[3 * q + k]);
			if (c != 0) return c;
		}
		return 0;
	}

	private double x(int p) { return xyz[3 * p]; }
	private double y(int p) { return xyz[3 * p + 1]; }
	private double z(int p) { return xyz[3 * p + 2]; }

	// ---------------------------------------------------------------- exact signs

	/** The sign of ((b - a) x (c - a)) . (p - a): positive when p lies above the face (a, b, c). */
	private int orient(int a, int b, int c, int p) {
		return sign(det(a, b, c, a, p));
	}

	/** The sign of ((b - a) x (c - a)) . d, for a direction d. */
	private int orientWith(int a, int b, int c, double[] d) {
		double[] u = diff(b, a), v = diff(c, a);
		double[] cr = cross(u, v);
		double det = cr[0] * d[0] + cr[1] * d[1] + cr[2] * d[2];
		double bound = ERROR * permanent(u, v, d);
		if (Math.abs(det) > bound) return det > 0 ? 1 : -1;
		BigDecimal[] U = exactDiff(b, a), V = exactDiff(c, a);
		BigDecimal[] D = {new BigDecimal(d[0]), new BigDecimal(d[1]), new BigDecimal(d[2])};
		return exactDet(U, V, D).signum();
	}

	/**
	 * Returns ((b - a) x (c - a)) . (q - p), or, when double arithmetic can't be trusted with
	 * its sign, a value with the exact sign (+1, -1 or 0).
	 */
	private double det(int a, int b, int c, int p, int q) {
		double[] u = diff(b, a), v = diff(c, a), w = diff(q, p);
		double[] cr = cross(u, v);
		double det = cr[0] * w[0] + cr[1] * w[1] + cr[2] * w[2];
		double bound = ERROR * permanent(u, v, w);
		if (Math.abs(det) > bound) return det;
		return exactDet(exactDiff(b, a), exactDiff(c, a), exactDiff(q, p)).signum();
	}

	/** d . (p - q), or, when double arithmetic can't be trusted with its sign, the exact sign. */
	private double dotDifference(double[] d, int p, int q) {
		double[] w = diff(p, q);
		double dot = d[0] * w[0] + d[1] * w[1] + d[2] * w[2];
		double bound = ERROR * (Math.abs(d[0] * w[0]) + Math.abs(d[1] * w[1]) + Math.abs(d[2] * w[2]));
		if (Math.abs(dot) > bound) return dot;
		BigDecimal[] W = exactDiff(p, q);
		return new BigDecimal(d[0]).multiply(W[0]).add(new BigDecimal(d[1]).multiply(W[1]))
				.add(new BigDecimal(d[2]).multiply(W[2])).signum();
	}

	/**
	 * A bound on the rounding error of the double evaluations above, relative to their
	 * permanent. Each is a few differences, products and sums, each off by at most half a unit
	 * in the last place (2^-53); Shewchuk's bound for the same expression is about 7 of those.
	 * This is generous, and the exact evaluation settles everything inside it.
	 */
	private static final double ERROR = 64 * Math.ulp(1.0);

	/** The determinant's terms, with their signs dropped: what its rounding error scales with. */
	private static double permanent(double[] u, double[] v, double[] w) {
		return Math.abs(w[0]) * (Math.abs(u[1] * v[2]) + Math.abs(u[2] * v[1]))
				+ Math.abs(w[1]) * (Math.abs(u[2] * v[0]) + Math.abs(u[0] * v[2]))
				+ Math.abs(w[2]) * (Math.abs(u[0] * v[1]) + Math.abs(u[1] * v[0]));
	}

	private static BigDecimal exactDet(BigDecimal[] u, BigDecimal[] v, BigDecimal[] w) {
		BigDecimal cx = u[1].multiply(v[2]).subtract(u[2].multiply(v[1]));
		BigDecimal cy = u[2].multiply(v[0]).subtract(u[0].multiply(v[2]));
		BigDecimal cz = u[0].multiply(v[1]).subtract(u[1].multiply(v[0]));
		return cx.multiply(w[0]).add(cy.multiply(w[1])).add(cz.multiply(w[2]));
	}

	private double[] diff(int p, int q) {
		return new double[] {x(p) - x(q), y(p) - y(q), z(p) - z(q)};
	}

	private BigDecimal[] exactDiff(int p, int q) {
		BigDecimal[] r = new BigDecimal[3];
		for (int k = 0; k < 3; k++) {
			r[k] = new BigDecimal(xyz[3 * p + k]).subtract(new BigDecimal(xyz[3 * q + k]));
		}
		return r;
	}

	private static int sign(double d) {
		return d > 0 ? 1 : d < 0 ? -1 : 0;
	}

	private static double[] cross(double[] u, double[] v) {
		return new double[] {u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0]};
	}

	private static double[] neg(double[] u) {
		return new double[] {-u[0], -u[1], -u[2]};
	}

	/** A direction perpendicular to u (u isn't zero). */
	private static double[] anyPerpendicular(double[] u) {
		double ax = Math.abs(u[0]), ay = Math.abs(u[1]), az = Math.abs(u[2]);
		double[] axis = ax <= ay && ax <= az ? new double[] {1, 0, 0} : ay <= az ? new double[] {0, 1, 0} : new double[] {0, 0, 1};
		return cross(u, axis);
	}

	/** A growable list of ints. */
	private static final class IntList {
		int[] data = new int[4];
		int size;

		void add(int value) {
			if (size == data.length) data = java.util.Arrays.copyOf(data, 2 * size);
			data[size++] = value;
		}

		boolean isEmpty() {
			return size == 0;
		}

		void clear() {
			data = new int[4];
			size = 0;
		}
	}
}

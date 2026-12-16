/*
* Copyright (C) 2020 Andrew Reid and the ModelGUI Project <http://www.modelgui.org>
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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.jogamp.vecmath.Point3f;

import mgui.geometry.Mesh3D;
import mgui.geometry.mesh.MeshFunctionException;
import mgui.interfaces.ProgressUpdater;
import mgui.interfaces.Utility;

/**
 * Convex hulls of 3D points.
 *
 * <p>Since 2026 every method name gives the same hull, computed by {@link QuickHull}. The names
 * stay because the menus and saved settings use them. Until then, ModelGUI used a convex-hull
 * demonstration by Tim Lambert (University of New South Wales, 1998), whose licence didn't
 * cover distribution, and three of whose four methods gave wrong hulls.
 */
public class ConvexHullFunctions extends Utility {

	/**
	 * The method names accepted, in lower case. "Maven", the menus' default, named Joseph
	 * O'Rourke's hull code, which ModelGUI once had.
	 */
	public static final List<String> METHODS = List.of("maven", "quickhull", "giftwrap", "divide & conquer", "incremental");

	/*********************************
	 * Returns the convex hull of {@code nodes}: a closed triangle mesh whose vertices are the
	 * extreme points among them, each once, with each face's normal, (B - A) x (C - A),
	 * pointing outward. Faces that lie in one plane are left as triangles in that plane.
	 * 
	 * @param nodes the points; repeated points count once
	 * @param method one of {@link #METHODS}, in any case; all give the same hull
	 * @param progress optional: shows how many points are left, and can cancel
	 * @return the hull, or {@code null} if it was cancelled
	 * @throws MeshFunctionException if the method isn't known, or the points have no 3D hull:
	 *         fewer than four distinct points, or all on one plane or line
	 */
	public static Mesh3D getConvexHull(ArrayList<Point3f> nodes, String method, ProgressUpdater progress) throws MeshFunctionException{
		
		if (method == null || !METHODS.contains(method.toLowerCase(Locale.ROOT)))
			throw new MeshFunctionException("ConvexHullFunctions: Invalid method '" + method + "'.");
		
		return QuickHull.build(nodes, progress);
		
	}
	
}

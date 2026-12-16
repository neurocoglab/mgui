/*
* Based on Tim Lambert's convex hull applet, written at the University of New
* South Wales in 1998 <http://www.cse.unsw.edu.au/~lambert/java/3d/hull.html>.
* His notes said: "You can copy the code and modify it for your own purposes
* if you want, just let me know if you do." They don't mention distributing
* it; see THIRD-PARTY.md, question 1.
* 
* Changes Copyright (C) 2020 Andrew Reid and the ModelGUI Project
* <http://www.modelgui.org>. This file is part of ModelGUI[core] (mgui-core).
* 
* ModelGUI's changes are free software: you can redistribute them and/or
* modify them under the terms of the GNU General Public License as published
* by the Free Software Foundation, either version 3 of the License, or (at
* your option) any later version. They are distributed in the hope that they
* will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty
* of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
* Public License for more details <http://www.gnu.org/licenses/>.
*/

package au.edu.unsw.cse;
/** A 3d triangle with a list of associated points */

public class Triangle3dPlus extends Triangle3d {
  /* the points associated with this. inside() is true for each point in here */

  Object3dList pts;

  public Triangle3dPlus(Point3d a, Point3d b, Point3d c, int frameNo){
    super(a,b,c,frameNo);
    pts = new Object3dList(10);
  }

  /** try to add a point to association list.  Return true if succesful */
  public boolean add(Point3dObject3d p) {
    if (inside(p)) {
      pts.addElement(p);
      return true;
    } else {
      return false;
    }
  }
    
  /* set frameno that this tri was selected for processing */
  @Override
public void select(int n){
    super.select(n);
    extreme().select(n);
  }
    
  /** return list of points associated with this triangle */
  public Object3dList getPoints() {
    return pts;
  }

  /** return point farthest from support plane of this triangle */
  public Point3dObject3d extreme() {
    Point3dObject3d res = null;
    double maxd = Double.MIN_VALUE;
    for (int i = 0; i < pts.size(); i++) {
      double d = h.normal.dot((Point3d)pts.elementAt(i));
      if ( d > maxd){
	res = (Point3dObject3d)pts.elementAt(i);
	maxd = d;
      }
    }
    return res;
  }


  /** Should we show the points associated with this triangle ? */
  boolean shouldShowPts(View3d v) {
    return firstFrame==v.getFrameNo() || selectFrameNo==v.getFrameNo();
  }

  /** render the triangle, given a 3D view */
  @Override
public void render(View3d v){
    if (shouldShowPts(v)) {
      if (v.frontFace(h.normal,tri[0])) {
	super.render(v);
	pts.render(v);
      } else {
	pts.render(v);
	super.render(v);
      }
    } else {
      super.render(v);
    }
  }

  @Override
public int getColorIndex(View3d v,int col) {
    return (selectFrameNo==v.getFrameNo()) ? selectColor : super.getColorIndex(v,col);
  }				

  /* hack hack hack */
  @Override
public double depthBias(View3d v) {
    if (shouldShowPts(v)) {
      return 2*super.depthBias(v);
    } else {
      return super.depthBias(v);
    }
  }


}
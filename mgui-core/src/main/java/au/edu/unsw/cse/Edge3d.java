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
import java.awt.Color;
import java.awt.Point;

public class Edge3d extends Object3dAdaptor {
  Point3d start,end; //end points
  
  public Edge3d(Point3d start, Point3d end) {
    this.start = start;
    this.end = end;
    centre = start;
  }

  public Edge3d(Point3d start, Point3d end, int frameNo) {
    this(start,end);
    this.firstFrame = frameNo;
  }
  
  /** render the edge, given a 3D view */
  @Override
public void render(View3d v){
    Point s, e;
    s = v.toPoint(start);
    e = v.toPoint(end);
    Color c = v.getColor(getColorIndex(v,-1));
    if (c != null){
      v.g.setColor(c);
      v.g.drawLine(s.x,s.y,e.x,e.y);
    }
  }
  
  @Override
public boolean equals(Object o) {
    if (o instanceof Edge3d) {
      Edge3d e = (Edge3d) o;
      return (start == e.end && end == e.start) ||
	(end == e.end && start == e.start);
    } else {
      return false;
    }
  }

  public boolean inside (Point3d x){
    HalfSpace h = new HalfSpace(start,end);
    return h.inside(x);
  }

  @Override
public String toString(){
    return"("+start+","+end+")";
  }


}
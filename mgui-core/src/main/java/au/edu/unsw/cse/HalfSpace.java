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
public class HalfSpace {

  /*final*/ Point3d normal ; // normal to boundary plane
  /*final*/ double d; // eqn of half space is normal.x - d > 0
  
  /** Create a half space
   */
  public HalfSpace(Point3d a,Point3d b,Point3d c){
    normal = b.subtract(a).cross(c.subtract(a)).normalize();
    d = normal.dot(a);
  }

  /** Create a half space parallel to z axis
   */
  public HalfSpace(Point3d a,Point3d b){
    normal = b.subtract(a).cross(Point3d.k).normalize();
    d = normal.dot(a);
  }

  public boolean inside (Point3d x){
    return normal.dot(x) > d;
  }

  /** z coordinate of intersection of a vertical line through p and boundary plane */
  public double zint(Point3d p){
    return (d - normal.x()*p.x() - normal.y()*p.y()) / normal.z();
  }

}







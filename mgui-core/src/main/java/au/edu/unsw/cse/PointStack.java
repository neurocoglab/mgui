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
import java.util.Vector;
/** This class stores the points that still need to be processed.
  It is not really a stack at all, but its use in 2d is analogous to the use
  of EdgeStack in 3d
  */
public class PointStack {
  private Vector starts; // unmatched start points
  private Vector ends; // unmatched end points
  	
  public PointStack() {
    starts = new Vector();
    ends = new Vector();
  }
  	
  public boolean isEmpty(){
    return starts.isEmpty();
  }

  public void put(Point3d start, Point3d end) {
    if (!ends.removeElement(start)){
      starts.addElement(start);
    }
    if (start==end || !starts.removeElement(end)){
      ends.addElement(end);
    }
  }

  public Point3d getStart(){
    Point3d p = (Point3d)starts.lastElement();
    starts.removeAllElements();
    return p;
  }

  public Point3d getEnd(){
    Point3d p = (Point3d)ends.lastElement();
    ends.removeAllElements();
    return p;
  }



}
  			
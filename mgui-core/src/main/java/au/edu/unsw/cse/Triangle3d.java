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

public class Triangle3d extends Object3dAdaptor{

  public Point3d[] tri ;
  int col;
  HalfSpace h;
  static int backFaceColor; //colour for back faces
   
  /** Create a triangle with given colour
   */
  public Triangle3d(Point3d[] tri,int col){
    this.tri = tri;
    this.col = col;
    computeHalfSpace();
  }
  
  public Triangle3d(Point3d a, Point3d b, Point3d c, int frameNo){
    tri = new Point3d[3];
    tri[0] = a; tri[1] = b; tri[2] = c;
    col = -1;
    this.firstFrame = frameNo;
    computeHalfSpace();
  }

  private void computeHalfSpace() {
    h = new HalfSpace(tri[0],tri[1],tri[2]);
    centre = tri[0].add(tri[1]).add(tri[2]).scale(1.0/3.0);
  }

  /** render the triangle, given a 3D view */
  @Override
public void render(View3d v){
    int[] ix = new int[3]; // tri in
    int[] iy = new int[3]; // screen space
      
    // first transform corners to screen space
    Point p;
    for (int i = 0; i < tri.length; i++){
      p = v.toPoint(tri[i]);
      ix[i] = p.x;
      iy[i] = p.y;
    }
    Color c = v.shade(getColorIndex(v,col),backFaceColor,h.normal,tri[0]);
    if (c != null) {
      v.g.setColor(c);
      v.g.fillPolygon(ix,iy,3);
    }
    v.g.setColor(Color.black);
    v.g.drawPolygon(ix,iy,3);
    v.g.drawLine(ix[2],iy[2],ix[0],iy[0]);
  }

  public boolean inside (Point3d x){
    return h.inside(x);
  }
  
  @Override
public double depthBias(View3d v) {
    if (v.frontFace(h.normal,tri[0])) {
      return FRONTBIAS;
    } else {
      return BACKBIAS;
    }
  }

  /** compute new position of tri
   */
  @Override
public void transform(Matrix3D T){
    T.transform(tri);
    centre = tri[0].add(tri[1]).add(tri[2]).scale(1.0/3.0);
  }

  @Override
public String toString(){
    return"("+tri[0]+","+tri[1]+","+tri[2]+") "+firstFrame+ " "+lastFrame;
  }


}
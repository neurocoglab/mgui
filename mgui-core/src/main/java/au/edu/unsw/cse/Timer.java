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
import java.util.Enumeration;
import java.util.Vector;

public class Timer {

int count =0;
long starttime;
String name;
long cumtime=0;

static Vector timers = new Vector();

public Timer(String s){
  name = s;
  timers.addElement(this);
}

public static void printall(){
  Enumeration e = timers.elements();
  while (e.hasMoreElements()) {
    System.out.println(e.nextElement());
  }
}

public void start() {
  starttime = System.currentTimeMillis();
}

public void stop() {
   cumtime += System.currentTimeMillis() - starttime;
   count++;
}

@Override
public String toString() {
  if (count > 0) {
    String ret = (name + " " + count + " " + cumtime / (double) count);
    count = 0;
    cumtime = 0;
    return ret;
  } else {
    return name;
  }
}
}
/*
* Copyright (C) 2027 Andrew Reid and the ModelGUI Project <http://www.modelgui.org>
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

package mgui.geometry.volume;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.apache.commons.math3.analysis.interpolation.TricubicSplineInterpolatingFunction;
import org.apache.commons.math3.stat.regression.SimpleRegression;
import org.junit.jupiter.api.Test;

import mgui.stats.StatFunctions;

/**
 * Pins the results of the Commons Math code ModelGUI uses: the tricubic spline that resamples
 * volumes ({@link TricubicSplineInterpolaterUpdater}) and the linear regression in
 * {@link StatFunctions}.
 *
 * <p>A characterisation test, written before upgrading Commons Math (2-22): the expected values,
 * as hexadecimal {@code double}s, are what Commons Math 3.2 gives. The comparisons allow no
 * difference at all.
 */
class TricubicSplineCharacterisationTest {

	private static double f(double x, double y, double z) {
		return Math.sin(x) * Math.cos(0.7 * y) + 0.1 * z * z - 0.05 * x * y * z;
	}

	/** The spline's values at points between the grid's, as hexadecimal text. */
	static List<String> splineValues() {
		double[] xs = {0, 1, 2, 3.5, 4, 5};
		double[] ys = {-1, 0, 1.5, 2, 3};
		double[] zs = {0, 0.5, 1, 2, 2.5};
		double[][][] values = new double[xs.length][ys.length][zs.length];
		for (int i = 0; i < xs.length; i++)
			for (int j = 0; j < ys.length; j++)
				for (int k = 0; k < zs.length; k++)
					values[i][j][k] = f(xs[i], ys[j], zs[k]);

		TricubicSplineInterpolatingFunction spline =
				new TricubicSplineInterpolaterUpdater().interpolate(xs, ys, zs, values, null);

		double[][] points = {{0.5, -0.5, 0.25}, {1.7, 1.2, 0.9}, {3.1, 2.4, 1.6}, {4.6, 0.2, 2.2},
				{2.0, 1.5, 1.0}, {0.01, 2.99, 2.49}};
		List<String> out = new ArrayList<>();
		for (double[] p : points)
			out.add(Double.toHexString(spline.value(p[0], p[1], p[2])));
		return out;
	}

	@Test
	void tricubicSpline() {
		assertEquals(List.of("0x1.ca1af0547266bp-2", "0x1.32b57ac5327fcp-1", "-0x1.63660bf3bace8p-2",
				"-0x1.0a0dde121255ap-1", "0x1.9c19402951044p-2", "0x1.36e27d640598p-1"), splineValues());
	}

	@Test
	void regression() {
		ArrayList<Double> x = new ArrayList<>(), y = new ArrayList<>();
		for (int i = 0; i < 50; i++) {
			x.add(i * 0.3);
			y.add(2.0 + 1.5 * i * 0.3 + Math.sin(i));
		}
		SimpleRegression r = StatFunctions.getRegression(x, y);
		assertEquals(List.of("0x1.7c91438d17099p0", "0x1.0d0858196e9aep1", "0x1.fcf3c614189cap-1", "0x1.814e9b24673e3p-6"), List.of(Double.toHexString(r.getSlope()), Double.toHexString(r.getIntercept()),
				Double.toHexString(r.getR()), Double.toHexString(r.getSlopeStdErr())));
	}
}

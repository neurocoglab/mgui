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

package mgui.models.dynamic.ode;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.opensourcephysics.numerics.ODE;
import org.opensourcephysics.numerics.ODESolver;
import org.opensourcephysics.numerics.RK4;

/**
 * Pins the results of Open Source Physics' {@code RK4} solver, which the dynamic models use,
 * to the bit.
 *
 * <p>The expected values come from the OSP jar ModelGUI shipped until 2026 (built 2009-07-17).
 * The OSP source files that replaced it give the same results, so the results stay as they were
 * (1.2-12). Hexadecimal literals state each {@code double} exactly; the comparisons allow no
 * difference at all.
 *
 * <p>The rates use {@link StrictMath}, which gives the same bits on every processor. Java's
 * arithmetic does too, but {@link Math#sin} may differ in the last bit: on x86 it gave one value
 * of {@link #stateThatChangesLength} one bit lower than Apple Silicon did (1.5-3). The old jar
 * and the source files agree with either.
 */
class RK4CharacterisationTest {

	/** The Lorenz system, plus time. Chaotic, so any change in the arithmetic shows. */
	static final class Lorenz implements ODE {
		final double[] state = {1.0, 1.0, 1.0, 0.0};

		@Override
		public double[] getState() {
			return state;
		}

		@Override
		public void getRate(double[] s, double[] rate) {
			rate[0] = 10.0 * (s[1] - s[0]);
			rate[1] = s[0] * (28.0 - s[2]) - s[1];
			rate[2] = s[0] * s[1] - 8.0 / 3.0 * s[2];
			rate[3] = 1.0;
		}
	}

	/** Independent equations, for a state that starts undefined and then changes length. */
	static final class Decay implements ODE {
		double[] state;

		@Override
		public double[] getState() {
			return state;
		}

		@Override
		public void getRate(double[] s, double[] rate) {
			for (int i = 0; i < s.length; i++)
				rate[i] = -0.5 * (i + 1) * s[i] + StrictMath.sin(s[i]);
		}
	}

	private static void steps(ODESolver solver, int n) {
		for (int i = 0; i < n; i++)
			solver.step();
	}

	@Test
	void lorenz() {
		Lorenz ode = new Lorenz();
		RK4 solver = new RK4(ode);
		assertEquals(0.1, solver.getStepSize(), 0);

		solver.initialize(0.01);
		steps(solver, 1000);
		assertArrayEquals(new double[] {-0x1.39c7cb5f39234p2, -0x1.df27fb9271841p1, 0x1.8b11f70aade0bp4,
				0x1.3ffffffffffa1p3}, ode.getState(), 0);
		steps(solver, 4000);
		assertArrayEquals(new double[] {-0x1.d4978946d7d61p1, -0x1.158fb0bc9f8efp2, 0x1.3cf2684419543p4,
				0x1.8ffffffffff3ep5}, ode.getState(), 0);

		solver.setStepSize(0.003);
		steps(solver, 700);
		assertArrayEquals(new double[] {-0x1.1830dbd85e0a7p-3, 0x1.4aa25be72da65p0, 0x1.52bbde0538p4,
				0x1.a0ccccccccc16p5}, ode.getState(), 0);
	}

	@Test
	void stateThatChangesLength() {
		Decay ode = new Decay();
		RK4 solver = new RK4(ode);
		assertEquals(0.1, solver.step(), 0, "With no state, a step does nothing.");

		ode.state = new double[] {1, 2};
		steps(solver, 10);
		assertArrayEquals(new double[] {0x1.54e57eef86c5ep0, 0x1.5bd2de53cdef8p0}, ode.state, 0);

		ode.state = new double[] {1, 2, 3, 4, 5};
		steps(solver, 10);
		assertArrayEquals(new double[] {0x1.54e57eef86c5ep0, 0x1.5bd2de53cdef8p0, 0x1.2398682dcd339p0,
				0x1.c9681ddd90f12p-1, 0x1.5a8498bc4ae64p-1}, ode.state, 0);

		solver.initialize(0.25);
		steps(solver, 10);
		assertArrayEquals(new double[] {0x1.caeec70fdaf02p0, 0x1.bc2d003336ea8p-1, 0x1.1bf80b4128471p-2,
				0x1.1aa4cb18ef84ep-4, 0x1.fd5b08572a66ep-7}, ode.state, 0);
		assertEquals(0.25, solver.getStepSize(), 0);
	}
}

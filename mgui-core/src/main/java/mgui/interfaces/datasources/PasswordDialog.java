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

package mgui.interfaces.datasources;

import java.awt.GraphicsEnvironment;
import java.lang.reflect.InvocationTargetException;

import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;
import javax.swing.event.AncestorEvent;
import javax.swing.event.AncestorListener;

import mgui.datasources.SessionCredentialStore;
import mgui.interfaces.InterfaceSession;
import mgui.interfaces.logs.LoggingType;

/***************************************************
 * Asks the user for a database password, in a dialog.
 *
 * @since 2.0
 */
public class PasswordDialog implements SessionCredentialStore.PasswordPrompt {

	@Override
	public char[] askPassword(final String url, final String login){
		if (GraphicsEnvironment.isHeadless()){
			InterfaceSession.log("PasswordDialog: no display to ask for the password of '" + login +
								 "' at " + url + ".", LoggingType.Errors);
			return null;
			}
		if (SwingUtilities.isEventDispatchThread())
			return showDialog(url, login);

		// Swing dialogs belong on the event dispatch thread
		final char[][] answer = new char[1][];
		try{
			SwingUtilities.invokeAndWait(() -> answer[0] = showDialog(url, login));
		}catch (InterruptedException ex){
			Thread.currentThread().interrupt();
			return null;
		}catch (InvocationTargetException ex){
			InterfaceSession.handleException(ex);
			return null;
			}
		return answer[0];
	}

	private static char[] showDialog(String url, String login){
		JPasswordField field = new JPasswordField(20);
		// Put the cursor in the field when the dialog opens
		field.addAncestorListener(new AncestorListener(){
			public void ancestorAdded(AncestorEvent e){
				field.requestFocusInWindow();
				}
			public void ancestorRemoved(AncestorEvent e){}
			public void ancestorMoved(AncestorEvent e){}
		});

		Object[] message = {"Password for '" + login + "' at " + url + ":", field};
		int answer = JOptionPane.showConfirmDialog(InterfaceSession.getSessionFrame(),
												   message,
												   "Database Password",
												   JOptionPane.OK_CANCEL_OPTION,
												   JOptionPane.PLAIN_MESSAGE);
		if (answer != JOptionPane.OK_OPTION) return null;
		return field.getPassword();
	}

}

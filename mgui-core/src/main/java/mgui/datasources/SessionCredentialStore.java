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

package mgui.datasources;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/***************************************************
 * Keeps database passwords in memory until the program exits. When it doesn't know a
 * password, it asks for it through a {@link PasswordPrompt}, and remembers the answer.
 *
 * <p>Nothing is written to disk. See {@code docs/security.md}.
 *
 * @since 2.0
 */
public class SessionCredentialStore implements CredentialStore {

	/***************************************************
	 * Asks the user for a password. The user interface provides one, so that this class
	 * needs no user interface itself.
	 */
	public interface PasswordPrompt {

		/***************************************************
		 * Asks for the password of {@code login} at {@code url}.
		 *
		 * @return The password, possibly empty; or {@code null} if the user cancelled
		 */
		public char[] askPassword(String url, String login);

	}

	private final Map<String, char[]> passwords = new ConcurrentHashMap<String, char[]>();
	private final PasswordPrompt prompt;

	/***************************************************
	 * Creates a store that asks through {@code prompt}, or never asks if it is {@code null}.
	 *
	 * @param prompt
	 */
	public SessionCredentialStore(PasswordPrompt prompt){
		this.prompt = prompt;
	}

	@Override
	public char[] getPassword(String url, String login){
		char[] password = passwords.get(getKey(url, login));
		if (password != null) return password.clone();
		if (prompt == null) return null;
		// Not under a lock: the prompt may wait for the user
		password = prompt.askPassword(url, login);
		if (password == null) return null;
		setPassword(url, login, password);
		return password;
	}

	@Override
	public void setPassword(String url, String login, char[] password){
		char[] old = passwords.put(getKey(url, login), password.clone());
		if (old != null) Arrays.fill(old, '\0');
	}

	@Override
	public void forgetPassword(String url, String login){
		char[] old = passwords.remove(getKey(url, login));
		if (old != null) Arrays.fill(old, '\0');
	}

	private static String getKey(String url, String login){
		// A line break can't occur in either, so the key is unambiguous
		return login + "\n" + url;
	}

}

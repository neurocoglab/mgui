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

/***************************************************
 * Where ModelGUI keeps the passwords of database logins. A password is identified by the
 * JDBC URL of the database and the login.
 *
 * <p>Passwords are never written to data-source files, driver files or workspaces: a store
 * holds them. {@link SessionCredentialStore} keeps them in memory until the program exits.
 * See {@code docs/security.md}.
 *
 * @since 2.0
 */
public interface CredentialStore {

	/***************************************************
	 * Returns the password for {@code login} at {@code url}. If the store doesn't know it, it
	 * may ask the user for it.
	 *
	 * @param url The JDBC URL of the database
	 * @param login The login
	 * @return A copy of the password, which the caller may wipe; or {@code null} if no password
	 * 		   was given
	 */
	public char[] getPassword(String url, String login);

	/***************************************************
	 * Remembers {@code password} for {@code login} at {@code url}. The store keeps its own copy.
	 *
	 * @param url The JDBC URL of the database
	 * @param login The login
	 * @param password The password
	 */
	public void setPassword(String url, String login, char[] password);

	/***************************************************
	 * Forgets the password for {@code login} at {@code url}, if the store knows it; for
	 * instance, after the database has refused it.
	 *
	 * @param url The JDBC URL of the database
	 * @param login The login
	 */
	public void forgetPassword(String url, String login);

}

/*
* Copyright (C) 2026 Andrew Reid and the ModelGUI Project <http://www.modelgui.org>
*
* This file is part of ModelGUI[neuro] (mgui-neuro).
*
* ModelGUI[neuro] is free software: you can redistribute it and/or modify
* it under the terms of the GNU General Public License as published by
* the Free Software Foundation, either version 3 of the License, or
* (at your option) any later version.
*
* ModelGUI[neuro] is distributed in the hope that it will be useful,
* but WITHOUT ANY WARRANTY; without even the implied warranty of
* MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
* GNU General Public License for more details.
*
* You should have received a copy of the GNU General Public License
* along with ModelGUI[neuro]. If not, see <http://www.gnu.org/licenses/>.
*/

package mgui.io.foreign.minc;

import java.io.Closeable;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/***************************************************
 * The groups, datasets and attributes of a MINC file, as {@link MincVolumeMetadata} reads them.
 *
 * <p>Until 2.0, ModelGUI read MINC files with HDF Java ({@code ncsa.hdf.object}) and its native
 * libraries. This class presents a file the way HDF Java did, so that the metadata class reads
 * every file as before:
 * <ul>
 * <li>A group lists its members in name order (HDF5) or in file order (netCDF), and a member
 *     that is neither a group nor a dataset as a plain {@link Node}.
 * <li>An attribute's value is always a one-dimensional array. Strings come as {@code String[]},
 *     and an unsigned integer comes in the signed type of the same size, with the same bits.
 * <li>A dataset reads the hyperslab that its start, selected and stride arrays describe. The
 *     caller changes those arrays in place. A scalar is one value in one dimension.
 * </ul>
 *
 * <p>{@link MincHdf5File} reads MINC 2.0 (HDF5) with jHDF, and {@link MincNetcdfFile} reads
 * MINC 1.0 (netCDF classic). Both are pure Java.
 *
 * @since 2.0
 */
abstract class MincFile implements Closeable {

	private final File file;

	protected MincFile(File file){
		this.file = file;
	}

	/***************************************************
	 * Opens a MINC 2.0 file, which is HDF5.
	 *
	 * @throws IOException If the file can't be read, or isn't HDF5
	 */
	static MincFile openMinc2(File file) throws IOException {
		return new MincHdf5File(file);
	}

	/***************************************************
	 * Opens a MINC 1.0 file, which is netCDF in its classic format.
	 *
	 * @throws IOException If the file can't be read, or isn't netCDF classic
	 */
	static MincFile openMinc1(File file) throws IOException {
		return new MincNetcdfFile(file);
	}

	File getAbsoluteFile(){
		return file.getAbsoluteFile();
	}

	/** The root group, named "/". */
	abstract Group getRoot();

	/** Closes the file. Closing it again does nothing. */
	@Override
	public abstract void close();

	/***************************************************
	 * Trims a fixed-length string as HDF Java did: at the first NUL after its first character,
	 * then the characters up to and including space at its end.
	 */
	static String trimFixedString(String s){
		int nul = s.indexOf('\0');
		if (nul > 0) s = s.substring(0, nul);
		int end = s.length();
		while (end > 0 && s.charAt(end - 1) <= ' ') end--;
		return s.substring(0, end);
	}

	/***************************************************
	 * A member of a group.
	 */
	static class Node {

		private final String name;
		private final String full_name;

		/** @param parent The group it belongs to, or {@code null} for the root */
		Node(Group parent, String name){
			this.name = name;
			if (parent == null)
				full_name = "/";
			else if (parent.getFullName().equals("/"))
				full_name = "/" + name;
			else
				full_name = parent.getFullName() + "/" + name;
		}

		String getName(){
			return name;
		}

		/** The path from the root, such as "/minc-2.0/image". */
		String getFullName(){
			return full_name;
		}

	}

	/***************************************************
	 * A group: a node holding other nodes.
	 */
	abstract static class Group extends Node {

		private List<Node> members;

		Group(Group parent, String name){
			super(parent, name);
		}

		/** The members, the same objects on every call. */
		List<Node> getMemberList(){
			if (members == null)
				members = Collections.unmodifiableList(listMembers());
			return members;
		}

		protected abstract List<Node> listMembers();

	}

	/***************************************************
	 * A dataset (HDF5) or variable (netCDF): an array of values with attributes.
	 */
	abstract static class Dataset extends Node {

		private final long[] dims;
		private final long[] start_dims;
		private final long[] selected_dims;
		private final long[] stride;
		private final int[] selected_index = {0, 1, 2};
		private Object data;

		Dataset(Group parent, String name, long[] dims){
			super(parent, name);
			this.dims = dims.length == 0 ? new long[]{1} : dims.clone();
			int rank = this.dims.length;
			start_dims = new long[rank];
			stride = new long[rank];
			Arrays.fill(stride, 1);
			// HDF Java's first selection: the first two dimensions in full, and the first
			// value of any others
			selected_dims = new long[rank];
			Arrays.fill(selected_dims, 1);
			selected_dims[0] = this.dims[0];
			if (rank > 1) selected_dims[1] = this.dims[1];
		}

		/** The size of each dimension, slowest first. */
		long[] getDims(){
			return dims.clone();
		}

		/** The name of each dimension, for netCDF; {@code null} for HDF5, as in HDF Java. */
		abstract String[] getDimNames();

		abstract Datatype getDatatype();

		abstract List<Attribute> getMetadata();

		/** Where the selection starts in each dimension. Change it in place. */
		long[] getStartDims(){
			return start_dims;
		}

		/** How many values the selection has in each dimension. Change it in place. */
		long[] getSelectedDims(){
			return selected_dims;
		}

		/** The step in each dimension. Change it in place; only 1 can be read. */
		long[] getStride(){
			return stride;
		}

		/** Which dimensions HDF Java's viewer showed. Reading ignores it. */
		int[] getSelectedIndex(){
			return selected_index;
		}

		/***************************************************
		 * Reads the selection and returns it, without keeping it.
		 */
		Object read() throws IOException {
			return readSelection();
		}

		/***************************************************
		 * Returns the selection, read on the first call after {@link #clearData()}: a
		 * one-dimensional array of the dataset's type, last dimension fastest.
		 */
		Object getData() throws IOException {
			if (data == null)
				data = readSelection();
			return data;
		}

		void clearData(){
			data = null;
		}

		private Object readSelection() throws IOException {
			for (int i = 0; i < dims.length; i++){
				if (stride[i] != 1)
					throw new IOException("Can't read '" + getFullName() + "' with a stride other than 1.");
				if (start_dims[i] < 0 || selected_dims[i] < 1 || start_dims[i] > dims[i] - selected_dims[i])
					throw new IOException("The selection " + Arrays.toString(start_dims) + " + " +
										  Arrays.toString(selected_dims) + " lies outside '" + getFullName() +
										  "', whose size is " + Arrays.toString(dims) + ".");
				}
			return readHyperslab(start_dims.clone(), selected_dims.clone(), dims.clone());
		}

		/***************************************************
		 * Reads a hyperslab, which has been checked to lie inside the dataset.
		 *
		 * @param start Where it starts in each dimension
		 * @param count How many values it has in each dimension
		 * @param shape The size of each dimension: a scalar has one dimension of size 1
		 * @return A one-dimensional array of the dataset's type, last dimension fastest
		 */
		protected abstract Object readHyperslab(long[] start, long[] count, long[] shape) throws IOException;

	}

	/***************************************************
	 * An attribute: a name and a value.
	 */
	static final class Attribute {

		private final String name;
		private final Datatype type;
		private final Supplier<Object> reader;
		private Object value;
		private boolean is_read;

		/** @param reader Gives the value when it is first asked for */
		Attribute(String name, Datatype type, Supplier<Object> reader){
			this.name = name;
			this.type = type;
			this.reader = reader;
		}

		String getName(){
			return name;
		}

		Datatype getType(){
			return type;
		}

		/** The value: a one-dimensional array of the attribute's type. */
		Object getValue(){
			if (!is_read){
				value = reader.get();
				is_read = true;
				}
			return value;
		}

	}

	/***************************************************
	 * The type of a dataset's or attribute's values, in HDF Java's terms.
	 */
	static final class Datatype {

		/** HDF Java's class for a type it didn't know. Neither reader gives it. */
		static final int CLASS_NO_CLASS = -1;
		static final int CLASS_INTEGER = 0;
		static final int CLASS_FLOAT = 1;
		/** netCDF's character type. */
		static final int CLASS_CHAR = 2;
		static final int CLASS_STRING = 3;
		/** Any other type: compound, enumerated, array, reference, and so on. */
		static final int CLASS_OTHER = 99;

		static final int SIGN_NONE = 0;
		static final int SIGN_2 = 1;

		private final int datatype_class;
		private final int size;
		private final int sign;
		private final String description;

		/** @param size The size of one value in bytes */
		Datatype(int datatype_class, int size, int sign, String description){
			this.datatype_class = datatype_class;
			this.size = size;
			this.sign = sign;
			this.description = description;
		}

		int getDatatypeClass(){
			return datatype_class;
		}

		int getDatatypeSize(){
			return size;
		}

		/** {@link #SIGN_NONE} for an unsigned integer; otherwise {@link #SIGN_2}. */
		int getDatatypeSign(){
			return sign;
		}

		String getDatatypeDescription(){
			return description;
		}

	}

}

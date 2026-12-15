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

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Array;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import io.jhdf.HdfFile;
import io.jhdf.api.Link;
import io.jhdf.api.dataset.ChunkedDataset;
import io.jhdf.object.datatype.DataType;
import io.jhdf.object.datatype.FixedPoint;
import io.jhdf.object.datatype.FloatingPoint;
import io.jhdf.object.datatype.StringData;
import io.jhdf.object.datatype.VariableLength;

/***************************************************
 * Reads a MINC 2.0 file, which is HDF5, with jHDF: a pure-Java HDF5 reader. See
 * {@link MincFile} for how it presents the file.
 *
 * <p>jHDF gives an unsigned integer in the next larger signed type: an 8- or 16-bit one as
 * {@code int}, and a 32-bit one as {@code long}. This class gives it back in the signed type of
 * its own size, holding the same bits, as HDF Java did; {@link MincVolumeMetadata} masks it.
 *
 * @since 2.0
 */
final class MincHdf5File extends MincFile {

	/** The most values a dataset keeps in its block; see {@link Hdf5Dataset#readFromBlock}. */
	private static final long MAX_BLOCK_VALUES = 1L << 26;

	private final HdfFile hdf_file;
	private final Group root;
	private final List<Hdf5Dataset> datasets = new ArrayList<Hdf5Dataset>();

	MincHdf5File(File file) throws IOException {
		super(file);
		try{
			hdf_file = new HdfFile(file.toPath());
		}catch (RuntimeException ex){
			// jHDF's exceptions are unchecked
			throw new IOException("Can't read '" + file.getAbsolutePath() + "' as HDF5.", ex);
			}
		root = new Hdf5Group(null, "/", hdf_file);
	}

	@Override
	Group getRoot(){
		return root;
	}

	/** Closes the file, and lets its datasets' blocks go. */
	@Override
	public void close(){
		for (Hdf5Dataset dataset : datasets)
			dataset.block = null;
		hdf_file.close();
	}

	private final class Hdf5Group extends Group {

		private final io.jhdf.api.Group group;

		Hdf5Group(Group parent, String name, io.jhdf.api.Group group){
			super(parent, name);
			this.group = group;
		}

		@Override
		protected List<Node> listMembers(){
			// HDF Java listed members in name order
			Map<String, io.jhdf.api.Node> children = group.getChildren();
			List<String> names = new ArrayList<String>(children.keySet());
			Collections.sort(names);
			List<Node> members = new ArrayList<Node>(names.size());
			for (String name : names)
				members.add(member(name, children.get(name)));
			return members;
		}

		private Node member(String name, io.jhdf.api.Node node){
			try{
				if (node.isLink())
					node = ((Link)node).getTarget();
			}catch (RuntimeException ex){
				// A link to nothing
				return new Node(this, name);
				}
			if (node instanceof io.jhdf.api.Group)
				return new Hdf5Group(this, name, (io.jhdf.api.Group)node);
			if (node instanceof io.jhdf.api.Dataset)
				return new Hdf5Dataset(this, name, (io.jhdf.api.Dataset)node);
			return new Node(this, name);
		}

	}

	private final class Hdf5Dataset extends Dataset {

		private final io.jhdf.api.Dataset dataset;
		/** Whole slices along the first dimension, kept from the last read; or {@code null}. */
		private Object block;
		/** The first slice in the block. */
		private long block_start;

		Hdf5Dataset(Group parent, String name, io.jhdf.api.Dataset dataset){
			super(parent, name, dataset.getDimensionsAsLong());
			this.dataset = dataset;
			datasets.add(this);
		}

		@Override
		String[] getDimNames(){
			return null;
		}

		@Override
		Datatype getDatatype(){
			return datatypeOf(dataset.getDataType());
		}

		@Override
		List<Attribute> getMetadata(){
			return attributesOf(dataset);
		}

		@Override
		protected Object readHyperslab(long[] start, long[] count, long[] shape) throws IOException {
			try{
				if (dataset.isScalar()){
					Object flat = Array.newInstance(dataset.getDataType().getJavaType(), 1);
					Array.set(flat, 0, dataset.getData());
					return toHdfJava(flat, dataset.getDataType());
					}
				Object slab = readFromBlock(start, count, shape);
				if (slab != null) return slab;
				int[] int_count = new int[count.length];
				for (int i = 0; i < count.length; i++)
					int_count[i] = Math.toIntExact(count[i]);
				return toHdfJava(dataset.getDataFlat(start, int_count), dataset.getDataType());
			}catch (RuntimeException ex){
				throw new IOException("Can't read '" + getFullName() + "'.", ex);
				}
		}

		/***************************************************
		 * Reads whole slices along the first dimension of a chunked dataset, through a block:
		 * the slices of the chunks they lie in, kept for the next read. MincVolumeMetadata reads
		 * a volume one slice at a time; read directly, each chunk would be decompressed once for
		 * every slice in it.
		 *
		 * @return The slices; or {@code null} if the selection isn't whole slices that lie in
		 *         one block, or the block would be too large
		 */
		private Object readFromBlock(long[] start, long[] count, long[] shape){
			if (!(dataset instanceof ChunkedDataset) || shape.length < 2) return null;
			long slice = 1;
			for (int i = 1; i < shape.length; i++){
				if (start[i] != 0 || count[i] != shape[i]) return null;
				slice *= shape[i];
				}
			long chunk = ((ChunkedDataset)dataset).getChunkDimensions()[0];
			long first = start[0] / chunk * chunk;
			long slices = Math.min(chunk, shape[0] - first);
			if (start[0] + count[0] > first + slices || slices * slice > MAX_BLOCK_VALUES) return null;

			if (block == null || block_start != first){
				block = null;
				long[] offset = new long[shape.length];
				int[] size = new int[shape.length];
				offset[0] = first;
				size[0] = (int)slices;
				for (int i = 1; i < shape.length; i++)
					size[i] = (int)shape[i];
				block = toHdfJava(dataset.getDataFlat(offset, size), dataset.getDataType());
				block_start = first;
				}
			Object slab = Array.newInstance(block.getClass().getComponentType(), (int)(count[0] * slice));
			System.arraycopy(block, (int)((start[0] - first) * slice), slab, 0, Array.getLength(slab));
			return slab;
		}

	}

	private static List<Attribute> attributesOf(io.jhdf.api.Node node){
		List<Attribute> attributes = new ArrayList<Attribute>();
		for (io.jhdf.api.Attribute attribute : node.getAttributes().values())
			attributes.add(new Attribute(attribute.getName(),
										 datatypeOf(attribute.getDataType()),
										 () -> valueOf(attribute)));
		return attributes;
	}

	private static Object valueOf(io.jhdf.api.Attribute attribute){
		if (attribute.isEmpty()) return null;
		Object data = attribute.getData();
		// The type's Java class is primitive; the attribute's own is boxed
		Object flat = Array.newInstance(attribute.getDataType().getJavaType(), Math.toIntExact(attribute.getSize()));
		if (attribute.isScalar())
			Array.set(flat, 0, data);
		else
			flatten(data, flat, 0);
		return toHdfJava(flat, attribute.getDataType());
	}

	/** Copies a Java array of any rank into a one-dimensional one; returns the next position. */
	private static int flatten(Object array, Object flat, int position){
		int length = Array.getLength(array);
		if (array.getClass().getComponentType().isArray()){
			for (int i = 0; i < length; i++)
				position = flatten(Array.get(array, i), flat, position);
			return position;
			}
		System.arraycopy(array, 0, flat, position, length);
		return position + length;
	}

	/***************************************************
	 * Converts a one-dimensional array from jHDF to what HDF Java gave: unsigned integers in the
	 * signed type of their own size, and fixed-length strings trimmed.
	 */
	private static Object toHdfJava(Object flat, DataType type){
		if (type instanceof FixedPoint && !((FixedPoint)type).isSigned()){
			int n = Array.getLength(flat);
			switch (type.getSize()){
				case 1:
					byte[] bytes = new byte[n];
					for (int i = 0; i < n; i++) bytes[i] = (byte)((int[])flat)[i];
					return bytes;
				case 2:
					short[] shorts = new short[n];
					for (int i = 0; i < n; i++) shorts[i] = (short)((int[])flat)[i];
					return shorts;
				case 4:
					int[] ints = new int[n];
					for (int i = 0; i < n; i++) ints[i] = (int)((long[])flat)[i];
					return ints;
				case 8:
					long[] longs = new long[n];
					for (int i = 0; i < n; i++) longs[i] = ((BigInteger[])flat)[i].longValue();
					return longs;
				}
			}
		if (type instanceof StringData){
			String[] strings = (String[])flat;
			for (int i = 0; i < strings.length; i++)
				strings[i] = trimFixedString(strings[i]);
			}
		return flat;
	}

	private static Datatype datatypeOf(DataType type){
		int size = type.getSize();
		if (type instanceof FixedPoint){
			boolean signed = ((FixedPoint)type).isSigned();
			return new Datatype(Datatype.CLASS_INTEGER, size, signed ? Datatype.SIGN_2 : Datatype.SIGN_NONE,
								(signed ? "" : "unsigned ") + (size * 8) + "-bit integer");
			}
		if (type instanceof FloatingPoint)
			return new Datatype(Datatype.CLASS_FLOAT, size, Datatype.SIGN_2, (size * 8) + "-bit floating-point");
		if (type instanceof StringData)
			return new Datatype(Datatype.CLASS_STRING, size, Datatype.SIGN_2, "string, fixed length " + size);
		if (type instanceof VariableLength && ((VariableLength)type).isVariableLengthString())
			return new Datatype(Datatype.CLASS_STRING, size, Datatype.SIGN_2, "string, variable length");
		return new Datatype(Datatype.CLASS_OTHER, size, Datatype.SIGN_2,
							"HDF5 type class " + type.getDataClass() + " (" + type.getClass().getSimpleName() + ")");
	}

}

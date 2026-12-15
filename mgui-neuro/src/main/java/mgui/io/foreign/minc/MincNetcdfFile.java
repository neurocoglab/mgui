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

import java.io.EOFException;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/***************************************************
 * Reads a MINC 1.0 file, which is netCDF in its classic format. See {@link MincFile} for how it
 * presents the file: the root group holds every variable, in file order, as a dataset.
 *
 * <p>Until 2.0, ModelGUI read these files with the HDF4 library, which reads netCDF classic
 * files too. Like it, this class reads only the classic format, whose files start with
 * "CDF" and the byte 1; not the 64-bit offset or 64-bit data formats (2 and 5).
 *
 * <p>The format is described in the netCDF documentation, under "File Format
 * Specifications". In short: a header names the dimensions, the attributes and the
 * variables, with each variable's type, shape and offset; then come the values, big-endian.
 * A record variable's first dimension is the unlimited one: its values come one record at a
 * time, interleaved with those of the other record variables.
 *
 * <p>The file may come from anywhere. Every size and offset in the header is checked against
 * the file's length before anything is allocated or read.
 *
 * <p>The file is open only while it is read: while the header is read, and while a variable's
 * values are. So a variable can still be read after {@link #close()}, as HDF Java's could.
 * {@link MincVolumeMetadata} relies on that: when it reads a MINC 1.0 volume, it reads it
 * through the variable it found when it first opened the file, which it has closed since.
 *
 * @since 2.0
 */
final class MincNetcdfFile extends MincFile {

	private static final int NC_DIMENSION = 0x0A;
	private static final int NC_VARIABLE = 0x0B;
	private static final int NC_ATTRIBUTE = 0x0C;

	private static final int NC_BYTE = 1;
	private static final int NC_CHAR = 2;
	private static final int NC_SHORT = 3;
	private static final int NC_INT = 4;
	private static final int NC_FLOAT = 5;
	private static final int NC_DOUBLE = 6;

	/** The most bytes one hyperslab reads at once; a larger one is read run by run. */
	private static final long MAX_SPAN = 64L << 20;

	private final Group root;

	/** The number of records, which is the length of the unlimited dimension. */
	private int numrecs;
	/** The bytes from one record of a record variable to the next. */
	private long recsize;

	MincNetcdfFile(File file) throws IOException {
		super(file);
		try (FileChannel channel = FileChannel.open(file.toPath(), StandardOpenOption.READ)){
			root = readHeader(new Header(channel));
			}
	}

	@Override
	Group getRoot(){
		return root;
	}

	/** Does nothing: the file is open only while it is read. */
	@Override
	public void close(){
	}

	/***************************************************
	 * Reads the header. Throws an exception if it isn't netCDF classic or doesn't fit the file.
	 */
	private Group readHeader(Header header) throws IOException {
		byte[] magic = header.readBytes(4);
		if (magic[0] != 'C' || magic[1] != 'D' || magic[2] != 'F' || magic[3] != 1)
			throw new IOException("Not a netCDF classic file.");
		numrecs = header.readInt();
		if (numrecs < 0)
			throw new IOException("A netCDF file being written (streaming) can't be read.");

		// Dimensions
		List<String> dim_names = new ArrayList<String>();
		List<Integer> dim_lengths = new ArrayList<Integer>();
		int n = header.readListLength(NC_DIMENSION, 8);
		for (int i = 0; i < n; i++){
			dim_names.add(header.readName());
			int dim_length = header.readInt();
			if (dim_length < 0)
				throw new IOException("Dimension '" + dim_names.get(i) + "' has a negative length.");
			dim_lengths.add(dim_length);
			}

		// Global attributes: MINC doesn't use them
		header.readAttributes();

		// Variables
		NetcdfGroup group = new NetcdfGroup();
		n = header.readListLength(NC_VARIABLE, 24);
		for (int i = 0; i < n; i++){
			String name = header.readName();
			int rank = header.readCount(4);
			long[] shape = new long[rank];
			String[] names = new String[rank];
			boolean is_record = false;
			for (int j = 0; j < rank; j++){
				int dim_id = header.readInt();
				if (dim_id < 0 || dim_id >= dim_lengths.size())
					throw new IOException("Variable '" + name + "' names dimension " + dim_id + ", which doesn't exist.");
				names[j] = dim_names.get(dim_id);
				shape[j] = dim_lengths.get(dim_id);
				if (shape[j] == 0){
					// The unlimited dimension: only first
					if (j > 0)
						throw new IOException("Variable '" + name + "' has the unlimited dimension after the first.");
					is_record = true;
					shape[j] = numrecs;
					}
				}
			List<Attribute> attributes = header.readAttributes();
			int type = header.readType();
			header.readInt();				// vsize: computed instead, as netCDF does
			int begin = header.readInt();
			if (begin < 0)
				throw new IOException("Variable '" + name + "' has a negative offset.");
			group.add(new NetcdfVariable(group, name, shape, names, attributes, type, begin, is_record));
			}

		// The size of a record: each record variable's values in one record, padded to 4 bytes;
		// if there is only one record variable, not padded
		List<NetcdfVariable> records = new ArrayList<NetcdfVariable>();
		for (Node node : group.getMemberList())
			if (((NetcdfVariable)node).is_record) records.add((NetcdfVariable)node);
		recsize = 0;
		for (NetcdfVariable variable : records)
			recsize = Math.addExact(recsize, padded(variable.recordBytes()));
		if (records.size() == 1)
			recsize = records.get(0).recordBytes();

		return group;
	}

	private static long padded(long bytes){
		return (bytes + 3) / 4 * 4;
	}

	private static int sizeOf(int type){
		switch (type){
			case NC_BYTE:
			case NC_CHAR:
				return 1;
			case NC_SHORT:
				return 2;
			case NC_INT:
			case NC_FLOAT:
				return 4;
			default:
				return 8;
			}
	}

	/***************************************************
	 * The type in HDF Java's terms, as its HDF4 reader gave it.
	 */
	private static Datatype datatypeOf(int type){
		switch (type){
			case NC_BYTE:
				return new Datatype(Datatype.CLASS_INTEGER, 1, Datatype.SIGN_2, "8-bit integer (netCDF byte)");
			case NC_CHAR:
				return new Datatype(Datatype.CLASS_CHAR, 1, Datatype.SIGN_2, "8-bit character (netCDF char)");
			case NC_SHORT:
				return new Datatype(Datatype.CLASS_INTEGER, 2, Datatype.SIGN_2, "16-bit integer (netCDF short)");
			case NC_INT:
				return new Datatype(Datatype.CLASS_INTEGER, 4, Datatype.SIGN_2, "32-bit integer (netCDF int)");
			case NC_FLOAT:
				return new Datatype(Datatype.CLASS_FLOAT, 4, Datatype.SIGN_2, "32-bit floating-point (netCDF float)");
			default:
				return new Datatype(Datatype.CLASS_FLOAT, 8, Datatype.SIGN_2, "64-bit floating-point (netCDF double)");
			}
	}

	/***************************************************
	 * Converts big-endian bytes to an array of the type: {@code byte[]}, {@code short[]},
	 * {@code int[]}, {@code float[]} or {@code double[]}.
	 */
	private static Object toArray(byte[] bytes, int type){
		ByteBuffer buffer = ByteBuffer.wrap(bytes);
		int n = bytes.length / sizeOf(type);
		switch (type){
			case NC_BYTE:
			case NC_CHAR:
				return bytes;
			case NC_SHORT:
				short[] shorts = new short[n];
				buffer.asShortBuffer().get(shorts);
				return shorts;
			case NC_INT:
				int[] ints = new int[n];
				buffer.asIntBuffer().get(ints);
				return ints;
			case NC_FLOAT:
				float[] floats = new float[n];
				buffer.asFloatBuffer().get(floats);
				return floats;
			default:
				double[] doubles = new double[n];
				buffer.asDoubleBuffer().get(doubles);
				return doubles;
			}
	}

	private static void readFully(FileChannel channel, long position, byte[] bytes, int offset, int count) throws IOException {
		ByteBuffer buffer = ByteBuffer.wrap(bytes, offset, count);
		while (buffer.hasRemaining()){
			int read = channel.read(buffer, position + buffer.position() - offset);
			if (read < 0)
				throw new EOFException("The file ends before the data it describes.");
			}
	}

	/***************************************************
	 * Reads the header from the start of the file.
	 */
	private static final class Header {

		private final FileChannel channel;
		private final long length;
		private long position = 0;

		Header(FileChannel channel) throws IOException {
			this.channel = channel;
			length = channel.size();
		}

		byte[] readBytes(long count) throws IOException {
			if (count < 0 || count > length - position)
				throw new IOException("The netCDF header runs past the end of the file.");
			byte[] bytes = new byte[(int)count];
			readFully(channel, position, bytes, 0, bytes.length);
			position += count;
			return bytes;
		}

		int readInt() throws IOException {
			return ByteBuffer.wrap(readBytes(4)).getInt();
		}

		/** Reads a count of items, each at least {@code min_bytes} long, that must fit the file. */
		int readCount(int min_bytes) throws IOException {
			int count = readInt();
			if (count < 0 || (long)count * min_bytes > length - position)
				throw new IOException("The netCDF header has a count (" + count + ") that doesn't fit the file.");
			return count;
		}

		/** Reads the tag and length of a list; an absent list has the tag 0 and length 0. */
		int readListLength(int tag, int min_item_bytes) throws IOException {
			int read_tag = readInt();
			int count = readCount(min_item_bytes);
			if (read_tag == 0 && count == 0) return 0;
			if (read_tag != tag)
				throw new IOException("The netCDF header has an unknown list (tag " + read_tag + ").");
			return count;
		}

		void skipPadding(long count) throws IOException {
			readBytes((4 - count % 4) % 4);
		}

		String readName() throws IOException {
			int count = readCount(1);
			byte[] bytes = readBytes(count);
			skipPadding(count);
			return new String(bytes, StandardCharsets.UTF_8);
		}

		int readType() throws IOException {
			int type = readInt();
			if (type < NC_BYTE || type > NC_DOUBLE)
				throw new IOException("The netCDF header has an unknown type (" + type + ").");
			return type;
		}

		/** Reads a list of attributes, with their values. */
		List<Attribute> readAttributes() throws IOException {
			List<Attribute> attributes = new ArrayList<Attribute>();
			int n = readListLength(NC_ATTRIBUTE, 12);
			for (int i = 0; i < n; i++){
				String name = readName();
				int type = readType();
				int count = readCount(sizeOf(type));
				byte[] bytes = readBytes((long)count * sizeOf(type));
				skipPadding(bytes.length);
				Object value;
				if (type == NC_CHAR)
					// HDF Java gave a character attribute as one string
					value = new String[]{trimFixedString(new String(bytes, StandardCharsets.UTF_8))};
				else
					value = toArray(bytes, type);
				attributes.add(new Attribute(name, datatypeOf(type), () -> value));
				}
			return attributes;
		}

	}

	private static final class NetcdfGroup extends Group {

		private final List<Node> variables = new ArrayList<Node>();

		NetcdfGroup(){
			super(null, "/");
		}

		void add(NetcdfVariable variable){
			variables.add(variable);
		}

		@Override
		protected List<Node> listMembers(){
			return variables;
		}

	}

	private final class NetcdfVariable extends Dataset {

		private final String[] dim_names;
		private final List<Attribute> attributes;
		private final int type;
		private final long begin;
		private final boolean is_record;

		NetcdfVariable(Group parent, String name, long[] shape, String[] dim_names,
					   List<Attribute> attributes, int type, long begin, boolean is_record){
			super(parent, name, shape);
			this.dim_names = dim_names;
			this.attributes = attributes;
			this.type = type;
			this.begin = begin;
			this.is_record = is_record;
		}

		@Override
		String[] getDimNames(){
			return dim_names.length == 0 ? null : dim_names.clone();
		}

		@Override
		Datatype getDatatype(){
			return datatypeOf(type);
		}

		@Override
		List<Attribute> getMetadata(){
			return attributes;
		}

		/** The bytes of one record's values, unpadded. */
		long recordBytes() throws IOException {
			long bytes = sizeOf(type);
			long[] shape = getDims();
			try{
				for (int i = 1; i < shape.length; i++)
					bytes = Math.multiplyExact(bytes, shape[i]);
			}catch (ArithmeticException ex){
				throw new IOException("Variable '" + getName() + "' is too large.");
				}
			return bytes;
		}

		/** Where a value is in the file. Throws an exception if that overflows. */
		private long offsetOf(long[] index, long[] shape){
			long offset = 0;
			long size = sizeOf(type);
			int first = is_record ? 1 : 0;
			for (int i = shape.length - 1; i >= first; i--){
				offset = Math.addExact(offset, Math.multiplyExact(index[i], size));
				size = Math.multiplyExact(size, shape[i]);
				}
			if (is_record)
				offset = Math.addExact(offset, Math.multiplyExact(index[0], recsize));
			return Math.addExact(begin, offset);
		}

		@Override
		protected Object readHyperslab(long[] start, long[] count, long[] shape) throws IOException {
			int rank = shape.length;
			int size = sizeOf(type);

			// A run is a stretch of values that lie together in the file: along the last
			// dimension, and along earlier ones while the later ones are read in full. A
			// record variable's run stays in one record.
			int run_dim = rank - 1;
			int first = is_record ? 1 : 0;
			while (run_dim > first && start[run_dim] == 0 && count[run_dim] == shape[run_dim])
				run_dim--;
			if (is_record && run_dim == 0)
				run_dim = 1;
			long run_values = run_dim < rank ? count[run_dim] : 1;
			for (int i = run_dim + 1; i < rank; i++)
				run_values *= shape[i];

			long total_bytes, first_offset, end_offset;
			long[] last = new long[rank];
			try{
				total_bytes = size;
				for (int i = 0; i < rank; i++){
					total_bytes = Math.multiplyExact(total_bytes, count[i]);
					last[i] = start[i] + count[i] - 1;
					}
				first_offset = offsetOf(start, shape);
				end_offset = Math.addExact(offsetOf(last, shape), size);
			}catch (ArithmeticException ex){
				throw new IOException("Variable '" + getName() + "' is too large to read.");
				}
			if (total_bytes > Integer.MAX_VALUE - 8)
				throw new IOException("The selection from '" + getName() + "' is too large to read at once.");

			try (FileChannel channel = FileChannel.open(getAbsoluteFile().toPath(), StandardOpenOption.READ)){
				if (end_offset > channel.size())
					throw new EOFException("The file ends before the values of '" + getName() + "'.");

				byte[] bytes = new byte[(int)total_bytes];
				int run_bytes = (int)(run_values * size);
				long span = end_offset - first_offset;
				byte[] block = null;
				if (span <= MAX_SPAN && span > run_bytes){
					// Read everything the runs lie in at once
					block = new byte[(int)span];
					readFully(channel, first_offset, block, 0, block.length);
					}

				// Step through the runs: the dimensions before run_dim, like an odometer
				long[] index = start.clone();
				int out = 0;
				while (out < bytes.length){
					long offset = offsetOf(index, shape);
					if (block != null)
						System.arraycopy(block, (int)(offset - first_offset), bytes, out, run_bytes);
					else
						readFully(channel, offset, bytes, out, run_bytes);
					out += run_bytes;
					for (int i = Math.min(run_dim, rank) - 1; i >= 0; i--){
						if (++index[i] < start[i] + count[i]) break;
						index[i] = start[i];
						}
					}
				return toArray(bytes, type);
				}
		}

	}

}

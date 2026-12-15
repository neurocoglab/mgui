package tests;

import java.io.File;
import java.lang.reflect.Array;
import java.util.Arrays;

import io.jhdf.HdfFile;
import io.jhdf.api.Attribute;
import io.jhdf.api.Dataset;
import io.jhdf.api.Group;
import io.jhdf.api.Node;

/***************************************************
 * Prints the structure of an HDF5 file, such as a MINC 2.0 volume: its groups, datasets and
 * attributes. Run by hand: {@code Hdf5Tests open <file>}.
 *
 * <p>Until 2.0 it used HDF Java, and could also print HDF4 and netCDF files ({@code open4}) and
 * write a small HDF5 file ({@code create}). It now uses jHDF, which reads HDF5 only.
 */
public class Hdf5Tests {

	public static void main(String[] args) {

		if (args[0].equals("open")){
			File file = new File(args[1]);
			open_file(file);
			return;
			}

	}

	static void open_file(File file)  {

		try (HdfFile hdf_file = new HdfFile(file.toPath())){
			System.out.println("HDF5 format detected.");

			// List node and children recursively
			print_tree("", hdf_file);

		}catch (Exception ex){
			ex.printStackTrace();
			}

	}

	private static void print_tree(String tab, Group node) throws Exception{

		System.out.println(tab + "Group: " + node.getName());
		// Attributes
		for (Attribute attr : node.getAttributes().values())
			System.out.println(tab + " -> " + attr.getName() + " = " + string_for_value(attr.getData()));

		tab = tab + "\t";
		for (Node child : node.getChildren().values()){
			if (child instanceof Group){
				print_tree(tab, (Group)child);
			}else if (child instanceof Dataset){
				Dataset ds = (Dataset)child;
				System.out.println(tab + "Dataset [" + ds.getDataType().getClass().getSimpleName() + ", " +
								   ds.getDataType().getSize() + " bytes]: " + ds.getName() +
								   " (" + Arrays.toString(ds.getDimensions()).replaceAll("[\\[\\]]", "") + ")");
				for (Attribute attr : ds.getAttributes().values())
					System.out.println(tab + " -> " + attr.getName() + " = " + string_for_value(attr.getData()));
			}else{
				System.out.println(tab + child.getType() + ": " + child.getName());
				}
			}

	}

	private static String string_for_value(Object obj){
		if (obj == null || !obj.getClass().isArray()) return String.valueOf(obj);
		StringBuilder value = new StringBuilder("[");
		for (int i = 0; i < Array.getLength(obj); i++){
			if (i > 0) value.append(", ");
			value.append(string_for_value(Array.get(obj, i)));
			}
		return value.append("]").toString();
	}

}

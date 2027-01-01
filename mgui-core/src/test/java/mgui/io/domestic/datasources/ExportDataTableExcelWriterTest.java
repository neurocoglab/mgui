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

package mgui.io.domestic.datasources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Path;
import java.sql.Date;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import mgui.datasources.DataField;
import mgui.datasources.DataRecordSet;
import mgui.datasources.DataSource;
import mgui.datasources.DataSourceException;
import mgui.datasources.DataSourceItem;

/**
 * Records what the Excel export writes, cell by cell, for both formats.
 *
 * <p>A characterisation test: the expected workbook is what the export wrote with POI 3.10.1, so
 * that upgrading POI can be shown to change nothing (2-22). It reads the files back with POI calls
 * that exist in both 3.10.1 and 5.x, so it runs unchanged before and after the upgrade.
 *
 * <p>It also records two quirks of the export, as they are: a column of SQL type {@code BOOLEAN}
 * is written as text ("True", "False"), because {@link DataField#isBoolean()} compares the type with
 * {@code DataTypes.BOOLEAN} (6), which is SQL's {@code FLOAT}; and a {@code FLOAT} column is
 * written as numbers, because being numeric is checked second.
 */
class ExportDataTableExcelWriterTest {

	private static final String[] NAMES = {"count", "mean", "ratio", "flag", "label", "day"};
	private static final int[] TYPES = {Types.INTEGER, Types.DOUBLE, Types.FLOAT, Types.BOOLEAN,
			Types.VARCHAR, Types.DATE};

	private static final Object[][] ROWS = {
			{42, 2.5, 0.1f, true, "alpha", Date.valueOf("2026-12-17")},
			{-7, -1.0e-300, 3.0f, false, "beta gamma", Date.valueOf("1999-01-31")},
			{null, 1.0 / 3.0, null, null, "", null},
			{Integer.MAX_VALUE, 1.0e300, -0.5f, true, null, Date.valueOf("2000-02-29")},
	};

	/** The workbook the export wrote with POI 3.10.1, the same for both formats. */
	private static final String EXPECTED = String.join("\n",
			"sheet Table, rows 0 to 4",
			"row 0: [0] STRING count | [1] STRING mean | [2] STRING ratio | [3] STRING flag | [4] STRING label | [5] STRING day",
			"row 1: [0] NUMERIC 42.0 | [1] NUMERIC 2.5 | [2] NUMERIC 0.10000000149011612 | [3] STRING True | [4] STRING alpha | [5] STRING 2026-12-17",
			"row 2: [0] NUMERIC -7.0 | [1] NUMERIC -1.0E-300 | [2] NUMERIC 3.0 | [3] STRING False | [4] STRING beta gamma | [5] STRING 1999-01-31",
			"row 3: [1] NUMERIC 0.3333333333333333 | [4] STRING ",
			"row 4: [0] NUMERIC 2.147483647E9 | [1] NUMERIC 1.0E300 | [2] NUMERIC -0.5 | [3] STRING True | [5] STRING 2000-02-29");

	/** A record set over fixed rows, in place of a database. */
	static final class FixedRecordSet extends DataRecordSet {
		private final List<DataField> fields = new ArrayList<>();
		private int row = 0;

		FixedRecordSet() {
			for (int i = 0; i < NAMES.length; i++)
				fields.add(new DataField(NAMES[i], TYPES[i]));
		}

		private void load() {
			if (row >= ROWS.length) return;
			try {
				for (int i = 0; i < fields.size(); i++)
					fields.get(i).setValue(ROWS[row][i]);
			} catch (DataSourceException e) {
				throw new IllegalStateException(e);
			}
		}

		@Override
		public ArrayList<DataField> getFields() {
			return new ArrayList<>(fields);
		}

		@Override
		public boolean moveFirst() {
			row = 0;
			load();
			return true;
		}

		@Override
		public boolean moveNext() {
			row++;
			load();
			return row < ROWS.length;
		}

		@Override
		public boolean EOF() {
			return row >= ROWS.length;
		}
	}

	/** A data source that hands out the fixed record set. */
	static final class FixedDataSource extends DataSource {
		FixedDataSource() {
			super("fixed");
		}

		@Override
		public DataRecordSet getRecordSet(DataSourceItem item) {
			return new FixedRecordSet();
		}
	}

	@ParameterizedTest
	@EnumSource(ExportDataTableExcelOptions.Format.class)
	void writesTheSameCells(ExportDataTableExcelOptions.Format format, @TempDir Path dir) throws Exception {
		boolean xlsx = format == ExportDataTableExcelOptions.Format.Xlsx;
		File file = dir.resolve(xlsx ? "export.xlsx" : "export.xls").toFile();

		ExportDataTableExcelOptions options = new ExportDataTableExcelOptions();
		options.data_source = new FixedDataSource();
		options.excel_format = format;
		options.sheet_name = "Table";
		options.has_header = true;

		ExportDataTableExcelWriter writer = new ExportDataTableExcelWriter();
		writer.setOptions(options);
		writer.setFile(file);
		assertTrue(writer.writeDataItem(null, null), "The export reports success.");

		try (InputStream in = new FileInputStream(file)) {
			Workbook workbook = xlsx ? new XSSFWorkbook(in) : new HSSFWorkbook(in);
			assertEquals(1, workbook.getNumberOfSheets());
			assertEquals(EXPECTED, dump(workbook.getSheetAt(0)));
		}
	}

	/** Every cell of the sheet, with its type and value, one line per row. */
	private static String dump(Sheet sheet) {
		StringBuilder b = new StringBuilder("sheet " + sheet.getSheetName() + ", rows "
				+ sheet.getFirstRowNum() + " to " + sheet.getLastRowNum());
		for (int r = sheet.getFirstRowNum(); r <= sheet.getLastRowNum(); r++) {
			Row row = sheet.getRow(r);
			b.append("\nrow ").append(r).append(":");
			if (row == null) continue;
			String sep = " ";
			for (int c = 0; c < Math.max(0, row.getLastCellNum()); c++) {
				Cell cell = row.getCell(c);
				if (cell == null) continue;
				b.append(sep).append('[').append(c).append("] ").append(describe(cell));
				sep = " | ";
			}
		}
		return b.toString();
	}

	/** A cell's type and value, read with calls that POI 3.10.1 and 5.x both have. */
	private static String describe(Cell cell) {
		String type = typeName(String.valueOf(cell.getCellType()));
		switch (type) {
			case "NUMERIC":
				return type + " " + cell.getNumericCellValue();
			case "STRING":
				return type + " " + cell.getStringCellValue();
			case "BOOLEAN":
				return type + " " + cell.getBooleanCellValue();
			default:
				return type;
		}
	}

	/** POI 3.x gives a cell's type as a number, POI 4 and later as an enum: name both alike. */
	private static String typeName(String type) {
		switch (type) {
			case "0": return "NUMERIC";
			case "1": return "STRING";
			case "2": return "FORMULA";
			case "3": return "BLANK";
			case "4": return "BOOLEAN";
			case "5": return "ERROR";
			default: return type;
		}
	}
}

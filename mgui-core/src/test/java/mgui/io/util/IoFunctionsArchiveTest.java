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

package mgui.io.util;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.zip.GZIPOutputStream;

import org.apache.commons.compress.archivers.ArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveEntry;
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream;
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream;
import org.apache.commons.compress.compressors.gzip.GzipCompressorOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The tar.gz archives that {@code .smodz} shape models are saved in, which Commons Compress writes
 * and reads, and Commons IO copies into; and the gzip decompression of binary data in shape files.
 *
 * <p>Written before upgrading both libraries (2-22), and run before and after. The archives' own
 * bytes may differ between versions, as newer versions record more of a file's attributes, so the
 * tests compare the entries and the files.
 *
 * <p>On Windows, the writer used to keep each entry's absolute path, as it removed the root folder
 * followed by "/" while Windows paths use "\"; the reader then refused the archive. Fixed in 2-24:
 * {@link #entryNamesAreRelative} and {@link #roundTrip} check it on every system.
 *
 * <p>{@code IoFunctions.compressGZipped} takes its bytes before finishing the stream, so they are
 * cut short (2-25). Only the decompression is tested here.
 */
class IoFunctionsArchiveTest {

	private static byte[] randomBytes(int n, long seed) {
		byte[] b = new byte[n];
		new Random(seed).nextBytes(b);
		return b;
	}

	/** The files of a small shape model, by their path relative to the model's folder. */
	private static Map<String, byte[]> modelFiles() {
		Map<String, byte[]> files = new TreeMap<>();
		files.put("model.xml", "<model name=\"test\"/>\n".getBytes(StandardCharsets.UTF_8));
		files.put("empty.txt", new byte[0]);
		files.put("shapes/surface.bin", randomBytes(300_000, 42));
		files.put("shapes/tiny.bin", randomBytes(513, 7));
		return files;
	}

	private static List<File> writeFiles(Path root, Map<String, byte[]> files) throws Exception {
		List<File> written = new ArrayList<>();
		for (Map.Entry<String, byte[]> e : files.entrySet()) {
			Path p = root.resolve(e.getKey());
			Files.createDirectories(p.getParent());
			Files.write(p, e.getValue());
			written.add(p.toFile());
		}
		return written;
	}

	/** Every entry of a tar.gz archive, by name, read with Commons Compress. */
	private static Map<String, byte[]> entries(File archive) throws Exception {
		Map<String, byte[]> entries = new TreeMap<>();
		try (TarArchiveInputStream tar = new TarArchiveInputStream(new GzipCompressorInputStream(Files.newInputStream(archive.toPath())))) {
			for (ArchiveEntry e = tar.getNextEntry(); e != null; e = tar.getNextEntry())
				entries.put(e.getName(), tar.readAllBytes());
		}
		return entries;
	}

	/** Writes a model the way {@code ShapeModel3DWriter} does. */
	private static Map<String, byte[]> writeArchive(Path dir) throws Exception {
		Path root = dir.resolve("model");
		List<File> files = writeFiles(root, modelFiles());
		File archive = dir.resolve("model.smodz").toFile();
		IoFunctions.gzipAndTarFiles(files, archive, root.toFile().getAbsolutePath());
		return entries(archive);
	}

	@Test
	void writerStoresEveryFile(@TempDir Path dir) throws Exception {
		Map<String, byte[]> written = writeArchive(dir);
		Map<String, byte[]> expected = modelFiles();
		assertEquals(expected.keySet(), written.keySet());
		for (String name : expected.keySet())
			assertArrayEquals(expected.get(name), written.get(name), name);
	}

	@Test
	void entryNamesAreRelative(@TempDir Path dir) throws Exception {
		for (String name : writeArchive(dir).keySet())
			assertFalse(name.startsWith("/") || name.contains("\\") || name.contains(":"),
					"'" + name + "' is a relative name, with \"/\" between folders.");
		assertEquals(modelFiles().keySet(), writeArchive(Files.createDirectories(dir.resolve("again"))).keySet());
	}

	@Test
	void roundTrip(@TempDir Path dir) throws Exception {
		// What ShapeModel3DWriter writes, ShapeModel3DLoader's call extracts.
		writeArchive(dir);
		Path out = Files.createDirectories(dir.resolve("out"));
		IoFunctions.gunzipAndTarFiles(dir.resolve("model.smodz").toFile(), out.toFile());
		for (Map.Entry<String, byte[]> e : modelFiles().entrySet())
			assertArrayEquals(e.getValue(), Files.readAllBytes(out.resolve(e.getKey())), e.getKey());
	}

	@Test
	void readerExtractsEveryFile(@TempDir Path dir) throws Exception {
		// An archive with relative names, as the writer makes them on macOS and Linux.
		Map<String, byte[]> files = modelFiles();
		File archive = dir.resolve("model.smodz").toFile();
		try (TarArchiveOutputStream tar = new TarArchiveOutputStream(new GzipCompressorOutputStream(Files.newOutputStream(archive.toPath())))) {
			for (Map.Entry<String, byte[]> e : files.entrySet()) {
				TarArchiveEntry entry = new TarArchiveEntry(e.getKey());
				entry.setSize(e.getValue().length);
				tar.putArchiveEntry(entry);
				tar.write(e.getValue());
				tar.closeArchiveEntry();
			}
			tar.finish();
		}

		Path out = Files.createDirectories(dir.resolve("out"));
		IoFunctions.gunzipAndTarFiles(archive, out.toFile());

		for (Map.Entry<String, byte[]> e : files.entrySet())
			assertArrayEquals(e.getValue(), Files.readAllBytes(out.resolve(e.getKey())), e.getKey());
	}

	@Test
	void decompressGZipped() throws Exception {
		byte[] data = randomBytes(100_000, 3);
		ByteArrayOutputStream compressed = new ByteArrayOutputStream();
		try (GZIPOutputStream gz = new GZIPOutputStream(compressed)) {
			gz.write(data);
		}
		assertArrayEquals(data, IoFunctions.decompressGZipped(compressed.toByteArray()));
	}
}

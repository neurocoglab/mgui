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
import static org.junit.jupiter.api.Assumptions.assumeTrue;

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
 * <p>Two bugs older than the revision are recorded, not fixed (2-24):
 * <ul>
 * <li>On Windows, the writer doesn't make entry names relative: it removes the root folder followed
 * by "/", but Windows paths use "\". So the entries keep their absolute paths, which the reader then
 * refuses. {@link #entryNamesAreRelative} is skipped there.
 * <li>{@code IoFunctions.compressGZipped} takes its bytes before finishing the stream, so they are
 * cut short. Only the decompression is tested here.
 * </ul>
 */
class IoFunctionsArchiveTest {

	private static final boolean WINDOWS = File.separatorChar == '\\';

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
		// On Windows the names keep the model folder's path (2-24): Compress 1.9 stores it as it is,
		// and later versions without the drive letter and with "/". Remove it in either form.
		String root = withSlashes(dir.resolve("model").toFile().getAbsolutePath()) + "/";
		Map<String, byte[]> byRelativeName = new TreeMap<>();
		for (Map.Entry<String, byte[]> e : written.entrySet()) {
			String name = withSlashes(e.getKey());
			byRelativeName.put(name.startsWith(root) ? name.substring(root.length()) : name, e.getValue());
		}

		Map<String, byte[]> expected = modelFiles();
		assertEquals(expected.keySet(), byRelativeName.keySet());
		for (String name : expected.keySet())
			assertArrayEquals(expected.get(name), byRelativeName.get(name), name);
	}

	/** A path with "/" for separators, and without a Windows drive letter or a leading "/". */
	private static String withSlashes(String path) {
		String p = path.replace('\\', '/');
		if (p.length() > 1 && p.charAt(1) == ':') p = p.substring(2);
		while (p.startsWith("/")) p = p.substring(1);
		return p;
	}

	@Test
	void entryNamesAreRelative(@TempDir Path dir) throws Exception {
		assumeTrue(!WINDOWS, "Known bug on Windows (2-24): entry names keep their absolute paths.");
		assertEquals(modelFiles().keySet(), writeArchive(dir).keySet());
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

package org.powo.harvest.common;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipOutputStream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.ExitStatus;

/**
 * @author jk
 *
 */
public class FileResourceZipper {

	/**
	 *
	 */
	private static final int BUFFER_SIZE = 1024;

	/**
	 *
	 */
	private static Logger logger = LoggerFactory.getLogger(FileResourceZipper.class);

	/**
	 * @param source The file or directory of files to write to the zip file
	 * @param target The absolute filepath for the zip file to be written
	 * @throws IOException
	 */
	public static final void zip(final String source, final String target) throws IOException, ZipException {
		File sourceFile = new File(source);
		if (!sourceFile.exists()) {
			throw new FileNotFoundException("Unable to find filesystem resource - " + source);
		}

		// Either source or array of files if the source is a directory
		String[] filenames;
		if (sourceFile.isDirectory()) {
			filenames = sourceFile.list();
			if (filenames == null) {
				throw new IOException("Unable to list files in " + source);
			}
		} else {
			filenames = new String[] { source };
		}

		try (var zipOutputStream = new ZipOutputStream(
				new BufferedOutputStream(new FileOutputStream(target), BUFFER_SIZE))) {
			byte[] buffer = new byte[BUFFER_SIZE];

			logger.debug("Attempting to add " + filenames.length + " file(s) to zip");
			for (String filename : filenames) {
				File inputFile;
				if (source.endsWith("/")) {
					inputFile = new File(source + filename);
				} else if (source.equals(filename)) {
					inputFile = new File(filename);
				} else {
					inputFile = new File(source + "/" + filename);
				}

				try (var fileIn = new FileInputStream(inputFile)) {
					zipOutputStream.putNextEntry(new ZipEntry(filename));
					int length;
					while ((length = fileIn.read(buffer)) != -1) {
						zipOutputStream.write(buffer, 0, length);
					}
				}
			}
		} catch (IOException e) {
			logger.error("Error writing " + source + " to " + target, e);
			throw e;
		}
	}

	/**
	 * @param source The directory containing the DwC/A files
	 * @param target The absolute filepath for where to write the archive
	 * @return
	 */
	public static final ExitStatus packArchive(final String source, final String target) {

		logger.info("Attempting to pack " + source + " to " + target);
		try { // to wrap things we can de-reference immediately
			File sourceDir = new File(source);
			if (!sourceDir.exists()) {
				throw new FileNotFoundException("Unable to find filesystem resource - " + source);
			}
			if (!sourceDir.isDirectory()) {
				throw new IllegalArgumentException(source + " is not a folder");
			}

			zip(source, target);
			return ExitStatus.COMPLETED;
		} catch (Exception e) {
			logger.error("Error writing " + source + " to " + target, e);
			return ExitStatus.FAILED;
		}
	}

}

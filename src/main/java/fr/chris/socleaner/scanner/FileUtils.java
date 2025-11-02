package fr.chris.socleaner.scanner;

import java.io.IOException;
import java.nio.file.Path;

public class FileUtils {

    /**
     * Strips the file extension from the given filename.
     *
     * @param filename the filename to strip the extension from
     * @return the filename without the extension
     */
    static String stripExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot > 0 ? filename.substring(0, dot) : filename;
    }

    /**
     * Returns the path to the OS temporary directory.
     *
     * @return the path to the OS temporary directory
     * @throws IOException if the java.io.tmpdir system property is not set
     */
    static Path getTmpDir() throws IOException {
        String tmpDirProp = System.getProperty("java.io.tmpdir");
        if (tmpDirProp == null || tmpDirProp.isBlank()) {
            throw new IOException("java.io.tmpdir system property is not set");
        }
        return Path.of(tmpDirProp);
    }
}

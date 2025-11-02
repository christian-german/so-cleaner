package fr.chris.socleaner.scanner;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class ZipUtils {

    /**
     * Unzips the given zip file into the given target directory.
     *
     * @param zipFile   the zip file to unzip
     * @param targetDir the target directory to unzip to
     * @throws IOException if an IO error occurs
     */
    static void unzip(Path zipFile, Path targetDir) throws IOException {
        try (ZipFile zip = new ZipFile(zipFile.toFile())) {
            zip.stream().forEach(entry -> {
                try {
                    extractEntry(zip, entry, targetDir);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
        }
    }

    /**
     * Extracts the given zip entry into the given target directory.
     *
     * @param zipFile   the zip file to extract from
     * @param zipEntry  the zip entry to extract
     * @param targetDir the target directory to extract to
     * @throws IOException if an IO error occurs
     */
    static void extractEntry(ZipFile zipFile, ZipEntry zipEntry, Path targetDir) throws IOException {

        Path resolved = targetDir.resolve(zipEntry.getName()).normalize();

        // Prevent Zip Slip
        if (!resolved.startsWith(targetDir)) {
            throw new IOException("Blocked suspicious zip entry: " + zipEntry.getName());
        }

        if (zipEntry.isDirectory()) {
            Files.createDirectories(resolved);
            return;
        }

        // Ensure parent directories exist
        if (resolved.getParent() != null) {
            Files.createDirectories(resolved.getParent());
        }

        try (InputStream in = zipFile.getInputStream(zipEntry); OutputStream out = Files.newOutputStream(resolved)) {
            in.transferTo(out);
        }
    }
}

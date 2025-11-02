package fr.chris.socleaner.scanner;

import java.io.IOException;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.ArrayList;
import java.util.stream.Stream;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.nio.charset.StandardCharsets;

import static fr.chris.socleaner.scanner.FileUtils.getTmpDir;
import static fr.chris.socleaner.scanner.FileUtils.stripExtension;
import static fr.chris.socleaner.scanner.ZipUtils.unzip;

public class Scanner {

    /**
     * Scans the given directory for a file with the ".song" extension and extracts it
     * to the OS temporary directory under a subfolder named after the song file (without extension).
     *
     * @param directory the directory to scan
     * @throws IOException if no .song file is found or extraction fails
     */
    public void scan(Path directory) throws IOException {

        if (directory == null || !Files.exists(directory) || !Files.isDirectory(directory)) {
            throw new IllegalArgumentException("directory cannot be null, must exist and be a directory: " + directory);
        }

        try (Stream<Path> pathStream = Files.walk(directory, Integer.MAX_VALUE, FileVisitOption.FOLLOW_LINKS)) {
            Path songFile = pathStream
                    .filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase().endsWith(".song"))
                    .findFirst()
                    .orElseThrow(() -> new IOException("No .song file found in: " + directory.toAbsolutePath()));

            Path extractedDir = extractSongFile(songFile);

            // Analyze extracted files: find unused media (mediaID + url) not referenced in Song/song.xml
            List<MediaRef> unused = findUnusedMedia(extractedDir);
            if (!unused.isEmpty()) {
                System.out.println("Unused media references (mediaID -> url):");
                for (MediaRef ref : unused) {
                    System.out.println(ref.mediaID() + " -> " + ref.url());
                }
            } else {
                System.out.println("No unused media references found.");
            }
        } catch (IOException e) {
            throw new IOException("Failed to scan directory for .song file: " + directory, e);
        }
    }

    /**
     * Extracts the given Studio One song (ZIP) file into the OS temporary directory.
     * The extraction folder will be named after the base name of the song file.
     *
     * @param songFile path to a .song file (which is a ZIP archive)
     * @throws IOException in case of IO errors
     */
    public Path extractSongFile(Path songFile) throws IOException {

        if (songFile == null || !Files.exists(songFile) || !Files.isRegularFile(songFile)) {
            throw new IllegalArgumentException("songFile cannot be null, must exist and be a file: " + songFile);
        }

        String baseName = stripExtension(songFile.getFileName().toString());
        Path targetDir = getTmpDir().resolve(baseName);

        // Ensure the directory exists
        if (!Files.exists(targetDir)) {
            Files.createDirectories(targetDir);
        }

        unzip(songFile, targetDir);
        return targetDir;
    }

    // --- Analysis helpers ---

    /** Simple DTO holding a mediaID and its source url. */
    static record MediaRef(String mediaID, String url) {}

    /**
     * Finds all AudioClip media entries from mediapool.xml whose mediaID is not referenced in song.xml.
     *
     * @param extractedSongDir path to the extracted song folder (the folder that contains the Song/ subfolder)
     * @return list of unused media references (mediaID + url)
     * @throws IOException on IO errors
     */
    static List<MediaRef> findUnusedMedia(Path extractedSongDir) throws IOException {
        if (extractedSongDir == null) {
            throw new IllegalArgumentException("extractedSongDir cannot be null");
        }

        Path mediaPool = extractedSongDir.resolve("Song").resolve("mediapool.xml");
        Path songXml = extractedSongDir.resolve("Song").resolve("song.xml");

        if (!Files.exists(mediaPool)) {
            throw new IOException("mediapool.xml not found at: " + mediaPool.toAbsolutePath());
        }
        if (!Files.exists(songXml)) {
            throw new IOException("song.xml not found at: " + songXml.toAbsolutePath());
        }

        String songXmlText = Files.readString(songXml, StandardCharsets.UTF_8);

        List<MediaRef> allMedia = readAudioClips(mediaPool);
        List<MediaRef> unused = new ArrayList<>();

        for (MediaRef ref : allMedia) {
            if (ref.mediaID() == null || ref.mediaID().isBlank()) {
                continue;
            }
            if (!songXmlText.contains(ref.mediaID())) {
                unused.add(ref);
            }
        }
        return unused;
    }

    private static List<MediaRef> readAudioClips(Path mediaPool) throws IOException {
        try {
            DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
            dbf.setNamespaceAware(false);
            DocumentBuilder db = dbf.newDocumentBuilder();
            Document doc = db.parse(Files.newInputStream(mediaPool));
            doc.getDocumentElement().normalize();

            NodeList audioClips = doc.getElementsByTagName("AudioClip");
            List<MediaRef> list = new ArrayList<>();
            for (int i = 0; i < audioClips.getLength(); i++) {
                Node node = audioClips.item(i);
                if (node.getNodeType() != Node.ELEMENT_NODE) continue;
                Element clip = (Element) node;
                String mediaID = clip.getAttribute("mediaID");

                String url = null;
                NodeList children = clip.getChildNodes();
                for (int c = 0; c < children.getLength(); c++) {
                    Node child = children.item(c);
                    if (child.getNodeType() == Node.ELEMENT_NODE && "Url".equals(child.getNodeName())) {
                        url = ((Element) child).getAttribute("url");
                        if (url != null && !url.isBlank()) break;
                    }
                }

                list.add(new MediaRef(mediaID, url));
            }
            return list;
        } catch (Exception e) {
            if (e instanceof IOException io) throw io;
            throw new IOException("Failed to parse mediapool.xml: " + mediaPool.toAbsolutePath(), e);
        }
    }
}

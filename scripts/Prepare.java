import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.security.MessageDigest;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

/**
 * The part that run.cmd and run.sh share: checks the port and builds the app if needed.
 * They start it with "java scripts/Prepare.java PORT" from the project folder, so it needs no compiling.
 */
public class Prepare {

    private static final Path TARGET = Path.of("target");
    private static final Path LOG = TARGET.resolve("build.log");
    /** What the jar was built from. Written after a successful build. */
    private static final Path STAMP = TARGET.resolve("run-stamp.txt");
    private static final String JARS = "volunteer-dispatch-*.jar";
    private static final List<String> SOURCES = List.of("pom.xml", ".mvn", "src/main", "data/map", "frontend");
    /** Made by tools, not source. */
    private static final List<String> SKIPPED = List.of("node_modules", "dist");

    /** Text in Maven's output, and what to tell the user when it appears. */
    private static final Map<String, String> STEPS = Map.of(
            ":resources (", "Collecting the parts",
            ":compile (", "Building the server",
            "(install-node)", "Getting Node.js, used only for this build",
            "(install-page-libraries)", "Getting the libraries for the pages",
            "(build-pages)", "Building the pages",
            ":repackage (", "Packing everything into one file");

    public static void main(String[] args) throws Exception {
        int port = readPort(args.length > 0 ? args[0] : "8080");
        if (isTaken(port)) {
            fail("Port " + port + " is already in use. The app may already be running in another window.",
                    "Close the other program, or choose another port, for example:",
                    "  Windows:       scripts\\run.cmd 8090",
                    "  Mac or Linux:  scripts/run.sh 8090");
        }
        if (Files.exists(STAMP) && Files.readString(STAMP).equals(stamp())) {
            return;
        }
        build();
        Files.writeString(STAMP, stamp());
    }

    private static int readPort(String text) {
        try {
            int port = Integer.parseInt(text.trim());
            if (port > 0 && port < 65536) {
                return port;
            }
        } catch (NumberFormatException e) {
            // Same message as for a number out of range.
        }
        fail("\"" + text + "\" is not a port. Use a number from 1 to 65535, such as 8090.");
        return 0;
    }

    /** Tries both ways, because Windows can let two programs share a port when their addresses differ. */
    private static boolean isTaken(int port) {
        for (String address : List.of("127.0.0.1", "::1")) {
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress(InetAddress.getByName(address), port), 300);
                return true;
            } catch (IOException e) {
                // Nobody answers here.
            }
        }
        try (ServerSocket socket = new ServerSocket()) {
            socket.setReuseAddress(!System.getProperty("os.name").startsWith("Windows"));
            socket.bind(new InetSocketAddress(port));
            return false;
        } catch (IOException e) {
            return true;
        }
    }

    /** Changes when a source file is added, removed or edited, or when the jar was built in another way. */
    private static String stamp() throws Exception {
        List<String> lines = new ArrayList<>();
        for (String source : SOURCES) {
            Files.walkFileTree(Path.of(source), new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path folder, BasicFileAttributes attributes) {
                    return SKIPPED.contains(folder.getFileName().toString())
                            ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                    lines.add(describe(file, attributes));
                    return FileVisitResult.CONTINUE;
                }
            });
        }
        for (Path jar : jars()) {
            lines.add(describe(jar, Files.readAttributes(jar, BasicFileAttributes.class)));
        }
        Collections.sort(lines);
        byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(String.join("\n", lines).getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(hash);
    }

    private static String describe(Path file, BasicFileAttributes attributes) {
        return file + " " + attributes.size() + " " + attributes.lastModifiedTime().toMillis();
    }

    private static List<Path> jars() throws IOException {
        List<Path> jars = new ArrayList<>();
        if (Files.isDirectory(TARGET)) {
            try (DirectoryStream<Path> found = Files.newDirectoryStream(TARGET, JARS)) {
                found.forEach(jars::add);
            }
        }
        return jars;
    }

    private static void build() throws Exception {
        System.out.println("Building the app. The first time needs the internet and can take several minutes.");
        System.out.println();
        Files.createDirectories(TARGET);
        // Leftovers of files that no longer exist would end up in the new jar.
        deleteFolder(TARGET.resolve("classes"));
        for (Path jar : jars()) {
            try {
                Files.delete(jar);
            } catch (IOException e) {
                fail("Cannot replace " + jar + ". The app is probably still running. Close it and try again.");
            }
        }

        // The same as mvnw, but certain to use the Java that was just checked.
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        ProcessBuilder maven = new ProcessBuilder(java,
                "-Dmaven.multiModuleProjectDirectory=" + Path.of("").toAbsolutePath(),
                "-classpath", Path.of(".mvn", "wrapper", "maven-wrapper.jar").toString(),
                "org.apache.maven.wrapper.MavenWrapperMain",
                "-B", "-ntp", "-Dmaven.test.skip=true", "package");
        maven.environment().put("JAVA_HOME", System.getProperty("java.home"));
        maven.redirectErrorStream(true);

        Process process = maven.start();
        process.getOutputStream().close();
        Deque<String> lastLines = new ArrayDeque<>();
        try (BufferedReader output = new BufferedReader(new InputStreamReader(process.getInputStream()));
             var log = Files.newBufferedWriter(LOG)) {
            for (String line = output.readLine(); line != null; line = output.readLine()) {
                log.write(line);
                log.newLine();
                lastLines.add(line);
                if (lastLines.size() > 40) {
                    lastLines.remove();
                }
                if (line.contains("--- ")) {
                    String text = line;
                    STEPS.forEach((part, message) -> {
                        if (text.contains(part)) {
                            System.out.println("  " + message + " ...");
                        }
                    });
                }
            }
        }
        if (process.waitFor() != 0 || jars().size() != 1) {
            lastLines.forEach(System.out::println);
            fail("The build failed. The last lines are above, and everything is in " + LOG + ".",
                    "If something could not be downloaded, check the internet connection and run this again.");
        }
        System.out.println();
    }

    private static void deleteFolder(Path folder) throws IOException {
        if (!Files.exists(folder)) {
            return;
        }
        Files.walkFileTree(folder, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path visited, IOException error) throws IOException {
                Files.delete(visited);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private static void fail(String... lines) {
        System.out.println();
        for (String line : lines) {
            System.out.println(line);
        }
        System.exit(1);
    }
}

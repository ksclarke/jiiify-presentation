
package info.freelibrary.iiif.presentation.v3;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * Tests the library the way a modular application uses it: from the module path, as a named module.
 *
 * <p>
 * This compiles a small module that requires this library, then runs it in a new JVM with only the module path. The
 * unit tests run inside this library's module, so they can't check what another module can see or reach.
 * </p>
 */
public class ModulePathIT {

    /** The java and javac option for the module path. */
    private static final String MODULE_PATH = "--module-path";

    /** The test module's name. */
    private static final String MODULE = "demo";

    /** The minter whose package the test module exports to this library. */
    private static final String EXPORTED_MINTER = "DemoMinter";

    /** The minter whose package the test module doesn't export. */
    private static final String HIDDEN_MINTER = "HiddenMinter";

    /** This library's module name. */
    private static final String LIBRARY = "info.freelibrary.iiif.presentation.v3";

    /** The test module's declaration. It doesn't require avaje-jsonb itself; it comes with this library. */
    private static final String MODULE_INFO = """
            module demo {
                requires info.freelibrary.iiif.presentation.v3;

                // The library creates minters by reflection, so their package has to be exported to it
                exports demo.minter to info.freelibrary.iiif.presentation.v3;
            }
            """;

    /** The test module's main class. */
    private static final String MAIN = """
            package demo;

            import info.freelibrary.iiif.presentation.v3.Manifest;
            import info.freelibrary.iiif.presentation.v3.id.MinterFactory;
            import info.freelibrary.iiif.presentation.v3.id.MintingException;
            import info.freelibrary.iiif.presentation.v3.properties.selectors.MediaFragmentSelector;
            import info.freelibrary.iiif.presentation.v3.utils.json.IIIFJsonb;

            public class Main {
                public static void main(final String[] aArgs) {
                    final String json = "{\\"@context\\":\\"http://iiif.io/api/presentation/3/context.json\\","
                            + "\\"id\\":\\"https://example.org/manifest\\",\\"type\\":\\"Manifest\\","
                            + "\\"label\\":{\\"en\\":[\\"Demo manifest\\"]}}";
                    final Manifest manifest = IIIFJsonb.standard().type(Manifest.class).fromJson(json);

                    System.out.println("manifest: " + manifest.getLabel().orElseThrow().getFirstValue().orElseThrow());
                    System.out.println("fragment: " + new MediaFragmentSelector("xywh=1,2,3,4").getWidth());

                    try {
                        new MediaFragmentSelector("xywh=bad");
                    } catch (final IllegalArgumentException details) {
                        System.out.println("message: " + details.getMessage());
                    }

                    MinterFactory.setMinter(demo.minter.DemoMinter.class);
                    MinterFactory.getMinter("https://example.org/manifest");

                    MinterFactory.setMinter(demo.hidden.HiddenMinter.class);

                    try {
                        MinterFactory.getMinter("https://example.org/hidden");
                    } catch (final MintingException details) {
                        System.out.println("hidden minter: refused");
                    }
                }
            }
            """;

    /** A minter template, with placeholders for its package and class name. */
    private static final String MINTER = """
            package demo.%1$s;

            import info.freelibrary.iiif.presentation.v3.CanvasResource;
            import info.freelibrary.iiif.presentation.v3.id.Minter;

            public class %2$s implements Minter {
                public %2$s(final String aManifestID) {
                    System.out.println("%1$s minter: created");
                }

                @Override public String getAnnotationID() { return "a"; }
                @Override public String getAnnotationBodyID(final String aID) { return "b"; }
                @Override public <C extends CanvasResource<C>> String getAnnotationPageID(
                        final CanvasResource<C> aCanvas) { return "p"; }
                @Override public String getCanvasID() { return "c"; }
                @Override public String getManifestID() { return "m"; }
                @Override public String getRangeID() { return "r"; }
                @Override public boolean hasNext() { return true; }
                @Override public int remaining() { return 1; }
                @Override public int size() { return 1; }
            }
            """;

    /** A temporary directory for the test module. */
    @Rule
    public TemporaryFolder myTempDir = new TemporaryFolder();

    /**
     * Tests reading a manifest, using a media fragment, getting a message, and using minters from another module.
     *
     * @throws IOException If the test module can't be written or its output can't be read
     * @throws InterruptedException If the test is interrupted while waiting for the test module
     */
    @Test
    public void testLibraryOnModulePath() throws IOException, InterruptedException {
        final String modulePath = System.getProperty("jdk.module.path");

        assertNotNull("The integration tests should run on the module path", modulePath);
        assertTrue("This library should be a named module here", ModuleLayer.boot().findModule(LIBRARY).isPresent());

        final Path classes = compile(modulePath);
        final String output = run(List.of(jdkCommand("java"), "-Duser.language=en", "-Duser.country=US", MODULE_PATH,
                modulePath + File.pathSeparator + classes, "-m", MODULE + "/demo.Main"), "The test module failed");

        assertTrue(output, output.contains("manifest: Demo manifest"));
        assertTrue(output, output.contains("fragment: 3"));
        assertTrue(output, output.contains("message: Error while parsing media fragment 'xywh=bad'"));
        assertTrue(output, output.contains("minter minter: created"));
        assertTrue(output, output.contains("hidden minter: refused"));
        assertTrue(output, !output.contains("hidden minter: created"));
    }

    /**
     * Writes and compiles the test module.
     *
     * @param aModulePath The module path to compile against
     * @return The directory with the compiled module
     * @throws IOException If the module can't be written or compiled
     * @throws InterruptedException If the test is interrupted while waiting for javac
     */
    private Path compile(final String aModulePath) throws IOException, InterruptedException {
        final Path sources = myTempDir.newFolder("src", MODULE).toPath();
        final Path classes = myTempDir.newFolder("classes").toPath();
        final List<String> files = new ArrayList<>();

        files.add(Files.writeString(sources.resolve("module-info.java"), MODULE_INFO).toString());
        files.add(write(sources, MODULE, "Main", MAIN));
        files.add(write(sources, "demo/minter", EXPORTED_MINTER, MINTER.formatted("minter", EXPORTED_MINTER)));
        files.add(write(sources, "demo/hidden", HIDDEN_MINTER, MINTER.formatted("hidden", HIDDEN_MINTER)));

        // javac runs in its own process: this test is part of the library's module, which doesn't read java.compiler
        final List<String> command = new ArrayList<>(
                List.of(jdkCommand("javac"), "-d", classes.toString(), MODULE_PATH, aModulePath));

        command.addAll(files);
        run(command, "The test module didn't compile");

        return classes;
    }

    /**
     * Writes one source file of the test module.
     *
     * @param aSources The test module's source directory
     * @param aPackageDir The package's directory, relative to the source directory
     * @param aClassName The class name
     * @param aSource The class's source code
     * @return The path of the written file
     * @throws IOException If the file can't be written
     */
    private static String write(final Path aSources, final String aPackageDir, final String aClassName,
            final String aSource) throws IOException {
        final Path dir = Files.createDirectories(aSources.resolve(aPackageDir));
        return Files.writeString(dir.resolve(aClassName + ".java"), aSource).toString();
    }

    /**
     * Runs a command and checks that it succeeds.
     *
     * @param aCommand The command and its arguments
     * @param aFailure The assertion message if it fails
     * @return The command's output, with its errors
     * @throws IOException If the command can't be started or its output can't be read
     * @throws InterruptedException If the test is interrupted while waiting for the command
     */
    private static String run(final List<String> aCommand, final String aFailure)
            throws IOException, InterruptedException {
        final Process process = new ProcessBuilder(aCommand).redirectErrorStream(true).start();
        final String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

        assertTrue(aFailure + ": it didn't finish", process.waitFor(1, TimeUnit.MINUTES));
        assertEquals(aFailure + ": " + output, 0, process.exitValue());

        return output;
    }

    /**
     * Gets a command from the JDK that's running this test, so the test module uses the same Java.
     *
     * @param aName The command's name, like java or javac
     * @return The path to the command
     */
    private static String jdkCommand(final String aName) {
        return String.join(File.separator, System.getProperty("java.home"), "bin", aName);
    }
}

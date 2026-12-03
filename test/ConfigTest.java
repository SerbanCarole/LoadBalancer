import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConfigTest {

    // JUnit creates a fresh empty folder for every test and deletes it afterwards
    @TempDir
    Path tempDir;

    /** A complete, valid config. Tests change one line of it to break things. */
    private static final String VALID = """
            lb.port=8080
            servers=localhost:8081,localhost:8082,localhost:8083
            ring.virtualNodes=150
            ring.hashKey=header
            ring.hashHeader=X-User-Id
            health.path=/health
            health.intervalMs=2000
            health.timeoutMs=1000
            health.unhealthyThreshold=3
            health.healthyThreshold=2
            proxy.connectTimeoutMs=1000
            proxy.readTimeoutMs=5000
            proxy.maxRetries=1
            """;

    /** Writes the text to a temp file and loads it with Config. */
    private Config load(String content) throws IOException {
        Path file = tempDir.resolve("test.properties");
        Files.writeString(file, content);
        return new Config(file.toString());
    }

    /** VALID with one line swapped out, e.g. replace("lb.port=8080", "lb.port=abc"). */
    private Config loadWith(String oldLine, String newLine) throws IOException {
        assertTrue(VALID.contains(oldLine), "test bug: VALID doesn't contain " + oldLine);
        return load(VALID.replace(oldLine, newLine));
    }

    /** Asserts that loading fails with an IllegalArgumentException, and returns it. */
    private IllegalArgumentException assertFails(String oldLine, String newLine) {
        return assertThrows(IllegalArgumentException.class, () -> loadWith(oldLine, newLine));
    }

    // ================= Valid config =================

    @Test
    void readsAllNumbers() throws IOException {
        Config c = load(VALID);
        assertEquals(8080, c.getLbPort());
        assertEquals(150, c.getVirtualNodes());
        assertEquals(2000, c.getHealthIntervalMs());
        assertEquals(1000, c.getHealthTimeoutMs());
        assertEquals(3, c.getUnhealthyThreshold());
        assertEquals(2, c.getHealthyThreshold());
        assertEquals(1000, c.getProxyConnectTimeoutMs());
        assertEquals(5000, c.getProxyReadTimeoutMs());
        assertEquals(1, c.getProxyMaxRetries());
    }

    @Test
    void readsAllStrings() throws IOException {
        Config c = load(VALID);
        assertEquals("header", c.getRingHashKey());
        assertEquals("X-User-Id", c.getRingHashHeader());
        assertEquals("/health", c.getHealthPath());
    }

    @Test
    void readsServersInOrder() throws IOException {
        List<Server> servers = load(VALID).getServers();
        assertEquals(3, servers.size());
        assertEquals(new Server("localhost", 8081, 1), servers.get(0));
        assertEquals(new Server("localhost", 8082, 1), servers.get(1));
        assertEquals(new Server("localhost", 8083, 1), servers.get(2));
    }

    @Test
    void serverWeightDefaultsToOne() throws IOException {
        assertEquals(1, load(VALID).getServers().get(0).getWeight());
    }

    @Test
    void readsCustomWeight() throws IOException {
        Config c = loadWith("servers=localhost:8081,localhost:8082,localhost:8083",
                "servers=localhost:8081/3,localhost:8082");
        assertEquals(3, c.getServers().get(0).getWeight());
        assertEquals(1, c.getServers().get(1).getWeight());
    }

    @Test
    void getServersReturnsSameListEveryTime() throws IOException {
        // the ring and health checker must share the same Server objects
        Config c = load(VALID);
        assertSame(c.getServers(), c.getServers());
    }

    // ================= Whitespace =================

    @Test
    void trimsSpacesAroundNumbers() throws IOException {
        Config c = loadWith("lb.port=8080", "lb.port=   8080   ");
        assertEquals(8080, c.getLbPort());
    }

    @Test
    void trimsSpacesAroundStrings() throws IOException {
        Config c = loadWith("ring.hashKey=header", "ring.hashKey=header   ");
        assertEquals("header", c.getRingHashKey());
    }

    @Test
    void trimsSpacesBetweenServers() throws IOException {
        Config c = loadWith("servers=localhost:8081,localhost:8082,localhost:8083",
                "servers=localhost:8081 ,  localhost:8082/2 ");
        assertEquals(new Server("localhost", 8081, 1), c.getServers().get(0));
        assertEquals(new Server("localhost", 8082, 2), c.getServers().get(1));
    }

    @Test
    void trimsSpacesInsideServerEntry() throws IOException {
        Config c = loadWith("servers=localhost:8081,localhost:8082,localhost:8083",
                "servers=localhost : 8081");
        assertEquals(new Server("localhost", 8081, 1), c.getServers().get(0));
    }

    @Test
    void trailingCommaIsIgnored() throws IOException {
        Config c = loadWith("servers=localhost:8081,localhost:8082,localhost:8083",
                "servers=localhost:8081,localhost:8082,");
        assertEquals(2, c.getServers().size());
    }

    // ================= Missing or empty settings =================

    @Test
    void missingSettingFailsAndNamesTheKey() {
        IllegalArgumentException e = assertFails("health.intervalMs=2000\n", "");
        assertTrue(e.getMessage().contains("health.intervalMs"), e.getMessage());
    }

    @Test
    void blankSettingCountsAsMissing() {
        IllegalArgumentException e = assertFails("lb.port=8080", "lb.port=   ");
        assertTrue(e.getMessage().contains("lb.port"), e.getMessage());
    }

    @Test
    void missingServersFails() {
        assertFails("servers=localhost:8081,localhost:8082,localhost:8083\n", "");
    }

    // ================= Bad numbers =================

    @Test
    void textInsteadOfNumberFailsAndNamesTheKey() {
        IllegalArgumentException e = assertFails("health.timeoutMs=1000", "health.timeoutMs=abc");
        assertTrue(e.getMessage().contains("health.timeoutMs"), e.getMessage());
    }

    @Test
    void decimalNumberFails() {
        assertFails("ring.virtualNodes=150", "ring.virtualNodes=1.5");
    }

    @Test
    void numberTooBigForIntFails() {
        assertFails("proxy.readTimeoutMs=5000", "proxy.readTimeoutMs=99999999999");
    }

    // ================= Bad server entries =================

    private static final String SERVERS = "servers=localhost:8081,localhost:8082,localhost:8083";

    @Test
    void serverWithoutPortFails() {
        assertFails(SERVERS, "servers=localhost");
    }

    @Test
    void serverWithTwoColonsFails() {
        assertFails(SERVERS, "servers=localhost:8081:9000");
    }

    @Test
    void serverWithTextPortFails() {
        assertFails(SERVERS, "servers=localhost:http");
    }

    @Test
    void portZeroFails() {
        assertFails(SERVERS, "servers=localhost:0");
    }

    @Test
    void portAbove65535Fails() {
        assertFails(SERVERS, "servers=localhost:70000");
    }

    @Test
    void portsAtTheLimitsWork() throws IOException {
        Config c = loadWith(SERVERS, "servers=localhost:1,localhost:65535");
        assertEquals(2, c.getServers().size());
    }

    @Test
    void textWeightFails() {
        assertFails(SERVERS, "servers=localhost:8081/heavy");
    }

    @Test
    void twoSlashesFails() {
        assertFails(SERVERS, "servers=localhost:8081/2/3");
    }

    @Test
    void doubleCommaFails() {
        assertFails(SERVERS, "servers=localhost:8081,,localhost:8082");
    }

    // ================= File problems =================

    @Test
    void missingFileFailsWithIOExceptionAsCause() {
        String path = tempDir.resolve("does-not-exist.properties").toString();
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> new Config(path));
        assertInstanceOf(IOException.class, e.getCause());
    }

    @Test
    void emptyFileFails() {
        assertThrows(IllegalArgumentException.class, () -> load(""));
    }
}
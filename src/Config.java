import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.io.FileReader;
import java.io.IOException;

public class Config {
    /*
     the purpose of this class is providing parsing logic for docs/loadbalancer.properties
     modifying the file should precede modifying this class
    */
    private final Properties props;
    private int lbPort;
    private List<Server> servers;
    private int virtualNodes;
    private String ringHashKey;
    private String ringHashHeader;
    private String healthPath;
    private int healthIntervalMs;
    private int healthTimeoutMs;
    private int healthyThreshold;
    private int unhealthyThreshold;
    private int proxyConnectTimeoutMs;
    private int proxyReadTimeoutMs;
    private int proxyMaxRetries;

    public Config(String path) {
        props = new Properties();
        try (FileReader reader = new FileReader(path)) {
            props.load(reader);
        } catch (IOException e) {
            throw new IllegalArgumentException("Invalid config file path", e);
        }
        initialize();
    }

    private void initialize() {
        lbPort = parseInt("lb.port", get("lb.port"));
        servers = parseStringList(get("servers")).stream()
                .map(this::parseServer)
                .toList();
        virtualNodes = parseInt("ring.virtualNodes", get("ring.virtualNodes"));
        ringHashKey = get("ring.hashKey");
        ringHashHeader = get("ring.hashHeader");
        healthPath = get("health.path");
        healthIntervalMs = parseInt("health.intervalMs", get("health.intervalMs"));
        healthTimeoutMs = parseInt("health.timeoutMs", get("health.timeoutMs"));
        unhealthyThreshold = parseInt("health.unhealthyThreshold", get("health.unhealthyThreshold"));
        healthyThreshold = parseInt("health.healthyThreshold", get("health.healthyThreshold"));
        proxyConnectTimeoutMs = parseInt("proxy.connectTimeoutMs", get("proxy.connectTimeoutMs"));
        proxyReadTimeoutMs = parseInt("proxy.readTimeoutMs", get("proxy.readTimeoutMs"));
        proxyMaxRetries = parseInt("proxy.maxRetries", get("proxy.maxRetries"));
    }

    private String get(String key) {
        String value = props.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing setting: " + key);
        }
        return value.trim();
    }

    private int parseInt(String key, String value) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Could not parse as integer setting: " + key, e);
        }
    }

    private List<String> parseStringList(String value) {
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .toList();
    }

    private Server parseServer(String value) {

        String[] serverAndWeight = value.split("/");
        String serverData = serverAndWeight[0];
        int weight = 1;
        if(serverAndWeight.length >= 2) {
            // there must be a custom weight
            weight = parseInt("server weight", serverAndWeight[1]);
            if(serverAndWeight.length > 2) {
                throw new IllegalArgumentException("Invalid server: " + value);
            }
        }

        String[] parts = serverData.split(":");
        if(parts.length != 2) {
            throw new IllegalArgumentException("Invalid server: " + value);
        }
        String host = parts[0].trim();
        int port = parseInt("Server port", parts[1]);
        if(port < 1 || port > 65535) {
            throw new IllegalArgumentException("Port is out of bounds for server " + value);
        }
        return new Server(host, port, weight);
    }

    public int getLbPort() {
        return lbPort;
    }

    public List<Server> getServers() {
        return servers;
    }

    public int getVirtualNodes() {
        return virtualNodes;
    }

    public String getRingHashKey() {
        return ringHashKey;
    }

    public String getRingHashHeader() {
        return ringHashHeader;
    }

    public String getHealthPath() {
        return healthPath;
    }

    public int getHealthIntervalMs() {
        return healthIntervalMs;
    }

    public int getHealthTimeoutMs() {
        return healthTimeoutMs;
    }

    public int getHealthyThreshold() {
        return healthyThreshold;
    }

    public int getUnhealthyThreshold() {
        return unhealthyThreshold;
    }

    public int getProxyConnectTimeoutMs() {
        return proxyConnectTimeoutMs;
    }

    public int getProxyReadTimeoutMs() {
        return proxyReadTimeoutMs;
    }

    public int getProxyMaxRetries() {
        return proxyMaxRetries;
    }
}

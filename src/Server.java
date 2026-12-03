import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

public class Server {
    private final String host;
    private final int port;
    private int weight; // number of virtual nodes = weight * ring.virtualNodes

    // the following are thread safe
    private volatile boolean healthy = true;
    private final AtomicInteger consecutiveFailures = new AtomicInteger();
    private final AtomicInteger consecutiveSuccesses = new AtomicInteger();

    public Server(String host, int port, int weight) {
        this.host = host;
        this.port = port;
        this.weight = weight;
    }

    public Server(String host, int port) {
        this.host = host;
        this.port = port;
        this.weight = 1; // use for all servers if it's the same load
    }

    public String getId() {
        return host + ":" + port;
    }

    public String getHost() {
        return this.host;
    }

    public int getPort() {
        return this.port;
    }

    public int getWeight() {
        return this.weight;
    }

    public boolean isHealthy() {
        return this.healthy;
    }

    public void setWeight(int weight) {
        this.weight = weight; // especially useful for keeping a server idle weight = 0
    }

    public void setHealthy(boolean healthy) {
        this.healthy = healthy;
    }

    public int recordFailure() {
        consecutiveSuccesses.set(0);
        return consecutiveFailures.incrementAndGet();
    }

    public int recordSuccess() {
        consecutiveFailures.set(0);
        return consecutiveSuccesses.incrementAndGet();
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Server other)) return false;
        return port == other.port && host.equals(other.host);
    }

    @Override
    public int hashCode() {
        return Objects.hash(host, port);
    }

    @Override
    public String toString() {
        return getId() + (healthy ? " [UP]" : " [DOWN]");
    }
}

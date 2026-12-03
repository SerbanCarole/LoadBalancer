import java.io.IOException;

public class Main {
    public static final String CONFIG_PATH = "docs/loadbalancer.properties";
    public static void main(String[] args) {

        Config config;
        try {
            config = new Config(CONFIG_PATH);
        } catch (IllegalArgumentException e) {
            System.out.println("Configuration error: \n" + e.getMessage());
            return;
        }
    }
}
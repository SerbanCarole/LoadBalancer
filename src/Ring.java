import java.util.ArrayList;
import com.google.common.hash.HashFunction;
import com.google.common.hash.Hashing;
import java.nio.charset.StandardCharsets;

public class Ring {
    private ArrayList<Server> servers;
    private ArrayList<Integer> hashes;
    HashFunction murmur;

    public Ring() {
        servers = new ArrayList<>();
        hashes = new ArrayList<>();
        murmur = Hashing.murmur3_128();
    }

    public void listen() {

    }

    public void addServer(Server server) {
        servers.add(server);
        //hashes.add()
    }
}

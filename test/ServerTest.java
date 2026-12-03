import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;

public class ServerTest {
    @Test
    void sameHostAndPortAreEqual() {
        Server a = new Server("localhost", 8081, 1);
        Server b = new Server("localhost", 8081, 1);
        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void differentPortIsNotEqual() {
        assertNotEquals(new Server("localhost", 8081, 1),
                new Server("localhost", 8082, 1));
    }

    @Test
    void worksInASet() {
        Set<Server> set = new HashSet<>();
        set.add(new Server("localhost", 8081, 1));
        assertTrue(set.contains(new Server("localhost", 8081, 1)));
    }

    @Test
    void failuresCountUpAndSuccessResetsThem() {
        Server s = new Server("localhost", 8081, 1);
        assertEquals(1, s.recordFailure());
        assertEquals(2, s.recordFailure());
        s.recordSuccess();
        assertEquals(1, s.recordFailure());   // started over from 0
    }

    @Test
    void idLooksRight() {
        assertEquals("localhost:8081", new Server("localhost", 8081, 1).getId());
    }
}

package kz.cinebox;
import kz.cinebox.model.Movie;
import kz.cinebox.service.Passwords;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CineBoxTest {
    @Test void passwordIsChecked() {
        String h = Passwords.hash("secret1");
        assertTrue(Passwords.matches("secret1", h));
        assertFalse(Passwords.matches("wrong", h));
    }
    @Test void movieValidation() {
        assertEquals(120, new Movie(1, "A", "", 2000, 2).getDurationSec());
        assertThrows(IllegalArgumentException.class, () -> new Movie(1, "A", "", 2000, 0));
    }
}

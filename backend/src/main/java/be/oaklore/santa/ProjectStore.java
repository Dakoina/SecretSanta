package be.oaklore.santa;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

@ApplicationScoped
class ProjectStore {
    record Member(String name, String email, int recipient, String wishes,
                  String fingerprint, long expires, boolean sent) {
        Member withWishes(String value) {
            return new Member(name, email, recipient, value, fingerprint, expires, sent);
        }
        Member withLink(String hash, long until, boolean accepted) {
            return new Member(name, email, recipient, wishes, hash, until, accepted);
        }
    }

    record Project(String title, BigDecimal budget, List<Member> members, boolean closed, long version,
                   String exchangeDate) {}

    private final ObjectMapper json;
    private final Path file;

    ProjectStore(ObjectMapper json, @ConfigProperty(name="santa.data") String directory) {
        this.json = json;
        this.file = Path.of(directory, "trekking.json");
    }

    Project read() {
        try {
            if (Files.notExists(file)) return null;
            return json.readValue(file.toFile(), Project.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    void save(Project project) {
        try {
            Files.createDirectories(file.getParent());
            Path temp = Files.createTempFile(file.getParent(), "trekking-", ".tmp");
            try {
                json.writeValue(temp.toFile(), project);
                Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

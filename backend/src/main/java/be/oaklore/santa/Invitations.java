package be.oaklore.santa;

import io.quarkus.mailer.Mail;
import io.quarkus.mailer.Mailer;
import io.quarkus.runtime.Startup;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

@Startup
@ApplicationScoped
class Invitations {
    private final Mailer mailer;
    private final String origin;
    private final Path previewDir;

    Invitations(Mailer mailer, @ConfigProperty(name="santa.origin") String origin,
                @ConfigProperty(name="santa.data") String directory,
                @ConfigProperty(name="santa.delivery") String delivery,
                @ConfigProperty(name="quarkus.mailer.from") String from,
                @ConfigProperty(name="quarkus.mailer.username") Optional<String> username,
                @ConfigProperty(name="quarkus.mailer.password") Optional<String> password) {
        this.mailer = mailer;
        this.origin = validateOrigin(origin, delivery.equals("preview"));
        this.previewDir = switch (delivery) {
            case "preview" -> Path.of(directory, "postvak");
            case "smtp", "gmail" -> {
                if (username.filter(s -> !s.isBlank()).isEmpty() || password.filter(s -> !s.isBlank()).isEmpty()
                        || !from.contains("@") || from.equals("santa@example.invalid"))
                    throw new IllegalStateException("Stel de SMTP-gebruikersnaam, het wachtwoord en het afzenderadres in.");
                yield null;
            }
            default -> throw new IllegalStateException("Onbekende verzendmethode.");
        };
    }

    // Never use the incoming Host header for a personal link.
    static String validateOrigin(String origin, boolean preview) {
        URI url = URI.create(origin);
        if (url.getHost() == null || url.getRawUserInfo() != null || url.getRawQuery() != null
                || url.getRawFragment() != null || url.getPort() > 65535 || url.getPort() == 0
                || !(url.getRawPath().isEmpty() || url.getRawPath().equals("/"))
                || !("https".equalsIgnoreCase(url.getScheme()) || preview && "http".equalsIgnoreCase(url.getScheme()))) {
            throw new IllegalArgumentException("Gebruik een HTTPS-basisadres zonder pad voor SANTA_ORIGIN.");
        }
        return url.getScheme() + "://" + url.getRawAuthority();
    }

    boolean preview() { return previewDir != null; }

    void send(ProjectStore.Project project, int index, String key) throws IOException {
        deliver(project.members().get(index).email(), "mail-" + (index + 1),
            SantaMail.invitation(project, index, origin + "/#lootje=" + key));
    }

    void wishesChanged(ProjectStore.Project project, int giver) throws IOException {
        deliver(project.members().get(giver).email(), "update-" + (giver + 1),
            SantaMail.wishesChanged(project, giver));
    }

    void test(String address) throws IOException {
        deliver(address, "testmail", SantaMail.test(origin));
    }

    private void deliver(String address, String file, SantaMail message) throws IOException {
        if (preview()) {
            Files.createDirectories(previewDir);
            Files.writeString(previewDir.resolve(file + ".html"), message.html());
            Files.writeString(previewDir.resolve(file + ".txt"),
                "Aan: " + address + "\nOnderwerp: " + message.subject() + "\n\n" + message.text());
        } else {
            mailer.send(Mail.withText(address, message.subject(), message.text()).setHtml(message.html()));
        }
    }
}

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
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

@Startup
@ApplicationScoped
class Invitations {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy 'om' HH:mm", Locale.forLanguageTag("nl-BE"))
        .withZone(ZoneId.of("Europe/Brussels"));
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
        var giver = project.members().get(index);
        var recipient = project.members().get(giver.recipient());
        String subject = "Je lootje voor " + project.title();
        var amount = project.budget().stripTrailingZeros();
        String price = amount.setScale(amount.scale() > 0 ? 2 : 0).toPlainString().replace('.', ',');
        String body = """
            Dag %s,

            Jij bent de Secret Santa van %s!
            Hou het nog even geheim, ook als je heel slecht bent in geheimen bewaren.

            We mikken op ongeveer € %s. Een ludiek cadeau is altijd welkom!

            Bekijk de wensen van %s en vul je eigen verlanglijstje in via je persoonlijke link.
            %s/#lootje=%s

            Deze link werkt 7 dagen, tot %s (Belgische tijd). Stuur hem niet door.
            Is het lijstje nog leeg? Kijk dan later nog eens via dezelfde link.

            Veel plezier met zoeken!
            De kerstman
            """.formatted(giver.name(), recipient.name(), price,
                recipient.name(), origin, key, DATE.format(Instant.ofEpochMilli(giver.expires())));
        if (preview()) {
            Files.createDirectories(previewDir);
            Files.writeString(previewDir.resolve("mail-" + (index + 1) + ".txt"),
                "Aan: " + giver.email() + "\nOnderwerp: " + subject + "\n\n" + body);
        } else {
            mailer.send(Mail.withText(giver.email(), subject, body));
        }
    }
}

package be.oaklore.santa;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;

final class GiftDate {
    private static final ZoneId BRUSSELS = ZoneId.of("Europe/Brussels");
    private static final DateTimeFormatter DISPLAY =
        DateTimeFormatter.ofPattern("d MMMM uuuu", Locale.forLanguageTag("nl-BE"));

    private GiftDate() {}

    static void validate(String value, Clock clock) {
        if (value == null || !value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"))
            throw new IllegalArgumentException("Vul de datum van de cadeau-uitwisseling in.");
        try {
            if (LocalDate.parse(value).isBefore(LocalDate.now(clock.withZone(BRUSSELS))))
                throw new IllegalArgumentException("Kies vandaag of een latere datum voor de cadeau-uitwisseling.");
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Kies een geldige datum voor de cadeau-uitwisseling.");
        }
    }

    // Exclusive upper bound, including on days with 23 or 25 hours.
    static Instant deadline(String value) {
        return LocalDate.parse(value).plusDays(1).atStartOfDay(BRUSSELS).toInstant();
    }

    static String display(String value) {
        return LocalDate.parse(value).format(DISPLAY);
    }
}

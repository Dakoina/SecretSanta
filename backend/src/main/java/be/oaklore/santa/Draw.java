package be.oaklore.santa;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

final class Draw {
    static final int MIN_GUESTS = 3;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern EMAIL = Pattern.compile(
        "[a-z0-9_+%-]+(?:[.'][a-z0-9_+%-]+)*@[a-z0-9](?:[a-z0-9-]*[a-z0-9])?(?:\\.[a-z0-9](?:[a-z0-9-]*[a-z0-9])?)*\\.[a-z]{2,63}");

    record Guest(String name, String email) {}
    record Request(String title, BigDecimal budget, List<Guest> guests, String exchangeDate) {}

    static Request validate(Request input, java.time.Clock clock) {
        if (input == null || input.guests() == null || input.guests().size() < MIN_GUESTS)
            throw new IllegalArgumentException("Voor één kring zijn minstens drie deelnemers nodig.");
        String title = label(input.title(), 60);
        var budget = input.budget();
        if (budget == null || budget.signum() <= 0 || budget.scale() > 2 || budget.scale() < 0
                || budget.compareTo(BigDecimal.valueOf(9999)) > 0)
            throw new IllegalArgumentException("Kies een richtprijs tussen € 0,01 en € 9.999 met maximaal twee decimalen.");

        GiftDate.validate(input.exchangeDate(), clock);

        var guests = new ArrayList<Guest>();
        var names = new HashSet<String>();
        var emails = new HashSet<String>();
        for (Guest guest : input.guests()) {
            if (guest == null || guest.email() == null)
                throw new IllegalArgumentException("Vul voor iedereen een naam en e-mailadres in.");
            String name = label(guest.name(), 40);
            String email = address(guest.email());
            if (email == null)
                throw new IllegalArgumentException("Controleer het e-mailadres van " + name + ".");
            if (!names.add(name.toLowerCase(Locale.ROOT)))
                throw new IllegalArgumentException("Geef iedereen een herkenbare, unieke naam. Voeg eventueel een initiaal toe.");
            if (!emails.add(email))
                throw new IllegalArgumentException("Iedere deelnemer heeft een eigen e-mailadres nodig.");
            guests.add(new Guest(name, email));
        }
        return new Request(title, budget, List.copyOf(guests), input.exchangeDate());
    }

    static String address(String value) {
        if (value == null || value.codePoints().anyMatch(Character::isISOControl)) return null;
        var address = value.strip().toLowerCase(Locale.ROOT);
        return address.length() <= 254 && EMAIL.matcher(address).matches() ? address : null;
    }

    private static String label(String value, int limit) {
        if (value == null || value.isBlank() || value.strip().length() > limit
                || value.codePoints().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("Controleer de naam van de trekking en alle deelnemers.");
        return value.strip();
    }

    // Each possible cycle has exactly size rotations, so all cycles are equally likely.
    static List<Integer> recipients(int size) {
        if (size < MIN_GUESTS) throw new IllegalArgumentException("Minstens drie deelnemers vereist.");
        var circle = new ArrayList<>(IntStream.range(0, size).boxed().toList());
        Collections.shuffle(circle, RANDOM);
        return linkCircle(circle);
    }

    static List<Integer> linkCircle(List<Integer> circle) {
        int size = circle.size();
        var recipients = new ArrayList<>(Collections.nCopies(size, 0));
        for (int i = 0; i < size; i++) {
            recipients.set(circle.get(i), circle.get((i + 1) % size));
        }
        return recipients;
    }
}

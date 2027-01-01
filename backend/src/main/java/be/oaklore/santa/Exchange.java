package be.oaklore.santa;

import be.oaklore.santa.ProjectStore.Member;
import be.oaklore.santa.ProjectStore.Project;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

// One application instance, one family. Serialize writes, including retries, across requests.
@ApplicationScoped
class Exchange {
    record Delivery(String name, String email, boolean sent, long expires) {}
    record TestResult(boolean preview, boolean sent) {}
    record Status(boolean preview, boolean started, boolean closed, String title, BigDecimal budget,
                  List<Delivery> deliveries, long version, String exchangeDate, boolean expired) {}
    record Ticket(String title, BigDecimal budget, String name, String recipient, String wishes,
                  String recipientWishes, long expires, String exchangeDate) {}

    private final ProjectStore store;
    private final Invitations invitations;
    private final Clock clock;
    private long nextTest;

    @Inject
    Exchange(ProjectStore store, Invitations invitations) {
        this(store, invitations, Clock.systemUTC());
    }

    Exchange(ProjectStore store, Invitations invitations, Clock clock) {
        this.store = store;
        this.invitations = invitations;
        this.clock = clock;
    }

    boolean preview() { return invitations.preview(); }

    synchronized Status status() {
        var p = store.read();
        if (p == null) return new Status(invitations.preview(), false, false, "", null, List.of(), 0, null, false);
        return new Status(invitations.preview(), true, p.closed(), p.title(), p.budget(),
            p.members().stream().map(m -> new Delivery(m.name(), m.email(), m.sent(), m.expires())).toList(),
            p.version(), p.exchangeDate(), expired(p));
    }

    synchronized TestResult testMail(String input) {
        String email = Draw.address(input);
        if (email == null) throw new IllegalArgumentException("Vul één geldig e-mailadres in.");
        if (clock.millis() < nextTest)
            throw new IllegalStateException("Wacht even. Je kunt elke 30 seconden een testmail sturen.");
        nextTest = clock.millis() + Duration.ofSeconds(30).toMillis();
        try {
            invitations.test(email);
            return new TestResult(invitations.preview(), true);
        } catch (IOException | RuntimeException error) {
            return new TestResult(invitations.preview(), false);
        }
    }

    synchronized Status start(Draw.Request input, long version) {
        var previous = current(version);
        if (previous != null && !previous.closed()) throw new IllegalStateException("Er is al een trekking. Herlaad de pagina.");
        var request = Draw.validate(input, clock);
        var order = Draw.recipients(request.guests().size());
        var members = new ArrayList<Member>();
        for (var guest : request.guests()) {
            members.add(new Member(guest.name(), guest.email(), order.get(members.size()), "", "", 0, false));
        }
        var p = new Project(request.title(), request.budget(), members, false, version + 1, request.exchangeDate());
        store.save(p);
        for (int i = 0; i < members.size(); i++) deliver(p, i);
        return status();
    }

    synchronized Status resend(int index, long version) {
        var p = active(version);
        if (expired(p)) throw new IllegalStateException("De datum van de cadeau-uitwisseling is voorbij.");
        if (index < 0 || index >= p.members().size()) throw new IllegalArgumentException("Onbekende deelnemer.");
        deliver(p, index);
        return status();
    }

    private boolean expired(Project p) {
        return p.exchangeDate() != null && !clock.instant().isBefore(GiftDate.deadline(p.exchangeDate()));
    }

    private void deliver(Project p, int i) {
        var original = p.members().get(i);
        var key = Access.issue();
        // Existing v1.0 draws have no event date. Keep their original renewal policy.
        var expires = p.exchangeDate() == null
            ? clock.instant().plus(Duration.ofDays(7))
            : GiftDate.deadline(p.exchangeDate());
        var pending = original.withLink(Access.fingerprint(key), expires.toEpochMilli(), false);
        p.members().set(i, pending);
        store.save(p);
        try {
            invitations.send(p, i, key);
            p.members().set(i, pending.withLink(pending.fingerprint(), pending.expires(), true));
        } catch (IOException | RuntimeException failed) {
            // Keep the previous link usable on failed delivery. Do not log addresses or mail content.
            p.members().set(i, original.withLink(original.fingerprint(), original.expires(), false));
        }
        store.save(p);
    }

    synchronized Status close(long version) {
        active(version);
        store.save(new Project("", BigDecimal.ZERO, List.of(), true, version + 1, null));
        return status();
    }

    // A tab left open during an older draw must never close or resend for a newer one.
    private Project current(long version) {
        var p = store.read();
        if (version != (p == null ? 0 : p.version()))
            throw new IllegalStateException("De trekking is intussen gewijzigd. Herlaad de pagina.");
        return p;
    }

    private Project active(long version) {
        var p = current(version);
        if (p == null || p.closed()) throw new IllegalStateException("Er is geen actieve trekking.");
        return p;
    }

    synchronized Ticket ticket(String key, String updatedWishes) {
        if (key == null || !key.matches("[a-zA-Z0-9_-]{43}")) throw new SecurityException();
        var p = store.read();
        if (p == null || p.closed()) throw new SecurityException();
        String hash = Access.fingerprint(key);
        for (int i = 0; i < p.members().size(); i++) {
            Member me = p.members().get(i);
            if (!Access.matches(hash, me.fingerprint()) || clock.millis() >= me.expires()) continue;
            if (updatedWishes != null) {
                if (updatedWishes.length() > 1000) throw new IllegalArgumentException("Gebruik maximaal 1.000 tekens.");
                String wishes = updatedWishes.strip();
                if (!wishes.equals(me.wishes())) {
                    me = me.withWishes(wishes);
                    p.members().set(i, me);
                    store.save(p);
                    notifyGiver(p, i);
                }
            }
            var other = p.members().get(me.recipient());
            return new Ticket(p.title(), p.budget(), me.name(), other.name(), me.wishes(), other.wishes(),
                me.expires(), p.exchangeDate());
        }
        throw new SecurityException();
    }

    private void notifyGiver(Project project, int owner) {
        for (int i = 0; i < project.members().size(); i++) {
            if (project.members().get(i).recipient() != owner) continue;
            try {
                invitations.wishesChanged(project, i);
            } catch (IOException | RuntimeException failed) {
                // Never expose the giver's identity or undo a successful save.
                org.jboss.logging.Logger.getLogger(Exchange.class)
                    .warn("De melding over een gewijzigd verlanglijstje kon niet worden verstuurd.");
            }
            return;
        }
    }
}

package be.oaklore.santa;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ExchangeTest {
    @TempDir Path dir;
    private final Clock start = Clock.fixed(Instant.parse("2026-12-23T09:00:00Z"), ZoneOffset.UTC);
    private final List<Draw.Guest> guests = new ArrayList<>(List.of("Ada", "Bram", "Cy", "Dani", "Ella")
        .stream().map(n -> new Draw.Guest(n, n + "@example.org")).toList());
    private final Draw.Request request = new Draw.Request("Ons feest", new BigDecimal("25.50"), guests, "2026-12-24");
    private ProjectStore store;
    private Invitations mail;
    private Exchange exchange;
    private int failing = -1;

    @BeforeEach void setup() {
        store = new ProjectStore(new ObjectMapper(), dir.toString());
        mail = new Invitations(null, "http://localhost", dir.toString(), "preview", "santa@example.invalid", Optional.empty(), Optional.empty()) {
            @Override void send(ProjectStore.Project project, int index, String key) throws IOException {
                assertEquals(project, store.read(), "Assignment must be durable before the email is sent");
                if (failing == index) throw new IOException();
                super.send(project, index, key);
            }
        };
        exchange = new Exchange(store, mail, start);
    }

    @Test void linksUseTheConfiguredHostAndRejectUnsafeOrigins() {
        assertEquals("https://santa.example.org:8443", Invitations.validateOrigin("https://santa.example.org:8443/", false));
        assertEquals("http://localhost:8381", Invitations.validateOrigin("http://localhost:8381", true));
        for (String bad : List.of("http://santa.example.org", "https://a@b", "https://santa.test/a",
                "https://santa.test?query", "https://santa.test/#fragment", "//santa.test", "file:///test"))
            assertThrows(IllegalArgumentException.class, () -> Invitations.validateOrigin(bad, false));
    }

    @Test void smtpCannotStartWithoutCredentials() {
        assertThrows(IllegalStateException.class, () -> new Invitations(null, "https://santa.example.com",
                dir.toString(), "smtp", "santa@example.com", Optional.empty(), Optional.empty()));
    }

    private String message(int i) throws IOException {
        return Files.readString(dir.resolve("postvak/mail-" + (i + 1) + ".txt"));
    }

    @Test void testMessageHasNoTicketAndNeverTouchesTheDraw() throws IOException {
        for (String bad : List.of("", "x@y.test\r\nBcc: other@y.test", "a@b.be,other@b.be", "abc"))
            assertThrows(IllegalArgumentException.class, () -> exchange.testMail(bad));
        assertTrue(exchange.testMail("me@example.org").sent());
        assertNull(store.read());
        var test = Files.readString(dir.resolve("postvak/testmail.html"));
        assertFalse(test.contains("#lootje="));
        assertTrue(test.contains("De kerstpost komt aan!"));
        assertTrue(Files.readString(dir.resolve("postvak/testmail.txt")).contains("Aan: me@example.org"));
        assertThrows(IllegalStateException.class, () -> exchange.testMail("me@example.org"));
        exchange.start(request, 0);
        var before = store.read();
        var later = new Exchange(store, mail, Clock.offset(start, Duration.ofSeconds(30)));
        assertTrue(later.testMail("me@example.org").preview());
        assertEquals(before, store.read());
        assertEquals(test, Files.readString(dir.resolve("postvak/testmail.html")));
    }

    @Test void invitationEscapesHtmlAndUsesTheSameLinkInBothParts() throws IOException {
        guests.set(0, new Draw.Guest("<img src=x>", "ada@example.org"));
        exchange.start(new Draw.Request("Kerst & feest", BigDecimal.valueOf(20), guests, "2026-12-24"), 0);
        for (int i=0; i<guests.size(); i++) {
            var html = Files.readString(dir.resolve("postvak/mail-" + (i + 1) + ".html"));
            assertFalse(html.contains("<img"));
            if (i==0) assertTrue(html.contains("&lt;img src=x&gt;"));
            assertTrue(html.contains("Kerst &amp; feest"));
            assertTrue(html.contains("href=\"http://localhost/#lootje=" + key(i) + "\""));
            assertTrue(html.contains("ongeveer € 20"));
        }
    }

    private String key(int i) throws IOException {
        return message(i).split("#lootje=")[1].substring(0, 43);
    }

    @Test void onlyTheGiverGetsAnUpdateAndKeepsTheOriginalLink() throws IOException {
        exchange.start(request, 0);
        var giver = store.read().members().get(0);
        String link = key(0);
        String owner = key(giver.recipient());
        var file = dir.resolve("postvak/update-1.txt");
        exchange.ticket(owner, "   ");
        assertFalse(Files.exists(file));
        exchange.ticket(owner, "  Boeken  ");
        String text = Files.readString(file);
        assertTrue(text.startsWith("Aan: " + giver.email() + "\n"));
        assertTrue(text.contains(guests.get(giver.recipient()).name() + " heeft het verlanglijstje bijgewerkt"));
        String html = Files.readString(dir.resolve("postvak/update-1.html"));
        assertFalse((text + html).contains("Boeken"));
        assertFalse((text + html).contains("#lootje="));
        assertFalse(html.contains("href="));
        assertEquals("Boeken", exchange.ticket(link, null).recipientWishes());
        assertEquals(link, key(0));
        try (var files = Files.list(file.getParent())) {
            assertEquals(2, files.filter(f -> f.getFileName().toString().startsWith("update-")).count());
        }
        Files.delete(file);
        exchange.ticket(owner, "Boeken");
        exchange.ticket(owner, null);
        assertFalse(Files.exists(file));
        exchange.ticket(owner, "Sokken");
        Files.delete(file);
        exchange.ticket(owner, "");
        assertTrue(Files.exists(file));
        assertEquals("", exchange.ticket(link, null).recipientWishes());
    }

    @Test void deliveryFailureDoesNotLoseTheSavedWishes() throws IOException {
        exchange.start(request, 0);
        String owner = key(store.read().members().get(0).recipient());
        Files.createDirectory(dir.resolve("postvak/update-1.html"));
        assertEquals("Mok", exchange.ticket(owner, "Mok").wishes());
        assertEquals("Mok", exchange.ticket(key(0), null).recipientWishes());
    }

    @Test void all120OrdersYield24EquallyFrequentSingleCycles() {
        Map<List<Integer>, Integer> counts = new HashMap<>();
        permute(new ArrayList<>(List.of(0, 1, 2, 3, 4)), 0, counts);
        assertEquals(24, counts.size());
        assertTrue(counts.values().stream().allMatch(n -> n == 5));
    }

    @Test void differentGroupSizesAlwaysFormOneCircle() {
        for (int n : List.of(3, 4, 5, 6, 7, 12, 31, 100)) {
            for (int trial = 0; trial < 30; trial++) {
                var next = Draw.recipients(n);
                assertEquals(n, next.size());
                assertCircle(next);
            }
        }
    }

    @Test void extraParticipantsReceiveAUniqueLinkAndRemainInTheSameCircle() throws IOException {
        guests.add(new Draw.Guest("Flor", "flor@example.org"));
        guests.add(new Draw.Guest("Greet", "greet@example.org"));
        var state = exchange.start(new Draw.Request("Kerst", BigDecimal.valueOf(20), guests, "2026-12-24"), 0);
        assertEquals(7, state.deliveries().size());
        var uniqueKeys = new HashSet<String>();
        for (int i=0; i<guests.size(); i++) {
            assertTrue(uniqueKeys.add(key(i)));
            assertTrue(message(i).contains("ongeveer € 20."));
            assertEquals(guests.get(i).name(), exchange.ticket(key(i), null).name());
        }
        assertCircle(store.read().members().stream().map(ProjectStore.Member::recipient).toList());
    }

    private void assertCircle(List<Integer> next) {
        var seen = new HashSet<Integer>();
        int i = 0;
        for (int step = 0; step < next.size(); step++) {
            assertTrue(seen.add(i));
            assertNotEquals(i, next.get(i));
            assertNotEquals(i, next.get(next.get(i)));
            i = next.get(i);
        }
        assertEquals(0, i);
    }

    private void permute(List<Integer> order, int index, Map<List<Integer>, Integer> counts) {
        if (index == order.size()) {
            var next = Draw.linkCircle(order);
            counts.merge(next, 1, Integer::sum);
            assertCircle(next);
            return;
        }
        for (int i = index; i < order.size(); i++) {
            Collections.swap(order, i, index);
            permute(order, index + 1, counts);
            Collections.swap(order, i, index);
        }
    }

    @Test void mailAndViewAgreeAndWishesArePrivate() throws IOException {
        var status = exchange.start(request, 0);
        assertTrue(status.deliveries().stream().allMatch(Exchange.Delivery::sent));
        var keys = new HashSet<String>();
        for (int i = 0; i < 5; i++) {
            assertTrue(keys.add(key(i)));
            assertFalse(Files.readString(dir.resolve("trekking.json")).contains(key(i)));
            var ticket = exchange.ticket(key(i), "Wens " + guests.get(i).name());
            assertEquals(guests.get(i).name(), ticket.name());
            assertTrue(message(i).contains("Jij bent de Secret Santa van " + ticket.recipient() + "!"));
            assertTrue(message(i).contains("ongeveer € 25,50"));
        }
        for (String key : keys) {
            var ticket = exchange.ticket(key, null);
            assertEquals("Wens " + ticket.recipient(), ticket.recipientWishes());
            assertEquals("Wens " + ticket.name(), ticket.wishes());
        }
        String k = key(0);
        assertThrows(IllegalArgumentException.class, () -> exchange.ticket(k, "a".repeat(1001)));
        assertEquals("", exchange.ticket(k, "").wishes());
        assertThrows(SecurityException.class, () -> exchange.ticket(Access.issue(), ""));
    }

    @Test void sharedDeadlineIsInclusiveInBrusselsAndResendDoesNotExtendIt() throws IOException {
        var state = exchange.start(request, 0);
        var original = key(1);
        var ticket = exchange.ticket(original, "Een trui");
        var deadline = Instant.parse("2026-12-24T23:00:00Z");
        assertEquals("2026-12-24", state.exchangeDate());
        assertTrue(state.deliveries().stream().allMatch(d -> d.expires() == deadline.toEpochMilli()));
        assertEquals(deadline.toEpochMilli(), ticket.expires());
        assertTrue(message(1).contains("24 december 2026"));
        assertTrue(Files.readString(dir.resolve("postvak/mail-2.html")).contains("24 december 2026"));
        var near = new Exchange(store, mail, Clock.fixed(deadline.minusMillis(1), ZoneOffset.UTC));
        assertEquals(ticket, near.ticket(original, null));
        near.resend(1, state.version());
        assertThrows(SecurityException.class, () -> exchange.ticket(original, null));
        var renewed = key(1);
        assertEquals(ticket, near.ticket(renewed, null));
        var later = new Exchange(store, mail, Clock.fixed(deadline, ZoneOffset.UTC));
        assertTrue(later.status().expired());
        assertThrows(SecurityException.class, () -> later.ticket(renewed, null));
        assertThrows(SecurityException.class, () -> later.ticket(renewed, "te laat"));
        assertThrows(IllegalStateException.class, () -> later.resend(1, state.version()));
        assertEquals(renewed, key(1));
        assertTrue(later.close(state.version()).closed());
    }

    @Test void brusselsCalendarHandlesSummerWinterAndLeapDay() {
        assertEquals(Instant.parse("2027-03-28T22:00:00Z"), GiftDate.deadline("2027-03-28"));
        assertEquals(Instant.parse("2027-10-31T23:00:00Z"), GiftDate.deadline("2027-10-31"));
        assertEquals(Instant.parse("2028-02-29T23:00:00Z"), GiftDate.deadline("2028-02-29"));
        var late = Clock.fixed(Instant.parse("2026-12-23T23:15:00Z"), ZoneOffset.UTC);
        assertThrows(IllegalArgumentException.class, () -> GiftDate.validate("2026-12-23", late));
        GiftDate.validate("2026-12-24", late);
        GiftDate.validate("2027-12-24", late);
    }

    @Test void missingPastAndImpossibleDatesAreRejectedBeforeAnyMail() {
        for (String date : Arrays.asList(null, "", "2026-12-22", "2027-02-29", "2026-13-24", "24/12/2026")) {
            var bad = new Draw.Request("Kerst", BigDecimal.TEN, guests, date);
            assertThrows(IllegalArgumentException.class, () -> exchange.start(bad, 0));
            assertNull(store.read());
            assertFalse(Files.exists(dir.resolve("postvak")));
        }
    }

    @Test void legacyDrawsKeepAbsoluteExpiryAndPreviousRenewalPolicy() throws IOException {
        var state = exchange.start(request, 0);
        var original = key(0);
        var before = exchange.ticket(original, "Een boek");
        var file = dir.resolve("trekking.json");
        var json = new ObjectMapper();
        var old = (com.fasterxml.jackson.databind.node.ObjectNode) json.readTree(file.toFile());
        old.remove("exchangeDate");
        json.writeValue(file.toFile(), old);
        var later = new Exchange(store, mail, Clock.offset(start, Duration.ofHours(2)));
        assertNull(later.status().exchangeDate());
        var preserved = later.ticket(original, null);
        assertEquals(before.expires(), preserved.expires());
        assertEquals(before.wishes(), preserved.wishes());
        assertEquals(before.recipient(), preserved.recipient());
        later.resend(0, state.version());
        assertEquals(start.instant().plus(Duration.ofHours(170)).toEpochMilli(), later.ticket(key(0), null).expires());
    }

    @Test void failedMailCanBeRetriedAfterRestartWithoutRedrawing() throws IOException {
        failing = 2;
        assertFalse(exchange.start(request, 0).deliveries().get(2).sent());
        assertTrue(exchange.status().deliveries().get(4).sent());
        var before = store.read().members();
        var restarted = new Exchange(store, mail, start);
        assertThrows(IllegalStateException.class, () -> restarted.start(request, restarted.status().version()));
        failing = -1;
        assertTrue(restarted.resend(2, restarted.status().version()).deliveries().get(2).sent());
        for (int i = 0; i < 5; i++) assertEquals(before.get(i).recipient(), store.read().members().get(i).recipient());
        String valid = key(2);
        failing = 2;
        assertFalse(restarted.resend(2, restarted.status().version()).deliveries().get(2).sent());
        assertNotNull(restarted.ticket(valid, null));
    }

    @Test void closingErasesProjectAndBlocksAccess() throws IOException {
        exchange.start(request, 0);
        String k = key(0);
        assertTrue(exchange.close(exchange.status().version()).closed());
        assertTrue(store.read().members().isEmpty());
        assertThrows(SecurityException.class, () -> exchange.ticket(k, null));
        assertThrows(IllegalStateException.class, () -> exchange.resend(0, exchange.status().version()));
        assertThrows(IllegalStateException.class, () -> exchange.start(request, 0));
    }

    @Test void newRoundNeedsExplicitClosureAndRejectsActionsFromOldTabs() throws IOException {
        var first = exchange.start(request, 0);
        String oldLink = key(0);
        exchange.ticket(oldLink, "Een boek");
        assertThrows(IllegalStateException.class, () -> exchange.start(request, first.version()));
        var closed = exchange.close(first.version());
        assertThrows(IllegalStateException.class, () -> exchange.start(request, 0));

        var restarted = new Exchange(store, mail, start);
        var second = restarted.start(new Draw.Request("Nieuw feest", BigDecimal.TEN, guests.subList(0, 3), "2026-12-24"),
            closed.version());
        assertFalse(second.closed());
        assertEquals(3, second.deliveries().size());
        assertThrows(SecurityException.class, () -> restarted.ticket(oldLink, null));
        String freshLink = key(0);
        assertEquals("", restarted.ticket(freshLink, null).wishes());
        assertThrows(IllegalStateException.class, () -> restarted.close(first.version()));
        assertThrows(IllegalStateException.class, () -> restarted.resend(0, first.version()));
        assertEquals("Nieuw feest", restarted.ticket(freshLink, null).title());
    }

    @Test void invalidAddressesDuplicatesAndInvalidBudgetDoNotStart() {
        for (var bad : List.of(new Draw.Guest("Jan", "ADA@example.org "), new Draw.Guest("ada", "a@b.be"),
                new Draw.Guest("Jan", "a@b.be,other@b.be"), new Draw.Guest("Jan", "a@b.be\r\nBcc: other@b.be"))) {
            guests.set(1, bad);
            assertThrows(IllegalArgumentException.class, () -> exchange.start(request, 0));
        }
        assertThrows(IllegalArgumentException.class, () -> exchange.start(new Draw.Request("Kerst", BigDecimal.ZERO, guests, "2026-12-24"), 0));
        guests.set(1, new Draw.Guest("Bram", "bram@example.org"));
        for (int n=0; n<3; n++) {
            var small = new Draw.Request("Kerst", BigDecimal.TEN, guests.subList(0, n), "2026-12-24");
            assertThrows(IllegalArgumentException.class, () -> exchange.start(small, 0));
        }
        assertFalse(exchange.status().started());
    }
}

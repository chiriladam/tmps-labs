package hotel.domain.events;

import hotel.domain.booking.Booking;
import hotel.domain.models.DoubleRoom;
import hotel.domain.models.Reservation;
import hotel.domain.observers.AuditLog;
import hotel.domain.observers.HousekeepingBoard;
import org.junit.jupiter.api.Test;

import java.io.OutputStream;
import java.io.PrintStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Observer: BookingEvents (the subject) notifies every subscribed observer of each
 * booking state change, and stops notifying an observer once it unsubscribes.
 */
class BookingEventsTest {

    private static final PrintStream SILENT = new PrintStream(OutputStream.nullOutputStream());

    private final BookingEvents events = new BookingEvents();
    private final Booking booking = new Booking("RES-T1",
            new Reservation.Builder("Maria Popescu", new DoubleRoom(201),
                    LocalDate.of(2026, 11, 12), LocalDate.of(2026, 11, 15)).build(),
            events);

    /** Observer stub that only remembers what it received. */
    static class Recorder implements BookingObserver {
        final List<String> received = new ArrayList<>();

        @Override
        public void onStatusChanged(BookingStatusChange change) {
            received.add(change.toString());
        }
    }

    @Test
    void allSubscribedObserversAreNotified() {
        Recorder first = new Recorder();
        Recorder second = new Recorder();
        events.subscribe(first);
        events.subscribe(second);

        booking.confirm();

        assertEquals(List.of("RES-T1 PENDING -> CONFIRMED"), first.received);
        assertEquals(List.of("RES-T1 PENDING -> CONFIRMED"), second.received);
    }

    @Test
    void anUnsubscribedObserverIsNoLongerNotified() {
        Recorder staying = new Recorder();
        Recorder leaving = new Recorder();
        events.subscribe(staying);
        events.subscribe(leaving);

        booking.confirm();
        events.unsubscribe(leaving);
        booking.checkIn();

        assertEquals(2, staying.received.size());
        assertEquals(List.of("RES-T1 PENDING -> CONFIRMED"), leaving.received);
    }

    @Test
    void concreteObserversReactToTheSameChangeInTheirOwnWay() {
        AuditLog audit = new AuditLog(SILENT);
        HousekeepingBoard housekeeping = new HousekeepingBoard(SILENT);
        events.subscribe(audit);
        events.subscribe(housekeeping);

        booking.confirm();
        booking.checkIn();
        booking.checkOut();

        assertEquals("needs cleaning", housekeeping.statusOf(201));
        assertEquals(List.of("RES-T1 PENDING -> CONFIRMED", "RES-T1 CONFIRMED -> CHECKED_IN",
                "RES-T1 CHECKED_IN -> CHECKED_OUT"), audit.entries());
    }

    @Test
    void subscribingTheSameObserverTwiceNotifiesItOnce() {
        Recorder recorder = new Recorder();
        events.subscribe(recorder);
        events.subscribe(recorder);

        booking.confirm();

        assertEquals(1, recorder.received.size());
        assertTrue(events.isSubscribed(recorder));
    }
}

package hotel.domain.booking;

import hotel.domain.events.BookingEvents;
import hotel.domain.models.DoubleRoom;
import hotel.domain.models.Reservation;
import hotel.domain.models.Room;
import hotel.domain.service.InMemoryBookingSystem;
import hotel.domain.service.ReservationNumberGenerator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * State: the booking delegates every action to its current state, which allows only
 * its own transitions.
 */
class BookingStateTest {

    private final Room room = new DoubleRoom(201);
    private final Reservation stay = new Reservation.Builder("Maria Popescu", room,
            LocalDate.of(2026, 11, 12), LocalDate.of(2026, 11, 15)).guests(2).build();

    private Booking newBooking() {
        return new Booking("RES-T1", stay, new BookingEvents());
    }

    @Test
    void validTransitionsFollowTheLifecycle() {
        Booking booking = newBooking();
        assertEquals("PENDING", booking.status());

        booking.confirm();
        assertEquals("CONFIRMED", booking.status());
        booking.checkIn();
        assertEquals("CHECKED_IN", booking.status());
        booking.checkOut();
        assertEquals("CHECKED_OUT", booking.status());
    }

    @Test
    void forbiddenTransitionsAreRejectedAndTheStateDoesNotChange() {
        Booking booking = newBooking();
        booking.confirm();

        IllegalTransitionException e = assertThrows(IllegalTransitionException.class, booking::checkOut);
        assertEquals("cannot check out a booking that is CONFIRMED", e.getMessage());
        assertEquals("CONFIRMED", booking.status());

        booking.checkIn();
        assertThrows(IllegalTransitionException.class, booking::cancel);   // a started stay cannot be cancelled
        assertEquals("CHECKED_IN", booking.status());
    }

    @Test
    void finalStatesRefuseEveryAction() {
        Booking cancelled = newBooking();
        cancelled.cancel();

        assertThrows(IllegalTransitionException.class, cancelled::confirm);
        assertThrows(IllegalTransitionException.class, cancelled::checkIn);
        assertThrows(IllegalTransitionException.class, cancelled::checkOut);
        assertThrows(IllegalTransitionException.class, cancelled::cancel);
        assertEquals("CANCELLED", cancelled.status());
    }

    @Test
    void theStateDecidesWhetherTheRoomIsStillTaken() {
        InMemoryBookingSystem bookings =
                new InMemoryBookingSystem(ReservationNumberGenerator.getInstance(), new BookingEvents());
        bookings.addRoom(room);
        Booking first = bookings.book(stay).orElseThrow();
        first.confirm();

        assertTrue(bookings.book(stay).isEmpty(), "a confirmed booking holds the room");

        first.cancel();
        assertTrue(bookings.book(stay).isPresent(), "a cancelled booking releases the room");
    }
}

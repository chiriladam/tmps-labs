package hotel.domain.command;

import hotel.domain.booking.Booking;
import hotel.domain.booking.IllegalTransitionException;
import hotel.domain.events.BookingEvents;
import hotel.domain.models.DoubleRoom;
import hotel.domain.models.Reservation;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Command: actions are objects that the CommandHistory (invoker) runs, undoes and redoes.
 */
class CommandHistoryTest {

    private final CommandHistory history = new CommandHistory();
    private final Booking booking = new Booking("RES-T1",
            new Reservation.Builder("Maria Popescu", new DoubleRoom(201),
                    LocalDate.of(2026, 11, 12), LocalDate.of(2026, 11, 15)).build(),
            new BookingEvents());

    CommandHistoryTest() {
        booking.confirm();   // start from a paid booking
    }

    @Test
    void executingACommandAndUndoingItRestoresTheOriginalState() {
        history.run(new CheckInCommand(booking));
        assertEquals("CHECKED_IN", booking.status());

        history.undo();
        assertEquals("CONFIRMED", booking.status());
    }

    @Test
    void undoAndRedoWorkInLastInFirstOutOrder() {
        history.run(new CheckInCommand(booking));
        history.run(new CheckOutCommand(booking));

        history.undo();
        assertEquals("CHECKED_IN", booking.status());
        history.undo();
        assertEquals("CONFIRMED", booking.status());

        history.redo();
        assertEquals("CHECKED_IN", booking.status());
        assertEquals(List.of("check in RES-T1"), history.history());
    }

    @Test
    void aForbiddenCommandIsNotRecorded() {
        assertThrows(IllegalTransitionException.class, () -> history.run(new CheckOutCommand(booking)));

        assertEquals("CONFIRMED", booking.status());
        assertTrue(history.history().isEmpty());
        assertTrue(history.undo().isEmpty(), "nothing to undo");
    }

    @Test
    void undoingACancellationGivesTheBookingBack() {
        history.run(new CancelBookingCommand(booking));
        assertEquals("CANCELLED", booking.status());

        history.undo();
        assertEquals("CONFIRMED", booking.status());
        assertTrue(booking.holdsRoom());
    }
}

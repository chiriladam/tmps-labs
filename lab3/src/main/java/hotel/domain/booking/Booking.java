package hotel.domain.booking;

import hotel.domain.events.BookingEvents;
import hotel.domain.events.BookingStatusChange;
import hotel.domain.models.Reservation;

/**
 * Context of the State pattern: a reservation that has been given a confirmation code
 * and moves through a lifecycle (PENDING -> CONFIRMED -> CHECKED_IN -> CHECKED_OUT,
 * or CANCELLED). The booking does not decide what is allowed: it delegates every
 * action to its current state object. Every change is published to the observers.
 */
public class Booking {

    private final String code;
    private final Reservation reservation;
    private final BookingEvents events;
    private BookingState state = new PendingState();

    public Booking(String code, Reservation reservation, BookingEvents events) {
        this.code = code;
        this.reservation = reservation;
        this.events = events;
    }

    public String code() { return code; }
    public Reservation reservation() { return reservation; }
    public BookingState state() { return state; }
    public String status() { return state.name(); }
    public boolean holdsRoom() { return state.holdsRoom(); }

    // the actions only delegate: the current state decides what happens
    public void confirm() { state.confirm(this); }
    public void checkIn() { state.checkIn(this); }
    public void checkOut() { state.checkOut(this); }
    public void cancel() { state.cancel(this); }

    // called only by the state classes (same package) to move to the next state
    void changeState(BookingState next) {
        moveTo(next, false);
    }

    /**
     * Used by commands to undo an action: puts back the state the booking had before.
     * It deliberately skips the transition rules, because it goes back in history
     * instead of forward. Observers are told that the change was an undo.
     */
    public void rollbackTo(BookingState previous) {
        moveTo(previous, true);
    }

    private void moveTo(BookingState next, boolean undo) {
        BookingState previous = state;
        state = next;
        events.publish(new BookingStatusChange(code, reservation.getGuestName(),
                reservation.getRoom().getNumber(), previous.name(), next.name(), undo));
    }

    @Override
    public String toString() {
        return String.format("%s | %-14s | room %d (%s) | %s -> %s | %s", code, reservation.getGuestName(),
                reservation.getRoom().getNumber(), reservation.getRoom().getType(),
                reservation.getCheckIn(), reservation.getCheckOut(), state.name());
    }
}

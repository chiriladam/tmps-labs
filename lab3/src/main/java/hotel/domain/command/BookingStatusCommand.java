package hotel.domain.command;

import hotel.domain.booking.Booking;
import hotel.domain.booking.BookingState;

/**
 * Common part of the commands that move a booking to another state.
 * The command does not contain the business rules: it asks the receiver (the Booking,
 * which asks its current state) to perform the action. It only remembers the state
 * before the action, so undo() can put it back.
 */
public abstract class BookingStatusCommand implements BookingCommand {

    protected final Booking booking;   // the receiver
    private BookingState stateBefore;

    protected BookingStatusCommand(Booking booking) {
        this.booking = booking;
    }

    // the one call on the receiver that each concrete command makes
    protected abstract void perform();

    protected abstract String action();

    @Override
    public void execute() {
        BookingState before = booking.state();
        perform();                 // may throw: then nothing changed and nothing is remembered
        stateBefore = before;
    }

    @Override
    public void undo() {
        if (stateBefore == null) {
            throw new IllegalStateException("'" + description() + "' was never executed");
        }
        booking.rollbackTo(stateBefore);
    }

    @Override
    public String description() {
        return action() + " " + booking.code();
    }
}

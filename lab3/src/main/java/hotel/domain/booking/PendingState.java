package hotel.domain.booking;

/**
 * The room is reserved but not paid yet. Payment confirms it; a failed payment cancels it.
 */
public class PendingState implements BookingState {

    @Override
    public String name() {
        return "PENDING";
    }

    @Override
    public boolean holdsRoom() {
        return true;
    }

    @Override
    public void confirm(Booking booking) {
        booking.changeState(new ConfirmedState());
    }

    @Override
    public void cancel(Booking booking) {
        booking.changeState(new CancelledState());
    }
}

package hotel.domain.booking;

/**
 * Paid and waiting for the guest to arrive. The guest can check in, or the booking
 * can still be cancelled.
 */
public class ConfirmedState implements BookingState {

    @Override
    public String name() {
        return "CONFIRMED";
    }

    @Override
    public boolean holdsRoom() {
        return true;
    }

    @Override
    public void checkIn(Booking booking) {
        booking.changeState(new CheckedInState());
    }

    @Override
    public void cancel(Booking booking) {
        booking.changeState(new CancelledState());
    }
}

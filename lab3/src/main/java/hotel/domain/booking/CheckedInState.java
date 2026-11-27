package hotel.domain.booking;

/**
 * The guest is in the room. The only way forward is to check out; a stay that has
 * started can no longer be cancelled.
 */
public class CheckedInState implements BookingState {

    @Override
    public String name() {
        return "CHECKED_IN";
    }

    @Override
    public boolean holdsRoom() {
        return true;
    }

    @Override
    public void checkOut(Booking booking) {
        booking.changeState(new CheckedOutState());
    }
}

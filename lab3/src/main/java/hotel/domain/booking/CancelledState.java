package hotel.domain.booking;

/**
 * The booking was cancelled (final state). The room is released for other guests;
 * every action is refused.
 */
public class CancelledState implements BookingState {

    @Override
    public String name() {
        return "CANCELLED";
    }

    @Override
    public boolean holdsRoom() {
        return false;
    }
}

package hotel.domain.booking;

/**
 * The stay is over (final state). The room is free again; every action is refused.
 */
public class CheckedOutState implements BookingState {

    @Override
    public String name() {
        return "CHECKED_OUT";
    }

    @Override
    public boolean holdsRoom() {
        return false;
    }
}

package hotel.domain.booking;

/**
 * State: one stage of a booking's lifecycle. Every action is refused by default;
 * each concrete state overrides only the actions that are allowed in it and decides
 * which state comes next.
 */
public interface BookingState {

    String name();

    // true while the room is blocked for the booking's dates
    boolean holdsRoom();

    default void confirm(Booking booking) {
        throw new IllegalTransitionException(name(), "confirm");
    }

    default void checkIn(Booking booking) {
        throw new IllegalTransitionException(name(), "check in");
    }

    default void checkOut(Booking booking) {
        throw new IllegalTransitionException(name(), "check out");
    }

    default void cancel(Booking booking) {
        throw new IllegalTransitionException(name(), "cancel");
    }
}

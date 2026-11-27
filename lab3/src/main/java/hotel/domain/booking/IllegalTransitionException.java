package hotel.domain.booking;

/**
 * Thrown when an action is not allowed in the booking's current state,
 * e.g. checking out a booking that was never checked in.
 */
public class IllegalTransitionException extends RuntimeException {

    public IllegalTransitionException(String state, String action) {
        super("cannot " + action + " a booking that is " + state);
    }
}

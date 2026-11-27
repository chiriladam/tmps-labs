package hotel.domain.command;

/**
 * Command: one front-desk action turned into an object, so it can be kept in a
 * history, undone and redone.
 */
public interface BookingCommand {

    // performs the action; throws IllegalTransitionException if the booking's state forbids it
    void execute();

    // reverts exactly what execute() did
    void undo();

    // e.g. "check in RES-0001", used in the history listing
    String description();
}

package hotel.domain.command;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/**
 * Invoker: runs commands and keeps them, so the front desk can undo and redo them
 * in the right (last-in, first-out) order. It only knows the BookingCommand interface.
 */
public class CommandHistory {

    private final Deque<BookingCommand> done = new ArrayDeque<>();
    private final Deque<BookingCommand> undone = new ArrayDeque<>();

    // a command that fails (forbidden transition) is not recorded
    public void run(BookingCommand command) {
        command.execute();
        done.push(command);
        undone.clear();   // a new action makes the old "redo" branch meaningless
    }

    public Optional<BookingCommand> undo() {
        if (done.isEmpty()) {
            return Optional.empty();
        }
        BookingCommand command = done.pop();
        command.undo();
        undone.push(command);
        return Optional.of(command);
    }

    public Optional<BookingCommand> redo() {
        if (undone.isEmpty()) {
            return Optional.empty();
        }
        BookingCommand command = undone.pop();
        command.execute();
        done.push(command);
        return Optional.of(command);
    }

    // oldest first
    public List<String> history() {
        List<String> descriptions = new ArrayList<>();
        done.descendingIterator().forEachRemaining(c -> descriptions.add(c.description()));
        return descriptions;
    }
}

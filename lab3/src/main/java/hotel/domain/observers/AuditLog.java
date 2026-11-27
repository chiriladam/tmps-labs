package hotel.domain.observers;

import hotel.domain.events.BookingObserver;
import hotel.domain.events.BookingStatusChange;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Observer that records every status change, including undos, so the manager can
 * see later who changed what.
 */
public class AuditLog implements BookingObserver {

    private final PrintStream out;
    private final List<String> entries = new ArrayList<>();

    public AuditLog(PrintStream out) {
        this.out = out;
    }

    @Override
    public void onStatusChanged(BookingStatusChange change) {
        entries.add(change.toString());
        out.println("  [audit] " + change);
    }

    public List<String> entries() {
        return List.copyOf(entries);
    }
}

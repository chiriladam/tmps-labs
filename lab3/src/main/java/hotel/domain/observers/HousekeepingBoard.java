package hotel.domain.observers;

import hotel.domain.events.BookingObserver;
import hotel.domain.events.BookingStatusChange;

import java.io.PrintStream;
import java.util.Map;
import java.util.TreeMap;

/**
 * Observer that keeps the housekeeping board up to date: a room is "occupied" while
 * the guest is checked in and "needs cleaning" after check-out. Changes that do not
 * concern housekeeping (e.g. a new confirmed booking) are ignored.
 */
public class HousekeepingBoard implements BookingObserver {

    private final PrintStream out;
    private final Map<Integer, String> rooms = new TreeMap<>();

    public HousekeepingBoard(PrintStream out) {
        this.out = out;
    }

    @Override
    public void onStatusChanged(BookingStatusChange change) {
        String status = switch (change.to()) {
            case "CHECKED_IN" -> "occupied";
            case "CHECKED_OUT" -> "needs cleaning";
            default -> change.from().equals("CHECKED_IN") ? "free" : null;   // e.g. a check-in was undone
        };
        if (status != null) {
            rooms.put(change.roomNumber(), status);
            out.println("  [housekeeping] room " + change.roomNumber() + ": " + status);
        }
    }

    public String statusOf(int roomNumber) {
        return rooms.getOrDefault(roomNumber, "free");
    }
}

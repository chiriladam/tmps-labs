package hotel.domain.events;

/**
 * What observers receive when a booking changes state: a read-only snapshot of the change.
 * Observers get data, not the Booking itself, so they cannot trigger new transitions
 * while they are being notified (no endless update loops).
 *
 * @param undo true when the change is an undo of an earlier command
 */
public record BookingStatusChange(String code, String guestName, int roomNumber,
                                  String from, String to, boolean undo) {

    @Override
    public String toString() {
        return code + " " + from + " -> " + to + (undo ? " (undo)" : "");
    }
}

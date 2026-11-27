package hotel.domain.events;

/**
 * Observer: anything that wants to react when a booking changes state
 * (guest messages, housekeeping, audit, ...). The subject only knows this interface.
 */
public interface BookingObserver {

    void onStatusChanged(BookingStatusChange change);
}

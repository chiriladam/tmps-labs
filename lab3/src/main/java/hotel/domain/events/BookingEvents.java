package hotel.domain.events;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Subject: keeps the list of subscribed observers and notifies all of them when a
 * booking changes state. There is one BookingEvents for the whole hotel, so an observer
 * subscribes once and hears about every booking. Observers can subscribe and
 * unsubscribe at any time while the program runs.
 */
public class BookingEvents {

    // copy-on-write: an observer may unsubscribe while a notification is running
    private final List<BookingObserver> observers = new CopyOnWriteArrayList<>();

    public void subscribe(BookingObserver observer) {
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void unsubscribe(BookingObserver observer) {
        observers.remove(observer);
    }

    public boolean isSubscribed(BookingObserver observer) {
        return observers.contains(observer);
    }

    // the notify loop: every subscribed observer gets the same change, in subscription order
    public void publish(BookingStatusChange change) {
        for (BookingObserver observer : observers) {
            observer.onStatusChanged(change);
        }
    }
}

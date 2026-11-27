package hotel.domain.observers;

import hotel.domain.events.BookingObserver;
import hotel.domain.events.BookingStatusChange;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Observer that sends the guest a short message (simulated SMS) for every change
 * of their booking.
 */
public class GuestMessenger implements BookingObserver {

    private final PrintStream out;
    private final List<String> sent = new ArrayList<>();

    public GuestMessenger(PrintStream out) {
        this.out = out;
    }

    @Override
    public void onStatusChanged(BookingStatusChange change) {
        String text = change.undo()
                ? "Correction: booking " + change.code() + " is " + change.to() + " again."
                : switch (change.to()) {
                    case "CONFIRMED" -> "Booking " + change.code() + " is confirmed. See you soon!";
                    case "CHECKED_IN" -> "Welcome! Room " + change.roomNumber() + " is ready for you.";
                    case "CHECKED_OUT" -> "Thank you for staying with us. Have a safe trip!";
                    case "CANCELLED" -> "Booking " + change.code() + " has been cancelled.";
                    default -> "Booking " + change.code() + " is now " + change.to() + ".";
                };
        sent.add(text);
        out.println("  [sms -> " + change.guestName() + "] " + text);
    }

    public List<String> sent() {
        return List.copyOf(sent);
    }
}

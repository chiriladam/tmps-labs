package hotel.domain.command;

import hotel.domain.booking.Booking;

public class CheckInCommand extends BookingStatusCommand {

    public CheckInCommand(Booking booking) {
        super(booking);
    }

    @Override
    protected void perform() {
        booking.checkIn();
    }

    @Override
    protected String action() {
        return "check in";
    }
}

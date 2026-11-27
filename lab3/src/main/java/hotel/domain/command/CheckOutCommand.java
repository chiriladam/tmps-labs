package hotel.domain.command;

import hotel.domain.booking.Booking;

public class CheckOutCommand extends BookingStatusCommand {

    public CheckOutCommand(Booking booking) {
        super(booking);
    }

    @Override
    protected void perform() {
        booking.checkOut();
    }

    @Override
    protected String action() {
        return "check out";
    }
}

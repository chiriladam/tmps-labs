package hotel.domain.command;

import hotel.domain.booking.Booking;

public class CancelBookingCommand extends BookingStatusCommand {

    public CancelBookingCommand(Booking booking) {
        super(booking);
    }

    @Override
    protected void perform() {
        booking.cancel();
    }

    @Override
    protected String action() {
        return "cancel";
    }
}

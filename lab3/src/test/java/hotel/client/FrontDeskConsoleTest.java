package hotel.client;

import hotel.domain.models.Guest;
import hotel.domain.models.RoomType;
import hotel.domain.payment.CashPayment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The patterns working together on one path, driven by user input:
 * typed line -> Command (CommandHistory) -> State transition -> Observers notified.
 */
class FrontDeskConsoleTest {

    private final ByteArrayOutputStream output = new ByteArrayOutputStream();
    private Hotel hotel;
    private String code;

    @BeforeEach
    void openHotelWithOneConfirmedBooking() {
        hotel = HotelConfiguration.create(new PrintStream(output, true, StandardCharsets.UTF_8));
        hotel.frontDesk().openRoom(RoomType.DOUBLE, 201);
        code = hotel.frontDesk().bookRoom(new Guest("Maria Popescu", false), RoomType.DOUBLE,
                LocalDate.of(2026, 11, 12), LocalDate.of(2026, 11, 15), 2, new CashPayment()).reservationCode();
        output.reset();
    }

    private String status() {
        return hotel.frontDesk().findBooking(code).orElseThrow().status();
    }

    private String printed() {
        return output.toString(StandardCharsets.UTF_8);
    }

    @Test
    void aTypedCommandChangesTheStateAndEveryObserverHearsIt() {
        hotel.console().handle("check-in " + code);

        assertEquals("CHECKED_IN", status());
        assertTrue(printed().contains("[audit] " + code + " CONFIRMED -> CHECKED_IN"));
        assertTrue(printed().contains("[housekeeping] room 201: occupied"));
        assertTrue(printed().contains("[sms -> Maria Popescu] Welcome!"));
    }

    @Test
    void observersCanBeSwitchedOffAndOnAtRuntime() {
        hotel.console().handle("unsubscribe guest");
        hotel.console().handle("check-in " + code);
        assertFalse(printed().contains("[sms"), "the guest messenger was unsubscribed");

        hotel.console().handle("subscribe guest");
        hotel.console().handle("check-out " + code);
        assertTrue(printed().contains("[sms -> Maria Popescu] Thank you"));
    }

    @Test
    void interactiveInputIsUndoneAndForbiddenActionsAreReported() {
        String typed = "check-in " + code + "\nundo\ncheck-out " + code + "\nquit\n";
        hotel.console().runInteractive(new ByteArrayInputStream(typed.getBytes(StandardCharsets.UTF_8)));

        assertEquals("CONFIRMED", status());
        assertTrue(printed().contains("(undo)"));
        assertTrue(printed().contains("! not allowed: cannot check out a booking that is CONFIRMED"));
    }

    @Test
    void unknownBookingsAndCommandsDoNotCrashTheTerminal() {
        hotel.console().handle("check-in RES-9999");
        hotel.console().handle("teleport " + code);

        assertTrue(printed().contains("! no booking 'RES-9999'"));
        assertTrue(printed().contains("! unknown command 'teleport'"));
        assertEquals("CONFIRMED", status());
    }
}

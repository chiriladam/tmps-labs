package hotel.client;

import hotel.domain.models.Guest;
import hotel.domain.models.RoomType;
import hotel.domain.payment.CardPayment;
import hotel.domain.payment.CashPayment;
import hotel.domain.service.FrontDesk;
import hotel.external.payflow.PayFlowClient;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/**
 * The only client. It books a few stays through the FrontDesk and then uses the
 * front-desk terminal: a fixed script by default, or the user's own input with
 * --interactive.
 */
public class Main {

    // the scripted demo: the same lines a receptionist could type in interactive mode
    private static final List<String> SCRIPT = List.of(
            "list",
            "check-in RES-0001",
            "check-in RES-0002",
            "check-out RES-0001",
            "undo",
            "redo",
            "cancel RES-0004",
            "undo",
            "check-out RES-0004",
            "check-in RES-0003",
            "unsubscribe guest",
            "check-out RES-0002",
            "subscribe guest",
            "history",
            "list");

    public static void main(String[] args) {
        boolean interactive = Arrays.asList(args).contains("--interactive");
        Hotel hotel = HotelConfiguration.create(System.out);
        FrontDesk frontDesk = hotel.frontDesk();

        System.out.println("=== Opening the hotel ===");
        frontDesk.openRoom(RoomType.SINGLE, 101);
        frontDesk.openRoom(RoomType.SINGLE, 102);
        frontDesk.openRoom(RoomType.DOUBLE, 201);
        frontDesk.openRoom(RoomType.DOUBLE, 202);
        frontDesk.openRoom(RoomType.SUITE, 301);
        frontDesk.rooms().forEach(System.out::println);

        System.out.println();
        System.out.println("=== Bookings through the front desk (Facade; observers hear every state change) ===");
        PayFlowClient payFlow = new PayFlowClient();   // simulated card payment gateway
        Guest maria = new Guest("Maria Popescu", false);
        Guest ion = new Guest("Ion Rusu", true);
        Guest elena = new Guest("Elena Ciobanu", false);
        LocalDate nov10 = LocalDate.of(2026, 11, 10);
        LocalDate nov12 = LocalDate.of(2026, 11, 12);
        LocalDate nov13 = LocalDate.of(2026, 11, 13);   // a Friday
        LocalDate nov15 = LocalDate.of(2026, 11, 15);

        System.out.println(frontDesk.bookRoom(maria, RoomType.DOUBLE, nov12, nov15, 2, new CardPayment(payFlow, "tok_visa_4242")));
        System.out.println(frontDesk.bookWeekendGetaway(ion, nov13, new CashPayment()));
        System.out.println(frontDesk.bookBusinessTrip(elena, nov10, 2, new CardPayment(payFlow, "tok_visa_0000")));
        System.out.println(frontDesk.bookBusinessTrip(elena, nov10, 2, new CashPayment()));

        System.out.println();
        System.out.println("=== Front desk terminal (Command -> State -> Observer) ===");
        if (interactive) {
            hotel.console().runInteractive(System.in);
        } else {
            hotel.console().runScript(SCRIPT);
        }
    }
}

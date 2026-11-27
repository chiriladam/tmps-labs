package hotel.client;

import hotel.domain.booking.Booking;
import hotel.domain.builder.ReservationDirector;
import hotel.domain.calendar.IcsCalendarExporter;
import hotel.domain.command.BookingCommand;
import hotel.domain.command.CancelBookingCommand;
import hotel.domain.command.CheckInCommand;
import hotel.domain.command.CheckOutCommand;
import hotel.domain.command.CommandHistory;
import hotel.domain.events.BookingEvents;
import hotel.domain.events.BookingObserver;
import hotel.domain.factory.DoubleRoomFactory;
import hotel.domain.factory.RoomFactory;
import hotel.domain.factory.SingleRoomFactory;
import hotel.domain.factory.SuiteFactory;
import hotel.domain.models.Guest;
import hotel.domain.models.RoomType;
import hotel.domain.observers.AuditLog;
import hotel.domain.observers.GuestMessenger;
import hotel.domain.observers.HousekeepingBoard;
import hotel.domain.pricing.LoyaltyDiscount;
import hotel.domain.pricing.PricingPolicy;
import hotel.domain.pricing.PricingRule;
import hotel.domain.pricing.RuleBasedPricingPolicy;
import hotel.domain.pricing.TouristTax;
import hotel.domain.pricing.WeekendSurcharge;
import hotel.domain.service.FrontDesk;
import hotel.domain.service.InMemoryBookingSystem;
import hotel.domain.service.ReservationNumberGenerator;

import java.io.PrintStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * The composition root: the only place that knows the concrete classes and wires them
 * together. Everything else depends on interfaces. A new pricing rule, front-desk
 * command or observer is a new class plus one line here.
 */
public final class HotelConfiguration {

    private HotelConfiguration() {
    }

    // the order matters: the tourist tax is added last, so taxes are never discounted
    public static PricingPolicy standardPricing() {
        return new RuleBasedPricingPolicy(List.of(
                PricingRule.always(WeekendSurcharge::new),
                PricingRule.when(Guest::loyaltyMember, LoyaltyDiscount::new),
                PricingRule.always(TouristTax::new)));
    }

    // the commands the front-desk terminal understands: "<name> <booking code>"
    public static Map<String, Function<Booking, BookingCommand>> frontDeskCommands() {
        Map<String, Function<Booking, BookingCommand>> commands = new LinkedHashMap<>();
        commands.put("check-in", CheckInCommand::new);
        commands.put("check-out", CheckOutCommand::new);
        commands.put("cancel", CancelBookingCommand::new);
        return commands;
    }

    public static Hotel create(PrintStream out) {
        // Observer: one event channel for the whole hotel, with three subscribers to start with
        BookingEvents events = new BookingEvents();
        Map<String, BookingObserver> observers = new LinkedHashMap<>();
        observers.put("audit", new AuditLog(out));
        observers.put("housekeeping", new HousekeepingBoard(out));
        observers.put("guest", new GuestMessenger(out));
        observers.values().forEach(events::subscribe);

        Map<RoomType, RoomFactory> roomFactories = Map.of(
                RoomType.SINGLE, new SingleRoomFactory(),
                RoomType.DOUBLE, new DoubleRoomFactory(),
                RoomType.SUITE, new SuiteFactory());
        FrontDesk frontDesk = new FrontDesk(
                new InMemoryBookingSystem(ReservationNumberGenerator.getInstance(), events),
                roomFactories,
                new ReservationDirector(),
                standardPricing(),
                new IcsCalendarExporter());

        FrontDeskConsole console = new FrontDeskConsole(frontDesk, new CommandHistory(),
                frontDeskCommands(), events, observers, out);
        return new Hotel(frontDesk, console);
    }
}

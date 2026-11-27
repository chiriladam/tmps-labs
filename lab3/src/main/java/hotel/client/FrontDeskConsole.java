package hotel.client;

import hotel.domain.booking.Booking;
import hotel.domain.booking.IllegalTransitionException;
import hotel.domain.command.BookingCommand;
import hotel.domain.command.CommandHistory;
import hotel.domain.events.BookingEvents;
import hotel.domain.events.BookingObserver;
import hotel.domain.service.FrontDesk;

import java.io.InputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;
import java.util.function.Function;

/**
 * The front-desk terminal: reads lines like "check-in RES-0001", turns them into
 * Command objects and runs them through the CommandHistory (the invoker). It also lets
 * the user subscribe and unsubscribe observers while the program runs.
 * Booking commands are looked up in a registry, so a new command is a new class plus
 * one entry in HotelConfiguration; this class does not change.
 */
public class FrontDeskConsole {

    private final FrontDesk frontDesk;
    private final CommandHistory history;
    private final Map<String, Function<Booking, BookingCommand>> commands;
    private final BookingEvents events;
    private final Map<String, BookingObserver> observers;
    private final PrintStream out;

    public FrontDeskConsole(FrontDesk frontDesk, CommandHistory history,
                            Map<String, Function<Booking, BookingCommand>> commands,
                            BookingEvents events, Map<String, BookingObserver> observers, PrintStream out) {
        this.frontDesk = frontDesk;
        this.history = history;
        this.commands = Map.copyOf(commands);
        this.events = events;
        this.observers = observers;
        this.out = out;
    }

    // runs a fixed list of lines, echoing each one (the scripted demo)
    public void runScript(List<String> lines) {
        for (String line : lines) {
            out.println("> " + line);
            if (!handle(line)) {
                return;
            }
        }
    }

    // reads lines typed by the user until "quit" or the end of the input
    public void runInteractive(InputStream in) {
        out.println("Front desk terminal. Type 'help' for the list of commands.");
        Scanner scanner = new Scanner(in);
        while (true) {
            out.print("> ");
            out.flush();
            if (!scanner.hasNextLine() || !handle(scanner.nextLine())) {
                return;
            }
        }
    }

    // executes one line; returns false when the user wants to quit
    public boolean handle(String line) {
        String[] words = line.trim().split("\\s+");
        String verb = words[0].toLowerCase();
        String argument = words.length > 1 ? words[1] : "";
        switch (verb) {
            case "" -> { }
            case "quit", "exit" -> { return false; }
            case "help" -> printHelp();
            case "list" -> frontDesk.bookings().forEach(b -> out.println("  " + b));
            case "history" -> printHistory();
            case "undo" -> history.undo().ifPresentOrElse(
                    c -> out.println("  undone: " + c.description()), () -> out.println("  nothing to undo"));
            case "redo" -> redo();
            case "subscribe" -> subscribe(argument, true);
            case "unsubscribe" -> subscribe(argument, false);
            default -> runBookingCommand(verb, argument);
        }
        return true;
    }

    private void runBookingCommand(String verb, String code) {
        Function<Booking, BookingCommand> factory = commands.get(verb);
        if (factory == null) {
            out.println("  ! unknown command '" + verb + "' (type 'help')");
            return;
        }
        Optional<Booking> booking = frontDesk.findBooking(code.toUpperCase());
        if (booking.isEmpty()) {
            out.println("  ! no booking '" + code + "'");
            return;
        }
        BookingCommand command = factory.apply(booking.get());
        try {
            history.run(command);
            out.println("  ok: " + command.description());
        } catch (IllegalTransitionException e) {
            out.println("  ! not allowed: " + e.getMessage());
        }
    }

    private void redo() {
        try {
            history.redo().ifPresentOrElse(
                    c -> out.println("  redone: " + c.description()), () -> out.println("  nothing to redo"));
        } catch (IllegalTransitionException e) {
            out.println("  ! cannot redo: " + e.getMessage());
        }
    }

    private void subscribe(String name, boolean on) {
        BookingObserver observer = observers.get(name.toLowerCase());
        if (observer == null) {
            out.println("  ! unknown observer '" + name + "', choose one of " + observers.keySet());
            return;
        }
        if (on) {
            events.subscribe(observer);
        } else {
            events.unsubscribe(observer);
        }
        out.println("  " + name + (on ? " subscribed" : " unsubscribed"));
    }

    private void printHistory() {
        List<String> done = history.history();
        if (done.isEmpty()) {
            out.println("  (empty)");
        }
        for (int i = 0; i < done.size(); i++) {
            out.println("  " + (i + 1) + ". " + done.get(i));
        }
    }

    private void printHelp() {
        out.println("  " + String.join(" | ", commands.keySet().stream().sorted().toList()) + "  <code>");
        out.println("  undo | redo | history | list");
        out.println("  subscribe <observer> | unsubscribe <observer>   observers: " + observers.keySet());
        out.println("  quit");
    }
}

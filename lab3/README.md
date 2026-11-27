# Lab 3 — Behavioral Design Patterns

**Author:** Macari Chiril-Adam, FAF-243<br>
**Checked by:** asist. univ. Istrati Daniel<br>
**Course:** Techniques and Mechanisms of Software Design

The hotel booking system from Labs 1 and 2, extended with the lifecycle of a booking and a front-desk terminal. Three behavioral patterns work on one path:

- **Command**: front-desk actions (`check-in`, `check-out`, `cancel`) are command objects run by a `CommandHistory` with **undo** and **redo**
- **State**: a `Booking` moves through `PENDING → CONFIRMED → CHECKED_IN → CHECKED_OUT` (or `CANCELLED`); each state class allows only its own transitions
- **Observer**: every change is published by `BookingEvents` to the `AuditLog`, the `HousekeepingBoard` and the `GuestMessenger`, which can be subscribed and unsubscribed at runtime

The Lab 1 and Lab 2 patterns (Singleton, Factory Method, Builder, Facade, Decorator, Adapter) still create, price and book the stays.

📄 **The full report is in [REPORT.md](REPORT.md)**: domain, class diagrams, code, tests and conclusions.

---

## Requirements

- JDK 17 or newer
- Nothing else: the Maven Wrapper (`mvnw` / `mvnw.cmd`) downloads Maven and the libraries on the first run.

## Build, test and run

All commands are run from the `lab3` folder. On Windows use `mvnw.cmd` instead of `./mvnw`.

```bash
./mvnw test                                             # all unit tests (28: Lab 3 + Lab 2)
./mvnw -q compile exec:java                             # scripted demo
./mvnw -q compile exec:java -Dexec.args="--interactive" # type the commands yourself
```

In interactive mode the hotel opens with four bookings (`RES-0001` … `RES-0004`) and you can type:

```
check-in <code> | check-out <code> | cancel <code>
undo | redo | history | list
subscribe <observer> | unsubscribe <observer>      observers: audit, housekeeping, guest
help | quit
```

**IntelliJ IDEA:** File → Open… → select `lab3/pom.xml` → *Open as Project*. Run `src/main/java/hotel/client/Main.java` (add `--interactive` as a program argument in the run configuration for the terminal), or right-click `src/test/java` → *Run 'All Tests'*.

## Project structure

```
lab3/
├── pom.xml, mvnw, mvnw.cmd, .mvn/      Maven build + wrapper
├── REPORT.md                           the laboratory report
├── diagrams/                           Mermaid sources + PNG images
└── src/
    ├── main/java/hotel/
    │   ├── client/                     Main, FrontDeskConsole (terminal), HotelConfiguration (wiring)
    │   └── domain/
    │       ├── booking/                Booking + BookingState and 5 states        (State)
    │       ├── command/                BookingCommand, 3 commands, CommandHistory (Command)
    │       ├── events/                 BookingEvents, BookingObserver, BookingStatusChange (Observer)
    │       ├── observers/              AuditLog, HousekeepingBoard, GuestMessenger
    │       ├── service/                FrontDesk (Facade), BookingSystem, ReservationNumberGenerator
    │       ├── models/ factory/ builder/      Lab 1
    │       └── pricing/ calendar/ payment/    Lab 2
    └── test/java/hotel/                unit tests, one class per pattern + the combined path
```

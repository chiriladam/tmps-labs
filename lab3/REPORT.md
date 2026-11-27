# Behavioral Design Patterns

## Author: Macari Chiril-Adam, FAF-243

**Checked by:** asist. univ. Istrati Daniel<br>
**Course:** Techniques and Mechanisms of Software Design<br>
**Laboratory Work No.3:** Behavioral Design Patterns<br>
**Patterns implemented:** State, Command, Observer<br>
**Language:** Java 17, Maven (JUnit 5 for tests)

---

## 1. Domain Description

The application is the **hotel booking system** from Laboratory Works No.1 and No.2, extended with what happens to a booking *after* it is made. A booking now has a **lifecycle**: it is created as *pending*, becomes *confirmed* when it is paid, the guest *checks in* and *checks out*, or the booking is *cancelled*. The receptionist works at a **front-desk terminal** where they type actions such as `check-in RES-0001`, and can **undo** and **redo** them. Every change of a booking is announced to the parts of the hotel that care: the **audit log**, the **housekeeping board** (which rooms are occupied or need cleaning) and the **guest** (a simulated SMS).

| Pattern | Where | Real problem it solves here |
|---|---|---|
| **State** | `Booking` (context) + `PendingState`, `ConfirmedState`, `CheckedInState`, `CheckedOutState`, `CancelledState` | What a booking may do depends on where it is in its lifecycle (you cannot check out before checking in, or cancel a stay that has started). Without the pattern this becomes a growing `switch` over a status field in every method. |
| **Command** | `BookingCommand` + `CheckInCommand`, `CheckOutCommand`, `CancelBookingCommand`, invoker `CommandHistory` | Front-desk actions must be **undoable** (a receptionist checks out the wrong guest) and listed in a history. Turning each action into an object that remembers how to revert itself makes that possible. |
| **Observer** | `BookingEvents` (subject) + `BookingObserver` + `AuditLog`, `HousekeepingBoard`, `GuestMessenger` | Several independent parts of the hotel must react to every booking change. The booking should not know who they are, and they must be able to join or leave while the program runs. |

The patterns **work on one execution path**. A line typed at the terminal becomes a Command, the command asks the Booking to change its State, and the Booking publishes the change to the Observers:

`FrontDeskConsole → CommandHistory.run() → CheckInCommand.execute() → Booking.checkIn() → ConfirmedState.checkIn() → Booking.changeState() → BookingEvents.publish() → AuditLog / HousekeepingBoard / GuestMessenger`

The patterns from the previous labs are still used and create the objects the behavioral patterns work with. The **Facade** `FrontDesk` books a stay and now drives the State pattern itself: a successful payment calls `booking.confirm()`, a declined card calls `booking.cancel()`. Rooms still come from the **Factory Method**, reservations from the **Builder**, confirmation codes from the **Singleton**, prices from the **Decorator** chain and calendar invites from the **Adapter**.

![Figure 1. Architecture of the hotel booking system with the behavioral patterns](diagrams/1-architecture.png)

*Figure 1. Architecture (orange: Command, blue: State, green: Observer). Every diagram also exists as a PNG in [`diagrams/`](diagrams), rendered from its Mermaid source (`.mmd`).*

### Project structure

```
lab3/
├── pom.xml, mvnw, mvnw.cmd               Maven build + wrapper (no Maven install needed)
├── README.md                             build, run and test instructions
├── REPORT.md                             this report
├── diagrams/                             Mermaid sources + rendered PNGs
└── src/
    ├── main/java/hotel/
    │   ├── client/
    │   │   ├── Main.java                 the only client: books stays, then runs the terminal
    │   │   ├── FrontDeskConsole.java     terminal: typed line -> command, subscribe/unsubscribe
    │   │   ├── HotelConfiguration.java   composition root: wires the concrete classes
    │   │   └── Hotel.java                FrontDesk + console, returned by the configuration
    │   └── domain/
    │       ├── booking/                  Booking (Context), BookingState + 5 states,
    │       │                             IllegalTransitionException          (State)
    │       ├── command/                  BookingCommand, BookingStatusCommand, CheckInCommand,
    │       │                             CheckOutCommand, CancelBookingCommand,
    │       │                             CommandHistory                      (Command)
    │       ├── events/                   BookingEvents (Subject), BookingObserver,
    │       │                             BookingStatusChange                 (Observer)
    │       ├── observers/                AuditLog, HousekeepingBoard, GuestMessenger
    │       ├── service/                  FrontDesk (Facade), BookingSystem, ReservationNumberGenerator
    │       ├── models/ factory/ builder/ Lab 1 (Room + factories, Reservation + Builder)
    │       ├── pricing/ calendar/ payment/   Lab 2 (Decorator, Adapter)
    │       └── ...
    └── test/java/hotel/
        ├── domain/booking/BookingStateTest.java       State tests
        ├── domain/command/CommandHistoryTest.java     Command tests
        ├── domain/events/BookingEventsTest.java       Observer tests
        ├── client/FrontDeskConsoleTest.java           the three patterns together
        └── domain/service, pricing, calendar          Lab 2 tests (Facade, Decorator, Adapter)
```

---

## 2. State — the booking lifecycle

**Problem.** A booking reacts differently to the same request depending on where it is in its life. *Check out* is correct for a guest who is in the room, and wrong for a booking that is only confirmed. *Cancel* is fine before arrival, and impossible after the stay has started. Putting these rules in `if`/`switch` statements over a status field would repeat the same branching in every method, and every new status would mean editing all of them. With the State pattern every stage is its own class that knows **only its own allowed transitions**, and the `Booking` simply delegates to whichever state it currently has.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> PENDING : BookingSystem.book()
    PENDING --> CONFIRMED : confirm (payment ok)
    PENDING --> CANCELLED : cancel (payment failed)
    CONFIRMED --> CHECKED_IN : check-in
    CONFIRMED --> CANCELLED : cancel
    CHECKED_IN --> CHECKED_OUT : check-out
    CHECKED_OUT --> [*]
    CANCELLED --> [*]
```

*Figure 2. The lifecycle of a booking (image: [`diagrams/3-lifecycle.png`](diagrams/3-lifecycle.png)). Any arrow that is not drawn is a forbidden transition.*

### 2.1 Class diagram

```mermaid
classDiagram
    direction TB
    class Booking {
        <<Context>>
        -String code
        -Reservation reservation
        -BookingEvents events
        -BookingState state
        +confirm()
        +checkIn()
        +checkOut()
        +cancel()
        +status() String
        +holdsRoom() boolean
        ~changeState(BookingState next)
        +rollbackTo(BookingState previous)
    }
    class BookingState {
        <<interface · State>>
        +name() String
        +holdsRoom() boolean
        +confirm(Booking) refused by default
        +checkIn(Booking) refused by default
        +checkOut(Booking) refused by default
        +cancel(Booking) refused by default
    }
    class PendingState {
        <<Concrete State>>
        +confirm(Booking)
        +cancel(Booking)
    }
    class ConfirmedState {
        <<Concrete State>>
        +checkIn(Booking)
        +cancel(Booking)
    }
    class CheckedInState {
        <<Concrete State>>
        +checkOut(Booking)
    }
    class CheckedOutState {
        <<Concrete State · final>>
    }
    class CancelledState {
        <<Concrete State · final>>
    }
    class IllegalTransitionException
    Booking o--> BookingState : current state
    BookingState <|.. PendingState
    BookingState <|.. ConfirmedState
    BookingState <|.. CheckedInState
    BookingState <|.. CheckedOutState
    BookingState <|.. CancelledState
    BookingState ..> IllegalTransitionException : throws for forbidden actions
```

*Figure 3. State class diagram (image: [`diagrams/2-state.png`](diagrams/2-state.png))*

### 2.2 Code — [`Booking.java`](src/main/java/hotel/domain/booking/Booking.java#L32-L57) and [`ConfirmedState.java`](src/main/java/hotel/domain/booking/ConfirmedState.java)

```java
// Booking (the context): the actions only delegate, the current state decides
public void confirm() { state.confirm(this); }
public void checkIn() { state.checkIn(this); }
public void checkOut() { state.checkOut(this); }
public void cancel() { state.cancel(this); }

// called only by the state classes (same package) to move to the next state
void changeState(BookingState next) {
    moveTo(next, false);
}

// ConfirmedState: allows exactly two actions and chooses the next state
public class ConfirmedState implements BookingState {
    public String name() { return "CONFIRMED"; }
    public boolean holdsRoom() { return true; }

    public void checkIn(Booking booking) {
        booking.changeState(new CheckedInState());
    }
    public void cancel(Booking booking) {
        booking.changeState(new CancelledState());
    }
}

// BookingState (the interface): everything is refused unless a state overrides it
default void checkOut(Booking booking) {
    throw new IllegalTransitionException(name(), "check out");
}
```

`Booking` contains no `if` or `switch` on its status: every action is forwarded to the current state object, and the **state itself chooses the next state** through `changeState()`. Because the interface refuses every action by default, each state only lists what it allows, and forbidden actions are rejected in one place without changing the booking. `changeState()` is package-private, so only the state classes can move a booking forward.

The state also answers `holdsRoom()`, which the `InMemoryBookingSystem` uses to decide if a room is free: a cancelled or checked-out booking simply stops holding its room.

### 2.3 Unit tests — [`BookingStateTest.java`](src/test/java/hotel/domain/booking/BookingStateTest.java)

| Test | What it proves |
|---|---|
| `validTransitionsFollowTheLifecycle` | A booking goes PENDING → CONFIRMED → CHECKED_IN → CHECKED_OUT through `confirm()`, `checkIn()` and `checkOut()`. |
| `forbiddenTransitionsAreRejectedAndTheStateDoesNotChange` | Checking out a CONFIRMED booking throws `IllegalTransitionException` ("cannot check out a booking that is CONFIRMED") and the booking stays CONFIRMED; cancelling a CHECKED_IN booking is also refused. |
| `finalStatesRefuseEveryAction` | A CANCELLED booking refuses confirm, check-in, check-out and cancel. |
| `theStateDecidesWhetherTheRoomIsStillTaken` | While a booking is CONFIRMED the same room cannot be booked again; after it is cancelled, it can. |

---

## 3. Command — undoable front-desk actions

**Problem.** Receptionists make mistakes: they check out the wrong guest, or cancel a booking by accident. If each action were a direct method call, there would be nothing to undo and no list of what was done. With the Command pattern every action is an **object** with `execute()` and `undo()`. The **invoker** (`CommandHistory`) runs it and keeps it, so the last actions can be undone and redone in order and listed in a history. The business rules are *not* in the commands: a command only asks its **receiver** (the `Booking`, which asks its state) to act, and remembers the state from before.

### 3.1 Class diagram

```mermaid
classDiagram
    direction TB
    class FrontDeskConsole {
        <<Client>>
        -Map~String, Function~ commands
        +handle(String line) boolean
        +runScript(List lines)
        +runInteractive(InputStream in)
    }
    class CommandHistory {
        <<Invoker>>
        -Deque~BookingCommand~ done
        -Deque~BookingCommand~ undone
        +run(BookingCommand)
        +undo() Optional~BookingCommand~
        +redo() Optional~BookingCommand~
        +history() List~String~
    }
    class BookingCommand {
        <<interface · Command>>
        +execute()
        +undo()
        +description() String
    }
    class BookingStatusCommand {
        <<abstract>>
        #Booking booking
        -BookingState stateBefore
        #perform()*
        #action()* String
        +execute()
        +undo()
    }
    class CheckInCommand {
        <<Concrete Command>>
        #perform()
    }
    class CheckOutCommand {
        <<Concrete Command>>
        #perform()
    }
    class CancelBookingCommand {
        <<Concrete Command>>
        #perform()
    }
    class Booking {
        <<Receiver>>
        +checkIn()
        +checkOut()
        +cancel()
        +rollbackTo(BookingState)
    }
    FrontDeskConsole --> CommandHistory : run / undo / redo
    FrontDeskConsole ..> BookingCommand : creates from registry
    CommandHistory o-- BookingCommand : keeps history
    BookingCommand <|.. BookingStatusCommand
    BookingStatusCommand <|-- CheckInCommand
    BookingStatusCommand <|-- CheckOutCommand
    BookingStatusCommand <|-- CancelBookingCommand
    BookingStatusCommand --> Booking : receiver
```

*Figure 4. Command class diagram (image: [`diagrams/4-command.png`](diagrams/4-command.png))*

### 3.2 Code — [`BookingStatusCommand.java`](src/main/java/hotel/domain/command/BookingStatusCommand.java#L26-L39) and [`CommandHistory.java`](src/main/java/hotel/domain/command/CommandHistory.java#L18-L33)

```java
// BookingStatusCommand: the execute/undo pair shared by the three commands
@Override
public void execute() {
    BookingState before = booking.state();
    perform();                 // e.g. booking.checkIn(); may throw: then nothing is remembered
    stateBefore = before;
}

@Override
public void undo() {
    booking.rollbackTo(stateBefore);
}

// CommandHistory (the invoker): keeps executed commands so they can be undone in LIFO order
public void run(BookingCommand command) {
    command.execute();
    done.push(command);
    undone.clear();   // a new action makes the old "redo" branch meaningless
}

public Optional<BookingCommand> undo() {
    if (done.isEmpty()) {
        return Optional.empty();
    }
    BookingCommand command = done.pop();
    command.undo();
    undone.push(command);
    return Optional.of(command);
}
```

Each concrete command (`CheckInCommand`, `CheckOutCommand`, `CancelBookingCommand`) only implements `perform()` with **one call on the receiver**, so the rules stay in the State classes. The command remembers the state the booking had **before** it ran, and `undo()` puts that state back. The invoker works only with the `BookingCommand` interface: if `execute()` throws (a forbidden transition), the command is never pushed, so the history only contains actions that really happened.

The terminal does not know the concrete commands either. It looks them up by name in a registry built in [`HotelConfiguration`](src/main/java/hotel/client/HotelConfiguration.java):

```java
commands.put("check-in", CheckInCommand::new);
commands.put("check-out", CheckOutCommand::new);
commands.put("cancel", CancelBookingCommand::new);
```

### 3.3 Unit tests — [`CommandHistoryTest.java`](src/test/java/hotel/domain/command/CommandHistoryTest.java)

| Test | What it proves |
|---|---|
| `executingACommandAndUndoingItRestoresTheOriginalState` | Running `CheckInCommand` moves the booking to CHECKED_IN, and `undo()` gives back exactly CONFIRMED. |
| `undoAndRedoWorkInLastInFirstOutOrder` | After check-in and check-out, two undos return CHECKED_IN and then CONFIRMED; redo re-applies the check-in, and the history lists only the commands still applied. |
| `aForbiddenCommandIsNotRecorded` | A check-out on a CONFIRMED booking throws; the state does not change, the history stays empty and there is nothing to undo. |
| `undoingACancellationGivesTheBookingBack` | Undoing a cancellation makes the booking CONFIRMED again and it holds its room again. |

---

## 4. Observer — announcing every change

**Problem.** When a booking changes, several unrelated parts of the hotel must react: the audit log records it, housekeeping updates the room board, the guest gets a message. If `Booking` called each of them directly, it would depend on all of them, and adding a new one (for example, an accounting report) would mean editing `Booking`. With the Observer pattern the booking only **publishes** a change to the **subject** (`BookingEvents`), which notifies every subscribed `BookingObserver`. Observers can subscribe and unsubscribe while the program runs.

There is **one** `BookingEvents` for the whole hotel, so an observer subscribes once and hears about every booking. Observers receive a read-only `BookingStatusChange` record, not the `Booking` itself, so they cannot trigger new transitions while being notified (no endless update loops).

### 4.1 Class diagram

```mermaid
classDiagram
    direction TB
    class Booking {
        <<publishes its changes>>
        -moveTo(BookingState next, boolean undo)
    }
    class BookingEvents {
        <<Subject>>
        -List~BookingObserver~ observers
        +subscribe(BookingObserver)
        +unsubscribe(BookingObserver)
        +publish(BookingStatusChange)
    }
    class BookingObserver {
        <<interface · Observer>>
        +onStatusChanged(BookingStatusChange change)
    }
    class BookingStatusChange {
        <<record · event>>
        +String code
        +String guestName
        +int roomNumber
        +String from
        +String to
        +boolean undo
    }
    class AuditLog {
        <<Concrete Observer>>
        +onStatusChanged(change)
        +entries() List~String~
    }
    class HousekeepingBoard {
        <<Concrete Observer>>
        +onStatusChanged(change)
        +statusOf(int room) String
    }
    class GuestMessenger {
        <<Concrete Observer>>
        +onStatusChanged(change)
        +sent() List~String~
    }
    Booking --> BookingEvents : publish(change)
    BookingEvents o-- BookingObserver : notifies all
    BookingEvents ..> BookingStatusChange : passes
    BookingObserver <|.. AuditLog
    BookingObserver <|.. HousekeepingBoard
    BookingObserver <|.. GuestMessenger
```

*Figure 5. Observer class diagram (image: [`diagrams/5-observer.png`](diagrams/5-observer.png))*

### 4.2 Code — [`BookingEvents.java`](src/main/java/hotel/domain/events/BookingEvents.java#L13-L36) and [`Booking.java`](src/main/java/hotel/domain/booking/Booking.java#L52-L57)

```java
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

    // the notify loop: every subscribed observer gets the same change
    public void publish(BookingStatusChange change) {
        for (BookingObserver observer : observers) {
            observer.onStatusChanged(change);
        }
    }
}

// Booking: every change of state (forward or undo) is published
private void moveTo(BookingState next, boolean undo) {
    BookingState previous = state;
    state = next;
    events.publish(new BookingStatusChange(code, reservation.getGuestName(),
            reservation.getRoom().getNumber(), previous.name(), next.name(), undo));
}
```

The subject holds only `BookingObserver` references and loops over them in `publish()`; it never knows which concrete observers exist. Each observer decides on its own what the change means for it: the audit log records everything, housekeeping only reacts to check-in and check-out, the guest messenger writes a different message for each new status (and a correction after an undo).

### 4.3 Unit tests — [`BookingEventsTest.java`](src/test/java/hotel/domain/events/BookingEventsTest.java)

| Test | What it proves |
|---|---|
| `allSubscribedObserversAreNotified` | Two subscribed observers both receive `RES-T1 PENDING -> CONFIRMED`. |
| `anUnsubscribedObserverIsNoLongerNotified` | After `unsubscribe`, an observer stops receiving changes while the other one still gets them. |
| `concreteObserversReactToTheSameChangeInTheirOwnWay` | For the same changes, `AuditLog` records all three transitions and `HousekeepingBoard` marks room 201 as "needs cleaning". |
| `subscribingTheSameObserverTwiceNotifiesItOnce` | Subscribing twice does not cause duplicate notifications. |

---

## 5. How the Patterns Work Together

```mermaid
sequenceDiagram
    autonumber
    actor U as Receptionist
    participant C as FrontDeskConsole
    participant H as CommandHistory «Invoker»
    participant CMD as CheckInCommand «Command»
    participant B as Booking «Context / Receiver»
    participant S as ConfirmedState «State»
    participant E as BookingEvents «Subject»
    participant O as AuditLog, HousekeepingBoard, GuestMessenger «Observers»

    U->>C: "check-in RES-0001"
    C->>C: registry.get("check-in") → new CheckInCommand(booking)
    C->>H: run(command)
    H->>CMD: execute()
    CMD->>B: state() (remembered for undo)
    CMD->>B: checkIn()
    B->>S: checkIn(booking)
    S->>B: changeState(new CheckedInState())
    B->>E: publish(RES-0001 CONFIRMED → CHECKED_IN)
    E->>O: onStatusChanged(change), for each observer
    H->>H: push command onto the history
    C-->>U: ok: check in RES-0001

    U->>C: "undo"
    C->>H: undo()
    H->>CMD: undo()
    CMD->>B: rollbackTo(ConfirmedState)
    B->>E: publish(RES-0001 CHECKED_IN → CONFIRMED (undo))
    E->>O: onStatusChanged(change)
```

*Figure 6. One check-in and its undo, through Command, State and Observer (image: [`diagrams/6-runtime-flow.png`](diagrams/6-runtime-flow.png))*

### Unit tests of the combined path — [`FrontDeskConsoleTest.java`](src/test/java/hotel/client/FrontDeskConsoleTest.java)

| Test | What it proves |
|---|---|
| `aTypedCommandChangesTheStateAndEveryObserverHearsIt` | Typing `check-in <code>` makes the booking CHECKED_IN and all three observers print their reaction. |
| `observersCanBeSwitchedOffAndOnAtRuntime` | After `unsubscribe guest` no SMS is sent; after `subscribe guest` it is sent again. |
| `interactiveInputIsUndoneAndForbiddenActionsAreReported` | Input read from a stream (`check-in`, `undo`, `check-out`, `quit`) ends with the booking CONFIRMED and the forbidden check-out reported. |
| `unknownBookingsAndCommandsDoNotCrashTheTerminal` | An unknown code or command prints an error and changes nothing. |

The Lab 2 Facade test ([`FrontDeskTest`](src/test/java/hotel/domain/service/FrontDeskTest.java)) now also checks the State pattern from the facade's side: a paid booking goes `PENDING -> CONFIRMED` before the calendar invite is made, and a declined payment goes `PENDING -> CANCELLED` and sends no invite.

### Behaviour that changes at runtime

Run with `--interactive`, the program reads what the receptionist types. The behaviour changes while it runs in two ways:

- the **state** of each booking changes with each command, and with it the set of actions that are allowed (e.g. `check-out` is refused until `check-in` has been done);
- **observers** are switched on and off with `subscribe <name>` / `unsubscribe <name>`, which immediately changes who reacts to the next command.

### Client code depends on abstractions

| Who | Depends on |
|---|---|
| `FrontDeskConsole` | `BookingCommand` (created through a `Map<String, Function<Booking, BookingCommand>>`), `CommandHistory`, `BookingObserver` |
| `CommandHistory` | `BookingCommand` only |
| `Booking` | `BookingState` and `BookingEvents` (which only knows `BookingObserver`) |
| `FrontDesk` | `BookingSystem`, `PricingPolicy`, `PaymentMethod`, `CalendarExporter` (interfaces from Lab 2) |

The concrete classes are chosen in one place, [`HotelConfiguration`](src/main/java/hotel/client/HotelConfiguration.java).

### Open for extension

| New variant | What is added | What changes |
|---|---|---|
| Front-desk command (e.g. `extend-stay`) | one class implementing `BookingCommand` | one line in `HotelConfiguration.frontDeskCommands()`; the console and the history stay the same |
| Observer (e.g. an accounting report) | one class implementing `BookingObserver` | one line in `HotelConfiguration.create()` to subscribe it (or `subscribe` at runtime) |
| State reached by an existing action (e.g. a `NoShowState`) | one class implementing `BookingState` | only the state that leads to it (the transition rules live in the states by design) |
| A new kind of action (e.g. `markNoShow`) | a default method in `BookingState` that refuses it | the states that allow it override it; the other states inherit the refusal |

---

## 6. Results

Run with `./mvnw -q compile exec:java`. The first part books four stays through the Facade (observers already hear every state change), the second part runs the front-desk terminal script:

```
=== Opening the hotel ===
Room 101 (SINGLE) - 60 EUR/night, up to 1 guest(s), Wi-Fi, Work desk
Room 102 (SINGLE) - 60 EUR/night, up to 1 guest(s), Wi-Fi, Work desk
Room 201 (DOUBLE) - 90 EUR/night, up to 2 guest(s), Wi-Fi, Queen bed, City view
Room 202 (DOUBLE) - 90 EUR/night, up to 2 guest(s), Wi-Fi, Queen bed, City view
Room 301 (SUITE) - 180 EUR/night, up to 4 guest(s), Wi-Fi, King bed, Living room, Jacuzzi

=== Bookings through the front desk (Facade; observers hear every state change) ===
  [audit] RES-0001 PENDING -> CONFIRMED
  [sms -> Maria Popescu] Booking RES-0001 is confirmed. See you soon!
CONFIRMED RES-0001 | Maria Popescu | room 201 (DOUBLE) | 2026-11-12 -> 2026-11-15 | 315.00 EUR paid by card (pf_1001)
          price: room and extras 270.00 + weekend surcharge 36.00 + tourist tax 9.00
  [audit] RES-0002 PENDING -> CONFIRMED
  [sms -> Ion Rusu] Booking RES-0002 is confirmed. See you soon!
CONFIRMED RES-0002 | Ion Rusu | room 301 (SUITE) | 2026-11-13 -> 2026-11-15 | 448.80 EUR paid in cash (cash receipt #1)
          price: room and extras 420.00 + weekend surcharge 72.00 - loyalty discount 49.20 + tourist tax 6.00
  [audit] RES-0003 PENDING -> CANCELLED
  [sms -> Elena Ciobanu] Booking RES-0003 has been cancelled.
REJECTED | Elena Ciobanu | card payment failed: card declined (RES-0003 cancelled)
  [audit] RES-0004 PENDING -> CONFIRMED
  [sms -> Elena Ciobanu] Booking RES-0004 is confirmed. See you soon!
CONFIRMED RES-0004 | Elena Ciobanu | room 101 (SINGLE) | 2026-11-10 -> 2026-11-12 | 203.00 EUR paid in cash (cash receipt #2)
          price: room and extras 200.00 + tourist tax 3.00

=== Front desk terminal (Command -> State -> Observer) ===
> list
  RES-0001 | Maria Popescu  | room 201 (DOUBLE) | 2026-11-12 -> 2026-11-15 | CONFIRMED
  RES-0002 | Ion Rusu       | room 301 (SUITE) | 2026-11-13 -> 2026-11-15 | CONFIRMED
  RES-0003 | Elena Ciobanu  | room 101 (SINGLE) | 2026-11-10 -> 2026-11-12 | CANCELLED
  RES-0004 | Elena Ciobanu  | room 101 (SINGLE) | 2026-11-10 -> 2026-11-12 | CONFIRMED
> check-in RES-0001
  [audit] RES-0001 CONFIRMED -> CHECKED_IN
  [housekeeping] room 201: occupied
  [sms -> Maria Popescu] Welcome! Room 201 is ready for you.
  ok: check in RES-0001
> check-in RES-0002
  [audit] RES-0002 CONFIRMED -> CHECKED_IN
  [housekeeping] room 301: occupied
  [sms -> Ion Rusu] Welcome! Room 301 is ready for you.
  ok: check in RES-0002
> check-out RES-0001
  [audit] RES-0001 CHECKED_IN -> CHECKED_OUT
  [housekeeping] room 201: needs cleaning
  [sms -> Maria Popescu] Thank you for staying with us. Have a safe trip!
  ok: check out RES-0001
> undo
  [audit] RES-0001 CHECKED_OUT -> CHECKED_IN (undo)
  [housekeeping] room 201: occupied
  [sms -> Maria Popescu] Correction: booking RES-0001 is CHECKED_IN again.
  undone: check out RES-0001
> redo
  [audit] RES-0001 CHECKED_IN -> CHECKED_OUT
  [housekeeping] room 201: needs cleaning
  [sms -> Maria Popescu] Thank you for staying with us. Have a safe trip!
  redone: check out RES-0001
> cancel RES-0004
  [audit] RES-0004 CONFIRMED -> CANCELLED
  [sms -> Elena Ciobanu] Booking RES-0004 has been cancelled.
  ok: cancel RES-0004
> undo
  [audit] RES-0004 CANCELLED -> CONFIRMED (undo)
  [sms -> Elena Ciobanu] Correction: booking RES-0004 is CONFIRMED again.
  undone: cancel RES-0004
> check-out RES-0004
  ! not allowed: cannot check out a booking that is CONFIRMED
> check-in RES-0003
  ! not allowed: cannot check in a booking that is CANCELLED
> unsubscribe guest
  guest unsubscribed
> check-out RES-0002
  [audit] RES-0002 CHECKED_IN -> CHECKED_OUT
  [housekeeping] room 301: needs cleaning
  ok: check out RES-0002
> subscribe guest
  guest subscribed
> history
  1. check in RES-0001
  2. check in RES-0002
  3. check out RES-0001
  4. check out RES-0002
> list
  RES-0001 | Maria Popescu  | room 201 (DOUBLE) | 2026-11-12 -> 2026-11-15 | CHECKED_OUT
  RES-0002 | Ion Rusu       | room 301 (SUITE) | 2026-11-13 -> 2026-11-15 | CHECKED_OUT
  RES-0003 | Elena Ciobanu  | room 101 (SINGLE) | 2026-11-10 -> 2026-11-12 | CANCELLED
  RES-0004 | Elena Ciobanu  | room 101 (SINGLE) | 2026-11-10 -> 2026-11-12 | CONFIRMED
```

- **State:** the Facade moved each new booking from PENDING to CONFIRMED after payment, or to CANCELLED when Elena's card was declined (which released room 101 for her second, cash booking `RES-0004`). At the terminal, the forbidden actions were refused with a clear reason and the bookings stayed where they were.
- **Command:** each typed action became a command in the history. `undo` reverted the last check-out and `redo` applied it again; the cancellation of `RES-0004` was undone, so Elena's booking is CONFIRMED again. The history only lists actions that are still applied (the undone cancellation is gone).
- **Observer:** every change reached all subscribed observers, each reacting in its own way (housekeeping ignores confirmations and cancellations, it only cares whether a guest is in a room). After `unsubscribe guest`, Ion's check-out produced no SMS; after `subscribe guest` the messenger was active again.

---

## 7. Unit Tests

All tests run with **one command**, `./mvnw test` (or `mvnw.cmd test` on Windows): 16 tests for Lab 3 plus the 12 Lab 2 tests, which still pass on the extended code.

```
[INFO]  T E S T S
[INFO] -------------------------------------------------------
[INFO] Running hotel.client.FrontDeskConsoleTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.441 s -- in hotel.client.FrontDeskConsoleTest
[INFO] hotel.client.FrontDeskConsoleTest.unknownBookingsAndCommandsDoNotCrashTheTerminal -- Time elapsed: 0.366 s
[INFO] hotel.client.FrontDeskConsoleTest.observersCanBeSwitchedOffAndOnAtRuntime -- Time elapsed: 0.008 s
[INFO] hotel.client.FrontDeskConsoleTest.aTypedCommandChangesTheStateAndEveryObserverHearsIt -- Time elapsed: 0.008 s
[INFO] hotel.client.FrontDeskConsoleTest.interactiveInputIsUndoneAndForbiddenActionsAreReported -- Time elapsed: 0.011 s
[INFO] Running hotel.domain.booking.BookingStateTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.019 s -- in hotel.domain.booking.BookingStateTest
[INFO] hotel.domain.booking.BookingStateTest.validTransitionsFollowTheLifecycle -- Time elapsed: 0.001 s
[INFO] hotel.domain.booking.BookingStateTest.finalStatesRefuseEveryAction -- Time elapsed: 0.007 s
[INFO] hotel.domain.booking.BookingStateTest.theStateDecidesWhetherTheRoomIsStillTaken -- Time elapsed: 0.002 s
[INFO] hotel.domain.booking.BookingStateTest.forbiddenTransitionsAreRejectedAndTheStateDoesNotChange -- Time elapsed: 0.002 s
[INFO] Running hotel.domain.calendar.IcsCalendarExporterTest
[INFO] Tests run: 3, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.046 s -- in hotel.domain.calendar.IcsCalendarExporterTest
[INFO] hotel.domain.calendar.IcsCalendarExporterTest.outputIsAStandardICalendarDocument -- Time elapsed: 0.005 s
[INFO] hotel.domain.calendar.IcsCalendarExporterTest.reservationDataIsTranslatedIntoEventProperties -- Time elapsed: 0.029 s
[INFO] hotel.domain.calendar.IcsCalendarExporterTest.localDatesBecomeAllDayEventDates -- Time elapsed: 0.007 s
[INFO] Running hotel.domain.command.CommandHistoryTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.015 s -- in hotel.domain.command.CommandHistoryTest
[INFO] hotel.domain.command.CommandHistoryTest.undoAndRedoWorkInLastInFirstOutOrder -- Time elapsed: 0.001 s
[INFO] hotel.domain.command.CommandHistoryTest.executingACommandAndUndoingItRestoresTheOriginalState -- Time elapsed: 0.002 s
[INFO] hotel.domain.command.CommandHistoryTest.undoingACancellationGivesTheBookingBack -- Time elapsed: 0.002 s
[INFO] hotel.domain.command.CommandHistoryTest.aForbiddenCommandIsNotRecorded -- Time elapsed: 0.002 s
[INFO] Running hotel.domain.events.BookingEventsTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.014 s -- in hotel.domain.events.BookingEventsTest
[INFO] hotel.domain.events.BookingEventsTest.anUnsubscribedObserverIsNoLongerNotified -- Time elapsed: 0.002 s
[INFO] hotel.domain.events.BookingEventsTest.subscribingTheSameObserverTwiceNotifiesItOnce -- Time elapsed: 0.001 s
[INFO] hotel.domain.events.BookingEventsTest.allSubscribedObserversAreNotified -- Time elapsed: 0.002 s
[INFO] hotel.domain.events.BookingEventsTest.concreteObserversReactToTheSameChangeInTheirOwnWay -- Time elapsed: 0.002 s
[INFO] Running hotel.domain.pricing.PricingDecoratorTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.023 s -- in hotel.domain.pricing.PricingDecoratorTest
[INFO] hotel.domain.pricing.PricingDecoratorTest.percentageDiscountDependsOnOrderSoThePolicyAddsTheTaxLast -- Time elapsed: 0.005 s
[INFO] hotel.domain.pricing.PricingDecoratorTest.fixedAmountRulesGiveTheSameTotalInAnyOrder -- Time elapsed: 0.001 s
[INFO] hotel.domain.pricing.PricingDecoratorTest.eachDecoratorAddsItsAmountOnTopOfTheWrappedCalculator -- Time elapsed: 0.002 s
[INFO] hotel.domain.pricing.PricingDecoratorTest.newDecoratorIsAddedWithoutChangingExistingClasses -- Time elapsed: 0.005 s
[INFO] hotel.domain.pricing.PricingDecoratorTest.policyStacksOnlyTheRulesThatApplyToTheGuest -- Time elapsed: 0.002 s
[INFO] Running hotel.domain.service.FrontDeskTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 0.040 s -- in hotel.domain.service.FrontDeskTest
[INFO] hotel.domain.service.FrontDeskTest.bookingCallsTheSubsystemsInTheRightOrder -- Time elapsed: 0.009 s
[INFO] hotel.domain.service.FrontDeskTest.failedPaymentCancelsTheReservationAndSendsNoInvite -- Time elapsed: 0.002 s
[INFO] hotel.domain.service.FrontDeskTest.quoteForTooManyGuestsReturnsAMessageInsteadOfThrowing -- Time elapsed: 0.016 s
[INFO] hotel.domain.service.FrontDeskTest.noFreeRoomStopsBeforePricingAndPayment -- Time elapsed: 0.008 s
[INFO]
[INFO] Results:
[INFO]
[INFO] Tests run: 28, Failures: 0, Errors: 0, Skipped: 0
[INFO]
[INFO] BUILD SUCCESS
```

| Pattern | Tests | Key property proved |
|---|---|---|
| State | 4 | valid transitions work, forbidden ones are rejected without changing the state, the state decides if the room is taken |
| Command | 4 | undo restores the exact previous state, undo/redo are LIFO, failed commands are not recorded |
| Observer | 4 | all subscribers are notified, unsubscribed ones are not, each concrete observer reacts in its own way |
| Together | 4 | a typed line goes through Command → State → Observer; observers switch on/off at runtime |

---

## 8. Conclusions

In this laboratory work I studied the behavioral design patterns and added three of them to the hotel booking system from the previous labs. They work as one chain: what the receptionist types becomes a **Command**, the command changes the booking's **State**, and every change is sent to the **Observers**. The Lab 1 and Lab 2 patterns still create and price the bookings, and the Facade now uses the State pattern itself when a payment succeeds or fails.

**What was harder than expected.** The hardest part was making **undo** work together with the State pattern. A state only allows moving *forward* (you cannot go from CHECKED_IN back to CONFIRMED), but undo has to go *back*. I solved it by letting each command remember the state from before it ran, and giving `Booking` a separate `rollbackTo()` method that skips the rules on purpose, because it goes back in history instead of making a new transition. Observers are still told about it, with an "undo" flag, so the audit log and housekeeping stay correct.

The second difficulty was the Observer's **subject**. My first idea was to make every `Booking` a subject, but then every observer would have had to subscribe to every single booking, including the ones created later. Using one `BookingEvents` object for the whole hotel solved this: observers subscribe once, and the bookings only publish to it. I also had to think about observers causing loops. Because they receive a read-only `BookingStatusChange` and not the booking itself, an observer cannot start a new transition in the middle of a notification.

I also had to adapt the Lab 2 code. Before, a failed payment simply deleted the reservation. Now bookings are never deleted: they move to CANCELLED, and the booking system asks the state whether the room is still taken. This made the code simpler, and it is what made "undo cancel" possible.

**What I would design differently.** Undoing a cancellation does not check whether someone else has booked the same room in the meantime, so in a real hotel it could double-book a room; the undo should ask the booking system first. I would also keep the history per receptionist (now there is one shared history), and I would make the states shared single instances, because they have no fields of their own and creating a new object for every transition is not necessary.

---

## Appendix — The Behavioral Patterns (theory)

### A.1 Overview

Behavioral patterns are about **how objects communicate and share responsibilities**. Creational patterns answer *how are objects created?*, structural patterns answer *how do objects fit together?*, and behavioral patterns answer *who does what, and how do they talk to each other?* Most of them move a piece of behaviour (an algorithm, a request, a reaction, a state) into its own object, so it can be replaced, combined, stored or passed around.

| Pattern | Main idea |
|---|---|
| **Chain of Responsibility** | Pass a request along a chain of handlers until one handles it |
| **Command** | Turn a request into an object (queue, log, undo) |
| **Interpreter** | Represent a simple grammar as classes and evaluate sentences |
| **Iterator** | Traverse a collection without exposing its structure |
| **Mediator** | Objects talk through a central mediator instead of to each other |
| **Memento** | Capture and restore an object's state without breaking encapsulation |
| **Observer** | Notify subscribers automatically when something changes |
| **State** | An object changes its behaviour when its internal state changes |
| **Strategy** | Interchangeable algorithms chosen at runtime |
| **Template Method** | An algorithm's skeleton in a base class, steps overridden by subclasses |
| **Visitor** | Add new operations to an object structure without changing its classes |

### A.2 Chain of Responsibility

**Intent.** Avoid coupling the sender of a request to its receiver by giving several objects a chance to handle it. The handlers are linked in a chain and the request travels along it until one of them handles it.

**Structure.** A *Handler* interface (or abstract class) with `handle(request)` and a reference to the *next* handler; *Concrete Handlers* either process the request or pass it to the next one. The *client* only sends the request to the first handler. The chain is built from outside (e.g. in a configuration), not hard-coded inside the handlers.

**When to use.** When several objects may handle a request and the right one is known only at runtime, or when the handlers and their order should be configurable: validation pipelines, approval levels, support tickets, HTTP middleware.

**Drawbacks.** A request may reach the end without being handled, so the chain needs a defined result for that case (a default handler or an explicit "not handled"). Long chains are harder to debug.

**In the hotel domain.** A guest's service request ("broken air conditioning in 301") could go reception → housekeeping → maintenance → manager, each level handling what it can.

### A.3 Command

**Intent.** Encapsulate a request as an object, so requests can be stored, queued, logged and undone.

**Structure.** *Command* interface (`execute()`, often `undo()`), *Concrete Commands* that hold a reference to a *Receiver* (the object that does the real work) and the parameters, an *Invoker* that runs commands and keeps the history, and the *Client* that creates commands.

**When to use.** Undo/redo, macro recording, job queues, transactional behaviour, menus and buttons that trigger the same action.

**Drawbacks.** Many small classes. A command that only wraps a method call, with no undo, queue or history, adds nothing. The business logic belongs in the receiver, not in the command.

**In the hotel domain.** Implemented in this lab: `CheckInCommand`, `CheckOutCommand`, `CancelBookingCommand` with the `CommandHistory` invoker.

### A.4 Interpreter

**Intent.** Given a simple language, define a class for each grammar rule and use them to evaluate sentences of the language.

**Structure.** An *AbstractExpression* with `interpret(context)`; *Terminal Expressions* (numbers, variables) and *Non-terminal Expressions* (`And`, `Or`, `Plus`) that contain other expressions. A sentence becomes a tree of expressions (an abstract syntax tree), which is a Composite.

**When to use.** Small, stable grammars: search filters, rule engines, simple formulas. For large languages a parser generator is better.

**Drawbacks.** One class per rule; complex grammars become hard to maintain and slow.

**In the hotel domain.** A pricing rule language such as `weekend AND nights > 2` could be parsed into expressions and evaluated for each reservation.

### A.5 Iterator

**Intent.** Provide a way to access the elements of a collection one after another without exposing how it is stored.

**Structure.** An *Iterator* interface (`hasNext()`, `next()`), a *Concrete Iterator* that keeps the current position, and an *Aggregate* that creates iterators (`iterator()`). In Java this is `Iterable` / `Iterator`, which `for-each` uses.

**When to use.** When the collection has a non-trivial structure (tree, graph, paged data) or several ways to traverse it (by floor, only free rooms, depth-first). A simple wrapper around a list loop adds nothing.

**Drawbacks.** Extra classes for simple collections; modifying the collection while iterating must be handled.

**In the hotel domain.** An iterator that walks the hotel floor by floor and returns only rooms that are free on a given date, without exposing the internal map.

### A.6 Mediator

**Intent.** Define an object that controls how a group of objects interact, so they do not refer to each other directly.

**Structure.** A *Mediator* interface and a *Concrete Mediator* that knows all *Colleagues*; each colleague knows only the mediator and tells it when something happens. The mediator decides who else must react.

**When to use.** When many objects communicate in complex ways (dialog widgets, chat rooms, air traffic control) and the web of direct references becomes unmanageable.

**Drawbacks.** The mediator can become a god class that holds all the business logic; colleagues must not keep calling each other directly.

**Difference from Observer.** Observer is a one-to-many broadcast where the subject does not know what observers do. A mediator knows the colleagues and coordinates them in both directions.

**In the hotel domain.** A `CheckoutCoordinator` that, when reception finishes a check-out, tells housekeeping to clean, the minibar service to count items and billing to close the bill.

### A.7 Memento

**Intent.** Capture an object's internal state in a snapshot so it can be restored later, without exposing that state to other objects.

**Structure.** The *Originator* creates a *Memento* (`save()`) and restores from it (`restore(m)`); the *Caretaker* stores mementos but cannot read or change them. In Java the memento is often a nested class with private fields, or an immutable record visible only to the originator.

**When to use.** Undo, checkpoints, drafts, "cancel changes" in forms. Often used together with Command.

**Drawbacks.** Snapshots can use a lot of memory. A memento that shares mutable references with the originator is corrupted by later changes, so it must copy the data.

**In the hotel domain.** A reservation draft edited at the desk could be saved before each change, so the receptionist can go back to any earlier version.

### A.8 Observer

**Intent.** Define a one-to-many dependency so that when one object changes, all its dependents are notified automatically.

**Structure.** A *Subject* with `subscribe`, `unsubscribe` and a notify loop, an *Observer* interface (`update(...)`), and *Concrete Observers*. The subject knows only the interface.

**When to use.** When a change in one object must be reflected in others that are not known in advance, or that come and go at runtime: UI updates, event systems, notifications.

**Drawbacks.** The order of notification is usually not guaranteed by design; observers that change the subject again can cause endless loops; forgotten subscriptions cause memory leaks.

**In the hotel domain.** Implemented in this lab: `BookingEvents` with `AuditLog`, `HousekeepingBoard` and `GuestMessenger`.

### A.9 State

**Intent.** Allow an object to change its behaviour when its internal state changes; it appears to change its class.

**Structure.** A *Context* that holds a reference to its current *State* and delegates requests to it; a *State* interface; *Concrete States* that implement the behaviour for one state and decide the transitions to other states.

**When to use.** When an object behaves differently in different states and the rules would otherwise be large `switch`/`if` blocks repeated in many methods: workflows, orders, documents, connections, game characters.

**Drawbacks.** More classes; the transitions are spread over several state classes. For two or three simple states a `switch` may be clearer.

**Difference from Strategy.** Both delegate to an interchangeable object. A strategy is usually chosen by the client and does not know about other strategies; states know about each other and replace themselves as the object's life goes on.

**In the hotel domain.** Implemented in this lab: `Booking` with `PendingState`, `ConfirmedState`, `CheckedInState`, `CheckedOutState`, `CancelledState`.

### A.10 Strategy

**Intent.** Define a family of algorithms, put each one in its own class, and make them interchangeable, so the algorithm can be chosen at runtime.

**Structure.** A *Strategy* interface, *Concrete Strategies* with the same method, and a *Context* that holds a strategy and calls it without knowing which one it is. The strategy is given to the context from outside (constructor or setter), not chosen with `if/else` inside it.

**When to use.** When there are several ways to do the same thing (sorting, pricing, routing, compression) and they should be swapped without changing the code that uses them.

**Drawbacks.** The client must know the strategies to choose one; for one or two fixed algorithms it adds unnecessary classes.

**In the hotel domain.** A cancellation refund policy (`FlexibleRefund`: 100% until a day before; `ModerateRefund`: 50%; `NonRefundable`: 0%) chosen per booking.

### A.11 Template Method

**Intent.** Define the skeleton of an algorithm in a base class method and let subclasses redefine some steps without changing the order of the algorithm.

**Structure.** An *Abstract Class* with a `final` *template method* that calls the steps in a fixed order, some steps abstract (*primitive operations*) and some with a default (*hooks*); *Concrete Classes* implement the steps.

**When to use.** When several classes share the same algorithm and differ only in some steps: report generation, data import, game turns, test fixtures.

**Drawbacks.** Based on inheritance, so it is less flexible than composition. The template method must be `final`, or subclasses could change the order.

**In the hotel domain.** A `StayReport` with `final generate()` = header → rows → totals, where a daily report and a monthly report implement the rows differently.

### A.12 Visitor

**Intent.** Represent an operation to be performed on the elements of an object structure, so new operations can be added without changing the element classes.

**Structure.** A *Visitor* interface with one `visit` method per element type, *Concrete Visitors* (one per operation), and *Elements* with `accept(Visitor v) { v.visit(this); }`. The two calls (`accept`, then `visit`) select the right method for both the element type and the operation: **double dispatch**, with no `instanceof`.

**When to use.** When the element classes are stable but new operations are added often: compilers (AST operations), exporting a structure to several formats, reports over a fixed model.

**Drawbacks.** Adding a new element type means changing every visitor; visitors often need access to the elements' internals.

**In the hotel domain.** Visitors over rooms (`SingleRoom`, `DoubleRoom`, `Suite`) that compute cleaning time, export to CSV or check accessibility, without adding these methods to the room classes.

### A.13 Similar Patterns, Different Intent

| Patterns | Difference |
|---|---|
| **State vs Strategy** | Same structure (context delegates to an object). States change themselves during the object's life and know each other; a strategy is chosen from outside and stays until replaced. |
| **Command vs Strategy** | A command is *one request* (what to do, with its receiver and parameters) that can be stored and undone; a strategy is *one way of doing* a task, chosen for a context. |
| **Observer vs Mediator** | Observer broadcasts one-to-many and does not care what observers do; a mediator coordinates colleagues in both directions and knows them. |
| **Chain of Responsibility vs Decorator** | Both link objects. In a chain usually *one* handler handles the request and the rest pass it on; with decorators *every* layer adds its part. |
| **Template Method vs Strategy** | Template Method varies steps through inheritance (compile time); Strategy varies the whole algorithm through composition (runtime). |
| **Command + Memento** | Often used together: a command saves a memento before executing, and undo restores it. |

---

## References

- Vasile Drumea, *Behavioral Design Patterns*, Software Design Techniques and Mechanisms, Technical University of Moldova.
- E. Gamma, R. Helm, R. Johnson, J. Vlissides, *Design Patterns: Elements of Reusable Object-Oriented Software*, Addison-Wesley, 1994.
- SourceMaking, *Behavioral patterns*: https://sourcemaking.com/design_patterns/behavioral_patterns
- Refactoring.Guru, *Behavioral Design Patterns*: https://refactoring.guru/design-patterns/behavioral-patterns

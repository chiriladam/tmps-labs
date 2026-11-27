package hotel.domain.service;

import hotel.domain.booking.Booking;
import hotel.domain.events.BookingEvents;
import hotel.domain.models.Reservation;
import hotel.domain.models.Room;
import hotel.domain.models.RoomType;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Keeps rooms and bookings in memory (the BookingSystem class from Lab 1).
 * It is deliberately NOT a Singleton: like a database, it is created once by the
 * client and passed (injected) to the classes that need it.
 * Bookings are never deleted: a cancelled or checked-out booking stays in the list,
 * but its state no longer holds the room.
 */
public class InMemoryBookingSystem implements BookingSystem {

    private final ReservationNumberGenerator numberGenerator;
    private final BookingEvents events;
    private final Map<Integer, Room> rooms = new LinkedHashMap<>();
    private final Map<String, Booking> bookings = new LinkedHashMap<>();

    // the generator and the event channel are injected, so the dependencies are visible
    public InMemoryBookingSystem(ReservationNumberGenerator numberGenerator, BookingEvents events) {
        this.numberGenerator = numberGenerator;
        this.events = events;
    }

    @Override
    public synchronized void addRoom(Room room) {
        rooms.put(room.getNumber(), room);
    }

    @Override
    public synchronized List<Room> getRooms() {
        return List.copyOf(rooms.values());
    }

    @Override
    public synchronized Optional<Room> findAvailableRoom(RoomType type, LocalDate checkIn, LocalDate checkOut) {
        return rooms.values().stream()
                .filter(room -> room.getType() == type)
                .filter(room -> isAvailable(room, checkIn, checkOut))
                .findFirst();
    }

    @Override
    public synchronized Optional<Booking> book(Reservation reservation) {
        if (!isAvailable(reservation.getRoom(), reservation.getCheckIn(), reservation.getCheckOut())) {
            return Optional.empty();
        }
        Booking booking = new Booking(numberGenerator.next(), reservation, events);
        bookings.put(booking.code(), booking);
        return Optional.of(booking);
    }

    @Override
    public synchronized Optional<Booking> findBooking(String code) {
        return Optional.ofNullable(bookings.get(code));
    }

    @Override
    public synchronized List<Booking> getBookings() {
        return new ArrayList<>(bookings.values());
    }

    private boolean isAvailable(Room room, LocalDate checkIn, LocalDate checkOut) {
        return bookings.values().stream()
                .filter(Booking::holdsRoom)
                .map(Booking::reservation)
                .filter(r -> r.getRoom().getNumber() == room.getNumber())
                .noneMatch(r -> checkIn.isBefore(r.getCheckOut()) && r.getCheckIn().isBefore(checkOut));
    }
}

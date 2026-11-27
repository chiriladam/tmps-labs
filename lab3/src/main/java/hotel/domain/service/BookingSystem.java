package hotel.domain.service;

import hotel.domain.booking.Booking;
import hotel.domain.models.Reservation;
import hotel.domain.models.Room;
import hotel.domain.models.RoomType;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Stores the hotel's rooms and bookings.
 * It is an interface so that the FrontDesk depends on an abstraction: the demo uses
 * InMemoryBookingSystem, the unit tests use a stub that records every call.
 */
public interface BookingSystem {

    void addRoom(Room room);

    List<Room> getRooms();

    // a room is free when no booking that still holds it overlaps the dates
    Optional<Room> findAvailableRoom(RoomType type, LocalDate checkIn, LocalDate checkOut);

    // reserves the room and returns a new PENDING booking with a confirmation code,
    // or empty if the room is already taken for those dates
    Optional<Booking> book(Reservation reservation);

    Optional<Booking> findBooking(String code);

    List<Booking> getBookings();
}

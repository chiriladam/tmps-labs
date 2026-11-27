package hotel.client;

import hotel.domain.service.FrontDesk;

/**
 * Everything the client needs, wired together by HotelConfiguration:
 * the front desk (Facade) for bookings and the terminal for front-desk commands.
 */
public record Hotel(FrontDesk frontDesk, FrontDeskConsole console) {
}

package com.rubhesh.booking.booking;

import com.rubhesh.booking.booking.BookingDtos.BookingRequest;
import com.rubhesh.booking.booking.BookingDtos.BookingResponse;
import com.rubhesh.booking.common.BadRequestException;
import com.rubhesh.booking.common.ConflictException;
import com.rubhesh.booking.common.NotFoundException;
import com.rubhesh.booking.room.Room;
import com.rubhesh.booking.room.RoomRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;

@Service
public class BookingService {

    static final Duration MAX_DURATION = Duration.ofHours(8);

    private final BookingRepository bookings;
    private final RoomRepository rooms;

    public BookingService(BookingRepository bookings, RoomRepository rooms) {
        this.bookings = bookings;
        this.rooms = rooms;
    }

    @Transactional
    public BookingResponse create(BookingRequest req, String username) {
        if (!req.endTime().isAfter(req.startTime())) {
            throw new BadRequestException("endTime must be after startTime");
        }
        if (Duration.between(req.startTime(), req.endTime()).compareTo(MAX_DURATION) > 0) {
            throw new BadRequestException("A booking cannot be longer than " + MAX_DURATION.toHours() + " hours");
        }
        Room room = rooms.findById(req.roomId())
                .orElseThrow(() -> new NotFoundException("Room " + req.roomId() + " not found"));

        if (bookings.existsOverlap(room.getId(), req.startTime(), req.endTime())) {
            throw new ConflictException("Room " + room.getName() + " is already booked for that time");
        }
        return BookingResponse.from(bookings.save(new Booking(room, username, req.startTime(), req.endTime())));
    }

    @Transactional
    public BookingResponse cancel(Long bookingId, String username, boolean isAdmin) {
        Booking booking = bookings.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("Booking " + bookingId + " not found"));
        if (!isAdmin && !booking.getBookedBy().equals(username)) {
            throw new AccessDeniedException("You can only cancel your own bookings");
        }
        booking.cancel();
        // Mapped inside the transaction so the lazy room relation can still be read
        return BookingResponse.from(booking);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> mine(String username) {
        return bookings.findByBookedByOrderByStartTimeDesc(username).stream().map(BookingResponse::from).toList();
    }
}

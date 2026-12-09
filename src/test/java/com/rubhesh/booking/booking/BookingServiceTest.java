package com.rubhesh.booking.booking;

import com.rubhesh.booking.booking.BookingDtos.BookingRequest;
import com.rubhesh.booking.common.BadRequestException;
import com.rubhesh.booking.common.ConflictException;
import com.rubhesh.booking.common.NotFoundException;
import com.rubhesh.booking.room.Room;
import com.rubhesh.booking.room.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock BookingRepository bookings;
    @Mock RoomRepository rooms;
    @InjectMocks BookingService service;

    private Room room;
    private final LocalDateTime start = LocalDateTime.now().plusDays(1).withHour(10).withMinute(0);

    @BeforeEach
    void setUp() {
        room = new Room("Trent", 4, "Floor 1");
        ReflectionTestUtils.setField(room, "id", 1L);
    }

    @Test
    void createsBookingWhenSlotIsFree() {
        when(rooms.findById(1L)).thenReturn(Optional.of(room));
        when(bookings.existsOverlap(1L, start, start.plusHours(1))).thenReturn(false);
        when(bookings.save(any())).thenAnswer(inv -> inv.getArgument(0));

        BookingDtos.BookingResponse b = service.create(new BookingRequest(1L, start, start.plusHours(1)), "alice");

        assertThat(b.bookedBy()).isEqualTo("alice");
        assertThat(b.roomName()).isEqualTo("Trent");
        assertThat(b.status()).isEqualTo(Booking.Status.CONFIRMED);
    }

    @Test
    void rejectsOverlappingBooking() {
        when(rooms.findById(1L)).thenReturn(Optional.of(room));
        when(bookings.existsOverlap(1L, start, start.plusHours(1))).thenReturn(true);

        assertThatThrownBy(() -> service.create(new BookingRequest(1L, start, start.plusHours(1)), "alice"))
                .isInstanceOf(ConflictException.class);
        verify(bookings, never()).save(any());
    }

    @Test
    void rejectsEndBeforeStart() {
        assertThatThrownBy(() -> service.create(new BookingRequest(1L, start, start.minusMinutes(30)), "alice"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("after");
    }

    @Test
    void rejectsBookingLongerThanEightHours() {
        assertThatThrownBy(() -> service.create(new BookingRequest(1L, start, start.plusHours(9)), "alice"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsUnknownRoom() {
        when(rooms.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.create(new BookingRequest(99L, start, start.plusHours(1)), "alice"))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void userCannotCancelSomeoneElsesBooking() {
        Booking b = new Booking(room, "bob", start, start.plusHours(1));
        when(bookings.findById(5L)).thenReturn(Optional.of(b));

        assertThatThrownBy(() -> service.cancel(5L, "alice", false))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void adminCanCancelAnyBooking() {
        Booking b = new Booking(room, "bob", start, start.plusHours(1));
        when(bookings.findById(5L)).thenReturn(Optional.of(b));

        assertThat(service.cancel(5L, "admin", true).status()).isEqualTo(Booking.Status.CANCELLED);
    }
}

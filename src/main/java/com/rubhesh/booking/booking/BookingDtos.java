package com.rubhesh.booking.booking;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public final class BookingDtos {

    private BookingDtos() {}

    public record BookingRequest(
            @NotNull Long roomId,
            @NotNull @Future LocalDateTime startTime,
            @NotNull LocalDateTime endTime) {}

    public record BookingResponse(
            Long id,
            Long roomId,
            String roomName,
            String bookedBy,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Booking.Status status) {

        public static BookingResponse from(Booking b) {
            return new BookingResponse(b.getId(), b.getRoom().getId(), b.getRoom().getName(),
                    b.getBookedBy(), b.getStartTime(), b.getEndTime(), b.getStatus());
        }
    }
}

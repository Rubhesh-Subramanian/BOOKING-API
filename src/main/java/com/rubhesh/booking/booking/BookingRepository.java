package com.rubhesh.booking.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /**
     * Two intervals [s1, e1) and [s2, e2) overlap when s1 < e2 AND s2 < e1.
     * Cancelled bookings never block a slot.
     */
    @Query("""
            select count(b) > 0 from Booking b
            where b.room.id = :roomId
              and b.status = com.rubhesh.booking.booking.Booking.Status.CONFIRMED
              and b.startTime < :end
              and :start < b.endTime
            """)
    boolean existsOverlap(@Param("roomId") Long roomId,
                          @Param("start") LocalDateTime start,
                          @Param("end") LocalDateTime end);

    List<Booking> findByRoomIdAndStartTimeBetweenOrderByStartTime(Long roomId, LocalDateTime from, LocalDateTime to);

    List<Booking> findByBookedByOrderByStartTimeDesc(String bookedBy);
}

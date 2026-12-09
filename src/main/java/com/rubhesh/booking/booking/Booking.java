package com.rubhesh.booking.booking;

import com.rubhesh.booking.room.Room;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
public class Booking {

    public enum Status { CONFIRMED, CANCELLED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id")
    private Room room;

    @Column(name = "booked_by", nullable = false)
    private String bookedBy;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.CONFIRMED;

    protected Booking() {
        // for JPA
    }

    public Booking(Room room, String bookedBy, LocalDateTime startTime, LocalDateTime endTime) {
        this.room = room;
        this.bookedBy = bookedBy;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public void cancel() {
        this.status = Status.CANCELLED;
    }

    public Long getId() { return id; }
    public Room getRoom() { return room; }
    public String getBookedBy() { return bookedBy; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
    public Status getStatus() { return status; }
}

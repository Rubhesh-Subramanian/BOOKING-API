CREATE TABLE rooms (
    id        BIGSERIAL PRIMARY KEY,
    name      VARCHAR(100) NOT NULL UNIQUE,
    capacity  INT          NOT NULL CHECK (capacity > 0),
    location  VARCHAR(100) NOT NULL
);

CREATE TABLE bookings (
    id          BIGSERIAL PRIMARY KEY,
    room_id     BIGINT       NOT NULL REFERENCES rooms (id),
    booked_by   VARCHAR(100) NOT NULL,
    start_time  TIMESTAMP    NOT NULL,
    end_time    TIMESTAMP    NOT NULL,
    status      VARCHAR(20)  NOT NULL DEFAULT 'CONFIRMED',
    CONSTRAINT chk_time_order CHECK (end_time > start_time)
);

-- Speeds up the overlap check, which always filters by room and time range
CREATE INDEX idx_bookings_room_time ON bookings (room_id, start_time, end_time);
CREATE INDEX idx_bookings_user ON bookings (booked_by);

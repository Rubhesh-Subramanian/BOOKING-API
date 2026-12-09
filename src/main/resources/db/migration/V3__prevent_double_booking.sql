-- The service checks for overlaps first, but two requests arriving at the same
-- moment could both pass that check. This constraint makes the database the
-- final guard: no two CONFIRMED bookings for one room may overlap in time.
CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE bookings
    ADD CONSTRAINT no_overlapping_bookings
    EXCLUDE USING gist (
        room_id WITH =,
        tsrange(start_time, end_time, '[)') WITH &&
    ) WHERE (status = 'CONFIRMED');

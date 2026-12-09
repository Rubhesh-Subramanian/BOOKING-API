package com.rubhesh.booking.room;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoomRepository extends JpaRepository<Room, Long> {

    List<Room> findByCapacityGreaterThanEqualOrderByCapacityAsc(int minCapacity);
}

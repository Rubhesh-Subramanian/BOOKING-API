package com.rubhesh.booking.room;

import com.rubhesh.booking.common.NotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomRepository rooms;

    public RoomController(RoomRepository rooms) {
        this.rooms = rooms;
    }

    public record CreateRoomRequest(@NotBlank String name, @Min(1) int capacity, @NotBlank String location) {}

    @GetMapping
    public List<Room> list(@RequestParam(defaultValue = "1") int minCapacity) {
        return rooms.findByCapacityGreaterThanEqualOrderByCapacityAsc(minCapacity);
    }

    @GetMapping("/{id}")
    public Room get(@PathVariable Long id) {
        return rooms.findById(id).orElseThrow(() -> new NotFoundException("Room " + id + " not found"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Room create(@Valid @RequestBody CreateRoomRequest req) {
        return rooms.save(new Room(req.name(), req.capacity(), req.location()));
    }
}

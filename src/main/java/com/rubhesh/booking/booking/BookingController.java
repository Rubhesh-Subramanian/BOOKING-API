package com.rubhesh.booking.booking;

import com.rubhesh.booking.booking.BookingDtos.BookingRequest;
import com.rubhesh.booking.booking.BookingDtos.BookingResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(@Valid @RequestBody BookingRequest req, Authentication auth) {
        return service.create(req, auth.getName());
    }

    @GetMapping("/mine")
    public List<BookingResponse> mine(Authentication auth) {
        return service.mine(auth.getName());
    }

    @DeleteMapping("/{id}")
    public BookingResponse cancel(@PathVariable Long id, Authentication auth) {
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        return service.cancel(id, auth.getName(), isAdmin);
    }
}

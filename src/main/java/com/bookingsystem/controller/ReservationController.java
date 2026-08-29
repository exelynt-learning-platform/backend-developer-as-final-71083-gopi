package com.bookingsystem.controller;

import com.bookingsystem.dto.common.PageResponse;
import com.bookingsystem.dto.reservation.ReservationRequest;
import com.bookingsystem.dto.reservation.ReservationResponse;
import com.bookingsystem.dto.reservation.ReservationStatusUpdateRequest;
import com.bookingsystem.entity.ReservationStatus;
import com.bookingsystem.security.CustomUserDetails;
import com.bookingsystem.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
@Tag(name = "Reservations")
public class ReservationController {

    private final ReservationService reservationService;

    @GetMapping
    @Operation(summary = "List reservations with filtering, sorting and pagination. " +
            "ADMIN sees all reservations, USER sees only their own.")
    public ResponseEntity<PageResponse<ReservationResponse>> findAll(
            @AuthenticationPrincipal CustomUserDetails principal,
            @Parameter(description = "Filter by status: PENDING, CONFIRMED, CANCELLED")
            @RequestParam(required = false) ReservationStatus status,
            @Parameter(description = "Minimum price filter") @RequestParam(required = false) BigDecimal minPrice,
            @Parameter(description = "Maximum price filter") @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {

        Sort sort = sortDir.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();
        PageRequest pageable = PageRequest.of(page, size, sort);

        return ResponseEntity.ok(PageResponse.from(
                reservationService.findAll(principal, status, minPrice, maxPrice, pageable)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a reservation by id (own reservation, or any reservation if ADMIN)")
    public ResponseEntity<ReservationResponse> findById(@PathVariable Long id,
                                                         @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(reservationService.findById(id, principal));
    }

    @PostMapping
    @Operation(summary = "Create a reservation for the authenticated user " +
            "(identity is taken from the JWT, not from the request body)")
    public ResponseEntity<ReservationResponse> create(@Valid @RequestBody ReservationRequest request,
                                                       @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reservationService.create(request, principal));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Fully update a reservation (ADMIN only)")
    public ResponseEntity<ReservationResponse> update(@PathVariable Long id,
                                                       @Valid @RequestBody ReservationRequest request) {
        return ResponseEntity.ok(reservationService.update(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update reservation status, e.g. confirm or cancel (ADMIN only)")
    public ResponseEntity<ReservationResponse> updateStatus(@PathVariable Long id,
                                                             @Valid @RequestBody ReservationStatusUpdateRequest request) {
        return ResponseEntity.ok(reservationService.updateStatus(id, request));
    }

    @PatchMapping("/{id}/cancel")
    @Operation(summary = "Cancel own PENDING reservation (USER); ADMIN can cancel any reservation")
    public ResponseEntity<ReservationResponse> cancel(@PathVariable Long id,
                                                       @AuthenticationPrincipal CustomUserDetails principal) {
        return ResponseEntity.ok(reservationService.cancelOwn(id, principal));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete a reservation (ADMIN only)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        reservationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}

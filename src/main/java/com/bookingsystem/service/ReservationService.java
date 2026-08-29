package com.bookingsystem.service;

import com.bookingsystem.dto.reservation.ReservationRequest;
import com.bookingsystem.dto.reservation.ReservationResponse;
import com.bookingsystem.dto.reservation.ReservationStatusUpdateRequest;
import com.bookingsystem.entity.Reservation;
import com.bookingsystem.entity.ReservationStatus;
import com.bookingsystem.entity.Resource;
import com.bookingsystem.entity.Role;
import com.bookingsystem.entity.User;
import com.bookingsystem.exception.BadRequestException;
import com.bookingsystem.exception.ForbiddenOperationException;
import com.bookingsystem.exception.NotFoundException;
import com.bookingsystem.repository.ReservationRepository;
import com.bookingsystem.repository.ResourceRepository;
import com.bookingsystem.repository.UserRepository;
import com.bookingsystem.security.CustomUserDetails;
import com.bookingsystem.specification.ReservationSpecification;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final ResourceRepository resourceRepository;
    private final UserRepository userRepository;

    @Transactional
    public ReservationResponse create(ReservationRequest request, CustomUserDetails principal) {
        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new BadRequestException("End time must be after start time");
        }

        Resource resource = resourceRepository.findById(request.getResourceId())
                .orElseThrow(() -> new NotFoundException("Resource not found with id: " + request.getResourceId()));

        if (!resource.isAvailable()) {
            throw new BadRequestException("Resource is not available for booking");
        }

        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new NotFoundException("Authenticated user not found"));

        Reservation reservation = Reservation.builder()
                .resource(resource)
                .user(user)
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .price(request.getPrice())
                .notes(request.getNotes())
                .status(ReservationStatus.PENDING)
                .build();

        return toResponse(reservationRepository.save(reservation));
    }

    @Transactional(readOnly = true)
    public Page<ReservationResponse> findAll(CustomUserDetails principal,
                                              ReservationStatus status,
                                              BigDecimal minPrice,
                                              BigDecimal maxPrice,
                                              Pageable pageable) {
        Long userIdFilter = isAdmin(principal) ? null : principal.getId();
        Specification<Reservation> spec = ReservationSpecification.withFilters(userIdFilter, status, minPrice, maxPrice);
        return reservationRepository.findAll(spec, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ReservationResponse findById(Long id, CustomUserDetails principal) {
        Reservation reservation = getEntityOrThrow(id);
        assertOwnerOrAdmin(reservation, principal);
        return toResponse(reservation);
    }

    @Transactional
    public ReservationResponse update(Long id, ReservationRequest request) {
        Reservation reservation = getEntityOrThrow(id);

        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new BadRequestException("End time must be after start time");
        }

        if (!reservation.getResource().getId().equals(request.getResourceId())) {
            Resource resource = resourceRepository.findById(request.getResourceId())
                    .orElseThrow(() -> new NotFoundException("Resource not found with id: " + request.getResourceId()));
            reservation.setResource(resource);
        }

        reservation.setStartTime(request.getStartTime());
        reservation.setEndTime(request.getEndTime());
        reservation.setPrice(request.getPrice());
        reservation.setNotes(request.getNotes());

        return toResponse(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationResponse updateStatus(Long id, ReservationStatusUpdateRequest request) {
        Reservation reservation = getEntityOrThrow(id);
        reservation.setStatus(request.getStatus());
        return toResponse(reservationRepository.save(reservation));
    }

    @Transactional
    public ReservationResponse cancelOwn(Long id, CustomUserDetails principal) {
        Reservation reservation = getEntityOrThrow(id);
        assertOwnerOrAdmin(reservation, principal);

        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new BadRequestException("Reservation is already cancelled");
        }
        if (reservation.getStatus() == ReservationStatus.CONFIRMED && !isAdmin(principal)) {
            throw new BadRequestException("Confirmed reservations can only be cancelled by an administrator");
        }

        reservation.setStatus(ReservationStatus.CANCELLED);
        return toResponse(reservationRepository.save(reservation));
    }

    @Transactional
    public void delete(Long id) {
        Reservation reservation = getEntityOrThrow(id);
        reservationRepository.delete(reservation);
    }

    private void assertOwnerOrAdmin(Reservation reservation, CustomUserDetails principal) {
        if (isAdmin(principal)) {
            return;
        }
        if (!reservation.getUser().getId().equals(principal.getId())) {
            throw new ForbiddenOperationException("You do not have access to this reservation");
        }
    }

    private boolean isAdmin(CustomUserDetails principal) {
        return principal.getUser().getRole() == Role.ADMIN;
    }

    private Reservation getEntityOrThrow(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Reservation not found with id: " + id));
    }

    private ReservationResponse toResponse(Reservation reservation) {
        return ReservationResponse.builder()
                .id(reservation.getId())
                .resourceId(reservation.getResource().getId())
                .resourceName(reservation.getResource().getName())
                .userId(reservation.getUser().getId())
                .username(reservation.getUser().getUsername())
                .startTime(reservation.getStartTime())
                .endTime(reservation.getEndTime())
                .status(reservation.getStatus())
                .price(reservation.getPrice())
                .notes(reservation.getNotes())
                .createdAt(reservation.getCreatedAt())
                .updatedAt(reservation.getUpdatedAt())
                .build();
    }
}

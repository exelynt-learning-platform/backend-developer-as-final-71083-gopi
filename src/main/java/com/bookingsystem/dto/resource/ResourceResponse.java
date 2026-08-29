package com.bookingsystem.dto.resource;

import com.bookingsystem.entity.ResourceType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
@AllArgsConstructor
public class ResourceResponse {
    private Long id;
    private String name;
    private String description;
    private ResourceType type;
    private String location;
    private Integer capacity;
    private boolean available;
    private Instant createdAt;
    private Instant updatedAt;
}

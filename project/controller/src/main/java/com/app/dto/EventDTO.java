package com.app.dto;

import java.time.LocalDate;

/**
 * Data Transfer Object for events.
 *
 * The constructor that takes all fields is used by OverseerRepository
 * in its JPQL "new com.com.app.dto.EventDTO(...)" projection query, so
 * the parameter order here must exactly match that query.
 */
public class EventDTO {

    private Long      id;
    private String    name;
    private String    description;
    private LocalDate startDate;
    private LocalDate endDate;
    private String    startAddress;
    private String    endAddress;
    private String    status;
    private String    thumbnail;
    private Long      organizerId;

    // Fields used by EventService when building DTOs from Event entities
    private String  organizerName;
    private Double  organizerRating;

    // ----------------------------------------------------------------
    // No-arg constructor (required by Spring / Jackson deserialisation)
    // ----------------------------------------------------------------
    public EventDTO() {}

    // ----------------------------------------------------------------
    // All-args constructor — used by OverseerRepository JPQL projection.
    // Parameter order must match the SELECT clause in that query exactly.
    // ----------------------------------------------------------------
    public EventDTO(Long id,
                    String name,
                    String description,
                    LocalDate startDate,
                    LocalDate endDate,
                    String startAddress,
                    String endAddress,
                    String status,
                    String thumbnail,
                    Long organizerId) {
        this.id           = id;
        this.name         = name;
        this.description  = description;
        this.startDate    = startDate;
        this.endDate      = endDate;
        this.startAddress = startAddress;
        this.endAddress   = endAddress;
        this.status       = status;
        this.thumbnail    = thumbnail;
        this.organizerId  = organizerId;
    }

    // ----------------------------------------------------------------
    // Getters and Setters
    // ----------------------------------------------------------------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public String getStartAddress() { return startAddress; }
    public void setStartAddress(String startAddress) { this.startAddress = startAddress; }

    public String getEndAddress() { return endAddress; }
    public void setEndAddress(String endAddress) { this.endAddress = endAddress; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getThumbnail() { return thumbnail; }
    public void setThumbnail(String thumbnail) { this.thumbnail = thumbnail; }

    public Long getOrganizerId() { return organizerId; }
    public void setOrganizerId(Long organizerId) { this.organizerId = organizerId; }

    public String getOrganizerName() { return organizerName; }
    public void setOrganizerName(String organizerName) { this.organizerName = organizerName; }

    public Double getOrganizerRating() { return organizerRating; }
    public void setOrganizerRating(Double organizerRating) { this.organizerRating = organizerRating; }
}
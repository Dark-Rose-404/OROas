package com.app.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.io.Serializable;
import java.util.List;

@Entity
@Table(name = "tasks")
public class Task implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private int number;

    @Column(columnDefinition = "text")
    private String description;

    @Enumerated(EnumType.STRING)
    private Category category;

    private double difficulty;

    private double points;

    private String address;

    @Column(name = "coordinate_x")
    private Double coordinateX;

    @Column(name = "coordinate_y")
    private Double coordinateY;

    @Column(name = "sequence_number")
    private int sequenceNumber;

    @Column(name = "creator_id")
    private Long creatorId;

    @ManyToOne
    @JoinColumn(name = "supervisor_id")
    private Supervisor supervisor;

    // ----------------------------------------------------------------
    // Relationship to events via the event_tasks join table.
    // Required by OverseerRepository JPQL queries (JOIN t.events e).
    // Marked @JsonIgnore to prevent infinite serialisation loops.
    // ----------------------------------------------------------------
    @JsonIgnore
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "event_tasks",
            joinColumns        = @JoinColumn(name = "task_id"),
            inverseJoinColumns = @JoinColumn(name = "event_id")
    )
    private List<Event> events;

    // ----------------------------
    // Constructors
    // ----------------------------

    public Task() {}

    // ----------------------------
    // Getters and Setters
    // ----------------------------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public int getNumber() { return number; }
    public void setNumber(int number) { this.number = number; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }

    public double getDifficulty() { return difficulty; }
    public void setDifficulty(double difficulty) { this.difficulty = difficulty; }

    public double getPoints() { return points; }
    public void setPoints(double points) { this.points = points; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public Double getCoordinateX() { return coordinateX; }
    public void setCoordinateX(Double coordinateX) { this.coordinateX = coordinateX; }

    public Double getCoordinateY() { return coordinateY; }
    public void setCoordinateY(Double coordinateY) { this.coordinateY = coordinateY; }

    public int getSequenceNumber() { return sequenceNumber; }
    public void setSequenceNumber(int sequenceNumber) { this.sequenceNumber = sequenceNumber; }

    public Long getCreatorId() { return creatorId; }
    public void setCreatorId(Long creatorId) { this.creatorId = creatorId; }

    public Supervisor getSupervisor() { return supervisor; }
    public void assignOverseer(Supervisor supervisor) { this.supervisor = supervisor; }

    public List<Event> getEvents() { return events; }
    public void setEvents(List<Event> events) { this.events = events; }
}
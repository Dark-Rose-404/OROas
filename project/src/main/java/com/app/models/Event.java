package com.app.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "events")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name")
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "start_address")
    private String startAddress;

    @Column(name = "end_address")
    private String endAddress;

    @Column(name = "start_coordinate_x")
    private Double startCoordinateX;
    @Column(name = "start_coordinate_y")
    private Double startCoordinateY;

    @Column(name = "end_coordinate_x")
    private Double endCoordinateX;
    @Column(name = "end_coordinate_y")
    private Double endCoordinateY;

    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private EventStatus status = EventStatus.not_started;

    @Column(name = "thumbnail")
    private String thumbnail;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organizer_id", nullable = false)
    private Organizer organizer;

    @JsonIgnore
    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Group> groups;

    public enum EventStatus {
        not_started, started, finished, cancelled
    }

    @ManyToMany
    @JoinTable(
            name = "event_tasks",
            joinColumns = @JoinColumn(name = "event_id"),
            inverseJoinColumns = @JoinColumn(name = "task_id")
    )
    private List<Task> tasks;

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

    public EventStatus getStatus() { return status; }
    public void setStatus(EventStatus status) { this.status = status; }

    public String getThumbnail() { return thumbnail; }
    public void setThumbnail(String thumbnail) { this.thumbnail = thumbnail; }

    public Organizer getOrganizer() { return organizer; }
    public void setOrganizer(Organizer organizer) { this.organizer = organizer; }

    public List<Group> getGroups() { return groups; }
    public void setGroups(List<Group> groups) { this.groups = groups; }

    public List<Task> getTasks() {
        return tasks;
    }

    public void setTasks(List<Task> tasks){
        this.tasks = tasks;
    }

    public Double getStartCoordinateX() {
        return startCoordinateX;
    }

    public void setStartCoordinateX(Double startCoordinateX) {
        this.startCoordinateX = startCoordinateX;
    }

    public Double getStartCoordinateY() {
        return startCoordinateY;
    }

    public void setStartCoordinateY(Double startCoordinateY) {
        this.startCoordinateY = startCoordinateY;
    }

    public Double getEndCoordinateX() {
        return endCoordinateX;
    }

    public void setEndCoordinateX(Double endCoordinateX) {
        this.endCoordinateX = endCoordinateX;
    }

    public Double getEndCoordinateY() {
        return endCoordinateY;
    }

    public void setEndCoordinateY(Double endCoordinateY) {
        this.endCoordinateY = endCoordinateY;
    }

}

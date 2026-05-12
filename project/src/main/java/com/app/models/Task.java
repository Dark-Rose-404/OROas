package com.app.models;

import jakarta.persistence.*;
import java.io.Serializable;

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
    private String coordinateX;

    @Column(name = "coordinate_y")
    private String coordinateY;

    @Column(name = "sequence_number")
    private int sequenceNumber;

    @Column(name = "creator_id")
    private Long creatorId;

    @Column(name = "supervisor_id")
    private Long supervisorId;

    // ----------------------------
    // Constructors
    // ----------------------------

    public Task() {}

    public Task(Long id, int number, String description, Category category,
                double difficulty, double points, String address,
                String coordinateX, String coordinateY,
                int sequenceNumber, Long creatorId, Long supervisorId) {
        this.id = id;
        this.number = number;
        this.description = description;
        this.category = category;
        this.difficulty = difficulty;
        this.points = points;
        this.address = address;
        this.coordinateX = coordinateX;
        this.coordinateY = coordinateY;
        this.sequenceNumber = sequenceNumber;
        this.creatorId = creatorId;
        this.supervisorId = supervisorId;
    }

    // ----------------------------
    // Getters and Setters
    // ----------------------------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public int getNumber() {
        return number;
    }

    public void setNumber(int number) {
        this.number = number;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public double getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(double difficulty) {
        this.difficulty = difficulty;
    }

    public double getPoints() {
        return points;
    }

    public void setPoints(double points) {
        this.points = points;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getCoordinateX() {
        return coordinateX;
    }

    public void setCoordinateX(String coordinateX) {
        this.coordinateX = coordinateX;
    }

    public String getCoordinateY() {
        return coordinateY;
    }

    public void setCoordinateY(String coordinateY) {
        this.coordinateY = coordinateY;
    }

    public int getSequenceNumber() {
        return sequenceNumber;
    }

    public void setSequenceNumber(int sequenceNumber) {
        this.sequenceNumber = sequenceNumber;
    }

    public Long getCreatorId() {
        return creatorId;
    }

    public void setCreatorId(Long creatorId) {
        this.creatorId = creatorId;
    }

    public Long getSupervisorId() {
        return supervisorId;
    }

    public void setSupervisorId(Long supervisorId) {
        this.supervisorId = supervisorId;
    }
}
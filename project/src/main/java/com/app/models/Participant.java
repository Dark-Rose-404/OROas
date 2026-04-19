package com.app.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "participants")
@PrimaryKeyJoinColumn(name = "id")
public class Participant extends User {

    @Column(name = "address")
    private String address;

    @Column(name = "rating", nullable = false)
    private Double rating = 0.0;

    @JsonIgnore
    @OneToMany(mappedBy = "participant", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Registration> registrations;

    @JsonIgnore
    @OneToMany(mappedBy = "author", fetch = FetchType.LAZY)
    private List<Review> writtenReviews;

    @JsonIgnore
    @OneToMany(mappedBy = "recipientParticipant", fetch = FetchType.LAZY)
    private List<Review> receivedReviews;

    @JsonIgnore
    @OneToMany(mappedBy = "participant", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<FreeDay> freeDays;

    // Getters and setters
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }
    public List<Registration> getRegistrations() { return registrations; }
    public void setRegistrations(List<Registration> registrations) { this.registrations = registrations; }
    public List<Review> getWrittenReviews() { return writtenReviews; }
    public void setWrittenReviews(List<Review> writtenReviews) { this.writtenReviews = writtenReviews; }
    public List<Review> getReceivedReviews() { return receivedReviews; }
    public void setReceivedReviews(List<Review> receivedReviews) { this.receivedReviews = receivedReviews; }
    public List<FreeDay> getFreeDays() { return freeDays; }
    public void setFreeDays(List<FreeDay> freeDays) { this.freeDays = freeDays; }
}

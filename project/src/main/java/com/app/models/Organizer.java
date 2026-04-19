package com.app.models;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "organizers")
@PrimaryKeyJoinColumn(name = "id")
public class Organizer extends User {

    @Column(name = "rating", nullable = false)
    private Double rating = 0.0;

    @OneToMany(mappedBy = "organizer", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Event> events;

    @OneToMany(mappedBy = "recipientOrganizer", fetch = FetchType.LAZY)
    private List<Review> receivedReviews;

    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }

    public List<Event> getEvents() { return events; }
    public void setEvents(List<Event> events) { this.events = events; }

    public List<Review> getReceivedReviews() { return receivedReviews; }
    public void setReceivedReviews(List<Review> receivedReviews) { this.receivedReviews = receivedReviews; }
}

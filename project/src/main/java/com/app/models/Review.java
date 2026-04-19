package com.app.models;

import jakarta.persistence.*;

@Entity
@Table(name = "reviews")
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "title")
    private String title;

    @Column(name = "detailed_text", columnDefinition = "TEXT")
    private String detailedText;

    @Column(name = "rating", nullable = false)
    private Double rating = 0.0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipient_participant_id")
    private Participant recipientParticipant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipient_organizer_id")
    private Organizer recipientOrganizer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private Participant author;

    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDetailedText() { return detailedText; }
    public void setDetailedText(String detailedText) { this.detailedText = detailedText; }
    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }
    public Participant getRecipientParticipant() { return recipientParticipant; }
    public void setRecipientParticipant(Participant recipientParticipant) { this.recipientParticipant = recipientParticipant; }
    public Organizer getRecipientOrganizer() { return recipientOrganizer; }
    public void setRecipientOrganizer(Organizer recipientOrganizer) { this.recipientOrganizer = recipientOrganizer; }
    public Participant getAuthor() { return author; }
    public void setAuthor(Participant author) { this.author = author; }

    public Long getParticipantId() {
        return recipientParticipant != null ? recipientParticipant.getId() : null;
    }

    public Long getEventId() {  // assuming "group" represents the event
        return getId(); // TODO
    }
}

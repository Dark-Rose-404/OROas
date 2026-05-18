package com.app.dto;

public class ReviewDTO {

    private Long id;
    private String title;
    private String detailedText;
    private Double rating;
    private Long recipientParticipantId;
    private Long recipientOrganizerId;
    private Long authorId;
    private String authorFullName;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDetailedText() { return detailedText; }
    public void setDetailedText(String detailedText) { this.detailedText = detailedText; }

    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }

    public Long getRecipientParticipantId() { return recipientParticipantId; }
    public void setRecipientParticipantId(Long recipientParticipantId) { this.recipientParticipantId = recipientParticipantId; }

    public Long getRecipientOrganizerId() { return recipientOrganizerId; }
    public void setRecipientOrganizerId(Long recipientOrganizerId) { this.recipientOrganizerId = recipientOrganizerId; }

    public Long getAuthorId() { return authorId; }
    public void setAuthorId(Long authorId) { this.authorId = authorId; }

    public String getAuthorFullName() { return authorFullName; }
    public void setAuthorFullName(String authorFullName) { this.authorFullName = authorFullName; }

    public String getAuthorName() { return authorFullName; }
}

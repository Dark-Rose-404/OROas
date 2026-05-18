package com.app.models;

import jakarta.persistence.*;

@Entity
@Table(name = "administrators")
@PrimaryKeyJoinColumn(name = "id")
public class Administrator extends User {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "confirmed_by")
    private Administrator confirmedBy;

    public Administrator getConfirmedBy() { return confirmedBy; }
    public void setConfirmedBy(Administrator confirmedBy) { this.confirmedBy = confirmedBy; }
}

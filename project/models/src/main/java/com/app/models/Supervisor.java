package com.app.models;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "supervisors")

@PrimaryKeyJoinColumn(name = "id")

public class Supervisor extends User {

    public Supervisor() {
    }
}
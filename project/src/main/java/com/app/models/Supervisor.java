package com.app.models;

import jakarta.persistence.*;

@Entity
@Table(name = "supervisors")
@PrimaryKeyJoinColumn(name = "id")
public class Supervisor extends User {
    // No additional fields in schema.sql for now
}

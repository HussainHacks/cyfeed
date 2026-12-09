package com.cs309.exp1.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name="orgs")
@Getter
@Setter
@NoArgsConstructor


public class Org {

    @Id
    @GeneratedValue
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(length = 1000)
    private String description;

    private String email;

    private Long ownerId;

    public Org(String name, String description, String email){
        this.name = name;
        this.description = description;
        this.email = email;

    }

}

package com.gui.hidden_fleet.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "matchs")
public class Match {

    @Id
    long id;
}

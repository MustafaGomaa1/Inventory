package com.enterprise.inventory.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class Location {
    @Column(nullable = false,length = 20)
    private String city;
    @Column(nullable = false,length = 20)
    private String state;
    @Column(nullable = false, length = 20)
    private String country;
    @Column(nullable = false,length = 20)
    private String street;
    @Column(nullable = false,length = 20)
    private String number;
}

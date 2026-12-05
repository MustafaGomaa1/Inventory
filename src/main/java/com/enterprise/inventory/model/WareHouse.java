package com.enterprise.inventory.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.Set;

@Entity
@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter


public class WareHouse {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false,length = 20)
    private String name;
    @Column(nullable = false,unique = true,length = 100)
    private String email;
    @Embedded
    private Location location;
    private boolean active;
    @CreationTimestamp
    private LocalDateTime createAt;
    @UpdateTimestamp
    private LocalDateTime updateAt;
    @OneToOne(cascade = CascadeType.ALL,fetch = FetchType.EAGER)
    private User manager;
    @OneToMany(mappedBy = "wareHouse",cascade = CascadeType.ALL)
    private Set<User> employees;
    private Set<Suppliers> suppliers;
    @OneToMany(mappedBy = "wareHouse")
    private Set<Storage>storages;
}

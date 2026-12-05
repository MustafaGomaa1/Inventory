package com.enterprise.inventory.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Entity(name = "user")
@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
@Builder

public class User implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true,nullable = false,length = 100)
    private String username;
    @Column(nullable = false)
    private String password;
    @Column(nullable = false,unique = true,length = 150)
    private String email;
    @Column(nullable = false,length = 100)
    private String fullName;
    @Column(nullable = false,length = 50)
    private String phoneNumber;
    @Embedded
    private Location location;
    @ManyToOne(fetch = FetchType.EAGER)
    private WareHouse wareHouse;
    @Column(nullable = false)
    @CreationTimestamp
    private LocalDateTime createAt;
    @Column(nullable = false)
    @UpdateTimestamp
    private LocalDateTime updateAt;
    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id",referencedColumnName = "id"),
            inverseJoinColumns = @JoinColumn(name = "role_id",referencedColumnName = "id")
    )
    private Set<Role> roles;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roles.stream().flatMap(role -> role.getPermissions().stream()).
                map(permission -> new SimpleGrantedAuthority(permission.getName())).collect(Collectors.toSet());
    }
}

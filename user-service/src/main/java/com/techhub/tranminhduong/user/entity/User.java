package com.techhub.tranminhduong.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @Column(length = 30)
    private String phone;
    @com.fasterxml.jackson.annotation.JsonIgnore
    private String passwordHash;
    @Column(columnDefinition="boolean default false", nullable=false)
    private boolean locked;
    @Column(columnDefinition="boolean default false", nullable=false)
    private boolean admin;
    @Column(columnDefinition="bigint default 0", nullable=false)
    private long tokenVersion;

    public String passwordHash() { return passwordHash; }
    public boolean isLocked() { return locked; }
    public boolean isAdmin() { return admin; }
    public long version() { return tokenVersion; }
    public void revoke() { tokenVersion++; }
    public void lock(boolean value) { locked=value; revoke(); }
    public void changePassword(String hash) { passwordHash=hash; revoke(); }

    public User() {
    }

    public User(String fullName, String email, String phone) {
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}

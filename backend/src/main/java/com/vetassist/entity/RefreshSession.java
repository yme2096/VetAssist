package com.vetassist.entity;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="refresh_sessions")
public class RefreshSession {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(name="user_id",nullable=false) public Long userId;
 @Column(nullable=false,unique=true,length=64) public String tokenHash;
 @Column(nullable=false) public Instant expiresAt;
 @Column(nullable=false) public boolean revoked=false;
 @Column(nullable=false,updatable=false) public Instant createdAt=Instant.now();
}

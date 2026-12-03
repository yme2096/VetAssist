package com.vetassist.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="account_action_tokens")
public class AccountActionToken {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(optional=false) @JoinColumn(name="user_id",nullable=false) public AppUser user;
 @Column(name="token_hash",nullable=false,unique=true,length=64) public String tokenHash;
 @Column(nullable=false,length=24) public String purpose;
 @Column(name="expires_at",nullable=false) public Instant expiresAt;
 @Column(name="consumed_at") public Instant consumedAt;
 @Column(name="created_at",nullable=false,updatable=false) public Instant createdAt=Instant.now();
}

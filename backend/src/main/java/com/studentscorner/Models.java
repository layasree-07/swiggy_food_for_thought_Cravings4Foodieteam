package com.studentscorner;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity @Table(name="app_users",uniqueConstraints=@UniqueConstraint(columnNames="email")) class AppUser {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false) public String email;
 @Column(nullable=false) public String passwordHash;
 @Column(nullable=false) public String role;
 public String displayName;
 public boolean demo;
}
@Entity class SessionToken {
 @Id public String tokenHash;
 @ManyToOne(optional=false) public AppUser user;
 public Instant expiresAt;
}
@Entity class Restaurant {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne public AppUser owner;
 public String name; public String category;
 public String eta="30 min"; public double rating=4.4;
 public boolean demo;
}
@Entity class MenuItem {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(optional=false) public Restaurant restaurant;
 public String name; public String description; public String category="Meals";
 @Column(precision=10,scale=2) public BigDecimal price;
 public boolean vegetarian;public boolean available=true;public boolean verified=false;
 public Instant updatedAt=Instant.now();
 public String imagePath;
}
@Entity class FoodOrder {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(optional=false) public AppUser student;
 @ManyToOne(optional=false) public Restaurant restaurant;
 public String status="Order Confirmed";
 public Instant createdAt=Instant.now();
 public Instant eta=createdAt.plusSeconds(30*60);
 public Instant deliveredAt;
 @Column(precision=10,scale=2) public BigDecimal subtotal,deliveryFee,platformFee,packaging,tax,creditUsed,total;
 public boolean creditIssued;
}
@Entity class OrderLine {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(optional=false) public FoodOrder order;
 public String itemName;
 @Column(precision=10,scale=2) public BigDecimal unitPrice;
 public int quantity;
}
@Entity @Table(uniqueConstraints=@UniqueConstraint(columnNames="source_order_id")) class WalletCredit {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(optional=false) public AppUser student;
 @OneToOne(optional=false) @JoinColumn(name="source_order_id",unique=true) public FoodOrder sourceOrder;
 @Column(precision=10,scale=2) public BigDecimal amount,remaining;
 public Instant issuedAt=Instant.now();public Instant expiresAt=issuedAt.plusSeconds(30L*24*3600);
 public String reason="Delivery exceeded confirmed ETA and 15-minute grace period";
}
@Entity class CreditUse {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(optional=false) public WalletCredit credit;
 @ManyToOne(optional=false) public FoodOrder order;
 @Column(precision=10,scale=2) public BigDecimal amount;
 public Instant createdAt=Instant.now();
}

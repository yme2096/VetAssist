package com.vetassist.entity;
import jakarta.persistence.*;
@Entity @Table(name="prescription_items") public class PrescriptionItem{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(optional=false) @JoinColumn(name="prescription_id",nullable=false) public Prescription prescription;
 @Column(nullable=false,length=200) public String medicineName;@Column(nullable=false,length=500) public String doseInstruction;@Column(nullable=false,length=120) public String route;@Column(nullable=false,length=200) public String frequency;@Column(nullable=false,length=200) public String duration;@Column(length=1000) public String additionalInstructions;
 @Column(nullable=false) public Integer milkWithdrawalDays;@Column(nullable=false) public Integer meatWithdrawalDays;
}

package com.bank.bank_backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "branches")
@Getter
@Setter
@NoArgsConstructor
public class Branch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "branch_id")
    private Long id;

    @Column(name = "branch_code", nullable = false, unique = true)
    private String branchCode;

    @Column(name = "branch_name", nullable = false)
    private String branchName;

    @Column(name = "ifsc_code", nullable = false, unique = true)
    private String ifscCode;

    @Column(nullable = false)
    private String city;

    @Column(nullable = false)
    private String state;

    private String address;
    private String phone;
    public Long getId() { return id; }
    public String getBranchCode() { return branchCode; }
    public String getBranchName() { return branchName; }
    public String getIfscCode() { return ifscCode; }
    public String getCity() { return city; }
    public String getState() { return state; }
    public String getAddress() { return address; }
    public String getPhone() { return phone; }
    
    public void setBranchCode(String branchCode) { this.branchCode = branchCode; }
    public void setBranchName(String branchName) { this.branchName = branchName; }
    public void setIfscCode(String ifscCode) { this.ifscCode = ifscCode; }
    public void setCity(String city) { this.city = city; }
    public void setState(String state) { this.state = state; }
    public void setAddress(String address) { this.address = address; }
    public void setPhone(String phone) { this.phone = phone; }
}
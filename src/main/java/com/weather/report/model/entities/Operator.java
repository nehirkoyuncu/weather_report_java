package com.weather.report.model.entities;

import jakarta.persistence.*;

@Entity
@Table(name = "WR_OPERATOR")
public class Operator {

    @Id
    private String email;
    
    private String firstName;
    private String lastName;
    private String phoneNumber;
  public Operator(){

  }

  public Operator(String firstName, String lastName, String email, String phoneNumber) {
    this.firstName = firstName;
    this.lastName = lastName;
    this.email = email;
    this.phoneNumber = phoneNumber;
  }

  public String getFirstName() {
    return firstName;
  }

  public String getLastName() {
    return lastName;
  }

  public String getEmail() {
    return email;
  }

  public String getPhoneNumber() {
    return phoneNumber;
  }

  public void setFirstName(String firstName) {
    this.firstName=firstName;
  }
public void setLastName(String lastName) {
    this.lastName = lastName;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public void setPhoneNumber(String phoneNumber) {
    this.phoneNumber = phoneNumber;
  }

}

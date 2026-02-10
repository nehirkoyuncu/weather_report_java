package com.weather.report.model.entities;

import com.weather.report.model.Timestamped;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;

import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;



/// A _sensor_ measures a physical quantity and periodically sends the corresponding measurements.
/// 
/// A sensor may have a _threshold_ defined by the user to detect anomalous behaviours.

@Entity
public class Sensor extends Timestamped {
  @Id
  private String code;

  private String name;
  private String description;

  @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
  private Threshold threshold;

  public Sensor() {
    // JPA
  }

  public Sensor(String code, String name, String description) {
    this.code = code;
    this.name = name;
    this.description = description;
  }


  public Threshold getThreshold() {
    return threshold;
  }

  public String getCode() {
    return code;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }
  
  public void setThreshold(Threshold threshold) {
    this.threshold = threshold;
  }

  public void setName(String name) {
    this.name = name;
  }

  public void setDescription(String description) {
    this.description = description;
  }

  
  @ManyToOne(fetch = FetchType.EAGER)
  @JoinColumn(name = "gateway_code")
  private Gateway gateway;
  public Gateway getGateway() {
    return gateway;
  }

  public void setGateway(Gateway gateway) {
    this.gateway = gateway;
  }



  

}

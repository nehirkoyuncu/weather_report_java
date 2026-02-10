package com.weather.report.model.entities;

import com.weather.report.model.ThresholdType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/// A _threshold_ defines an acceptable limit for the values measured by a sensor.
/// 
/// It **always** consists of a numeric value and a 
/// [ThresholdType][com.weather.report.model.ThresholdType] that the system must apply to decide whether a measurement is anomalous.

@Entity
@Table(name = "THRESHOLDS")
public class Threshold {
  
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "threshold_value")
  private double value;


  @Enumerated(EnumType.STRING)
  @Column(name = "threshold_type")
  private ThresholdType type;

   public Threshold() {
    // JPA 
  }

  public Threshold(ThresholdType type, double value) {
    this.type = type;
    this.value = value;
  }


  public double getValue() {
    return value;
  }

  public ThresholdType getType() {
    return type;
  }

  public void setValue(double value) {
    this.value = value;
  }

  public void setType(ThresholdType type) {
    this.type = type;
  }

}

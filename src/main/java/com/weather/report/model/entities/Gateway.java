package com.weather.report.model.entities;

import java.util.ArrayList;
import java.util.Collection;

import com.weather.report.model.Timestamped;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;



@Entity
public class Gateway extends Timestamped {

  @Id
  private String code;
  private String name;
  private String description;

  @OneToMany(mappedBy = "gateway", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
  private Collection<Parameter> parameters = new ArrayList<>();

  @ManyToOne
  @JoinColumn(name = "network_code") 
  private Network network;

  @OneToMany(mappedBy = "gateway", fetch = FetchType.EAGER)
  private Collection<Sensor> sensors = new ArrayList<>();

  public void setNetwork(Network network) {
    this.network = network;
  }

  public Network getNetwork() {
    return network;
  }
  public Collection<Sensor> getSensors() {
    return sensors;
  }

  public void addSensor(Sensor s) {
    if (s == null) return;
    if (sensors == null) sensors = new ArrayList<>();
    if (!sensors.contains(s)) sensors.add(s);
    s.setGateway(this);
  }

  public void removeSensor(Sensor s) {
    if (s == null) return;
    if (sensors != null) sensors.remove(s);
    s.setGateway(null);
  }


  public Gateway() {
    // JPA
  }

  public Gateway(String code, String name, String description) {
    this.code = code;
    this.name = name;
    this.description = description;
  }

  public Collection<Parameter> getParameters() {
    return parameters;
  }

  public void setParameters(Collection<Parameter> parameters) {
    this.parameters = (parameters == null) ? new ArrayList<>() : parameters;
  }

  public String getCode() {
    return code;
  }

  public void setCode(String code) {
    this.code = code;
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getDescription() {
    return description;
  }

  public void setDescription(String description) {
    this.description = description;
  }



}

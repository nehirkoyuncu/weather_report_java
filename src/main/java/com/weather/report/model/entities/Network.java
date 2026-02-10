package com.weather.report.model.entities;

import jakarta.persistence.*;
import java.util.*;
import com.weather.report.model.Timestamped;

@Entity
@Table(name = "WR_NETWORK") 
public class Network extends Timestamped {

  @Id
  private String code;    
  
  private String name;
  private String description;

  @ManyToMany(fetch = FetchType.EAGER)
  private Collection<Operator> operators = new ArrayList<>();

  @OneToMany(mappedBy = "network", fetch = FetchType.EAGER, cascade = {CascadeType.PERSIST, CascadeType.MERGE})    
  private Collection<Gateway> gateways = new ArrayList<>();

  public Network() {}

  public Network(String code, String name, String description) {
    this.code = code;
    this.name = name;
    this.description = description;
    }


//getter
  public String getCode() {
    return code;
  }

  public String getName() {
    return name;
  }

  public String getDescription() {
    return description;
  }

  public Collection<Operator> getOperators() {
    return operators;
  }

  public Collection<Gateway> getGateways() {
    return gateways;
  }
  
//setter
  public void setCode(String code) {
    this.code=code;
  }

  public void setName(String name) {
    this.name=name;
  }

  public void setDescription(String description) {
    this.description=description;
  }

  public void setOperators(Collection<Operator> operators){
    this.operators=operators;
  }
  
  public void addGateway(Gateway g){
    this.gateways.add(g);
    g.setNetwork(this);
  }

  public void removeGateway(Gateway g){
    this.gateways.remove(g);
    g.setNetwork(null);
  }

}

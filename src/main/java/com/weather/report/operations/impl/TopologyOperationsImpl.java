package com.weather.report.operations.impl;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.regex.Pattern;

import com.weather.report.exceptions.ElementNotFoundException;
import com.weather.report.exceptions.InvalidInputDataException;
import com.weather.report.exceptions.UnauthorizedException;
import com.weather.report.model.UserType;
import com.weather.report.model.entities.Gateway;
import com.weather.report.model.entities.Network;
import com.weather.report.model.entities.Sensor;
import com.weather.report.model.entities.User;
import com.weather.report.operations.TopologyOperations;
import com.weather.report.repositories.CRUDRepository;


public class TopologyOperationsImpl implements TopologyOperations {

  private static final Pattern NETWORK_CODE_PATTERN = Pattern.compile("^NET_\\d{2}$");
  private static final Pattern GATEWAY_CODE_PATTERN = Pattern.compile("^GW_\\d{4}$");
  private static final Pattern SENSOR_CODE_PATTERN = Pattern.compile("^S_\\d{6}$");

  private final CRUDRepository<Network, String> networkRepo = new CRUDRepository<>(Network.class);
  private final CRUDRepository<Gateway, String> gatewayRepo = new CRUDRepository<>(Gateway.class);
  private final CRUDRepository<Sensor, String> sensorRepo = new CRUDRepository<>(Sensor.class);
  private final CRUDRepository<User, String> userRepo = new CRUDRepository<>(User.class);

  @Override
  public Collection<Gateway> getNetworkGateways(String networkCode)
      throws InvalidInputDataException, ElementNotFoundException {

    validateNetworkCode(networkCode);

    Network n = networkRepo.read(networkCode);
    if (n == null) {
      throw new ElementNotFoundException("Network not found");
    }

    List<Gateway> result = new ArrayList<>();
    for (Gateway g : gatewayRepo.read()) {
      if (g.getNetwork() != null && networkCode.equals(g.getNetwork().getCode())) {
        result.add(g);
      }
    }
    return result;
  }

  @Override
  public Network connectGateway(String networkCode, String gatewayCode, String username)
      throws ElementNotFoundException, UnauthorizedException, InvalidInputDataException {

    validateNetworkCode(networkCode);
    validateGatewayCode(gatewayCode);
    requireMaintainer(username);

    Network n = networkRepo.read(networkCode);
    if (n == null) {
      throw new ElementNotFoundException("Network not found");
    }

    Gateway g = gatewayRepo.read(gatewayCode);
    if (g == null) {
      throw new ElementNotFoundException("Gateway not found");
    }

    
    if (g.getNetwork() != null && !networkCode.equals(g.getNetwork().getCode())) {
      Network old = networkRepo.read(g.getNetwork().getCode());
      if (old != null) {
        old.removeGateway(g);
        networkRepo.update(old);
      } else {
        g.setNetwork(null);
      }
    }

    n.addGateway(g);

    gatewayRepo.update(g);
    return networkRepo.update(n);
  }

  @Override
  public Network disconnectGateway(String networkCode, String gatewayCode, String username)
      throws ElementNotFoundException, UnauthorizedException, InvalidInputDataException {

    validateNetworkCode(networkCode);
    validateGatewayCode(gatewayCode);
    requireMaintainer(username);

    Network n = networkRepo.read(networkCode);
    if (n == null) {
      throw new ElementNotFoundException("Network not found");
    }

    Gateway g = gatewayRepo.read(gatewayCode);
    if (g == null) {
      throw new ElementNotFoundException("Gateway not found");
    }

    Gateway gwInNetwork = null;
    for (Gateway gw : n.getGateways()) {
        if (gw != null && gatewayCode.equals(gw.getCode())) {
            gwInNetwork = gw;
            break;
        }
    }
    if (gwInNetwork == null) {
        return n;
    }

    n.removeGateway(gwInNetwork);
    Network updated = networkRepo.update(n);

    if (g.getNetwork() != null && networkCode.equals(g.getNetwork().getCode())) {
        g.setNetwork(null);
        gatewayRepo.update(g);
    }
    return updated;
  }

  @Override
  public Collection<Sensor> getGatewaySensors(String gatewayCode)
      throws InvalidInputDataException, ElementNotFoundException {

    validateGatewayCode(gatewayCode);

    Gateway g = gatewayRepo.read(gatewayCode);
    if (g == null) {
      throw new ElementNotFoundException("Gateway not found");
    }

    List<Sensor> result = new ArrayList<>();
    for (Sensor s : sensorRepo.read()) {
      if (s.getGateway() != null && gatewayCode.equals(s.getGateway().getCode())) {
        result.add(s);
      }
    }
    return result;
  }

  @Override
  public Gateway connectSensor(String sensorCode, String gatewayCode, String username)
      throws ElementNotFoundException, UnauthorizedException, InvalidInputDataException {

    validateSensorCode(sensorCode);
    validateGatewayCode(gatewayCode);
    requireMaintainer(username);

    Sensor s = sensorRepo.read(sensorCode);
    if (s == null) {
      throw new ElementNotFoundException("Sensor not found");
    }

    Gateway g = gatewayRepo.read(gatewayCode);
    if (g == null) {
      throw new ElementNotFoundException("Gateway not found");
    }

    
    if (s.getGateway() != null && !gatewayCode.equals(s.getGateway().getCode())) {
      Gateway old = gatewayRepo.read(s.getGateway().getCode());
      if (old != null) {
        old.removeSensor(s);
        gatewayRepo.update(old);
      } else {
        s.setGateway(null);
      }
    }

    g.addSensor(s);

    sensorRepo.update(s);
    return gatewayRepo.update(g);
  }

  @Override
  public Gateway disconnectSensor(String sensorCode, String gatewayCode, String username)
      throws ElementNotFoundException, UnauthorizedException, InvalidInputDataException {

    validateSensorCode(sensorCode);
    validateGatewayCode(gatewayCode);
    requireMaintainer(username);

    Sensor s = sensorRepo.read(sensorCode);
    if (s == null) {
      throw new ElementNotFoundException("Sensor not found");
    }

    Gateway g = gatewayRepo.read(gatewayCode);
    if (g == null) {
      throw new ElementNotFoundException("Gateway not found");
    }

    if (s.getGateway() != null && gatewayCode.equals(s.getGateway().getCode())) {
      g.removeSensor(s);
      sensorRepo.update(s);
      return gatewayRepo.update(g);
    }

    return g;
  }

  private void requireMaintainer(String username) throws UnauthorizedException {
    if (username == null || username.isBlank()) {
      throw new UnauthorizedException("User is not authorized");
    }
    User u = userRepo.read(username);
    if (u == null || u.getType() != UserType.MAINTAINER) {
      throw new UnauthorizedException("User is not authorized");
    }
  }

  private void validateNetworkCode(String code) throws InvalidInputDataException {
    if (code == null || code.isBlank() || !NETWORK_CODE_PATTERN.matcher(code).matches()) {
      throw new InvalidInputDataException("Invalid network code");
    }
  }

  private void validateGatewayCode(String code) throws InvalidInputDataException {
    if (code == null || code.isBlank() || !GATEWAY_CODE_PATTERN.matcher(code).matches()) {
      throw new InvalidInputDataException("Invalid gateway code");
    }
  }

  private void validateSensorCode(String code) throws InvalidInputDataException {
    if (code == null || code.isBlank() || !SENSOR_CODE_PATTERN.matcher(code).matches()) {
      throw new InvalidInputDataException("Invalid sensor code");
    }
  }
}

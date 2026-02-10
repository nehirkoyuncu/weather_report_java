package com.weather.report.operations;

import com.weather.report.operations.impl.SensorOperationsImpl;
import com.weather.report.operations.impl.TopologyOperationsImpl;

/**
 * Central factory providing concrete implementations of the operations
 * interfaces.
 * {@link com.weather.report.WeatherReport} delegates to these methods to obtain
 * the correct instances for requirements R1-R4.
 */
public final class OperationsFactory {


  private OperationsFactory() {
    // utility class
  }

  
  public static NetworkOperations getNetworkOperations() {
    return new NetworkOperationsImpl();
  }

  /**
   * @return implementation of {@link GatewayOperations} configured for R2/R4
   */
  public static GatewayOperations getGatewayOperations() {
    return new R2GatewayOperations();
  }

  /**
   * @return implementation of {@link SensorOperations} configured for R3/R4
   */
  public static SensorOperations getSensorOperations() {
    return new SensorOperationsImpl();
  }

  /**
   * @return implementation of {@link TopologyOperations} configured for R4
   */
  public static TopologyOperations getTopologyOperations() {
    return new TopologyOperationsImpl();
  }

}



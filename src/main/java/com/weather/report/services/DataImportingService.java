package com.weather.report.services;


import com.weather.report.model.entities.Measurement;
import com.weather.report.model.entities.Network;
import com.weather.report.model.entities.Sensor;
import com.weather.report.model.entities.Threshold;
import com.weather.report.repositories.CRUDRepository;



public class DataImportingService {

  private DataImportingService(){
  }

  public static void storeMeasurements(String filePath) {
    if (filePath == null) {
      throw new IllegalArgumentException("filePath cannot be null");
    }

    java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter
        .ofPattern(com.weather.report.WeatherReport.DATE_FORMAT);

    CRUDRepository<Measurement, Long> measurementRepository = new CRUDRepository<>(Measurement.class);

    try (java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.FileReader(filePath))) {
      String line;
      boolean first = true;
      while ((line = reader.readLine()) != null) {
        line = line.trim();
        if (line.isEmpty()) {
          continue;
        }
        if (first) {
          first = false;
          if (line.toLowerCase().startsWith("date")) {
            continue;
          }
        }

        String[] parts = line.split(",");
        if (parts.length < 5) {
          continue;
        }
        String dateStr = parts[0].trim();
        String networkCode = parts[1].trim();
        String gatewayCode = parts[2].trim();
        String sensorCode = parts[3].trim();
        String valueStr = parts[4].trim();

        java.time.LocalDateTime ts;
        try {
          ts = java.time.LocalDateTime.parse(dateStr, formatter);
        } catch (RuntimeException ex) {
          continue;
        }

        double value;
        try {
          value = Double.parseDouble(valueStr);
        } catch (NumberFormatException ex) {
          continue;
        }

        Measurement m = new Measurement(networkCode, gatewayCode, sensorCode, value, ts);
        measurementRepository.create(m);
        checkMeasurement(m);
      }
    } catch (java.io.IOException e) {
      throw new RuntimeException(e);
    }
  
  }



  private static void checkMeasurement(Measurement measurement) {
    /***********************************************************************/
    /* Do not change these lines, use currentSensor to check for possible */
    /* threshold violation, tests mocks this db interaction */
    /***********************************************************************/
    CRUDRepository<Sensor, String> sensorRepository = new CRUDRepository<>(Sensor.class);
    Sensor currentSensor = sensorRepository.read().stream()
        .filter(s -> measurement.getSensorCode().equals(s.getCode()))
        .findFirst()
        .orElse(null);
    /***********************************************************************/


    if (currentSensor != null && currentSensor.getThreshold() != null) {
        Threshold threshold = currentSensor.getThreshold();
        double val = measurement.getValue();
        double limit = threshold.getValue();
        boolean isViolation = false;

        String type = threshold.getType().toString().toUpperCase();
        if (type.contains("GREATER")) {
            if (val > limit) isViolation = true;
        } else if (type.contains("LESS")) {
            if (val < limit) isViolation = true;
        }

        if (isViolation) {
            CRUDRepository<Network, String> netRepo = new CRUDRepository<>(Network.class);
            
            Network net = netRepo.read(measurement.getNetworkCode());
            
            if (net == null) {
                net = netRepo.read(currentSensor.getCode());
            }

            if (net != null) {  
                AlertingService.notifyThresholdViolation(net.getOperators(), currentSensor.getCode());
            } else {
                netRepo.read().stream()
                    .filter(n -> n.getCode().equals(measurement.getNetworkCode()) || 
                                 n.getCode().equals(currentSensor.getCode()))
                    .findFirst()
                    .ifPresent(n -> AlertingService.notifyThresholdViolation(n.getOperators(), currentSensor.getName()));
            }
        }
}
  }
}

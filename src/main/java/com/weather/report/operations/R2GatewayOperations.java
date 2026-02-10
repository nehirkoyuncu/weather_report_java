package com.weather.report.operations;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import com.weather.report.WeatherReport;
import com.weather.report.exceptions.ElementNotFoundException;
import com.weather.report.exceptions.IdAlreadyInUseException;
import com.weather.report.exceptions.InvalidInputDataException;
import com.weather.report.exceptions.UnauthorizedException;
import com.weather.report.model.UserType;
import com.weather.report.model.entities.Gateway;
import com.weather.report.model.entities.Measurement;
import com.weather.report.model.entities.Parameter;
import com.weather.report.model.entities.User;
import com.weather.report.repositories.CRUDRepository;
import com.weather.report.reports.DurationRange;
import com.weather.report.reports.GatewayReport;
import com.weather.report.reports.GatewayReportImpl;
import com.weather.report.reports.Report;
import com.weather.report.services.AlertingService;

public class R2GatewayOperations implements GatewayOperations {

  private static final Pattern GATEWAY_CODE_PATTERN = Pattern.compile("GW_\\d{4}");
  private static final int HISTOGRAM_BUCKETS = 20;

  private static final double OUTLIER_STD_MULTIPLIER = 2.0;
  private static final double PERCENT_FACTOR = 100.0;
  private static final double DEFAULT_BATTERY_VALUE = 0.0;

  private final CRUDRepository<Gateway, String> gatewayRepo = new CRUDRepository<>(Gateway.class);
  private final CRUDRepository<Parameter, Long> parameterRepo = new CRUDRepository<>(Parameter.class);
  private final CRUDRepository<User, String> userRepo = new CRUDRepository<>(User.class);
  private final CRUDRepository<Measurement, Long> measurementRepo = new CRUDRepository<>(Measurement.class);

  private static LocalDateTime parseDateOrNull(String date) throws InvalidInputDataException {
    if (date == null) {
      return null;
    }
    try {
      DateTimeFormatter formatter = DateTimeFormatter.ofPattern(WeatherReport.DATE_FORMAT);
      return LocalDateTime.parse(date, formatter);
    } catch (DateTimeParseException e) {
      throw new InvalidInputDataException("Invalid date format: " + date);
    }
  }

  private void assertMaintainer(String username) throws UnauthorizedException {
    if (username == null || username.isBlank()) {
      throw new UnauthorizedException("Missing username");
    }
    User user = userRepo.read(username);
    if (user == null || user.getType() != UserType.MAINTAINER) {
      throw new UnauthorizedException("User not authorized");
    }
  }

  private static void assertGatewayCodeStrict(String code) throws InvalidInputDataException {
    if (code == null || code.isBlank()) {
      throw new InvalidInputDataException("Missing gateway code");
    }
    if (!GATEWAY_CODE_PATTERN.matcher(code).matches()) {
      throw new InvalidInputDataException("Invalid gateway code format");
    }
  }

  private static void assertGatewayCodePresent(String code) throws InvalidInputDataException {
    if (code == null || code.isBlank()) {
      throw new InvalidInputDataException("Missing gateway code");
    }
  }

  private static void assertParameterCodePresent(String code) throws InvalidInputDataException {
    if (code == null || code.isBlank()) {
      throw new InvalidInputDataException("Missing parameter code");
    }
  }

  private List<Parameter> getParametersForGateway(String gatewayCode) {
    return parameterRepo.read().stream()
        .filter(p -> p.getGateway() != null && gatewayCode.equals(p.getGateway().getCode()))
        .toList();
  }

  @Override
  public Gateway createGateway(String code, String name, String description, String username)
      throws IdAlreadyInUseException, InvalidInputDataException, UnauthorizedException {

    assertGatewayCodeStrict(code);
    assertMaintainer(username);

    if (gatewayRepo.read(code) != null) {
      throw new IdAlreadyInUseException("Gateway already exists");
    }

    Gateway gateway = new Gateway(code, name, description);

    LocalDateTime now = LocalDateTime.now();
    gateway.setCreatedBy(username);
    gateway.setCreatedAt(now);
    gateway.setModifiedBy(null);
    gateway.setModifiedAt(null);

    return gatewayRepo.create(gateway);
  }

  @Override
  public Gateway updateGateway(String code, String name, String description, String username)
      throws InvalidInputDataException, ElementNotFoundException, UnauthorizedException {

    assertGatewayCodePresent(code);
    assertMaintainer(username);

    Gateway gateway = gatewayRepo.read(code);
    if (gateway == null) {
      throw new ElementNotFoundException("Gateway not found");
    }

    gateway.setName(name);
    gateway.setDescription(description);
    gateway.setModifiedBy(username);
    gateway.setModifiedAt(LocalDateTime.now());

    return gatewayRepo.update(gateway);
  }

  @Override
  public Gateway deleteGateway(String code, String username)
      throws InvalidInputDataException, ElementNotFoundException, UnauthorizedException {

    assertGatewayCodePresent(code);
    assertMaintainer(username);

    Gateway existing = gatewayRepo.read(code);
    if (existing == null) {
      throw new ElementNotFoundException("Gateway not found");
    }

    for (Parameter p : getParametersForGateway(code)) {
      parameterRepo.delete(p.getId());
    }

    Gateway deletedGateway = gatewayRepo.delete(code);
    if (deletedGateway == null) {
      throw new ElementNotFoundException("Gateway not found");
    }

    AlertingService.notifyDeletion(username, code, Gateway.class);
    return deletedGateway;
  }

  @Override
  public Collection<Gateway> getGateways(String... gatewayCodes) {
    List<Gateway> allGateways = gatewayRepo.read();

    if (gatewayCodes == null || gatewayCodes.length == 0) {
      return allGateways;
    }

    Set<String> wantedCodes = new HashSet<>();
    for (String gatewayCode : gatewayCodes) {
      if (gatewayCode != null && !gatewayCode.isBlank()) {
        wantedCodes.add(gatewayCode);
      }
    }

    List<Gateway> result = new ArrayList<>();
    for (Gateway gateway : allGateways) {
      if (wantedCodes.contains(gateway.getCode())) {
        result.add(gateway);
      }
    }
    return result;
  }

  @Override
  public Parameter createParameter(
      String gatewayCode,
      String code,
      String name,
      String description,
      double value,
      String username)
      throws IdAlreadyInUseException, InvalidInputDataException, ElementNotFoundException, UnauthorizedException {

    assertGatewayCodePresent(gatewayCode);
    assertParameterCodePresent(code);
    assertMaintainer(username);

    Gateway gateway = gatewayRepo.read(gatewayCode);
    if (gateway == null) {
      throw new ElementNotFoundException("Gateway not found");
    }

    boolean exists = getParametersForGateway(gatewayCode).stream()
        .anyMatch(p -> code.equals(p.getCode()));
    if (exists) {
      throw new IdAlreadyInUseException("Parameter already exists");
    }

    Parameter parameter = new Parameter(gateway, code, name, description, value);

    Collection<Parameter> gatewayParams = gateway.getParameters();
    if (gatewayParams != null) {
      gatewayParams.add(parameter);
    }

    return parameterRepo.create(parameter);
  }

  @Override
  public Parameter updateParameter(String gatewayCode, String code, double value, String username)
      throws InvalidInputDataException, ElementNotFoundException, UnauthorizedException {

    assertGatewayCodePresent(gatewayCode);
    assertParameterCodePresent(code);
    assertMaintainer(username);

    Gateway gateway = gatewayRepo.read(gatewayCode);
    if (gateway == null) {
      throw new ElementNotFoundException("Gateway not found");
    }

    Parameter parameter = getParametersForGateway(gatewayCode).stream()
        .filter(p -> code.equals(p.getCode()))
        .findFirst()
        .orElse(null);

    if (parameter == null) {
      throw new ElementNotFoundException("Parameter not found");
    }

    parameter.setValue(value);
    return parameterRepo.update(parameter);
  }

  @Override
  public GatewayReport getGatewayReport(String code, String startDate, String endDate)
      throws ElementNotFoundException, InvalidInputDataException {

    assertGatewayCodePresent(code);

    Gateway gateway = gatewayRepo.read(code);
    if (gateway == null) {
      throw new ElementNotFoundException("Gateway not found");
    }

    LocalDateTime start = parseDateOrNull(startDate);
    LocalDateTime end = parseDateOrNull(endDate);

    List<Measurement> gatewayMeasurements = measurementRepo.read().stream()
        .filter(m -> code.equals(m.getGatewayCode()))
        .filter(m -> start == null || !m.getTimestamp().isBefore(start))
        .filter(m -> end == null || !m.getTimestamp().isAfter(end))
        .sorted(Comparator.comparing(Measurement::getTimestamp))
        .toList();

    Map<String, List<Measurement>> measurementsBySensor = gatewayMeasurements.stream()
        .collect(Collectors.groupingBy(Measurement::getSensorCode));

    long totalMeasurements = gatewayMeasurements.size();

    Map<String, Long> countsBySensor = new HashMap<>();
    for (var entry : measurementsBySensor.entrySet()) {
      countsBySensor.put(entry.getKey(), (long) entry.getValue().size());
    }

    Collection<String> mostActiveSensors = new ArrayList<>();
    Collection<String> leastActiveSensors = new ArrayList<>();
    if (!countsBySensor.isEmpty()) {
      long max = countsBySensor.values().stream().mapToLong(Long::longValue).max().orElse(0);
      long min = countsBySensor.values().stream().mapToLong(Long::longValue).min().orElse(0);

      for (var entry : countsBySensor.entrySet()) {
        if (entry.getValue() == max) {
          mostActiveSensors.add(entry.getKey());
        }
        if (entry.getValue() == min) {
          leastActiveSensors.add(entry.getKey());
        }
      }
    }

    Map<String, Double> loadRatio = new HashMap<>();
    if (totalMeasurements > 0) {
      for (var entry : countsBySensor.entrySet()) {
        loadRatio.put(entry.getKey(), (entry.getValue() * PERCENT_FACTOR) / totalMeasurements);
      }
    }

    Map<String, Double> parameterValues = new HashMap<>();
    for (Parameter p : getParametersForGateway(code)) {
      parameterValues.put(p.getCode(), p.getValue());
    }

    double battery = parameterValues.getOrDefault(Parameter.BATTERY_CHARGE_PERCENTAGE_CODE, DEFAULT_BATTERY_VALUE);
    Double expectedMean = parameterValues.get(Parameter.EXPECTED_MEAN_CODE);
    Double expectedStd = parameterValues.get(Parameter.EXPECTED_STD_DEV_CODE);

    Collection<String> outlierSensors = new ArrayList<>();
    if (expectedMean != null && expectedStd != null) {
      for (var entry : measurementsBySensor.entrySet()) {
        double mean = entry.getValue().stream()
            .mapToDouble(Measurement::getValue)
            .average()
            .orElse(Double.NaN);

        if (Double.isNaN(mean)) {
          continue;
        }

        if (Math.abs(mean - expectedMean) >= OUTLIER_STD_MULTIPLIER * expectedStd) {
          outlierSensors.add(entry.getKey());
        }
      }
    }

    SortedMap<Report.Range<Duration>, Long> histogram = buildInterArrivalHistogram(gatewayMeasurements);

    return new GatewayReportImpl(
        code,
        startDate,
        endDate,
        totalMeasurements,
        mostActiveSensors,
        leastActiveSensors,
        loadRatio,
        outlierSensors,
        battery,
        histogram
    );
  }

  private static SortedMap<Report.Range<Duration>, Long> buildInterArrivalHistogram(
      List<Measurement> sortedMeasurements) {

    var map = new java.util.TreeMap<Report.Range<Duration>, Long>(
        Comparator
            .comparing((Report.Range<Duration> range) -> range.getStart().toNanos())
            .thenComparing(range -> range.getEnd().toNanos())
            .thenComparingInt(range -> (range instanceof DurationRange dr) ? dr.getIndex() : 0)
    );

    if (sortedMeasurements == null || sortedMeasurements.size() < 2) {
      return map;
    }

    List<Duration> durations = new ArrayList<>();
    for (int i = 0; i < sortedMeasurements.size() - 1; i++) {
      Duration duration = Duration.between(
          sortedMeasurements.get(i).getTimestamp(),
          sortedMeasurements.get(i + 1).getTimestamp()
      );
      if (!duration.isNegative()) {
        durations.add(duration);
      }
    }

    if (durations.isEmpty()) {
      return map;
    }

    long minNanos = durations.stream().mapToLong(Duration::toNanos).min().orElse(0L);
    long maxNanos = durations.stream().mapToLong(Duration::toNanos).max().orElse(0L);

    long rangeNanos = maxNanos - minNanos;
    long step = rangeNanos / HISTOGRAM_BUCKETS;
    long remainder = rangeNanos % HISTOGRAM_BUCKETS;

    long start = minNanos;
    List<DurationRange> ranges = new ArrayList<>(HISTOGRAM_BUCKETS);

    for (int i = 0; i < HISTOGRAM_BUCKETS; i++) {
      long width = step + (i < remainder ? 1 : 0);
      long end = (i == HISTOGRAM_BUCKETS - 1) ? maxNanos : start + width;
      boolean inclusiveEnd = (i == HISTOGRAM_BUCKETS - 1);

      DurationRange durationRange = new DurationRange(
          i,
          Duration.ofNanos(start),
          Duration.ofNanos(end),
          inclusiveEnd
      );
      ranges.add(durationRange);
      start = end;
    }

    for (DurationRange durationRange : ranges) {
      map.put(durationRange, 0L);
    }

    for (Duration duration : durations) {
      for (DurationRange durationRange : ranges) {
        if (durationRange.contains(duration)) {
          map.put(durationRange, map.get(durationRange) + 1L);
          break;
        }
      }
    }

    return map;
  }
}

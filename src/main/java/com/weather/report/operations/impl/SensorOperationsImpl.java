package com.weather.report.operations.impl;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.Pattern;

import com.weather.report.WeatherReport;
import com.weather.report.exceptions.ElementNotFoundException;
import com.weather.report.exceptions.IdAlreadyInUseException;
import com.weather.report.exceptions.InvalidInputDataException;
import com.weather.report.exceptions.UnauthorizedException;
import com.weather.report.model.ThresholdType;
import com.weather.report.model.UserType;
import com.weather.report.model.entities.Measurement;
import com.weather.report.model.entities.Sensor;
import com.weather.report.model.entities.Threshold;
import com.weather.report.model.entities.User;
import com.weather.report.operations.SensorOperations;
import com.weather.report.reports.Report;
import com.weather.report.reports.SensorReport;
import com.weather.report.repositories.CRUDRepository;
import com.weather.report.repositories.MeasurementRepository;
import com.weather.report.services.AlertingService;

public class SensorOperationsImpl implements SensorOperations {

  private static final Pattern SENSOR_CODE_PATTERN = Pattern.compile("^S_\\d{6}$");

  private final CRUDRepository<Sensor, String> sensorRepo = new CRUDRepository<>(Sensor.class);
  private final CRUDRepository<User, String> userRepo = new CRUDRepository<>(User.class);
  private final MeasurementRepository measurementRepo = new MeasurementRepository();

  private void requireMaintainer(String username) throws UnauthorizedException {
    if (username == null || username.isBlank()) {
      throw new UnauthorizedException("User is not authorized");
    }
    User u = userRepo.read(username);
    if (u == null || u.getType() != UserType.MAINTAINER) {
      throw new UnauthorizedException("User is not authorized");
    }
  }

  private void validateSensorCode(String code) throws InvalidInputDataException {
    if (code == null || code.isBlank() || !SENSOR_CODE_PATTERN.matcher(code).matches()) {
      throw new InvalidInputDataException("Invalid sensor code");
    }
  }

  @Override
  public Sensor createSensor(String code, String name, String description, String username)
      throws IdAlreadyInUseException, InvalidInputDataException, UnauthorizedException {

    validateSensorCode(code);
    requireMaintainer(username);

    if (sensorRepo.read(code) != null) {
      throw new IdAlreadyInUseException("Sensor code already in use");
    }

    Sensor s = new Sensor(code, name, description);

    // R3: createdAt/createdBy set, modifiedAt/modifiedBy MUST be null on creation
    s.setCreatedBy(username);
    s.setCreatedAt(LocalDateTime.now());
    s.setModifiedBy(null);
    s.setModifiedAt(null);

    return sensorRepo.create(s);
  }

  @Override
  public Sensor updateSensor(String code, String name, String description, String username)
      throws InvalidInputDataException, ElementNotFoundException, UnauthorizedException {

    validateSensorCode(code);
    requireMaintainer(username);

    Sensor s = sensorRepo.read(code);
    if (s == null) {
      throw new ElementNotFoundException("Sensor not found");
    }

    if (name != null) s.setName(name);
    if (description != null) s.setDescription(description);

    s.setModifiedBy(username);
    s.setModifiedAt(LocalDateTime.now());

    return sensorRepo.update(s);
  }

  @Override
  public Sensor deleteSensor(String code, String username)
      throws InvalidInputDataException, ElementNotFoundException, UnauthorizedException {

    validateSensorCode(code);
    requireMaintainer(username);

    Sensor s = sensorRepo.read(code);
    if (s == null) {
      throw new ElementNotFoundException("Sensor not found");
    }

    Sensor deleted = sensorRepo.delete(code);

    // required by tests: notify deletion
    AlertingService.notifyDeletion(username, code, Sensor.class);

    return deleted;
  }

  @Override
  public Collection<Sensor> getSensors(String... sensorCodes) {
    List<Sensor> all = sensorRepo.read();

    if (sensorCodes == null || sensorCodes.length == 0) {
      return all;
    }

    Set<String> wanted = new HashSet<>();
    for (String c : sensorCodes) {
      if (c != null) wanted.add(c);
    }

    List<Sensor> res = new ArrayList<>();
    for (Sensor s : all) {
      if (wanted.contains(s.getCode())) {
        res.add(s);
      }
    }
    return res;
  }

  @Override
  public Threshold createThreshold(String sensorCode, ThresholdType type, double value, String username)
      throws InvalidInputDataException, ElementNotFoundException, IdAlreadyInUseException, UnauthorizedException {

    validateSensorCode(sensorCode);
    if (type == null) throw new InvalidInputDataException("Invalid threshold type");
    requireMaintainer(username);

    Sensor s = sensorRepo.read(sensorCode);
    if (s == null) throw new ElementNotFoundException("Sensor not found");

    if (s.getThreshold() != null) throw new IdAlreadyInUseException("Threshold already exists");

    Threshold t = new Threshold(type, value);
    s.setThreshold(t);

    s.setModifiedBy(username);
    s.setModifiedAt(LocalDateTime.now());

    sensorRepo.update(s);
    return s.getThreshold();
  }

  @Override
  public Threshold updateThreshold(String sensorCode, ThresholdType type, double value, String username)
      throws InvalidInputDataException, ElementNotFoundException, UnauthorizedException {

    validateSensorCode(sensorCode);
    if (type == null) throw new InvalidInputDataException("Invalid threshold type");
    requireMaintainer(username);

    Sensor s = sensorRepo.read(sensorCode);
    if (s == null) throw new ElementNotFoundException("Sensor not found");

    Threshold t = s.getThreshold();
    if (t == null) throw new ElementNotFoundException("Sensor has no threshold");

    t.setType(type);
    t.setValue(value);

    s.setModifiedBy(username);
    s.setModifiedAt(LocalDateTime.now());

    sensorRepo.update(s);
    return t;
  }

  @Override
  public SensorReport getSensorReport(String code, String startDate, String endDate)
      throws InvalidInputDataException, ElementNotFoundException {

    validateSensorCode(code);

    Sensor s = sensorRepo.read(code);
    if (s == null) throw new ElementNotFoundException("Sensor not found");

    DateTimeFormatter fmt = DateTimeFormatter.ofPattern(WeatherReport.DATE_FORMAT);

    LocalDateTime start = null;
    LocalDateTime end = null;

    try {
      if (startDate != null) start = LocalDateTime.parse(startDate, fmt);
      if (endDate != null) end = LocalDateTime.parse(endDate, fmt);
    } catch (DateTimeParseException ex) {
      throw new InvalidInputDataException("Invalid date format");
    }

    List<Measurement> all = measurementRepo.read();
    List<Measurement> inInterval = new ArrayList<>();

    for (Measurement m : all) {
      if (!code.equals(m.getSensorCode())) continue;

      LocalDateTime ts = m.getTimestamp();
      if (start != null && ts.isBefore(start)) continue;
      if (end != null && ts.isAfter(end)) continue;

      inInterval.add(m);
    }

    return new SensorReportImpl(code, startDate, endDate, inInterval);
  }

  private static class SensorReportImpl implements SensorReport {

    private final String code;
    private final String startDate;
    private final String endDate;
    private final List<Measurement> measurements;

    private final double mean;
    private final double variance;
    private final double stdDev;
    private final double min;
    private final double max;
    private final List<Measurement> outliers;
    private final SortedMap<Report.Range<Double>, Long> histogram;

    SensorReportImpl(String code, String startDate, String endDate, List<Measurement> measurements) {
      this.code = code;
      this.startDate = startDate;
      this.endDate = endDate;
      this.measurements = measurements;

      long n = measurements.size();
      if (n < 2) {
        this.mean = (n == 0) ? 0 : measurements.get(0).getValue();
        this.variance = 0;
        this.stdDev = 0;
        this.outliers = List.of();
      } else {
        double sum = 0;
        for (Measurement m : measurements) sum += m.getValue();
        this.mean = sum / n;

        double s2 = 0;
        for (Measurement m : measurements) {
          double d = m.getValue() - mean;
          s2 += d * d;
        }
        this.variance = s2 / (n - 1);
        this.stdDev = Math.sqrt(variance);

        if (this.stdDev == 0) {
          this.outliers = List.of();
        } else {
          double upper = mean + 2 * stdDev;
          double lower = mean - 2 * stdDev;

          List<Measurement> outs = new ArrayList<>();
          for (Measurement m : measurements) {
            double v = m.getValue();
            if (v > upper || v < lower) outs.add(m);
          }
          this.outliers = outs;
        }
      }

      if (n == 0) {
        this.min = 0;
        this.max = 0;
      } else {
        double mn = Double.POSITIVE_INFINITY;
        double mx = Double.NEGATIVE_INFINITY;
        for (Measurement m : measurements) {
          mn = Math.min(mn, m.getValue());
          mx = Math.max(mx, m.getValue());
        }
        this.min = mn;
        this.max = mx;
      }

      this.histogram = buildHistogram(measurements, outliers);
    }

    private SortedMap<Report.Range<Double>, Long> buildHistogram(List<Measurement> all, List<Measurement> outliers) {
      if (all.isEmpty()) return new TreeMap<>(Comparator.comparing(Report.Range::getStart));

      // Build histogram on NON-outliers only (spec in README)
      Set<Measurement> outSet = new HashSet<>(outliers);
      List<Measurement> nonOut = new ArrayList<>();
      for (Measurement m : all) {
        if (!outSet.contains(m)) nonOut.add(m);
      }

      if (nonOut.isEmpty()) return new TreeMap<>(Comparator.comparing(Report.Range::getStart));

      double mn = Double.POSITIVE_INFINITY;
      double mx = Double.NEGATIVE_INFINITY;
      for (Measurement m : nonOut) {
        mn = Math.min(mn, m.getValue());
        mx = Math.max(mx, m.getValue());
      }

      SortedMap<Report.Range<Double>, Long> map = new TreeMap<>(Comparator.comparing(Report.Range::getStart));

      if (mn == mx) {
        map.put(new DoubleRange(mn, mx, true), (long) nonOut.size());
        return map;
      }

      double width = (mx - mn) / 20.0;

      List<DoubleRange> buckets = new ArrayList<>();
      for (int i = 0; i < 20; i++) {
        double start = mn + i * width;
        double end = (i == 19) ? mx : (mn + (i + 1) * width);
        buckets.add(new DoubleRange(start, end, i == 19));
      }

      for (DoubleRange r : buckets) map.put(r, 0L);

      for (Measurement m : nonOut) {
        double v = m.getValue();
        for (DoubleRange r : buckets) {
          if (r.contains(v)) {
            map.put(r, map.get(r) + 1);
            break;
          }
        }
      }
      return map;
    }

    @Override public String getCode() { return code; }
    @Override public String getStartDate() { return startDate; }
    @Override public String getEndDate() { return endDate; }
    @Override public long getNumberOfMeasurements() { return measurements.size(); }
    @Override public double getMean() { return mean; }
    @Override public double getVariance() { return variance; }
    @Override public double getStdDev() { return stdDev; }
    @Override public double getMinimumMeasuredValue() { return min; }
    @Override public double getMaximumMeasuredValue() { return max; }
    @Override public List<Measurement> getOutliers() { return outliers; }
    @Override public SortedMap<Report.Range<Double>, Long> getHistogram() { return histogram; }
  }

  // This class fixes your "DoubleRange cannot be resolved" compile errors.
  private static class DoubleRange implements Report.Range<Double> {
    private final double start;
    private final double end;
    private final boolean includeEnd;

    DoubleRange(double start, double end, boolean includeEnd) {
      this.start = start;
      this.end = end;
      this.includeEnd = includeEnd;
    }

    @Override
    public Double getStart() {
      return start;
    }

    @Override
    public Double getEnd() {
      return end;
    }

    @Override
    public boolean contains(Double value) {
      if (value == null) return false;
      if (includeEnd) return start <= value && value <= end;
      return start <= value && value < end;
    }
  }
}

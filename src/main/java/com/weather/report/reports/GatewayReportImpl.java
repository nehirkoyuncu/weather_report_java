package com.weather.report.reports;

import java.time.Duration;
import java.util.Collection;
import java.util.Map;
import java.util.SortedMap;

public final class GatewayReportImpl implements GatewayReport {

  private final String code;
  private final String startDate;
  private final String endDate;
  private final long numberOfMeasurements;
  private final Collection<String> mostActive;
  private final Collection<String> leastActive;
  private final Map<String, Double> loadRatio;
  private final Collection<String> outliers;
  private final double battery;
  private final SortedMap<Report.Range<Duration>, Long> histogram;

  public GatewayReportImpl(
      String code,
      String startDate,
      String endDate,
      long numberOfMeasurements,
      Collection<String> mostActive,
      Collection<String> leastActive,
      Map<String, Double> loadRatio,
      Collection<String> outliers,
      double battery,
      SortedMap<Report.Range<Duration>, Long> histogram
  ) {
    this.code = code;
    this.startDate = startDate;
    this.endDate = endDate;
    this.numberOfMeasurements = numberOfMeasurements;
    this.mostActive = mostActive;
    this.leastActive = leastActive;
    this.loadRatio = loadRatio;
    this.outliers = outliers;
    this.battery = battery;
    this.histogram = histogram;
  }

  @Override
  public String getCode() {
    return code;
  }

  @Override
  public String getStartDate() {
    return startDate;
  }

  @Override
  public String getEndDate() {
    return endDate;
  }

  @Override
  public long getNumberOfMeasurements() {
    return numberOfMeasurements;
  }

  @Override
  public Collection<String> getMostActiveSensors() {
    return mostActive;
  }

  @Override
  public Collection<String> getLeastActiveSensors() {
    return leastActive;
  }

  @Override
  public Map<String, Double> getSensorsLoadRatio() {
    return loadRatio;
  }

  @Override
  public Collection<String> getOutlierSensors() {
    return outliers;
  }

  @Override
  public double getBatteryChargePercentage() {
    return battery;
  }

  @Override
  public SortedMap<Report.Range<Duration>, Long> getHistogram() {
    return histogram;
  }
}

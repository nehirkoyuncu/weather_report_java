package com.weather.report.reports;

import java.time.Duration;

public final class DurationRange implements Report.Range<Duration> {

  private final int index;
  private final Duration start;
  private final Duration end;
  private final boolean inclusiveEnd;

  public DurationRange(int index, Duration start, Duration end, boolean inclusiveEnd) {
    this.index = index;
    this.start = start;
    this.end = end;
    this.inclusiveEnd = inclusiveEnd;
  }

  public int getIndex() {
    return index;
  }

  @Override
  public Duration getStart() {
    return start;
  }

  @Override
  public Duration getEnd() {
    return end;
  }

  @Override
  public boolean contains(Duration value) {
    if (value == null) {
      return false;
    }
    int cmpStart = value.compareTo(start);
    if (cmpStart < 0) {
      return false;
    }
    int cmpEnd = value.compareTo(end);
    if (inclusiveEnd) {
      return cmpEnd <= 0;
    }
    return cmpEnd < 0;
  }
}

package com.weather.report.reports;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import com.weather.report.WeatherReport;
import com.weather.report.model.entities.Measurement;

public class NetworkReportImpl implements NetworkReport {
    private final String networkCode;
    private final String startDateStr, endDateStr;
    private final List<Measurement> filteredMeasurements;
    private final LocalDateTime effectiveStart;
    private final LocalDateTime effectiveEnd;

    public NetworkReportImpl(String code, String start, String end, List<Measurement> allMeas) {
        this.networkCode = code;
        this.startDateStr = start;
        this.endDateStr = end;
        
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern(WeatherReport.DATE_FORMAT);
        
        LocalDateTime sReq = (start != null) ? LocalDateTime.parse(start, fmt) : null;
        LocalDateTime eReq = (end != null) ? LocalDateTime.parse(end, fmt) : null;

        this.filteredMeasurements = allMeas.stream()
            .filter(m -> (sReq == null || !m.getTimestamp().isBefore(sReq)))
            .filter(m -> (eReq == null || !m.getTimestamp().isAfter(eReq)))
            .sorted(Comparator.comparing(Measurement::getTimestamp))
            .collect(Collectors.toList());

        if (filteredMeasurements.isEmpty()) {
            this.effectiveStart = sReq;
            this.effectiveEnd = eReq;
        } else {
            this.effectiveStart = (sReq != null) ? sReq : filteredMeasurements.get(0).getTimestamp();
            this.effectiveEnd = (eReq != null) ? eReq : filteredMeasurements.get(filteredMeasurements.size() - 1).getTimestamp();
        }
    }

    @Override
    public String getCode() { return networkCode; }

    @Override
    public String getStartDate() { return startDateStr; }

    @Override
    public String getEndDate() { return endDateStr; }

    @Override
    public long getNumberOfMeasurements() { 
        return (long) filteredMeasurements.size(); 
    }

    @Override
    public Collection<String> getMostActiveGateways() {
        if (filteredMeasurements.isEmpty()) return Collections.emptyList();
        Map<String, Long> counts = filteredMeasurements.stream()
            .collect(Collectors.groupingBy(Measurement::getGatewayCode, Collectors.counting()));
        long max = Collections.max(counts.values());
        return counts.entrySet().stream()
            .filter(e -> e.getValue() == max)
            .map(Map.Entry::getKey)
            .collect(Collectors.toList());
    }

    @Override
    public Collection<String> getLeastActiveGateways() {
        if (filteredMeasurements.isEmpty()) return Collections.emptyList();
        Map<String, Long> counts = filteredMeasurements.stream()
            .collect(Collectors.groupingBy(Measurement::getGatewayCode, Collectors.counting()));
        long min = Collections.min(counts.values());
        return counts.entrySet().stream()
            .filter(e -> e.getValue() == min)
            .map(Map.Entry::getKey)
            .collect(Collectors.toList());
    }

    @Override
    public Map<String, Double> getGatewaysLoadRatio() {
        if (filteredMeasurements.isEmpty()) return Collections.emptyMap();
        double total = filteredMeasurements.size();
        return filteredMeasurements.stream()
            .collect(Collectors.groupingBy(Measurement::getGatewayCode, 
                Collectors.collectingAndThen(Collectors.counting(), count -> (count * 100.0) / total)));
    }

    @Override
    public SortedMap<Report.Range<LocalDateTime>, Long> getHistogram() {
        SortedMap<Report.Range<LocalDateTime>, Long> histogram = new TreeMap<>(Comparator.comparing(Report.Range::getStart));
        
        if (effectiveStart == null || effectiveEnd == null || filteredMeasurements.isEmpty()) return histogram;

        long totalHours = ChronoUnit.HOURS.between(effectiveStart, effectiveEnd);
        boolean isHourly = totalHours <= 48;

        LocalDateTime currentStart = effectiveStart;
        while (currentStart.isBefore(effectiveEnd)) {
            LocalDateTime nextBound;
            if (isHourly) {
                nextBound = currentStart.plusHours(1).truncatedTo(ChronoUnit.HOURS);
            } else {
                nextBound = currentStart.plusDays(1).truncatedTo(ChronoUnit.DAYS);
            }

            LocalDateTime currentEnd = nextBound.isBefore(effectiveEnd) ? nextBound : effectiveEnd;
            boolean isLast = currentEnd.equals(effectiveEnd);
            
            RangeImpl<LocalDateTime> range = new RangeImpl<>(currentStart, currentEnd, isLast);
            
            long count = filteredMeasurements.stream()
                .filter(m -> range.contains(m.getTimestamp()))
                .count();

            histogram.put(range, count);
            currentStart = currentEnd;
        }
        return histogram;
    }

private static class RangeImpl<T> implements Report.Range<T> {
        private final T start;
        private final T end;
        private final boolean isLast;

        public RangeImpl(T start, T end, boolean isLast) {
            this.start = start;
            this.end = end;
            this.isLast = isLast;
        }

        @Override public T getStart() { return start; }
        @Override public T getEnd() { return end; }

        @Override
        @SuppressWarnings("unchecked")
        public boolean contains(T value) {
            Comparable<T> val = (Comparable<T>) value;
            Comparable<T> s = (Comparable<T>) start;
            Comparable<T> e = (Comparable<T>) end;
            
            if (isLast) {
                return val.compareTo((T) s) >= 0 && val.compareTo((T) e) <= 0;
            } else {
                return val.compareTo((T) s) >= 0 && val.compareTo((T) e) < 0;
            }
        }
    }
}
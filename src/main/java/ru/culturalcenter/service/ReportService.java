package ru.culturalcenter.service;

import java.time.LocalDate;
import java.util.Map;

public interface ReportService {
    Map<String, Object> getSummaryReport();

    Map<String, Object> generateReport(LocalDate from, LocalDate to);
}


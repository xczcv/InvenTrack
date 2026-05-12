package kursach.service;

import kursach.model.AssetAvailabilityReport;
import kursach.repository.CategoryRepository;
import kursach.repository.LocationRepository;
import kursach.repository.ResponsiblePersonRepository;

import java.util.LinkedHashMap;
import java.util.Map;

public class DashboardService {
    private final ReportService reportService;
    private final CategoryRepository categoryRepository;
    private final LocationRepository locationRepository;
    private final ResponsiblePersonRepository responsiblePersonRepository;

    public DashboardService() {
        this.reportService = new ReportService();
        this.categoryRepository = new CategoryRepository();
        this.locationRepository = new LocationRepository();
        this.responsiblePersonRepository = new ResponsiblePersonRepository();
    }

    public Map<String, String> getOverviewMetrics() {
        AssetAvailabilityReport report = reportService.buildAvailabilityReport();
        Map<String, String> metrics = new LinkedHashMap<>();
        metrics.put("Майно в базі", String.valueOf(report.getTotalAssets()));
        metrics.put("Категорії", String.valueOf(categoryRepository.findAll().size()));
        metrics.put("Приміщення", String.valueOf(locationRepository.findAll().size()));
        metrics.put("Відповідальні особи", String.valueOf(responsiblePersonRepository.findAll().size()));
        return metrics;
    }
}

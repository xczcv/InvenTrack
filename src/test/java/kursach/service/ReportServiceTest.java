package kursach.service;

import kursach.model.AssetAvailabilityReport;
import kursach.model.AssetStatus;
import kursach.model.AssetValuePeriodReport;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReportServiceTest extends AbstractServiceTest {

    @Test
    void availabilityReportReturnsCorrectTotalCount() {
        var category = createCategory("Комп'ютери");
        var location = createLocation("Лабораторія");
        var person = createResponsiblePerson("Іван Петренко");
        createAsset(category, location, person, "INV-001", "Ноутбук", new BigDecimal("25000"), LocalDate.now().minusDays(10), AssetStatus.ACTIVE);
        createAsset(category, location, person, "INV-002", "Монітор", new BigDecimal("12000"), LocalDate.now().minusDays(8), AssetStatus.MOVED);

        AssetAvailabilityReport report = reportService.buildAvailabilityReport();

        assertEquals(2L, report.getTotalAssets());
    }

    @Test
    void availabilityReportReturnsCorrectStatusGroups() {
        var category = createCategory("Комп'ютери");
        var location = createLocation("Лабораторія");
        var person = createResponsiblePerson("Іван Петренко");
        createAsset(category, location, person, "INV-001", "Ноутбук", new BigDecimal("25000"), LocalDate.now().minusDays(10), AssetStatus.ACTIVE);
        createAsset(category, location, person, "INV-002", "Монітор", new BigDecimal("12000"), LocalDate.now().minusDays(8), AssetStatus.WRITTEN_OFF);

        AssetAvailabilityReport report = reportService.buildAvailabilityReport();

        assertEquals(1L, report.getQuantityByStatus().get("ACTIVE"));
        assertEquals(1L, report.getQuantityByStatus().get("WRITTEN_OFF"));
    }

    @Test
    void availabilityReportReturnsCorrectCategoryGroups() {
        var computers = createCategory("Комп'ютери");
        var furniture = createCategory("Меблі");
        var location = createLocation("Лабораторія");
        var person = createResponsiblePerson("Іван Петренко");
        createAsset(computers, location, person, "INV-001", "Ноутбук", new BigDecimal("25000"), LocalDate.now().minusDays(10), AssetStatus.ACTIVE);
        createAsset(furniture, location, person, "INV-002", "Стіл", new BigDecimal("5000"), LocalDate.now().minusDays(8), AssetStatus.ACTIVE);

        AssetAvailabilityReport report = reportService.buildAvailabilityReport();

        assertEquals(1L, report.getQuantityByCategory().get("Комп'ютери"));
        assertEquals(1L, report.getQuantityByCategory().get("Меблі"));
    }

    @Test
    void valueReportCalculatesPeriodSum() {
        var category = createCategory("Комп'ютери");
        var location = createLocation("Лабораторія");
        var person = createResponsiblePerson("Іван Петренко");
        createAsset(category, location, person, "INV-001", "Ноутбук", new BigDecimal("25000"), LocalDate.of(2024, 1, 10), AssetStatus.ACTIVE);
        createAsset(category, location, person, "INV-002", "Монітор", new BigDecimal("12000"), LocalDate.of(2024, 2, 15), AssetStatus.ACTIVE);

        AssetValuePeriodReport report = reportService.buildValueReport(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 3, 1));

        assertEquals(0, report.getTotalValue().compareTo(new BigDecimal("37000")));
        assertEquals(2L, report.getAssetCount());
    }

    @Test
    void assetsOutsidePeriodDoNotAppearInValueReport() {
        var category = createCategory("Комп'ютери");
        var location = createLocation("Лабораторія");
        var person = createResponsiblePerson("Іван Петренко");
        createAsset(category, location, person, "INV-001", "Ноутбук", new BigDecimal("25000"), LocalDate.of(2024, 1, 10), AssetStatus.ACTIVE);
        createAsset(category, location, person, "INV-002", "Монітор", new BigDecimal("12000"), LocalDate.of(2023, 5, 15), AssetStatus.ACTIVE);

        AssetValuePeriodReport report = reportService.buildValueReport(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31));

        assertEquals(1L, report.getAssetCount());
        assertEquals(0, report.getTotalValue().compareTo(new BigDecimal("25000")));
        assertFalse(report.getTotalValueByCategory().isEmpty());
        assertTrue(report.getTotalValueByCategory().containsKey("Комп'ютери"));
    }
}

package kursach.service;

import kursach.model.Asset;
import kursach.model.AssetStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvExportServiceTest extends AbstractServiceTest {

    @Test
    void exportAssetsCreatesCsvFile() throws Exception {
        Asset asset = buildAssetForCsv();
        Path csvPath = tempDir.resolve("assets.csv");

        Path resultPath = csvExportService.exportAssets(List.of(asset), csvPath);

        assertTrue(Files.exists(resultPath));
    }

    @Test
    void csvContainsHeaders() throws Exception {
        Asset asset = buildAssetForCsv();
        Path csvPath = tempDir.resolve("assets.csv");

        csvExportService.exportAssets(List.of(asset), csvPath);
        String content = Files.readString(csvPath, StandardCharsets.UTF_8);

        assertTrue(content.contains("inventoryNumber,name,categoryId"));
    }

    @Test
    void csvUsesUtf8() throws Exception {
        Asset asset = buildAssetForCsv();
        Path csvPath = tempDir.resolve("assets.csv");

        csvExportService.exportAssets(List.of(asset), csvPath);
        byte[] expected = Files.readString(csvPath, StandardCharsets.UTF_8).getBytes(StandardCharsets.UTF_8);
        byte[] actual = Files.readAllBytes(csvPath);

        assertArrayEquals(expected, actual);
    }

    @Test
    void csvContainsExpectedRecords() throws Exception {
        Asset asset = buildAssetForCsv();
        Path csvPath = tempDir.resolve("assets.csv");

        csvExportService.exportAssets(List.of(asset), csvPath);
        String content = Files.readString(csvPath, StandardCharsets.UTF_8);

        assertTrue(content.contains("Тестовий ноутбук"));
        assertTrue(content.contains("INV-CSV-001"));
    }

    private Asset buildAssetForCsv() {
        Asset asset = new Asset();
        asset.setId(1L);
        asset.setInventoryNumber("INV-CSV-001");
        asset.setName("Тестовий ноутбук");
        asset.setCategoryId(2L);
        asset.setDescription("Опис");
        asset.setPrice(new BigDecimal("23000"));
        asset.setPurchaseDate(LocalDate.of(2024, 2, 10));
        asset.setLocationId(3L);
        asset.setResponsiblePersonId(4L);
        asset.setStatus(AssetStatus.ACTIVE);
        asset.setImagePath("photo.jpg");
        asset.setCreatedAt(java.time.LocalDateTime.of(2024, 2, 11, 10, 30));
        asset.setUpdatedAt(java.time.LocalDateTime.of(2024, 2, 11, 10, 30));
        return asset;
    }
}

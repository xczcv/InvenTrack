package kursach.service;

import kursach.model.Asset;
import kursach.model.AssetAvailabilityReport;
import kursach.model.AssetValuePeriodReport;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public class CsvExportService {

    public Path exportAssets(List<Asset> assets, Path filePath) {
        StringBuilder builder = new StringBuilder();
        builder.append("id,inventoryNumber,name,categoryId,description,price,purchaseDate,locationId,responsiblePersonId,status,imagePath,createdAt,updatedAt")
                .append(System.lineSeparator());
        for (Asset asset : assets) {
            builder.append(csv(asset.getId()))
                    .append(',').append(csv(asset.getInventoryNumber()))
                    .append(',').append(csv(asset.getName()))
                    .append(',').append(csv(asset.getCategoryId()))
                    .append(',').append(csv(asset.getDescription()))
                    .append(',').append(csv(asset.getPrice()))
                    .append(',').append(csv(asset.getPurchaseDate()))
                    .append(',').append(csv(asset.getLocationId()))
                    .append(',').append(csv(asset.getResponsiblePersonId()))
                    .append(',').append(csv(asset.getStatus() == null ? null : asset.getStatus().name()))
                    .append(',').append(csv(asset.getImagePath()))
                    .append(',').append(csv(asset.getCreatedAt()))
                    .append(',').append(csv(asset.getUpdatedAt()))
                    .append(System.lineSeparator());
        }
        return writeFile(filePath, builder.toString());
    }

    public Path exportAvailabilityReport(AssetAvailabilityReport report, Path filePath) {
        StringBuilder builder = new StringBuilder();
        builder.append("Показник,Значення").append(System.lineSeparator());
        builder.append(csv("Загальна кількість майна")).append(',').append(csv(report.getTotalAssets())).append(System.lineSeparator());
        appendMap(builder, "Кількість за категоріями", report.getQuantityByCategory());
        appendMap(builder, "Кількість за станами", report.getQuantityByStatus());
        appendMap(builder, "Кількість за приміщеннями", report.getQuantityByLocation());
        return writeFile(filePath, builder.toString());
    }

    public Path exportValueReport(AssetValuePeriodReport report, Path filePath) {
        StringBuilder builder = new StringBuilder();
        builder.append("Показник,Значення").append(System.lineSeparator());
        builder.append(csv("Період від")).append(',').append(csv(report.getPurchaseDateFrom())).append(System.lineSeparator());
        builder.append(csv("Період до")).append(',').append(csv(report.getPurchaseDateTo())).append(System.lineSeparator());
        builder.append(csv("Загальна вартість")).append(',').append(csv(report.getTotalValue())).append(System.lineSeparator());
        builder.append(csv("Кількість одиниць")).append(',').append(csv(report.getAssetCount())).append(System.lineSeparator());
        builder.append(System.lineSeparator());
        builder.append("Категорія,Кількість,Вартість").append(System.lineSeparator());
        for (Map.Entry<String, BigDecimal> entry : report.getTotalValueByCategory().entrySet()) {
            Long count = report.getQuantityByCategory().get(entry.getKey());
            builder.append(csv(entry.getKey()))
                    .append(',').append(csv(count))
                    .append(',').append(csv(entry.getValue()))
                    .append(System.lineSeparator());
        }
        return writeFile(filePath, builder.toString());
    }

    private void appendMap(StringBuilder builder, String title, Map<String, Long> values) {
        builder.append(System.lineSeparator());
        builder.append(csv(title)).append(',').append("\"\"").append(System.lineSeparator());
        for (Map.Entry<String, Long> entry : values.entrySet()) {
            builder.append(csv(entry.getKey()))
                    .append(',').append(csv(entry.getValue()))
                    .append(System.lineSeparator());
        }
    }

    private Path writeFile(Path filePath, String content) {
        try {
            Path parent = filePath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(filePath, content, StandardCharsets.UTF_8);
            return filePath;
        } catch (IOException exception) {
            throw new IllegalStateException("Не вдалося експортувати CSV", exception);
        }
    }

    private String csv(Object value) {
        if (value == null) {
            return "\"\"";
        }
        String text = String.valueOf(value).replace("\"", "\"\"");
        return "\"" + text + "\"";
    }
}

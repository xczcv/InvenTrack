package kursach.service;

import kursach.model.AssetAvailabilityReport;
import kursach.model.AssetValuePeriodReport;
import kursach.util.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;

public class ReportService {
    private final ValidationService validationService;

    public ReportService() {
        this.validationService = new ValidationService();
    }

    public AssetAvailabilityReport buildAvailabilityReport() {
        AssetAvailabilityReport report = new AssetAvailabilityReport();
        try (Connection connection = DatabaseManager.getConnection()) {
            report.setTotalAssets(readSingleCount(connection, "SELECT COUNT(*) FROM assets"));
            fillCountMap(connection, """
                    SELECT c.name AS label, COUNT(a.id) AS amount
                    FROM assets a
                    JOIN categories c ON c.id = a.category_id
                    GROUP BY c.name
                    ORDER BY c.name
                    """, report.getQuantityByCategory());
            fillCountMap(connection, """
                    SELECT status AS label, COUNT(id) AS amount
                    FROM assets
                    GROUP BY status
                    ORDER BY status
                    """, report.getQuantityByStatus());
            fillCountMap(connection, """
                    SELECT COALESCE(l.name, 'Не визначено') AS label, COUNT(a.id) AS amount
                    FROM assets a
                    LEFT JOIN locations l ON l.id = a.location_id
                    GROUP BY COALESCE(l.name, 'Не визначено')
                    ORDER BY label
                    """, report.getQuantityByLocation());
            return report;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося сформувати звіт про наявність майна", exception);
        }
    }

    public AssetValuePeriodReport buildValueReport(LocalDate purchaseDateFrom, LocalDate purchaseDateTo) {
        validationService.validateReportPeriod(purchaseDateFrom, purchaseDateTo);
        AssetValuePeriodReport report = new AssetValuePeriodReport();
        report.setPurchaseDateFrom(purchaseDateFrom);
        report.setPurchaseDateTo(purchaseDateTo);

        String whereClause = """
                WHERE (? IS NULL OR purchase_date >= ?)
                  AND (? IS NULL OR purchase_date <= ?)
                """;

        try (Connection connection = DatabaseManager.getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT COUNT(*) AS asset_count, COALESCE(SUM(price), 0) AS total_value
                    FROM assets
                    """ + whereClause)) {
                bindPeriod(statement, purchaseDateFrom, purchaseDateTo);
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (resultSet.next()) {
                        report.setAssetCount(resultSet.getLong("asset_count"));
                        report.setTotalValue(resultSet.getBigDecimal("total_value"));
                    }
                }
            }

            try (PreparedStatement statement = connection.prepareStatement("""
                    SELECT c.name AS label, COUNT(a.id) AS asset_count, COALESCE(SUM(a.price), 0) AS total_value
                    FROM assets a
                    JOIN categories c ON c.id = a.category_id
                    WHERE (? IS NULL OR a.purchase_date >= ?)
                      AND (? IS NULL OR a.purchase_date <= ?)
                    GROUP BY c.name
                    ORDER BY c.name
                    """)) {
                bindPeriod(statement, purchaseDateFrom, purchaseDateTo);
                try (ResultSet resultSet = statement.executeQuery()) {
                    while (resultSet.next()) {
                        report.getQuantityByCategory().put(resultSet.getString("label"), resultSet.getLong("asset_count"));
                        report.getTotalValueByCategory().put(resultSet.getString("label"), resultSet.getBigDecimal("total_value"));
                    }
                }
            }
            return report;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося сформувати звіт про вартість майна", exception);
        }
    }

    private long readSingleCount(Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? resultSet.getLong(1) : 0L;
        }
    }

    private void fillCountMap(Connection connection, String sql, Map<String, Long> map) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                map.put(resultSet.getString("label"), resultSet.getLong("amount"));
            }
        }
    }

    private void bindPeriod(PreparedStatement statement, LocalDate purchaseDateFrom, LocalDate purchaseDateTo) throws SQLException {
        statement.setString(1, purchaseDateFrom == null ? null : purchaseDateFrom.toString());
        statement.setString(2, purchaseDateFrom == null ? null : purchaseDateFrom.toString());
        statement.setString(3, purchaseDateTo == null ? null : purchaseDateTo.toString());
        statement.setString(4, purchaseDateTo == null ? null : purchaseDateTo.toString());
    }
}

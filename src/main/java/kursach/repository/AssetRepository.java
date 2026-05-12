package kursach.repository;

import kursach.model.Asset;
import kursach.model.AssetFilter;
import kursach.model.AssetStatus;
import kursach.util.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AssetRepository {

    public Asset create(Asset asset) {
        String sql = """
                INSERT INTO assets (
                    inventory_number, name, category_id, description, price, purchase_date,
                    location_id, responsible_person_id, status, image_path, created_at, updated_at
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            fillCreateStatement(statement, asset);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    asset.setId(keys.getLong(1));
                }
            }
            return asset;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося зберегти майно", exception);
        }
    }

    public Asset update(Asset asset) {
        String sql = """
                UPDATE assets
                SET inventory_number = ?, name = ?, category_id = ?, description = ?, price = ?, purchase_date = ?,
                    location_id = ?, responsible_person_id = ?, status = ?, image_path = ?, updated_at = ?
                WHERE id = ?
                """;
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            fillCommonStatement(statement, asset);
            statement.setString(11, asset.getUpdatedAt().toString());
            statement.setLong(12, asset.getId());
            statement.executeUpdate();
            return asset;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося оновити майно", exception);
        }
    }

    public Asset findById(long id) {
        String sql = "SELECT * FROM assets WHERE id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? mapAsset(resultSet) : null;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося отримати дані майна", exception);
        }
    }

    public List<Asset> findAll() {
        String sql = "SELECT * FROM assets ORDER BY created_at DESC, id DESC";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            List<Asset> assets = new ArrayList<>();
            while (resultSet.next()) {
                assets.add(mapAsset(resultSet));
            }
            return assets;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося отримати перелік майна", exception);
        }
    }

    public boolean deleteById(long id) {
        String sql = "DELETE FROM assets WHERE id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося видалити майно", exception);
        }
    }

    public boolean inventoryNumberExists(String inventoryNumber) {
        String sql = "SELECT 1 FROM assets WHERE inventory_number = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, inventoryNumber);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося перевірити інвентарний номер", exception);
        }
    }

    public boolean inventoryNumberExistsForAnotherAsset(String inventoryNumber, long assetId) {
        String sql = "SELECT 1 FROM assets WHERE inventory_number = ? AND id <> ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, inventoryNumber);
            statement.setLong(2, assetId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося перевірити інвентарний номер", exception);
        }
    }

    public List<Asset> searchAndFilter(AssetFilter filter) {
        StringBuilder sql = new StringBuilder("""
                SELECT a.*
                FROM assets a
                LEFT JOIN categories c ON c.id = a.category_id
                WHERE 1 = 1
                """);
        List<Object> parameters = new ArrayList<>();

        if (filter != null) {
            if (hasText(filter.getText())) {
                sql.append(" AND (LOWER(a.name) LIKE ? OR LOWER(a.inventory_number) LIKE ? OR LOWER(COALESCE(c.name, '')) LIKE ?)");
                String value = "%" + filter.getText().trim().toLowerCase() + "%";
                parameters.add(value);
                parameters.add(value);
                parameters.add(value);
            }
            if (filter.getCategoryId() != null) {
                sql.append(" AND a.category_id = ?");
                parameters.add(filter.getCategoryId());
            }
            if (filter.getLocationId() != null) {
                sql.append(" AND a.location_id = ?");
                parameters.add(filter.getLocationId());
            }
            if (filter.getResponsiblePersonId() != null) {
                sql.append(" AND a.responsible_person_id = ?");
                parameters.add(filter.getResponsiblePersonId());
            }
            if (filter.getStatus() != null) {
                sql.append(" AND a.status = ?");
                parameters.add(filter.getStatus().name());
            }
            if (filter.getMinPrice() != null) {
                sql.append(" AND a.price >= ?");
                parameters.add(filter.getMinPrice());
            }
            if (filter.getMaxPrice() != null) {
                sql.append(" AND a.price <= ?");
                parameters.add(filter.getMaxPrice());
            }
            if (filter.getPurchaseDateFrom() != null) {
                sql.append(" AND a.purchase_date >= ?");
                parameters.add(filter.getPurchaseDateFrom().toString());
            }
            if (filter.getPurchaseDateTo() != null) {
                sql.append(" AND a.purchase_date <= ?");
                parameters.add(filter.getPurchaseDateTo().toString());
            }
        }

        sql.append(" ORDER BY a.purchase_date DESC, a.id DESC");

        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                List<Asset> assets = new ArrayList<>();
                while (resultSet.next()) {
                    assets.add(mapAsset(resultSet));
                }
                return assets;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося виконати пошук майна", exception);
        }
    }

    public long countAssets() {
        String sql = "SELECT COUNT(*) FROM assets";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() ? resultSet.getLong(1) : 0L;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося отримати кількість майна", exception);
        }
    }

    private void fillCreateStatement(PreparedStatement statement, Asset asset) throws SQLException {
        fillCommonStatement(statement, asset);
        statement.setString(11, asset.getCreatedAt().toString());
        statement.setString(12, asset.getUpdatedAt().toString());
    }

    private void fillCommonStatement(PreparedStatement statement, Asset asset) throws SQLException {
        statement.setString(1, asset.getInventoryNumber());
        statement.setString(2, asset.getName());
        statement.setLong(3, asset.getCategoryId());
        statement.setString(4, asset.getDescription());
        statement.setBigDecimal(5, asset.getPrice());
        statement.setString(6, asset.getPurchaseDate().toString());
        if (asset.getLocationId() != null) {
            statement.setLong(7, asset.getLocationId());
        } else {
            statement.setObject(7, null);
        }
        if (asset.getResponsiblePersonId() != null) {
            statement.setLong(8, asset.getResponsiblePersonId());
        } else {
            statement.setObject(8, null);
        }
        statement.setString(9, asset.getStatus().name());
        statement.setString(10, asset.getImagePath());
    }

    private Asset mapAsset(ResultSet resultSet) throws SQLException {
        Asset asset = new Asset();
        asset.setId(resultSet.getLong("id"));
        asset.setInventoryNumber(resultSet.getString("inventory_number"));
        asset.setName(resultSet.getString("name"));
        asset.setCategoryId(resultSet.getLong("category_id"));
        asset.setDescription(resultSet.getString("description"));
        asset.setPrice(resultSet.getBigDecimal("price"));
        asset.setPurchaseDate(LocalDate.parse(resultSet.getString("purchase_date")));
        long locationId = resultSet.getLong("location_id");
        asset.setLocationId(resultSet.wasNull() ? null : locationId);
        long responsiblePersonId = resultSet.getLong("responsible_person_id");
        asset.setResponsiblePersonId(resultSet.wasNull() ? null : responsiblePersonId);
        asset.setStatus(AssetStatus.valueOf(resultSet.getString("status")));
        asset.setImagePath(resultSet.getString("image_path"));
        asset.setCreatedAt(parseDateTime(resultSet.getString("created_at")));
        asset.setUpdatedAt(parseDateTime(resultSet.getString("updated_at")));
        return asset;
    }

    private LocalDateTime parseDateTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        if (value.contains(" ")) {
            return Timestamp.valueOf(value).toLocalDateTime();
        }
        return LocalDateTime.parse(value);
    }

    private boolean hasText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}

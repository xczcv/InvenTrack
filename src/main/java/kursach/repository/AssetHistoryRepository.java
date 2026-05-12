package kursach.repository;

import kursach.model.AssetHistory;
import kursach.util.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AssetHistoryRepository {

    public AssetHistory create(AssetHistory history) {
        String sql = """
                INSERT INTO asset_history (asset_id, operation_type, field_name, old_value, new_value, created_at, note)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, history.getAssetId());
            statement.setString(2, history.getOperationType());
            statement.setString(3, history.getFieldName());
            statement.setString(4, history.getOldValue());
            statement.setString(5, history.getNewValue());
            statement.setString(6, history.getCreatedAt().toString());
            statement.setString(7, history.getNote());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    history.setId(keys.getLong(1));
                }
            }
            return history;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося зберегти історію змін", exception);
        }
    }

    public List<AssetHistory> findByAssetId(long assetId) {
        String sql = "SELECT * FROM asset_history WHERE asset_id = ? ORDER BY created_at DESC, id DESC";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, assetId);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<AssetHistory> historyList = new ArrayList<>();
                while (resultSet.next()) {
                    historyList.add(mapHistory(resultSet));
                }
                return historyList;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося отримати історію змін", exception);
        }
    }

    public List<AssetHistory> findAll() {
        String sql = "SELECT * FROM asset_history ORDER BY created_at DESC, id DESC";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            List<AssetHistory> historyList = new ArrayList<>();
            while (resultSet.next()) {
                historyList.add(mapHistory(resultSet));
            }
            return historyList;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося отримати журнал змін", exception);
        }
    }

    private AssetHistory mapHistory(ResultSet resultSet) throws SQLException {
        AssetHistory history = new AssetHistory();
        history.setId(resultSet.getLong("id"));
        history.setAssetId(resultSet.getLong("asset_id"));
        history.setOperationType(resultSet.getString("operation_type"));
        history.setFieldName(resultSet.getString("field_name"));
        history.setOldValue(resultSet.getString("old_value"));
        history.setNewValue(resultSet.getString("new_value"));
        history.setCreatedAt(parseDateTime(resultSet.getString("created_at")));
        history.setNote(resultSet.getString("note"));
        return history;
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
}

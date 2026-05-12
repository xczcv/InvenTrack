package kursach.repository;

import kursach.model.Location;
import kursach.util.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class LocationRepository {

    public Location create(Location location) {
        String sql = "INSERT INTO locations (name, building, room_number, description) VALUES (?, ?, ?, ?)";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, location.getName());
            statement.setString(2, location.getBuilding());
            statement.setString(3, location.getRoomNumber());
            statement.setString(4, location.getDescription());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    location.setId(keys.getLong(1));
                }
            }
            return location;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося зберегти приміщення", exception);
        }
    }

    public Location update(Location location) {
        String sql = "UPDATE locations SET name = ?, building = ?, room_number = ?, description = ? WHERE id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, location.getName());
            statement.setString(2, location.getBuilding());
            statement.setString(3, location.getRoomNumber());
            statement.setString(4, location.getDescription());
            statement.setLong(5, location.getId());
            statement.executeUpdate();
            return location;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося оновити приміщення", exception);
        }
    }

    public Location findById(long id) {
        String sql = "SELECT * FROM locations WHERE id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? mapLocation(resultSet) : null;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося отримати приміщення", exception);
        }
    }

    public List<Location> findAll() {
        String sql = "SELECT * FROM locations ORDER BY name";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            List<Location> locations = new ArrayList<>();
            while (resultSet.next()) {
                locations.add(mapLocation(resultSet));
            }
            return locations;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося отримати перелік приміщень", exception);
        }
    }

    public boolean deleteById(long id) {
        String sql = "DELETE FROM locations WHERE id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося видалити приміщення", exception);
        }
    }

    public boolean hasLinkedAssets(long locationId) {
        String sql = "SELECT 1 FROM assets WHERE location_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, locationId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося перевірити пов'язані записи майна", exception);
        }
    }

    private Location mapLocation(ResultSet resultSet) throws SQLException {
        Location location = new Location();
        location.setId(resultSet.getLong("id"));
        location.setName(resultSet.getString("name"));
        location.setBuilding(resultSet.getString("building"));
        location.setRoomNumber(resultSet.getString("room_number"));
        location.setDescription(resultSet.getString("description"));
        return location;
    }
}

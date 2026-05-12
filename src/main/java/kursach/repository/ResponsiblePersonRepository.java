package kursach.repository;

import kursach.model.ResponsiblePerson;
import kursach.util.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ResponsiblePersonRepository {

    public ResponsiblePerson create(ResponsiblePerson person) {
        String sql = "INSERT INTO responsible_persons (full_name, position, department, phone, email) VALUES (?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, person.getFullName());
            statement.setString(2, person.getPosition());
            statement.setString(3, person.getDepartment());
            statement.setString(4, person.getPhone());
            statement.setString(5, person.getEmail());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    person.setId(keys.getLong(1));
                }
            }
            return person;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося зберегти відповідальну особу", exception);
        }
    }

    public ResponsiblePerson update(ResponsiblePerson person) {
        String sql = "UPDATE responsible_persons SET full_name = ?, position = ?, department = ?, phone = ?, email = ? WHERE id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, person.getFullName());
            statement.setString(2, person.getPosition());
            statement.setString(3, person.getDepartment());
            statement.setString(4, person.getPhone());
            statement.setString(5, person.getEmail());
            statement.setLong(6, person.getId());
            statement.executeUpdate();
            return person;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося оновити відповідальну особу", exception);
        }
    }

    public ResponsiblePerson findById(long id) {
        String sql = "SELECT * FROM responsible_persons WHERE id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? mapResponsiblePerson(resultSet) : null;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося отримати відповідальну особу", exception);
        }
    }

    public List<ResponsiblePerson> findAll() {
        String sql = "SELECT * FROM responsible_persons ORDER BY full_name";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            List<ResponsiblePerson> persons = new ArrayList<>();
            while (resultSet.next()) {
                persons.add(mapResponsiblePerson(resultSet));
            }
            return persons;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося отримати перелік відповідальних осіб", exception);
        }
    }

    public boolean deleteById(long id) {
        String sql = "DELETE FROM responsible_persons WHERE id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося видалити відповідальну особу", exception);
        }
    }

    public boolean hasLinkedAssets(long personId) {
        String sql = "SELECT 1 FROM assets WHERE responsible_person_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, personId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося перевірити пов'язані записи майна", exception);
        }
    }

    private ResponsiblePerson mapResponsiblePerson(ResultSet resultSet) throws SQLException {
        ResponsiblePerson person = new ResponsiblePerson();
        person.setId(resultSet.getLong("id"));
        person.setFullName(resultSet.getString("full_name"));
        person.setPosition(resultSet.getString("position"));
        person.setDepartment(resultSet.getString("department"));
        person.setPhone(resultSet.getString("phone"));
        person.setEmail(resultSet.getString("email"));
        return person;
    }
}

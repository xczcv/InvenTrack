package kursach.repository;

import kursach.model.Category;
import kursach.util.DatabaseManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class CategoryRepository {

    public Category create(Category category) {
        String sql = "INSERT INTO categories (name, parent_id, description) VALUES (?, ?, ?)";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, category.getName());
            if (category.getParentId() != null) {
                statement.setLong(2, category.getParentId());
            } else {
                statement.setObject(2, null);
            }
            statement.setString(3, category.getDescription());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    category.setId(keys.getLong(1));
                }
            }
            return category;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося зберегти категорію", exception);
        }
    }

    public Category update(Category category) {
        String sql = "UPDATE categories SET name = ?, parent_id = ?, description = ? WHERE id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, category.getName());
            if (category.getParentId() != null) {
                statement.setLong(2, category.getParentId());
            } else {
                statement.setObject(2, null);
            }
            statement.setString(3, category.getDescription());
            statement.setLong(4, category.getId());
            statement.executeUpdate();
            return category;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося оновити категорію", exception);
        }
    }

    public Category findById(long id) {
        String sql = "SELECT * FROM categories WHERE id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? mapCategory(resultSet) : null;
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося отримати категорію", exception);
        }
    }

    public List<Category> findAll() {
        String sql = "SELECT * FROM categories ORDER BY name";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            List<Category> categories = new ArrayList<>();
            while (resultSet.next()) {
                categories.add(mapCategory(resultSet));
            }
            return categories;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося отримати перелік категорій", exception);
        }
    }

    public boolean deleteById(long id) {
        String sql = "DELETE FROM categories WHERE id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося видалити категорію", exception);
        }
    }

    public boolean hasLinkedAssets(long categoryId) {
        String sql = "SELECT 1 FROM assets WHERE category_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, categoryId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося перевірити пов'язані записи майна", exception);
        }
    }

    public boolean hasChildCategories(long categoryId) {
        String sql = "SELECT 1 FROM categories WHERE parent_id = ?";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, categoryId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося перевірити дочірні категорії", exception);
        }
    }

    private Category mapCategory(ResultSet resultSet) throws SQLException {
        Category category = new Category();
        category.setId(resultSet.getLong("id"));
        category.setName(resultSet.getString("name"));
        long parentId = resultSet.getLong("parent_id");
        category.setParentId(resultSet.wasNull() ? null : parentId);
        category.setDescription(resultSet.getString("description"));
        return category;
    }
}

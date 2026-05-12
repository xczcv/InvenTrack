package kursach.util;

import kursach.model.AssetStatus;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public final class DatabaseManager {
    public static final String DATABASE_PATH_PROPERTY = "inventrack.db.path";
    public static final String DATABASE_URL_PROPERTY = "inventrack.db.url";
    public static final String SEED_DATA_PROPERTY = "inventrack.seed";

    private static final Path DATA_DIRECTORY = Path.of("data");
    private static final Path DATABASE_PATH = DATA_DIRECTORY.resolve("inventrack.db");
    private static final String DEFAULT_DATABASE_URL = "jdbc:sqlite:" + DATABASE_PATH;

    private DatabaseManager() {
    }

    public static void initializeDatabase() {
        ensureDataDirectoryIfNeeded();

        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS categories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL,
                        parent_id INTEGER,
                        description TEXT,
                        FOREIGN KEY (parent_id) REFERENCES categories(id) ON DELETE RESTRICT
                    )
                    """);

            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS locations (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL,
                        building TEXT,
                        room_number TEXT,
                        description TEXT
                    )
                    """);

            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS responsible_persons (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        full_name TEXT NOT NULL,
                        position TEXT,
                        department TEXT,
                        phone TEXT,
                        email TEXT
                    )
                    """);

            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS assets (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        inventory_number TEXT NOT NULL UNIQUE,
                        name TEXT NOT NULL,
                        category_id INTEGER NOT NULL,
                        description TEXT,
                        price NUMERIC NOT NULL DEFAULT 0 CHECK(price >= 0),
                        purchase_date TEXT NOT NULL,
                        location_id INTEGER,
                        responsible_person_id INTEGER,
                        status TEXT NOT NULL,
                        image_path TEXT,
                        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        updated_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        FOREIGN KEY (category_id) REFERENCES categories(id) ON DELETE RESTRICT,
                        FOREIGN KEY (location_id) REFERENCES locations(id) ON DELETE RESTRICT,
                        FOREIGN KEY (responsible_person_id) REFERENCES responsible_persons(id) ON DELETE RESTRICT
                    )
                    """);

            statement.executeUpdate("""
                    CREATE TABLE IF NOT EXISTS asset_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        asset_id INTEGER NOT NULL,
                        operation_type TEXT NOT NULL,
                        field_name TEXT,
                        old_value TEXT,
                        new_value TEXT,
                        created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        note TEXT,
                        FOREIGN KEY (asset_id) REFERENCES assets(id) ON DELETE CASCADE
                    )
                    """);

            if (shouldSeedData()) {
                seedInitialData(connection);
            }
        } catch (SQLException exception) {
            throw new IllegalStateException("Не вдалося ініціалізувати базу даних", exception);
        }
    }

    public static Connection getConnection() throws SQLException {
        ensureDataDirectoryIfNeeded();

        Connection connection = DriverManager.getConnection(resolveDatabaseUrl());
        try (Statement statement = connection.createStatement()) {
            statement.execute("PRAGMA foreign_keys = ON");
        }
        return connection;
    }

    private static void ensureDataDirectoryIfNeeded() {
        Path customPath = resolveCustomDatabasePath();
        Path parentDirectory = customPath == null ? DATA_DIRECTORY : customPath.toAbsolutePath().getParent();
        if (parentDirectory == null) {
            return;
        }
        try {
            Files.createDirectories(parentDirectory);
        } catch (Exception exception) {
            throw new IllegalStateException("Не вдалося створити каталог даних", exception);
        }
    }

    private static String resolveDatabaseUrl() {
        String customUrl = System.getProperty(DATABASE_URL_PROPERTY);
        if (customUrl != null && !customUrl.isBlank()) {
            return customUrl;
        }
        Path customPath = resolveCustomDatabasePath();
        if (customPath != null) {
            return "jdbc:sqlite:" + customPath.toAbsolutePath();
        }
        return DEFAULT_DATABASE_URL;
    }

    private static Path resolveCustomDatabasePath() {
        String customPath = System.getProperty(DATABASE_PATH_PROPERTY);
        if (customPath == null || customPath.isBlank()) {
            return null;
        }
        return Path.of(customPath);
    }

    private static boolean shouldSeedData() {
        return Boolean.parseBoolean(System.getProperty(SEED_DATA_PROPERTY, "true"));
    }

    private static void seedInitialData(Connection connection) throws SQLException {
        if (isTableEmpty(connection, "categories")) {
            insertCategory(connection, "Комп'ютерна техніка", null, "Комп'ютери, периферія та супутнє обладнання.");
            insertCategory(connection, "Меблі", null, "Стільці, столи, шафи та інші меблі.");
            insertCategory(connection, "Офісне обладнання", null, "Друкувальна та копіювальна техніка.");
            insertCategory(connection, "Навчальний інвентар", null, "Матеріали та засоби для навчального процесу.");
        }
        if (isTableEmpty(connection, "locations")) {
            insertLocation(connection, "Кабінет адміністрації", "Головний корпус", "101", "Робочі місця адміністративного персоналу.");
            insertLocation(connection, "Лабораторія програмування", "Головний корпус", "214", "Навчальна лабораторія з комп'ютерною технікою.");
            insertLocation(connection, "Архів", "Адміністративний корпус", "005", "Місце зберігання документації та списаного майна.");
        }
        if (isTableEmpty(connection, "responsible_persons")) {
            insertResponsiblePerson(connection, "Назарчук Олександр Андрійович", "Лаборант", "Кафедра програмної інженерії", "+380671112233", "nazarchuk.oleksandr@gmail.com");
            insertResponsiblePerson(connection, "Ковальчук Ірина Сергіївна", "Завідувач лабораторії", "Навчальний відділ", "+380672224455", "iryna.kovalchuk.ukr@ukr.net");
            insertResponsiblePerson(connection, "Мельник Тарас Володимирович", "Адміністратор корпусу", "Адміністративний відділ", "+380673336677", "taras.melnyk.office@gmail.com");
        }
        if (isTableEmpty(connection, "assets")) {
            insertAsset(connection, "IT-0001", "Ноутбук Lenovo ThinkPad", 1L, "Робочий ноутбук для обліку майна.",
                    "38500.00", "2024-09-03", 1L, 1L, AssetStatus.ACTIVE.name(), "assets/images/lenovo-thinkpad.png");
            insertAsset(connection, "IT-0002", "Принтер HP LaserJet", 3L, "Лазерний принтер для офісних документів.",
                    "12400.00", "2023-11-15", 1L, 3L, AssetStatus.ACTIVE.name(), "assets/images/hp-laserjet.png");
            insertAsset(connection, "IT-0003", "Навчальний стіл", 2L, "Стіл для проведення практичних занять.",
                    "6400.00", "2022-05-20", 2L, 2L, AssetStatus.ACTIVE.name(), "assets/images/training-desk.png");
        }
        synchronizeSeedPresentationData(connection);
    }

    private static boolean isTableEmpty(Connection connection, String tableName) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT COUNT(*) FROM " + tableName);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next() && resultSet.getLong(1) == 0;
        }
    }

    private static void insertCategory(Connection connection, String name, Long parentId, String description) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO categories (name, parent_id, description) VALUES (?, ?, ?)")) {
            statement.setString(1, name);
            if (parentId != null) {
                statement.setLong(2, parentId);
            } else {
                statement.setObject(2, null);
            }
            statement.setString(3, description);
            statement.executeUpdate();
        }
    }

    private static void insertLocation(Connection connection, String name, String building,
                                       String roomNumber, String description) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO locations (name, building, room_number, description) VALUES (?, ?, ?, ?)")) {
            statement.setString(1, name);
            statement.setString(2, building);
            statement.setString(3, roomNumber);
            statement.setString(4, description);
            statement.executeUpdate();
        }
    }

    private static void insertResponsiblePerson(Connection connection, String fullName, String position,
                                                String department, String phone, String email) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO responsible_persons (full_name, position, department, phone, email)
                VALUES (?, ?, ?, ?, ?)
                """)) {
            statement.setString(1, fullName);
            statement.setString(2, position);
            statement.setString(3, department);
            statement.setString(4, phone);
            statement.setString(5, email);
            statement.executeUpdate();
        }
    }

    private static void insertAsset(Connection connection, String inventoryNumber, String name, Long categoryId,
                                    String description, String price, String purchaseDate, Long locationId,
                                    Long responsiblePersonId, String status, String imagePath) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO assets (
                    inventory_number, name, category_id, description, price, purchase_date,
                    location_id, responsible_person_id, status, image_path
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """)) {
            statement.setString(1, inventoryNumber);
            statement.setString(2, name);
            statement.setLong(3, categoryId);
            statement.setString(4, description);
            statement.setString(5, price);
            statement.setString(6, purchaseDate);
            statement.setLong(7, locationId);
            statement.setLong(8, responsiblePersonId);
            statement.setString(9, status);
            statement.setString(10, imagePath);
            statement.executeUpdate();
        }
    }

    private static void synchronizeSeedPresentationData(Connection connection) throws SQLException {
        updateResponsiblePersonEmail(connection, "Назарчук Олександр Андрійович", "nazarchuk.oleksandr@gmail.com");
        updateResponsiblePersonEmail(connection, "Ковальчук Ірина Сергіївна", "iryna.kovalchuk.ukr@ukr.net");
        updateResponsiblePersonEmail(connection, "Мельник Тарас Володимирович", "taras.melnyk.office@gmail.com");

        updateAssetImagePath(connection, "IT-0001", "assets/images/lenovo-thinkpad.png");
        updateAssetImagePath(connection, "IT-0002", "assets/images/hp-laserjet.png");
        updateAssetImagePath(connection, "IT-0003", "assets/images/training-desk.png");
    }

    private static void updateResponsiblePersonEmail(Connection connection, String fullName, String email) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE responsible_persons SET email = ? WHERE full_name = ?")) {
            statement.setString(1, email);
            statement.setString(2, fullName);
            statement.executeUpdate();
        }
    }

    private static void updateAssetImagePath(Connection connection, String inventoryNumber, String imagePath) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE assets SET image_path = ? WHERE inventory_number = ?")) {
            statement.setString(1, imagePath);
            statement.setString(2, inventoryNumber);
            statement.executeUpdate();
        }
    }
}

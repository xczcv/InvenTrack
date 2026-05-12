package kursach.service;

import kursach.model.Asset;
import kursach.model.AssetStatus;
import kursach.model.Category;
import kursach.model.Location;
import kursach.model.ResponsiblePerson;
import kursach.util.DatabaseManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;

abstract class AbstractServiceTest {
    @TempDir
    Path tempDir;

    protected AssetService assetService;
    protected CategoryService categoryService;
    protected LocationService locationService;
    protected ResponsiblePersonService responsiblePersonService;
    protected ReportService reportService;
    protected CsvExportService csvExportService;
    protected ValidationService validationService;

    @BeforeEach
    void setUpDatabase() {
        Path databasePath = tempDir.resolve("test-" + System.nanoTime() + ".db");
        System.setProperty(DatabaseManager.DATABASE_PATH_PROPERTY, databasePath.toString());
        System.setProperty(DatabaseManager.SEED_DATA_PROPERTY, "false");
        System.clearProperty(DatabaseManager.DATABASE_URL_PROPERTY);
        DatabaseManager.initializeDatabase();

        assetService = new AssetService();
        categoryService = new CategoryService();
        locationService = new LocationService();
        responsiblePersonService = new ResponsiblePersonService();
        reportService = new ReportService();
        csvExportService = new CsvExportService();
        validationService = new ValidationService();
    }

    @AfterEach
    void clearDatabaseProperties() {
        System.clearProperty(DatabaseManager.DATABASE_PATH_PROPERTY);
        System.clearProperty(DatabaseManager.DATABASE_URL_PROPERTY);
        System.clearProperty(DatabaseManager.SEED_DATA_PROPERTY);
    }

    protected Category createCategory(String name) {
        Category category = new Category();
        category.setName(name);
        category.setDescription(name + " description");
        return categoryService.create(category);
    }

    protected Category createChildCategory(Category parent, String name) {
        Category category = new Category();
        category.setName(name);
        category.setParentId(parent.getId());
        category.setDescription(name + " description");
        return categoryService.create(category);
    }

    protected Location createLocation(String name) {
        Location location = new Location();
        location.setName(name);
        location.setBuilding("Корпус A");
        location.setRoomNumber("101");
        location.setDescription(name + " description");
        return locationService.create(location);
    }

    protected ResponsiblePerson createResponsiblePerson(String fullName) {
        ResponsiblePerson person = new ResponsiblePerson();
        person.setFullName(fullName);
        person.setPosition("Фахівець");
        person.setDepartment("Підрозділ");
        person.setPhone("+380670000000");
        person.setEmail("person@example.com");
        return responsiblePersonService.create(person);
    }

    protected Asset createAsset(Category category, Location location, ResponsiblePerson person,
                                String inventoryNumber, String name, BigDecimal price,
                                LocalDate purchaseDate, AssetStatus status) {
        Asset asset = new Asset();
        asset.setInventoryNumber(inventoryNumber);
        asset.setName(name);
        asset.setCategoryId(category.getId());
        asset.setDescription(name + " description");
        asset.setPrice(price);
        asset.setPurchaseDate(purchaseDate);
        asset.setLocationId(location == null ? null : location.getId());
        asset.setResponsiblePersonId(person == null ? null : person.getId());
        asset.setStatus(status);
        asset.setImagePath(tempDir.resolve(inventoryNumber + ".jpg").toString());
        return assetService.create(asset);
    }
}

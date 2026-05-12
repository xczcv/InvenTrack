package kursach.service;

import kursach.model.Asset;
import kursach.model.AssetHistory;
import kursach.model.AssetStatus;
import kursach.model.Category;
import kursach.model.Location;
import kursach.model.ResponsiblePerson;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssetServiceTest extends AbstractServiceTest {

    @Test
    void createAssetWithValidData() {
        Category category = createCategory("Комп'ютери");
        Location location = createLocation("Лабораторія");
        ResponsiblePerson person = createResponsiblePerson("Іван Петренко");

        Asset asset = createAsset(category, location, person, "INV-001", "Ноутбук",
                new BigDecimal("25000"), LocalDate.now().minusDays(10), AssetStatus.ACTIVE);

        assertNotNull(asset.getId());
        assertEquals("INV-001", asset.getInventoryNumber());
        assertEquals(AssetStatus.ACTIVE, asset.getStatus());
    }

    @Test
    void rejectAssetWithoutName() {
        Category category = createCategory("Комп'ютери");
        Asset asset = new Asset();
        asset.setInventoryNumber("INV-001");
        asset.setCategoryId(category.getId());
        asset.setDescription("Опис");
        asset.setPrice(new BigDecimal("100"));
        asset.setPurchaseDate(LocalDate.now());

        ValidationException exception = assertThrows(ValidationException.class, () -> assetService.create(asset));
        assertEquals("Поле обов'язкове", exception.getMessage());
    }

    @Test
    void rejectAssetWithoutInventoryNumber() {
        Category category = createCategory("Комп'ютери");
        Asset asset = new Asset();
        asset.setName("Ноутбук");
        asset.setCategoryId(category.getId());
        asset.setDescription("Опис");
        asset.setPrice(new BigDecimal("100"));
        asset.setPurchaseDate(LocalDate.now());

        ValidationException exception = assertThrows(ValidationException.class, () -> assetService.create(asset));
        assertEquals("Поле обов'язкове", exception.getMessage());
    }

    @Test
    void rejectNegativePrice() {
        Category category = createCategory("Комп'ютери");
        Asset asset = new Asset();
        asset.setName("Ноутбук");
        asset.setInventoryNumber("INV-001");
        asset.setCategoryId(category.getId());
        asset.setDescription("Опис");
        asset.setPrice(new BigDecimal("-1"));
        asset.setPurchaseDate(LocalDate.now());

        ValidationException exception = assertThrows(ValidationException.class, () -> assetService.create(asset));
        assertEquals("Вартість не може бути від'ємною", exception.getMessage());
    }

    @Test
    void rejectFuturePurchaseDate() {
        Category category = createCategory("Комп'ютери");
        Asset asset = new Asset();
        asset.setName("Ноутбук");
        asset.setInventoryNumber("INV-001");
        asset.setCategoryId(category.getId());
        asset.setDescription("Опис");
        asset.setPrice(new BigDecimal("10"));
        asset.setPurchaseDate(LocalDate.now().plusDays(1));

        ValidationException exception = assertThrows(ValidationException.class, () -> assetService.create(asset));
        assertEquals("Дата придбання не може бути пізнішою за поточну дату", exception.getMessage());
    }

    @Test
    void rejectDuplicateInventoryNumber() {
        Category category = createCategory("Комп'ютери");
        Location location = createLocation("Лабораторія");
        ResponsiblePerson person = createResponsiblePerson("Іван Петренко");
        createAsset(category, location, person, "INV-001", "Ноутбук",
                new BigDecimal("25000"), LocalDate.now().minusDays(10), AssetStatus.ACTIVE);

        Asset duplicate = new Asset();
        duplicate.setInventoryNumber("INV-001");
        duplicate.setName("Монітор");
        duplicate.setCategoryId(category.getId());
        duplicate.setDescription("Опис");
        duplicate.setPrice(new BigDecimal("12000"));
        duplicate.setPurchaseDate(LocalDate.now().minusDays(5));
        duplicate.setStatus(AssetStatus.ACTIVE);

        ValidationException exception = assertThrows(ValidationException.class, () -> assetService.create(duplicate));
        assertEquals("Інвентарний номер уже використовується", exception.getMessage());
    }

    @Test
    void updateAssetData() {
        Category category = createCategory("Комп'ютери");
        Location location = createLocation("Лабораторія");
        ResponsiblePerson person = createResponsiblePerson("Іван Петренко");
        Asset asset = createAsset(category, location, person, "INV-001", "Ноутбук",
                new BigDecimal("25000"), LocalDate.now().minusDays(10), AssetStatus.ACTIVE);

        asset.setName("Ноутбук Lenovo");
        asset.setDescription("Оновлений опис");
        Asset updated = assetService.update(asset);

        assertEquals("Ноутбук Lenovo", updated.getName());
        assertEquals("Оновлений опис", assetService.findById(asset.getId()).getDescription());
    }

    @Test
    void writeHistoryOnUpdate() {
        Category category = createCategory("Комп'ютери");
        Location location = createLocation("Лабораторія");
        ResponsiblePerson person = createResponsiblePerson("Іван Петренко");
        Asset asset = createAsset(category, location, person, "INV-001", "Ноутбук",
                new BigDecimal("25000"), LocalDate.now().minusDays(10), AssetStatus.ACTIVE);

        asset.setName("Ноутбук Lenovo");
        assetService.update(asset);

        List<AssetHistory> history = assetService.findHistoryByAssetId(asset.getId());
        assertTrue(history.stream().anyMatch(item -> "UPDATE".equals(item.getOperationType()) && "name".equals(item.getFieldName())));
    }

    @Test
    void moveAssetChangesLocationAndStatus() {
        Category category = createCategory("Комп'ютери");
        Location oldLocation = createLocation("Лабораторія");
        Location newLocation = createLocation("Архів");
        ResponsiblePerson person = createResponsiblePerson("Іван Петренко");
        Asset asset = createAsset(category, oldLocation, person, "INV-001", "Ноутбук",
                new BigDecimal("25000"), LocalDate.now().minusDays(10), AssetStatus.ACTIVE);

        Asset moved = assetService.moveAsset(asset.getId(), newLocation.getId(), "Переміщення");

        assertEquals(newLocation.getId(), moved.getLocationId());
        assertEquals(AssetStatus.MOVED, moved.getStatus());
    }

    @Test
    void markAssetAsNeedsRepair() {
        Category category = createCategory("Комп'ютери");
        Location location = createLocation("Лабораторія");
        ResponsiblePerson person = createResponsiblePerson("Іван Петренко");
        Asset asset = createAsset(category, location, person, "INV-001", "Ноутбук",
                new BigDecimal("25000"), LocalDate.now().minusDays(10), AssetStatus.ACTIVE);

        Asset updated = assetService.markAsNeedsRepair(asset.getId(), "Ремонт");

        assertEquals(AssetStatus.NEEDS_REPAIR, updated.getStatus());
    }

    @Test
    void markAssetAsRepaired() {
        Category category = createCategory("Комп'ютери");
        Location location = createLocation("Лабораторія");
        ResponsiblePerson person = createResponsiblePerson("Іван Петренко");
        Asset asset = createAsset(category, location, person, "INV-001", "Ноутбук",
                new BigDecimal("25000"), LocalDate.now().minusDays(10), AssetStatus.NEEDS_REPAIR);

        Asset updated = assetService.markAsRepaired(asset.getId(), "Ремонт завершено");

        assertEquals(AssetStatus.REPAIRED, updated.getStatus());
    }

    @Test
    void writeOffAssetChangesStatus() {
        Category category = createCategory("Комп'ютери");
        Location location = createLocation("Лабораторія");
        ResponsiblePerson person = createResponsiblePerson("Іван Петренко");
        Asset asset = createAsset(category, location, person, "INV-001", "Ноутбук",
                new BigDecimal("25000"), LocalDate.now().minusDays(10), AssetStatus.ACTIVE);

        Asset updated = assetService.writeOffAsset(asset.getId(), "Списання");

        assertEquals(AssetStatus.WRITTEN_OFF, updated.getStatus());
    }

    @Test
    void deleteWithoutWriteOffPerformsSafeWriteOff() {
        Category category = createCategory("Комп'ютери");
        Location location = createLocation("Лабораторія");
        ResponsiblePerson person = createResponsiblePerson("Іван Петренко");
        Asset asset = createAsset(category, location, person, "INV-001", "Ноутбук",
                new BigDecimal("25000"), LocalDate.now().minusDays(10), AssetStatus.ACTIVE);

        boolean deleted = assetService.deleteById(asset.getId());

        assertFalse(deleted);
        assertEquals(AssetStatus.WRITTEN_OFF, assetService.findById(asset.getId()).getStatus());
    }
}

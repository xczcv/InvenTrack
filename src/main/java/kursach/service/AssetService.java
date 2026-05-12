package kursach.service;

import kursach.model.Asset;
import kursach.model.AssetFilter;
import kursach.model.AssetHistory;
import kursach.model.AssetStatus;
import kursach.repository.AssetHistoryRepository;
import kursach.repository.AssetRepository;
import kursach.repository.CategoryRepository;
import kursach.repository.LocationRepository;
import kursach.repository.ResponsiblePersonRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

public class AssetService {
    private final AssetRepository assetRepository;
    private final AssetHistoryRepository assetHistoryRepository;
    private final CategoryRepository categoryRepository;
    private final LocationRepository locationRepository;
    private final ResponsiblePersonRepository responsiblePersonRepository;
    private final ValidationService validationService;

    public AssetService() {
        this.assetRepository = new AssetRepository();
        this.assetHistoryRepository = new AssetHistoryRepository();
        this.categoryRepository = new CategoryRepository();
        this.locationRepository = new LocationRepository();
        this.responsiblePersonRepository = new ResponsiblePersonRepository();
        this.validationService = new ValidationService();
    }

    public Asset create(Asset asset) {
        validationService.validateAssetForCreate(asset);
        validateReferences(asset);
        if (assetRepository.inventoryNumberExists(asset.getInventoryNumber())) {
            throw new ValidationException("Інвентарний номер уже використовується");
        }

        LocalDateTime now = LocalDateTime.now();
        asset.setCreatedAt(now);
        asset.setUpdatedAt(now);
        if (asset.getStatus() == null) {
            asset.setStatus(AssetStatus.ACTIVE);
        }

        Asset createdAsset = assetRepository.create(asset);
        recordHistory(createdAsset.getId(), "CREATE", null, null, "Створено запис майна", null);
        return createdAsset;
    }

    public Asset update(Asset asset) {
        validationService.validateAssetForUpdate(asset);
        validateReferences(asset);
        if (assetRepository.inventoryNumberExistsForAnotherAsset(asset.getInventoryNumber(), asset.getId())) {
            throw new ValidationException("Інвентарний номер уже використовується");
        }

        Asset currentAsset = requireAsset(asset.getId());
        asset.setCreatedAt(currentAsset.getCreatedAt());
        asset.setUpdatedAt(LocalDateTime.now());
        Asset updatedAsset = assetRepository.update(asset);
        recordFieldChanges(currentAsset, updatedAsset, "UPDATE", null);
        return updatedAsset;
    }

    public Asset findById(long id) {
        return requireAsset(id);
    }

    public List<Asset> findAll() {
        return assetRepository.findAll();
    }

    public List<AssetHistory> findAllHistory() {
        return assetHistoryRepository.findAll();
    }

    public List<AssetHistory> findHistoryByAssetId(long assetId) {
        requireAsset(assetId);
        return assetHistoryRepository.findByAssetId(assetId);
    }

    public List<Asset> searchAndFilter(AssetFilter filter) {
        validationService.validateAssetFilter(filter);
        return assetRepository.searchAndFilter(filter);
    }

    public Asset moveAsset(long assetId, Long newLocationId, String note) {
        Asset asset = requireAsset(assetId);
        if (newLocationId != null && locationRepository.findById(newLocationId) == null) {
            throw new ValidationException("Приміщення не знайдено");
        }
        Asset updatedAsset = copyAsset(asset);
        updatedAsset.setLocationId(newLocationId);
        updatedAsset.setStatus(AssetStatus.MOVED);
        updatedAsset.setUpdatedAt(LocalDateTime.now());
        assetRepository.update(updatedAsset);
        recordFieldChanges(asset, updatedAsset, "MOVE", note);
        return updatedAsset;
    }

    public Asset assignResponsiblePerson(long assetId, Long personId, String note) {
        Asset asset = requireAsset(assetId);
        if (personId != null && responsiblePersonRepository.findById(personId) == null) {
            throw new ValidationException("Відповідальна особа не знайдена");
        }
        Asset updatedAsset = copyAsset(asset);
        updatedAsset.setResponsiblePersonId(personId);
        updatedAsset.setUpdatedAt(LocalDateTime.now());
        assetRepository.update(updatedAsset);
        recordFieldChanges(asset, updatedAsset, "ASSIGN", note);
        return updatedAsset;
    }

    public Asset markAsNeedsRepair(long assetId, String note) {
        return updateStatus(assetId, AssetStatus.NEEDS_REPAIR, "REPAIR_START", note);
    }

    public Asset markAsRepaired(long assetId, String note) {
        return updateStatus(assetId, AssetStatus.REPAIRED, "REPAIR_END", note);
    }

    public Asset writeOffAsset(long assetId, String note) {
        return updateStatus(assetId, AssetStatus.WRITTEN_OFF, "WRITE_OFF", note);
    }

    public boolean deleteById(long assetId) {
        Asset asset = requireAsset(assetId);
        if (asset.getStatus() != AssetStatus.WRITTEN_OFF) {
            writeOffAsset(assetId, "Автоматичне списання перед видаленням");
            return false;
        }
        return assetRepository.deleteById(assetId);
    }

    private Asset updateStatus(long assetId, AssetStatus status, String operationType, String note) {
        Asset asset = requireAsset(assetId);
        Asset updatedAsset = copyAsset(asset);
        updatedAsset.setStatus(status);
        updatedAsset.setUpdatedAt(LocalDateTime.now());
        assetRepository.update(updatedAsset);
        recordFieldChanges(asset, updatedAsset, operationType, note);
        return updatedAsset;
    }

    private Asset requireAsset(long id) {
        Asset asset = assetRepository.findById(id);
        if (asset == null) {
            throw new ValidationException("Запис майна не знайдено");
        }
        return asset;
    }

    private void validateReferences(Asset asset) {
        if (categoryRepository.findById(asset.getCategoryId()) == null) {
            throw new ValidationException("Категорія не знайдена");
        }
        if (asset.getLocationId() != null && locationRepository.findById(asset.getLocationId()) == null) {
            throw new ValidationException("Приміщення не знайдено");
        }
        if (asset.getResponsiblePersonId() != null
                && responsiblePersonRepository.findById(asset.getResponsiblePersonId()) == null) {
            throw new ValidationException("Відповідальна особа не знайдена");
        }
    }

    private void recordFieldChanges(Asset oldAsset, Asset newAsset, String operationType, String note) {
        recordChangeIfDifferent(oldAsset.getId(), operationType, "inventoryNumber",
                oldAsset.getInventoryNumber(), newAsset.getInventoryNumber(), note);
        recordChangeIfDifferent(oldAsset.getId(), operationType, "name",
                oldAsset.getName(), newAsset.getName(), note);
        recordChangeIfDifferent(oldAsset.getId(), operationType, "categoryId",
                valueOf(oldAsset.getCategoryId()), valueOf(newAsset.getCategoryId()), note);
        recordChangeIfDifferent(oldAsset.getId(), operationType, "description",
                oldAsset.getDescription(), newAsset.getDescription(), note);
        recordChangeIfDifferent(oldAsset.getId(), operationType, "price",
                valueOf(oldAsset.getPrice()), valueOf(newAsset.getPrice()), note);
        recordChangeIfDifferent(oldAsset.getId(), operationType, "purchaseDate",
                valueOf(oldAsset.getPurchaseDate()), valueOf(newAsset.getPurchaseDate()), note);
        recordChangeIfDifferent(oldAsset.getId(), operationType, "locationId",
                valueOf(oldAsset.getLocationId()), valueOf(newAsset.getLocationId()), note);
        recordChangeIfDifferent(oldAsset.getId(), operationType, "responsiblePersonId",
                valueOf(oldAsset.getResponsiblePersonId()), valueOf(newAsset.getResponsiblePersonId()), note);
        recordChangeIfDifferent(oldAsset.getId(), operationType, "status",
                valueOf(oldAsset.getStatus()), valueOf(newAsset.getStatus()), note);
        recordChangeIfDifferent(oldAsset.getId(), operationType, "imagePath",
                oldAsset.getImagePath(), newAsset.getImagePath(), note);
    }

    private void recordChangeIfDifferent(long assetId, String operationType, String fieldName,
                                         String oldValue, String newValue, String note) {
        if (!Objects.equals(oldValue, newValue)) {
            recordHistory(assetId, operationType, fieldName, oldValue, newValue, note);
        }
    }

    private void recordHistory(long assetId, String operationType, String fieldName,
                               String oldValue, String newValue, String note) {
        AssetHistory history = new AssetHistory();
        history.setAssetId(assetId);
        history.setOperationType(operationType);
        history.setFieldName(fieldName);
        history.setOldValue(oldValue);
        history.setNewValue(newValue);
        history.setCreatedAt(LocalDateTime.now());
        history.setNote(note);
        assetHistoryRepository.create(history);
    }

    private String valueOf(Object value) {
        return value == null ? null : value.toString();
    }

    private Asset copyAsset(Asset asset) {
        return new Asset(
                asset.getId(),
                asset.getInventoryNumber(),
                asset.getName(),
                asset.getCategoryId(),
                asset.getDescription(),
                asset.getPrice(),
                asset.getPurchaseDate(),
                asset.getLocationId(),
                asset.getResponsiblePersonId(),
                asset.getStatus(),
                asset.getImagePath(),
                asset.getCreatedAt(),
                asset.getUpdatedAt()
        );
    }
}

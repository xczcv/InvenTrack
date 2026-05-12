package kursach.service;

import kursach.model.Asset;
import kursach.model.AssetFilter;
import kursach.model.Category;
import kursach.model.Location;
import kursach.model.ResponsiblePerson;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ValidationService {

    public void validateAssetForCreate(Asset asset) {
        validateAsset(asset);
    }

    public void validateAssetForUpdate(Asset asset) {
        if (asset == null || asset.getId() == null) {
            throw new ValidationException("Запис майна не знайдено");
        }
        validateAsset(asset);
    }

    public void validateAssetFilter(AssetFilter filter) {
        if (filter == null) {
            return;
        }
        validatePriceRange(filter.getMinPrice(), filter.getMaxPrice());
        validateDateRange(filter.getPurchaseDateFrom(), filter.getPurchaseDateTo());
    }

    public void validateCategory(Category category) {
        if (category == null || isBlank(category.getName())) {
            throw new ValidationException("Поле обов'язкове");
        }
        if (category.getParentId() != null && category.getId() != null && category.getId().equals(category.getParentId())) {
            throw new ValidationException("Некоректна батьківська категорія");
        }
    }

    public void validateLocation(Location location) {
        if (location == null || isBlank(location.getName())) {
            throw new ValidationException("Поле обов'язкове");
        }
    }

    public void validateResponsiblePerson(ResponsiblePerson person) {
        if (person == null || isBlank(person.getFullName())) {
            throw new ValidationException("Поле обов'язкове");
        }
    }

    public void validateReportPeriod(LocalDate dateFrom, LocalDate dateTo) {
        validateDateRange(dateFrom, dateTo);
    }

    private void validateAsset(Asset asset) {
        if (asset == null) {
            throw new ValidationException("Поле обов'язкове");
        }
        if (isBlank(asset.getName()) || isBlank(asset.getInventoryNumber()) || asset.getCategoryId() == null
                || isBlank(asset.getDescription()) || asset.getPrice() == null || asset.getPurchaseDate() == null) {
            throw new ValidationException("Поле обов'язкове");
        }
        if (asset.getPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException("Вартість не може бути від'ємною");
        }
        if (asset.getPurchaseDate().isAfter(LocalDate.now())) {
            throw new ValidationException("Дата придбання не може бути пізнішою за поточну дату");
        }
    }

    private void validatePriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        if (minPrice != null && minPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException("Вартість не може бути від'ємною");
        }
        if (maxPrice != null && maxPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException("Вартість не може бути від'ємною");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new ValidationException("Мінімальна вартість перевищує максимальну");
        }
    }

    private void validateDateRange(LocalDate dateFrom, LocalDate dateTo) {
        if (dateFrom != null && dateFrom.isAfter(LocalDate.now())) {
            throw new ValidationException("Дата придбання не може бути пізнішою за поточну дату");
        }
        if (dateTo != null && dateTo.isAfter(LocalDate.now())) {
            throw new ValidationException("Дата придбання не може бути пізнішою за поточну дату");
        }
        if (dateFrom != null && dateTo != null && dateFrom.isAfter(dateTo)) {
            throw new ValidationException("Початкова дата перевищує кінцеву дату");
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}

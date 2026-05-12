package kursach.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class AssetFilter {
    private String text;
    private Long categoryId;
    private Long locationId;
    private Long responsiblePersonId;
    private AssetStatus status;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private LocalDate purchaseDateFrom;
    private LocalDate purchaseDateTo;

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public Long getLocationId() {
        return locationId;
    }

    public void setLocationId(Long locationId) {
        this.locationId = locationId;
    }

    public Long getResponsiblePersonId() {
        return responsiblePersonId;
    }

    public void setResponsiblePersonId(Long responsiblePersonId) {
        this.responsiblePersonId = responsiblePersonId;
    }

    public AssetStatus getStatus() {
        return status;
    }

    public void setStatus(AssetStatus status) {
        this.status = status;
    }

    public BigDecimal getMinPrice() {
        return minPrice;
    }

    public void setMinPrice(BigDecimal minPrice) {
        this.minPrice = minPrice;
    }

    public BigDecimal getMaxPrice() {
        return maxPrice;
    }

    public void setMaxPrice(BigDecimal maxPrice) {
        this.maxPrice = maxPrice;
    }

    public LocalDate getPurchaseDateFrom() {
        return purchaseDateFrom;
    }

    public void setPurchaseDateFrom(LocalDate purchaseDateFrom) {
        this.purchaseDateFrom = purchaseDateFrom;
    }

    public LocalDate getPurchaseDateTo() {
        return purchaseDateTo;
    }

    public void setPurchaseDateTo(LocalDate purchaseDateTo) {
        this.purchaseDateTo = purchaseDateTo;
    }
}

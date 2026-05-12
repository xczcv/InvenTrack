package kursach.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public class AssetValuePeriodReport {
    private LocalDate purchaseDateFrom;
    private LocalDate purchaseDateTo;
    private BigDecimal totalValue = BigDecimal.ZERO;
    private long assetCount;
    private final Map<String, BigDecimal> totalValueByCategory = new LinkedHashMap<>();
    private final Map<String, Long> quantityByCategory = new LinkedHashMap<>();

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

    public BigDecimal getTotalValue() {
        return totalValue;
    }

    public void setTotalValue(BigDecimal totalValue) {
        this.totalValue = totalValue;
    }

    public long getAssetCount() {
        return assetCount;
    }

    public void setAssetCount(long assetCount) {
        this.assetCount = assetCount;
    }

    public Map<String, BigDecimal> getTotalValueByCategory() {
        return totalValueByCategory;
    }

    public Map<String, Long> getQuantityByCategory() {
        return quantityByCategory;
    }
}

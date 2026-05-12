package kursach.model;

import java.util.LinkedHashMap;
import java.util.Map;

public class AssetAvailabilityReport {
    private long totalAssets;
    private final Map<String, Long> quantityByCategory = new LinkedHashMap<>();
    private final Map<String, Long> quantityByStatus = new LinkedHashMap<>();
    private final Map<String, Long> quantityByLocation = new LinkedHashMap<>();

    public long getTotalAssets() {
        return totalAssets;
    }

    public void setTotalAssets(long totalAssets) {
        this.totalAssets = totalAssets;
    }

    public Map<String, Long> getQuantityByCategory() {
        return quantityByCategory;
    }

    public Map<String, Long> getQuantityByStatus() {
        return quantityByStatus;
    }

    public Map<String, Long> getQuantityByLocation() {
        return quantityByLocation;
    }
}

package kursach.model;

public enum AssetStatus {
    ACTIVE("В обліку"),
    MOVED("Переміщено"),
    NEEDS_REPAIR("Потребує ремонту"),
    REPAIRED("Після ремонту"),
    DAMAGED("Пошкоджено"),
    WRITTEN_OFF("Списано");

    private final String displayName;

    AssetStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}

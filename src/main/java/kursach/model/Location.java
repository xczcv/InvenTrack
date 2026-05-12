package kursach.model;

public class Location {
    private Long id;
    private String name;
    private String building;
    private String roomNumber;
    private String description;

    public Location() {
    }

    public Location(Long id, String name, String building, String roomNumber, String description) {
        this.id = id;
        this.name = name;
        this.building = building;
        this.roomNumber = roomNumber;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBuilding() {
        return building;
    }

    public void setBuilding(String building) {
        this.building = building;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}

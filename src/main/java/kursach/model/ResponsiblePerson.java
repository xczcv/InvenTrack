package kursach.model;

public class ResponsiblePerson {
    private Long id;
    private String fullName;
    private String position;
    private String department;
    private String phone;
    private String email;

    public ResponsiblePerson() {
    }

    public ResponsiblePerson(Long id, String fullName, String position, String department, String phone, String email) {
        this.id = id;
        this.fullName = fullName;
        this.position = position;
        this.department = department;
        this.phone = phone;
        this.email = email;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}

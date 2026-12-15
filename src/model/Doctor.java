package model;

public class Doctor extends User {
    private String departmentId;
    private String specialization;

    public Doctor(String id, String username, String password, String fullName, String phone, String departmentId, String specialization) { this(id, username, password, fullName, phone, "", departmentId, specialization); }

    public Doctor(String id, String username, String password, String fullName, String phone, String email,
                  String departmentId, String specialization) {
        super(id, username, password, fullName, phone, email, Role.DOCTOR);
        this.departmentId = departmentId == null ? "" : departmentId;
        this.specialization = specialization == null ? "General" : specialization;
    }

    public String getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(String departmentId) {
        this.departmentId = departmentId == null ? "" : departmentId;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    @Override
    public String getRoleDescription() {
        return "Doctor (" + specialization + ")";
    }


    @Override
    public String toString() {
        return "Dr. " + getFullName() + " [" + getId() + "] - Dept: " + (departmentId.isEmpty() ? "Unassigned" : departmentId);
    }
}

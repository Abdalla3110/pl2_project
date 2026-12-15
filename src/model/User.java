package model;

public abstract class User {
    private final String id;
    private String username;
    private String password;
    private String fullName;
    private String phone;
    private String email;
    private Role role;

    public User(String id, String username, String password, String fullName, String phone, Role role) {
        this(id, username, password, fullName, phone, "", role);
    }

    public User(String id, String username, String password, String fullName, String phone, String email, Role role) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.phone = phone;
        this.email = email == null ? "" : email;
        this.role = role;
    }

    // ID is immutable and cannot be changed
    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() { return email; }

    public void setEmail(String email) { this.email = email == null ? "" : email.trim(); }

    public Role getRole() {
        return role;
    }

    // Polymorphic method for role description
    public abstract String getRoleDescription();

    public boolean canManageUsersAndDepartments() {
        return role == Role.ADMIN;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public boolean isDoctor() {
        return role == Role.DOCTOR;
    }

    public boolean isPatient() {
        return role == Role.PATIENT;
    }

    public boolean canCreateOrEditMedicalRecords() {
        return role == Role.DOCTOR;
    }

    public boolean canViewMedicalRecords() {
        return role == Role.ADMIN || role == Role.DOCTOR || role == Role.PATIENT;
    }

    public boolean canViewReports() {
        return role == Role.ADMIN;
    }

    public String toFileLine() {
        String departmentId = this instanceof Doctor ? ((Doctor) this).getDepartmentId() : "";
        return escape(id) + ";" + escape(username) + ";" + escape(password) + ";" +
               escape(fullName) + ";" + role.name() + ";" + escape(phone) + ";" +
               escape(email) + ";" + escape(departmentId);
    }

    protected static String escape(String value) {
        return value == null ? "" : value.replace(";", ",").replace("|", "/").replace("\n", " ").replace("\r", " ");
    }

    @Override
    public String toString() {
        return fullName + " (" + id + " - " + role + ")";
    }
}

package model;

public class Admin extends User {
    public Admin(String id, String username, String password, String fullName, String phone) { this(id, username, password, fullName, phone, ""); }

    public Admin(String id, String username, String password, String fullName, String phone, String email) {
        super(id, username, password, fullName, phone, email, Role.ADMIN);
    }

    @Override
    public String getRoleDescription() {
        return "System Administrator (Full Admin & Reporting Access)";
    }
}

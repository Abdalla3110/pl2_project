package model;

public class Employee extends User {
    private String jobTitle;

    public Employee(String id, String username, String password, String fullName, String phone, String jobTitle) { this(id, username, password, fullName, phone, "", jobTitle); }

    public Employee(String id, String username, String password, String fullName, String phone, String email, String jobTitle) {
        super(id, username, password, fullName, phone, email, Role.EMPLOYEE);
        this.jobTitle = jobTitle == null ? "Receptionist" : jobTitle;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public void setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
    }

    @Override
    public String getRoleDescription() {
        return "Employee (" + jobTitle + ")";
    }

}

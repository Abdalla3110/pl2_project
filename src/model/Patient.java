package model;

public class Patient extends User {
    private int age;
    private String bloodType;

    public Patient(String id, String username, String password, String fullName, String phone, int age, String bloodType) { this(id, username, password, fullName, phone, "", age, bloodType); }

    public Patient(String id, String username, String password, String fullName, String phone, String email,
                   int age, String bloodType) {
        super(id, username, password, fullName, phone, email, Role.PATIENT);
        this.age = age;
        this.bloodType = bloodType == null ? "Unknown" : bloodType;
    }

    public int getAge() {
        return age;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public String getBloodType() {
        return bloodType;
    }

    public void setBloodType(String bloodType) {
        this.bloodType = bloodType;
    }

    @Override
    public String getRoleDescription() {
        return "Patient";
    }


    @Override
    public String toString() {
        return getFullName() + " [" + getId() + "] - Age: " + age;
    }
}

package model;

public class Department {
    private String id;
    private String name;
    private String description;

    public Department(String id, String name, String description) {
        this.id = id;
        this.name = name;
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String toFileLine() {
        return escape(id) + ";" + escape(name) + ";" + escape(description);
    }

    private static String escape(String value) {
        return value == null ? "" : value.replace(";", ",").replace("|", "/").replace("\n", " ");
    }

    @Override
    public String toString() {
        return name + " (" + id + ")";
    }
}

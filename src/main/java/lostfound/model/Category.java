package lostfound.model;

public class Category {
    //all fields final so a category can't be changed after it's created
    private final int id;
    private final String name;
    private final String description;
    private final String priority;
    private final int retentionDays;

    public Category(int id, String name, String description, String priority, int retentionDays) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.priority = priority;
        this.retentionDays = retentionDays;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getPriority() { return priority; }
    public int getRetentionDays() { return retentionDays; }

    @Override
    public String toString() { return name; }   //so a ComboBox shows the name, shows "Electronics" and not the object's address
}
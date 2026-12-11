package app.model;

public enum Priority {
    HIGH("高"),
    MEDIUM("中"),
    LOW("低");

    private final String label;

    Priority(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static Priority fromLabel(String label) {
        for (Priority priority : values()) {
            if (priority.label.equals(label)) {
                return priority;
            }
        }
        throw new IllegalArgumentException("不明な優先度です: " + label);
    }
}

package app.model;

public enum Status {
    OPEN("未対応"),
    IN_PROGRESS("対応中"),
    ON_HOLD("保留"),
    DONE("完了");

    private final String label;

    Status(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static Status fromLabel(String label) {
        for (Status status : values()) {
            if (status.label.equals(label)) {
                return status;
            }
        }
        throw new IllegalArgumentException("不明な状態です: " + label);
    }
}

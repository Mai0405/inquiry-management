package app.model;

public enum Category {
    PC("PC"),
    ACCOUNT("アカウント"),
    NETWORK("ネットワーク"),
    SOFTWARE("ソフトウェア"),
    OTHER("その他");

    private final String label;

    Category(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static Category fromLabel(String label) {
        for (Category category : values()) {
            if (category.label.equals(label)) {
                return category;
            }
        }
        throw new IllegalArgumentException("不明なカテゴリです: " + label);
    }
}

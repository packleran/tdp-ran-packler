package com.att.tdp.issueflow.enums;

public enum Priority {
    LOW(0), MEDIUM(1), HIGH(2), CRITICAL(3);

    private final int level;

    Priority(int level) {
        this.level = level;
    }

    public Priority next() {
        Priority[] values = Priority.values();
        return (level < 3) ? values[level + 1] : this;
    }

    public boolean isCritical() {
        return this == CRITICAL;
    }
}

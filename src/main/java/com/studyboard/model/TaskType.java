package com.studyboard.model;

public enum TaskType {
    DEVOIR("Devoir"),
    REVISION("Révision"),
    ECHEANCE("Autre");

    private final String label;

    TaskType(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}

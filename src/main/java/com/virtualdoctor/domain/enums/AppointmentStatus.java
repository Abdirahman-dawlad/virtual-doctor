package com.virtualdoctor.domain.enums;

public enum AppointmentStatus {
    REQUESTED("text-bg-warning"),
    CONFIRMED("text-bg-success"),
    IN_PROGRESS("text-bg-info"),
    COMPLETED("text-bg-secondary"),
    CANCELLED("text-bg-danger"),
    REJECTED("text-bg-danger");

    private final String cssClass;

    AppointmentStatus(String cssClass) { this.cssClass = cssClass; }

    public String getCssClass() { return cssClass; }

    /** Cancelled and rejected appointments free their time slot. */
    public boolean blocksSlot() { return this != CANCELLED && this != REJECTED; }

    public boolean canTransitionTo(AppointmentStatus next) {
        return switch (this) {
            case REQUESTED -> next == CONFIRMED || next == REJECTED || next == CANCELLED;
            case CONFIRMED -> next == IN_PROGRESS || next == CANCELLED;
            case IN_PROGRESS -> next == COMPLETED;
            default -> false;
        };
    }
}

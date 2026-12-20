package com.vipin.vidyavichar.entity;

/**
 * Controlled lifecycle states for a classroom question.
 *
 * <p>Transition rules live directly inside this enum so the workflow state machine
 * is defined in one authoritative place rather than scattered across services.
 * <ul>
 *     <li>{@code OPEN} -> {@code ANSWERED}</li>
 *     <li>{@code ANSWERED} -> {@code RESOLVED} or {@code OPEN} (reopened by student)</li>
 *     <li>{@code RESOLVED} -> terminal (no further transitions)</li>
 * </ul>
 */
public enum QuestionStatus {
    OPEN,
    ANSWERED,
    RESOLVED;

    public boolean canTransitionTo(QuestionStatus next) {
        if (next == null) {
            return false;
        }
        return switch (this) {
            case OPEN -> next == ANSWERED;
            case ANSWERED -> next == RESOLVED || next == OPEN;
            case RESOLVED -> false;
        };
    }
}

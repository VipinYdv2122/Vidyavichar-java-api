package com.vipin.vidyavichar.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestionStatusTest {

    @Test
    void open_canTransitionOnlyToAnswered() {
        assertTrue(QuestionStatus.OPEN.canTransitionTo(QuestionStatus.ANSWERED));
        assertFalse(QuestionStatus.OPEN.canTransitionTo(QuestionStatus.OPEN));
        assertFalse(QuestionStatus.OPEN.canTransitionTo(QuestionStatus.RESOLVED));
        assertFalse(QuestionStatus.OPEN.canTransitionTo(null));
    }

    @Test
    void answered_canTransitionToResolvedOrOpen() {
        assertTrue(QuestionStatus.ANSWERED.canTransitionTo(QuestionStatus.RESOLVED));
        assertTrue(QuestionStatus.ANSWERED.canTransitionTo(QuestionStatus.OPEN));
        assertFalse(QuestionStatus.ANSWERED.canTransitionTo(QuestionStatus.ANSWERED));
        assertFalse(QuestionStatus.ANSWERED.canTransitionTo(null));
    }

    @Test
    void resolved_isTerminalAndCannotTransitionAnywhere() {
        assertFalse(QuestionStatus.RESOLVED.canTransitionTo(QuestionStatus.OPEN));
        assertFalse(QuestionStatus.RESOLVED.canTransitionTo(QuestionStatus.ANSWERED));
        assertFalse(QuestionStatus.RESOLVED.canTransitionTo(QuestionStatus.RESOLVED));
        assertFalse(QuestionStatus.RESOLVED.canTransitionTo(null));
    }
}

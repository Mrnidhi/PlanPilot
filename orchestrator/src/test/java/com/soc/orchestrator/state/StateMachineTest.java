package com.soc.orchestrator.state;

import com.soc.orchestrator.exceptions.StateTransitionException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StateMachineTest {

    @Test
    void startsInPending() {
        StateMachine sm = new StateMachine();
        assertEquals(WorkflowState.PENDING, sm.getCurrent());
    }

    @Test
    void validTransitionPendingToValidating() {
        StateMachine sm = new StateMachine();
        sm.transition(WorkflowState.VALIDATING);
        assertEquals(WorkflowState.VALIDATING, sm.getCurrent());
    }

    @Test
    void fullHappyPath() {
        StateMachine sm = new StateMachine();
        sm.transition(WorkflowState.VALIDATING);
        sm.transition(WorkflowState.RUNNING);
        sm.transition(WorkflowState.COMPLETED);
        assertEquals(WorkflowState.COMPLETED, sm.getCurrent());
        assertTrue(sm.getCurrent().isTerminal());
    }

    @Test
    void failAndRetryPath() {
        StateMachine sm = new StateMachine();
        sm.transition(WorkflowState.VALIDATING);
        sm.transition(WorkflowState.RUNNING);
        sm.transition(WorkflowState.FAILED);
        sm.transition(WorkflowState.RETRYING);
        sm.transition(WorkflowState.RUNNING);
        sm.transition(WorkflowState.COMPLETED);
        assertEquals(WorkflowState.COMPLETED, sm.getCurrent());
    }

    @Test
    void rejectsInvalidTransition() {
        StateMachine sm = new StateMachine();
        assertThrows(StateTransitionException.class, () ->
            sm.transition(WorkflowState.COMPLETED)
        );
    }

    @Test
    void cannotLeaveTerminalState() {
        StateMachine sm = new StateMachine(WorkflowState.COMPLETED);
        assertThrows(StateTransitionException.class, () ->
            sm.transition(WorkflowState.RUNNING)
        );
    }

    @Test
    void pauseAndResume() {
        StateMachine sm = new StateMachine();
        sm.transition(WorkflowState.VALIDATING);
        sm.transition(WorkflowState.RUNNING);
        sm.transition(WorkflowState.PAUSED);
        sm.transition(WorkflowState.RUNNING);
        assertEquals(WorkflowState.RUNNING, sm.getCurrent());
    }

    @Test
    void canTransitionToCheck() {
        StateMachine sm = new StateMachine();
        assertTrue(sm.canTransitionTo(WorkflowState.VALIDATING));
        assertFalse(sm.canTransitionTo(WorkflowState.COMPLETED));
    }
}

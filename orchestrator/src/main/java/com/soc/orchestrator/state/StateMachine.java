package com.soc.orchestrator.state;

import com.soc.orchestrator.exceptions.StateTransitionException;
import java.util.Map;
import java.util.Set;

import static com.soc.orchestrator.state.WorkflowState.*;

// enforces valid state transitions so we don't end up with
// impossible states like COMPLETED -> RUNNING
public class StateMachine {

    private static final Map<WorkflowState, Set<WorkflowState>> TRANSITIONS = Map.of(
        PENDING,     Set.of(VALIDATING, CANCELLED),
        VALIDATING,  Set.of(RUNNING, FAILED),
        RUNNING,     Set.of(PAUSED, FAILED, COMPLETED),
        PAUSED,      Set.of(RUNNING, CANCELLED),
        FAILED,      Set.of(RETRYING, CANCELLED),
        RETRYING,    Set.of(RUNNING, FAILED, CANCELLED),
        COMPLETED,   Set.of(),
        CANCELLED,   Set.of()
    );

    private WorkflowState current;

    public StateMachine() {
        this.current = PENDING;
    }

    public StateMachine(WorkflowState initial) {
        this.current = initial;
    }

    public WorkflowState getCurrent() {
        return current;
    }

    public void transition(WorkflowState target) {
        Set<WorkflowState> valid = TRANSITIONS.get(current);
        if (valid == null || !valid.contains(target)) {
            throw new StateTransitionException(
                "can't go from " + current + " to " + target
            );
        }
        current = target;
    }

    public boolean canTransitionTo(WorkflowState target) {
        Set<WorkflowState> valid = TRANSITIONS.get(current);
        return valid != null && valid.contains(target);
    }
}

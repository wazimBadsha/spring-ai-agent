package org.springframework.ai.agent.demo;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Service;

/**
 * Records an approved outcome in a local demonstration ledger only.
 * It does not call or modify an external service.
 */
@Service
public class DemoOperationService {

    private final ConcurrentHashMap<String, DemoOutcome> operations = new ConcurrentHashMap<>();

    public DemoOutcome apply(ApprovalDecision decision) {
        String operationId = UUID.randomUUID().toString();
        DemoOutcome outcome = decision.approved()
                ? new DemoOutcome("SIMULATED_APPLIED",
                        "The approved operation was recorded in the local demo ledger. No external system was changed.",
                        operationId)
                : new DemoOutcome("REJECTED",
                        "The proposed operation was rejected. No action was executed.",
                        operationId);
        this.operations.put(operationId, outcome);
        return outcome;
    }
}
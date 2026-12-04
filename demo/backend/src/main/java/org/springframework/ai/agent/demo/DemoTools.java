package org.springframework.ai.agent.demo;

import java.util.Locale;
import java.util.Map;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

/**
 * Read-only sample service registry used to demonstrate real model tool invocation.
 * Values are demo fixtures and are not connected to production infrastructure.
 */
@Component
public class DemoTools {

    private static final Map<String, String> SERVICE_STATUS = Map.of(
            "payments", "HEALTHY — sample registry; no live production check performed",
            "identity", "HEALTHY — sample registry; no live production check performed",
            "catalog", "DEGRADED — sample registry; no live production check performed",
            "notifications", "HEALTHY — sample registry; no live production check performed");

    @Tool(description = "Look up the status of a named service in the demonstration service registry. "
            + "This is read-only sample data, not a live production health check.")
    public String lookupServiceStatus(String serviceName) {
        if (serviceName == null || serviceName.isBlank()) {
            return "INVALID_REQUEST: serviceName is required";
        }
        return SERVICE_STATUS.getOrDefault(
                serviceName.trim().toLowerCase(Locale.ROOT),
                "UNKNOWN — service is not present in the demonstration registry");
    }
}
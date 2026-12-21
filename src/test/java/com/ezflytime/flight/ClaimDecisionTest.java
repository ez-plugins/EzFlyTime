package com.ezflytime.flight;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClaimDecisionTest {
    @Test
    void overlappingClaimsRequireEveryProviderToAllowFlight() {
        for (ClaimDecision first : ClaimDecision.values()) {
            for (ClaimDecision second : ClaimDecision.values()) {
                ClaimDecision expected = first == ClaimDecision.DENIED || second == ClaimDecision.DENIED
                        ? ClaimDecision.DENIED
                        : first == ClaimDecision.ALLOWED || second == ClaimDecision.ALLOWED
                        ? ClaimDecision.ALLOWED : ClaimDecision.OUTSIDE;
                assertEquals(expected, ClaimDecision.combine(first, second));
                assertEquals(expected, ClaimDecision.combine(second, first));
            }
        }
    }

    @Test
    void denialCannotBeOverriddenByAnotherProvider() {
        assertEquals(ClaimDecision.DENIED, ClaimDecision.combine(
                ClaimDecision.combine(ClaimDecision.ALLOWED, ClaimDecision.OUTSIDE), ClaimDecision.DENIED));
    }
}

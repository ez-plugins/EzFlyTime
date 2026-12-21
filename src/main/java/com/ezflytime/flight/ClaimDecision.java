package com.ezflytime.flight;

/** Result of checking a single claim provider at a location. */
enum ClaimDecision {
    OUTSIDE, ALLOWED, DENIED;

    static ClaimDecision combine(ClaimDecision first, ClaimDecision second) {
        if (first == DENIED || second == DENIED) return DENIED;
        if (first == ALLOWED || second == ALLOWED) return ALLOWED;
        return OUTSIDE;
    }
}

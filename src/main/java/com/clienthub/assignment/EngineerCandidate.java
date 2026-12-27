package com.clienthub.assignment;

/** An engineer who could take a ticket. The level is 0 when the category needs no skill. */
public record EngineerCandidate(Long id, String name, int level, long workload) {
}

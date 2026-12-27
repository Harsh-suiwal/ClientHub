package com.clienthub.assignment;

import java.util.List;
import java.util.Optional;

/** Chooses one engineer. Every candidate already has the skill and free capacity. */
public interface AssignmentStrategy {

    Optional<EngineerCandidate> choose(List<EngineerCandidate> candidates);
}

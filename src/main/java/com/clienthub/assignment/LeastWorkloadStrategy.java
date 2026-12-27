package com.clienthub.assignment;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Lowest workload first, then highest skill level, then lowest id. */
public class LeastWorkloadStrategy implements AssignmentStrategy {

    private static final Comparator<EngineerCandidate> ORDER = Comparator
            .comparingLong(EngineerCandidate::workload)
            .thenComparing(Comparator.comparingInt(EngineerCandidate::level).reversed())
            .thenComparing(EngineerCandidate::id);

    @Override
    public Optional<EngineerCandidate> choose(List<EngineerCandidate> candidates) {
        return candidates.stream().min(ORDER);
    }
}

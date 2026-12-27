package com.clienthub.assignment;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Takes the next engineer by id after the last one. The position is kept in memory and restarts with the app. */
public class RoundRobinStrategy implements AssignmentStrategy {

    private long lastId;

    @Override
    public synchronized Optional<EngineerCandidate> choose(List<EngineerCandidate> candidates) {
        List<EngineerCandidate> sorted = candidates.stream()
                .sorted(Comparator.comparing(EngineerCandidate::id)).toList();
        Optional<EngineerCandidate> next = sorted.stream().filter(c -> c.id() > lastId).findFirst()
                .or(() -> sorted.stream().findFirst());
        next.ifPresent(c -> lastId = c.id());
        return next;
    }
}

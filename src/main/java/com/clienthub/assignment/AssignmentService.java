package com.clienthub.assignment;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AssignmentService {

    /** An engineer with this many IN_PROGRESS tickets gets no more automatically. */
    public static final int MAX_WORKLOAD = 8;

    private final AssignmentRepository repository;
    private final AssignmentStrategy strategy;

    public AssignmentService(AssignmentRepository repository, AssignmentStrategy strategy) {
        this.repository = repository;
        this.strategy = strategy;
    }

    /** Pass null when the ticket category needs no skill. */
    public Optional<EngineerCandidate> choose(Long skillId) {
        List<EngineerCandidate> engineers = skillId == null ? repository.findAll() : repository.findBySkill(skillId);
        return strategy.choose(engineers.stream().filter(e -> e.workload() < MAX_WORKLOAD).toList());
    }

    public List<EngineerCandidate> engineers() {
        return repository.findAll();
    }
}

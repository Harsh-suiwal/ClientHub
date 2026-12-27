package com.clienthub.assignment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;

class AssignmentTest {

    private final LeastWorkloadStrategy leastWorkload = new LeastWorkloadStrategy();

    @Test
    void prefersLowWorkloadThenHighLevelThenLowId() {
        assertThat(leastWorkload.choose(List.of(engineer(1, 5, 3), engineer(2, 1, 2))))
                .hasValue(engineer(2, 1, 2));
        assertThat(leastWorkload.choose(List.of(engineer(1, 2, 2), engineer(2, 4, 2))))
                .hasValue(engineer(2, 4, 2));
        assertThat(leastWorkload.choose(List.of(engineer(9, 4, 2), engineer(3, 4, 2))))
                .hasValue(engineer(3, 4, 2));
        assertThat(leastWorkload.choose(List.of())).isEmpty();
    }

    @Test
    void roundRobinTakesTurns() {
        RoundRobinStrategy roundRobin = new RoundRobinStrategy();
        List<EngineerCandidate> engineers = List.of(engineer(2, 0, 0), engineer(1, 0, 5), engineer(3, 0, 0));
        assertThat(List.of(1, 2, 3, 1)).allSatisfy(expected ->
                assertThat(roundRobin.choose(engineers).orElseThrow().id()).isEqualTo(expected.longValue()));
        assertThat(roundRobin.choose(List.of())).isEmpty();
    }

    @Test
    void engineersWithEightTicketsGetNoMore() {
        AssignmentRepository repository = mock(AssignmentRepository.class);
        AssignmentService service = new AssignmentService(repository, leastWorkload);
        when(repository.findBySkill(7L)).thenReturn(List.of(engineer(1, 5, 8), engineer(2, 1, 7)));
        when(repository.findAll()).thenReturn(List.of(engineer(1, 0, 8), engineer(2, 0, 9)));

        assertThat(service.choose(7L)).hasValue(engineer(2, 1, 7));
        assertThat(service.choose(null)).isEmpty();
    }

    private static EngineerCandidate engineer(long id, int level, long workload) {
        return new EngineerCandidate(id, "Engineer " + id, level, workload);
    }
}

package org.springframework.ai.agent.demo.run;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RunEventJournalTests {

    @Test
    void appendsOrderedEventsAndFiltersByRun() {
        RunEventJournal journal = new RunEventJournal();

        RunEventView first = journal.append("session-a", "run-a", "run.started", "", "Started");
        RunEventView second = journal.append("session-a", "run-a", "run.completed", "", "Completed");
        journal.append("session-b", "run-b", "run.started", "", "Started");

        assertThat(journal.findByRunId("run-a")).containsExactly(first, second);
        assertThat(second.sequence()).isGreaterThan(first.sequence());
        assertThat(first.eventId()).isNotBlank();
        assertThat(first.schemaVersion()).isEqualTo(1);
        assertThat(journal.findByRunIdAfter("run-a", first.sequence())).containsExactly(second);
    }
}
package com.vetassist.controller;

import org.junit.jupiter.api.Test;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.ResultSetExtractor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class HealthControllerTest {
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final ApplicationAvailability availability = mock(ApplicationAvailability.class);
    private final HealthController controller = new HealthController(jdbc, availability);
    @Test void doesNotReportReadyBeforeBootCompletes() {
        when(availability.getReadinessState()).thenReturn(ReadinessState.REFUSING_TRAFFIC);
        assertThat(controller.readiness().getStatusCode().value()).isEqualTo(503);
        verifyNoInteractions(jdbc);
    }
    @Test void reportsReadyOnlyWithDatabase() {
        when(availability.getReadinessState()).thenReturn(ReadinessState.ACCEPTING_TRAFFIC);
        when(jdbc.query(any(PreparedStatementCreator.class), any(ResultSetExtractor.class))).thenReturn(1);
        assertThat(controller.readiness().getBody()).containsEntry("status", "UP");
        when(jdbc.query(any(PreparedStatementCreator.class), any(ResultSetExtractor.class)))
            .thenThrow(new DataAccessResourceFailureException("unavailable"));
        assertThat(controller.readiness().getStatusCode().value()).isEqualTo(503);
    }
}

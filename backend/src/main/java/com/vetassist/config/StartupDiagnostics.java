package com.vetassist.config;

import java.util.Comparator;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.metrics.buffering.BufferingApplicationStartup;
import org.springframework.boot.context.metrics.buffering.StartupTimeline;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class StartupDiagnostics {
    @EventListener(ApplicationReadyEvent.class)
    public void report(ApplicationReadyEvent event) {
        if (!(event.getApplicationContext().getApplicationStartup() instanceof BufferingApplicationStartup startup)) return;
        var log = LoggerFactory.getLogger(StartupDiagnostics.class);
        var steps = startup.drainBufferedTimeline().getEvents();
        log.info("startup_profile steps={}", steps.size());
        steps.stream().sorted(Comparator.comparing(StartupTimeline.TimelineEvent::getDuration).reversed())
            .limit(12).forEach(e -> log.info("startup_step name={} duration_ms={}",
                e.getStartupStep().getName(), e.getDuration().toMillis()));
    }
}

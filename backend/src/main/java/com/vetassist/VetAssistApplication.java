package com.vetassist;

import java.util.Comparator;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.metrics.buffering.BufferingApplicationStartup;
import org.springframework.context.ApplicationListener;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class VetAssistApplication {
    public static void main(String[] args) {
        var startup = new BufferingApplicationStartup(2048);
        var app = new SpringApplication(VetAssistApplication.class);
        app.setApplicationStartup(startup);
        app.addListeners(new ApplicationListener<ApplicationReadyEvent>() {
          @Override public void onApplicationEvent(ApplicationReadyEvent event) {
            var log = LoggerFactory.getLogger(VetAssistApplication.class);
            startup.getBufferedTimeline().getEvents().stream()
                .sorted(Comparator.comparing((org.springframework.boot.context.metrics.buffering.StartupTimeline.TimelineEvent e) -> e.getDuration()).reversed())
                .limit(12).forEach(e -> log.info("startup_step name={} duration_ms={}",
                    e.getStartupStep().getName(), e.getDuration().toMillis()));
            startup.drainBufferedTimeline();
          }
        });
        app.run(args);
    }
}

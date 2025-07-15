package com.policyforge.audit;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.policyforge.audit.model.AuditEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Asynchronous audit logger that writes structured JSON logs.
 */
@Component
public class AuditLogger {

    private static final Logger log = LoggerFactory.getLogger("com.policyforge.audit");
    private static final Logger auditLog = LoggerFactory.getLogger("audit");

    private final ObjectMapper objectMapper;
    private final BlockingQueue<AuditEvent> eventQueue;

    public AuditLogger() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
        this.objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        this.eventQueue = new LinkedBlockingQueue<>(10000);
    }

    @PostConstruct
    public void init() {
        // Start background processor
        Thread processor = new Thread(this::processQueue);
        processor.setName("audit-logger-processor");
        processor.setDaemon(true);
        processor.start();
    }

    /**
     * Logs an audit event asynchronously.
     */
    public void log(AuditEvent event) {
        boolean offered = eventQueue.offer(event);
        if (!offered) {
            auditLog.warn("Audit event queue is full, dropping event: subject={}", event.subjectId());
        }
    }

    private void processQueue() {
        while (true) {
            try {
                AuditEvent event = eventQueue.take();
                logEvent(event);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                auditLog.error("Error processing audit event", e);
            }
        }
    }

    private void logEvent(AuditEvent event) {
        try {
            String json = objectMapper.writeValueAsString(event);
            auditLog.info(json);
        } catch (JsonProcessingException e) {
            auditLog.error("Failed to serialize audit event", e);
        }
    }
}

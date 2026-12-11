package com.example.Scam_detector.dashboard;

import com.example.Scam_detector.dto.AnalysisStatusResponse;
import com.example.Scam_detector.model.SuspiciousMessage;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class AnalysisStreamService {

    private final Map<String, List<SseEmitter>> emittersByMessageId = new ConcurrentHashMap<>();

    public SseEmitter subscribe(String messageId, AnalysisStatusResponse currentStatus) {
        SseEmitter emitter = new SseEmitter(60_000L);

        // If already finished (e.g. SHA-256 cache hit), send immediately and close
        if (isTerminal(currentStatus.status())) {
            sendAndComplete(emitter, currentStatus);
            return emitter;
        }

        List<SseEmitter> emitters = emittersByMessageId
                .computeIfAbsent(messageId, k -> new CopyOnWriteArrayList<>());
        emitters.add(emitter);

        // Always clean up finished/timed-out emitters to prevent memory leaks
        Runnable cleanup = () -> removeEmitter(messageId, emitter);
        emitter.onCompletion(cleanup);
        emitter.onTimeout(cleanup);
        emitter.onError(ex -> cleanup.run());

        try {
            emitter.send(SseEmitter.event().name("status").data(currentStatus));
        } catch (IOException e) {
            cleanup.run();
        }
        return emitter;
    }

    public void publishUpdate(AnalysisStatusResponse update) {
        List<SseEmitter> emitters = emittersByMessageId.get(update.messageId());
        if (emitters == null || emitters.isEmpty()) return;

        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("status").data(update));
                if (isTerminal(update.status())) {
                    emitter.complete();
                    removeEmitter(update.messageId(), emitter);
                }
            } catch (IOException e) {
                removeEmitter(update.messageId(), emitter);
            }
        }
    }

    private void sendAndComplete(SseEmitter emitter, AnalysisStatusResponse status) {
        try {
            emitter.send(SseEmitter.event().name("status").data(status));
            emitter.complete();
        } catch (IOException e) {
            emitter.completeWithError(e);
        }
    }

    private boolean isTerminal(SuspiciousMessage.Status status) {
        return status == SuspiciousMessage.Status.COMPLETED
                || status == SuspiciousMessage.Status.FAILED;
    }

    private void removeEmitter(String messageId, SseEmitter emitter) {
        List<SseEmitter> emitters = emittersByMessageId.get(messageId);
        if (emitters != null) {
            emitters.remove(emitter);
            if (emitters.isEmpty()) {
                emittersByMessageId.remove(messageId, emitters);
            }
        }
    }
}
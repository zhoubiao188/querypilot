package com.querypilot.controller;

import com.querypilot.agent.Text2SqlAgent;
import com.querypilot.audit.AuditRepository;
import com.querypilot.config.AppProperties;
import com.querypilot.config.SampleQuestions;
import com.querypilot.dto.AgentOutcome;
import com.querypilot.dto.AskEvent;
import com.querypilot.dto.AskRequest;
import com.querypilot.dto.AuditEntry;
import com.querypilot.dto.SampleQuestion;
import com.querypilot.dto.SchemaCatalog;
import com.querypilot.schema.SchemaService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AskController {

    private final Text2SqlAgent agent;
    private final SchemaService schemaService;
    private final AuditRepository auditRepository;
    private final AppProperties properties;
    private final String model;

    public AskController(Text2SqlAgent agent,
                         SchemaService schemaService,
                         AuditRepository auditRepository,
                         AppProperties properties,
                         @Value("${spring.ai.openai.chat.options.model:unknown}") String model) {
        this.agent = agent;
        this.schemaService = schemaService;
        this.auditRepository = auditRepository;
        this.properties = properties;
        this.model = model;
    }

    /**
     * 流式问数。事件协议见 {@link AskEvent}：
     * meta / step / sql / guard / rows / insight / error / done。
     */
    @PostMapping(value = "/ask/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<AskEvent>> stream(@Valid @RequestBody AskRequest request,
                                                  ServerHttpResponse response) {
        response.getHeaders().set(HttpHeaders.CACHE_CONTROL, "no-cache, no-transform");
        response.getHeaders().set("X-Accel-Buffering", "no");

        return Flux.<AskEvent>create(sink -> {
                    Schedulers.boundedElastic().schedule(() -> {
                        try {
                            agent.run(request.question(), sink::next);
                        } catch (Exception ex) {
                            sink.next(AskEvent.error(null, "Agent 执行异常：" + ex.getMessage()));
                        } finally {
                            sink.complete();
                        }
                    });
                })
                .map(event -> ServerSentEvent.<AskEvent>builder(event)
                        .event(event.type())
                        .build());
    }

    /**
     * 非流式接口，方便 curl 或服务端集成。
     */
    @PostMapping("/ask")
    public Mono<AgentOutcome> ask(@Valid @RequestBody AskRequest request) {
        return Mono.fromCallable(() -> agent.run(request.question(), event -> {
                }))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/samples")
    public Mono<List<SampleQuestion>> samples() {
        return Mono.just(SampleQuestions.ALL);
    }

    @GetMapping("/schema")
    public Mono<SchemaCatalog> schema() {
        return Mono.fromCallable(schemaService::catalog).subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/audit")
    public Mono<List<AuditEntry>> audit(@RequestParam(defaultValue = "20") int limit) {
        return Mono.fromCallable(() -> auditRepository.recent(limit))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/health")
    public Mono<Map<String, Object>> health() {
        return Mono.just(Map.of(
                "status", "UP",
                "mode", properties.isDemoMode() ? "demo" : "live",
                "model", properties.isDemoMode() ? "demo-script" : model,
                "maxRows", properties.getMaxRows(),
                "queryTimeoutSeconds", properties.getQueryTimeoutSeconds()));
    }
}

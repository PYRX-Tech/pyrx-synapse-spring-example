package tech.pyrx.examples.spring;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import tech.pyrx.synapse.SynapseClient;
import tech.pyrx.synapse.SynapseConfig;
import tech.pyrx.synapse.errors.SynapseError;
import tech.pyrx.synapse.model.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class SynapseController {

    private final SynapseClient client;

    public SynapseController() {
        String baseUrl = System.getenv("SYNAPSE_API_URL");
        if (baseUrl == null) baseUrl = "https://synapse-api.pyrx.tech";

        this.client = new SynapseClient(new SynapseConfig()
            .apiKey(System.getenv("SYNAPSE_API_KEY"))
            .workspaceId(System.getenv("SYNAPSE_WORKSPACE_ID"))
            .baseUrl(baseUrl)
        );
    }

    // ── Core ──

    @PostMapping("/track")
    public Object track(@RequestBody Map<String, Object> body) {
        return client.track(TrackParams.builder()
            .externalId((String) body.get("userId"))
            .eventName((String) body.get("event"))
            .attributes(castMap(body.get("attributes")))
            .build()
        );
    }

    @SuppressWarnings("unchecked")
    @PostMapping("/track/batch")
    public Object trackBatch(@RequestBody Map<String, Object> body) {
        List<Map<String, Object>> events = (List<Map<String, Object>>) body.get("events");
        List<TrackParams> params = events.stream().map(e -> TrackParams.builder()
            .externalId((String) e.get("externalId"))
            .eventName((String) e.get("eventName"))
            .attributes(castMap(e.get("attributes")))
            .build()
        ).collect(Collectors.toList());

        return client.trackBatch(new TrackBatchParams(params));
    }

    @PostMapping("/identify")
    public Object identify(@RequestBody Map<String, Object> body) {
        return client.identify(IdentifyParams.builder()
            .externalId((String) body.get("userId"))
            .email((String) body.get("email"))
            .properties(castMap(body.get("properties")))
            .build()
        );
    }

    @SuppressWarnings("unchecked")
    @PostMapping("/identify/batch")
    public Object identifyBatch(@RequestBody Map<String, Object> body) {
        List<Map<String, Object>> contacts = (List<Map<String, Object>>) body.get("contacts");
        List<IdentifyParams> params = contacts.stream().map(c -> IdentifyParams.builder()
            .externalId((String) c.get("externalId"))
            .email((String) c.get("email"))
            .properties(castMap(c.get("properties")))
            .build()
        ).collect(Collectors.toList());

        return client.identifyBatch(new IdentifyBatchParams(params));
    }

    @PostMapping("/send")
    public Object send(@RequestBody Map<String, Object> body) {
        return client.send(SendParams.builder()
            .templateSlug((String) body.get("templateSlug"))
            .to(snakeKeys(castMap(body.get("to"))))
            .attributes(castMap(body.get("attributes")))
            .build()
        );
    }

    // ── Contacts ──

    @GetMapping("/contacts")
    public Object listContacts(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {
        return client.contacts.list(ContactListParams.builder().page(page).perPage(limit).build());
    }

    @GetMapping("/contacts/{id}")
    public Object getContact(@PathVariable String id) {
        return client.contacts.get(id);
    }

    @PutMapping("/contacts/{externalId}")
    public Object updateContact(@PathVariable String externalId, @RequestBody Map<String, Object> body) {
        return client.contacts.update(externalId, ContactUpdateParams.builder()
            .properties(castMap(body.get("properties")))
            .build()
        );
    }

    @DeleteMapping("/contacts/{externalId}")
    public Object deleteContact(@PathVariable String externalId) {
        client.contacts.delete(externalId);
        return Map.of("success", true);
    }

    // ── Templates ──

    @GetMapping("/templates")
    public Object listTemplates() {
        return client.templates.list();
    }

    @PostMapping("/templates")
    public Object createTemplate(@RequestBody Map<String, Object> body) {
        return client.templates.create(TemplateCreateParams.builder()
            .slug((String) body.get("slug"))
            .name((String) body.get("name"))
            .subject((String) body.get("subject"))
            .bodyHtml((String) body.get("body_html"))
            .senderName((String) body.get("sender_name"))
            .fromEmail((String) body.get("from_email"))
            .build()
        );
    }

    @GetMapping("/templates/{slug}")
    public Object getTemplate(@PathVariable String slug) {
        return client.templates.get(slug);
    }

    @PutMapping("/templates/{slug}")
    public Object updateTemplate(@PathVariable String slug, @RequestBody Map<String, Object> body) {
        TemplateUpdateParams.Builder builder = TemplateUpdateParams.builder();
        if (body.containsKey("subject")) builder.subject((String) body.get("subject"));
        if (body.containsKey("name")) builder.name((String) body.get("name"));
        if (body.containsKey("body_html")) builder.bodyHtml((String) body.get("body_html"));
        if (body.containsKey("sender_name")) builder.senderName((String) body.get("sender_name"));
        if (body.containsKey("from_email")) builder.fromEmail((String) body.get("from_email"));
        return client.templates.update(slug, builder.build());
    }

    @DeleteMapping("/templates/{slug}")
    public Object deleteTemplate(@PathVariable String slug) {
        client.templates.delete(slug);
        return Map.of("success", true);
    }

    @PostMapping("/templates/{slug}/preview")
    public Object previewTemplate(@PathVariable String slug, @RequestBody Map<String, Object> body) {
        return client.templates.preview(slug, TemplatePreviewParams.builder()
            .contact(castMap(body.get("contact")))
            .build()
        );
    }

    // ── Error Handling ──

    @ExceptionHandler(SynapseError.class)
    public ResponseEntity<Map<String, Object>> handleSynapseError(SynapseError e) {
        return ResponseEntity.status(e.getStatus())
            .body(Map.of("error", e.getMessage(), "status", e.getStatus()));
    }

    // ── Helpers ──

    @SuppressWarnings("unchecked")
    private Map<String, Object> castMap(Object obj) {
        if (obj == null) return Map.of();
        return (Map<String, Object>) obj;
    }

    private Map<String, Object> snakeKeys(Map<String, Object> m) {
        if (m == null) return Map.of();
        Map<String, Object> out = new HashMap<>();
        for (Map.Entry<String, Object> entry : m.entrySet()) {
            StringBuilder snake = new StringBuilder();
            for (int i = 0; i < entry.getKey().length(); i++) {
                char c = entry.getKey().charAt(i);
                if (c >= 'A' && c <= 'Z') {
                    if (i > 0) snake.append('_');
                    snake.append((char) (c + 32));
                } else {
                    snake.append(c);
                }
            }
            out.put(snake.toString(), entry.getValue());
        }
        return out;
    }
}

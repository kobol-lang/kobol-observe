package org.kobol_lang.observe;

import java.time.Instant;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

/**
 * Immutable audit record for one security-relevant action.
 *
 * <p>Attributes are immutable copies in key order. An attribute key that names
 * a password, token, cookie, credential, or authorization value is rejected so
 * the audit trail cannot become the leak it is meant to prevent.
 */
public final class AuditEvent {
    private final String action;
    private final String actor;
    private final AuditOutcome outcome;
    private final Instant occurredAt;
    private final CorrelationId correlationId;
    private final Map<String, String> attributes;

    private AuditEvent(
        String action,
        String actor,
        AuditOutcome outcome,
        Instant occurredAt,
        CorrelationId correlationId,
        Map<String, String> attributes
    ) {
        this.action = Observe.text(action, "Audit action");
        this.actor = Observe.text(actor, "Audit actor");
        this.outcome = Observe.nonNull(outcome, "Audit outcome");
        this.occurredAt = Observe.nonNull(occurredAt, "Audit time");
        this.correlationId = correlationId;
        this.attributes = Collections.unmodifiableMap(new TreeMap<String, String>(attributes));
    }

    /** Creates an event at the current instant with no attributes. */
    public static AuditEvent of(String action, String actor, AuditOutcome outcome) {
        return new AuditEvent(
            action,
            actor,
            outcome,
            Instant.now(),
            null,
            Collections.<String, String>emptyMap()
        );
    }

    public static Builder builder(String action, String actor, AuditOutcome outcome) {
        return new Builder(action, actor, outcome);
    }

    public AuditEvent at(Instant occurredAt) {
        return new AuditEvent(
            action,
            actor,
            outcome,
            occurredAt,
            correlationId,
            attributes
        );
    }

    public AuditEvent withCorrelation(CorrelationId id) {
        return new AuditEvent(action, actor, outcome, occurredAt, id, attributes);
    }

    public AuditEvent withAttribute(String key, String value) {
        TreeMap<String, String> copy = new TreeMap<String, String>(attributes);
        copy.put(Observe.safeKey(key, "Attribute name"), Observe.text(value, "Attribute value"));
        return new AuditEvent(action, actor, outcome, occurredAt, correlationId, copy);
    }

    public String action() {
        return action;
    }

    public String actor() {
        return actor;
    }

    public AuditOutcome outcome() {
        return outcome;
    }

    public Instant occurredAt() {
        return occurredAt;
    }

    /** Correlation id, or {@code null} when the action was not correlated. */
    public CorrelationId correlationId() {
        return correlationId;
    }

    /** Attributes in key order. */
    public Map<String, String> attributes() {
        return attributes;
    }

    /** Fluent constructor for an audit event. */
    public static final class Builder {
        private final String action;
        private final String actor;
        private final AuditOutcome outcome;
        private Instant occurredAt = Instant.now();
        private CorrelationId correlationId;
        private final Map<String, String> attributes = new TreeMap<String, String>();

        private Builder(String action, String actor, AuditOutcome outcome) {
            this.action = Observe.text(action, "Audit action");
            this.actor = Observe.text(actor, "Audit actor");
            this.outcome = Observe.nonNull(outcome, "Audit outcome");
        }

        public Builder at(Instant occurredAt) {
            this.occurredAt = Observe.nonNull(occurredAt, "Audit time");
            return this;
        }

        public Builder withCorrelation(CorrelationId id) {
            this.correlationId = id;
            return this;
        }

        public Builder withAttribute(String key, String value) {
            attributes.put(
                Observe.safeKey(key, "Attribute name"),
                Observe.text(value, "Attribute value")
            );
            return this;
        }

        public AuditEvent build() {
            return new AuditEvent(action, actor, outcome, occurredAt, correlationId, attributes);
        }
    }
}

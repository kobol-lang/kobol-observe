package org.kobol_lang.observe;

/** Typed observe failure with a stable code and one remediation hint. */
public final class ObserveException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    private final String code;
    private final ObserveErrorCategory category;
    private final String remediation;

    public ObserveException(
        String code,
        ObserveErrorCategory category,
        String message,
        String remediation,
        Throwable cause
    ) {
        super(Observe.text(message, "Message"), cause);
        this.code = Observe.text(code, "Code");
        this.category = Observe.nonNull(category, "Category");
        this.remediation = Observe.text(remediation, "Remediation");
    }

    public static ObserveException of(
        String code,
        ObserveErrorCategory category,
        String message,
        String remediation
    ) {
        return new ObserveException(code, category, message, remediation, null);
    }

    public static ObserveException of(
        String code,
        ObserveErrorCategory category,
        String message,
        String remediation,
        Throwable cause
    ) {
        return new ObserveException(code, category, message, remediation, cause);
    }

    public String getCode() {
        return code;
    }

    public ObserveErrorCategory getCategory() {
        return category;
    }

    public String getRemediation() {
        return remediation;
    }
}

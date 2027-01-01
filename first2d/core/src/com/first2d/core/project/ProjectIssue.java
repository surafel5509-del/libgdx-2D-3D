/*******************************************************************************
 * FIRST2D — a single validation finding.
 ******************************************************************************/
package com.first2d.core.project;

/**
 * Immutable validation finding. {@link Severity#ERROR} means FIRST2D refuses to
 * continue the operation; {@link Severity#WARNING} means it continues but the
 * user is told exactly what is wrong.
 */
public final class ProjectIssue {

	public enum Severity {
		ERROR,
		WARNING
	}

	private final Severity severity;
	private final String code;
	private final String field;
	private final String message;

	public ProjectIssue(Severity severity, String code, String field, String message) {
		if (severity == null || code == null || message == null) {
			throw new IllegalArgumentException("severity, code and message are required");
		}
		this.severity = severity;
		this.code = code;
		this.field = field == null ? "" : field;
		this.message = message;
	}

	public static ProjectIssue error(String code, String field, String message) {
		return new ProjectIssue(Severity.ERROR, code, field, message);
	}

	public static ProjectIssue warning(String code, String field, String message) {
		return new ProjectIssue(Severity.WARNING, code, field, message);
	}

	public Severity severity() {
		return severity;
	}

	/** Stable machine-readable code, e.g. {@code "name.invalid"} — never shown raw to users. */
	public String code() {
		return code;
	}

	/** Model field the finding relates to, or empty. */
	public String field() {
		return field;
	}

	public String message() {
		return message;
	}

	public boolean isError() {
		return severity == Severity.ERROR;
	}

	@Override
	public String toString() {
		return severity + " " + code + (field.length() > 0 ? " (" + field + ")" : "") + ": " + message;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof ProjectIssue)) {
			return false;
		}
		ProjectIssue other = (ProjectIssue)o;
		return severity == other.severity && code.equals(other.code) && field.equals(other.field)
				&& message.equals(other.message);
	}

	@Override
	public int hashCode() {
		int result = severity.hashCode();
		result = 31 * result + code.hashCode();
		result = 31 * result + field.hashCode();
		result = 31 * result + message.hashCode();
		return result;
	}
}

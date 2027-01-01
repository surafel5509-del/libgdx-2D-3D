/*******************************************************************************
 * FIRST2D — project operation failure.
 ******************************************************************************/

package com.first2d.core.project;

import java.util.Collections;
import java.util.List;

/** Thrown when a project operation cannot proceed. Carries the user-presentable {@link ProjectIssue}s; the UI renders them
 * instead of a stack trace. */
public class ProjectException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	private final List<ProjectIssue> issues;

	public ProjectException (String message) {
		super(message);
		this.issues = Collections.emptyList();
	}

	public ProjectException (String message, Throwable cause) {
		super(message, cause);
		this.issues = Collections.emptyList();
	}

	public ProjectException (List<ProjectIssue> issues) {
		super(summarise(issues));
		this.issues = issues == null ? Collections.<ProjectIssue> emptyList() : issues;
	}

	public ProjectException (List<ProjectIssue> issues, Throwable cause) {
		super(summarise(issues), cause);
		this.issues = issues == null ? Collections.<ProjectIssue> emptyList() : issues;
	}

	public List<ProjectIssue> issues () {
		return issues;
	}

	public boolean hasErrors () {
		for (ProjectIssue issue : issues) {
			if (issue.isError()) {
				return true;
			}
		}
		return false;
	}

	private static String summarise (List<ProjectIssue> issues) {
		if (issues == null || issues.isEmpty()) {
			return "Project operation failed";
		}
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < issues.size(); i++) {
			if (i > 0) {
				sb.append("; ");
			}
			sb.append(issues.get(i).message());
		}
		return sb.toString();
	}
}


package com.first2d.core;

import java.io.File;

import com.first2d.core.project.ProjectSettings;
import com.first2d.core.project.ProjectType;

/** Public bridge for tests in subpackages; keeps template lookup in one place. */
public final class TestSupportAccess {

	private TestSupportAccess () {
	}

	public static File templates () {
		return TestSupport.templates();
	}

	public static ProjectSettings settings (String name, ProjectType type) {
		return TestSupport.settings(name, type);
	}
}

package com.first2d.core;

import java.io.File;

import com.first2d.core.project.ProjectSettings;
import com.first2d.core.project.ProjectType;

final class TestSupport {

	private TestSupport() {
	}

	static File templates() {
		String[] candidates = { "resources/templates", "first2d/core/resources/templates",
				"../first2d/core/resources/templates", "../../first2d/core/resources/templates" };
		for (String candidate : candidates) {
			File file = new File(candidate);
			if (new File(file, "2d/MainGame.java").exists() || new File(file, "2d").isDirectory()) {
				return file.getAbsoluteFile();
			}
		}
		throw new IllegalStateException("Could not locate FIRST2D template resources");
	}

	static ProjectSettings settings(String name, ProjectType type) {
		return new ProjectSettings().name(name).packageName("com.example." + name.toLowerCase().replace(' ', '_'))
				.type(type).width(1280).height(720);
	}
}

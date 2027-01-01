
package com.first2d.app;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.first2d.core.project.TemplateSource;

/** Reads the same template index and resources from the APK's assets. */
public final class AndroidTemplateSource implements TemplateSource {

	private final android.content.res.AssetManager assets;

	public AndroidTemplateSource (android.content.res.AssetManager assets) {
		if (assets == null) {
			throw new IllegalArgumentException("assets is required");
		}
		this.assets = assets;
	}

	@Override
	public InputStream open (String resourcePath) throws IOException {
		try {
			return assets.open("templates/" + resourcePath);
		} catch (IOException original) {
			// Gradle's copy defaults exclude .gitignore even when aapt's dotfile
			// filter is disabled. Use the packaged non-hidden alias in that case;
			// ProjectCreator still writes the logical .gitignore destination.
			if (resourcePath == null || !resourcePath.endsWith("/.gitignore")) {
				throw original;
			}
			String alias = resourcePath.substring(0, resourcePath.length() - ".gitignore".length())
				+ "gitignore.template";
			return assets.open("templates/" + alias);
		}
	}

	@Override
	public List<String> list (String dirPath) throws IOException {
		String directory = dirPath == null ? "" : dirPath;
		InputStream in = assets.open("templates/index");
		List<String> result = new ArrayList<String>();
		try {
			BufferedReader reader = new BufferedReader(new InputStreamReader(in, "UTF-8"));
			String line;
			while ((line = reader.readLine()) != null) {
				line = line.trim();
				if (line.length() == 0 || line.startsWith("#") || line.equals("index")) {
					continue;
				}
				if (directory.length() == 0 || line.startsWith(directory + "/")) {
					result.add(line);
				}
			}
		} finally {
			in.close();
		}
		Collections.sort(result);
		return result;
	}

	@Override
	public String describe () {
		return "APK assets/templates";
	}
}

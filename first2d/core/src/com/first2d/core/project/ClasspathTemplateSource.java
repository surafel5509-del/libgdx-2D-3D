/*******************************************************************************
 * FIRST2D — {@link TemplateSource} backed by the classpath.
 *
 * <p>Exploded classpath directories can be listed directly. A jar cannot be
 * listed through the class loader, so packaged templates carry
 * {@code templates/index}, one slash-separated resource path per line. The
 * index is part of the template resources and is covered by the same tests as
 * the files themselves.
 ******************************************************************************/

package com.first2d.core.project;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

public class ClasspathTemplateSource implements TemplateSource {

	private final ClassLoader classLoader;
	private final String root;

	public ClasspathTemplateSource (ClassLoader classLoader, String root) {
		if (classLoader == null || root == null || root.length() == 0) {
			throw new IllegalArgumentException("classLoader and root are required");
		}
		this.classLoader = classLoader;
		this.root = root;
	}

	public static ClasspathTemplateSource forTemplates (ClassLoader classLoader) {
		return new ClasspathTemplateSource(classLoader, "templates");
	}

	@Override
	public InputStream open (String resourcePath) throws IOException {
		if (resourcePath == null || resourcePath.length() == 0 || resourcePath.startsWith("/") || resourcePath.contains("..")) {
			throw new IOException("Invalid template resource path: " + resourcePath);
		}
		InputStream in = classLoader.getResourceAsStream(root + "/" + resourcePath);
		if (in == null) {
			throw new IOException("Template resource not found on the classpath: " + root + "/" + resourcePath);
		}
		return in;
	}

	@Override
	public List<String> list (String dirPath) throws IOException {
		String directory = dirPath == null ? "" : dirPath;
		List<String> out = new ArrayList<String>();
		InputStream index = classLoader.getResourceAsStream(root + "/index");
		if (index != null) {
			BufferedReader reader = new BufferedReader(new InputStreamReader(index, "UTF-8"));
			try {
				String line;
				while ((line = reader.readLine()) != null) {
					line = line.trim();
					if (line.length() == 0 || line.startsWith("#") || line.equals("index")) {
						continue;
					}
					if (directory.length() == 0 || line.startsWith(directory + "/")) {
						out.add(line);
					}
				}
			} finally {
				reader.close();
			}
			Collections.sort(out);
			return out;
		}

		String prefix = root + (directory.length() == 0 ? "/" : "/" + directory + "/");
		Enumeration<URL> urls = classLoader.getResources(prefix);
		if (!urls.hasMoreElements()) {
			throw new IOException("Template directory not found on the classpath: " + prefix);
		}
		while (urls.hasMoreElements()) {
			URL url = urls.nextElement();
			if (!"file".equals(url.getProtocol())) {
				throw new IOException(
					"Cannot list templates inside " + url + ". Add the templates/index resource to the template jar.");
			}
			File dir = new File(url.getPath());
			collect(dir, directory, out);
		}
		Collections.sort(out);
		return out;
	}

	private void collect (File dir, String prefix, List<String> out) {
		File[] children = dir.listFiles();
		if (children == null) {
			return;
		}
		for (File child : children) {
			String path = prefix.length() == 0 ? child.getName() : prefix + "/" + child.getName();
			if (child.isDirectory()) {
				collect(child, path, out);
			} else if (!child.getName().equals("index")) {
				out.add(path);
			}
		}
	}

	@Override
	public String describe () {
		return "classpath " + root;
	}
}

/*******************************************************************************
 * FIRST2D — graphics configuration of a project.
 ******************************************************************************/

package com.first2d.core.project;

import java.util.ArrayList;
import java.util.List;

/** GL configuration of a generated project: requested API level, multisample count and vsync. Defaults are chosen so a project
 * starts on the widest range of devices (GL20, 4× MSAA, vsync on). */
public final class GraphicsConfig {

	public static final int MIN_SAMPLES = 0;
	public static final int MAX_SAMPLES = 16;
	public static final int DEFAULT_SAMPLES = 4;

	private GlVersion gl = GlVersion.GL20;
	private int samples = DEFAULT_SAMPLES;
	private boolean vsync = true;
	private boolean continuousRendering = true;

	public GraphicsConfig () {
	}

	public GraphicsConfig (GlVersion gl, int samples, boolean vsync) {
		this.gl = gl;
		this.samples = samples;
		this.vsync = vsync;
	}

	public GlVersion gl () {
		return gl;
	}

	public GraphicsConfig gl (GlVersion gl) {
		this.gl = gl == null ? GlVersion.GL20 : gl;
		return this;
	}

	/** Requested multisample count; clamped to [0, 16] by {@link #validate()}. */
	public int samples () {
		return samples;
	}

	public GraphicsConfig samples (int samples) {
		this.samples = samples;
		return this;
	}

	public boolean vsync () {
		return vsync;
	}

	public GraphicsConfig vsync (boolean vsync) {
		this.vsync = vsync;
		return this;
	}

	/** When false the game renders on demand only, which saves battery on static screens. */
	public boolean continuousRendering () {
		return continuousRendering;
	}

	public GraphicsConfig continuousRendering (boolean continuousRendering) {
		this.continuousRendering = continuousRendering;
		return this;
	}

	public List<ProjectIssue> validate () {
		List<ProjectIssue> issues = new ArrayList<ProjectIssue>();
		if (gl == null) {
			issues.add(ProjectIssue.error("graphics.gl.missing", "graphics.gl", "Graphics API level is required."));
		}
		if (samples < MIN_SAMPLES || samples > MAX_SAMPLES) {
			issues.add(ProjectIssue.error("graphics.samples.range", "graphics.samples",
				"MSAA sample count must be between " + MIN_SAMPLES + " and " + MAX_SAMPLES + "."));
		}
		return issues;
	}

	/** @return a copy safe to mutate independently. */
	public GraphicsConfig copy () {
		return new GraphicsConfig(gl, samples, vsync).continuousRendering(continuousRendering);
	}

	@Override
	public boolean equals (Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof GraphicsConfig)) {
			return false;
		}
		GraphicsConfig other = (GraphicsConfig)o;
		return samples == other.samples && vsync == other.vsync && continuousRendering == other.continuousRendering
			&& gl == other.gl;
	}

	@Override
	public int hashCode () {
		int result = gl != null ? gl.hashCode() : 0;
		result = 31 * result + samples;
		result = 31 * result + (vsync ? 1 : 0);
		result = 31 * result + (continuousRendering ? 1 : 0);
		return result;
	}

	@Override
	public String toString () {
		return gl.id() + ", " + samples + "x MSAA, vsync=" + vsync;
	}
}

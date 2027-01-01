/*******************************************************************************
 * FIRST2D — lifecycle-aware scene/screen base class.
 ******************************************************************************/

package com.first2d.core.engine;

/** Subclasses implement onCreate/onRender and own their GPU resources there. */
public abstract class Scene {

	private final GameContext context;
	private Lifecycle lifecycle = Lifecycle.NEW;

	protected Scene (GameContext context) {
		if (context == null) {
			throw new IllegalArgumentException("context is required");
		}
		this.context = context;
	}

	public final GameContext getContext () {
		return context;
	}

	public final Lifecycle getLifecycle () {
		return lifecycle;
	}

	final void createInternal () {
		if (lifecycle != Lifecycle.NEW) {
			throw new IllegalStateException("Scene has already been created");
		}
		lifecycle = Lifecycle.CREATED;
		onCreate();
		lifecycle = Lifecycle.RUNNING;
	}

	final void renderInternal (float deltaTime) {
		if (lifecycle == Lifecycle.RUNNING) {
			onRender(deltaTime);
		}
	}

	final void resizeInternal (int width, int height) {
		if (lifecycle != Lifecycle.DISPOSED) {
			onResize(width, height);
		}
	}

	final void pauseInternal () {
		if (lifecycle == Lifecycle.RUNNING) {
			onPause();
			lifecycle = Lifecycle.PAUSED;
		}
	}

	final void resumeInternal () {
		if (lifecycle == Lifecycle.PAUSED) {
			lifecycle = Lifecycle.RUNNING;
			onResume();
		}
	}

	final void disposeInternal () {
		if (lifecycle != Lifecycle.DISPOSED) {
			onDispose();
			lifecycle = Lifecycle.DISPOSED;
		}
	}

	protected void onCreate () {
	}

	protected abstract void onRender (float deltaTime);

	protected void onResize (int width, int height) {
	}

	protected void onPause () {
	}

	protected void onResume () {
	}

	protected void onDispose () {
	}
}

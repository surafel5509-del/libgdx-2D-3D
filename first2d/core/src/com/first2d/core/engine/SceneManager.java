/*******************************************************************************
 * FIRST2D — owns the active scene and its lifecycle.
 ******************************************************************************/

package com.first2d.core.engine;

/** Scene switching disposes the old scene before creating the new one. */
public final class SceneManager {

	private final GameContext context;
	private Scene current;

	public SceneManager (GameContext context) {
		if (context == null) {
			throw new IllegalArgumentException("context is required");
		}
		this.context = context;
	}

	public Scene getCurrent () {
		return current;
	}

	public GameContext getContext () {
		return context;
	}

	public void setScene (Scene scene) {
		if (scene == current) {
			return;
		}
		if (current != null) {
			current.disposeInternal();
		}
		current = scene;
		if (current != null) {
			current.createInternal();
		}
	}

	public void render (float deltaTime) {
		if (current != null) {
			current.renderInternal(deltaTime);
		}
	}

	public void resize (int width, int height) {
		if (current != null) {
			current.resizeInternal(width, height);
		}
	}

	public void pause () {
		if (current != null) {
			current.pauseInternal();
		}
	}

	public void resume () {
		if (current != null) {
			current.resumeInternal();
		}
	}

	public void dispose () {
		if (current != null) {
			current.disposeInternal();
			current = null;
		}
	}
}

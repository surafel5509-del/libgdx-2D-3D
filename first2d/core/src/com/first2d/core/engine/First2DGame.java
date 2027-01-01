/*******************************************************************************
 * FIRST2D — libGDX Game base with FIRST2D scene and asset ownership.
 ******************************************************************************/

package com.first2d.core.engine;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;

/** Subclasses implement {@link #createRootScene()}; all libGDX lifecycle events are forwarded to the active scene. GPU resources
 * must be created/disposed in the scene callbacks on the libGDX render thread. */
public abstract class First2DGame extends Game {

	private GameContext context;
	private SceneManager sceneManager;

	protected abstract Scene createRootScene ();

	@Override
	public final void create () {
		if (context != null) {
			throw new IllegalStateException("Game has already been created");
		}
		context = new GameContext(this);
		sceneManager = new SceneManager(context);
		context.setSceneManager(sceneManager);
		Scene root = createRootScene();
		if (root == null) {
			throw new IllegalStateException("createRootScene() returned null");
		}
		sceneManager.setScene(root);
	}

	@Override
	public final void render () {
		if (sceneManager != null) {
			sceneManager.render(Gdx.graphics.getDeltaTime());
		}
	}

	@Override
	public final void resize (int width, int height) {
		if (sceneManager != null) {
			sceneManager.resize(width, height);
		}
	}

	@Override
	public final void pause () {
		if (sceneManager != null) {
			sceneManager.pause();
		}
	}

	@Override
	public final void resume () {
		if (sceneManager != null) {
			sceneManager.resume();
		}
	}

	@Override
	public final void dispose () {
		if (sceneManager != null) {
			sceneManager.dispose();
		}
		if (context != null) {
			context.dispose();
			context = null;
			sceneManager = null;
		}
	}

	public final void setScene (Scene scene) {
		if (sceneManager == null) {
			throw new IllegalStateException("Game has not been created");
		}
		sceneManager.setScene(scene);
	}

	public final SceneManager getSceneManager () {
		return sceneManager;
	}

	public final GameContext getContext () {
		return context;
	}

	public final AssetManager getAssets () {
		return context == null ? null : context.getAssets();
	}
}

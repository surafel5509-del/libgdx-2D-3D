/*******************************************************************************
 * FIRST2D — services shared by scenes and components.
 ******************************************************************************/

package com.first2d.core.engine;

import com.badlogic.gdx.assets.AssetManager;

/** Context owned by one {@link First2DGame} instance. */
public final class GameContext {

	private final First2DGame game;
	private final AssetManager assets;
	private SceneManager sceneManager;

	GameContext (First2DGame game) {
		this.game = game;
		this.assets = new AssetManager();
	}

	public First2DGame getGame () {
		return game;
	}

	public AssetManager getAssets () {
		return assets;
	}

	public SceneManager getSceneManager () {
		return sceneManager;
	}

	void setSceneManager (SceneManager sceneManager) {
		this.sceneManager = sceneManager;
	}

	void dispose () {
		assets.dispose();
	}
}

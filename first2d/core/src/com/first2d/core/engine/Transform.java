/*******************************************************************************
 * FIRST2D — reusable 2D transform for code-created game objects.
 ******************************************************************************/

package com.first2d.core.engine;

import com.badlogic.gdx.math.Vector2;

/** Mutable transform following libGDX' allocation-conscious API style. */
public class Transform {

	private final Vector2 position = new Vector2();
	private final Vector2 scale = new Vector2(1f, 1f);
	private float rotation;

	public Vector2 getPosition () {
		return position;
	}

	public Transform setPosition (float x, float y) {
		position.set(x, y);
		return this;
	}

	public Transform setPosition (Vector2 position) {
		this.position.set(position);
		return this;
	}

	public Transform moveBy (float x, float y) {
		position.add(x, y);
		return this;
	}

	public float getRotation () {
		return rotation;
	}

	public Transform setRotation (float degrees) {
		rotation = degrees;
		return this;
	}

	public Transform rotateBy (float degrees) {
		rotation += degrees;
		return this;
	}

	public Vector2 getScale () {
		return scale;
	}

	public Transform setScale (float x, float y) {
		scale.set(x, y);
		return this;
	}

	public Transform setScale (float uniform) {
		return setScale(uniform, uniform);
	}
}

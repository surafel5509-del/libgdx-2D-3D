/*******************************************************************************
 * FIRST2D — attachable game-object behaviour.
 ******************************************************************************/

package com.first2d.core.engine;

/** A component is owned by exactly one {@link GameObject}. */
public abstract class Component {

	private GameObject owner;

	final void attach (GameObject owner) {
		if (this.owner != null) {
			throw new IllegalStateException("Component is already attached");
		}
		this.owner = owner;
		boolean attached = false;
		try {
			onAttach(owner);
			attached = true;
		} finally {
			// A failed callback must not leave the component owned by an object
			// which did not complete the attachment.
			if (!attached) {
				this.owner = null;
			}
		}
	}

	final void detach () {
		if (owner != null) {
			GameObject previous = owner;
			try {
				onDetach(previous);
			} finally {
				owner = null;
			}
		}
	}

	public GameObject getOwner () {
		return owner;
	}

	protected void onAttach (GameObject owner) {
	}

	protected void onDetach (GameObject owner) {
	}

	public void update (GameContext context, float deltaTime) {
	}

	public void dispose () {
	}
}

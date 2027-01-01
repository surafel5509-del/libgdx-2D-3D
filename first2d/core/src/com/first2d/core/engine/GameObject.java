/*******************************************************************************
 * FIRST2D — code-created game object with components.
 ******************************************************************************/

package com.first2d.core.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A lightweight object; rendering remains explicit in its components/scene. */
public class GameObject {

	private final String name;
	private final Transform transform = new Transform();
	private final List<Component> components = new ArrayList<Component>();
	private boolean active = true;
	private boolean visible = true;

	public GameObject (String name) {
		this.name = name == null ? "GameObject" : name;
	}

	public String getName () {
		return name;
	}

	public Transform getTransform () {
		return transform;
	}

	public boolean isActive () {
		return active;
	}

	public GameObject setActive (boolean active) {
		this.active = active;
		return this;
	}

	public boolean isVisible () {
		return visible;
	}

	public GameObject setVisible (boolean visible) {
		this.visible = visible;
		return this;
	}

	public <T extends Component> T addComponent (T component) {
		if (component == null) {
			throw new IllegalArgumentException("component is required");
		}
		if (components.contains(component) || component.getOwner() != null) {
			throw new IllegalArgumentException("Component is already attached to an object");
		}
		// Attach first: a component already owned by another object must not be
		// left in this object's component list after the exception.
		component.attach(this);
		components.add(component);
		return component;
	}

	public boolean removeComponent (Component component) {
		if (!components.remove(component)) {
			return false;
		}
		component.detach();
		return true;
	}

	public List<Component> getComponents () {
		return Collections.unmodifiableList(components);
	}

	public void update (GameContext context, float deltaTime) {
		if (!active) {
			return;
		}
		// Iterate over a copy so a component may safely attach/detach itself.
		for (Component component : new ArrayList<Component>(components)) {
			if (components.contains(component)) {
				component.update(context, deltaTime);
			}
		}
	}

	public void dispose () {
		for (Component component : new ArrayList<Component>(components)) {
			component.dispose();
			component.detach();
		}
		components.clear();
	}
}

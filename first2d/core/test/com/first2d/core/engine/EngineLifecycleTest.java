
package com.first2d.core.engine;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** Pure-Java lifecycle tests; no graphics context or native library is required. */
public class EngineLifecycleTest {

	private GameContext context;

	@Before
	public void setUp () {
		context = new GameContext(null);
	}

	@After
	public void tearDown () {
		context.dispose();
	}

	@Test
	public void sceneManagerDrivesLifecycleAndDisposesReplacedScenes () {
		SceneManager manager = new SceneManager(context);
		RecordingScene first = new RecordingScene(context);
		manager.setScene(first);
		assertEquals(Lifecycle.RUNNING, first.getLifecycle());
		assertEquals(1, first.creates);

		manager.render(0.5f);
		assertEquals(1, first.renders);
		manager.pause();
		assertEquals(Lifecycle.PAUSED, first.getLifecycle());
		manager.render(0.5f);
		assertEquals(1, first.renders);
		manager.resume();
		assertEquals(Lifecycle.RUNNING, first.getLifecycle());
		assertEquals(1, first.resumes);

		RecordingScene second = new RecordingScene(context);
		manager.setScene(second);
		assertEquals(Lifecycle.DISPOSED, first.getLifecycle());
		assertEquals(1, first.disposes);
		assertEquals(Lifecycle.RUNNING, second.getLifecycle());
		manager.dispose();
		assertEquals(Lifecycle.DISPOSED, second.getLifecycle());
		assertEquals(1, second.disposes);
		assertNull(manager.getCurrent());
		manager.dispose();
		assertEquals(1, second.disposes);
	}

	@Test
	public void componentOwnershipIsAtomicAndUpdatesRespectActiveState () {
		GameObject first = new GameObject("first");
		GameObject second = new GameObject("second");
		RecordingComponent component = new RecordingComponent();
		first.addComponent(component);
		assertSame(first, component.getOwner());

		try {
			second.addComponent(component);
			fail("A component cannot belong to two objects");
		} catch (IllegalArgumentException expected) {
			// Expected.
		}
		assertTrue(second.getComponents().isEmpty());
		assertSame(first, component.getOwner());

		first.update(context, 0.25f);
		assertEquals(1, component.updates);
		first.setActive(false);
		first.update(context, 0.25f);
		assertEquals(1, component.updates);
		assertTrue(first.removeComponent(component));
		assertNull(component.getOwner());
		assertEquals(1, component.detaches);
	}

	@Test
	public void failedAttachDoesNotLeavePartialOwnership () {
		GameObject object = new GameObject("object");
		Component failing = new Component() {
			@Override
			protected void onAttach (GameObject owner) {
				throw new IllegalStateException("attachment failed");
			}
		};
		try {
			object.addComponent(failing);
			fail("Expected attachment failure");
		} catch (IllegalStateException expected) {
			// Expected.
		}
		assertTrue(object.getComponents().isEmpty());
		assertNull(failing.getOwner());
	}

	@Test
	public void transformUsesMutablePositionScaleAndRotation () {
		Transform transform = new Transform();
		transform.setPosition(2f, 3f).moveBy(4f, -1f).rotateBy(45f).setScale(2f);
		assertEquals(6f, transform.getPosition().x, 0.0001f);
		assertEquals(2f, transform.getPosition().y, 0.0001f);
		assertEquals(45f, transform.getRotation(), 0.0001f);
		assertEquals(2f, transform.getScale().x, 0.0001f);
		assertEquals(2f, transform.getScale().y, 0.0001f);
	}

	private static final class RecordingScene extends Scene {
		int creates;
		int renders;
		int resumes;
		int disposes;

		RecordingScene (GameContext context) {
			super(context);
		}

		@Override
		protected void onCreate () {
			creates++;
		}

		@Override
		protected void onRender (float deltaTime) {
			renders++;
		}

		@Override
		protected void onResume () {
			resumes++;
		}

		@Override
		protected void onDispose () {
			disposes++;
		}
	}

	private static final class RecordingComponent extends Component {
		int updates;
		int detaches;

		@Override
		public void update (GameContext context, float deltaTime) {
			updates++;
		}

		@Override
		protected void onDetach (GameObject owner) {
			detaches++;
		}
	}
}

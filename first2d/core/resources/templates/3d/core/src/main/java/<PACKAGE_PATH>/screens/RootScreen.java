package <PACKAGE>.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Material;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.ScreenAdapter;

/** A real procedural 3D scene: box mesh, camera, material and directional light. */
public class RootScreen extends ScreenAdapter {
    private PerspectiveCamera camera;
    private ModelBatch batch;
    private Environment environment;
    private Model model;
    private ModelInstance instance;
    private float angle;

    @Override
    public void show() {
        camera = new PerspectiveCamera(67f, <WIDTH>, <HEIGHT>);
        camera.position.set(4f, 3f, 6f);
        camera.lookAt(0f, 0f, 0f);
        camera.near = 0.1f;
        camera.far = 300f;
        camera.update();

        batch = new ModelBatch();
        environment = new Environment();
        environment.set(ColorAttribute.createAmbientLight(0.25f, 0.25f, 0.3f, 1f));
        DirectionalLight light = new DirectionalLight();
        light.setColor(1f, 0.95f, 0.85f, 1f);
        light.setDirection(-1f, -1f, -1f);
        environment.add(light);

        Material material = new Material(ColorAttribute.createDiffuse(0.2f, 0.65f, 1f, 1f));
        ModelBuilder builder = new ModelBuilder();
        model = builder.createBox(2f, 2f, 2f, material,
                VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal);
        instance = new ModelInstance(model);

        Gdx.gl.glEnable(GL20.GL_DEPTH_TEST);
        Gdx.gl.glEnable(GL20.GL_CULL_FACE);
        Gdx.graphics.setVSync(<VSYNC>);
        Gdx.graphics.setContinuousRendering(<CONTINUOUS_RENDERING>);
    }

    @Override
    public void render(float deltaTime) {
        angle += 35f * deltaTime;
        instance.transform.idt().rotate(0f, 1f, 0f, angle);
        Gdx.gl.glClearColor(0.035f, 0.045f, 0.065f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        camera.update();
        batch.begin(camera);
        batch.render(instance, environment);
        batch.end();
    }

    @Override
    public void resize(int width, int height) {
        if (camera != null) {
            camera.viewportWidth = width;
            camera.viewportHeight = height;
            camera.update();
        }
    }

    @Override
    public void dispose() {
        if (batch != null) {
            batch.dispose();
            batch = null;
        }
        if (model != null) {
            model.dispose();
            model = null;
            instance = null;
        }
    }
}

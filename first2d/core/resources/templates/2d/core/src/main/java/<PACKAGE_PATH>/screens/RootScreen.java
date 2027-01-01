package <PACKAGE>.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;

/** A small, real 2D scene made only from code and a procedural texture. */
public class RootScreen extends ScreenAdapter {
    private OrthographicCamera camera;
    private ShapeRenderer shapes;
    private SpriteBatch batch;
    private Texture texture;
    private Pixmap pixmap;
    private float time;
    private float x = 120f;
    private float y = 120f;
    private boolean spin = true;

    @Override
    public void show() {
        camera = new OrthographicCamera();
        camera.setToOrtho(false, <WIDTH>, <HEIGHT>);
        shapes = new ShapeRenderer();
        batch = new SpriteBatch();

        pixmap = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
        pixmap.setColor(0.18f, 0.45f, 0.95f, 1f);
        pixmap.fill();
        pixmap.setColor(1f, 0.82f, 0.2f, 1f);
        pixmap.fillCircle(32, 32, 20);
        texture = new Texture(pixmap);
        pixmap.dispose();
        pixmap = null;

        Gdx.graphics.setVSync(<VSYNC>);
        Gdx.graphics.setContinuousRendering(<CONTINUOUS_RENDERING>);
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (keycode == Input.Keys.SPACE) {
                    spin = !spin;
                }
                Gdx.graphics.requestRendering();
                return false;
            }

            @Override
            public boolean touchDown(int screenX, int screenY, int pointer, int button) {
                Gdx.graphics.requestRendering();
                return false;
            }
        });
    }

    @Override
    public void render(float deltaTime) {
        time += deltaTime;
        float speed = 220f * deltaTime;
        if (Gdx.input.isKeyPressed(Input.Keys.LEFT)) {
            x -= speed;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT)) {
            x += speed;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.DOWN)) {
            y -= speed;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.UP)) {
            y += speed;
        }

        Gdx.gl.glClearColor(0.035f, 0.045f, 0.065f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        camera.update();
        shapes.setProjectionMatrix(camera.combined);
        batch.setProjectionMatrix(camera.combined);

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0.12f, 0.18f, 0.28f, 1f);
        shapes.rect(0f, 0f, <WIDTH>f, 70f);
        shapes.setColor(0.95f, 0.35f, 0.25f, 1f);
        shapes.circle(640f, 360f, 54f + (spin ? (float) Math.sin(time * 2.0) * 8f : 0f), 48);
        shapes.end();

        batch.begin();
        batch.draw(texture, x, y, 72f, 72f);
        batch.end();
    }

    @Override
    public void resize(int width, int height) {
        if (camera != null) {
            camera.setToOrtho(false, width, height);
            camera.update();
        }
    }

    @Override
    public void dispose() {
        if (batch != null) {
            batch.dispose();
            batch = null;
        }
        if (shapes != null) {
            shapes.dispose();
            shapes = null;
        }
        if (texture != null) {
            texture.dispose();
            texture = null;
        }
        if (pixmap != null) {
            pixmap.dispose();
            pixmap = null;
        }
    }
}

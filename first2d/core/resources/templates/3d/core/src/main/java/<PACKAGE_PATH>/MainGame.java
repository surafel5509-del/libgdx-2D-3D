package <PACKAGE>;

import com.badlogic.gdx.Game;
import <PACKAGE>.screens.RootScreen;

/** Application entry point for a procedural 3D FIRST2D scene. */
public class MainGame extends Game {
    @Override
    public void create() {
        setScreen(new RootScreen());
    }

    @Override
    public void dispose() {
        if (getScreen() != null) {
            getScreen().dispose();
        }
        super.dispose();
    }
}

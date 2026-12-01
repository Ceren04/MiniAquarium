package com.miniakvaryum.game.feature.games;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;

/**
 * Draws triangle strips ({@link StrokeStrip}) with a texture and one color, in the middle of a
 * scene2d draw. A {@code SpriteBatch} only draws rectangles, so {@link #begin} ends the batch, the
 * strips are drawn with a small shader of their own, and {@link #end} starts the batch again.
 *
 * <p>Owns GL resources: make one per screen and dispose it with the screen.
 */
final class StripRenderer implements Disposable {

    private static final String VERTEX_SHADER = """
            attribute vec4 a_position;
            attribute vec2 a_texCoord0;
            uniform mat4 u_projTrans;
            varying vec2 v_texCoord;
            void main() {
                v_texCoord = a_texCoord0;
                gl_Position = u_projTrans * a_position;
            }
            """;
    private static final String FRAGMENT_SHADER = """
            #ifdef GL_ES
            precision mediump float;
            #endif
            varying vec2 v_texCoord;
            uniform sampler2D u_texture;
            uniform vec4 u_color;
            void main() {
                gl_FragColor = u_color * texture2D(u_texture, v_texCoord);
            }
            """;

    private final ShaderProgram shader;
    private final Matrix4 matrix = new Matrix4();
    private Mesh mesh;
    private int capacity;
    private Batch pausedBatch;

    StripRenderer() {
        shader = new ShaderProgram(VERTEX_SHADER, FRAGMENT_SHADER);
        if (!shader.isCompiled()) {
            throw new IllegalStateException("The strip shader did not compile: " + shader.getLog());
        }
    }

    /**
     * Ends the batch and gets ready to draw strips whose coordinates start at (x, y) of the
     * batch's coordinates (an actor passes its own position).
     */
    void begin(Batch batch, float x, float y) {
        if (pausedBatch != null) {
            throw new IllegalStateException("begin() twice without end()");
        }
        batch.end();
        pausedBatch = batch;
        matrix.set(batch.getProjectionMatrix()).mul(batch.getTransformMatrix()).translate(x, y, 0f);
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shader.bind();
        shader.setUniformMatrix("u_projTrans", matrix);
        shader.setUniformi("u_texture", 0);
    }

    /** Draws one strip, its texture tinted with the color (straight, not premultiplied, alpha). */
    void draw(float[] strip, Texture texture, float r, float g, float b, float a) {
        if (pausedBatch == null) {
            throw new IllegalStateException("draw() outside begin() and end()");
        }
        int vertices = strip.length / StrokeStrip.FLOATS_PER_VERTEX;
        ensureCapacity(vertices);
        mesh.setVertices(strip);
        texture.bind(0);
        shader.setUniformf("u_color", r, g, b, a);
        mesh.render(shader, GL20.GL_TRIANGLE_STRIP, 0, vertices);
    }

    /** Starts the batch again; it binds its own shader and texture on its next draw. */
    void end() {
        if (pausedBatch == null) {
            throw new IllegalStateException("end() without begin()");
        }
        Gdx.gl.glDisable(GL20.GL_BLEND);
        pausedBatch.begin();
        pausedBatch = null;
    }

    private void ensureCapacity(int vertices) {
        if (mesh != null && capacity >= vertices) {
            return;
        }
        if (mesh != null) {
            mesh.dispose();
        }
        capacity = vertices;
        mesh = new Mesh(false, vertices, 0,
                new VertexAttribute(Usage.Position, 2, ShaderProgram.POSITION_ATTRIBUTE),
                new VertexAttribute(Usage.TextureCoordinates, 2, ShaderProgram.TEXCOORD_ATTRIBUTE + "0"));
    }

    @Override
    public void dispose() {
        shader.dispose();
        if (mesh != null) {
            mesh.dispose();
        }
    }
}

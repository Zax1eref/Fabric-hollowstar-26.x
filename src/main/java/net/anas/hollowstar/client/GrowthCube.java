package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Set;

/**
 * A box that leaves out the sides facing away from the camera. Late stages have hundreds of boxes, and
 * the game would otherwise send all six sides of each of them to the graphics card, several times.
 */
final class GrowthCube extends ModelPart.Cube {
    /** Blocks. Keeps sides that are nearly edge-on, because view bobbing moves the camera a little. */
    private static final float MARGIN = 0.15F;

    /** Shared by every box of a model. */
    static final class View {
        boolean fromCamera;
    }

    private final View view;
    private final boolean closed;

    GrowthCube(View view, int u, int v, float[] from, float[] size, float[] grow, boolean mirror, int textureWidth, int textureHeight, Set<Direction> faces) {
        super(u, v, from[0], from[1], from[2], size[0], size[1], size[2], grow[0], grow[1], grow[2], mirror, textureWidth, textureHeight, faces);
        this.view = view;
        this.closed = faces.size() == 6 && size[0] > 0 && size[1] > 0 && size[2] > 0; // the inside of open boxes can be seen
    }

    @Override
    public void compile(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int color) {
        if (!this.closed || !this.view.fromCamera) {
            super.compile(pose, buffer, light, overlay, color);
            return;
        }
        Matrix4f matrix = pose.pose();
        Vector3f scratch = new Vector3f();
        for (ModelPart.Polygon side : this.polygons) {
            pose.transformNormal(side.normal(), scratch);
            float nx = scratch.x;
            float ny = scratch.y;
            float nz = scratch.z;
            ModelPart.Vertex[] corners = side.vertices();
            matrix.transformPosition(corners[0].worldX(), corners[0].worldY(), corners[0].worldZ(), scratch);
            if (scratch.x * nx + scratch.y * ny + scratch.z * nz > MARGIN) { // the camera is at the origin
                continue;
            }
            for (ModelPart.Vertex corner : corners) {
                matrix.transformPosition(corner.worldX(), corner.worldY(), corner.worldZ(), scratch);
                buffer.addVertex(scratch.x, scratch.y, scratch.z, color, corner.u(), corner.v(), overlay, light, nx, ny, nz);
            }
        }
    }
}

package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** A box on a limb that bends. It is cut into slices, and each corner goes where the {@link Joint} puts it. */
public final class BentCube extends ModelPart.Cube {
    /** In pixels: how high one slice is at most. */
    private static final float SLICE = 2;
    private static final int MOST = 8;
    /** How many there are so far, so that a model notices when it got some. */
    public static int made;

    /** Four corners as they are on the straight limb, with their places on the texture. */
    private record Side(Vector3f[] corners, float[] u, float[] v, Vector3f normal, float y) {
    }

    private final Joint joint;
    /** From the straight limb back to the part the box belongs to. */
    private final Matrix4f back;
    /** Where the thing sits on the limb that carries the box, or NaN if the box is a part of the limb itself. */
    private final float carried;
    private final List<Side> sides = new ArrayList<>();

    /** `rest` leads from the part of the box to the straight limb. */
    BentCube(ModelPart.Cube box, Joint joint, Matrix4f rest, float carried) {
        super(0, 0, box.minX, box.minY, box.minZ, box.maxX - box.minX, box.maxY - box.minY, box.maxZ - box.minZ, 0, 0, 0, false, 64, 64, Set.of());
        made++;
        this.joint = joint;
        this.back = rest.invert(new Matrix4f());
        this.carried = carried;
        for (ModelPart.Polygon side : box.polygons) {
            Vector3f[] at = new Vector3f[4];
            for (int i = 0; i < 4; i++) {
                ModelPart.Vertex corner = side.vertices()[i];
                at[i] = rest.transformPosition(new Vector3f(corner.x(), corner.y(), corner.z()));
            }
            this.cut(side, at, rest.transformDirection(new Vector3f(side.normal())).normalize());
        }
    }

    private void cut(ModelPart.Polygon side, Vector3f[] at, Vector3f normal) {
        ModelPart.Vertex[] corners = side.vertices();
        float first = Math.max(Math.abs(at[1].y - at[0].y), Math.abs(at[2].y - at[3].y));
        float second = Math.max(Math.abs(at[2].y - at[1].y), Math.abs(at[3].y - at[0].y));
        int n = Math.clamp(Mth.ceil(Math.max(first, second) / SLICE), 1, MOST);
        int[][] edges = first >= second ? new int[][]{{0, 1}, {0, 1}, {3, 2}, {3, 2}} : new int[][]{{0, 3}, {1, 2}, {1, 2}, {0, 3}};
        int[] ends = first >= second ? new int[]{0, 1, 1, 0} : new int[]{0, 0, 1, 1};
        for (int slice = 0; slice < n; slice++) {
            Vector3f[] here = new Vector3f[4];
            float[] u = new float[4];
            float[] v = new float[4];
            float y = 0;
            for (int i = 0; i < 4; i++) {
                float t = (slice + ends[i]) / (float) n;
                int a = edges[i][0];
                int b = edges[i][1];
                here[i] = at[a].lerp(at[b], t, new Vector3f());
                u[i] = Mth.lerp(t, corners[a].u(), corners[b].u());
                v[i] = Mth.lerp(t, corners[a].v(), corners[b].v());
                y += here[i].y / 4;
            }
            this.sides.add(new Side(here, u, v, normal, y));
        }
    }

    /** From the bent limb to the part of this box. */
    private Matrix4f way() {
        return Float.isNaN(this.carried) ? new Matrix4f(this.back) : new Matrix4f(this.back).mul(this.joint.undo(this.carried));
    }

    private Vector3f bend(Vector3f straight, Vector3f scratch) {
        this.joint.find(straight.y, scratch);
        float sin = Mth.sin(scratch.z);
        float cos = Mth.cos(scratch.z);
        return scratch.set(straight.x, scratch.x - straight.z * sin, scratch.y + straight.z * cos);
    }

    @Override
    public void compile(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int color) {
        Matrix4f way = this.way();
        Matrix4f to = new Matrix4f(pose.pose()).scale(1 / 16F).mul(way);
        Vector3f at = new Vector3f();
        Vector3f normal = new Vector3f();
        for (Side side : this.sides) {
            this.joint.find(side.y, at);
            float sin = Mth.sin(at.z);
            float cos = Mth.cos(at.z);
            Vector3f n = side.normal;
            way.transformDirection(normal.set(n.x, n.y * cos - n.z * sin, n.y * sin + n.z * cos)).normalize();
            pose.transformNormal(normal, normal);
            for (int i = 0; i < 4; i++) {
                to.transformPosition(this.bend(side.corners[i], at));
                buffer.addVertex(at.x, at.y, at.z, color, side.u[i], side.v[i], overlay, light, normal.x, normal.y, normal.z);
            }
        }
    }

    /** Every slice as it is now, in pixels of its part: its middle and half of its three edges. For tests. */
    List<Vector3f[]> now() {
        Matrix4f way = this.way();
        Vector3f across = this.sides.stream().map(Side::normal).max(Comparator.comparingDouble(n -> n.x)).orElseThrow(); // the bend does not turn this side
        float deep = 0;
        for (Side side : this.sides) {
            deep = Math.max(deep, across.dot(new Vector3f(this.sides.stream().filter(s -> s.normal == across).findFirst().orElseThrow().corners[0]).sub(side.corners[0])));
        }
        List<Vector3f[]> out = new ArrayList<>();
        for (Side side : this.sides) {
            if (side.normal == across) {
                Vector3f[] c = new Vector3f[4];
                for (int i = 0; i < 4; i++) {
                    c[i] = way.transformPosition(this.bend(side.corners[i], new Vector3f()));
                }
                Vector3f x = new Vector3f(c[1]).add(c[2]).sub(c[0]).sub(c[3]).div(4);
                Vector3f y = new Vector3f(c[3]).add(c[2]).sub(c[0]).sub(c[1]).div(4);
                Vector3f z = way.transformDirection(new Vector3f(across)).mul(-deep / 2);
                out.add(new Vector3f[]{new Vector3f(c[0]).add(c[1]).add(c[2]).add(c[3]).div(4).add(z), x, y, z});
            }
        }
        return out;
    }
}

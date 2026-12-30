package net.anas.hollowstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.anas.hollowstar.mixin.client.ModelPartAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Vector3f;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.List;

/** How far a body reaches with everything that grew on it, in blocks. The game only knows how wide it is where others bump into it. */
final class Reach {
    float side, top = -100, bottom = 100;

    /** Draws the body into nothing and looks where every box ends up. */
    void add(EntityRenderState state) {
        InvocationHandler ear = (self, method, given) -> switch (method.getName()) {
            case "order" -> self;
            case "submitModel", "submitModelPart" -> {
                if (method.isDefault()) {
                    yield InvocationHandler.invokeDefault(self, method, given);
                }
                this.measure((Model<?>) given[0], given[1], (PoseStack) given[2]);
                yield null;
            }
            default -> null; // shadows, names and flames
        };
        SubmitNodeCollector nothing = (SubmitNodeCollector) Proxy.newProxyInstance(Reach.class.getClassLoader(), new Class<?>[]{SubmitNodeCollector.class}, ear);
        Minecraft.getInstance().getEntityRenderDispatcher().submit(state, new CameraRenderState(), 0, 0, 0, new PoseStack(), nothing);
    }

    boolean isEmpty() {
        return this.top <= this.bottom;
    }

    @SuppressWarnings("unchecked")
    private void measure(Model<?> model, Object state, PoseStack pose) {
        ((Model<Object>) model).setupAnim(state);
        Sculpt.pose(model, state);
        List<ModelPart> hidden = Sculpt.hide(model, state);
        this.walk(model.root(), pose);
        Sculpt.show(hidden);
    }

    private void walk(ModelPart part, PoseStack pose) {
        if (!part.visible) {
            return;
        }
        pose.pushPose();
        part.translateAndRotate(pose);
        ModelPartAccessor inside = (ModelPartAccessor) (Object) part;
        if (!part.skipDraw) {
            for (ModelPart.Cube cube : inside.hollowstar$cubes()) {
                for (int corner = 0; corner < 8; corner++) {
                    Vector3f at = pose.last().pose().transformPosition((corner & 1) == 0 ? cube.minX / 16 : cube.maxX / 16, (corner & 2) == 0 ? cube.minY / 16 : cube.maxY / 16,
                            (corner & 4) == 0 ? cube.minZ / 16 : cube.maxZ / 16, new Vector3f());
                    this.side = Math.max(this.side, Math.abs(at.x));
                    this.top = Math.max(this.top, at.y);
                    this.bottom = Math.min(this.bottom, at.y);
                }
            }
        }
        inside.hollowstar$children().values().forEach(child -> this.walk(child, pose));
        pose.popPose();
    }
}

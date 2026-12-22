package dev.omniverso.client;

import net.minecraft.client.model.*;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import java.util.ArrayList;
import java.util.List;

/** Siete siluetas propias. La cabeza (si existe) usa UV (0,0) 8x8x8, donde está pintada la cara. */
public class BodyModel<T extends Entity> extends EntityModel<T> {
    public static final String[] BODIES = {"biped", "robot", "blob", "car", "fish", "bug", "kart"};
    private final ModelPart root;
    private final List<ModelPart> limbs = new ArrayList<>();

    public BodyModel(ModelPart root) {
        this.root = root;
        for (int i = 0; i < 6; i++) if (root.hasChild("limb" + i)) limbs.add(root.getChild("limb" + i));
    }

    private static void box(ModelPartData root, String name, int u, int v, float x, float y, float z, int w, int h, int d,
                            float px, float py, float pz) {
        root.addChild(name, ModelPartBuilder.create().uv(u, v).cuboid(x, y, z, w, h, d), ModelTransform.pivot(px, py, pz));
    }

    public static TexturedModelData data(String body) {
        ModelData data = new ModelData();
        ModelPartData r = data.getRoot();
        switch (body) {
            case "biped" -> {
                box(r, "head", 0, 0, -4, -8, -4, 8, 8, 8, 0, 4, 0);
                box(r, "body", 16, 16, -4, 0, -2, 8, 12, 4, 0, 4, 0);
                box(r, "limb0", 0, 34, -2, 0, -2, 4, 8, 4, -2, 16, 0);
                box(r, "limb1", 16, 34, -2, 0, -2, 4, 8, 4, 2, 16, 0);
                box(r, "limb2", 32, 34, -3, 0, -2, 3, 10, 4, -4, 5, 0);
                box(r, "limb3", 46, 34, 0, 0, -2, 3, 10, 4, 4, 5, 0);
            }
            case "robot" -> {
                box(r, "head", 0, 0, -4, -8, -4, 8, 8, 8, 0, 3, 0);
                box(r, "antenna", 0, 50, -0.5f, -13, -0.5f, 1, 5, 1, 0, 3, 0);
                box(r, "body", 16, 16, -6, 0, -4, 12, 10, 8, 0, 3, 0);
                box(r, "limb0", 0, 40, -2, 0, -3, 4, 11, 6, -3, 13, 0);
                box(r, "limb1", 20, 40, -2, 0, -3, 4, 11, 6, 3, 13, 0);
                box(r, "limb2", 42, 40, -2, 0, -2, 2, 12, 4, -6, 4, 0);
                box(r, "limb3", 50, 40, 0, 0, -2, 2, 12, 4, 6, 4, 0);
            }
            case "blob" -> {
                box(r, "head", 0, 0, -4, -8, -4, 8, 8, 8, 0, 12, -1);
                box(r, "body", 0, 32, -6, 0, -6, 12, 10, 12, 0, 12, 0);
                box(r, "limb0", 48, 32, -2, 0, -2, 4, 2, 4, -3, 22, 0);
                box(r, "limb1", 48, 40, -2, 0, -2, 4, 2, 4, 3, 22, 0);
            }
            case "car", "kart" -> {
                if (body.equals("car")) box(r, "head", 0, 0, -4, -8, -4, 8, 8, 8, 0, 18, -2);
                else box(r, "seat", 0, 0, -5, -6, 0, 10, 6, 3, 0, 18, 5);
                box(r, "body", 0, 16, -7, 0, -10, 14, 4, 20, 0, 18, 0);
                for (int i = 0; i < 4; i++) box(r, "wheel" + i, 0, 40, -1, -2, -2, 2, 5, 5,
                        i % 2 == 0 ? -8 : 8, 21, i < 2 ? -6 : 6);
            }
            case "fish" -> {
                box(r, "head", 0, 0, -4, -4, -8, 8, 8, 8, 0, 16, 0);
                box(r, "body", 0, 32, -3, -3, 0, 6, 6, 8, 0, 16, 0);
                box(r, "limb0", 30, 32, -0.5f, -5, 0, 1, 10, 5, 0, 16, 8);
                box(r, "fin", 44, 32, -0.5f, -3, -3, 1, 3, 6, 0, 12, 0);
            }
            default -> { // bug
                box(r, "head", 0, 0, -4, -4, -8, 8, 8, 8, 0, 16, -3);
                box(r, "body", 0, 32, -5, -4, -3, 10, 7, 12, 0, 17, 0);
                for (int i = 0; i < 6; i++) box(r, "limb" + i, 50, 52, -1, 0, -1, 2, 6, 2,
                        i % 2 == 0 ? -5 : 5, 18, -1 + (i / 2) * 4);
            }
        }
        return TexturedModelData.of(data, 64, 64);
    }

    @Override
    public void setAngles(T entity, float limbAngle, float limbDistance, float progress, float headYaw, float headPitch) {
        for (int i = 0; i < limbs.size(); i++) {
            float swing = MathHelper.cos(limbAngle * 0.66f + (i % 2 == 0 ? 0 : MathHelper.PI) + (i / 2) * MathHelper.PI) * limbDistance;
            limbs.get(i).pitch = swing;
        }
        if (root.hasChild("head")) {
            ModelPart head = root.getChild("head");
            head.yaw = headYaw * MathHelper.RADIANS_PER_DEGREE * 0.6f;
            head.pitch = headPitch * MathHelper.RADIANS_PER_DEGREE * 0.6f;
        }
    }

    @Override
    public void render(MatrixStack matrices, VertexConsumer vertices, int light, int overlay, float red, float green, float blue, float alpha) {
        root.render(matrices, vertices, light, overlay, red, green, blue, alpha);
    }
}

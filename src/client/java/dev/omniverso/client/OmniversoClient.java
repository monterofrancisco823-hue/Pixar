package dev.omniverso.client;

import dev.omniverso.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.Identifier;
import java.util.function.Function;

public class OmniversoClient implements ClientModInitializer {
    private static class Renderer<T extends MobEntity> extends MobEntityRenderer<T, BodyModel<T>> {
        private final Function<T, Identifier> texture;
        Renderer(EntityRendererFactory.Context ctx, EntityModelLayer layer, Function<T, Identifier> texture) {
            super(ctx, new BodyModel<>(ctx.getPart(layer)), 0.5f);
            this.texture = texture;
        }
        @Override
        public Identifier getTexture(T entity) { return texture.apply(entity); }
    }

    @Override
    public void onInitializeClient() {
        for (String body : BodyModel.BODIES) {
            EntityModelLayerRegistry.registerModelLayer(layer(body), () -> BodyModel.data(body));
        }
        Content.CITIZEN_TYPES.forEach((name, type) -> {
            Identifier texture = Omniverso.id("textures/entity/" + name + ".png");
            String body = Worlds.ALL.get(Content.CITIZENS.get(type).world()).body();
            EntityRendererRegistry.register(type, ctx -> new Renderer<CitizenEntity>(ctx, layer(body), e -> texture));
        });
        EntityRendererRegistry.register(Content.KART, ctx -> new Renderer<KartEntity>(ctx, layer("kart"),
                e -> Omniverso.id("textures/entity/kart_" + KartEntity.COLORS[e.color()] + ".png")));
    }

    private static EntityModelLayer layer(String body) { return new EntityModelLayer(Omniverso.id(body), "main"); }
}

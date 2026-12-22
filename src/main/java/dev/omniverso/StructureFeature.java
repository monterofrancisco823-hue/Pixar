package dev.omniverso;

import com.mojang.serialization.Codec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.LootableContainerBlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.FeatureConfig;
import net.minecraft.world.gen.feature.util.FeatureContext;

/** 10 tipos de estructura x 15 paletas de mundo. Radio máximo 7 para no salir de la zona de generación. */
public class StructureFeature extends Feature<StructureFeature.Config> {
    public record Config(int world) implements FeatureConfig {
        public static final Codec<Config> CODEC = Codec.INT.fieldOf("world").xmap(Config::new, Config::world).codec();
    }

    public StructureFeature() { super(Config.CODEC); }

    private static final class Builder {
        final StructureWorldAccess w;
        final BlockPos o;
        Builder(StructureWorldAccess w, BlockPos o) { this.w = w; this.o = o; }
        void set(int x, int y, int z, BlockState s) { w.setBlockState(o.add(x, y, z), s, 2); }
        void floor(int r, BlockState s) {
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                set(x, -1, z, s);
                for (int y = -2; y > -8 && w.getBlockState(o.add(x, y, z)).isReplaceable(); y--) set(x, y, z, s);
                for (int y = 0; y < 6; y++) set(x, y, z, Blocks.AIR.getDefaultState());
            }
        }
        void walls(int r, int y0, int y1, BlockState s) {
            for (int y = y0; y <= y1; y++) for (int i = -r; i <= r; i++) {
                set(i, y, -r, s); set(i, y, r, s); set(-r, y, i, s); set(r, y, i, s);
            }
        }
        void roof(int r, int y, BlockState s) {
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) set(x, y, z, s);
        }
        void door(int r) { set(0, 0, r, Blocks.AIR.getDefaultState()); set(0, 1, r, Blocks.AIR.getDefaultState()); }
        void chest(int x, int y, int z, String world, Random random) {
            set(x, y, z, Blocks.CHEST.getDefaultState());
            LootableContainerBlockEntity.setLootTable(w, random, o.add(x, y, z), Omniverso.id("chests/" + world));
        }
    }

    @Override
    public boolean generate(FeatureContext<Config> ctx) {
        StructureWorldAccess world = ctx.getWorld();
        BlockPos origin = ctx.getOrigin();
        if (!world.getFluidState(origin.down()).isEmpty() || origin.getY() > world.getTopY() - 24) return false;
        build(world, origin, ctx.getConfig().world(), ctx.getRandom().nextInt(10), ctx.getRandom());
        return true;
    }

    public static void build(StructureWorldAccess world, BlockPos origin, int wi, int kind, Random random) {
        String id = Worlds.ALL.get(wi).id();
        BlockState a = Content.BLOCKS.get(id + "_suelo").getDefaultState();
        BlockState b = Content.BLOCKS.get(id + "_ladrillo").getDefaultState();
        BlockState light = (wi % 2 == 0 ? Blocks.SEA_LANTERN : Blocks.GLOWSTONE).getDefaultState();
        BlockState glass = Blocks.GLASS.getDefaultState();
        Builder s = new Builder(world, origin);
        switch (kind) {
            case 0 -> { // torre
                s.floor(3, a); s.walls(3, 0, 11, b); s.door(3);
                for (int y = 2; y < 11; y += 3) { s.set(3, y, 0, glass); s.set(-3, y, 0, glass); }
                s.roof(3, 12, a); s.set(0, 13, 0, light); s.chest(-2, 0, -2, id, random);
            }
            case 1 -> { // casa
                s.floor(4, a); s.walls(4, 0, 3, b); s.door(4);
                s.set(4, 1, 0, glass); s.set(-4, 1, 0, glass);
                for (int i = 0; i <= 4; i++) s.roof(4 - i, 4 + i, a);
                s.set(0, 3, 0, light); s.chest(-3, 0, -3, id, random);
                s.set(3, 0, -3, Blocks.CRAFTING_TABLE.getDefaultState());
            }
            case 2 -> { // plaza
                s.floor(7, a);
                for (int x = -6; x <= 6; x += 12) for (int z = -6; z <= 6; z += 12) {
                    for (int y = 0; y < 3; y++) s.set(x, y, z, b);
                    s.set(x, 3, z, light);
                }
                for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) s.set(i, 0, j, b);
                s.set(0, 0, 0, Blocks.WATER.getDefaultState());
                s.chest(3, 0, 3, id, random);
            }
            case 3 -> { // portal decorativo
                s.floor(4, a);
                for (int y = 0; y <= 6; y++) { s.set(-3, y, 0, b); s.set(3, y, 0, b); }
                for (int x = -3; x <= 3; x++) s.set(x, 7, 0, x == 0 ? light : b);
                for (int x = -2; x <= 2; x++) for (int y = 0; y <= 6; y++) s.set(x, y, 0, Blocks.PURPLE_STAINED_GLASS_PANE.getDefaultState()
                        .with(net.minecraft.block.PaneBlock.EAST, true).with(net.minecraft.block.PaneBlock.WEST, true));
                s.chest(0, 0, -3, id, random);
            }
            case 4 -> { // cocina
                s.floor(4, b); s.walls(4, 0, 0, a); s.door(4);
                s.set(-2, 0, -3, Blocks.FURNACE.getDefaultState()); s.set(-1, 0, -3, Blocks.SMOKER.getDefaultState());
                s.set(0, 0, -3, Blocks.CAULDRON.getDefaultState()); s.set(1, 0, -3, Blocks.BARREL.getDefaultState());
                for (int x = -4; x <= 4; x += 8) for (int z = -4; z <= 4; z += 8) for (int y = 1; y < 4; y++) s.set(x, y, z, b);
                s.roof(4, 4, a); s.set(0, 3, 0, light); s.chest(3, 0, -3, id, random);
            }
            case 5 -> { // santuario
                s.floor(5, a);
                for (int i = 0; i < 3; i++) for (int x = -3 + i; x <= 3 - i; x++) for (int z = -3 + i; z <= 3 - i; z++) s.set(x, i, z, i % 2 == 0 ? b : a);
                s.set(0, 3, 0, light); s.chest(0, 3, 1, id, random);
            }
            case 6 -> { // base fortificada
                s.floor(7, a); s.walls(7, 0, 3, b); s.door(7);
                for (int i = -7; i <= 7; i += 2) { s.set(i, 4, -7, b); s.set(i, 4, 7, b); s.set(-7, 4, i, b); s.set(7, 4, i, b); }
                s.set(-6, 0, -6, light); s.set(6, 0, 6, light); s.set(6, 0, -6, light); s.set(-6, 0, 6, light);
                s.chest(0, 0, -5, id, random); s.chest(-5, 0, 0, id, random);
            }
            case 7 -> { // arco monumental
                s.floor(6, a);
                for (int x = -6; x <= 6; x++) {
                    int h = (int) Math.round(Math.sqrt(36 - x * x));
                    s.set(x, h, 0, b); s.set(x, h + 1, 0, b);
                }
                s.set(0, 5, 0, light); s.chest(0, 0, 0, id, random);
            }
            case 8 -> { // mercado
                s.floor(6, a);
                for (int ox = -4; ox <= 4; ox += 8) {
                    for (int z = -3; z <= 3; z += 6) for (int y = 0; y < 3; y++) { s.set(ox - 1, y, z, b); s.set(ox + 1, y, z, b); }
                    for (int x = ox - 1; x <= ox + 1; x++) for (int z = -3; z <= 3; z++)
                        s.set(x, 3, z, (z % 2 == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL).getDefaultState());
                    s.set(ox, 0, 0, Blocks.BARREL.getDefaultState());
                }
                s.set(0, 0, 0, light); s.chest(0, 0, -4, id, random);
            }
            default -> { // cúpula
                s.floor(6, a);
                for (int x = -6; x <= 6; x++) for (int y = 0; y <= 6; y++) for (int z = -6; z <= 6; z++) {
                    double d = Math.sqrt(x * x + y * y + z * z);
                    if (d > 5.2 && d <= 6.2) s.set(x, y, z, (x == 0 || z == 0) ? b : glass);
                }
                s.door(6); s.door(5); s.set(0, 0, 0, light); s.chest(0, 0, -4, id, random);
            }
        }
    }
}

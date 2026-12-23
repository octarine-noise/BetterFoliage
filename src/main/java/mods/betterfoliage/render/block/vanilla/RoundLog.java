package mods.betterfoliage.render.block.vanilla;

import mods.betterfoliage.BetterFoliage;
import mods.betterfoliage.config.MainConfig;
import mods.betterfoliage.config.MiscDefaults;
import mods.betterfoliage.model.HalfBaked;
import mods.betterfoliage.model.SpecialRenderModels.SpecialRenderModel;
import mods.betterfoliage.render.column.ColumnMeshSet;
import mods.betterfoliage.render.column.ColumnModel;
import mods.betterfoliage.render.column.ColumnOverlayLayer.ColumnBlockKey;
import mods.betterfoliage.render.column.ColumnOverlayLayer.ColumnRenderLayer;
import mods.betterfoliage.render.pipeline.Layers;
import mods.betterfoliage.resource.discovery.BakingLifecycle;
import mods.betterfoliage.resource.discovery.RuleBasedDiscovery.ParametrizedModelDiscovery;
import mods.betterfoliage.util.Caching;
import mods.betterfoliage.util.Misc;
import mods.betterfoliage.util.Sprites;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.Property;
import org.apache.logging.log4j.Level;

import java.util.Map;
import java.util.Objects;

public final class RoundLog {

    private RoundLog() {
    }

    public interface RoundLogKey extends ColumnBlockKey, BakingLifecycle.ModelBakingKey {
        ResourceLocation getBarkSprite();

        ResourceLocation getEndSprite();
    }

    public static final class RoundLogOverlayLayer extends ColumnRenderLayer {
        public static final RoundLogOverlayLayer INSTANCE = new RoundLogOverlayLayer();

        private RoundLogOverlayLayer() {
        }

        @Override
        public ColumnBlockKey getColumnKey(BlockState state) {
            return BetterFoliage.blockTypes.getTypedOrNull(state, ColumnBlockKey.class);
        }

        @Override
        public boolean getConnectSolids() {
            return MainConfig.Config.roundLogs.connectSolids.get();
        }

        @Override
        public boolean getLenientConnect() {
            return MainConfig.Config.roundLogs.lenientConnect.get();
        }

        @Override
        public boolean getDefaultToY() {
            return MainConfig.Config.roundLogs.defaultY.get();
        }    }

    public static final class StandardRoundLogDiscovery extends ParametrizedModelDiscovery {
        public static final StandardRoundLogDiscovery INSTANCE = new StandardRoundLogDiscovery();

        private StandardRoundLogDiscovery() {
        }

        @Override
        public void processModel(BakingLifecycle.ModelDiscoveryContext ctx, Map<String, String> params) {
            ResourceLocation barkSprite = location(params, "texture-side");
            if (barkSprite == null) {
                return;
            }
            ResourceLocation endSprite = location(params, "texture-end");
            if (endSprite == null) {
                return;
            }
            Direction.Axis axis = getAxis(ctx.blockState);
            detailLogger.log(Level.INFO, "       axis " + axis + ", material " + ctx.blockState.getMaterial());
            if (!MainConfig.Config.roundLogs.plantsOnly.get()
                    || MiscDefaults.ACCEPTED_ROUND_LOG_MATERIALS.contains(ctx.blockState.getMaterial())) {
                ctx.addReplacement(new StandardRoundLogKey(axis, barkSprite, endSprite));
                Layers.extendLayers(ctx.blockState.getBlock());
            }
        }

        public static Direction.Axis getAxis(BlockState state) {
            String axis = Misc.tryDefault(null, () -> state.getValue(RotatedPillarBlock.AXIS).toString());
            if (axis == null) {
                for (Map.Entry<Property<?>, Comparable<?>> entry : state.getValues().entrySet()) {
                    if ("axis".equals(entry.getKey().getName().toLowerCase())) {
                        axis = entry.getValue() == null ? null : entry.getValue().toString();
                        break;
                    }
                }
            }
            if (axis == null) {
                return null;
            }
            switch (axis) {
                case "x":
                    return Direction.Axis.X;
                case "y":
                    return Direction.Axis.Y;
                case "z":
                    return Direction.Axis.Z;
                default:
                    return null;
            }
        }
    }

    public static final class StandardRoundLogKey extends HalfBaked.HalfBakedWrapperKey implements RoundLogKey {
        public final Direction.Axis axis;
        public final ResourceLocation barkSprite;
        public final ResourceLocation endSprite;

        public StandardRoundLogKey(Direction.Axis axis, ResourceLocation barkSprite, ResourceLocation endSprite) {
            this.axis = axis;
            this.barkSprite = barkSprite;
            this.endSprite = endSprite;
        }

        @Override
        public Direction.Axis getAxis() {
            return axis;
        }

        @Override
        public ResourceLocation getBarkSprite() {
            return barkSprite;
        }

        @Override
        public ResourceLocation getEndSprite() {
            return endSprite;
        }

        public StandardRoundLogKey copy(Direction.Axis axis, ResourceLocation barkSprite, ResourceLocation endSprite) {
            return new StandardRoundLogKey(axis, barkSprite, endSprite);
        }

        public StandardRoundLogKey copy() {
            return copy(axis, barkSprite, endSprite);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof StandardRoundLogKey)) return false;
            StandardRoundLogKey that = (StandardRoundLogKey) o;
            return axis == that.axis
                    && Objects.equals(barkSprite, that.barkSprite)
                    && Objects.equals(endSprite, that.endSprite);
        }

        @Override
        public int hashCode() {
            return Objects.hash(axis, barkSprite, endSprite);
        }

        @Override
        public String toString() {
            return "StandardRoundLogKey(axis=" + axis + ", barkSprite=" + barkSprite + ", endSprite=" + endSprite + ")";
        }

        @Override
        public SpecialRenderModel bake(BakingLifecycle.ModelBakingContext ctx, SpecialRenderModel wrapped) {
            return new StandardRoundLogModel(this, wrapped);
        }
    }

    public static final class StandardRoundLogModel extends ColumnModel.ColumnModelBase {
        public final StandardRoundLogKey key;
        private final Caching.LazyMapInvalidatable<StandardRoundLogKey, ColumnMeshSet>.Delegate modelSet;

        public StandardRoundLogModel(StandardRoundLogKey key, SpecialRenderModel wrapped) {
            super(wrapped);
            this.key = key;
            this.modelSet = modelSets.delegate(key);
        }

        @Override
        public boolean getEnabled() {
            return MainConfig.Config.enabled.get() && MainConfig.Config.roundLogs.enabled.get();
        }

        @Override
        public ColumnRenderLayer getOverlayLayer() {
            return RoundLogOverlayLayer.INSTANCE;
        }

        @Override
        public boolean getConnectPerpendicular() {
            return MainConfig.Config.roundLogs.connectPerpendicular.get();
        }

        @Override
        public ColumnMeshSet getMeshSet(Direction.Axis axis, int quadrant) {
            return modelSet.get();
        }

        private static final Caching.LazyMapInvalidatable<StandardRoundLogKey, ColumnMeshSet> modelSets =
                BetterFoliage.modelManager.lazyMap(key -> {
                    MainConfig.RoundLogConfig config = MainConfig.Config.roundLogs;
                    net.minecraft.client.renderer.texture.TextureAtlasSprite barkSprite =
                            Sprites.Atlas.BLOCKS.get(key.barkSprite);
                    net.minecraft.client.renderer.texture.TextureAtlasSprite endSprite =
                            Sprites.Atlas.BLOCKS.get(key.endSprite);
                    Direction.Axis axis = key.axis != null ? key.axis : Direction.Axis.Y;
                    return new ColumnMeshSet(
                            config.radiusSmall.get(),
                            config.radiusLarge.get(),
                            config.zProtection.get(),
                            axis,
                            barkSprite,
                            barkSprite,
                            endSprite,
                            endSprite
                    );
                });
    }
}
package mods.betterfoliage.client.texture;

import mods.betterfoliage.BetterFoliageMod;
import mods.betterfoliage.client.Client;
import mods.betterfoliage.client.config.Config;
import mods.octarinecore.client.resource.ModelProcessor;
import mods.octarinecore.client.resource.ResourceHandler;
import mods.octarinecore.client.resource.Utils;
import mods.octarinecore.common.config.Matchers;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.Logger;

import java.util.List;

public final class LeafRegistry {

    private LeafRegistry() {}

    public static final int defaultLeafColor = 0;

    public static class LeafInfo {
        public final TextureAtlasSprite roundLeafTexture;
        public final String leafType;
        public final int averageColor;

        public LeafInfo(TextureAtlasSprite roundLeafTexture, String leafType) {
            this(roundLeafTexture, leafType, Utils.averageColor(roundLeafTexture) != null
                ? Utils.averageColor(roundLeafTexture) : defaultLeafColor);
        }

        public LeafInfo(TextureAtlasSprite roundLeafTexture, String leafType, int averageColor) {
            this.roundLeafTexture = roundLeafTexture;
            this.leafType = leafType;
            this.averageColor = averageColor;
        }

        public ResourceHandler.IconSet particleTextures() {
            return LeafParticleRegistry.INSTANCE.get(leafType);
        }
    }

    public static class Registry extends ModelProcessor.ModelRenderRegistryRoot<LeafInfo> {
        public static final Registry INSTANCE = new Registry();
    }

    public static final Registry INSTANCE = Registry.INSTANCE;

    public static class StandardLeafRegistry extends ModelProcessor.ModelRenderRegistryConfigurable<LeafInfo> {
        public static final StandardLeafRegistry INSTANCE = new StandardLeafRegistry();

        @Override
        public Logger getLogger() {
            return BetterFoliageMod.logDetail;
        }

        @Override
        public Matchers.IBlockMatcher getMatchClasses() {
            return Config.INSTANCE.blocks.leavesClasses;
        }

        @Override
        public List<Matchers.ModelTextureList> getModelTextures() {
            return Config.INSTANCE.blocks.leavesModels.list;
        }

        @Override
        public ModelProcessor.ModelRenderKey<LeafInfo> processModel(IBlockState state, List<String> textures) {
            return new StandardLeafKey(getLogger(), textures.get(0));
        }
    }

    public static class StandardLeafKey implements ModelProcessor.ModelRenderKey<LeafInfo> {
        public final Logger logger;
        public final String textureName;
        public String leafType;
        public ResourceLocation generated;

        public StandardLeafKey(Logger logger, String textureName) {
            this.logger = logger;
            this.textureName = textureName;
        }

        @Override
        public Logger getLogger() {
            return logger;
        }

        @Override
        public void onPreStitch(TextureMap atlas) {
            String logName = "StandardLeafKey";
            String mapped = LeafParticleRegistry.INSTANCE.typeMappings.getType(textureName);
            leafType = mapped != null ? mapped : LeafParticleRegistry.inferType(textureName);
            generated = Client.genLeaves.generatedResource(textureName, mods.octarinecore.Utils.Pair.of("type", leafType));
            atlas.registerSprite(generated);

            logger.log(Level.DEBUG, logName + ": leaf texture   " + textureName);
            logger.log(Level.DEBUG, logName + ":      particle " + leafType);
        }

        @Override
        public LeafInfo resolveSprites(TextureMap atlas) {
            TextureAtlasSprite sprite = Utils.get(atlas, generated);
            return new LeafInfo(sprite != null ? sprite : atlas.getMissingSprite(), leafType);
        }
    }
}

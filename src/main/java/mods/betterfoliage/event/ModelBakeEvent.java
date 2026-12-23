package mods.betterfoliage.event;

import net.minecraft.client.resources.model.ModelBakery;

/** Posted after all top-level models have been baked. */
public class ModelBakeEvent {

    private final ModelBakery modelLoader;

    public ModelBakeEvent(ModelBakery modelLoader) {
        this.modelLoader = modelLoader;
    }

    public ModelBakery getModelLoader() {
        return modelLoader;
    }
}

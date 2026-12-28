package mods.betterfoliage.client.gui;

import mods.octarinecore.client.gui.IdListConfigEntry;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.client.config.GuiConfig;
import net.minecraftforge.fml.client.config.GuiConfigEntries;
import net.minecraftforge.fml.client.config.IConfigElement;

import java.util.ArrayList;
import java.util.List;

/** Toggleable list of all defined biomes. */
public class BiomeListConfigEntry extends IdListConfigEntry<Biome> {

    public BiomeListConfigEntry(GuiConfig owningScreen, GuiConfigEntries owningEntryList, IConfigElement configElement) {
        super(owningScreen, owningEntryList, configElement);
    }

    @Override
    public List<Biome> getBaseSet() {
        List<Biome> result = new ArrayList<Biome>();
        for (Biome biome : Biome.REGISTRY) {
            if (biome != null) result.add(biome);
        }
        return result;
    }

    @Override
    public int itemId(Biome item) {
        return Biome.REGISTRY.getIDForObject(item);
    }

    @Override
    public String itemName(Biome item) {
        return item.getBiomeName();
    }
}

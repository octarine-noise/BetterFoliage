package mods.betterfoliage.client.gui;

import cpw.mods.fml.client.config.GuiConfig;
import cpw.mods.fml.client.config.GuiConfigEntries;
import cpw.mods.fml.client.config.IConfigElement;
import mods.octarinecore.client.gui.IdListConfigEntry;
import net.minecraft.world.biome.BiomeGenBase;

import java.util.ArrayList;
import java.util.List;

public class BiomeListConfigEntry extends IdListConfigEntry<BiomeGenBase> {

    public BiomeListConfigEntry(GuiConfig owningScreen, GuiConfigEntries owningEntryList, IConfigElement configElement) {
        super(owningScreen, owningEntryList, configElement);
    }

    @Override
    public List<BiomeGenBase> baseSet() {
        List<BiomeGenBase> result = new ArrayList<BiomeGenBase>();
        for (BiomeGenBase biome : BiomeGenBase.getBiomeGenArray()) {
            if (biome != null) result.add(biome);
        }
        return result;
    }

    @Override
    public int itemId(BiomeGenBase item) {
        return item.biomeID;
    }

    @Override
    public String itemName(BiomeGenBase item) {
        return item.biomeName;
    }
}

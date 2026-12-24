package mods.betterfoliage.client.config;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import mods.octarinecore.Utils;
import mods.octarinecore.client.gui.NonVerboseArrayEntry;
import mods.octarinecore.common.config.DelegatingConfig;
import net.minecraft.block.Block;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.resources.IResource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.event.world.WorldEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static mods.octarinecore.client.resource.Utils.get;
import static mods.octarinecore.client.resource.Utils.getLines;
import static mods.octarinecore.client.resource.Utils.resourceManager;
import static mods.octarinecore.metaprog.Reflection.getJavaClass;

public class BlockMatcher extends DelegatingConfig.ConfigPropertyBase {

    public final String domain;
    public final String path;
    public final List<Class<?>> blackList = new ArrayList<Class<?>>();
    public final List<Class<?>> whiteList = new ArrayList<Class<?>>();
    public final Set<Integer> blockIDs = new HashSet<Integer>();
    public Property blacklistProperty = null;
    public Property whitelistProperty = null;

    public BlockMatcher(String domain, String path) {
        this.domain = domain;
        this.path = path;
        MinecraftForge.EVENT_BUS.register(this);
    }

    public boolean matchesClass(Block block) {
        Class<?> blockClass = block.getClass();
        for (Class<?> clazz : blackList) {
            if (clazz.isAssignableFrom(blockClass)) return false;
        }
        for (Class<?> clazz : whiteList) {
            if (clazz.isAssignableFrom(blockClass)) return true;
        }
        return false;
    }

    public boolean matchesID(Block block) {
        return blockIDs.contains(Block.blockRegistry.getIDForObject(block));
    }

    public boolean matchesID(int blockId) {
        return blockIDs.contains(blockId);
    }

    @Override
    public void attach(Configuration target, String langPrefix, String categoryName, String propertyName) {
        lang = null;
        Utils.Pair<String[], String[]> defaults = readDefaults(domain, path);
        blacklistProperty = target.get(categoryName, propertyName + "Blacklist", defaults.first);
        whitelistProperty = target.get(categoryName, propertyName + "Whitelist", defaults.second);
        for (Property property : new Property[] { blacklistProperty, whitelistProperty }) {
            property.setConfigEntryClass(NonVerboseArrayEntry.class);
            property.setLanguageKey(langPrefix + "." + categoryName + "." + property.getName());
        }
        read();
    }

    @Override
    public void read() {
        blackList.clear();
        for (String name : blacklistProperty.getStringList()) {
            Class<?> clazz = getJavaClass(name);
            if (clazz != null) blackList.add(clazz);
        }
        whiteList.clear();
        for (String name : whitelistProperty.getStringList()) {
            Class<?> clazz = getJavaClass(name);
            if (clazz != null) whiteList.add(clazz);
        }
        updateIDs();
    }

    public void updateIDs() {
        blockIDs.clear();
        for (Object obj : Block.blockRegistry) {
            Block block = (Block) obj;
            if (matchesClass(block)) blockIDs.add(Block.blockRegistry.getIDForObject(block));
        }
    }

    @Override
    public boolean hasChanged() {
        return (blacklistProperty != null && blacklistProperty.hasChanged()) || (whitelistProperty != null && whitelistProperty.hasChanged());
    }

    @Override
    public List<Property> guiProperties() {
        List<Property> list = new ArrayList<Property>();
        list.add(whitelistProperty);
        list.add(blacklistProperty);
        return list;
    }

    public Utils.Pair<String[], String[]> readDefaults(String domain, String path) {
        List<String> black = new ArrayList<String>();
        List<String> white = new ArrayList<String>();
        IResource resource = get(resourceManager(), domain, path);
        List<String> defaults = resource == null ? null : getLines(resource);
        if (defaults != null) {
            for (String line : defaults) {
                String trimmed = line.trim();
                if (trimmed.startsWith("//") || trimmed.isEmpty()) continue;
                if (trimmed.startsWith("-")) black.add(trimmed.substring(1));
                else white.add(trimmed);
            }
        }
        return Utils.pair(black.toArray(new String[black.size()]), white.toArray(new String[white.size()]));
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        if (event.world instanceof WorldClient) updateIDs();
    }

    public static abstract class SimpleBlockMatcher {
        public final Set<Integer> blockIDs = new HashSet<Integer>();

        public SimpleBlockMatcher() {
            MinecraftForge.EVENT_BUS.register(this);
        }

        public abstract boolean matchesClass(Block block);

        public boolean matchesID(Block block) {
            return blockIDs.contains(Block.blockRegistry.getIDForObject(block));
        }

        public boolean matchesID(int blockId) {
            return blockIDs.contains(blockId);
        }

        public void updateIDs() {
            blockIDs.clear();
            for (Object obj : Block.blockRegistry) {
                Block block = (Block) obj;
                if (matchesClass(block)) blockIDs.add(Block.blockRegistry.getIDForObject(block));
            }
        }

        @SubscribeEvent(priority = EventPriority.LOW)
        public void onWorldLoad(WorldEvent.Load event) {
            if (event.world instanceof WorldClient) updateIDs();
        }
    }
}

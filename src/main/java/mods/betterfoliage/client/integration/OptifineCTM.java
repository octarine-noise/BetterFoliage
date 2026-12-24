package mods.betterfoliage.client.integration;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import mods.betterfoliage.loader.Refs;
import net.minecraft.block.Block;
import net.minecraft.util.IIcon;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import static mods.octarinecore.Utils.contains;
import static mods.octarinecore.metaprog.Reflection.allAvailable;

@SideOnly(Side.CLIENT)
public class OptifineCTM {
    public static final OptifineCTM INSTANCE = new OptifineCTM();

    public static boolean isAvailable() {
        return allAvailable(
            Refs.INSTANCE.ConnectedTextures, Refs.INSTANCE.ConnectedProperties, Refs.INSTANCE.getConnectedTexture,
            Refs.INSTANCE.CTblockProperties, Refs.INSTANCE.CTtileProperties, Refs.INSTANCE.CPtileIcons,
            Refs.INSTANCE.CPmatchBlocks, Refs.INSTANCE.CPmatchTileIcons
        );
    }

    @SuppressWarnings("unchecked")
    public static Iterable<Object> connectedProperties() {
        Set<Object> result = new HashSet<Object>();
        Object[][] blockProps = (Object[][]) Refs.INSTANCE.CTblockProperties.getStatic();
        if (blockProps != null) {
            for (Object[] cpArray : blockProps) {
                if (cpArray == null) continue;
                for (Object cp : cpArray) if (cp != null) result.add(cp);
            }
        }
        Object[][] tileProps = (Object[][]) Refs.INSTANCE.CTtileProperties.getStatic();
        if (tileProps != null) {
            for (Object[] cpArray : tileProps) {
                if (cpArray == null) continue;
                for (Object cp : cpArray) if (cp != null) result.add(cp);
            }
        }
        return result;
    }

    public static boolean matchesBlock(Object self, Block block) {
        int[] ids = (int[]) Refs.INSTANCE.CPmatchBlocks.get(self);
        return ids != null && contains(ids, Block.getIdFromBlock(block));
    }

    public static boolean matchesIcon(Object self, IIcon icon) {
        IIcon[] icons = (IIcon[]) Refs.INSTANCE.CPmatchTileIcons.get(self);
        return icons != null && contains(icons, icon);
    }

    public static Collection<IIcon> getAllCTM(Block block) {
        Set<IIcon> result = new HashSet<IIcon>();
        for (Object cp : connectedProperties()) {
            if (matchesBlock(cp, block)) {
                IIcon[] icons = (IIcon[]) Refs.INSTANCE.CPtileIcons.get(cp);
                if (icons != null) {
                    for (IIcon icon : icons) result.add(icon);
                }
            }
        }
        return result;
    }

    public static Collection<IIcon> getAllCTM(IIcon icon) {
        Set<IIcon> result = new HashSet<IIcon>();
        for (Object cp : connectedProperties()) {
            if (matchesIcon(cp, icon)) {
                IIcon[] icons = (IIcon[]) Refs.INSTANCE.CPtileIcons.get(cp);
                if (icons != null) {
                    for (IIcon found : icons) result.add(found);
                }
            }
        }
        return result;
    }
}

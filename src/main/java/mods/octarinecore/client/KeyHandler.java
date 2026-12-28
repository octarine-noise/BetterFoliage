package mods.octarinecore.client;

import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;

import java.util.function.Consumer;

public class KeyHandler {

    public final String modId;
    public final int defaultKey;
    public final String lang;
    public final Consumer<InputEvent.KeyInputEvent> action;
    public final KeyBinding keyBinding;

    public KeyHandler(String modId, int defaultKey, String lang, Consumer<InputEvent.KeyInputEvent> action) {
        this.modId = modId;
        this.defaultKey = defaultKey;
        this.lang = lang;
        this.action = action;
        this.keyBinding = new KeyBinding(lang, defaultKey, modId);
        ClientRegistry.registerKeyBinding(keyBinding);
        FMLCommonHandler.instance().bus().register(this);
    }

    @SubscribeEvent
    public void handleKeyPress(InputEvent.KeyInputEvent event) {
        if (keyBinding.isPressed()) action.accept(event);
    }
}

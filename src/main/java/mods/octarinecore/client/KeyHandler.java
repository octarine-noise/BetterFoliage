package mods.octarinecore.client;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;
import net.minecraft.client.settings.KeyBinding;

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

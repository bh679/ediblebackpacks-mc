package games.brennan.ediblebackpacks.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets {@code BackpackEffectPlacement} draw the effect stack early, behind the backpack panels. */
@Mixin(EffectRenderingInventoryScreen.class)
public interface EffectRenderingInventoryScreenInvoker {

    @Invoker("renderEffects")
    void ediblebackpacks$renderEffects(GuiGraphics guiGraphics, int mouseX, int mouseY);
}

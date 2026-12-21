package games.brennan.ediblebackpacks.mixin;

import games.brennan.ediblebackpacks.client.BackpackEffectPlacement;
import games.brennan.ediblebackpacks.menu.EffectPlacement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.world.entity.player.Player;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lifts the mob-effect stack above the right backpack panel, and spaces its entries to the height available.
 *
 * <p>Every y in the effect renderer is derived from {@code this.topPos}, and
 * NeoForge's {@link net.neoforged.neoforge.client.event.ScreenEvent.RenderInventoryMobEffects}
 * only exposes the horizontal offset — so the vertical move has to come from
 * redirecting those four reads. The tooltip hit-test in {@code renderEffects}
 * is one of them, which is what keeps hovering aligned with the icons.</p>
 *
 * <p>Vanilla draws the stack last, over the whole screen. While the panels are in
 * play {@link BackpackEffectPlacement#drawBehind} draws it earlier instead, just
 * before the panels, so where the stack has nowhere to go but onto a panel the
 * slots sit on top of it. This cancels vanilla's late call in that case.</p>
 */
@Mixin(EffectRenderingInventoryScreen.class)
public class EffectRenderingInventoryScreenMixin {

    @Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
    private void ediblebackpacks$skipLateEffects(GuiGraphics guiGraphics, int mouseX, int mouseY, CallbackInfo ci) {
        if (BackpackEffectPlacement.drawingBehind()) return;
        if (BackpackEffectPlacement.resolve((EffectRenderingInventoryScreen<?>) (Object) this) != null) {
            ci.cancel();
        }
    }

    @Redirect(
        method = {"renderEffects", "renderBackgrounds", "renderIcons", "renderLabels"},
        at = @At(value = "FIELD",
                 target = "Lnet/minecraft/client/gui/screens/inventory/EffectRenderingInventoryScreen;topPos:I",
                 opcode = Opcodes.GETFIELD))
    private int ediblebackpacks$effectStackTop(EffectRenderingInventoryScreen<?> screen) {
        return BackpackEffectPlacement.list(screen).top();
    }

    /** Vanilla's spacing for five effects or fewer. The first 33 in the method; the other is a hover width. */
    @ModifyConstant(method = "renderEffects", constant = @Constant(intValue = EffectPlacement.FULL_STRIDE, ordinal = 0))
    private int ediblebackpacks$shortStackStride(int vanilla) {
        return ediblebackpacks$stride();
    }

    /**
     * Past five effects vanilla spaces entries {@code 132 / (active - 1)} apart, counting hidden effects and
     * ignoring the screen height. Handing it {@code stride * (active - 1)} makes that come out as our stride.
     */
    @ModifyConstant(method = "renderEffects", constant = @Constant(intValue = 132))
    private int ediblebackpacks$longStackSpan(int vanilla) {
        Player player = Minecraft.getInstance().player;
        return player == null ? vanilla : ediblebackpacks$stride() * (player.getActiveEffects().size() - 1);
    }

    @Unique
    private int ediblebackpacks$stride() {
        return BackpackEffectPlacement.list((EffectRenderingInventoryScreen<?>) (Object) this).stride();
    }
}

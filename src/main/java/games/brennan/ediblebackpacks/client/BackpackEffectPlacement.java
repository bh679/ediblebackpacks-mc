package games.brennan.ediblebackpacks.client;

import games.brennan.ediblebackpacks.EdibleBackpacks;
import games.brennan.ediblebackpacks.menu.EffectPlacement;
import games.brennan.ediblebackpacks.mixin.EffectRenderingInventoryScreenInvoker;
import games.brennan.ediblebackpacks.registry.ModAttachments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectRenderingInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Keeps the vanilla mob-effect stack clear of the right backpack panel.
 *
 * <p>The horizontal half of the move goes through NeoForge's
 * {@link ScreenEvent.RenderInventoryMobEffects}; the vertical half and the
 * spacing have no event, so {@code EffectRenderingInventoryScreenMixin} takes those
 * from {@link #list}. Both sides end in {@link #resolve} rather than
 * sharing state, so they cannot disagree about where the stack ended up.</p>
 */
@EventBusSubscriber(modid = EdibleBackpacks.MOD_ID, value = Dist.CLIENT)
public final class BackpackEffectPlacement {

    /** True only while {@link #drawBehind} is running vanilla's effect renderer. */
    private static boolean drawingBehind;

    private BackpackEffectPlacement() {}

    /** Lets the mixin tell EB's early draw apart from vanilla's late one. */
    public static boolean drawingBehind() {
        return drawingBehind;
    }

    /**
     * Draws the effect stack now, before the backpack panels, so the panels cover it wherever
     * the two overlap. Call from the background render, ahead of the panel chrome; vanilla's
     * own (later) call is then skipped by the mixin. Does nothing when the panels are not in
     * play, leaving vanilla to draw as usual.
     */
    public static void drawBehind(AbstractContainerScreen<?> screen, GuiGraphics g, int mouseX, int mouseY) {
        if (!(screen instanceof EffectRenderingInventoryScreen<?>)) return;
        if (resolve(screen) == null) return;
        // An effect tucked under a slot must not pop its tooltip over the slot being pointed at.
        boolean overSlot = screen.getSlotUnderMouse() != null;
        drawingBehind = true;
        try {
            ((EffectRenderingInventoryScreenInvoker) screen).ediblebackpacks$renderEffects(
                g, overSlot ? Integer.MIN_VALUE / 2 : mouseX, overSlot ? Integer.MIN_VALUE / 2 : mouseY);
            // Text is batched and would otherwise be drawn at the end of the frame.
            g.flush();
        } finally {
            drawingBehind = false;
        }
    }

    @SubscribeEvent
    public static void onRenderInventoryMobEffects(ScreenEvent.RenderInventoryMobEffects event) {
        if (!(event.getScreen() instanceof InventoryScreen screen)) return;
        EffectPlacement.Placement placement = resolve(screen);
        if (placement == null) return;
        event.setHorizontalOffset(placement.left());
        event.setCompact(placement.compact());
    }

    /**
     * Where this screen's effect stack belongs, or {@code null} when the panels
     * are not in play and vanilla's own placement should stand.
     */
    public static EffectPlacement.Placement resolve(AbstractContainerScreen<?> screen) {
        if (!(screen instanceof InventoryScreen)) return null;
        // Follow the layout the panels were drawn in this frame (resolved in the background
        // render, before the effects draw). With the recipe book open both panels move right
        // of the GUI — straight into the effect strip — so the stack dodges them there too.
        // Closed or hidden panels draw nothing, so vanilla's placement stands.
        boolean bookMode;
        switch (BackpackPanelLayout.mode()) {
            case NORMAL -> bookMode = false;
            case BOOK -> bookMode = true;
            default -> { return null; }
        }

        Player player = Minecraft.getInstance().player;
        if (player == null) return null;
        int unlocked = player.getData(ModAttachments.BACKPACK).unlocked();
        if (!EffectPlacement.panelsPresent(unlocked, bookMode)) return null;

        int count = shownEffects(player);
        if (count <= 0) return null;

        int vanillaLeft = vanillaLeft(screen);
        return EffectPlacement.resolve(screen.getGuiLeft(), screen.getGuiTop(), screen.width, screen.height,
                                       vanillaLeft, vanillaCompact(screen, vanillaLeft), unlocked, count, bookMode);
    }

    /**
     * Where this screen's effect stack is drawn and how far apart its entries are, whether or not
     * a panel is in play. Host mods that need to know where the stack is should ask this.
     */
    public static EffectPlacement.Placement list(EffectRenderingInventoryScreen<?> screen) {
        EffectPlacement.Placement dodging = resolve(screen);
        if (dodging != null) return dodging;
        Player player = Minecraft.getInstance().player;
        int count = player == null ? 0 : shownEffects(player);
        int left = vanillaLeft(screen);
        return EffectPlacement.unobstructed(left, screen.getGuiTop(), screen.height, vanillaCompact(screen, left), count);
    }

    /** Effects the stack shows. Hidden ones are active but draw nothing, so they take no space. */
    private static int shownEffects(Player player) {
        int count = 0;
        for (MobEffectInstance effect : player.getActiveEffects()) {
            if (ClientHooks.shouldRenderEffect(effect)) count++;
        }
        return count;
    }

    private static int vanillaLeft(AbstractContainerScreen<?> screen) {
        return screen.getGuiLeft() + screen.getXSize() + 2;
    }

    private static boolean vanillaCompact(AbstractContainerScreen<?> screen, int left) {
        return screen.width - left < EffectPlacement.WIDE;
    }
}

package games.brennan.ediblebackpacks.menu;

/**
 * Where the vanilla mob-effect stack goes once a backpack panel is occupying
 * the strip it normally renders into: the RIGHT panel normally, or EITHER panel
 * while the recipe book is open (book mode moves both panels right of the GUI —
 * see {@link BackpackLayout#slotX(int, boolean)}). No Minecraft imports —
 * unit-tested.
 *
 * <p>Vanilla draws the stack at {@code leftPos + imageWidth + 2}, starting at
 * {@code topPos} and running down — exactly through the right panel. Entries are
 * squeezed together only when the height available runs out. In preference order:</p>
 *
 * <ol>
 *   <li>Lift the whole stack so it sits <b>above</b> the panel's top edge, at full spacing.</li>
 *   <li>Slide it sideways past the panel's outer edge (compact when what is left is
 *       narrower than a full-size entry), using the whole screen height.</li>
 *   <li>With no room beside, squeeze it above the panel, no tighter than vanilla would.</li>
 *   <li>If nothing fits, push it as high as the screen allows and accept that
 *       the tail overlaps — there is nowhere else for it to go.</li>
 * </ol>
 */
public final class EffectPlacement {

    /** Height of one vanilla effect entry (its background sprite). */
    public static final int ENTRY = 32;
    /** Width of a full-size entry — icon plus name and duration. */
    public static final int WIDE = 120;
    /** Width of a compact, icon-only entry; also the least room worth sliding into. */
    public static final int NARROW = 32;
    /** Breathing room between the stack and the panel it is dodging. */
    public static final int GAP = 2;
    /** The stack never goes higher than this, however tall it is. */
    public static final int MIN_TOP = 2;

    /** Vanilla's spacing between entries: one entry plus a 1px gap. */
    public static final int FULL_STRIDE = 33;
    /** Vanilla squeezes any stack longer than this ... */
    private static final int UNSQUEEZED_MAX = 5;
    /** ... so the last entry starts this far down. */
    private static final int SQUEEZED_SPAN = 132;

    private EffectPlacement() {}

    /** Resolved screen position for the stack. {@code compact} = icon-only entries; {@code stride} = per-entry spacing. */
    public record Placement(int left, int top, boolean compact, int stride) {}

    /** Vanilla's per-entry stride: 33px, compressed once more than 5 effects are active, whatever the screen height. */
    public static int stride(int count) {
        return count > UNSQUEEZED_MAX ? SQUEEZED_SPAN / (count - 1) : FULL_STRIDE;
    }

    /** The widest per-entry stride, up to full spacing, that fits {@code count} entries in {@code height}. */
    public static int strideWithin(int count, int height) {
        if (count <= 1) return FULL_STRIDE;
        return Math.max(1, Math.min(FULL_STRIDE, (height - ENTRY) / (count - 1)));
    }

    /** Total height a stack of {@code count} entries covers at vanilla's stride. */
    public static int stackHeight(int count) {
        return stackHeight(count, stride(count));
    }

    /** Total height a stack of {@code count} entries covers at {@code stride}. */
    public static int stackHeight(int count, int stride) {
        return count <= 0 ? 0 : (count - 1) * stride + ENTRY;
    }

    /**
     * A stack with nothing in its way: level with the GUI, moved up only as far as it must to stay
     * on screen, and squeezed only once it fills the whole screen height.
     */
    public static Placement unobstructed(int left, int guiTop, int screenHeight, boolean compact, int count) {
        int stride = strideWithin(count, screenHeight - 2 * MIN_TOP);
        int lowestTop = screenHeight - MIN_TOP - stackHeight(count, stride);
        return new Placement(left, Math.max(MIN_TOP, Math.min(guiTop, lowestTop)), compact, stride);
    }

    /** True when the right panel has any slots and therefore covers the effect strip. */
    public static boolean rightPanelPresent(int unlocked) {
        return BackpackLayout.unlockedOnPanel(unlocked, true) > 0;
    }

    /**
     * True when any panel sits in the effect strip. In book mode both panels are right of the
     * GUI, so a single unlocked slot — even one on the left panel — is enough.
     */
    public static boolean panelsPresent(int unlocked, boolean bookMode) {
        return bookMode
            ? BackpackLayout.unlockedOnPanel(unlocked, false) > 0
            : rightPanelPresent(unlocked);
    }

    /** Screen y of the top edge of the right panel's chrome. */
    public static int panelTop(int guiTop) {
        return guiTop + BackpackLayout.Y0 - BackpackLayout.BORDER;
    }

    /** Screen x of the right panel's outer edge; {@code guiLeft} when the panel is empty. */
    public static int panelRight(int guiLeft, int unlocked) {
        return panelRight(guiLeft, unlocked, false);
    }

    /**
     * Screen x of the outer edge of whatever sits in the effect strip — the right panel, or in
     * book mode both panels side by side; {@code guiLeft} when nothing does.
     */
    public static int panelRight(int guiLeft, int unlocked, boolean bookMode) {
        if (!panelsPresent(unlocked, bookMode)) return guiLeft;
        return guiLeft + BackpackLayout.rightExtent(unlocked, bookMode);
    }

    /** True when the whole stack, at full spacing, clears the panel's top edge without leaving the screen. */
    public static boolean fitsAbove(int guiTop, int count) {
        return count > 0 && panelTop(guiTop) - GAP - stackHeight(count, FULL_STRIDE) >= MIN_TOP;
    }

    /** {@link #resolve(int, int, int, int, int, boolean, int, int, boolean)} for the normal layout. */
    public static Placement resolve(int guiLeft, int guiTop, int screenWidth, int screenHeight,
                                    int vanillaLeft, boolean vanillaCompact,
                                    int unlocked, int count) {
        return resolve(guiLeft, guiTop, screenWidth, screenHeight, vanillaLeft, vanillaCompact, unlocked, count, false);
    }

    /**
     * @param vanillaLeft   x vanilla picked ({@code leftPos + imageWidth + 2})
     * @param vanillaCompact whether vanilla picked compact entries for that x
     * @param unlocked      the player's unlocked backpack-slot count
     * @param count         effects shown in the stack (hidden ones take no space)
     * @param bookMode      recipe book open: both panels sit right of the GUI
     */
    public static Placement resolve(int guiLeft, int guiTop, int screenWidth, int screenHeight,
                                    int vanillaLeft, boolean vanillaCompact,
                                    int unlocked, int count, boolean bookMode) {
        if (count <= 0 || !panelsPresent(unlocked, bookMode)) {
            return unobstructed(vanillaLeft, guiTop, screenHeight, vanillaCompact, count);
        }
        if (fitsAbove(guiTop, count)) {
            return above(guiTop, vanillaLeft, vanillaCompact, count, FULL_STRIDE);
        }
        int aside = panelRight(guiLeft, unlocked, bookMode) + GAP;
        int room = screenWidth - aside;
        if (room >= NARROW) {
            return unobstructed(aside, guiTop, screenHeight, room < WIDE, count);
        }
        int squeezed = strideWithin(count, panelTop(guiTop) - GAP - MIN_TOP);
        if (squeezed >= stride(count) && panelTop(guiTop) - GAP - stackHeight(count, squeezed) >= MIN_TOP) {
            return above(guiTop, vanillaLeft, vanillaCompact, count, squeezed);
        }
        return new Placement(vanillaLeft, MIN_TOP, vanillaCompact, stride(count));
    }

    /** A stack whose last entry ends just above the panel. */
    private static Placement above(int guiTop, int left, boolean compact, int count, int stride) {
        return new Placement(left, panelTop(guiTop) - GAP - stackHeight(count, stride), compact, stride);
    }
}

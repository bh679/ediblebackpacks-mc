package games.brennan.ediblebackpacks;

import games.brennan.ediblebackpacks.menu.BackpackLayout;
import games.brennan.ediblebackpacks.menu.EffectPlacement;
import games.brennan.ediblebackpacks.menu.EffectPlacement.Placement;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EffectPlacementTest {

    /** A roomy window: 640×400 with the 176×166 GUI centred. */
    private static final int WIDE_SCREEN = 640;
    private static final int TALL_GUI_TOP = (400 - 166) / 2;   // 117
    /** A cramped window: the GUI nearly fills the height. */
    private static final int SHORT_GUI_TOP = 10;
    private static final int SHORT_SCREEN_H = 186;
    /** The smallest usual window, 427x240, with the GUI centred. */
    private static final int SMALL_H = 240;
    private static final int SMALL_GUI_TOP = 37;

    private static int vanillaLeft(int guiLeft) {
        return guiLeft + 176 + 2;
    }

    @Test
    void leavesVanillaAloneWithNoRightPanelSlots() {
        int guiLeft = 100;
        // 54 unlocked fills the LEFT panel exactly; the right one is still empty.
        assertFalse(EffectPlacement.rightPanelPresent(54));
        Placement p = EffectPlacement.resolve(guiLeft, TALL_GUI_TOP, WIDE_SCREEN, 400,
                                              vanillaLeft(guiLeft), false, 54, 3);
        assertEquals(vanillaLeft(guiLeft), p.left());
        assertEquals(TALL_GUI_TOP, p.top());
    }

    @Test
    void leavesVanillaAloneWithNoEffects() {
        int guiLeft = 100;
        Placement p = EffectPlacement.resolve(guiLeft, TALL_GUI_TOP, WIDE_SCREEN, 400,
                                              vanillaLeft(guiLeft), false, 60, 0);
        assertEquals(TALL_GUI_TOP, p.top());
    }

    @Test
    void liftsTheStackClearOfThePanelTop() {
        int guiLeft = 100;
        int count = 2;
        Placement p = EffectPlacement.resolve(guiLeft, TALL_GUI_TOP, WIDE_SCREEN, 400,
                                              vanillaLeft(guiLeft), false, 60, count);
        // Stays in vanilla's column, but the whole stack now ends above the panel.
        assertEquals(vanillaLeft(guiLeft), p.left());
        assertTrue(p.top() + EffectPlacement.stackHeight(count)
                       <= EffectPlacement.panelTop(TALL_GUI_TOP),
                   "stack still reaches into the panel");
        assertTrue(p.top() >= EffectPlacement.MIN_TOP, "stack pushed off the top of the screen");
    }

    @Test
    void slidesPastThePanelWhenTheScreenIsTooShort() {
        int guiLeft = 100;
        assertFalse(EffectPlacement.fitsAbove(SHORT_GUI_TOP, 4));
        Placement p = EffectPlacement.resolve(guiLeft, SHORT_GUI_TOP, WIDE_SCREEN, SHORT_SCREEN_H,
                                              vanillaLeft(guiLeft), false, 108, 4);
        assertEquals(SHORT_GUI_TOP, p.top(), "vertical position should be vanilla's again");
        assertTrue(p.left() >= EffectPlacement.panelRight(guiLeft, 108),
                   "stack still overlaps the panel");
    }

    @Test
    void goesCompactWhenTheStripLeftBesideThePanelIsNarrow() {
        int guiLeft = 100;
        int screenWidth = EffectPlacement.panelRight(guiLeft, 108) + EffectPlacement.GAP
                          + EffectPlacement.NARROW;
        Placement p = EffectPlacement.resolve(guiLeft, SHORT_GUI_TOP, screenWidth, SHORT_SCREEN_H,
                                              vanillaLeft(guiLeft), false, 108, 4);
        assertTrue(p.compact());
        assertEquals(screenWidth - EffectPlacement.NARROW, p.left());
    }

    @Test
    void pushesToTheTopWhenThereIsRoomNeitherAboveNorBeside() {
        int guiLeft = 100;
        int screenWidth = EffectPlacement.panelRight(guiLeft, 108) + 1;
        Placement p = EffectPlacement.resolve(guiLeft, SHORT_GUI_TOP, screenWidth, SHORT_SCREEN_H,
                                              vanillaLeft(guiLeft), false, 108, 6);
        assertEquals(vanillaLeft(guiLeft), p.left());
        assertEquals(EffectPlacement.MIN_TOP, p.top());
    }

    @Test
    void panelRightEdgeTracksTheUnlockedColumns() {
        int guiLeft = 0;
        // One right-panel slot ⇒ one column of chrome.
        assertEquals(BackpackLayout.RIGHT_INNER_X + BackpackLayout.SLOT + BackpackLayout.BORDER,
                     EffectPlacement.panelRight(guiLeft, BackpackLayout.PANEL_SLOTS + 1));
        // Fully unlocked ⇒ all six columns.
        assertEquals(BackpackLayout.RIGHT_INNER_X + 6 * BackpackLayout.SLOT + BackpackLayout.BORDER,
                     EffectPlacement.panelRight(guiLeft, BackpackLayout.MAX_SLOTS));
        // No right-panel slots ⇒ no panel to dodge.
        assertEquals(guiLeft, EffectPlacement.panelRight(guiLeft, BackpackLayout.PANEL_SLOTS));
    }

    // --- Recipe book open: both panels sit right of the GUI ---

    @Test
    void bookModeDodgesLeftPanelSlotsToo() {
        int guiLeft = 300;   // the book has pushed the GUI right
        // 20 slots, all on the LEFT panel — which book mode draws right of the GUI.
        assertFalse(EffectPlacement.panelsPresent(20, false));
        assertTrue(EffectPlacement.panelsPresent(20, true));
        Placement p = EffectPlacement.resolve(guiLeft, TALL_GUI_TOP, 1000, 400,
                                              vanillaLeft(guiLeft), false, 20, 3, true);
        assertTrue(p.top() + EffectPlacement.stackHeight(3)
                       <= EffectPlacement.panelTop(TALL_GUI_TOP),
                   "stack still covers the book-mode panels");
    }

    @Test
    void bookModeLeavesVanillaAloneWithNoSlots() {
        assertFalse(EffectPlacement.panelsPresent(0, true));
        Placement p = EffectPlacement.resolve(100, TALL_GUI_TOP, WIDE_SCREEN, 400,
                                              vanillaLeft(100), false, 0, 3, true);
        assertEquals(TALL_GUI_TOP, p.top());
        assertEquals(vanillaLeft(100), p.left());
    }

    @Test
    void bookModeSlidesPastBothPanels() {
        int guiLeft = 200;
        int screenWidth = 1000;
        Placement p = EffectPlacement.resolve(guiLeft, SHORT_GUI_TOP, screenWidth, SHORT_SCREEN_H,
                                              vanillaLeft(guiLeft), false, 108, 4, true);
        assertEquals(SHORT_GUI_TOP, p.top());
        // Twelve columns side by side, not just the right panel's six.
        assertEquals(guiLeft + BackpackLayout.rightExtent(108, true) + EffectPlacement.GAP, p.left());
        assertTrue(p.left() > EffectPlacement.panelRight(guiLeft, 108),
                   "only dodged the normal-layout right panel");
    }

    @Test
    void bookModePanelRightTracksTheLeftPanelColumns() {
        // 10 slots on the left panel ⇒ two columns, right of the GUI.
        assertEquals(BackpackLayout.RIGHT_INNER_X + 2 * BackpackLayout.SLOT + BackpackLayout.BORDER,
                     EffectPlacement.panelRight(0, 10, true));
        // Normal layout: the left panel is not in the strip.
        assertEquals(0, EffectPlacement.panelRight(0, 10, false));
    }

    // --- Spacing: squeezed only when the height runs out ---

    private static void assertOnScreen(Placement p, int count, int screenHeight) {
        assertTrue(p.top() >= EffectPlacement.MIN_TOP, "off the top");
        assertTrue(p.top() + EffectPlacement.stackHeight(count, p.stride()) <= screenHeight - EffectPlacement.MIN_TOP,
                   "off the bottom");
    }

    @Test
    void shortStacksStayLevelWithTheGuiAtFullSpacing() {
        assertEquals(new Placement(280, SMALL_GUI_TOP, true, 33),
                     EffectPlacement.unobstructed(280, SMALL_GUI_TOP, SMALL_H, true, 4));
        assertEquals(33, EffectPlacement.unobstructed(280, SMALL_GUI_TOP, SMALL_H, true, 0).stride());
    }

    @Test
    void sixEffectsAreNotSqueezedWhenTheyFit() {
        Placement p = EffectPlacement.unobstructed(280, SMALL_GUI_TOP, SMALL_H, true, 6);
        assertEquals(33, p.stride());
        assertOnScreen(p, 6, SMALL_H);
    }

    @Test
    void longStacksFillTheHeightBeforeSqueezing() {
        Placement p = EffectPlacement.unobstructed(280, SMALL_GUI_TOP, SMALL_H, true, 11);
        assertEquals((240 - 4 - 32) / 10, p.stride());
        assertOnScreen(p, 11, SMALL_H);
        // The same stack on a tall screen has room.
        Placement tall = EffectPlacement.unobstructed(280, 157, 480, true, 11);
        assertEquals(33, tall.stride());
        assertOnScreen(tall, 11, 480);
    }

    @Test
    void movesUpOnlyAsFarAsNeeded() {
        Placement p = EffectPlacement.unobstructed(280, 97, 360, false, 9);
        assertEquals(33, p.stride());
        assertEquals(360 - 2 - (8 * 33 + 32), p.top());
    }

    @Test
    void besideThePanelUsesTheWholeHeight() {
        Placement p = EffectPlacement.resolve(100, 97, WIDE_SCREEN, 360, vanillaLeft(100), false, 108, 9);
        assertEquals(33, p.stride());
        assertTrue(p.left() >= EffectPlacement.panelRight(100, 108));
        assertOnScreen(p, 9, 360);
    }

    @Test
    void squeezesAboveThePanelWhenThereIsNoRoomBeside() {
        int screenWidth = EffectPlacement.panelRight(100, 108) + 1;
        int guiTop = 180;
        Placement p = EffectPlacement.resolve(100, guiTop, screenWidth, 526, vanillaLeft(100), false, 108, 7);
        assertTrue(p.stride() < 33 && p.stride() >= EffectPlacement.stride(7));
        assertTrue(p.top() >= EffectPlacement.MIN_TOP);
        assertTrue(p.top() + EffectPlacement.stackHeight(7, p.stride()) <= EffectPlacement.panelTop(guiTop));
    }

    @Test
    void neverStacksEntriesExactlyOnTopOfEachOther() {
        assertEquals(1, EffectPlacement.strideWithin(1000, 240));
    }

    @Test
    void stackHeightMatchesVanillaStride() {
        assertEquals(32, EffectPlacement.stackHeight(1));
        assertEquals(33 * 4 + 32, EffectPlacement.stackHeight(5));
        // Past 5 effects vanilla compresses the stride to keep the stack bounded.
        assertEquals(132 / 5, EffectPlacement.stride(6));
        assertTrue(EffectPlacement.stackHeight(6) < EffectPlacement.stackHeight(5) + 33);
    }
}

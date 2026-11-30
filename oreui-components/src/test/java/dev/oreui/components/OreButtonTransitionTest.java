package dev.oreui.components;

import dev.oreui.theme.ButtonVariant;
import dev.oreui.theme.ColorRole;
import dev.oreui.theme.ControlState;
import dev.oreui.theme.OreTokens;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class OreButtonTransitionTest {
    @Test
    void hoverBlendsAndSettlesOverBaseMotion() {
        ComponentContext context = TestFixtures.context();
        OreButton button = button(context);
        ColorRole baseRole = context.theme().state(ButtonVariant.PRIMARY, ControlState.DEFAULT).background();
        ColorRole hoverRole = context.theme().state(ButtonVariant.PRIMARY, ControlState.HOVER).background();
        int base = button.color(baseRole);

        button.setHovered(true);
        button.update(0.07f);
        int midway = button.color(hoverRole);
        assertNotEquals(base, midway);
        assertNotEquals(OreTokens.DARK.color(hoverRole), midway);

        button.update(0.1f);
        assertEquals(OreTokens.DARK.color(hoverRole), button.color(hoverRole));
    }

    @Test
    void pressedColorAndOffsetAreImmediate() {
        ComponentContext context = TestFixtures.context();
        OreButton button = button(context);
        ColorRole pressedRole = context.theme().state(ButtonVariant.PRIMARY, ControlState.PRESSED).background();
        button.setHovered(true);
        button.update(0.2f);
        assertEquals(ControlState.HOVER, button.state());

        button.pointerDown(1f, 1f);
        assertEquals(ControlState.PRESSED, button.state());
        button.update(0f);

        assertEquals(OreTokens.DARK.color(pressedRole), button.color(pressedRole));
    }

    private static OreButton button(ComponentContext context) {
        OreButton button = new OreButton(context, ButtonVariant.PRIMARY, ControlSize.MD,
                TestFixtures.text("Go"), () -> {
                });
        button.style().width(100f).height(20f);
        button.layoutNode().frame().set(0f, 0f, 100f, 20f);
        button.syncFrames();
        return button;
    }
}
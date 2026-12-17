package dev.hiore.components;

import dev.hiore.api.SceneSize;
import dev.hiore.components.platform.IInputEvent;
import dev.hiore.components.platform.InputEvent;
import dev.hiore.components.scene.SceneBuilder;
import dev.hiore.components.scene.SceneInstance;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.theme.ButtonVariant;
import dev.hiore.theme.SizeToken;

import dev.hiore.theme.TypeRole;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Phase26Test {
    @Test
    void sceneBuilderReachesEveryWidgetAndInstantiates() {
        SceneBuilder builder = SceneBuilder.create(SceneSize.LARGE)
                .label("label")
                .divider(Orientation.HORIZONTAL)
                .icon(OreIcons.CHECK, SizeToken.ICON_SM)
                .surface(SurfaceVariant.PANEL, SizeToken.MODAL_W_SM, SizeToken.BADGE_HEIGHT,
                        SceneBuilder.column().label("inside"))
                .button("button", ButtonVariant.PRIMARY, ControlSize.MD, () -> {
                })
                .toggle(true)
                .choiceBox(ChoiceMode.CHECKBOX_MULTI, true)
                .slider(0.5f)
                .progressBar(ProgressStyle.CONTINUOUS, 0.5f)
                .textField("text")
                .spinner()
                .badge("badge", BadgeSeverity.INFO)
                .keybind(KeyConflictPolicy.WARN, KeyCodes.A)
                .tabs(Orientation.HORIZONTAL, "one", "two")
                .tabView(OreTabs.TabPlacement.TOP, List.of("page"),
                        List.of(SceneBuilder.column().label("content")))
                .segmentedControl(Orientation.HORIZONTAL, "a", "b")
                .accordion("title", "body")
                .dropdown(DropdownSize.STANDARD, "a", "b")
                .scrollPane(ScrollBarPolicy.AUTO, SceneBuilder.column().label("scroll"))
                .virtualList(20f, List.of("row 1", "row 2"))
                .modal(ModalSize.DIALOG_MD, "modal", "body")
                .tooltip("tooltip", TooltipPlacement.TOP)
                .toast("toast", ToastSeverity.INFO)
                .contextMenu(List.of(new ContextMenuEntry(
                        new LiteralText("rename"), false, () -> {
                        })))
                .itemSlot(1, false, 0, 0)
                .itemGrid(9, 1, 2)
                .fluidSlot(0.5f)
                .entityPreview()
                .panelFrame("frame", SceneBuilder.column().label("panel"));

        assertEquals(30, builder.widgetCount());
        SceneInstance instance = builder.build().instantiate(TestFixtures.context());
        assertEquals(28, instance.tree().root().children().size());
        assertEquals(1, instance.tree().overlayManager().overlays().size());
    }

    @Test
    void arrowKeysMoveFocusSpatially() {
        ComponentContext context = TestFixtures.context();
        OreSurface root = new OreSurface(context, SurfaceVariant.PANEL);
        OreButton first = button(context, "first");
        OreButton second = button(context, "second");
        root.addChild(first);
        root.addChild(second);
        ComponentTree tree = new ComponentTree(root);
        tree.layout(new Rect2f(0f, 0f, 200f, 200f));

        assertSame(first, tree.focused());
        assertTrue(tree.dispatch(key(KeyCodes.DOWN)));
        assertSame(second, tree.focused());
    }

    @Test
    void escapeClosesTopModalOnly() {
        ComponentContext context = TestFixtures.context();
        OreSurface root = new OreSurface(context, SurfaceVariant.PANEL);
        ComponentTree tree = new ComponentTree(root);
        OreModal modal = new OreModal(context, TestFixtures.text("title"),
                TestFixtures.text("body"), ModalSize.DIALOG_MD);
        modal.setOpen(true);
        tree.overlayManager().push(modal, OverlayManager.Layer.MODAL);

        assertTrue(tree.dispatch(key(KeyCodes.ESCAPE)));
        assertFalse(modal.isOpen());
        assertEquals(0, tree.overlayManager().overlays().size());
        assertFalse(tree.dispatch(key(KeyCodes.ESCAPE)));
    }

    @Test
    void tooltipIsUniqueAndToastQueueIsBounded() {
        ComponentContext context = TestFixtures.context();
        OreSurface root = new OreSurface(context, SurfaceVariant.PANEL);
        ComponentTree tree = new ComponentTree(root);

        tree.overlayManager().push(new OreTooltip(context, TestFixtures.text("a"), TooltipPlacement.TOP),
                OverlayManager.Layer.TOOLTIP);
        tree.overlayManager().push(new OreTooltip(context, TestFixtures.text("b"), TooltipPlacement.TOP),
                OverlayManager.Layer.TOOLTIP);
        assertEquals(1, count(tree.overlayManager().overlays(), OreTooltip.class));

        for (int i = 0; i < 5; i++) {
            tree.overlayManager().push(new OreToast(context, TestFixtures.text("toast " + i),
                    ToastSeverity.INFO), OverlayManager.Layer.TOAST);
        }
        assertTrue(count(tree.overlayManager().overlays(), OreToast.class) <= 3);

        tree.overlayManager().push(new OreToast(context, TestFixtures.text("toast 0"),
                ToastSeverity.INFO), OverlayManager.Layer.TOAST);
        tree.overlayManager().push(new OreToast(context, TestFixtures.text("critical"),
                ToastSeverity.ERROR), OverlayManager.Layer.TOAST);
        long errors = tree.overlayManager().overlays().stream()
                .filter(widget -> widget instanceof OreToast toast
                        && toast.severity() == ToastSeverity.ERROR).count();
        assertEquals(1, errors);
    }

    @Test
    void scrollPaneHandlesAutoHeightAndPageKeys() {
        ComponentContext context = TestFixtures.context();
        OreSurface content = new OreSurface(context, SurfaceVariant.CARD);
        content.style().height(Float.NaN);
        OreScrollPane pane = new OreScrollPane(context, content, ScrollBarPolicy.AUTO);
        pane.style().height(60f);
        pane.layoutNode().frame().set(0f, 0f, 100f, 60f);
        pane.syncFrames();
        pane.scrollBy(20f);
        assertFalse(Float.isNaN(pane.scrollY()));
        assertEquals(0f, pane.scrollY(), 0.01f);

        content.layoutNode().frame().set(0f, 0f, 100f, 200f);
        content.syncFrames();
        assertTrue(pane.keyPressed(KeyCodes.PAGE_DOWN, 0));
        assertEquals(60f, pane.scrollY(), 0.01f);
    }

    @Test
    void estimatedVirtualListUpdatesPrefixSums() {
        ComponentContext context = TestFixtures.context();
        OreVirtualList<String> list = new OreVirtualList<>(context, RowHeightPolicy.ESTIMATED,
                20f, List.of("r0", "r1", "r2", "r3", "r4"),
                (rowContext, value) -> new OreLabel(rowContext, new LiteralText(value),
                        TypeRole.CAPTION, LabelOverflow.CLIP, 100));
        list.setMeasuredHeight(0, 40f);
        assertEquals(120f, list.contentHeight(), 0.01f);
    }

    private static OreButton button(ComponentContext context, String label) {
        return new OreButton(context, ButtonVariant.PRIMARY, ControlSize.MD,
                new LiteralText(label), () -> {
                });
    }

    private static InputEvent key(int code) {
        return new InputEvent(IInputEvent.Kind.KEY_DOWN, 0f, 0f, code, 0, 0);
    }

    private static long count(List<OreWidget> overlays, Class<?> type) {
        return overlays.stream().filter(type::isInstance).count();
    }
}
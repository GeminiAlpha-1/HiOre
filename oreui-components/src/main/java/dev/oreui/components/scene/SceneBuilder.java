package dev.oreui.components.scene;

import dev.oreui.api.OreScene;
import dev.oreui.api.SceneSize;
import dev.oreui.components.AccordionMode;
import dev.oreui.components.BadgeSeverity;
import dev.oreui.components.ChoiceMode;
import dev.oreui.components.ContextMenuEntry;
import dev.oreui.components.ControlSize;
import dev.oreui.components.DropdownSize;
import dev.oreui.components.IWidgetFactory;
import dev.oreui.components.IconKey;
import dev.oreui.components.InputValidation;
import dev.oreui.components.KeyConflictPolicy;
import dev.oreui.components.LabelOverflow;
import dev.oreui.components.LiteralText;
import dev.oreui.components.ModalSize;
import dev.oreui.components.OreAccordion;
import dev.oreui.components.OreBadge;
import dev.oreui.components.OreButton;
import dev.oreui.components.OreChoiceBox;
import dev.oreui.components.OreContextMenu;
import dev.oreui.components.OreDivider;
import dev.oreui.components.OreDropdown;
import dev.oreui.components.OreEntityPreview;
import dev.oreui.components.OreFluidSlot;
import dev.oreui.components.OreIcon;
import dev.oreui.components.OreItemGrid;
import dev.oreui.components.OreItemSlot;
import dev.oreui.components.OreKeybind;
import dev.oreui.components.OreLabel;
import dev.oreui.components.OreModal;
import dev.oreui.components.OrePanelFrame;
import dev.oreui.components.OreProgressBar;
import dev.oreui.components.OreScrollPane;
import dev.oreui.components.OreSegmentedControl;
import dev.oreui.components.OreSlider;
import dev.oreui.components.OreSpinner;
import dev.oreui.components.OreSurface;
import dev.oreui.components.OreTabView;
import dev.oreui.components.OreTabs;
import dev.oreui.components.OreTextField;
import dev.oreui.components.OreToast;
import dev.oreui.components.OreToggle;
import dev.oreui.components.OreTooltip;
import dev.oreui.components.OreVirtualList;
import dev.oreui.components.OreWidget;
import dev.oreui.components.Orientation;
import dev.oreui.components.ProgressStyle;
import dev.oreui.components.RowHeightPolicy;
import dev.oreui.components.ScrollBarPolicy;
import dev.oreui.components.SliderMode;
import dev.oreui.components.SlotStyle;
import dev.oreui.components.SurfaceVariant;
import dev.oreui.components.ToastSeverity;
import dev.oreui.components.TooltipPlacement;
import dev.oreui.components.platform.IGameObjectRenderer.IItemHandle;
import dev.oreui.components.platform.IText;
import dev.oreui.layout.LayoutStyle;
import dev.oreui.theme.Border;
import dev.oreui.theme.ButtonVariant;
import dev.oreui.theme.OreTheme;
import dev.oreui.theme.OreTokens;
import dev.oreui.theme.SizeToken;
import dev.oreui.theme.Space;
import dev.oreui.theme.TypeRole;

import java.util.ArrayList;
import java.util.List;

/**
 * Token-based declarative builder covering all 29 widgets. Inline callbacks are declared next to the
 * widget, so a working screen fits in a handful of lines (P26-2 / ADR-26).
 */
public final class SceneBuilder implements OreScene {
    private static final float MEDIUM_WIDTH = SizeToken.MODAL_W_MD.value();
    private static final float MEDIUM_HEIGHT = SizeToken.MODAL_W_SM.value();
    private static final float LARGE_WIDTH = 480f;
    private static final float LARGE_HEIGHT = SizeToken.MODAL_W_MD.value();
    private static final int CONTENT_WIDTH = SizeToken.MODAL_W_MD.value();

    private final float width;
    private final float height;
    private final List<IWidgetFactory<? extends OreWidget>> entries = new ArrayList<>();
    private OreTheme theme = OreTokens.DARK;
    private Space padding = Space.XS;
    private Space gap = Space.XXS;

    private SceneBuilder(float width, float height) {
        this.width = width;
        this.height = height;
    }

    public static SceneBuilder create(SceneSize size) {
        return size == SceneSize.LARGE
                ? new SceneBuilder(LARGE_WIDTH, LARGE_HEIGHT)
                : new SceneBuilder(MEDIUM_WIDTH, MEDIUM_HEIGHT);
    }

    public static SceneBuilder create(SizeToken width, SizeToken height) {
        return new SceneBuilder(width.value(), height.value());
    }

    /**
     * Nested content root for container widgets; width/height are irrelevant inside a container.
     */
    public static SceneBuilder column() {
        return new SceneBuilder(MEDIUM_WIDTH, MEDIUM_HEIGHT);
    }

    public SceneBuilder theme(OreTheme next) {
        this.theme = next;
        return this;
    }

    public SceneBuilder padding(Space next) {
        this.padding = next;
        return this;
    }

    public SceneBuilder gap(Space next) {
        this.gap = next;
        return this;
    }

    public float width() {
        return width;
    }

    public float height() {
        return height;
    }

    public OreTheme theme() {
        return theme;
    }

    public SceneModel build() {
        return new SceneModel(width, height, theme, padding, gap, entries);
    }

    @Override
    public int widgetCount() {
        return 1 + entries.size();
    }

    private <T extends OreWidget> SceneBuilder add(IWidgetFactory<T> factory) {
        entries.add(factory);
        return this;
    }

    private static List<IText> toTexts(String... labels) {
        List<IText> texts = new ArrayList<>(labels.length);
        for (String label : labels) {
            texts.add(new LiteralText(label));
        }
        return texts;
    }

    // --- Tier 1: primitives and form controls ------------------------------------------------

    @Override
    public SceneBuilder label(String text) {
        return label(text, TypeRole.BODY, LabelOverflow.ELLIPSIS);
    }

    public SceneBuilder label(String text, TypeRole role, LabelOverflow overflow) {
        return add(ctx -> {
            OreLabel label = new OreLabel(ctx, new LiteralText(text), role, overflow, CONTENT_WIDTH);
            return label;
        });
    }

    public SceneBuilder divider(Orientation orientation) {
        return add(ctx -> new OreDivider(ctx, orientation));
    }

    public SceneBuilder icon(IconKey key, SizeToken size) {
        return add(ctx -> new OreIcon(ctx, key, size));
    }

    public SceneBuilder surface(SurfaceVariant variant, SizeToken w, SizeToken h, SceneBuilder content) {
        SceneModel inner = content.build();
        return add(ctx -> {
            OreSurface surface = new OreSurface(ctx, variant);
            surface.style().width(w.value()).height(h.value());
            inner.addTo(surface, ctx);
            return surface;
        });
    }

    public SceneBuilder row(SceneBuilder content) {
        return stack(LayoutStyle.Direction.ROW, content);
    }

    public SceneBuilder column(SceneBuilder content) {
        return stack(LayoutStyle.Direction.COLUMN, content);
    }

    private SceneBuilder stack(LayoutStyle.Direction direction, SceneBuilder content) {
        SceneModel inner = content.build();
        return add(ctx -> {
            OreSurface surface = new OreSurface(ctx, SurfaceVariant.CARD);
            surface.style().direction(direction);
            inner.addTo(surface, ctx);
            return surface;
        });
    }

    @Override
    public SceneBuilder button(String text, boolean primary, Runnable action) {
        return button(text, primary ? ButtonVariant.PRIMARY : ButtonVariant.SECONDARY,
                ControlSize.MD, action);
    }

    public SceneBuilder button(String text, ButtonVariant variant, ControlSize size, Runnable action) {
        return add(ctx -> new OreButton(ctx, variant, size, new LiteralText(text), action));
    }

    @Override
    public SceneBuilder toggle(boolean on) {
        return add(ctx -> {
            OreToggle toggle = new OreToggle(ctx);
            toggle.setOn(on);
            return toggle;
        });
    }

    public SceneBuilder choiceBox(ChoiceMode mode, boolean selected) {
        return add(ctx -> {
            OreChoiceBox box = new OreChoiceBox(ctx, mode);
            box.setSelected(selected);
            return box;
        });
    }

    @Override
    public SceneBuilder slider(float value) {
        return slider(SliderMode.CONTINUOUS, value);
    }

    public SceneBuilder slider(SliderMode mode, float value) {
        return add(ctx -> {
            OreSlider slider = new OreSlider(ctx, mode);
            slider.setValue(value);
            return slider;
        });
    }

    public SceneBuilder progressBar(ProgressStyle style, float value) {
        return add(ctx -> {
            OreProgressBar bar = new OreProgressBar(ctx, style);
            bar.setValue(value);
            return bar;
        });
    }

    @Override
    public SceneBuilder textField(String text) {
        return textField(InputValidation.TEXT, 64, text);
    }

    public SceneBuilder textField(InputValidation validation, int maxLength, String text) {
        return add(ctx -> {
            OreTextField field = new OreTextField(ctx, validation, maxLength);
            field.setText(text);
            return field;
        });
    }

    public SceneBuilder spinner() {
        return add(ctx -> new OreSpinner(ctx));
    }

    public SceneBuilder badge(String text, BadgeSeverity severity) {
        return add(ctx -> new OreBadge(ctx, new LiteralText(text), severity));
    }

    public SceneBuilder keybind(KeyConflictPolicy policy, int keyCode) {
        return add(ctx -> {
            OreKeybind keybind = new OreKeybind(ctx, policy);
            keybind.setKeyCode(keyCode);
            return keybind;
        });
    }

    // --- Tier 2: navigation, scrolling and overlays ------------------------------------------

    public SceneBuilder tabs(Orientation orientation, String... labels) {
        List<IText> texts = toTexts(labels);
        return add(ctx -> new OreTabs(ctx, orientation, texts));
    }

    public SceneBuilder tabView(OreTabs.TabPlacement placement, List<String> labels,
                                List<SceneBuilder> pages) {
        List<String> labelCopy = List.copyOf(labels);
        List<SceneModel> pageModels = new ArrayList<>(pages.size());
        for (SceneBuilder page : pages) {
            pageModels.add(page.build());
        }
        return add(ctx -> {
            OreTabView view = new OreTabView(ctx, placement);
            for (int i = 0; i < labelCopy.size(); i++) {
                OreSurface pane = new OreSurface(ctx, SurfaceVariant.CARD);
                if (i < pageModels.size()) {
                    pageModels.get(i).addTo(pane, ctx);
                }
                view.addPage(new LiteralText(labelCopy.get(i)), pane);
            }
            return view;
        });
    }

    public SceneBuilder segmentedControl(Orientation orientation, String... labels) {
        List<IText> texts = toTexts(labels);
        return add(ctx -> new OreSegmentedControl(ctx, orientation, texts));
    }

    @Override
    public SceneBuilder accordion(String title, String body) {
        return accordion(AccordionMode.SINGLE, title, SceneBuilder.column().label(body));
    }

    public SceneBuilder accordion(AccordionMode mode, String title, SceneBuilder content) {
        SceneModel inner = content.build();
        return add(ctx -> {
            OreAccordion accordion = new OreAccordion(ctx, mode);
            OreSurface pane = new OreSurface(ctx, SurfaceVariant.CARD);
            inner.addTo(pane, ctx);
            accordion.addSection(new LiteralText(title), pane);
            accordion.setExpanded(0, true);
            return accordion;
        });
    }

    public SceneBuilder dropdown(DropdownSize size, String... items) {
        List<IText> texts = toTexts(items);
        return add(ctx -> new OreDropdown(ctx, size, texts));
    }

    public SceneBuilder scrollPane(ScrollBarPolicy policy, SceneBuilder content) {
        SceneModel inner = content.build();
        return add(ctx -> {
            OreSurface pane = new OreSurface(ctx, SurfaceVariant.WELL);
            inner.addTo(pane, ctx);
            return new OreScrollPane(ctx, pane, policy);
        });
    }

    public SceneBuilder virtualList(float rowHeight, List<String> rows) {
        List<String> copy = List.copyOf(rows);
        return add(ctx -> new OreVirtualList<String>(ctx, RowHeightPolicy.FIXED, rowHeight, copy,
                (rowContext, value) -> new OreLabel(rowContext, new LiteralText(value),
                        TypeRole.CAPTION, LabelOverflow.ELLIPSIS, CONTENT_WIDTH)));
    }

    public SceneBuilder modal(ModalSize size, String title, String body) {
        return add(ctx -> {
            OreModal modal = new OreModal(ctx, new LiteralText(title), new LiteralText(body), size);
            modal.setOpen(true);
            return modal;
        });
    }

    public SceneBuilder tooltip(String text, TooltipPlacement placement) {
        return add(ctx -> new OreTooltip(ctx, new LiteralText(text), placement));
    }

    public SceneBuilder toast(String text, ToastSeverity severity) {
        return add(ctx -> {
            OreToast toast = new OreToast(ctx, new LiteralText(text), severity);
            toast.show(Border.THICK.value() + Border.HAIRLINE.value());
            return toast;
        });
    }

    public SceneBuilder contextMenu(List<ContextMenuEntry> entries) {
        List<ContextMenuEntry> copy = List.copyOf(entries);
        return add(ctx -> new OreContextMenu(ctx, copy));
    }

    // --- Tier 3/4: game objects and panel frame ----------------------------------------------

    @Override
    public SceneBuilder itemSlot(int count, boolean damageable, int durability, int durabilityMax) {
        return itemSlot(SlotStyle.STANDARD_18, count, damageable, durability, durabilityMax);
    }

    public SceneBuilder itemSlot(SlotStyle style, int count, boolean damageable, int durability,
                                 int durabilityMax) {
        return add(ctx -> {
            OreItemSlot slot = new OreItemSlot(ctx, style);
            slot.setItem(SceneItems.item(count, damageable, durability, durabilityMax));
            return slot;
        });
    }

    @Override
    public SceneBuilder itemGrid(int columns, int... counts) {
        int[] copy = counts.clone();
        return add(ctx -> {
            OreItemGrid grid = new OreItemGrid(ctx, Math.max(1, columns));
            List<IItemHandle> items = new ArrayList<>(copy.length);
            for (int count : copy) {
                items.add(SceneItems.item(count));
            }
            grid.setItems(items);
            return grid;
        });
    }

    public SceneBuilder fluidSlot(float level) {
        return add(ctx -> {
            OreFluidSlot slot = new OreFluidSlot(ctx);
            slot.setFluid(SceneItems.fluid());
            slot.setLevel(level);
            return slot;
        });
    }

    public SceneBuilder entityPreview() {
        return add(ctx -> new OreEntityPreview(ctx));
    }

    public SceneBuilder panelFrame(String title, SceneBuilder content) {
        SceneModel inner = content.build();
        return add(ctx -> {
            OrePanelFrame frame = new OrePanelFrame(ctx, new LiteralText(title));
            OreSurface pane = new OreSurface(ctx, SurfaceVariant.CARD);
            inner.addTo(pane, ctx);
            frame.setContent(pane);
            return frame;
        });
    }
}
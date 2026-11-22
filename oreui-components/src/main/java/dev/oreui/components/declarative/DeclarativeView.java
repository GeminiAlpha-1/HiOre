package dev.oreui.components.declarative;

import dev.oreui.components.ComponentContext;
import dev.oreui.components.ControlSize;
import dev.oreui.components.LabelOverflow;
import dev.oreui.components.LiteralText;
import dev.oreui.components.OreButton;
import dev.oreui.components.OreLabel;
import dev.oreui.components.OreSurface;
import dev.oreui.components.OreWidget;
import dev.oreui.components.SurfaceVariant;
import dev.oreui.components.scene.SceneBuilder;
import dev.oreui.components.scene.SceneModel;
import dev.oreui.api.SceneSize;
import dev.oreui.core.geom.Insets;
import dev.oreui.layout.LayoutStyle;
import dev.oreui.theme.SizeToken;
import dev.oreui.theme.ButtonVariant;
import dev.oreui.theme.TypeRole;

import java.util.Map;

public final class DeclarativeView {
    private static final float DEFAULT_TEXT_WIDTH = SizeToken.TAB_WIDTH_LG.value();

    private DeclarativeView() {
    }

    /**
     * Optional input layer (P26-3): HTML/CSS is parsed into the same {@link SceneModel} the Java DSL
     * produces, so both paths share one render/input implementation (ADR-21 / ADR-24).
     */
    public static SceneModel toScene(String html, String css, SceneSize size) {
        HtmlNode document = HtmlParser.parse(html);
        CssSheet sheet = CssSheet.parse(css);
        SceneBuilder root = SceneBuilder.create(size);
        for (HtmlNode child : document.children()) {
            appendTo(root, child, sheet);
        }
        return root.build();
    }

    private static void appendTo(SceneBuilder builder, HtmlNode node, CssSheet sheet) {
        String text = node.text().trim();
        switch (node.tag()) {
            case "label", "text" -> builder.label(text.isEmpty() ? " " : text);
            case "button", "action" -> builder.button(text.isEmpty() ? "OK" : text, true, () -> {
            });
            case "panel" -> builder.surface(SurfaceVariant.PANEL,
                    dev.oreui.theme.SizeToken.MODAL_W_MD, dev.oreui.theme.SizeToken.BADGE_HEIGHT,
                    nested(node, sheet));
            case "card", "surface" -> builder.surface(SurfaceVariant.CARD,
                    dev.oreui.theme.SizeToken.MODAL_W_MD, dev.oreui.theme.SizeToken.BADGE_HEIGHT,
                    nested(node, sheet));
            case "row" -> builder.row(nested(node, sheet));
            case "column" -> builder.column(nested(node, sheet));
            default -> {
                for (HtmlNode child : node.children()) {
                    appendTo(builder, child, sheet);
                }
            }
        }
    }

    private static SceneBuilder nested(HtmlNode node, CssSheet sheet) {
        SceneBuilder inner = SceneBuilder.column();
        for (HtmlNode child : node.children()) {
            appendTo(inner, child, sheet);
        }
        return inner;
    }

    public static OreWidget build(String html, String css, ComponentContext context) {
        HtmlNode document = HtmlParser.parse(html);
        CssSheet sheet = CssSheet.parse(css);
        if (document.children().isEmpty()) {
            throw new IllegalArgumentException("html must contain a root element");
        }
        if (document.children().size() == 1) {
            return buildNode(document.children().get(0), sheet, context);
        }
        OreSurface root = new OreSurface(context, SurfaceVariant.PANEL);
        for (HtmlNode child : document.children()) {
            root.addChild(buildNode(child, sheet, context));
        }
        return root;
    }

    private static OreWidget buildNode(HtmlNode node, CssSheet sheet, ComponentContext context) {
        Map<String, Float> style = sheet.styleFor(node);
        float width = style.getOrDefault("width", 0f);
        float height = style.getOrDefault("height", 0f);
        OreWidget widget = switch (node.tag()) {
            case "panel" -> new OreSurface(context, SurfaceVariant.PANEL);
            case "card", "surface" -> new OreSurface(context, SurfaceVariant.CARD);
            case "row", "column" -> container(node, context);
            case "label", "text" -> new OreLabel(context,
                    new LiteralText(node.text().trim()), TypeRole.CAPTION,
                    LabelOverflow.CLIP, (int) (width > 0f ? width : DEFAULT_TEXT_WIDTH));
            case "button", "action" -> new OreButton(context, ButtonVariant.PRIMARY, ControlSize.MD,
                    new LiteralText(node.text().trim().isEmpty() ? "OK" : node.text().trim()), () -> {
                    });
            default -> container(node, context);
        };
        applyStyle(widget, style);
        if (widget instanceof OreSurface surface) {
            for (HtmlNode child : node.children()) {
                surface.addChild(buildNode(child, sheet, context));
            }
        }
        return widget;
    }

    private static OreSurface container(HtmlNode node, ComponentContext context) {
        OreSurface surface = new OreSurface(context, SurfaceVariant.CARD);
        surface.style().direction(node.tag().equals("row")
                ? LayoutStyle.Direction.ROW : LayoutStyle.Direction.COLUMN);
        return surface;
    }

    private static void applyStyle(OreWidget widget, Map<String, Float> style) {
        Float width = style.get("width");
        Float height = style.get("height");
        Float gap = style.get("gap");
        Float padding = style.get("padding");
        if (width != null) {
            widget.style().width(width);
        }
        if (height != null) {
            widget.style().height(height);
        }
        if (gap != null) {
            widget.style().gap(gap);
        }
        if (padding != null) {
            widget.style().padding(new Insets(padding, padding, padding, padding));
        }
    }
}
package dev.hiore.components;

import dev.hiore.api.SceneSize;
import dev.hiore.components.layout.OreLayoutGroup;
import dev.hiore.components.scene.SceneBuilder;
import dev.hiore.components.scene.SceneInstance;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.layout.LayoutStyle;

import dev.hiore.theme.Space;
import dev.hiore.theme.TypeRole;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P48: a no-paint layout grouping node. It must participate in layout but add no OreSurface layer
 * (and thus no inner border), unlike row()/column() which wrap a CARD.
 */
class OreLayoutGroupTest {
    private static final Rect2f VIEWPORT = new Rect2f(0f, 0f, 420f, 320f);

    @Test
    void sceneBuilderGroupAddsNoSurface() {
        SceneInstance instance = instantiate(SceneBuilder.create(SceneSize.MEDIUM)
                .group(LayoutStyle.Direction.ROW, Space.SM,
                        SceneBuilder.column().label("L").slider(0.2f)));
        assertEquals(1, countSurfaces(instance.tree().root()),
                "group() must not add an OreSurface layer; only the root PANEL remains");
        assertNotNull(find(instance.tree().root(), OreLayoutGroup.class));
    }

    @Test
    void rowAddsCardForComparison() {
        SceneInstance instance = instantiate(SceneBuilder.create(SceneSize.MEDIUM)
                .row(SceneBuilder.column().label("L").slider(0.2f)));
        assertEquals(2, countSurfaces(instance.tree().root()),
                "row() wraps a CARD; group() must not");
    }

    @Test
    void groupLaysOutChildrenHorizontally() {
        ComponentContext context = TestFixtures.context();
        OreSurface root = new OreSurface(context, SurfaceVariant.PANEL);
        root.style().width(400f).height(200f).direction(LayoutStyle.Direction.COLUMN);
        OreLayoutGroup group = new OreLayoutGroup(context, LayoutStyle.Direction.ROW);
        group.gap(Space.MD);
        OreLabel left = new OreLabel(context, new LiteralText("A"), TypeRole.LABEL,
                LabelOverflow.CLIP, 60);
        left.style().width(60f);
        OreLabel right = new OreLabel(context, new LiteralText("B"), TypeRole.LABEL,
                LabelOverflow.CLIP, 60);
        right.style().width(60f);
        group.addChild(left);
        group.addChild(right);
        root.addChild(group);
        ComponentTree tree = new ComponentTree(root);
        tree.layout(VIEWPORT);
        tree.layout(VIEWPORT);

        assertTrue(right.bounds().x() >= left.bounds().right() - 0.5f,
                "ROW group children must be laid out side by side");
        assertEquals(left.bounds().y(), right.bounds().y(), 0.5f);
    }

    @Test
    void groupDoesNotDeclareRenderOverrides() {
        assertTrue(Arrays.stream(OreLayoutGroup.class.getDeclaredMethods())
                        .noneMatch(method -> method.getName().startsWith("render")),
                "layout-only group must not declare any render method");
    }

    private static SceneInstance instantiate(SceneBuilder builder) {
        SceneInstance instance = builder.build().instantiate(TestFixtures.context());
        instance.tree().layout(VIEWPORT);
        instance.tree().layout(VIEWPORT);
        return instance;
    }

    private static int countSurfaces(OreWidget widget) {
        int count = widget instanceof OreSurface ? 1 : 0;
        for (OreWidget child : widget.children()) {
            count += countSurfaces(child);
        }
        return count;
    }

    private static <T extends OreWidget> T find(OreWidget root, Class<T> type) {
        if (type.isInstance(root)) {
            return type.cast(root);
        }
        for (OreWidget child : root.children()) {
            T match = find(child, type);
            if (match != null) {
                return match;
            }
        }
        return null;
    }
}
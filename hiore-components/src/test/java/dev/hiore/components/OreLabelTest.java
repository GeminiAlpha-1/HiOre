package dev.hiore.components;

import dev.hiore.components.platform.IText;
import dev.hiore.components.platform.ITextSource;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.theme.TypeRole;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OreLabelTest {
    @Test
    void refreshesWhenTextGenerationChanges() {
        MutableSource source = new MutableSource();
        ComponentContext context = TestFixtures.context(source);
        OreLabel label = new OreLabel(context, TestFixtures.text("label"), TypeRole.BODY,
                LabelOverflow.CLIP, 100);
        OreSurface root = new OreSurface(context, SurfaceVariant.PANEL);
        TestFixtures.fillSurface(context, root, 200, 100);
        root.addChild(label);
        ComponentTree tree = new ComponentTree(root);
        tree.layout(new Rect2f(0f, 0f, 200f, 100f));
        assertFalse(label.layoutNode().isDirty());

        source.generation = 1;
        label.update(0.016f);

        assertTrue(label.layoutNode().isDirty());
    }

    private static final class MutableSource implements ITextSource {
        private int generation;

        @Override
        public String resolve(IText text) {
            return text.key();
        }

        @Override
        public int generation() {
            return generation;
        }
    }
}
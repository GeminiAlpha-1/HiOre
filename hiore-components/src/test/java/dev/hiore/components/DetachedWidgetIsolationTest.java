package dev.hiore.components;

import dev.hiore.components.platform.IInputEvent;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.InputEvent;
import dev.hiore.core.geom.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DetachedWidgetIsolationTest {
    private final ComponentContext context = TestFixtures.context();
    private final ComponentTree tree = new ComponentTree(new OreBox(context));
    private final OverlayManager overlays = tree.overlayManager();
    private final Rect2f viewport = new Rect2f(0, 0, 200, 120);
    private int calls;

    @Test
    void brokenOverlayDoesNotSkipEitherSibling() {
        overlays.push(new OreWidget(context) {
            @Override
            public void renderBackground(IRenderContext ctx) {
                throw new IllegalStateException();
            }
        });
        for (int i = 0; i < 2; i++) {
            overlays.push(new OreWidget(context) {
                @Override
                public void renderForeground(IRenderContext ctx) {
                    calls++;
                }
            });
        }
        overlays.render(new TestRenderContext());
        assertEquals(2, calls);
        overlays.render(new TestRenderContext());
        assertEquals(4, calls);
        assertEquals(1, tree.failures().size());
    }

    @Test
    void failedHitTestStillReachesLowerOverlay() {
        overlays.push(new OreWidget(context) {
            @Override
            public boolean contains(float x, float y) {
                return true;
            }

            @Override
            public boolean pointerDown(float x, float y) {
                return true;
            }
        });
        overlays.push(new OreWidget(context) {
            @Override
            public boolean contains(float x, float y) {
                throw new IllegalStateException();
            }
        });
        assertTrue(tree.dispatch(new InputEvent(IInputEvent.Kind.POINTER_DOWN, 5, 5, 0, 0, 0)));
        assertEquals(1, tree.failures().size());
    }

    @Test
    void throwingCloseCallbackCanReplaceModal() {
        OreModal modal = new OreModal(context, new LiteralText("T"), new OreBox(context), 100, 60);
        OreBox replacement = new OreBox(context);
        modal.setOpen(true);
        modal.setOnClose(() -> {
            overlays.push(replacement);
            throw new IllegalStateException();
        });
        overlays.push(modal, OverlayManager.Layer.MODAL);
        assertTrue(tree.dispatch(new InputEvent(IInputEvent.Kind.KEY_DOWN, 0, 0, KeyCodes.ESCAPE, 0, 0)));
        assertFalse(modal.isOpen());
        assertEquals(List.of(replacement), overlays.overlays());
        assertSame(modal, tree.failures().getFirst().widget());
    }

    @Test
    void rowFailureDoesNotStopUpdates() {
        var list = new OreVirtualList<>(context, RowHeightPolicy.FIXED, 20, List.of(1, 2, 3),
                (ctx, index) -> new OreWidget(ctx) {
                    @Override
                    public void update(float dt) {
                        if (index == 1) {
                            throw new IllegalStateException();
                        }
                        calls++;
                    }
                });
        ComponentTree rows = new ComponentTree(list);
        rows.layout(viewport);
        rows.update(1);
        rows.update(1);
        assertFalse(list.isQuarantined());
        assertEquals(4, calls);
        assertEquals(1, rows.failures().size());
        assertTrue(rows.failures().getFirst().widget().isQuarantined());
    }

    @Test
    void updateSkipsRemovedEntriesAndDefersNewOnes() {
        OreWidget counter = new OreWidget(context) {
            @Override
            public void update(float dt) {
                calls++;
            }
        };
        overlays.push(counter);
        overlays.push(new OreWidget(context) {
            @Override
            public void update(float dt) {
                overlays.push(counter);
                throw new IllegalStateException();
            }
        });
        overlays.update(1);
        assertEquals(0, calls);
        overlays.update(1);
        assertEquals(1, calls);
        assertSame(counter, overlays.top());
        assertEquals(1, tree.failures().size());
    }

    @Test
    void failedFactoryKeepsSlotUntilDataReplacement() {
        var list = new OreVirtualList<>(context, RowHeightPolicy.FIXED, 20,
                List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9), (ctx, index) -> {
                    if (index == 0 && ++calls == 1) {
                        throw new IllegalStateException();
                    }
                    return new OreBox(ctx);
                });
        ComponentTree rows = new ComponentTree(list);
        rows.layout(viewport);
        list.setScroll(80);
        assertTrue(list.firstVisibleIndex() > 0);
        list.setScroll(0);
        assertEquals(1, calls);
        assertEquals(1, rows.failures().size());
        assertFalse(list.isQuarantined());
        list.setItems(List.of(0));
        assertEquals(2, calls);
        assertTrue(rows.failures().isEmpty());
    }

    @Test
    void layoutAndBothPaintPassesIsolateSeparateRows() {
        var list = new OreVirtualList<>(context, RowHeightPolicy.ESTIMATED, 20, List.of(0, 1, 2, 3),
                (ctx, index) -> new OreWidget(ctx) {
                    @Override
                    public void syncFrames() {
                        if (index == 0) {
                            throw new IllegalStateException();
                        }
                        super.syncFrames();
                    }

                    @Override
                    public void renderBackground(IRenderContext target) {
                        if (index == 1) {
                            throw new IllegalStateException();
                        }
                    }

                    @Override
                    public void renderForeground(IRenderContext target) {
                        if (index == 2) {
                            throw new IllegalStateException();
                        }
                        calls++;
                    }
                });
        ComponentTree rows = new ComponentTree(list);
        rows.layout(viewport);
        TestRenderContext target = new TestRenderContext();
        for (int i = 0; i < 2; i++) {
            list.renderBackground(target);
            list.renderForeground(target);
        }
        assertEquals(2, calls);
        assertEquals(3, rows.failures().size());
        assertFalse(list.isQuarantined());
    }

    @Test
    void pointerFailuresLeaveOtherRowsInteractive() {
        var list = new OreVirtualList<>(context, RowHeightPolicy.FIXED, 20, List.of(0, 1, 2, 3),
                (ctx, index) -> new OreWidget(ctx) {
                    @Override
                    public boolean pointerDown(float x, float y) {
                        if (index == 0) {
                            throw new IllegalStateException();
                        }
                        return true;
                    }

                    @Override
                    public boolean pointerMove(float x, float y) {
                        throw new IllegalStateException();
                    }

                    @Override
                    public boolean pointerUp(float x, float y) {
                        throw new IllegalStateException();
                    }
                });
        ComponentTree rows = new ComponentTree(list);
        rows.layout(viewport);
        assertFalse(list.pointerDown(5, 5));
        assertFalse(list.pointerMove(5, 25));
        assertFalse(list.pointerUp(5, 45));
        assertTrue(list.pointerDown(5, 65));
        assertEquals(3, rows.failures().size());
        assertFalse(list.isQuarantined());
    }
}

package dev.by1337.item;

import dev.by1337.item.registry.GlobalItemRegistry;
import dev.by1337.item.registry.ItemModelHolder;
import dev.by1337.item.registry.ItemRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GlobalItemRegistryTest {
    @Test
    void replacementPublishesNewSnapshotWhileExistingViewsStayStable() {
        var original = new ItemRegistry<ItemModelHolder>("snapshot_test");
        var replacement = new ItemRegistry<ItemModelHolder>("snapshot_test");
        try {
            GlobalItemRegistry.register(original);
            var originalKeys = GlobalItemRegistry.keySet();
            var originalValues = GlobalItemRegistry.values();

            GlobalItemRegistry.register(replacement);
            GlobalItemRegistry.unregister(original);
            assertSame(replacement, GlobalItemRegistry.get(replacement.space()));
            assertTrue(originalValues.contains(original));
            assertFalse(originalValues.contains(replacement));

            GlobalItemRegistry.unregister(replacement);
            assertNull(GlobalItemRegistry.get(replacement.space()));
            assertTrue(originalKeys.contains(original.space()));
            assertThrows(UnsupportedOperationException.class, originalValues::clear);
        } finally {
            GlobalItemRegistry.unregister(original);
            GlobalItemRegistry.unregister(replacement);
        }
    }
}

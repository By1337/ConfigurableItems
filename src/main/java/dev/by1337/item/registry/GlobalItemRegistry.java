package dev.by1337.item.registry;

import dev.by1337.core.ServerVersion;
import dev.by1337.item.ItemModel;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Function;

public class GlobalItemRegistry {
    // Registration is infrequent. Readers only access the last published snapshot.
    private static volatile Map<String, ItemRegistry<?>> registries = Collections.emptyMap();

    public static synchronized <T extends ItemModelHolder> void register(@NotNull ItemRegistry<T> registry) {
        var next = new HashMap<>(registries);
        next.put(registry.space(), registry);
        registries = Collections.unmodifiableMap(next);
    }

    /** Removes this registry only if it still owns its space. */
    public static synchronized void unregister(@NotNull ItemRegistry<?> registry) {
        if (registries.get(registry.space()) != registry) return;
        var next = new HashMap<>(registries);
        next.remove(registry.space());
        registries = Collections.unmodifiableMap(next);
    }

    @Nullable
    public static <T extends ItemModelHolder> ItemRegistry<T> get(String space) {
        return (ItemRegistry<T>) registries.get(space);
    }

    public static @Nullable String getIdByItem(@Nullable ItemStack item) {
        if (item == null) return null;
        if (!item.hasItemMeta()) return null;
        var pdc = item.getItemMeta().getPersistentDataContainer();
        var registry = pdc.get(ItemRegistry.REGISTRY_KEY, PersistentDataType.STRING);
        if (registry == null) return null;
        var key = NamespacedKey.fromString(registry + ":type");
        if (key == null) return null;
        var id = pdc.get(key, PersistentDataType.STRING);
        if (id == null) return null;
        return registry + ":" + id;
    }

    /**
     * Resolves the registered entry identified by the stack's registry tags.
     * May be called off-thread if the stack is not mutated concurrently.
     */
    public static @Nullable ItemModelHolder resolveItem(@Nullable ItemStack item) {
        if (item == null) return null;
        if (ServerVersion.is1_21_4orNewer()) {
            var pdc = item.getPersistentDataContainer();
            return resolveTaggedItem(key -> pdc.get(key, PersistentDataType.STRING));
        }
        var meta = item.getItemMeta();
        if (meta == null) return null;
        var pdc = meta.getPersistentDataContainer();
        return resolveTaggedItem(key -> pdc.get(key, PersistentDataType.STRING));
    }

    private static @Nullable ItemModelHolder resolveTaggedItem(Function<NamespacedKey, String> getTag) {
        try {
            var registry = registries.get(getTag.apply(ItemRegistry.REGISTRY_KEY));
            return registry == null ? null : registry.byId(getTag.apply(registry.itemKey()));
        } catch (IllegalArgumentException invalidTag) {
            // Bukkit throws when a tag exists with a different primitive type.
            return null;
        }
    }

    public static @Nullable ItemModel resolveItemModel(String fullId) {
        var split = fullId.split(":", 2);
        if (split.length != 2) return null;

        var registry = registries.get(split[0]);
        if (registry == null) return null;

        var v = registry.byId(split[1]);
        if (v == null) return null;
        return v.itemModel();
    }

    public static <T extends ItemModelHolder> @Nullable ItemStack resolveItemStack(String fullId) {
        var split = fullId.split(":", 2);
        if (split.length != 2) return null;

        ItemRegistry<T> registry = (ItemRegistry<T>) registries.get(split[0]);
        if (registry == null) return null;

        T v = registry.byId(split[1]);
        if (v == null) return null;
        return registry.getItemStack(v);
    }

    public static int size() {
        return registries.size();
    }

    /** Returns the namespaces in the current snapshot. */
    public static Set<String> keySet() {
        return registries.keySet();
    }

    /** Returns the registries in the current snapshot. */
    public static Collection<ItemRegistry<?>> values() {
        return registries.values();
    }
}

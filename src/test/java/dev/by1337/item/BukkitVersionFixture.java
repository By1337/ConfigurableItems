package dev.by1337.item;

import dev.by1337.core.ServerVersion;
import org.bukkit.Bukkit;
import org.bukkit.Server;

import java.lang.reflect.Proxy;

final class BukkitVersionFixture {
    private BukkitVersionFixture() {
    }

    static void initialize() {
        try {
            var field = Bukkit.class.getDeclaredField("server");
            field.setAccessible(true);
            Object previous = field.get(null);
            if (previous != null) {
                return;
            }
            Object server = Proxy.newProxyInstance(BukkitVersionFixture.class.getClassLoader(),
                    new Class<?>[]{ Server.class, VersionedServer.class }, (proxy, method, args) -> null);
            field.set(null, server);
            try {
                Class.forName(ServerVersion.class.getName());
            } finally {
                field.set(null, previous);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not load the test server version", e);
        }
    }

    private interface VersionedServer {
    }
}

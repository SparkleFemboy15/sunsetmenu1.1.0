package dev.sunsetmenu;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.world.level.storage.LevelSummary;

/** World list with thumbnails, loaded asynchronously. */
final class Worlds {
    record Entry(String folder, String title, Identifier icon) {}

    final List<Entry> entries = new ArrayList<>();
    boolean loading, failed;
    private int generation;

    void load(MinecraftClient client) {
        close(client);
        loading = true;
        failed = false;
        int current = generation;
        try {
            var storage = client.getLevelStorage();
            storage.loadSummaries(storage.getLevelList()).whenComplete((list, error) -> client.execute(() -> {
                if (current != generation) return;
                loading = false;
                if (error != null) { failed = true; return; }
                list.stream().sorted(Comparator.comparingLong(LevelSummary::getLastPlayed).reversed())
                        .forEach(s -> entries.add(new Entry(s.getName(), s.getDisplayName(), icon(client, s.getIconPath()))));
            }));
        } catch (Exception e) {
            loading = false;
            failed = true;
        }
    }

    private Identifier icon(MinecraftClient client, Path path) {
        if (path == null || !Files.isRegularFile(path)) return null;
        try (InputStream in = Files.newInputStream(path)) {
            Identifier id = Ui.id("world_icon/" + entries.size());
            NativeImage image = NativeImage.read(in);
            client.getTextureManager().registerTexture(id, new NativeImageBackedTexture(id::toString, image));
            return id;
        } catch (Exception e) {
            return null;
        }
    }

    void close(MinecraftClient client) {
        generation++;
        for (Entry e : entries) if (e.icon() != null) client.getTextureManager().destroyTexture(e.icon());
        entries.clear();
    }
}

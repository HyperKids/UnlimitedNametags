package org.alexdev.unlimitednametags.platform;

import org.alexdev.unlimitednametags.UnlimitedNameTags;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SpawnAnchorScaleTest {
    @Test void spawnUsesActualPoseHeightIndependentlyOfTextScale() {
        UnlimitedNameTags plugin = mock(UnlimitedNameTags.class, RETURNS_DEEP_STUBS);
        UUID owner = UUID.randomUUID();
        Player player = mock(Player.class);
        when(plugin.getPlayerListener().getPlayer(owner)).thenReturn(player);
        when(player.getLocation()).thenAnswer(a -> new org.bukkit.Location(null, 3, 64, 7, 35, 20));
        BukkitNametagPlatform platform = new BukkitNametagPlatform(plugin, owner);
        for (double poseHeight : new double[]{.3, .6, .9, 1.5, 1.8, 3.6}) {
            when(player.getHeight()).thenReturn(poseHeight);
            for (float fontScale : new float[]{.25f, 1f, 4f}) {
                var at = platform.offsetDisplayLocation(fontScale);
                assertNotNull(at);
                assertEquals(64 + poseHeight, at.getY(), 1e-6);
                assertEquals(-180, at.getYaw());
                assertEquals(0, at.getPitch());
            }
        }
    }
}

package org.alexdev.unlimitednametags.nametags;

import me.tofaa.entitylib.meta.display.TextDisplayMeta;
import org.alexdev.unlimitednametags.UnlimitedNameTags;
import org.alexdev.unlimitednametags.config.Settings;
import org.alexdev.unlimitednametags.packet.PacketNameTag;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import static org.mockito.Mockito.*;

class NameTagVisibilityTest {
    @Test void textRefreshMustNotOverwritePerViewerWallVisibility() throws Exception {
        UnlimitedNameTags plugin = mock(UnlimitedNameTags.class, RETURNS_DEEP_STUBS);
        Settings settings = new Settings();
        Field mode = Settings.Visibility.class.getDeclaredField("throughWallMode");
        mode.setAccessible(true); mode.set(settings.getVisibility(), Settings.ThroughWallMode.OBSCURED);
        when(plugin.getConfigManager().getSettings()).thenReturn(settings);
        NameTagManager manager = mock(NameTagManager.class, CALLS_REAL_METHODS);
        Field f = NameTagManager.class.getDeclaredField("plugin");
        f.setAccessible(true); f.set(manager, plugin);
        PacketNameTag display = mock(PacketNameTag.class);
        com.github.retrooper.packetevents.PacketEventsAPI<?> api = mock(
            com.github.retrooper.packetevents.PacketEventsAPI.class, RETURNS_DEEP_STUBS);
        when(api.getServerManager().getVersion()).thenReturn(
            com.github.retrooper.packetevents.manager.server.ServerVersion.V_1_21_10);
        when(api.getSettings()).thenReturn(new com.github.retrooper.packetevents.settings.PacketEventsSettings());
        com.github.retrooper.packetevents.PacketEvents.setAPI(api);
        TextDisplayMeta meta = mock(TextDisplayMeta.class);
        when(meta.isSeeThrough()).thenReturn(true);
        Method apply = NameTagManager.class.getDeclaredMethod("applyTextVisualState",
            PacketNameTag.class, Settings.DisplayGroup.class, TextDisplayMeta.class, boolean.class);
        apply.setAccessible(true);
        for (boolean force : new boolean[]{false, true}) {
            apply.invoke(manager, display, Settings.DisplayGroup.builder().build(), meta, force);
        }
        verify(meta, never()).setSeeThrough(anyBoolean());
        // Other modes still own the flag; crouching must never reveal tags through walls.
        for (Settings.ThroughWallMode next : new Settings.ThroughWallMode[]{
                Settings.ThroughWallMode.SEE_THROUGH, Settings.ThroughWallMode.HIDE}) {
            mode.set(settings.getVisibility(), next);
            for (boolean sneaking : new boolean[]{false, true}) {
                clearInvocations(meta);
                when(display.isSneaking()).thenReturn(sneaking);
                apply.invoke(manager, display, Settings.DisplayGroup.builder().build(), meta, true);
                verify(meta).setSeeThrough(next == Settings.ThroughWallMode.SEE_THROUGH && !sneaking);
            }
        }
        com.github.retrooper.packetevents.PacketEvents.setAPI(null);
    }
}

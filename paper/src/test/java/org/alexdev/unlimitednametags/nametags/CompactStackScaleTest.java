package org.alexdev.unlimitednametags.nametags;

import net.kyori.adventure.text.Component;
import org.alexdev.unlimitednametags.UnlimitedNameTags;
import org.alexdev.unlimitednametags.config.Settings;
import org.alexdev.unlimitednametags.packet.PacketNameTag;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CompactStackScaleTest {
    @Test void sharedAndRelationalStacksScaleTheirFirstOffsetButNotMeasuredRowHeightTwice() throws Exception {
        for (boolean relational : new boolean[]{false, true}) {
            for (float size : new float[]{.5f, 1f, 2f}) {
                UnlimitedNameTags plugin = mock(UnlimitedNameTags.class, RETURNS_DEEP_STUBS);
                Settings settings = new Settings();
                var compact = Settings.Behavior.class.getDeclaredField("compactDisplayGroupStack");
                compact.setAccessible(true); compact.setBoolean(settings.getBehavior(), true);
                when(plugin.getConfigManager().getSettings()).thenReturn(settings);
                NameTagManager manager = mock(NameTagManager.class, CALLS_REAL_METHODS);
                var field = NameTagManager.class.getDeclaredField("plugin");
                field.setAccessible(true); field.set(manager, plugin);
                Player owner = mock(Player.class), viewer = mock(Player.class);
                UUID viewerId = UUID.randomUUID();
                when(viewer.getUniqueId()).thenReturn(viewerId);
                List<Object> rows = new ArrayList<>();
                List<PacketNameTag> displays = new ArrayList<>();
                Class<?> rowClass = Class.forName(NameTagManager.class.getName() + "$ResolvedDisplayRow");
                var ctor = rowClass.getDeclaredConstructors()[0]; ctor.setAccessible(true);
                for (int i = 0; i < 2; i++) {
                    var group = Settings.DisplayGroup.builder().scale(i == 0 ? 2f : .5f).yOffset(.2f).build();
                    PacketNameTag display = mock(PacketNameTag.class);
                    when(display.getPlayerScale()).thenReturn(size);
                    when(display.getScale()).thenReturn(size * group.effectiveScale());
                    when(display.stackBaseY(anyFloat(), anyFloat())).thenAnswer(a ->
                            .3f * size + (float)a.getArgument(0) + size * (float)a.getArgument(1));
                    when(plugin.getPlaceholderManager().requiresRelationalEvaluation(group)).thenReturn(relational);
                    when(plugin.getPlaceholderManager().isDisplayGroupActive(owner, group)).thenReturn(true);
                    when(plugin.getPlaceholderManager().isDisplayGroupActive(owner, group, relational ? viewer : null)).thenReturn(true);
                    rows.add(ctor.newInstance(i, group, display, List.of(viewer), Map.of(viewer, Component.text("row")), Component.text("row")));
                    displays.add(display);
                }
                var apply = NameTagManager.class.getDeclaredMethod("applyDisplayGroupStackLayout", Player.class, List.class, float.class);
                apply.setAccessible(true); apply.invoke(manager, owner, rows, 0f);
                for (int i = 0; i < 2; i++) {
                    float y = .2f * size + (i == 0 ? 0f : .25f * size * 2f);
                    if (relational) {
                        var map = org.mockito.ArgumentCaptor.forClass(Map.class);
                        verify(displays.get(i)).setPerViewerStackBaseY(map.capture());
                        assertEquals(.3f * size + y, (float)map.getValue().get(viewerId), 1e-6);
                    } else {
                        verify(displays.get(i)).setCompactStackYOffset(y, i == 0);
                    }
                }
            }
        }
    }
}

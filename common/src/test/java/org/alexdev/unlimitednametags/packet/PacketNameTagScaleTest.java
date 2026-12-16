package org.alexdev.unlimitednametags.packet;

import com.github.retrooper.packetevents.protocol.player.User;
import me.tofaa.entitylib.meta.display.AbstractDisplayMeta;
import me.tofaa.entitylib.wrapper.WrapperEntity;
import org.alexdev.unlimitednametags.config.Settings;
import org.alexdev.unlimitednametags.platform.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.function.Function;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PacketNameTagScaleTest {
    @Test void configuredClearanceTracksPlayerSizeAndPreservesNormalLayout() throws Exception {
        for (float size : new float[]{0.5f, 0.75f, 1f, 1.01f, 1.5f, 2f}) {
            PacketNameTag row = row(size, 1f);
            row.resetOffset(.3f);
            assertEquals(.5f * size, baseY(row), 1e-6, "size=" + size);
            row.setHelmetExtraOffset(.4f);
            assertEquals(.9f * size, baseY(row), 1e-6);
        }
    }

    @Test void textScaleDoesNotMoveTheBodyAnchorAndCompactHeightsAreNotScaledTwice() throws Exception {
        for (float font : new float[]{.5f, 1f, 2f}) {
            PacketNameTag row = row(.5f, font);
            row.resetOffset(.3f);
            assertEquals(.25f, baseY(row), 1e-6);
            // First row starts at .2 * player scale. Its measured height already includes player and font.
            float nextRow = .2f * .5f + .25f * .5f * font;
            row.setCompactStackYOffset(nextRow, false);
            assertEquals(.15f + nextRow, baseY(row), 1e-6);
            assertEquals(baseY(row), row.stackBaseY(nextRow, 0f), 1e-6,
                    "relational and shared compact stacks must use the same clearance");
        }
    }

    @Test void changingScaleRefreshesClearanceWithoutRespawning() throws Exception {
        UUID owner = UUID.randomUUID();
        NametagPlatformBridge platform = mock(NametagPlatformBridge.class);
        when(platform.resolveDisplayScale(owner, 1f)).thenReturn(1f);
        PacketNameTag row = row(owner, platform, 1f);
        row.resetOffset(.3f);
        assertEquals(.5f, baseY(row), 1e-6);
        row.setCompactStackYOffset(.2f, false);
        when(platform.resolveDisplayScale(owner, 1f)).thenReturn(.5f);
        assertTrue(row.checkScale());
        assertEquals(.25f, baseY(row), 1e-6);
        UUID viewer = UUID.randomUUID();
        row.setPerViewerStackBaseY(Map.of(viewer, .25f));
        when(platform.resolveDisplayScale(owner, 1f)).thenReturn(2f);
        assertTrue(row.checkScale());
        var layouts = PacketNameTag.class.getDeclaredField("perViewerStackBaseY");
        layouts.setAccessible(true);
        assertEquals(1f, ((Map<?, ?>) layouts.get(row)).get(viewer));
    }

    private PacketNameTag row(float size, float font) {
        UUID owner = UUID.randomUUID();
        NametagPlatformBridge platform = mock(NametagPlatformBridge.class);
        when(platform.resolveDisplayScale(owner, 1f)).thenReturn(size);
        when(platform.resolveDisplayScale(owner, font)).thenReturn(size * font);
        return row(owner, platform, font);
    }

    private PacketNameTag row(UUID owner, NametagPlatformBridge platform, float font) {
        NametagRuntime runtime = mock(NametagRuntime.class);
        float resolved = platform.resolveDisplayScale(owner, font);
        when(runtime.scaledDisplayScale(owner, font)).thenReturn(resolved);
        return new PacketNameTag(runtime, platform, mock(NametagMaterialBridge.class), owner,
                Settings.DisplayGroup.builder().scale(font).yOffset(.2f).build()) {
            protected Function<User, WrapperEntity> buildBaseSupplier() { return user -> mock(WrapperEntity.class); }
            protected void applyViewerOwnerMetadata(WrapperEntity a, WrapperEntity b) {}
            protected void appendTypeProperties(Map<String, String> p, AbstractDisplayMeta m) {}
        };
    }

    private float baseY(PacketNameTag row) throws Exception {
        var field = PacketNameTag.class.getDeclaredField("baseTranslationY");
        field.setAccessible(true);
        return field.getFloat(row);
    }
}

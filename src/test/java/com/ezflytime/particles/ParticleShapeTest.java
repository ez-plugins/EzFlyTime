package com.ezflytime.particles;

import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ParticleShapeTest {

    @Test
    void parseFallsBackToPoint() {
        assertEquals(ParticleShape.WINGS, ParticleShape.parse("wings"));
        assertEquals(ParticleShape.POINT, ParticleShape.parse("nope"));
        assertEquals(ParticleShape.POINT, ParticleShape.parse(null));
    }

    @Test
    void pointCountIsCapped() {
        assertEquals(ParticleShape.MAX_POINTS, ParticleShape.RING.offsets(5000, 1, 2000, 0, 0).size());
    }

    @Test
    void wingsAreMirroredBehindThePlayer() {
        // yaw 0 looks towards +Z, so both wings sit at negative Z
        List<Vector> wings = ParticleShape.WINGS.offsets(12, 1, 2000, 0, 0);
        assertEquals(24, wings.size());
        for (int i = 0; i < wings.size(); i += 2) {
            assertEquals(-wings.get(i).getX(), wings.get(i + 1).getX(), 0.0001);
            assertTrue(wings.get(i).getZ() < 0);
        }
    }

    @Test
    void renamedParticlesResolve() {
        assertEquals(ParticleTypes.resolve("REDSTONE"), ParticleTypes.resolve("dust"));
        assertNull(ParticleTypes.resolve("NOT_A_PARTICLE"));
    }
}

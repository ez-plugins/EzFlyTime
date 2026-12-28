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
    void vortexWidensTowardsTheTop() {
        List<Vector> funnel = ParticleShape.VORTEX.offsets(20, 1, 2000, 0, 0);
        assertEquals(20, funnel.size());
        for (int i = 1; i < funnel.size(); i++) {
            Vector below = funnel.get(i - 1), above = funnel.get(i);
            assertTrue(above.getY() > below.getY());
            assertTrue(Math.hypot(above.getX(), above.getZ()) > Math.hypot(below.getX(), below.getZ()));
        }
    }

    @Test
    void atomPointsStayOnTheSphereAroundThePlayer() {
        List<Vector> points = ParticleShape.ATOM.offsets(7, 1.4, 2000, 0, 500);
        assertEquals(7, points.size());
        for (Vector point : points) {
            assertEquals(1.4, point.clone().subtract(new Vector(0, 1.1, 0)).length(), 0.0001);
        }
    }

    @Test
    void butterflyWingsAreMirroredAndResizeAroundTheBody() {
        List<Vector> full = ParticleShape.BUTTERFLY.offsets(64, 1, 2000, 0, 0);
        List<Vector> half = ParticleShape.BUTTERFLY.offsets(64, 0.5, 2000, 0, 0);
        assertEquals(40, full.size());
        for (int i = 0; i < full.size(); i += 2) {
            assertEquals(-full.get(i).getX(), full.get(i + 1).getX(), 0.0001);
            assertTrue(full.get(i).getZ() < 0);
            assertEquals((full.get(i).getY() + 1.15) / 2, half.get(i).getY(), 0.0001);
        }
    }

    @Test
    void renamedParticlesResolve() {
        assertEquals(ParticleTypes.resolve("REDSTONE"), ParticleTypes.resolve("dust"));
        assertNull(ParticleTypes.resolve("NOT_A_PARTICLE"));
    }
}

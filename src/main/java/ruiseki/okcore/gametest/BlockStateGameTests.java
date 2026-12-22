package ruiseki.okcore.gametest;

import com.gtnewhorizons.horizonqa.api.annotation.GameTestHolder;

/**
 * In-game integration coverage for OKCore's native blockstate implementation.
 *
 * These tests use real Minecraft runtime classes, while keeping their fixtures isolated from
 * registered blocks so they can exercise arbitrary property combinations deterministically.
 */
@GameTestHolder("okcore")
public final class BlockStateGameTests {

}

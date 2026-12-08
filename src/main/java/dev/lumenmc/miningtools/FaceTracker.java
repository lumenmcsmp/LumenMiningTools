package dev.lumenmc.miningtools;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Implemented by the ServerPlayerGameMode mixin: the face the player started mining, so the hammer knows its plane. */
public interface FaceTracker {
    /** The face the player started mining at {@code pos}, or null if the last mining start was another block. */
    Direction lumenminingtools$faceAt(BlockPos pos);
}

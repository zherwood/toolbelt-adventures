package com.xenos.toolbelt.camp;

import net.minecraft.core.BlockPos;

import java.util.UUID;

/** A camp: one lit campfire and the player who made it. Its size and contents are worked out live. */
public record Camp(BlockPos fire, UUID owner, String ownerName, long created) {}

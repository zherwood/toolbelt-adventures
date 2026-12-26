package com.xenos.toolbelt.camp;

import java.util.UUID;

/** Who placed a tent. */
public record TentRecord(UUID owner, String ownerName) {}

package com.randomfruits.drops;

public enum DropMode {
	SHUFFLED("shuffled"),
	CHAOTIC("chaotic"),
	OFF("off");

	private final String id;

	DropMode(String id) {
		this.id = id;
	}

	public String id() {
		return id;
	}

	public static DropMode byId(String id) {
		for (DropMode mode : values()) {
			if (mode.id.equalsIgnoreCase(id)) {
				return mode;
			}
		}

		return CHAOTIC;
	}
}

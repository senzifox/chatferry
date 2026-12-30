package dev.senzifox.chatferry.config;

import com.google.gson.annotations.SerializedName;

public record PlayerHeadsConfig(@SerializedName("enabled") boolean isEnabled, long ownerId) {
}

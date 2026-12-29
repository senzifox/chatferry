package dev.senzifox.chatferry.lifecycle;

import dev.senzifox.chatferry.config.ChatFerryConfig;
import dev.senzifox.chatferry.translation.Phrase;

record ConfigChange(ChatFerryConfig config, boolean needsSaving, Phrase confirmation) {
}

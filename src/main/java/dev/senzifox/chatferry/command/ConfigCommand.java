package dev.senzifox.chatferry.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import dev.senzifox.chatferry.config.ChatFerryConfig;
import dev.senzifox.chatferry.config.ConfigFields;
import dev.senzifox.chatferry.config.TokenEnvironment;
import dev.senzifox.chatferry.lifecycle.BridgeControl;
import dev.senzifox.chatferry.translation.Phrase;
import dev.senzifox.chatferry.translation.Phrasebook;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.SuggestLiteralString;
import net.minecraft.network.chat.Component;

public final class ConfigCommand {
	private static final String VALUE_ARGUMENT = "value";
	private static final String API_URL_SUFFIX = ".apiUrl";
	private static final String TOKEN_VARIABLE_SUFFIX = ".tokenEnvironmentVariable";

	private final BridgeControl control;
	private final TokenEnvironment tokens;

	public ConfigCommand(BridgeControl control, TokenEnvironment tokens) {
		this.control = control;
		this.tokens = tokens;
	}

	public void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> register(dispatcher));
	}

	private void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		LiteralArgumentBuilder<CommandSourceStack> set = Commands.literal("set");
		ConfigFields.of(ChatFerryConfig.DEFAULT).forEach((field, defaultValue) -> set.then(Commands.literal(field)
			.then(Commands.argument(VALUE_ARGUMENT, StringArgument.greedyString())
				.suggests(SuggestLiteralString.suggestLiteral(knownValues(field, defaultValue.isBoolean())))
				.executes(context -> setField(context, field)))));
		dispatcher.register(Commands.literal("chatferry")
			.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_OWNERS))
			.executes(context -> showState(context.getSource()))
			.then(set)
			.then(Commands.literal("reload").executes(context -> reload(context.getSource()))));
	}

	private static String[] knownValues(String field, boolean isBoolean) {
		return switch (field) {
			case "accountType" -> new String[] {"bot", "user"};
			case "language" -> new String[] {"en_us", "ru_ru"};
			default -> isBoolean ? new String[] {"true", "false"} : new String[0];
		};
	}

	private int setField(CommandContext<CommandSourceStack> context, String field) {
		CommandReply reply = new CommandReply(context.getSource());
		if (decidesWhereTokenGoes(field) && !ServerConsole.hasSent(context.getSource())) {
			reply.refuse(new Phrase("chatferry.command.console_only", field));
			return 0;
		}
		control.set(field, StringArgument.getString(context, VALUE_ARGUMENT).strip(), reply);
		return 1;
	}

	private static boolean decidesWhereTokenGoes(String field) {
		return field.endsWith(API_URL_SUFFIX) || field.endsWith(TOKEN_VARIABLE_SUFFIX);
	}

	private int reload(CommandSourceStack source) {
		control.reload(new CommandReply(source));
		return 1;
	}

	private int showState(CommandSourceStack source) {
		Phrasebook phrasebook = CommandReply.phrasebookOf(source);
		List<String> lines = new ArrayList<>(control.state().stream().map(phrasebook::text).toList());
		control.config().ifPresent(config -> ConfigFields.of(config).forEach((field, value) ->
			lines.add(describe(field, value.getAsString(), phrasebook))
		));
		source.sendSystemMessage(Component.literal(String.join("\n", lines)));
		return 1;
	}

	private String describe(String field, String value, Phrasebook phrasebook) {
		String line = field + ": " + value;
		if (!field.endsWith(TOKEN_VARIABLE_SUFFIX)) {
			return line;
		}
		return line + " (" + phrasebook.text(new Phrase(tokens.hasToken(value) ? "chatferry.state.token_set" : "chatferry.state.token_not_set")) + ")";
	}
}

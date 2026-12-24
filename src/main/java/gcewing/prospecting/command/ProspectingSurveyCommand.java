package gcewing.prospecting.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import gcewing.prospecting.survey.PlayerSurveyData;
import gcewing.prospecting.survey.SurveyOreCatalog;
import gcewing.prospecting.survey.SurveyOreSelection;
import gcewing.prospecting.survey.network.SurveyChunkServerHandler;

/** Player ore-display controls: /pcsurvey ores [all|none|only <ore>...] */
public final class ProspectingSurveyCommand {

    private ProspectingSurveyCommand() {}

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("pcsurvey")
                .requires(source -> true)
                .then(Commands.literal("ores")
                    .executes(ProspectingSurveyCommand::show)
                    .then(Commands.argument("mode", StringArgumentType.greedyString())
                        .executes(ProspectingSurveyCommand::process))));
    }

    private static int show(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        PlayerSurveyData data = PlayerSurveyData.get(player.level(), player.getUUID());
        sendSelection(context.getSource(), data.getOreSelection());
        return 1;
    }

    private static int process(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        PlayerSurveyData data = PlayerSurveyData.get(player.level(), player.getUUID());
        String[] arguments = StringArgumentType.getString(context, "mode").trim().split("\\s+");

        SurveyOreSelection selection;
        if (arguments.length == 1 && "all".equalsIgnoreCase(arguments[0])) {
            selection = SurveyOreSelection.showAll();
        } else if (arguments.length == 1 && "none".equalsIgnoreCase(arguments[0])) {
            selection = SurveyOreSelection.custom(List.of());
        } else if (arguments.length >= 2 && "only".equalsIgnoreCase(arguments[0])) {
            selection = SurveyOreSelection.custom(resolveDiscoveredOreNames(data, arguments));
        } else {
            throw new com.mojang.brigadier.exceptions.SimpleCommandExceptionType(
                Component.literal("/pcsurvey ores <all|none|only <ore>...>")).create();
        }

        data.setOreSelection(selection);
        SurveyChunkServerHandler.INSTANCE.notifySelectionChanged(player);
        SurveyChunkServerHandler.INSTANCE.sendSelectionState(player);
        sendSelection(context.getSource(), selection);
        return 1;
    }

    private static List<String> resolveDiscoveredOreNames(PlayerSurveyData data, String[] arguments)
        throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        Set<String> discoveredOreNames = SurveyOreCatalog.getSelectableOreNames(data);
        List<String> resolvedNames = new ArrayList<String>();
        for (int i = 1; i < arguments.length; i++) {
            String resolvedName = findIgnoringCase(discoveredOreNames, arguments[i]);
            if (resolvedName == null)
                throw new com.mojang.brigadier.exceptions.SimpleCommandExceptionType(
                    Component.translatable("prospectingcraft.command.ore_unknown", arguments[i])).create();
            resolvedNames.add(resolvedName);
        }
        return resolvedNames;
    }

    private static String findIgnoringCase(Set<String> names, String requestedName) {
        for (String name : names) if (name.equalsIgnoreCase(requestedName)) return name;
        return null;
    }

    private static void sendSelection(CommandSourceStack source, SurveyOreSelection selection) {
        if (selection.getMode() == SurveyOreSelection.Mode.SHOW_ALL) {
            source.sendSuccess(() -> Component.translatable("prospectingcraft.command.ores_all"), false);
            return;
        }
        if (selection.getSelectedOreNames().isEmpty()) {
            source.sendSuccess(() -> Component.translatable("prospectingcraft.command.ores_none"), false);
            return;
        }
        String joined = String.join(", ", selection.getSelectedOreNames());
        source.sendSuccess(() -> Component.translatable("prospectingcraft.command.ores_only", joined), false);
    }
}

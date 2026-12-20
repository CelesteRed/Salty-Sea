package com.celestered.saltysea.command;

import com.celestered.saltysea.world.ChunkJobs;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /saltysea convert|revert|scan <radius> [<x> <z>]}, {@code /saltysea status}, {@code /saltysea stop}.
 * Works in the dimension the command runs in ({@code /execute in ... run saltysea ...} for another one).
 */
public final class SaltySeaCommand {
    private SaltySeaCommand() {}

    public static void register(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("saltysea").requires(s -> s.hasPermission(2));
        for (ChunkJobs.Mode mode : ChunkJobs.Mode.values()) {
            String name = mode.name().toLowerCase(Locale.ROOT);
            root.then(Commands.literal(name)
                    .then(Commands.argument("radius", IntegerArgumentType.integer(0, 100_000))
                            .executes(ctx -> {
                                Vec3 at = ctx.getSource().getPosition();
                                return start(ctx, mode, (int) Math.floor(at.x), (int) Math.floor(at.z));
                            })
                            .then(Commands.argument("x", IntegerArgumentType.integer())
                                    .then(Commands.argument("z", IntegerArgumentType.integer())
                                            .executes(ctx -> start(ctx, mode,
                                                    IntegerArgumentType.getInteger(ctx, "x"),
                                                    IntegerArgumentType.getInteger(ctx, "z")))))));
        }
        root.then(Commands.literal("status").executes(ctx -> {
            long loadChunks = com.celestered.saltysea.world.ChunkSalter.LOAD_CHUNKS.get();
            long mainChunks = com.celestered.saltysea.world.ChunkSalter.MAIN_CHUNKS.get();
            String loadAvg = String.format(Locale.ROOT, "%.2f", loadChunks == 0 ? 0 : com.celestered.saltysea.world.ChunkSalter.LOAD_NANOS.get() / 1e6 / loadChunks);
            String mainAvg = String.format(Locale.ROOT, "%.2f", mainChunks == 0 ? 0 : com.celestered.saltysea.world.ChunkSalter.MAIN_NANOS.get() / 1e6 / mainChunks);
            int[] backlog = com.celestered.saltysea.world.ChunkSalter.backlog(ctx.getSource().getLevel());
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.saltysea.status.loading",
                    String.format(Locale.ROOT, "%,d", loadChunks),
                    String.format(Locale.ROOT, "%,d", com.celestered.saltysea.world.ChunkSalter.LOAD_BLOCKS.get()), loadAvg), false);
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.saltysea.status.main",
                    String.format(Locale.ROOT, "%,d", mainChunks), mainAvg, backlog[0], backlog[1], backlog[2], backlog[3]), false);
            if (ChunkJobs.jobs().isEmpty()) {
                ctx.getSource().sendSuccess(() -> Component.translatable("commands.saltysea.status.none"), false);
            }
            for (ChunkJobs.Job job : ChunkJobs.jobs()) {
                String line = job.describe();
                ctx.getSource().sendSuccess(() -> Component.literal(line), false);
            }
            return ChunkJobs.jobs().size();
        }));
        root.then(Commands.literal("stop").executes(ctx -> {
            int n = ChunkJobs.stopAll(ctx.getSource().getServer());
            ctx.getSource().sendSuccess(() -> Component.translatable("commands.saltysea.stop", n), true);
            return n;
        }));
        dispatcher.register(root);
    }

    private static int start(CommandContext<CommandSourceStack> ctx, ChunkJobs.Mode mode, int x, int z) {
        int radius = IntegerArgumentType.getInteger(ctx, "radius");
        ChunkJobs.Job job = ChunkJobs.start(mode, ctx.getSource().getLevel(), x, z, radius, ctx.getSource());
        String line = job.describe();
        ctx.getSource().sendSuccess(() -> Component.translatable("commands.saltysea.started", line), true);
        return 1;
    }
}

package com.noxantgames.catastrophes;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class CatCommand {
    private interface Factory { Disaster make(Disaster.Ctx c); }

    public static final String[] NAMES = {"meteor", "tsunami", "hurricane", "nuke", "earthquake", "meltdown"};
    private static final String[] LABELS = {"Meteor", "Tsunami", "Hurricane", "Nuclear bomb", "Earthquake", "Nuclear meltdown"};
    private static final Factory[] FACTORIES = {Meteorite::new, Tsunami::new, Hurricane::new, NukeBomb::new, Earthquake::new, NuclearPlant::new};

    private CatCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("cataclysm").requires(s -> s.hasPermission(2));
        root.executes(c -> {
            c.getSource().sendSuccess(() -> Component.literal(
                    "§e/cataclysm <meteor|tsunami|hurricane|nuke|earthquake|meltdown> [level 1-5] [x y z]\n"
                  + "§7Without coordinates: the block you are looking at. §e/cataclysm stop §7| §e/cataclysm destruction <true|false>\n"
                  + "§7§e/cataclysm wand §7gives you the Cataclysm Wand."), false);
            return 1;
        });
        for (int i = 0; i < NAMES.length; i++) {
            final int k = i;
            root.then(Commands.literal(NAMES[k])
                .executes(c -> launch(c.getSource(), k, 3, null))
                .then(Commands.argument("level", IntegerArgumentType.integer(1, 5))
                    .executes(c -> launch(c.getSource(), k, IntegerArgumentType.getInteger(c, "level"), null))
                    .then(Commands.argument("pos", BlockPosArgument.blockPos())
                        .executes(c -> launch(c.getSource(), k, IntegerArgumentType.getInteger(c, "level"),
                                BlockPosArgument.getBlockPos(c, "pos"))))));
        }
        root.then(Commands.literal("stop").executes(c -> {
            int n = DisasterManager.stopAll();
            c.getSource().sendSuccess(() -> Component.literal("§a" + n + " cataclysm(s) stopped."), true);
            return n;
        }));
        root.then(Commands.literal("destruction").then(Commands.argument("enabled", BoolArgumentType.bool()).executes(c -> {
            DisasterManager.destruction = BoolArgumentType.getBool(c, "enabled");
            c.getSource().sendSuccess(() -> Component.literal("§aBlock destruction: " + DisasterManager.destruction), true);
            return 1;
        })));
        root.then(Commands.literal("particles").then(Commands.argument("enabled", BoolArgumentType.bool()).executes(c -> {
            Fx.vanilla = BoolArgumentType.getBool(c, "enabled");
            c.getSource().sendSuccess(() -> Component.literal("§aVanilla particles: " + Fx.vanilla), true);
            return 1;
        })));
        root.then(Commands.literal("wand").executes(c -> {
            ServerPlayer p = c.getSource().getPlayerOrException();
            p.addItem(new ItemStack(CatastrophesMod.WAND));
            c.getSource().sendSuccess(() -> Component.literal("§dYou received the Cataclysm Wand."), false);
            return 1;
        }));
        LiteralCommandNode<CommandSourceStack> node = d.register(root);
        d.register(Commands.literal("catastrophe").requires(s -> s.hasPermission(2)).redirect(node));
    }

    /** Lance une catastrophe (commande et baguette). pos == null : bloc visé (ou devant le joueur pour le tsunami). */
    public static int launch(CommandSourceStack s, int kind, int lvl, BlockPos pos) {
        ServerLevel level = s.getLevel();
        Vec3 dir = new Vec3(1, 0, 0);
        if (s.getEntity() instanceof ServerPlayer p) {
            Vec3 look = p.getLookAngle();
            dir = new Vec3(-look.x, 0, -look.z);
            if (pos == null) {
                double hl = Math.sqrt(look.x * look.x + look.z * look.z);
                if (kind == 1) {
                    double D = 120 + 20 * lvl;
                    pos = hl > 1e-3 ? BlockPos.containing(p.getX() + look.x / hl * D, p.getY(), p.getZ() + look.z / hl * D) : p.blockPosition();
                } else {
                    HitResult hit = p.pick(300.0, 1.0f, false);
                    pos = hit.getType() == HitResult.Type.BLOCK ? ((BlockHitResult) hit).getBlockPos() : p.blockPosition();
                }
            }
        } else if (pos == null) {
            pos = BlockPos.containing(s.getPosition());
        }
        DisasterManager.add(FACTORIES[kind].make(new Disaster.Ctx(level, pos, lvl, dir)));
        final BlockPos at = pos;
        final String label = LABELS[kind];
        s.sendSuccess(() -> Component.literal("§c" + label + " level " + lvl + " at " + at.toShortString()), true);
        return 1;
    }
}

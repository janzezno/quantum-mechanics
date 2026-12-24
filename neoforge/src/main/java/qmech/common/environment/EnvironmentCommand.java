package qmech.common.environment;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import qmech.common.QMLang;
import qmech.common.Units;
import qmech.physics.quantum.Decoherence;
import qmech.physics.quantum.Environment;

/**
 * {@code /qmech environment [<pos>]}, for operators (permission level 2): the temperature, electromagnetic noise and
 * radiation at a block, and the T₁ and T₂ they give a qubit there. Without a position it reads the block the command
 * runs at.
 */
public final class EnvironmentCommand {

    private EnvironmentCommand() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("qmech")
                .then(Commands.literal("environment")
                        .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .executes(context -> show(context.getSource(), BlockPos.containing(context.getSource().getPosition())))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(context -> show(context.getSource(), BlockPosArgument.getLoadedBlockPos(context, "pos"))))));
    }

    private static int show(CommandSourceStack source, BlockPos pos) throws CommandSyntaxException {
        ServerLevel level = source.getLevel();
        if (!level.isLoaded(pos)) {
            throw BlockPosArgument.ERROR_NOT_LOADED.create();
        }
        Environment environment = Environments.sample(level, pos);
        Decoherence decoherence = Environments.decoherence(environment);
        String where = pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
        source.sendSuccess(() -> QMLang.COMMAND_ENVIRONMENT.translate(where, Units.temperature(environment.temperature()),
                Units.number(environment.noise()), Units.number(environment.radiation())), false);
        source.sendSuccess(() -> QMLang.COMMAND_ENVIRONMENT_QUBIT.translate(Units.duration(decoherence.t1()), Units.duration(decoherence.t2()),
                Units.number(decoherence.equilibriumZ())), false);
        return (int) Math.round(environment.temperature());
    }
}

package arsmagicalegacy.tests;

import at.minecraftschurli.mods.arsmagicalegacy.api.constants.AMRegistries;
import at.minecraftschurli.mods.arsmagicalegacy.api.ritual.Ritual;
import at.minecraftschurli.mods.arsmagicalegacy.api.ritual.RitualRequirement;
import at.minecraftschurli.mods.arsmagicalegacy.ritual.requirement.EnvironmentAttributeRitualRequirement;
import net.minecraft.core.Holder;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.level.MoonPhase;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.nio.file.Files;
import java.nio.file.Path;

/** Checks the loaded ritual against real moon timeline values, without spawning entities. */
@Mod("ars_life_guardian_test")
public final class LifeGuardianMoonTest {
    public LifeGuardianMoonTest() {
        if (!Boolean.getBoolean("ars.lifeGuardian.test")) {
            throw new IllegalStateException("This test addon requires -Dars.lifeGuardian.test=true");
        }
        NeoForge.EVENT_BUS.addListener(this::registerCommand);
    }

    private void registerCommand(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("lifeGuardianMoonTest")
            .requires(source -> source.getEntity() == null)
            .executes(context -> run(context.getSource().getServer())));
    }

    private int run(MinecraftServer server) {
        if (!server.getLocalIp().equals("127.0.0.1") || server.getPlayerCount() != 0) {
            throw new IllegalStateException("Use a disposable loopback server without players");
        }
        ServerLevel level = server.overworld();
        Holder<WorldClock> clock = level.registryAccess().lookupOrThrow(Registries.WORLD_CLOCK).getOrThrow(WorldClocks.OVERWORLD);
        long originalTime = level.clockManager().getTotalTicks(clock);
        Ritual<?> ritual = AMRegistries.rituals(level.registryAccess())
            .getValue(Identifier.parse("arsmagicalegacy:spawn_life_guardian"));
        RitualRequirement requirement = ritual.requirements().stream()
            .filter(value -> value instanceof EnvironmentAttributeRitualRequirement<?> environment
                && environment.value().type() == EnvironmentAttributes.MOON_PHASE)
            .findFirst().orElseThrow();
        try {
            for (int day = 0; day < 8; day++) {
                level.clockManager().setTotalTicks(clock, day * 24000L + 18000);
                level.environmentAttributes().invalidateTickCache();
                MoonPhase phase = level.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, Vec3.ZERO);
                boolean accepted = requirement.test(null, level, Vec3.ZERO);
                if (accepted != (phase == MoonPhase.FULL_MOON)) {
                    throw new AssertionError("Life Guardian moon requirement: " + phase + ", accepted=" + accepted);
                }
            }
            try {
                Files.writeString(Path.of("life-guardian-moon-test.txt"), "PASS: all eight moon phases\n");
            } catch (java.io.IOException exception) {
                throw new java.io.UncheckedIOException(exception);
            }
            return 1;
        } finally {
            level.clockManager().setTotalTicks(clock, originalTime);
            level.environmentAttributes().invalidateTickCache();
        }
    }
}

/*******************************************************************************
 * HellFirePvP / Astral Sorcery 2024
 ******************************************************************************/
package hellfirepvp.astralsorcery.common.network.play.server;

import hellfirepvp.astralsorcery.client.effect.CrystalEffects;
import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import hellfirepvp.astralsorcery.client.effect.LiquidEffects;
import hellfirepvp.astralsorcery.client.effect.RockCrystalEffects;
import hellfirepvp.astralsorcery.common.block.tile.BlockGemCrystalCluster;
import hellfirepvp.astralsorcery.common.lib.SoundsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.function.Supplier;

/**
 * Server â†’ Client: triggers a specific visual/sound effect at a location.
 * Used for one-shot effects like ritual activation, altar crafting completion,
 * attunement bursts, and transmutation completion.
 *
 * <p>Each effect type is identified by an enum ordinal. The client handler
 * interprets the type and spawns the appropriate particles/sounds.</p>
 *
 * <p>1.16 â†’ 1.20: Packet format unchanged. Client effect dispatch stable.</p>
 */
public class PktPlayEffect {

    @Nonnull
    private final EffectType effectType;
    @Nonnull
    private final BlockPos position;
    private final int auxData;
    @Nullable
    private final BlockPos target;

    public PktPlayEffect(@Nonnull EffectType effectType, @Nonnull BlockPos position) {
        this(effectType, position, 0);
    }

    public PktPlayEffect(@Nonnull EffectType effectType, @Nonnull BlockPos position, int auxData) {
        this(effectType, position, auxData, null);
    }

    /** @param target second position of effects that go from one place to another */
    public PktPlayEffect(@Nonnull EffectType effectType, @Nonnull BlockPos position, int auxData,
                         @Nullable BlockPos target) {
        this.effectType = effectType;
        this.position = position;
        this.auxData = auxData;
        this.target = target;
    }

    @Nonnull
    public static PktPlayEffect blockEffect(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        return new PktPlayEffect(EffectType.BLOCK_EFFECT, pos, Block.getId(state));
    }

    @Nonnull
    public EffectType getEffectType() {
        return effectType;
    }

    @Nonnull
    public BlockPos getPosition() {
        return position;
    }

    public int getAuxData() {
        return auxData;
    }

    public static void encode(@Nonnull PktPlayEffect pkt, @Nonnull FriendlyByteBuf buf) {
        buf.writeVarInt(pkt.effectType.ordinal());
        buf.writeBlockPos(pkt.position);
        buf.writeVarInt(pkt.auxData);
        buf.writeNullable(pkt.target, FriendlyByteBuf::writeBlockPos);
    }

    @Nonnull
    public static PktPlayEffect decode(@Nonnull FriendlyByteBuf buf) {
        int typeOrd = buf.readVarInt();
        BlockPos pos = buf.readBlockPos();
        int aux = buf.readVarInt();
        BlockPos target = buf.readNullable(FriendlyByteBuf::readBlockPos);
        EffectType type = EffectType.values()[Math.min(typeOrd, EffectType.values().length - 1)];
        return new PktPlayEffect(type, pos, aux, target);
    }

    public static void handle(@Nonnull PktPlayEffect pkt,
                               @Nonnull Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> handleClient(pkt));
        context.setPacketHandled(true);
    }

    @OnlyIn(Dist.CLIENT)
    private static void handleClient(@Nonnull PktPlayEffect pkt) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        Vec3 center = Vec3.atCenterOf(pkt.position);

        switch (pkt.effectType) {
            case ALTAR_CRAFT_COMPLETE -> {
                boolean isChaining = pkt.auxData != 0;
                if (level.getBlockEntity(pkt.position) instanceof BlockEntityAltar altar) {
                    altar.playCraftFinishEffects(isChaining);
                }
                if (!isChaining) {
                    level.playLocalSound(pkt.position, SoundsAS.ALTAR_CRAFT_FINISH.get(), SoundSource.BLOCKS,
                            0.6F, 1F, false);
                }
            }
            case SHOOTING_STAR_IMPACT -> {
                EffectHelper.flareStarlight(center);
                EffectHelper.burstStarlight(center);
                EffectHelper.burstStarlight(center);
            }
            case CELESTIAL_CRYSTAL_DESCEND -> {
                EffectHelper.crystalGrowthCluster(center, new Color(180, 220, 255), 8, 0.3f);
                EffectHelper.sparkleCloud(center, 0.5f, EffectHelper.randomStarlightColor(), 8, 0.1f, 40);
            }
            case WELL_CATALYST_BREAK -> CrystalEffects.playBurst(center.add(0, 0.8, 0));
            case CELESTIAL_CRYSTAL_BREAK -> CrystalEffects.playCelestialBreak(pkt.position);
            case GEM_CRYSTAL_BREAK -> CrystalEffects.playGemBreak(pkt.position,
                    BlockGemCrystalCluster.GrowthStageType.values()[pkt.auxData]);
            case INFUSION_COMPLETE ->
                LiquidEffects.playInfusionFinish(pkt.position, BuiltInRegistries.FLUID.byId(pkt.auxData));
            case TRANSMUTATION_TICK -> EffectHelper.sparkleFloating(randomPosIn(level, pkt.position),
                    Color.WHITE, 0.15F + level.random.nextFloat() * 0.1F, 30);
            case LIGHTNING -> {
                if (pkt.target != null) {
                    EffectHelper.lightning(center, Vec3.atCenterOf(pkt.target), new Color(pkt.auxData), 8, 0.4F, 12);
                }
            }
            case BEAM_BREAK -> level.addDestroyBlockEffect(pkt.position, Block.stateById(pkt.auxData));
            case BLOCK_EFFECT -> EffectHelper.blockEffect(level, pkt.position, Block.stateById(pkt.auxData));
            case MELT_BLOCK -> {
                for (int i = 0; i < 5; i++) {
                    level.addParticle(ParticleTypes.FLAME, pkt.position.getX() + level.random.nextFloat(),
                            pkt.position.getY() + 0.2, pkt.position.getZ() + level.random.nextFloat(),
                            0, 0.016 + level.random.nextFloat() * 0.02, 0);
                }
            }
            case CROP_GROWTH -> {
                for (int i = 0; i < 8; i++) {
                    EffectHelper.sparkleFloating(randomPosIn(level, pkt.position), new Color(0x3CC030), 0.15F, 30);
                }
            }
            case CELESTIAL_STRIKE -> EffectHelper.celestialStrike(Vec3.atBottomCenterOf(pkt.position));
            case ROCK_CRYSTAL_COLUMN -> RockCrystalEffects.playColumn(level, pkt.position);
            case ROCK_CRYSTAL_SPARKS -> RockCrystalEffects.playSparks(level, pkt.position);
            case CONSTELLATION_PING -> {
                for (int i = 0; i < 6; i++) {
                    Vec3 motion = Vector3.random().multiply(0.015).toVec3();
                    EffectHelper.sparkle(center.add(Vector3.random().multiply(0.25).toVec3()), new Color(pkt.auxData),
                                    0.25F + level.random.nextFloat() * 0.15F, 35 + level.random.nextInt(20))
                            .setMotion(motion.x, motion.y, motion.z);
                }
            }
            case BLOCK_HARVEST_DRAW -> {
                if (pkt.target == null) return;
                for (int i = 0; i < 10; i++) {
                    Vec3 at = Vec3.atLowerCornerOf(pkt.position)
                            .add(level.random.nextFloat(), level.random.nextFloat(), level.random.nextFloat());
                    EffectHelper.sparkleTo(at, Vec3.atCenterOf(pkt.target), Vec3.ZERO,
                            0.04 + level.random.nextFloat() * 0.05,
                            level.random.nextFloat() > 0.8F ? Color.WHITE : new Color(pkt.auxData),
                            0.15F + level.random.nextFloat() * 0.05F, 30 + level.random.nextInt(20));
                }
            }
            case LIQUID_FOUNTAIN -> LiquidEffects.playFountain(pkt.position, BuiltInRegistries.FLUID.byId(pkt.auxData));
            default -> {}
        }
    }

    @Nonnull
    @OnlyIn(Dist.CLIENT)
    private static Vec3 randomPosIn(@Nonnull ClientLevel level, @Nonnull BlockPos pos) {
        return new Vec3(pos.getX() + level.random.nextFloat(), pos.getY() + level.random.nextFloat(),
                pos.getZ() + level.random.nextFloat());
    }

    /**
     * Types of one-shot visual effects that can be triggered from the server.
     */
    public enum EffectType {
        /** Altar crafting complete â€” burst of starlight particles upward. */
        ALTAR_CRAFT_COMPLETE,

        /** Shooting star impact â€” explosion of starlight particles. */
        SHOOTING_STAR_IMPACT,

        /** Celestial crystal descent â€” trail of constellation sparks. */
        CELESTIAL_CRYSTAL_DESCEND,

        /** The catalyst of a lightwell breaks. */
        WELL_CATALYST_BREAK,

        /** A cluster of celestial crystals breaks. */
        CELESTIAL_CRYSTAL_BREAK,

        /** A cluster of gem crystals breaks, the data is its stage. */
        GEM_CRYSTAL_BREAK,

        /** An infuser is done, the data is the id of the fluid. */
        INFUSION_COMPLETE,

        /** Starlight reaches a block that it transmutes. */
        TRANSMUTATION_TICK,

        /** Lightning to the target, in the color of the data. */
        LIGHTNING,

        /** The beam of a lens works on breaking the block state of the data. */
        BEAM_BREAK,

        /** The block state of the data was placed or broken by magic. */
        BLOCK_EFFECT,

        /** The beam of a lens melts a block. */
        MELT_BLOCK,

        /** A plant grows by magic. */
        CROP_GROWTH,

        /** Starlight strikes the ground. */
        CELESTIAL_STRIKE,

        /** A light rises from the surface above a rock crystal ore. */
        ROCK_CRYSTAL_COLUMN,

        /** A rock crystal ore shows through the ground. */
        ROCK_CRYSTAL_SPARKS,

        /** A ritual looked at a position, the data is the color of its constellation. */
        CONSTELLATION_PING,

        /** A tree beacon at the target harvested a block, the data is the color. */
        BLOCK_HARVEST_DRAW,

        /** A resonator found liquid below a chunk, the data is the id of the fluid. */
        LIQUID_FOUNTAIN
    }
}

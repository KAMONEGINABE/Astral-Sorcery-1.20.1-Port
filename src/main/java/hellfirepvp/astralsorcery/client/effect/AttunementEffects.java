package hellfirepvp.astralsorcery.client.effect;

import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.client.util.sound.ClientSoundHelper;
import hellfirepvp.astralsorcery.client.util.sound.FadeSound;
import hellfirepvp.astralsorcery.client.util.sound.PositionedLoopSound;
import hellfirepvp.astralsorcery.common.constellation.ConstellationRegistry;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.star.StarConnection;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.crafting.nojson.attunement.AttunementRecipe;
import hellfirepvp.astralsorcery.common.crafting.nojson.attunement.active.ActiveCrystalAttunementRecipe;
import hellfirepvp.astralsorcery.common.crafting.nojson.attunement.active.ActivePlayerAttunementRecipe;
import hellfirepvp.astralsorcery.common.data.research.ResearchHelper;
import hellfirepvp.astralsorcery.common.item.ItemConstellationPaper;
import hellfirepvp.astralsorcery.common.lib.ColorsAS;
import hellfirepvp.astralsorcery.common.lib.SoundsAS;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAttunementAltar;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What is seen and heard around an attunement altar. */
@OnlyIn(Dist.CLIENT)
public class AttunementEffects {

    private static final Color BEAM_COLOR = ColorsAS.DEFAULT_GENERIC_PARTICLE;
    private static final double SHOW_CONSTELLATION_RANGE = 16;
    private static final int STRUCTURE_RADIUS = 7;

    private final BlockEntityAttunementAltar altar;
    private final RandomSource random = RandomSource.create();
    private final Map<BlockPos, FXFacingSprite> starSprites = new HashMap<>();

    @Nullable
    private PositionedLoopSound idleSound;
    /** The recipe the effects below belong to. */
    @Nullable
    private AttunementRecipe.Active<?> recipe;
    @Nullable
    private PositionedLoopSound crystalSound;
    @Nullable
    private FXFacingSprite crystalFlare;

    public AttunementEffects(@Nonnull BlockEntityAttunementAltar altar) {
        this.altar = altar;
    }

    public void tick() {
        Level level = altar.getLevel();
        if (level == null) return;
        updateRecipe();
        IConstellation constellation = altar.getActiveConstellation();
        updateStarSprites(constellation);
        if (!altar.hasMultiblock() || !altar.doesSeeSky()) return;

        if (random.nextBoolean()) {
            EffectHelper.sparkle(atAltar(random.nextFloat() * 15 - 7.5, 0.01, random.nextFloat() * 15 - 7.5),
                    Color.WHITE, 0.3F + random.nextFloat() * 0.1F, 40)
                    .setAlphaFadeInOut(0.7F);
        }
        float night = DayTimeHelper.getCurrentDaytimeDistribution(level);
        boolean active = altar.isActive();
        if (!active) {
            showHeldConstellation(night);
        }
        if (constellation != null) {
            if (night >= 0.1F && recipe == null) {
                altar.getConstellationPositions(constellation).forEach(pos -> starMotes(constellation, pos, night));
            }
            rise(around(altar.getBlockPos(), 0.65), constellation.getConstellationColor().brighter(),
                    0.2F + random.nextFloat() * 0.1F, 0.03 + random.nextFloat() * 0.015, 0.85F * night, 40);
        }
        if (active && constellation != null) {
            connectStars(constellation);
            if (recipe == null) {
                playIdleSound();
            }
        }
        if (recipe instanceof ActiveCrystalAttunementRecipe) {
            tickCrystal(recipe.getConstellation(), recipe.getTick());
        } else if (recipe instanceof ActivePlayerAttunementRecipe) {
            tickPlayer(recipe.getConstellation(), recipe.getTick());
        }
    }

    // =========================================================================
    // Altar without anything on it
    // =========================================================================

    private void updateStarSprites(@Nullable IConstellation constellation) {
        Set<BlockPos> stars = constellation != null && altar.isActive()
                ? altar.getConstellationPositions(constellation) : Set.of();
        starSprites.entrySet().removeIf(entry -> {
            if (stars.contains(entry.getKey()) && !entry.getValue().isDead()) return false;
            entry.getValue().setDead();
            return true;
        });
        for (BlockPos pos : stars) {
            starSprites.computeIfAbsent(pos, star -> EffectHelper.facingSprite(Vec3.atCenterOf(star),
                    TexturesAS.TEX_RELAY_FLARE, 8, 6, 1.4F, sprite -> altar.isActive()));
        }
    }

    /** Shows where the relays have to be for the constellation on the paper in the hand of the player. */
    private void showHeldConstellation(float night) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || night < 0.1F
                || player.distanceToSqr(Vec3.atBottomCenterOf(altar.getBlockPos()))
                >= SHOW_CONSTELLATION_RANGE * SHOW_CONSTELLATION_RANGE) {
            return;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            if (!(held.getItem() instanceof ItemConstellationPaper)) continue;
            ResourceLocation key = ItemConstellationPaper.getConstellation(held);
            IConstellation constellation = key != null ? ConstellationRegistry.getConstellation(key) : null;
            if (constellation != null && ResearchHelper.getClientProgress().hasDiscovered(key)) {
                altar.getConstellationPositions(constellation).forEach(pos -> starMotes(constellation, pos, night));
            }
            return;
        }
    }

    private void starMotes(@Nonnull IConstellation constellation, @Nonnull BlockPos pos, float night) {
        if (random.nextInt(3) == 0) {
            rise(around(pos, 0.25), constellation.getConstellationColor(), 0.15F + random.nextFloat() * 0.1F,
                    0.03 + random.nextFloat() * 0.01, 0.6F * night, 40);
        } else if (random.nextInt(3) == 0) {
            rise(around(pos, 0.5), BEAM_COLOR, 0.4F + random.nextFloat() * 0.2F, 0.005, 0.6F * night,
                    60 + random.nextInt(40));
        }
    }

    private void connectStars(@Nonnull IConstellation constellation) {
        boolean beam = altar.getTicksExisted() % 50 == 0;
        for (StarConnection connection : constellation.getStarConnections()) {
            Vec3 from = Vec3.atCenterOf(altar.getStarPosition(connection.from));
            Vec3 to = Vec3.atCenterOf(altar.getStarPosition(connection.to));
            if (beam) {
                EffectHelper.lightbeam(from, to, BEAM_COLOR, 0.8F, 64);
                EffectHelper.lightbeam(to, from, BEAM_COLOR, 0.8F, 64);
            }
            if (random.nextBoolean()) {
                EffectHelper.sparkle(to.lerp(from, random.nextFloat()).add(offset(0.25)),
                        constellation.getConstellationColor(), 0.2F + random.nextFloat() * 0.1F,
                        20 + random.nextInt(10));
            }
        }
    }

    private void playIdleSound() {
        if (ClientSoundHelper.getSoundVolume(SoundSource.BLOCKS) <= 0) {
            idleSound = null;
        } else if (idleSound == null || idleSound.hasStoppedPlaying()) {
            idleSound = ClientSoundHelper.playSoundLoopFadeInClient(SoundsAS.ATTUNEMENT_ALTAR_IDLE.get(),
                    SoundSource.BLOCKS, atAltar(0, 1, 0), 0.4F, 1F, false,
                    sound -> !altar.isActive() || altar.getActiveRecipe() != null
                            || ClientSoundHelper.getSoundVolume(SoundSource.BLOCKS) <= 0)
                    .setFadeInTicks(20).setFadeOutTicks(20);
        }
    }

    // =========================================================================
    // Attunement
    // =========================================================================

    private void updateRecipe() {
        AttunementRecipe.Active<?> previous = recipe;
        AttunementRecipe.Active<?> current = altar.getActiveRecipe();
        if (previous == current) return;
        recipe = current;
        if (previous instanceof ActiveCrystalAttunementRecipe && previous.isFinished(altar)) {
            ClientSoundHelper.playSoundClientWorld(SoundsAS.ATTUNEMENT_ALTAR_ITEM_FINISH.get(), SoundSource.BLOCKS,
                    altar.getBlockPos().above(), 1F, 1F);
        }
        if (current instanceof ActivePlayerAttunementRecipe active) {
            FadeSound sound = ClientSoundHelper.playSoundFadeInClient(SoundsAS.ATTUNEMENT_ALTAR_PLAYER_ATTUNE.get(),
                    SoundSource.BLOCKS, atAltar(0, 1, 0), 0.7F, 1F, false, playing -> !isRunning(active));
            sound.setFadeInTicks(10);
            sound.setFadeOutTicks(80);
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null && player.getUUID().equals(active.getPlayerUUID())) {
                AttunementCameraEffect.INSTANCE.start(altar, active);
            }
        }
    }

    private boolean isRunning(@Nonnull AttunementRecipe.Active<?> active) {
        return altar.isActive() && altar.getActiveRecipe() == active;
    }

    private void tickCrystal(@Nonnull IConstellation constellation, int tick) {
        AttunementRecipe.Active<?> active = recipe;
        if (active == null) return;
        if (tick == 0) {
            ClientSoundHelper.playSoundClientWorld(SoundsAS.ATTUNEMENT_ALTAR_ITEM_START.get(), SoundSource.BLOCKS,
                    altar.getBlockPos(), 1F, 1F);
        }
        if (crystalSound == null || crystalSound.hasStoppedPlaying()) {
            crystalSound = ClientSoundHelper.playSoundLoopFadeInClient(SoundsAS.ATTUNEMENT_ALTAR_ITEM_LOOP.get(),
                    SoundSource.BLOCKS, atAltar(0, 1, 0), 1F, 1F, false, sound -> !isRunning(active))
                    .setFadeInTicks(20).setFadeOutTicks(20);
        }
        if (tick >= 80 && (crystalFlare == null || crystalFlare.isDead())) {
            crystalFlare = EffectHelper.facingSprite(atAltar(0, 1.75, 0), TexturesAS.TEX_ATTUNEMENT_FLARE, 8, 6, 2.5F,
                    sprite -> isRunning(active));
        }
        if (tick >= 80 && tick % 40 == 0) {
            starBeams(constellation);
        }
        // Four arms that circle the altar, and send particles to the crystal
        for (int arm = 0; arm < 4; arm++) {
            double angle = Math.toRadians(tick * 360 / 200D + arm * 90);
            Vec3 direction = new Vec3(Math.cos(angle), 0, Math.sin(angle));
            Vec3 motion = direction.cross(new Vec3(0, 1, 0)).scale(0.1 + random.nextFloat() * 0.1)
                    .add(0, 0.15 + random.nextFloat() * 0.15, 0);
            EffectHelper.sparkleTo(atAltar(0, 0, 0).add(direction.scale(3)).add(offset(0.4)), atAltar(0, 1.75, 0),
                    motion, 0.075, random.nextInt(3) == 0 ? constellation.getConstellationColor() : Color.WHITE,
                    0.2F + random.nextFloat() * 0.1F, 60);
        }
        swirl(constellation, tick);
        edgeMotes(constellation);
        if (tick >= 200) {
            groundMotes(constellation, tick >= 400);
        }
        if (tick >= 460 && tick % 5 == 0) {
            centerBeam(30 + random.nextInt(15));
        }
        if (tick >= 490) {
            burst(constellation, 25, 0.5F, 0.1, 60 + random.nextInt(40));
        }
    }

    private void tickPlayer(@Nonnull IConstellation constellation, int tick) {
        Vec3 target = atAltar(0, 2.5, 0);
        Color color = constellation.getConstellationColor();
        if (tick % 40 == 0) {
            starBeams(constellation);
        }
        edgeMotes(constellation);
        List<BlockPos> stars = List.copyOf(altar.getConstellationPositions(constellation));
        for (int i = 0; i < 5; i++) {
            BlockPos star = stars.get(random.nextInt(stars.size()));
            if (tick <= 380) {
                rise(around(star, 0.6), Color.WHITE, 0.3F + random.nextFloat() * 0.15F,
                        0.015 + random.nextFloat() * 0.01, 0.6F, 60 + random.nextInt(20));
            } else {
                EffectHelper.sparkleTo(around(star, 0.5), target, new Vec3(0, 0.2 + random.nextFloat() * 0.15, 0),
                        0.08, Color.WHITE, 0.2F + random.nextFloat() * 0.1F, 60 + random.nextInt(20));
                rise(around(altar.getBlockPos(), 0.6), Color.WHITE, 0.3F + random.nextFloat() * 0.1F,
                        0.02 + random.nextFloat() * 0.01, 0.75F, 40 + random.nextInt(10));
            }
        }
        if (tick >= 220) {
            EffectHelper.sparkleTo(around(altar.getBlockPos(), 1), target,
                    new Vec3(random.nextFloat() - 0.5, 1, random.nextFloat() - 0.5).scale(0.5), 0.1,
                    random.nextBoolean() ? color : Color.WHITE, 0.2F + random.nextFloat() * 0.1F,
                    60 + random.nextInt(20));
            groundMotes(constellation, tick >= 500);
        }
        if (tick >= 400) {
            // Rings around the player
            for (int i = 0; i < (tick >= 500 ? 4 : 1); i++) {
                int ring = random.nextInt(3);
                Vec3 axis = new Vec3(Math.sin(tick * 0.03 + ring * 2), 1, Math.cos(tick * 0.023 + ring * 2));
                Vec3 side = axis.cross(new Vec3(1, 0, 0)).normalize();
                double angle = random.nextDouble() * Math.PI * 2;
                Vec3 around = side.scale(Math.cos(angle)).add(axis.normalize().cross(side).scale(Math.sin(angle)));
                EffectHelper.sparkle(target.add(around.scale(1 + ring * 0.4)),
                        random.nextBoolean() ? color : Color.WHITE, 0.2F + random.nextFloat() * 0.05F,
                        60 + random.nextInt(20))
                        .setAlphaMultiplier(0.6F);
            }
        }
        if (tick >= 600 && tick % 10 == 0) {
            centerBeam(40 + random.nextInt(20));
        }
        if (tick >= 796) {
            burst(constellation, 60, 15, 0.04, 140 + random.nextInt(60));
        }
    }

    private void starBeams(@Nonnull IConstellation constellation) {
        for (BlockPos pos : altar.getConstellationPositions(constellation)) {
            Vec3 from = Vec3.atBottomCenterOf(pos).add(offset(0.1));
            EffectHelper.lightbeam(from, from.add(0, 6, 0), BEAM_COLOR, 1.2F, 60);
        }
    }

    private void centerBeam(int maxAge) {
        Vec3 from = atAltar(0, 0, 0).add(offset(0.25));
        EffectHelper.lightbeam(from, from.add(0, 8, 0), Color.WHITE, 2.4F, maxAge);
    }

    /** Particles that leave the altar in all directions. */
    private void swirl(@Nonnull IConstellation constellation, int tick) {
        int parts = tick % 50 == 0 ? 180 : 6;
        double turn = Math.sin(tick * Math.PI * 2 / ActiveCrystalAttunementRecipe.DURATION) * 120;
        for (int i = 0; i < parts; i++) {
            double angle = Math.toRadians(i * 360D / parts + turn);
            Vec3 motion = new Vec3(-Math.cos(angle), 0, -Math.sin(angle)).scale(0.14);
            boolean colored = random.nextInt(7) == 0;
            float size = 0.2F + random.nextFloat() * 0.7F;
            EffectHelper.sparkle(atAltar(0, 0.1, 0), colored ? constellation.getConstellationColor() : Color.WHITE,
                    colored ? size * 1.4F : size, 20 + random.nextInt(30)).setMotion(motion.x, motion.y, motion.z);
        }
    }

    private void edgeMotes(@Nonnull IConstellation constellation) {
        double size = STRUCTURE_RADIUS * 2 + 1;
        for (int i = 0; i < 7; i++) {
            double edge = random.nextBoolean() ? size / 2 : -size / 2;
            double along = (random.nextFloat() - 0.5) * size;
            boolean onX = random.nextBoolean();
            EffectHelper.sparkle(atAltar(onX ? edge : along, 0.1, onX ? along : edge),
                    random.nextBoolean() ? constellation.getConstellationColor() : Color.WHITE,
                    0.3F + random.nextFloat() * 0.15F, 40 + random.nextInt(10)).setGravity(-0.0002F);
        }
    }

    private void groundMotes(@Nonnull IConstellation constellation, boolean strong) {
        for (int i = 0; i < 3; i++) {
            EffectHelper.sparkle(atAltar((random.nextFloat() - 0.5) * STRUCTURE_RADIUS * 2, 0,
                    (random.nextFloat() - 0.5) * STRUCTURE_RADIUS * 2),
                    random.nextBoolean() ? constellation.getConstellationColor() : Color.WHITE,
                    0.3F + random.nextFloat() * (strong ? 0.15F : 0.1F), 20 + random.nextInt(10)).setGravity(-0.001F);
        }
    }

    private void burst(@Nonnull IConstellation constellation, int count, float height, double speed, int maxAge) {
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double motion = speed * (0.3 + random.nextFloat() * 0.7);
            EffectHelper.sparkle(atAltar(0, random.nextFloat() * height, 0),
                    random.nextBoolean() ? constellation.getConstellationColor() : Color.WHITE,
                    0.25F + random.nextFloat() * 0.15F, maxAge)
                    .setMotion(Math.cos(angle) * motion, 0, Math.sin(angle) * motion);
        }
    }

    private void rise(@Nonnull Vec3 from, @Nonnull Color color, float scale, double speed, float alpha, int maxAge) {
        Vec3 motion = new Vec3(random.nextFloat() - 0.5, 3, random.nextFloat() - 0.5).normalize().scale(speed);
        EffectHelper.sparkle(from, color, scale, maxAge).setGravity(-0.0005F)
                .setMotion(motion.x, motion.y, motion.z)
                .setAlphaMultiplier(alpha);
    }

    /** A place on the block, next to the middle of its bottom. */
    @Nonnull
    private Vec3 around(@Nonnull BlockPos pos, double range) {
        return Vec3.atBottomCenterOf(pos).add((random.nextFloat() * 2 - 1) * range, 0,
                (random.nextFloat() * 2 - 1) * range);
    }

    @Nonnull
    private Vec3 offset(double range) {
        return new Vec3((random.nextFloat() * 2 - 1) * range, (random.nextFloat() * 2 - 1) * range,
                (random.nextFloat() * 2 - 1) * range);
    }

    @Nonnull
    private Vec3 atAltar(double x, double y, double z) {
        return Vec3.atBottomCenterOf(altar.getBlockPos()).add(x, y, z);
    }
}

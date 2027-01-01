package hellfirepvp.astralsorcery.common.item.wand;

import hellfirepvp.astralsorcery.client.structure.StructurePreview;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.item.base.ItemAS;
import hellfirepvp.astralsorcery.common.item.base.OverrideInteractItem;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.structure.PatternBlockArray;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import hellfirepvp.astralsorcery.common.tile.BlockEntityInfuser;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Random;

/**
 * Resonating Wand — the mod's primary interaction tool.
 *
 * <p>Right-clicks start altar recipes and infusions and show what is missing of structures. At night,
 * white particles show where rock crystal ore is below.</p>
 */
public class ItemWand extends ItemAS implements OverrideInteractItem {

    private static final Random RAND = new Random();

    /** Vertical range to scan below player for rock crystal ore. */
    private static final int ORE_SCAN_DEPTH = 72;
    /** Horizontal positions sampled per scan cycle. */
    private static final int ORE_SCAN_SAMPLES = 10;
    /** ±horizontal radius for ore sampling. */
    private static final int ORE_SCAN_RADIUS = 16;

    public ItemWand() {
        super(defaultProperties().stacksTo(1));
    }

    /** The server side is handled by {@link #doInteract} before the block gets the click. */
    @Override
    @Nonnull
    public InteractionResult useOn(@Nonnull UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (level.isClientSide()) {
            showUnfinishedStructure(level, ctx.getClickedPos());
            return InteractionResult.sidedSuccess(true);
        }
        return InteractionResult.PASS;
    }

    @Override
    @Nonnull
    public InteractionResult doInteract(@Nonnull Level level,
                                        @Nonnull Player player,
                                        @Nonnull InteractionHand hand,
                                        @Nonnull ItemStack stack,
                                        @Nonnull BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        PatternBlockArray unfinished = getUnfinishedStructure(level, pos);
        if (unfinished != null && player.isShiftKeyDown() && player.isCreative()) {
            unfinished.placeInWorld(level, pos);
            return InteractionResult.SUCCESS;
        }

        // The client shows what is missing
        if (unfinished != null) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof BlockEntityAltar altar) {
            altar.onWandInteract(player);
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof BlockEntityInfuser infuser && !infuser.getItemInput().isEmpty()) {
            infuser.onWandInteract(player);
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }

    @Override
    public boolean shouldInteractWhenSneaking() {
        return true;
    }

    /** The structure the block at the position needs, if it isn't complete. */
    @Nullable
    private static PatternBlockArray getUnfinishedStructure(@Nonnull Level level, @Nonnull BlockPos pos) {
        PatternBlockArray structure = level.getBlockEntity(pos) instanceof BlockEntityTick tile
                ? tile.getRequiredStructure() : null;
        return structure == null || structure.matches(level, pos) ? null : structure;
    }

    @OnlyIn(Dist.CLIENT)
    private static void showUnfinishedStructure(@Nonnull Level level, @Nonnull BlockPos pos) {
        PatternBlockArray structure = getUnfinishedStructure(level, pos);
        if (structure != null) {
            StructurePreview.show(level, pos, structure);
        }
    }

    // =========================================================================
    // Rock Crystal ore detection — client-side particle effect at night
    // =========================================================================

    @Override
    public void inventoryTick(@Nonnull ItemStack stack, @Nonnull Level level,
                               @Nonnull Entity entity, int slot, boolean selected) {
        if (!level.isClientSide() || !(entity instanceof Player player)) return;
        // Throttle to once every 8 ticks to keep overhead low.
        if (level.getGameTime() % 8 != 0) return;
        tickRockCrystalScan(level, player);
    }

    @OnlyIn(Dist.CLIENT)
    private static void tickRockCrystalScan(@Nonnull Level level, @Nonnull Player player) {
        float nightProgress = DayTimeHelper.getCurrentDaytimeDistribution(level);
        if (nightProgress <= 0f) return;

        BlockPos playerPos = player.blockPosition();
        int playerY = playerPos.getY();

        for (int i = 0; i < ORE_SCAN_SAMPLES; i++) {
            int dx = RAND.nextInt(ORE_SCAN_RADIUS * 2 + 1) - ORE_SCAN_RADIUS;
            int dz = RAND.nextInt(ORE_SCAN_RADIUS * 2 + 1) - ORE_SCAN_RADIUS;
            int x = playerPos.getX() + dx;
            int z = playerPos.getZ() + dz;

            // Scan downward starting just below player feet
            int scanTop = playerY - 2;
            int scanBottom = Math.max(scanTop - ORE_SCAN_DEPTH, level.getMinBuildHeight());

            for (int y = scanTop; y >= scanBottom; y--) {
                BlockPos checkPos = new BlockPos(x, y, z);
                if (!level.isLoaded(checkPos)) break;
                if (level.getBlockState(checkPos).is(BlocksAS.ROCK_CRYSTAL_ORE.get())) {
                    spawnOreParticle(level, x, z, nightProgress);
                    break;
                }
            }
        }
    }

    @OnlyIn(Dist.CLIENT)
    private static void spawnOreParticle(@Nonnull Level level, int oreX, int oreZ, float nightProgress) {
        int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE, oreX, oreZ);

        double px = oreX + 0.5 + (RAND.nextDouble() - 0.5);
        double py = surfaceY + RAND.nextDouble() * 2.5;
        double pz = oreZ + 0.5 + (RAND.nextDouble() - 0.5);

        level.addParticle(ParticleTypes.END_ROD,
                px, py, pz,
                (RAND.nextDouble() - 0.5) * 0.01,
                0.02 + RAND.nextDouble() * 0.03 * nightProgress,
                (RAND.nextDouble() - 0.5) * 0.01);
    }
}

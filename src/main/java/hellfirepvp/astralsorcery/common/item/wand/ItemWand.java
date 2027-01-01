package hellfirepvp.astralsorcery.common.item.wand;

import hellfirepvp.astralsorcery.client.structure.StructurePreview;
import hellfirepvp.astralsorcery.common.block.ore.BlockRockCrystalOre;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.data.world.RockCrystalBuffer;
import hellfirepvp.astralsorcery.common.item.base.ItemAS;
import hellfirepvp.astralsorcery.common.item.base.OverrideInteractItem;
import hellfirepvp.astralsorcery.common.lib.DataAS;
import hellfirepvp.astralsorcery.common.lib.structure.PatternBlockArray;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktPlayEffect;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import hellfirepvp.astralsorcery.common.tile.BlockEntityInfuser;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import hellfirepvp.astralsorcery.common.util.world.ChunkUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * Resonating Wand — the mod's primary interaction tool.
 *
 * <p>Right-clicks start altar recipes and infusions and show what is missing of structures. At night,
 * white particles show where rock crystal ore is below.</p>
 */
public class ItemWand extends ItemAS implements OverrideInteractItem {

    private static final int ORE_CHUNK_RADIUS = 6;
    private static final int COLUMN_CHANCE = 600;
    private static final int SPARKS_CHANCE = 800;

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

    /** Holding the wand shows the rock crystal ores around: at the ore itself, and at night above it on the surface. */
    @Override
    public void inventoryTick(@Nonnull ItemStack stack, @Nonnull Level level,
                              @Nonnull Entity entity, int slot, boolean selected) {
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof ServerPlayer player)
                || !selected && player.getOffhandItem() != stack) {
            return;
        }
        RockCrystalBuffer buffer = DataAS.DOMAIN_AS.getData(serverLevel, DataAS.KEY_ROCK_CRYSTAL_BUFFER);
        for (BlockPos pos : buffer.collectPositions(player.chunkPosition(), ORE_CHUNK_RADIUS)) {
            ChunkUtils.executeWithChunk(level, pos, () -> showOre(buffer, player, pos));
        }
    }

    private static void showOre(@Nonnull RockCrystalBuffer buffer, @Nonnull ServerPlayer player,
                                @Nonnull BlockPos pos) {
        Level level = player.level();
        if (!(level.getBlockState(pos).getBlock() instanceof BlockRockCrystalOre)) {
            buffer.removeOre(pos);
            return;
        }
        if (!DayTimeHelper.isDay(level) && level.getRandom().nextInt(COLUMN_CHANCE) == 0) {
            PacketChannel.sendToPlayer(
                    new PktPlayEffect(PktPlayEffect.EffectType.ROCK_CRYSTAL_COLUMN, pos.above()), player);
        }
        if (level.getRandom().nextInt(SPARKS_CHANCE) == 0) {
            PacketChannel.sendToPlayer(
                    new PktPlayEffect(PktPlayEffect.EffectType.ROCK_CRYSTAL_SPARKS, pos.above()), player);
        }
    }
}

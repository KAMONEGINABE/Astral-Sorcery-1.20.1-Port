package hellfirepvp.astralsorcery.common.crafting.recipe.infusion;

import hellfirepvp.astralsorcery.AstralSorcery;
import hellfirepvp.astralsorcery.common.crafting.recipe.LiquidInfusion;
import hellfirepvp.astralsorcery.common.tile.BlockEntityInfuser;
import hellfirepvp.astralsorcery.common.util.RecipeHelper;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import hellfirepvp.astralsorcery.common.util.tile.ChaliceHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Tracks an in-progress liquid infusion at a {@link BlockEntityInfuser}.
 */
public class ActiveLiquidInfusionRecipe {

    private static final int CHALICE_DISTANCE = 8;
    /** Chalices need less liquid than a pool would lose on average. */
    private static final float CHALICE_EFFICIENCY = 0.75F;
    /** The part of the duration that chalices don't shorten. */
    private static final float FIXED_DURATION = 0.25F;

    private final LiquidInfusion recipe;
    private final UUID playerUUID;
    private int ticksCrafting = 0;
    private final Set<BlockPos> supportingChalices = new HashSet<>();

    public ActiveLiquidInfusionRecipe(@Nonnull Level level, @Nonnull BlockPos infuser,
                                      @Nonnull LiquidInfusion recipe, @Nonnull UUID playerUUID) {
        this(recipe, playerUUID);
        if (recipe.acceptsChaliceInput()) {
            supportingChalices.addAll(ChaliceHelper.findNearbyChalicesCombined(level, infuser,
                    getChaliceRequiredFluid(), CHALICE_DISTANCE));
        }
    }

    private ActiveLiquidInfusionRecipe(@Nonnull LiquidInfusion recipe, @Nonnull UUID playerUUID) {
        this.recipe = recipe;
        this.playerUUID = playerUUID;
    }

    /** Whether the craft can go on. Continues without the chalices if they run dry. */
    public boolean matches(@Nonnull BlockEntityInfuser infuser, @Nonnull ServerLevel level) {
        if (!recipe.matches(infuser, getCraftingPlayer(level))) {
            return false;
        }
        if (!ChaliceHelper.doChalicesContainCombined(level, supportingChalices, getChaliceRequiredFluid())) {
            supportingChalices.clear();
        }
        return true;
    }

    public void tick() {
        ticksCrafting++;
    }

    public boolean isFinished() {
        return ticksCrafting >= getTotalCraftingTime();
    }

    public int getTotalCraftingTime() {
        int duration = recipe.getDuration();
        return Math.round(duration * FIXED_DURATION)
                + Math.round(duration * (1F - FIXED_DURATION)) / (supportingChalices.size() + 1);
    }

    @Nonnull
    public ItemStack createOutput(@Nonnull ItemStack input) {
        ItemStack output = recipe.getOutput();
        CompoundTag inputTag = input.getTag();
        if (recipe.doesCopyNBTToOutputs() && inputTag != null) {
            output.setTag(inputTag.copy());
        }
        return output;
    }

    /** Takes the liquid from the chalices, or else from the pools. */
    public void consumeLiquid(@Nonnull BlockEntityInfuser infuser, @Nonnull ServerLevel level) {
        if (!supportingChalices.isEmpty()) {
            ChaliceHelper.drainCombined(level, supportingChalices, getChaliceRequiredFluid());
            return;
        }
        RandomSource random = level.getRandom();
        List<BlockPos> pools = new ArrayList<>(BlockEntityInfuser.LIQUID_OFFSETS);
        if (!recipe.doesConsumeMultipleFluids()) {
            pools = List.of(pools.get(random.nextInt(pools.size())));
        }
        for (BlockPos offset : pools) {
            if (random.nextFloat() < recipe.getConsumptionChance()) {
                level.setBlockAndUpdate(infuser.getBlockPos().offset(offset), Blocks.AIR.defaultBlockState());
            }
        }
    }

    @Nonnull
    private FluidStack getChaliceRequiredFluid() {
        int amount = (int) (Math.round(FluidType.BUCKET_VOLUME * recipe.getConsumptionChance()) * CHALICE_EFFICIENCY);
        return new FluidStack(recipe.getLiquidInput(),
                recipe.doesConsumeMultipleFluids() ? amount * BlockEntityInfuser.LIQUID_OFFSETS.size() : amount);
    }

    @Nullable
    public ServerPlayer getCraftingPlayer(@Nonnull ServerLevel level) {
        return level.getServer().getPlayerList().getPlayer(playerUUID);
    }

    @Nonnull
    public LiquidInfusion getRecipe() {
        return recipe;
    }

    public int getTicksCrafting() {
        return ticksCrafting;
    }

    @Nonnull
    public Set<BlockPos> getSupportingChalices() {
        return Collections.unmodifiableSet(supportingChalices);
    }

    @Nonnull
    public CompoundTag serialize() {
        CompoundTag compound = new CompoundTag();
        compound.putString("recipeToCraft", recipe.getId().toString());
        compound.putUUID("playerCraftingUUID", playerUUID);
        compound.putInt("ticksCrafting", ticksCrafting);
        NBTHelper.writeList(compound, "supportingChalices", supportingChalices,
                pos -> NBTHelper.writeBlockPosToNBT(pos, new CompoundTag()));
        return compound;
    }

    @Nullable
    public static ActiveLiquidInfusionRecipe deserialize(@Nonnull CompoundTag compound) {
        RecipeManager manager = RecipeHelper.getRecipeManager();
        ResourceLocation key = ResourceLocation.tryParse(compound.getString("recipeToCraft"));
        if (manager == null || key == null || !compound.hasUUID("playerCraftingUUID")) {
            return null;
        }
        if (!(manager.byKey(key).orElse(null) instanceof LiquidInfusion recipe)) {
            AstralSorcery.log.info("Unknown infusion recipe: {}", key);
            return null;
        }
        ActiveLiquidInfusionRecipe craft = new ActiveLiquidInfusionRecipe(recipe,
                compound.getUUID("playerCraftingUUID"));
        craft.ticksCrafting = compound.getInt("ticksCrafting");
        for (Tag tag : compound.getList("supportingChalices", Tag.TAG_COMPOUND)) {
            craft.supportingChalices.add(NBTHelper.readBlockPosFromNBT((CompoundTag) tag));
        }
        return craft;
    }
}

package hellfirepvp.astralsorcery.common.crafting.recipe;

import hellfirepvp.astralsorcery.common.crafting.helper.CraftingFocusStack;
import hellfirepvp.astralsorcery.common.crafting.helper.WrappedIngredient;
import hellfirepvp.astralsorcery.common.crafting.helper.ingredient.FluidIngredient;
import hellfirepvp.astralsorcery.common.crafting.recipe.altar.AltarCraftingProgress;
import hellfirepvp.astralsorcery.common.data.config.CommonConfig;
import hellfirepvp.astralsorcery.common.tile.BlockEntityAltar;
import hellfirepvp.astralsorcery.common.tile.BlockEntitySpectralRelay;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import hellfirepvp.astralsorcery.common.util.tile.TileInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * A craft an altar is working on.
 *
 * <p>From the second third on, the relay inputs of the recipe are assigned to random spectral relays
 * around the altar one after another. The craft waits while an assigned relay doesn't hold its item.</p>
 */
public class ActiveSimpleAltarRecipe {

    private final SimpleAltarRecipe recipe;
    private final UUID craftingPlayer;
    private final int totalCraftingTime;
    private final CompoundTag craftingData;
    private final List<CraftingFocusStack> focusStacks = new ArrayList<>();
    private int ticksCrafting = 0;
    private CraftState state = CraftState.ACTIVE;

    public ActiveSimpleAltarRecipe(@Nonnull SimpleAltarRecipe recipe, int durationDivisor,
                                   @Nonnull UUID craftingPlayer) {
        this(recipe, craftingPlayer, Math.max(1, (int) (recipe.getCraftDuration()
                * CommonConfig.CONFIG.altarCraftTimeMultiplier.get() / durationDivisor)), new CompoundTag());
    }

    private ActiveSimpleAltarRecipe(@Nonnull SimpleAltarRecipe recipe, @Nonnull UUID craftingPlayer,
                                    int totalCraftingTime, @Nonnull CompoundTag craftingData) {
        this.recipe = recipe;
        this.craftingPlayer = craftingPlayer;
        this.totalCraftingTime = totalCraftingTime;
        this.craftingData = craftingData;
    }

    @Nonnull
    public SimpleAltarRecipe getRecipe() {
        return recipe;
    }

    @Nonnull
    public CraftState getState() {
        return state;
    }

    @Nonnull
    public List<CraftingFocusStack> getFocusStacks() {
        return Collections.unmodifiableList(focusStacks);
    }

    public int getTicksCrafting() {
        return ticksCrafting;
    }

    public int getTotalCraftingTime() {
        return totalCraftingTime;
    }

    public boolean isFinished() {
        return ticksCrafting >= totalCraftingTime;
    }

    @Nullable
    public ServerPlayer getCraftingPlayer(@Nonnull BlockEntityAltar altar) {
        Level level = altar.getLevel();
        MinecraftServer server = level == null ? null : level.getServer();
        return server == null ? null : server.getPlayerList().getPlayer(craftingPlayer);
    }

    /**
     * @param testRelayInputs whether the assigned relays have to hold their items as well
     */
    public boolean matches(@Nonnull BlockEntityAltar altar, boolean testRelayInputs) {
        if (!recipe.matches(getCraftingPlayer(altar), altar, false)) {
            return false;
        }
        List<WrappedIngredient> relayInputs = recipe.getRelayInputs();
        for (CraftingFocusStack stack : focusStacks) {
            BlockEntitySpectralRelay relay = altar.getRelay(stack.getRealPosition());
            if (relay == null || stack.getStackIndex() >= relayInputs.size()) {
                return false;
            }
            if (testRelayInputs && !relayInputs.get(stack.getStackIndex()).getIngredient().test(relay.getHeldItem())) {
                return false;
            }
        }
        return true;
    }

    /**
     * Advances the craft by one tick.
     *
     * @return true if something other than the progress changed, so clients have to be told
     */
    public boolean tick(@Nonnull BlockEntityAltar altar) {
        CraftState previousState = state;
        int assignedRelays = focusStacks.size();
        state = doTick(altar);
        return state != previousState || focusStacks.size() != assignedRelays;
    }

    /** Progresses without checking anything, for the client between two updates from the server. */
    public void tickClient() {
        if (state == CraftState.ACTIVE && !isFinished()) {
            ticksCrafting++;
        }
    }

    @Nonnull
    private CraftState doTick(@Nonnull BlockEntityAltar altar) {
        if (recipe instanceof AltarCraftingProgress progress
                && !progress.tryProcess(altar, this, craftingData, ticksCrafting, totalCraftingTime)) {
            return CraftState.WAITING;
        }
        if (isMissingRelayInput(altar)) {
            return CraftState.WAITING;
        }
        ticksCrafting++;
        return CraftState.ACTIVE;
    }

    private boolean isMissingRelayInput(@Nonnull BlockEntityAltar altar) {
        List<WrappedIngredient> inputs = recipe.getRelayInputs();
        if (inputs.isEmpty()) {
            return false;
        }
        int firstInput = totalCraftingTime / 3;
        int ticksPerInput = firstInput / inputs.size() + 1;
        boolean missing = false;
        for (int i = 0; i < inputs.size() && ticksCrafting >= firstInput + i * ticksPerInput; i++) {
            CraftingFocusStack assigned = findOrAssignRelay(altar, i, inputs.get(i));
            BlockEntitySpectralRelay relay = assigned == null ? null : altar.getRelay(assigned.getRealPosition());
            missing |= relay == null || !inputs.get(i).getIngredient().test(relay.getHeldItem());
        }
        return missing;
    }

    @Nullable
    private CraftingFocusStack findOrAssignRelay(@Nonnull BlockEntityAltar altar, int index,
                                                 @Nonnull WrappedIngredient input) {
        for (CraftingFocusStack stack : focusStacks) {
            if (stack.getStackIndex() == index) {
                return stack;
            }
        }
        List<BlockPos> relays = altar.findNearbyRelays();
        focusStacks.forEach(stack -> relays.remove(stack.getRealPosition()));
        Level level = altar.getLevel();
        if (relays.isEmpty() || level == null) {
            return null;
        }
        CraftingFocusStack assigned = new CraftingFocusStack(index, input,
                relays.get(level.random.nextInt(relays.size())));
        focusStacks.add(assigned);
        return assigned;
    }

    public void consumeInputs(@Nonnull BlockEntityAltar altar) {
        for (int slot = 0; slot < SimpleAltarRecipe.GRID_SLOTS; slot++) {
            consume(altar, altar.getInventory(), slot, recipe.getIngredients().get(slot));
        }
        for (CraftingFocusStack stack : focusStacks) {
            BlockEntitySpectralRelay relay = altar.getRelay(stack.getRealPosition());
            if (relay != null) {
                consume(altar, relay.getInventory(), 0,
                        recipe.getRelayInputs().get(stack.getStackIndex()).getIngredient());
            }
        }
    }

    private static void consume(@Nonnull BlockEntityAltar altar, @Nonnull TileInventory inventory, int slot,
                                @Nonnull Ingredient ingredient) {
        ItemStack stack = inventory.getStackInSlot(slot);
        if (stack.isEmpty()) {
            return;
        }
        if (ingredient instanceof FluidIngredient) {
            FluidUtil.getFluidHandler(stack.copyWithCount(1)).ifPresent(handler -> {
                handler.drain(FluidType.BUCKET_VOLUME, IFluidHandler.FluidAction.EXECUTE);
                inventory.setStackInSlot(slot, handler.getContainer());
            });
        } else {
            ItemUtils.decrementItem(() -> stack, result -> inventory.setStackInSlot(slot, result),
                    altar::dropItemOnTop);
        }
    }

    @Nonnull
    public CompoundTag serialize() {
        CompoundTag tag = new CompoundTag();
        tag.putString("recipeToCraft", recipe.getId().toString());
        tag.putUUID("playerCraftingUUID", craftingPlayer);
        tag.putInt("ticksCrafting", ticksCrafting);
        tag.putInt("totalCraftingTime", totalCraftingTime);
        tag.putBoolean("waiting", state == CraftState.WAITING);
        tag.put("craftingData", craftingData.copy());
        ListTag stacks = new ListTag();
        focusStacks.forEach(stack -> stacks.add(stack.serialize()));
        tag.put("focusStacks", stacks);
        return tag;
    }

    /** @return the craft, or null if its recipe doesn't exist anymore */
    @Nullable
    public static ActiveSimpleAltarRecipe deserialize(@Nonnull Level level, @Nonnull CompoundTag tag) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("recipeToCraft"));
        if (id == null || !tag.hasUUID("playerCraftingUUID")
                || !(level.getRecipeManager().byKey(id).orElse(null) instanceof SimpleAltarRecipe recipe)) {
            return null;
        }
        ActiveSimpleAltarRecipe craft = new ActiveSimpleAltarRecipe(recipe, tag.getUUID("playerCraftingUUID"),
                tag.getInt("totalCraftingTime"), tag.getCompound("craftingData"));
        craft.ticksCrafting = tag.getInt("ticksCrafting");
        craft.state = tag.getBoolean("waiting") ? CraftState.WAITING : CraftState.ACTIVE;
        ListTag stacks = tag.getList("focusStacks", Tag.TAG_COMPOUND);
        for (int i = 0; i < stacks.size(); i++) {
            craft.focusStacks.add(new CraftingFocusStack(stacks.getCompound(i)));
        }
        return craft;
    }

    public enum CraftState {
        ACTIVE,
        /** The craft doesn't progress until the asked for relay inputs are there. */
        WAITING
    }
}

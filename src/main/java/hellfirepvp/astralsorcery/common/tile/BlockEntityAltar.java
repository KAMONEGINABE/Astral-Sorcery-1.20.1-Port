package hellfirepvp.astralsorcery.common.tile;

import hellfirepvp.astralsorcery.client.crafting.effect.altar.AltarRecipeEffects;
import hellfirepvp.astralsorcery.client.util.sound.ClientSoundHelper;
import hellfirepvp.astralsorcery.client.util.sound.PositionedLoopSound;
import hellfirepvp.astralsorcery.common.advancement.AstralAdvancementTriggers;
import hellfirepvp.astralsorcery.common.block.tile.BlockAltar;
import hellfirepvp.astralsorcery.common.constellation.IConstellation;
import hellfirepvp.astralsorcery.common.constellation.world.DayTimeHelper;
import hellfirepvp.astralsorcery.common.container.ContainerAltarAttunement;
import hellfirepvp.astralsorcery.common.container.ContainerAltarConstellation;
import hellfirepvp.astralsorcery.common.container.ContainerAltarDiscovery;
import hellfirepvp.astralsorcery.common.container.ContainerAltarRadiance;
import hellfirepvp.astralsorcery.common.crafting.recipe.ActiveSimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.crafting.recipe.SimpleAltarRecipe;
import hellfirepvp.astralsorcery.common.item.base.IConstellationFocus;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.lib.RecipeTypesAS;
import hellfirepvp.astralsorcery.common.lib.SoundsAS;
import hellfirepvp.astralsorcery.common.lib.StructuresAS;
import hellfirepvp.astralsorcery.common.lib.structure.PatternBlockArray;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktPlayEffect;
import hellfirepvp.astralsorcery.common.starlight.IStarlightReceiver;
import hellfirepvp.astralsorcery.common.starlight.StarlightNetworkHelper;
import hellfirepvp.astralsorcery.common.starlight.WorldNetworkHandler;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import hellfirepvp.astralsorcery.common.util.item.ItemUtils;
import hellfirepvp.astralsorcery.common.util.nbt.NBTHelper;
import hellfirepvp.astralsorcery.common.util.tile.TileInventory;
import hellfirepvp.astralsorcery.common.util.world.SkyCollectionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.LazyOptional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The crafting altar of all four tiers.
 *
 * <p>The altar has a starlight level that follows what it currently collects: a tenth is lost every tick
 * and each {@link AltarCollectionCategory} may only add so much. Crafting needs that level to be high
 * enough, but doesn't use it up.</p>
 *
 * <p>A player starts a craft with the resonating wand. When it is done, the altar crafts the same recipe
 * again right away for as long as there are ingredients for it.</p>
 */
public class BlockEntityAltar extends BlockEntityTick implements IStarlightReceiver, MenuProvider {

    private static final int RELAY_RADIUS = 3;
    private static final int STARLIGHT_SYNC_INTERVAL = 20;

    @Nonnull
    private final TileInventory inventory = new TileInventory(this, () -> SimpleAltarRecipe.GRID_SLOTS);
    private ItemStack focusItem = ItemStack.EMPTY;

    private int storedStarlight = 0;
    private int starlightNextTick = 0;
    private int syncedStarlight = 0;
    private float fosicField = -1F;
    private final Map<AltarCollectionCategory, Float> remainingCollection =
            new EnumMap<>(AltarCollectionCategory.class);

    @Nullable
    private ActiveSimpleAltarRecipe activeRecipe = null;
    /** Loaded craft whose recipe can't be looked up before the altar is in a level. */
    @Nullable
    private CompoundTag unresolvedRecipe = null;

    private boolean registeredInNetwork = false;

    // Client-side sound instances typed as Object to avoid server-side class loading.
    // NOT @OnlyIn: dist-cleaner strips @OnlyIn instance fields but not their constructor
    // initializers, causing NoSuchFieldError on the dedicated server.
    private Object clientCraftSound;
    private Object clientWaitSound;

    public BlockEntityAltar(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        super(BlockEntityTypesAS.ALTAR.get(), pos, state);
    }

    @Override
    protected void onFirstTick() {
        super.onFirstTick();

        if (!isClientSide() && !registeredInNetwork) {
            StarlightNetworkHelper.registerReceiver(getLevel(), getBlockPos(), this);
            registeredInNetwork = true;
            // Auto-link any collector crystals above and within range
            WorldNetworkHandler handler = StarlightNetworkHelper.getHandler(getLevel());
            if (handler != null) {
                handler.attemptAutoLinkTo(getBlockPos());
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        Level level = getLevel();
        if (level == null) return;

        if (unresolvedRecipe != null) {
            activeRecipe = ActiveSimpleAltarRecipe.deserialize(level, unresolvedRecipe);
            unresolvedRecipe = null;
        }

        if (level.isClientSide()) {
            if (activeRecipe != null) {
                activeRecipe.tickClient();
            }
            doClientCraftEffects();
            doCraftSound();
        } else {
            hasMultiblock();
            gatherStarlight(level);
            doCraftingCycle((ServerLevel) level);
        }
    }

    // ========================================================================
    // Client effects
    // ========================================================================

    @OnlyIn(Dist.CLIENT)
    private void doCraftSound() {
        if (ClientSoundHelper.getSoundVolume(SoundSource.BLOCKS) <= 0) {
            clientCraftSound = null;
            clientWaitSound = null;
            return;
        }
        if (isCrafting()) {
            Vec3 center = Vec3.atCenterOf(worldPosition);
            if (clientCraftSound == null || ((PositionedLoopSound) clientCraftSound).hasStoppedPlaying()) {
                net.minecraft.sounds.SoundEvent loopSound = switch (getAltarType()) {
                    case ATTUNEMENT -> SoundsAS.ALTAR_CRAFT_LOOP_T2.get();
                    case CONSTELLATION -> SoundsAS.ALTAR_CRAFT_LOOP_T3.get();
                    case RADIANCE -> SoundsAS.ALTAR_CRAFT_LOOP_T4.get();
                    default -> SoundsAS.ALTAR_CRAFT_LOOP_T1.get();
                };
                clientCraftSound = ClientSoundHelper.playSoundLoopFadeInClient(
                        loopSound, SoundSource.BLOCKS, center, 0.6F, 1F, false,
                        s -> isRemoved() || ClientSoundHelper.getSoundVolume(SoundSource.BLOCKS) <= 0 || !isCrafting())
                        .setFadeInTicks(40).setFadeOutTicks(20);
            }
            boolean waiting = getAltarType() == BlockAltar.AltarType.RADIANCE && isWaiting();
            ((PositionedLoopSound) clientCraftSound).setVolumeMultiplier(waiting ? 0.75F : 1F);
            if (waiting && (clientWaitSound == null || ((PositionedLoopSound) clientWaitSound).hasStoppedPlaying())) {
                clientWaitSound = ClientSoundHelper.playSoundLoopFadeInClient(
                        SoundsAS.ALTAR_CRAFT_LOOP_T4_WAITING.get(), SoundSource.BLOCKS, center, 0.7F, 1F, false,
                        s -> isRemoved() || ClientSoundHelper.getSoundVolume(SoundSource.BLOCKS) <= 0 || !isWaiting())
                        .setFadeInTicks(30).setFadeOutTicks(10);
            }
        } else {
            clientCraftSound = null;
            clientWaitSound = null;
        }
    }

    @OnlyIn(Dist.CLIENT)
    private void doClientCraftEffects() {
        if (activeRecipe != null) {
            AltarRecipeEffects.getEffects(activeRecipe.getRecipe())
                    .forEach(effect -> effect.onTick(this, activeRecipe.getState()));
        }
    }

    /** Plays the finishing effects of the current recipe. */
    @OnlyIn(Dist.CLIENT)
    public void playCraftFinishEffects(boolean isChaining) {
        if (activeRecipe != null) {
            AltarRecipeEffects.getEffects(activeRecipe.getRecipe())
                    .forEach(effect -> effect.onCraftingFinish(this, isChaining));
        }
    }

    // ========================================================================
    // Starlight collection
    // ========================================================================

    private void gatherStarlight(@Nonnull Level level) {
        remainingCollection.clear();
        starlightNextTick = (int) (starlightNextTick * 0.9F);

        if (doesSeeSky()) {
            float amount = DayTimeHelper.getCurrentDaytimeDistribution(level) * (getAltarType().ordinal() + 1);
            float height = Mth.clamp((float) Math.pow(Math.max(0, worldPosition.getY()) / 7F, 1.5) / 65F, 0F, 1F);
            collectStarlight(height * amount * 60F, AltarCollectionCategory.HEIGHT);

            if (fosicField < 0F) {
                fosicField = Mth.sqrt(SkyCollectionHelper.getSkyNoiseDistribution((ServerLevel) level, worldPosition));
            }
            collectStarlight(fosicField * amount * 65F, AltarCollectionCategory.FOSIC_FIELD);
        }

        if (storedStarlight != starlightNextTick) {
            storedStarlight = starlightNextTick;
            setChanged();
        }
        if (syncedStarlight != storedStarlight && getTicksExisted() % STARLIGHT_SYNC_INTERVAL == 0) {
            syncedStarlight = storedStarlight;
            markForUpdate();
        }
    }

    /**
     * Adds to the starlight level of the next tick, as far as the category isn't exhausted for this tick.
     */
    public void collectStarlight(float amount, @Nonnull AltarCollectionCategory category) {
        BlockAltar.AltarType type = getAltarType();
        float remaining = remainingCollection.computeIfAbsent(category,
                c -> type.getStarlightCapacity() / 8.5F / type.getMinimumSources());
        int collected = Mth.floor(Math.min(amount, remaining));
        remainingCollection.put(category, remaining - collected);
        starlightNextTick = Mth.clamp(starlightNextTick + collected, 0, type.getStarlightCapacity());
    }

    @Override
    public void receiveStarlight(double amount, @Nullable ResourceLocation constellation) {
        // The lowest altar can't use the starlight of the network
        if (getAltarType() != BlockAltar.AltarType.DISCOVERY) {
            collectStarlight((float) amount * 60F, AltarCollectionCategory.FOCUSED_NETWORK);
        }
    }

    @Override
    public double getMaxStarlightInput() {
        // Limited per category in collectStarlight
        return Double.MAX_VALUE;
    }

    // ========================================================================
    // Crafting
    // ========================================================================

    /** The first altar needs none. */
    @Nullable
    @Override
    public PatternBlockArray getRequiredStructure() {
        return switch (getAltarType()) {
            case DISCOVERY -> null;
            case ATTUNEMENT -> StructuresAS.getAltarAttunement();
            case CONSTELLATION -> StructuresAS.getAltarConstellation();
            case RADIANCE -> StructuresAS.getAltarRadiance();
        };
    }

    private boolean hasRequiredStructure(boolean lookAgain) {
        return getRequiredStructure() == null || (lookAgain ? checkMultiblock() : hasMultiblock());
    }

    private void doCraftingCycle(@Nonnull ServerLevel level) {
        ActiveSimpleAltarRecipe craft = activeRecipe;
        if (craft == null) {
            return;
        }
        if (!hasRequiredStructure(craft.isFinished()) || !craft.matches(this, false)) {
            abortCrafting();
        } else if (craft.isFinished()) {
            finishCrafting(level, craft);
        } else if (craft.tick(this)) {
            markForUpdate();
        } else {
            setChanged();
        }
    }

    private void finishCrafting(@Nonnull ServerLevel level, @Nonnull ActiveSimpleAltarRecipe craft) {
        SimpleAltarRecipe recipe = craft.getRecipe();
        ServerPlayer player = craft.getCraftingPlayer(this);

        ForgeHooks.setCraftingPlayer(player);
        // The results may depend on the ingredients, so they have to be created first
        List<ItemStack> outputs = recipe.getOutputs(this);
        craft.consumeInputs(this);
        for (ItemStack output : outputs) {
            if (player != null) {
                output.onCraftedBy(level, player, output.getCount());
                AstralAdvancementTriggers.ALTAR_CRAFT.trigger(player, recipe, output);
            }
            dropItemOnTop(output);
        }
        recipe.onRecipeCompletion(this, craft);
        ForgeHooks.setCraftingPlayer(null);

        boolean isChaining = activeRecipe == craft && craft.matches(this, true);
        PacketChannel.sendToAllTracking(new PktPlayEffect(PktPlayEffect.EffectType.ALTAR_CRAFT_COMPLETE,
                worldPosition, isChaining ? 1 : 0), level, worldPosition);
        if (!isChaining) {
            activeRecipe = null;
        }
        markForUpdate();
    }

    /** Starts the recipe that matches the contents of the altar, unless a craft is still running. */
    public void onWandInteract(@Nonnull Player player) {
        Level level = getLevel();
        if (level == null || level.isClientSide() || !hasRequiredStructure(true)) {
            return;
        }
        if (activeRecipe != null) {
            if (activeRecipe.matches(this, false)) {
                return;
            }
            abortCrafting();
        }
        SimpleAltarRecipe recipe = findRecipe(player, false);
        if (recipe != null) {
            int tiersAbove = getAltarType().ordinal() - recipe.getAltarType().ordinal();
            activeRecipe = new ActiveSimpleAltarRecipe(recipe, 1 << tiersAbove, player.getUUID());
            markForUpdate();
            level.playSound(null, worldPosition, SoundsAS.ALTAR_CRAFT_START.get(), SoundSource.BLOCKS, 0.6F, 1F);
        }
    }

    @Nullable
    public SimpleAltarRecipe findRecipe(@Nullable Player crafter, boolean ignoreStarlightRequirement) {
        Level level = getLevel();
        if (level == null) {
            return null;
        }
        for (SimpleAltarRecipe recipe : level.getRecipeManager().getAllRecipesFor(RecipeTypesAS.ALTAR.get())) {
            if (recipe.matches(crafter, this, ignoreStarlightRequirement)) {
                return recipe;
            }
        }
        return null;
    }

    public void abortCrafting() {
        activeRecipe = null;
        markForUpdate();
    }

    /** Turns this into an altar of another tier. */
    public void setAltarType(@Nonnull BlockAltar.AltarType type) {
        abortCrafting();
        Level level = getLevel();
        if (level != null) {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(BlockAltar.ALTAR_TYPE, type));
        }
    }

    // ========================================================================
    // Spectral relays
    // ========================================================================

    @Nonnull
    public List<BlockPos> findNearbyRelays() {
        List<BlockPos> relays = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-RELAY_RADIUS, 0, -RELAY_RADIUS),
                worldPosition.offset(RELAY_RADIUS, 0, RELAY_RADIUS))) {
            if (getRelay(pos) != null) {
                relays.add(pos.immutable());
            }
        }
        return relays;
    }

    @Nullable
    public BlockEntitySpectralRelay getRelay(@Nonnull BlockPos pos) {
        Level level = getLevel();
        return level != null && level.isLoaded(pos)
                && level.getBlockEntity(pos) instanceof BlockEntitySpectralRelay relay ? relay : null;
    }

    // ========================================================================
    // Public API
    // ========================================================================

    @Nonnull
    public BlockAltar.AltarType getAltarType() {
        return getBlockState().getValue(BlockAltar.ALTAR_TYPE);
    }

    @Nonnull
    public TileInventory getInventory() {
        return inventory;
    }

    @Nonnull
    public ItemStack getFocusItem() {
        return focusItem;
    }

    public void setFocusItem(@Nonnull ItemStack focusItem) {
        this.focusItem = focusItem;
        markForUpdate();
    }

    @Nullable
    public IConstellation getFocusedConstellation() {
        return focusItem.getItem() instanceof IConstellationFocus focus
                ? focus.getFocusConstellation(focusItem) : null;
    }

    public int getStoredStarlight() {
        return storedStarlight;
    }

    public void setStoredStarlight(int starlight) {
        this.storedStarlight = starlight;
        this.starlightNextTick = starlight;
    }

    public float getStarlightPercentage() {
        return storedStarlight / (float) getAltarType().getStarlightCapacity();
    }

    @Nullable
    public ActiveSimpleAltarRecipe getActiveRecipe() {
        return activeRecipe;
    }

    public boolean isCrafting() {
        return activeRecipe != null;
    }

    private boolean isWaiting() {
        return activeRecipe != null && activeRecipe.getState() == ActiveSimpleAltarRecipe.CraftState.WAITING;
    }

    public void dropContents() {
        Level level = getLevel();
        if (level == null || level.isClientSide()) {
            return;
        }
        ItemUtils.dropInventory(inventory, level, worldPosition);
        if (!focusItem.isEmpty()) {
            ItemUtils.dropItemNaturally(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                    worldPosition.getZ() + 0.5, focusItem);
            focusItem = ItemStack.EMPTY;
        }
    }

    @Override
    public AABB getRenderBoundingBox() {
        AABB box = new AABB(worldPosition).expandTowards(0, 5, 0);
        return getAltarType() == BlockAltar.AltarType.RADIANCE ? box.inflate(RELAY_RADIUS, 0, RELAY_RADIUS) : box;
    }

    @Nullable
    @Override
    public Level getReceiverLevel() {
        return getLevel();
    }

    @Nonnull
    @Override
    public BlockPos getLocationPos() {
        return getBlockPos();
    }

    // ========================================================================
    // MenuProvider implementation
    // ========================================================================

    @Nonnull
    @Override
    public Component getDisplayName() {
        return Component.translatable("block.astralsorcery.altar_" + getAltarType().getSerializedName());
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, @Nonnull Inventory playerInv,
                                            @Nonnull Player player) {
        return switch (getAltarType()) {
            case DISCOVERY -> new ContainerAltarDiscovery(containerId, playerInv, this);
            case ATTUNEMENT -> new ContainerAltarAttunement(containerId, playerInv, this);
            case CONSTELLATION -> new ContainerAltarConstellation(containerId, playerInv, this);
            case RADIANCE -> new ContainerAltarRadiance(containerId, playerInv, this);
        };
    }

    // ========================================================================
    // Capabilities and lifecycle
    // ========================================================================

    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> cap, @Nullable Direction side) {
        if (inventory.hasCapability(cap, side)) {
            return inventory.getCapability().cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (!isClientSide() && !isChunkUnloaded()) {
            WorldNetworkHandler handler = StarlightNetworkHelper.getHandler(getLevel());
            if (handler != null) {
                handler.removeAutoLinkTo(getBlockPos());
            }
            StarlightNetworkHelper.removeNode(getLevel(), getBlockPos());
        }
    }

    // ========================================================================
    // NBT serialization
    // ========================================================================

    @Override
    public void readCustomNBT(@Nonnull CompoundTag compound) {
        super.readCustomNBT(compound);
        this.inventory.deserialize(compound.getCompound("inventory"));
        if (compound.contains("starlightCapacity")) {
            convertCompactInventory();
        }
        this.focusItem = NBTHelper.getStack(compound, "focusItem");
        setStoredStarlight(compound.getInt("starlightStorage"));

        this.activeRecipe = null;
        this.unresolvedRecipe = compound.contains("activeRecipe", Tag.TAG_COMPOUND)
                ? compound.getCompound("activeRecipe") : null;
        Level level = getLevel();
        if (unresolvedRecipe != null && level != null) {
            this.activeRecipe = ActiveSimpleAltarRecipe.deserialize(level, unresolvedRecipe);
            this.unresolvedRecipe = null;
        }
    }

    @Override
    public void writeCustomNBT(@Nonnull CompoundTag compound) {
        super.writeCustomNBT(compound);
        compound.put("inventory", this.inventory.serializeNBT());
        NBTHelper.setStack(compound, "focusItem", this.focusItem);
        compound.putInt("starlightStorage", this.storedStarlight);
        if (activeRecipe != null) {
            compound.put("activeRecipe", activeRecipe.serialize());
        } else if (unresolvedRecipe != null) {
            compound.put("activeRecipe", unresolvedRecipe);
        }
    }

    /** Earlier versions kept the inner 3x3 slots as slots 0 to 8, this moves them to their place in the 5x5 grid. */
    private void convertCompactInventory() {
        for (int slot = 8; slot >= 0; slot--) {
            int target = (slot / 3 + 1) * SimpleAltarRecipe.GRID_SIZE + slot % 3 + 1;
            ItemStack stack = inventory.getStackInSlot(slot);
            ItemStack displaced = inventory.getStackInSlot(target);
            inventory.setStackInSlot(target, stack);
            inventory.setStackInSlot(slot, displaced);
        }
    }
}

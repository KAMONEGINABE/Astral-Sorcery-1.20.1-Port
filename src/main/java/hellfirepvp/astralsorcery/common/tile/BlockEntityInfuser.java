package hellfirepvp.astralsorcery.common.tile;

import hellfirepvp.astralsorcery.client.effect.LiquidEffects;
import hellfirepvp.astralsorcery.client.util.sound.ClientSoundHelper;
import hellfirepvp.astralsorcery.client.util.sound.PositionedLoopSound;
import hellfirepvp.astralsorcery.common.advancement.AstralAdvancementTriggers;
import hellfirepvp.astralsorcery.common.crafting.recipe.infusion.ActiveLiquidInfusionRecipe;
import hellfirepvp.astralsorcery.common.data.research.ResearchManager;
import hellfirepvp.astralsorcery.common.entity.EntityFlare;
import hellfirepvp.astralsorcery.common.lib.BlockEntityTypesAS;
import hellfirepvp.astralsorcery.common.lib.RecipeTypesAS;
import hellfirepvp.astralsorcery.common.lib.SoundsAS;
import hellfirepvp.astralsorcery.common.lib.StructuresAS;
import hellfirepvp.astralsorcery.common.lib.structure.PatternBlockArray;
import hellfirepvp.astralsorcery.common.network.PacketChannel;
import hellfirepvp.astralsorcery.common.network.play.server.PktPlayEffect;
import hellfirepvp.astralsorcery.common.tile.base.BlockEntityTick;
import hellfirepvp.astralsorcery.common.util.tile.TileInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.common.ForgeHooks;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.List;

/**
 * Infuses the item on it with the liquid in the pools of the structure around it. Started with the resonating wand.
 */
public class BlockEntityInfuser extends BlockEntityTick {

    /** The pools around the infuser. */
    public static final List<BlockPos> LIQUID_OFFSETS = List.of(
            new BlockPos(-1, -1, -2), new BlockPos(0, -1, -2), new BlockPos(1, -1, -2),
            new BlockPos(-1, -1, 2), new BlockPos(0, -1, 2), new BlockPos(1, -1, 2),
            new BlockPos(-2, -1, -1), new BlockPos(-2, -1, 0), new BlockPos(-2, -1, 1),
            new BlockPos(2, -1, -1), new BlockPos(2, -1, 0), new BlockPos(2, -1, 1));
    private static final int CHALICE_UPDATE_INTERVAL = 10;

    private TileInventory inventory;
    @Nullable
    private ActiveLiquidInfusionRecipe activeRecipe = null;

    @Nullable
    @OnlyIn(Dist.CLIENT)
    private Object clientCraftSound;

    public BlockEntityInfuser(@Nonnull BlockPos pos, @Nonnull BlockState state) {
        super(BlockEntityTypesAS.INFUSER.get(), pos, state);
        this.inventory = new TileInventory(this, () -> 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (getLevel() instanceof ServerLevel level) {
            doCraftingCycle(level);
        } else if (isClientSide()) {
            ActiveLiquidInfusionRecipe craft = activeRecipe;
            if (craft != null) {
                LiquidEffects.playInfusion(this, craft);
            }
            doCraftSound();
        }
    }

    @OnlyIn(Dist.CLIENT)
    private void doCraftSound() {
        if (activeRecipe == null || ClientSoundHelper.getSoundVolume(SoundSource.BLOCKS) <= 0) {
            clientCraftSound = null;
        } else if (clientCraftSound == null || ((PositionedLoopSound) clientCraftSound).hasStoppedPlaying()) {
            clientCraftSound = ClientSoundHelper.playSoundLoopFadeInClient(SoundsAS.INFUSER_CRAFT_LOOP.get(),
                            SoundSource.BLOCKS, Vec3.atCenterOf(worldPosition), 1F, 1F, false,
                            sound -> isRemoved() || activeRecipe == null
                                    || ClientSoundHelper.getSoundVolume(SoundSource.BLOCKS) <= 0)
                    .setFadeInTicks(30).setFadeOutTicks(20);
        }
    }

    private void doCraftingCycle(@Nonnull ServerLevel level) {
        ActiveLiquidInfusionRecipe craft = activeRecipe;
        if (craft == null) {
            return;
        }
        if (!craft.matches(this, level) || !(craft.isFinished() ? checkMultiblock() : hasMultiblock())) {
            activeRecipe = null;
            markForUpdate();
        } else if (craft.isFinished()) {
            finishCrafting(level, craft);
        } else {
            int chalices = craft.getSupportingChalices().size();
            craft.tick();
            setChanged();
            if (chalices > 0 && getTicksExisted() % CHALICE_UPDATE_INTERVAL == 0) {
                // Chalices can run dry
                markForUpdate();
            }
        }
    }

    private void finishCrafting(@Nonnull ServerLevel level, @Nonnull ActiveLiquidInfusionRecipe craft) {
        ServerPlayer player = craft.getCraftingPlayer(level);
        ForgeHooks.setCraftingPlayer(player);
        ItemStack input = getItemInput();
        ItemStack output = craft.createOutput(input);
        if (player != null) {
            output.onCraftedBy(level, player, output.getCount());
            AstralAdvancementTriggers.INFUSION_CRAFT.trigger(player);
            ResearchManager.informCraftedInfuser(player);
        }
        ItemStack remainder = input.getCraftingRemainingItem();
        setItemInput(ItemStack.EMPTY);
        dropItemOnTop(output);
        if (!remainder.isEmpty()) {
            dropItemOnTop(remainder);
        }
        craft.consumeLiquid(this, level);
        ForgeHooks.setCraftingPlayer(null);

        activeRecipe = null;
        markForUpdate();
        level.playSound(null, worldPosition, SoundsAS.INFUSER_CRAFT_FINISH.get(), SoundSource.BLOCKS, 1F, 1F);
        PacketChannel.sendToAllTracking(new PktPlayEffect(PktPlayEffect.EffectType.INFUSION_COMPLETE,
                worldPosition), level, worldPosition);
        EntityFlare.spawnAmbientFlare(level, worldPosition, 3, 3);
    }

    /** Starts to infuse the item on the infuser, unless that already happens. */
    public void onWandInteract(@Nonnull Player player) {
        if (!(getLevel() instanceof ServerLevel level) || getItemInput().isEmpty() || !checkMultiblock()) {
            return;
        }
        if (activeRecipe != null && activeRecipe.matches(this, level)) {
            return;
        }
        activeRecipe = level.getRecipeManager().getAllRecipesFor(RecipeTypesAS.LIQUID_INFUSION.get()).stream()
                .filter(recipe -> recipe.matches(this, player))
                .findFirst()
                .map(recipe -> new ActiveLiquidInfusionRecipe(level, worldPosition, recipe, player.getUUID()))
                .orElse(null);
        markForUpdate();
        if (activeRecipe != null) {
            level.playSound(null, worldPosition, SoundsAS.INFUSER_CRAFT_START.get(), SoundSource.BLOCKS, 1F, 1F);
        }
    }

    @Nonnull
    @Override
    public PatternBlockArray getRequiredStructure() {
        return StructuresAS.getInfuser();
    }

    /** Whether all the pools are filled with the fluid. */
    public boolean hasLiquidInPools(@Nonnull Fluid fluid) {
        Level level = getLevel();
        return level != null && LIQUID_OFFSETS.stream()
                .allMatch(offset -> level.getFluidState(worldPosition.offset(offset)).getType() == fluid);
    }

    @Nonnull
    public ItemStack getItemInput() {
        return inventory.getStackInSlot(0);
    }

    public void setItemInput(@Nonnull ItemStack stack) {
        inventory.setStackInSlot(0, stack);
    }

    @Nullable
    public ActiveLiquidInfusionRecipe getActiveRecipe() {
        return activeRecipe;
    }

    @Override
    public void readCustomNBT(@Nonnull CompoundTag compound) {
        super.readCustomNBT(compound);
        this.inventory = this.inventory.deserialize(compound.getCompound("inventory"));
        this.activeRecipe = compound.contains("activeRecipe", Tag.TAG_COMPOUND)
                ? ActiveLiquidInfusionRecipe.deserialize(compound.getCompound("activeRecipe")) : null;
    }

    @Override
    public void writeCustomNBT(@Nonnull CompoundTag compound) {
        super.writeCustomNBT(compound);
        compound.put("inventory", inventory.serialize());
        if (activeRecipe != null) {
            compound.put("activeRecipe", activeRecipe.serialize());
        }
    }
}

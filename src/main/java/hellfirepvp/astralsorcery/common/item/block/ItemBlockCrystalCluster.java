package hellfirepvp.astralsorcery.common.item.block;

import hellfirepvp.astralsorcery.common.block.tile.BlockCrystalCluster;
import hellfirepvp.astralsorcery.common.block.tile.BlockGemCrystalCluster;
import hellfirepvp.astralsorcery.common.item.base.ItemBlockAS;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import javax.annotation.Nonnull;
import java.util.List;

/** Places a cluster in the stage of growth that the stack has. */
public class ItemBlockCrystalCluster extends ItemBlockAS {

    private static final String STAGE = "stage";

    private final BlockCrystalCluster cluster;

    public ItemBlockCrystalCluster(@Nonnull BlockCrystalCluster cluster, @Nonnull Item.Properties properties) {
        super(cluster, properties);
        this.cluster = cluster;
    }

    /** @return a stack for every stage of growth */
    @Nonnull
    public List<ItemStack> createStages() {
        return cluster.getStateDefinition().getPossibleStates().stream().map(this::createStack).toList();
    }

    @Nonnull
    private ItemStack createStack(@Nonnull BlockState state) {
        ItemStack stack = new ItemStack(this);
        if (state != cluster.defaultBlockState()) {
            Property<?> stage = cluster.getStateDefinition().getProperty(STAGE);
            if (stage != null) {
                stack.getOrCreateTagElement(BLOCK_STATE_TAG).putString(STAGE, getValueName(state, stage));
            }
        }
        return stack;
    }

    @Nonnull
    private static <T extends Comparable<T>> String getValueName(@Nonnull BlockState state,
                                                                 @Nonnull Property<T> property) {
        return property.getName(state.getValue(property));
    }

    @Nonnull
    private BlockState getState(@Nonnull ItemStack stack) {
        CompoundTag tag = stack.getTagElement(BLOCK_STATE_TAG);
        Property<?> stage = cluster.getStateDefinition().getProperty(STAGE);
        return tag == null || stage == null ? cluster.defaultBlockState()
                : withValue(cluster.defaultBlockState(), stage, tag.getString(STAGE));
    }

    @Nonnull
    private static <T extends Comparable<T>> BlockState withValue(@Nonnull BlockState state,
                                                                  @Nonnull Property<T> property,
                                                                  @Nonnull String value) {
        return property.getValue(value).map(found -> state.setValue(property, found)).orElse(state);
    }

    /** @return how far along the stages the stack is, from 0 to 1 */
    public float getStageProgress(@Nonnull ItemStack stack) {
        List<BlockState> states = cluster.getStateDefinition().getPossibleStates();
        return (float) states.indexOf(getState(stack)) / states.size();
    }

    @Nonnull
    @Override
    public String getDescriptionId(@Nonnull ItemStack stack) {
        String name = super.getDescriptionId(stack);
        BlockState state = getState(stack);
        if (!state.hasProperty(BlockGemCrystalCluster.STAGE)) return name;
        return switch (state.getValue(BlockGemCrystalCluster.STAGE)) {
            case STAGE_2_SKY -> name + ".sky";
            case STAGE_2_DAY -> name + ".day";
            case STAGE_2_NIGHT -> name + ".night";
            default -> name;
        };
    }
}

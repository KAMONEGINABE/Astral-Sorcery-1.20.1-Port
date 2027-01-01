package hellfirepvp.astralsorcery.common.crystal.calc;

import hellfirepvp.astralsorcery.common.constellation.IWeakConstellation;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** Something made of crystal that is attuned to a constellation. */
public class AttunedSourceInstance extends PropertySource.SourceInstance {

    @Nullable
    private final IWeakConstellation attunedConstellation;

    public AttunedSourceInstance(@Nonnull PropertySource<?, ?> source,
                                 @Nullable IWeakConstellation attunedConstellation) {
        super(source);
        this.attunedConstellation = attunedConstellation;
    }

    @Nullable
    public IWeakConstellation getAttunedConstellation() {
        return attunedConstellation;
    }
}

package me.bottdev.kern.meta.core.configuration.standalone;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

public record ResultStandalonePipeline<M>(
        Function<StandalonePipelineContext, Optional<M>> chain,
        Consumer<M> consumer
) implements StandalonePipeline {

    @Override
    public void run(StandalonePipelineContext context) {
        chain.apply(context).ifPresent(consumer);
    }

}
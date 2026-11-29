package com.adeahejshshsh.kaleidoscopecolombia.compat.jade;

import com.adeahejshshsh.kaleidoscopecolombia.block.LimonCropBlock;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

/** Jade plugin entry point. Discovered through the {@link WailaPlugin} annotation. */
@WailaPlugin
public class ColombiaJadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(LimonCropComponentProvider.INSTANCE, LimonCropBlock.class);
    }
}

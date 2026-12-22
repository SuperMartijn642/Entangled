package com.supermartijn642.entangled.generators;

import com.supermartijn642.core.generator.AtlasSourceGenerator;
import com.supermartijn642.core.generator.ResourceCache;

public class EntangledAtlasSourceGenerator extends AtlasSourceGenerator {

    public EntangledAtlasSourceGenerator(ResourceCache cache){
        super("entangled", cache);
    }

    @Override
    public void generate(){
        this.blockAtlas().texture("blocks/warning");
    }
}

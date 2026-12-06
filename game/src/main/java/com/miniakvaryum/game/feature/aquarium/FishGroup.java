package com.miniakvaryum.game.feature.aquarium;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;

/**
 * All fish of the aquarium. A fish that joins later (bought in the shop, D-086) gets its
 * {@link FishActor} in the next frame; fish never leave the aquarium.
 */
final class FishGroup extends Group {

    private final AquariumWorld world;
    private final AquariumTextures textures;

    FishGroup(AquariumWorld world, AquariumTextures textures) {
        this.world = world;
        this.textures = textures;
        addNewFish();
    }

    @Override
    public void act(float delta) {
        addNewFish();
        super.act(delta);
    }

    private void addNewFish() {
        var fish = world.fish();
        for (int i = getChildren().size; i < fish.size(); i++) {
            FishEntity entity = fish.get(i);
            addActor(new FishActor(entity, textures));
        }
    }
}

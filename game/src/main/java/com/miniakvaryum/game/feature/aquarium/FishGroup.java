package com.miniakvaryum.game.feature.aquarium;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * All swimming fish of the aquarium. Each frame the group follows {@link AquariumWorld#fish()}:
 * a fish that joins (bought in the shop, D-086, or back from the bag, D-090) gets a
 * {@link FishActor}; a fish that goes to rest in the bag loses its actor.
 */
final class FishGroup extends Group {

    private final AquariumWorld world;
    private final AquariumTextures textures;
    // Hangi balığın hangi aktörü var; balık çantaya girince aktörü buradan bulup kaldırırız.
    private final Map<FishEntity, FishActor> actors = new IdentityHashMap<>();

    FishGroup(AquariumWorld world, AquariumTextures textures) {
        this.world = world;
        this.textures = textures;
        sync();
    }

    @Override
    public void act(float delta) {
        sync();
        super.act(delta);
    }

    private void sync() {
        List<FishEntity> swimming = world.fish();
        // Çantaya giren (artık yüzmeyen) balıkların aktörlerini kaldır.
        actors.entrySet().removeIf(entry -> {
            if (swimming.contains(entry.getKey())) {
                return false;
            }
            entry.getValue().remove();
            return true;
        });
        // Yeni gelen ya da çantadan dönen balıklara aktör ekle.
        for (FishEntity fish : swimming) {
            if (!actors.containsKey(fish)) {
                FishActor actor = new FishActor(fish, textures);
                actors.put(fish, actor);
                addActor(actor);
            }
        }
    }
}

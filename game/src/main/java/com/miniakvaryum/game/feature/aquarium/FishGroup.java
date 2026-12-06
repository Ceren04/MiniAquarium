package com.miniakvaryum.game.feature.aquarium;

import com.badlogic.gdx.scenes.scene2d.Group;
import com.miniakvaryum.domain.feature.aquarium.api.fish.FishEntity;
import com.miniakvaryum.domain.feature.aquarium.api.world.AquariumWorld;
import com.miniakvaryum.domain.feature.mood.api.Mood;
import com.miniakvaryum.game.core.ui.FishHeads;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * All swimming fish of the aquarium. Each frame the group follows {@link AquariumWorld#fish()}:
 * a fish that joins (bought in the shop, D-086, or back from the bag, D-090) gets a
 * {@link FishActor}; a fish that goes to rest in the bag loses its actor.
 */
final class FishGroup extends Group {

    private final AquariumWorld world;
    private final Function<String, Mood> moods;
    private final AquariumTextures textures;
    private final FishHeads heads;
    // Hangi balığın hangi aktörü var; balık çantaya girince aktörü buradan bulup kaldırırız.
    private final Map<FishEntity, FishActor> actors = new IdentityHashMap<>();

    FishGroup(AquariumWorld world, Function<String, Mood> moods, AquariumTextures textures, FishHeads heads) {
        this.world = world;
        this.moods = moods;
        this.textures = textures;
        this.heads = heads;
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
            heads.remove(entry.getKey().id());
            return true;
        });
        // Yeni gelen ya da çantadan dönen balıklara aktör ekle.
        for (FishEntity fish : swimming) {
            if (!actors.containsKey(fish)) {
                FishActor actor = new FishActor(fish, world, moods, textures, heads);
                actors.put(fish, actor);
                addActor(actor);
            }
        }
    }
}

package perekup;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

public class Data extends SavedData {
    CompoundTag root = new CompoundTag();

    static Data load(CompoundTag tag, HolderLookup.Provider r) {
        Data d = new Data();
        d.root = tag.getCompound("root");
        return d;
    }
    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider r) {
        tag.put("root", root);
        return tag;
    }
    static Data get(ServerPlayer p) {
        return p.server.overworld().getDataStorage()
            .computeIfAbsent(new SavedData.Factory<>(Data::new, Data::load, null), "perekup");
    }
    CompoundTag player(ServerPlayer p) {
        String id = p.getStringUUID();
        if (!root.contains(id)) {
            CompoundTag t = new CompoundTag();
            t.putInt("money", 5000);
            root.put(id, t);
        }
        setDirty();
        return root.getCompound(id);
    }
}

package com.example.giftcodemod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.HashMap;
import java.util.Map;

public class CodeStorage extends SavedData {
    private final Map<String, CodeEntry> codes = new HashMap<>();

    public static CodeStorage get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(CodeStorage::load, CodeStorage::create, "giftcode_data");
    }
    public static CodeStorage create() { return new CodeStorage(); }
    public static CodeStorage load(CompoundTag tag) {
        CodeStorage data = new CodeStorage();
        CompoundTag list = tag.getCompound("codes");
        for (String key : list.getAllKeys()) data.codes.put(key, CodeEntry.load(list.getCompound(key)));
        return data;
    }
    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag list = new CompoundTag();
        codes.forEach((k, v) -> list.put(k, v.save()));
        tag.put("codes", list);
        return tag;
    }
    public void putCode(String code, CodeEntry entry) { codes.put(code, entry); this.setDirty(); }
    public CodeEntry getCode(String code) { return codes.get(code); }
    public void removeCode(String code) { codes.remove(code); this.setDirty(); }
    public Map<String, CodeEntry> getAll() { return codes; }
}
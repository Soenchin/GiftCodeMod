package com.example.giftcodemod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import java.util.*;

public class CodeEntry {
    public enum Type { GLOBAL_ONCE, PER_PLAYER, LIMITED_COUNT, INFINITE }

    public List<ItemStack> rewards = new ArrayList<>();
    public List<String> commands = new ArrayList<>();
    public Type type = Type.GLOBAL_ONCE;
    public int maxUses = 1;
    public int currentUses = 0;
    public Set<UUID> redeemedPlayers = new HashSet<>();

    public CodeEntry() {}

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Type", type.ordinal());
        tag.putInt("MaxUses", maxUses);
        tag.putInt("CurrentUses", currentUses);
        ListTag itemList = new ListTag();
        for (ItemStack stack : rewards) itemList.add(stack.save(new CompoundTag()));
        tag.put("Rewards", itemList);
        ListTag cmdList = new ListTag();
        for (String c : commands) { CompoundTag t = new CompoundTag(); t.putString("val", c); cmdList.add(t); }
        tag.put("Commands", cmdList);
        ListTag playerList = new ListTag();
        for (UUID uuid : redeemedPlayers) { CompoundTag p = new CompoundTag(); p.putUUID("Id", uuid); playerList.add(p); }
        tag.put("Redeemed", playerList);
        return tag;
    }

    public static CodeEntry load(CompoundTag tag) {
        CodeEntry entry = new CodeEntry();
        entry.type = Type.values()[tag.getInt("Type")];
        entry.maxUses = tag.getInt("MaxUses");
        entry.currentUses = tag.getInt("CurrentUses");
        ListTag itemList = tag.getList("Rewards", Tag.TAG_COMPOUND);
        for (int i = 0; i < itemList.size(); i++) entry.rewards.add(ItemStack.of(itemList.getCompound(i)));
        ListTag cmdList = tag.getList("Commands", Tag.TAG_COMPOUND);
        for (int i = 0; i < cmdList.size(); i++) entry.commands.add(cmdList.getCompound(i).getString("val"));
        ListTag playerList = tag.getList("Redeemed", Tag.TAG_COMPOUND);
        for (int i = 0; i < playerList.size(); i++) entry.redeemedPlayers.add(playerList.getCompound(i).getUUID("Id"));
        return entry;
    }
}
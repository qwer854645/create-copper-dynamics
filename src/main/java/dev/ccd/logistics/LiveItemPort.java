package dev.ccd.logistics;

import java.util.function.Supplier;
import dev.ccd.CCDFeatures;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandler;

/** Cached external item access must not outlive its owner or its content switch. */
public final class LiveItemPort implements IItemHandler {
    private final BlockEntity owner;
    private final Supplier<IItemHandler> storage;
    public LiveItemPort(BlockEntity owner,Supplier<IItemHandler> storage){this.owner=owner;this.storage=storage;}
    private boolean available(){
        var level=owner.getLevel();
        return level!=null&&!owner.isRemoved()&&level.hasChunkAt(owner.getBlockPos())
            &&level.getBlockEntity(owner.getBlockPos())==owner&&CCDFeatures.enabled(owner.getBlockState());
    }
    @Override public int getSlots(){return available()?storage.get().getSlots():0;}
    @Override public ItemStack getStackInSlot(int slot){return available()?storage.get().getStackInSlot(slot).copy():ItemStack.EMPTY;}
    @Override public int getSlotLimit(int slot){return available()?storage.get().getSlotLimit(slot):0;}
    @Override public boolean isItemValid(int slot,ItemStack stack){return available()&&storage.get().isItemValid(slot,stack);}
    @Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){return available()?storage.get().insertItem(slot,stack,simulate):stack;}
    @Override public ItemStack extractItem(int slot,int amount,boolean simulate){return available()?storage.get().extractItem(slot,amount,simulate):ItemStack.EMPTY;}
}

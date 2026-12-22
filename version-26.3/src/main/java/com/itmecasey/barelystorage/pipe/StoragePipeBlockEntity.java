package com.itmecasey.barelystorage.pipe;

import com.itmecasey.barelycore.api.look.BlockLook;
import com.itmecasey.barelycore.api.look.LookBlockEntity;
import com.itmecasey.barelycore.api.pipe.NetworkPipe;
import com.itmecasey.barelycore.api.pipe.PipeBox;
import com.itmecasey.barelycore.api.pipe.PipeFace;
import com.itmecasey.barelycore.api.pipe.PipeLayout;
import com.itmecasey.barelycore.api.pipe.PipeSkin;
import com.itmecasey.barelycore.api.pipe.SidePartHost;
import com.itmecasey.barelycore.api.pipe.SideParts;
import com.itmecasey.barelystorage.ModContent;
import com.itmecasey.barelystorage.NetLink;
import com.itmecasey.barelystorage.StorageNetwork;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A Storage Pipe: the parts on its sides, and which sides have an arm. The server works the arms out and clients draw them. */
public class StoragePipeBlockEntity extends LookBlockEntity implements SidePartHost, PipeLayout.Source {
    private static final List<Integer> LANE = List.of(0);

    private final SideParts parts = new SideParts(this);
    /** One bit per side with something to join, and per side where that is not a pipe. */
    private int arms;
    private int machines;
    /** Some neighbor was not loaded when the arms were worked out. */
    private boolean unsure = true;
    private boolean started;
    private VoxelShape shape;

    public StoragePipeBlockEntity(BlockPos pos, BlockState state) {
        super(ModContent.STORAGE_PIPE.get(), pos, state);
    }

    @Override
    public SideParts parts() {
        return parts;
    }

    @Override
    public boolean carries(Identifier network) {
        return NetworkPipe.STORAGE.equals(network);
    }

    @Override
    public boolean joins(Identifier network, Direction side) {
        return carries(network) && !parts.occupied(side);
    }

    @Override
    public void partsChanged() {
        shape = null;
        if (level instanceof ServerLevel) {
            StorageNetwork.invalidate();
            findArms();
            lookChanged();
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
    }

    /** Works out again which sides have an arm. */
    public void refresh() {
        if (level instanceof ServerLevel && findArms()) {
            shape = null;
            lookChanged();
        }
    }

    private boolean findArms() {
        int arms = 0;
        int machines = 0;
        unsure = false;
        for (Direction side : Direction.values()) {
            int bit = 1 << side.get3DDataValue();
            BlockPos at = worldPosition.relative(side);
            if (!level.isLoaded(at)) {
                unsure = true;
                arms |= this.arms & bit;
                machines |= this.machines & bit;
            } else if (!parts.occupied(side) && NetLink.joins(level, at, side.getOpposite())) {
                arms |= bit;
                machines |= level.getBlockEntity(at) instanceof NetworkPipe ? 0 : bit;
            }
        }
        boolean changed = arms != this.arms || machines != this.machines;
        this.arms = arms;
        this.machines = machines;
        return changed;
    }

    void tick(ServerLevel level) {
        if (!started) {
            started = true;
            parts.loaded();
            refresh();
        } else if (unsure && level.getGameTime() % 20 == 0) {
            refresh();
        }
        parts.tick(level);
    }

    /** Whether it has an arm toward a side, or a part there. */
    public boolean connected(Direction side) {
        return connected(0, PipeFace.byIndex(side.get3DDataValue()));
    }

    @Override
    public List<Integer> lanes() {
        return LANE;
    }

    @Override
    public boolean connected(int lane, PipeFace face) {
        return part(face) || (arms >> face.ordinal() & 1) != 0;
    }

    @Override
    public boolean machine(int lane, PipeFace face) {
        return !part(face) && (machines >> face.ordinal() & 1) != 0;
    }

    @Override
    public boolean part(PipeFace face) {
        return parts.occupied(Direction.from3DDataValue(face.ordinal()));
    }

    @Override
    public BlockLook look() {
        List<BlockLook.Piece> pieces = new ArrayList<>(PipeSkin.STORAGE.pieces(PipeLayout.of(this)));
        pieces.addAll(parts.look());
        return new BlockLook(pieces);
    }

    VoxelShape shape() {
        if (shape == null) {
            List<PipeBox> boxes = new ArrayList<>(PipeLayout.of(this).hitBoxes());
            boxes.addAll(parts.boxes());
            VoxelShape all = Shapes.empty();
            for (PipeBox box : boxes) {
                all = Shapes.or(all, Block.box(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()));
            }
            shape = all;
        }
        return shape;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        saveArms(output);
        parts.save(output.child("parts"));
    }

    private void saveArms(ValueOutput output) {
        output.putInt("format", 1);
        output.putInt("arms", arms);
        output.putInt("machines", machines);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        arms = input.getIntOr("arms", 0);
        machines = input.getIntOr("machines", 0);
        input.child("look").ifPresentOrElse(parts::loadLook, () -> parts.load(input.childOrEmpty("parts")));
        shape = null;
        if (level != null && level.isClientSide()) {
            lookChanged();
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
        saveArms(output);
        parts.saveLook(output.child("look"));
        return output.buildResult();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        parts.removeAll();
    }
}

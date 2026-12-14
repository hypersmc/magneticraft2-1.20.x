package com.magneticraft2.common.systems.Multiblocking.core;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.Function;

/** Immutable manual interaction index. Resolves geometry only; never performs gameplay. */
public final class MultiblockInteractions {
    public static final MultiblockInteractions EMPTY = new MultiblockInteractions(List.of());
    public enum Action { TOGGLE_COMPONENT, ITEM_ACCESS }
    public enum Outcome { UNMATCHED, DENIED, MATCHED }
    public record Bounds(double x0, double y0, double z0, double x1, double y1, double z1) {
        public Bounds {
            if (!valid(x0,x1) || !valid(y0,y1) || !valid(z0,z1))
                throw new IllegalArgumentException("Expected increasing finite bounds within 0..16");
        }
        private static boolean valid(double lo, double hi) {
            return Double.isFinite(lo) && Double.isFinite(hi) && lo >= 0 && hi <= 16 && lo < hi;
        }
        boolean contains(double x,double y,double z) {
            return x >= x0 && x <= x1 && y >= y0 && y <= y1 && z >= z0 && z <= z1;
        }
        boolean overlaps(Bounds b) {
            return x0 <= b.x1 && x1 >= b.x0 && y0 <= b.y1 && y1 >= b.y0 && z0 <= b.z1 && z1 >= b.z0;
        }
    }
    public record Region(BlockPos cell, Bounds bounds, Set<Direction> faces, Map<String,String> requires) {
        public Region {
            cell = cell.immutable();
            Objects.requireNonNull(bounds);
            faces = Set.copyOf(faces);
            requires = Map.copyOf(requires);
            if (faces.isEmpty()) throw new IllegalArgumentException("Region must declare faces");
            requires.forEach((key,value) -> {
                identifier(key);
                if (!value.equals("open") && !value.equals("closed"))
                    throw new IllegalArgumentException("Unsupported component state: " + value);
            });
        }
        boolean accessible(Function<String,String> states) {
            return requires.entrySet().stream().allMatch(e -> e.getValue().equals(states.apply(e.getKey())));
        }
    }
    public record Definition(String id, Action action, String target, List<Region> manual) {
        public Definition {
            identifier(id);
            Objects.requireNonNull(action);
            identifier(target);
            manual = List.copyOf(manual);
            if (manual.isEmpty()) throw new IllegalArgumentException("Missing manual regions: " + id);
        }
    }
    private record Entry(Definition definition, Region region) {}
    public record Match(Outcome outcome, Definition definition) {}
    private final List<Definition> definitions;
    private final Map<BlockPos,List<Entry>> index;

    public MultiblockInteractions(List<Definition> definitions) {
        this.definitions = List.copyOf(definitions);
        Map<BlockPos,List<Entry>> entries = new HashMap<>();
        Set<String> ids = new HashSet<>();
        for (Definition definition : this.definitions) {
            if (!ids.add(definition.id())) throw new IllegalArgumentException("Duplicate interaction: " + definition.id());
            for (Region region : definition.manual()) {
                List<Entry> cell = entries.computeIfAbsent(region.cell(), ignored -> new ArrayList<>());
                for (Entry existing : cell) {
                    Region other = existing.region();
                    if (!Collections.disjoint(region.faces(),other.faces()) && region.bounds().overlaps(other.bounds())
                            && !mutuallyExclusive(region.requires(),other.requires()))
                        throw new IllegalArgumentException("Overlapping active regions: " + existing.definition().id() + " / " + definition.id());
                }
                cell.add(new Entry(definition,region));
            }
        }
        entries.replaceAll((key,value) -> List.copyOf(value));
        index = Map.copyOf(entries);
    }
    private static void identifier(String id) {
        if (id == null || !id.matches("[a-z][a-z0-9_]*"))
            throw new IllegalArgumentException("Invalid interaction identifier: " + id);
    }
    private static boolean mutuallyExclusive(Map<String,String> a, Map<String,String> b) {
        return a.entrySet().stream().anyMatch(e -> b.containsKey(e.getKey()) && !e.getValue().equals(b.get(e.getKey())));
    }
    public List<Definition> definitions() { return definitions; }
    public Set<BlockPos> cells() { return index.keySet(); }

    /** Caller must verify formed ownership and supply authoritative component state. */
    public Match resolve(BlockPos controller, Direction facing, BlockHitResult hit, Function<String,String> states) {
        BlockPos worldOffset = hit.getBlockPos().subtract(controller);
        BlockPos cell = canonicalCell(worldOffset, facing);
        List<Entry> entries = index.get(cell);
        if (entries == null) return new Match(Outcome.UNMATCHED,null);
        Vec3 local = MultiblockHitHelper.toCanonicalWest(MultiblockHitHelper.relativeToController(hit,controller), facing);
        double x = (local.x-cell.getX())*16, y = (local.y-cell.getY())*16, z = (local.z-cell.getZ())*16;
        Direction face = canonicalFace(hit.getDirection(),facing);
        Definition denied = null;
        for (Entry entry : entries) {
            Region region = entry.region();
            if (!region.faces().contains(face) || !region.bounds().contains(x,y,z)) continue;
            if (region.accessible(states)) return new Match(Outcome.MATCHED,entry.definition());
            denied = entry.definition();
        }
        return denied == null ? new Match(Outcome.UNMATCHED,null) : new Match(Outcome.DENIED,null);
    }
    public static BlockPos canonicalCell(BlockPos offset, Direction facing) {
        int x=offset.getX(), y=offset.getY(), z=offset.getZ();
        return switch (facing) {
            case WEST -> offset.immutable();
            case EAST -> new BlockPos(-x,y,-z);
            case NORTH -> new BlockPos(z,y,-x);
            case SOUTH -> new BlockPos(-z,y,x);
            default -> throw new IllegalArgumentException("Expected horizontal facing");
        };
    }
    public static Direction canonicalFace(Direction face, Direction facing) {
        if (!facing.getAxis().isHorizontal()) throw new IllegalArgumentException("Expected horizontal facing");
        if (!face.getAxis().isHorizontal()) return face;
        return switch (facing) {
            case WEST -> face;
            case EAST -> face.getOpposite();
            case NORTH -> face.getCounterClockWise();
            case SOUTH -> face.getClockWise();
            default -> throw new IllegalArgumentException("Expected horizontal facing");
        };
    }
}

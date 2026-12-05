import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import java.util.Stack;

public class MazeSolver {
    static final int EXTRA_OPEN_PERCENT = 10;

    enum Direction {
        NORTH, EAST, SOUTH, WEST;

        Direction opposite() {
            return switch (this) {
                case NORTH -> SOUTH;
                case EAST -> WEST;
                case SOUTH -> NORTH;
                case WEST -> EAST;
            };
        }
    }

    record SearchResult(int cellsExplored, int pathLength) {}

    static class Maze {
        final int n;
        final boolean[] north;
        final boolean[] east;
        final boolean[] south;
        final boolean[] west;

        Maze(int n) {
            this.n = n;
            int size = n * n;
            this.north = new boolean[size];
            this.east = new boolean[size];
            this.south = new boolean[size];
            this.west = new boolean[size];
            Arrays.fill(this.north, true);
            Arrays.fill(this.east, true);
            Arrays.fill(this.south, true);
            Arrays.fill(this.west, true);
        }

        int getNeighbor(int idx, Direction dir) {
            int r = idx / n;
            int c = idx % n;
            switch (dir) {
                case NORTH -> r--;
                case EAST -> c++;
                case SOUTH -> r++;
                case WEST -> c--;
            }
            if (r < 0 || r >= n || c < 0 || c >= n) {
                return -1;
            }
            return r * n + c;
        }

        boolean hasWall(int idx, Direction dir) {
            return switch (dir) {
                case NORTH -> north[idx];
                case EAST -> east[idx];
                case SOUTH -> south[idx];
                case WEST -> west[idx];
            };
        }

        void removeWall(int idx, Direction dir) {
            switch (dir) {
                case NORTH -> north[idx] = false;
                case EAST -> east[idx] = false;
                case SOUTH -> south[idx] = false;
                case WEST -> west[idx] = false;
            }
        }

        void openPassage(int idx, Direction dir) {
            int nb = getNeighbor(idx, dir);
            removeWall(idx, dir);
            removeWall(nb, dir.opposite());
        }

        void generate(long randomSeed) {
            Random random = new Random(randomSeed);
            carveMaze(random);
            addAlternativeRoutes(random);
        }

        void carveMaze(Random random) {
            Set<Integer> visited = new HashSet<>();
            Stack<Integer> stack = new Stack<>();
            stack.push(0);
            visited.add(0);

            while (!stack.isEmpty()) {
                int idx = stack.peek();
                List<Direction> avail = new ArrayList<>();
                for (Direction dir : Direction.values()) {
                    int nb = getNeighbor(idx, dir);
                    if (nb != -1 && !visited.contains(nb)) {
                        avail.add(dir);
                    }
                }

                if (avail.isEmpty()) {
                    stack.pop();
                } else {
                    Direction dir = avail.get(random.nextInt(avail.size()));
                    int nb = getNeighbor(idx, dir);
                    openPassage(idx, dir);
                    visited.add(nb);
                    stack.push(nb);
                }
            }
        }

        void addAlternativeRoutes(Random random) {
            for (int r = 0; r < n; r++) {
                for (int c = 0; c < n; c++) {
                    int idx = r * n + c;
                    for (Direction dir : List.of(Direction.EAST, Direction.SOUTH)) {
                        if (getNeighbor(idx, dir) != -1
                                && hasWall(idx, dir)
                                && random.nextInt(100) < EXTRA_OPEN_PERCENT) {
                            openPassage(idx, dir);
                        }
                    }
                }
            }
        }

        List<Integer> findReachableNeighbors(int idx) {
            List<Integer> neighbors = new ArrayList<>();
            for (Direction dir : Direction.values()) {
                int nb = getNeighbor(idx, dir);
                if (nb != -1 && !hasWall(idx, dir)) {
                    neighbors.add(nb);
                }
            }
            return neighbors;
        }

        SearchResult solve() {
            int start = 0;
            int goal = n * n - 1;
            Queue<Integer> q = new LinkedList<>();
            Set<Integer> visited = new HashSet<>();
            Map<Integer, Integer> prev = new HashMap<>();
            q.add(start);
            visited.add(start);
            int cellsExplored = 0;

            while (!q.isEmpty()) {
                int idx = q.remove();
                cellsExplored++;
                if (idx == goal) {
                    int pathLength = reconstructPath(start, goal, prev);
                    return new SearchResult(cellsExplored, pathLength);
                }
                for (int nb : findReachableNeighbors(idx)) {
                    if (visited.add(nb)) {
                        prev.put(nb, idx);
                        q.add(nb);
                    }
                }
            }
            return new SearchResult(cellsExplored, -1);
        }

        int reconstructPath(int start, int goal, Map<Integer, Integer> prev) {
            int pathLength = 0;
            int cur = goal;
            while (cur != start) {
                cur = prev.get(cur);
                pathLength++;
            }
            return pathLength;
        }
    }

    static long getGarbageCollectionTime() {
        long totalValue = 0;
        for (GarbageCollectorMXBean collector : ManagementFactory.getGarbageCollectorMXBeans()) {
            if (collector.getCollectionTime() >= 0) {
                totalValue += collector.getCollectionTime();
            }
        }
        return totalValue;
    }

    static long getGarbageCollectionCount() {
        long totalValue = 0;
        for (GarbageCollectorMXBean collector : ManagementFactory.getGarbageCollectorMXBeans()) {
            if (collector.getCollectionCount() >= 0) {
                totalValue += collector.getCollectionCount();
            }
        }
        return totalValue;
    }

    public static void main(String[] arguments) {
        if (arguments.length != 2) {
            System.out.println("Usage: java MazeSolver <maze size> <random seed>");
            return;
        }
        int mazeSize = Integer.parseInt(arguments[0]);
        long randomSeed = Long.parseLong(arguments[1]);
        if (mazeSize < 2 || mazeSize > 10000) {
            throw new IllegalArgumentException("Maze size must be between 2 and 10000.");
        }

        long initialGcTime = getGarbageCollectionTime();
        long initialGcCount = getGarbageCollectionCount();
        long startTime = System.nanoTime();
        Maze maze = new Maze(mazeSize);
        maze.generate(randomSeed);
        long generationEndTime = System.nanoTime();
        SearchResult searchResult = maze.solve();
        long solveEndTime = System.nanoTime();
        long gcTime = getGarbageCollectionTime() - initialGcTime;
        long gcCount = getGarbageCollectionCount() - initialGcCount;

        double generationMilliseconds = (generationEndTime - startTime) / 1_000_000.0;
        double solveMilliseconds = (solveEndTime - generationEndTime) / 1_000_000.0;
        double totalMilliseconds = (solveEndTime - startTime) / 1_000_000.0;
        System.out.printf(Locale.ROOT, "Maze size:        %d x %d%n", mazeSize, mazeSize);
        System.out.printf(Locale.ROOT, "Random seed:      %d%n%n", randomSeed);
        System.out.printf(Locale.ROOT, "Generation time:  %.3f ms%n", generationMilliseconds);
        System.out.printf(Locale.ROOT, "Solving time:     %.3f ms%n", solveMilliseconds);
        System.out.printf(Locale.ROOT, "Total time:       %.3f ms%n%n", totalMilliseconds);
        System.out.printf(Locale.ROOT, "GC time:          %d ms%n", gcTime);
        System.out.printf(Locale.ROOT, "GC collections:   %d%n%n", gcCount);
        System.out.printf(Locale.ROOT, "Cells explored:   %d%n", searchResult.cellsExplored());
        System.out.printf(Locale.ROOT, "Path length:      %d%n", searchResult.pathLength());
    }
}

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

public class MazeSolver {
    static final int EXTRA_OPEN_PERCENT = 10;

    enum Direction {
        NORTH, EAST, SOUTH, WEST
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

        void generate(long randomSeed) {
            Random random = new Random(randomSeed);
            carveMaze(random);
            addAlternativeRoutes(random);
        }

        void carveMaze(Random random) {
            boolean[] visited = new boolean[n * n];
            int[] stack = new int[n * n];
            int top = 0;
            stack[top++] = 0;
            visited[0] = true;

            int[] availDirs = new int[4];
            int[] availNbs = new int[4];

            while (top > 0) {
                int idx = stack[top - 1];
                int r = idx / n;
                int c = idx % n;
                int count = 0;

                if (r > 0) {
                    int nb = idx - n;
                    if (!visited[nb]) {
                        availDirs[count] = 0;
                        availNbs[count] = nb;
                        count++;
                    }
                }
                if (c + 1 < n) {
                    int nb = idx + 1;
                    if (!visited[nb]) {
                        availDirs[count] = 1;
                        availNbs[count] = nb;
                        count++;
                    }
                }
                if (r + 1 < n) {
                    int nb = idx + n;
                    if (!visited[nb]) {
                        availDirs[count] = 2;
                        availNbs[count] = nb;
                        count++;
                    }
                }
                if (c > 0) {
                    int nb = idx - 1;
                    if (!visited[nb]) {
                        availDirs[count] = 3;
                        availNbs[count] = nb;
                        count++;
                    }
                }

                if (count == 0) {
                    top--;
                } else {
                    int pick = random.nextInt(count);
                    int dir = availDirs[pick];
                    int nb = availNbs[pick];
                    if (dir == 0) {
                        north[idx] = false;
                        south[nb] = false;
                    } else if (dir == 1) {
                        east[idx] = false;
                        west[nb] = false;
                    } else if (dir == 2) {
                        south[idx] = false;
                        north[nb] = false;
                    } else {
                        west[idx] = false;
                        east[nb] = false;
                    }
                    visited[nb] = true;
                    stack[top++] = nb;
                }
            }
        }

        void addAlternativeRoutes(Random random) {
            for (int r = 0; r < n; r++) {
                int rowOffset = r * n;
                for (int c = 0; c < n; c++) {
                    int idx = rowOffset + c;
                    if (c + 1 < n && east[idx] && random.nextInt(100) < EXTRA_OPEN_PERCENT) {
                        east[idx] = false;
                        west[idx + 1] = false;
                    }
                    if (r + 1 < n && south[idx] && random.nextInt(100) < EXTRA_OPEN_PERCENT) {
                        south[idx] = false;
                        north[idx + n] = false;
                    }
                }
            }
        }

        SearchResult solve() {
            int size = n * n;
            int start = 0;
            int goal = size - 1;
            int[] q = new int[size];
            boolean[] visited = new boolean[size];
            int[] prev = new int[size];
            int head = 0;
            int tail = 0;

            q[tail++] = start;
            visited[start] = true;
            int cellsExplored = 0;

            while (head < tail) {
                int idx = q[head++];
                cellsExplored++;
                if (idx == goal) {
                    int pathLength = reconstructPath(start, goal, prev);
                    return new SearchResult(cellsExplored, pathLength);
                }

                int r = idx / n;
                int c = idx % n;

                if (r > 0 && !north[idx]) {
                    int nb = idx - n;
                    if (!visited[nb]) {
                        visited[nb] = true;
                        prev[nb] = idx;
                        q[tail++] = nb;
                    }
                }
                if (c + 1 < n && !east[idx]) {
                    int nb = idx + 1;
                    if (!visited[nb]) {
                        visited[nb] = true;
                        prev[nb] = idx;
                        q[tail++] = nb;
                    }
                }
                if (r + 1 < n && !south[idx]) {
                    int nb = idx + n;
                    if (!visited[nb]) {
                        visited[nb] = true;
                        prev[nb] = idx;
                        q[tail++] = nb;
                    }
                }
                if (c > 0 && !west[idx]) {
                    int nb = idx - 1;
                    if (!visited[nb]) {
                        visited[nb] = true;
                        prev[nb] = idx;
                        q[tail++] = nb;
                    }
                }
            }
            return new SearchResult(cellsExplored, -1);
        }

        int reconstructPath(int start, int goal, int[] prev) {
            int pathLength = 0;
            int cur = goal;
            while (cur != start) {
                cur = prev[cur];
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

import java.util.*;
import java.util.concurrent.*;


/**
 * PARALLEL PROGRAM (DATA DECOMPOSITION)
 */
public class ParallelAnalyzer {

    static final int HEIGHT_THRESHOLD_CM = 190;
    static final int WEIGHT_THRESHOLD_KG = 80;
    static final int WORKLOAD_ITERATIONS = 4000; // same synthetic workload as SequentialAnalyzer

    static final String CYAN = "\u001B[36m";
    static final String YELLOW = "\u001B[33m";
    static final String PURPLE = "\u001B[35m";
    static final String RESET = "\u001B[0m";

    public static void main(String[] args) throws Exception {
        String csvPath = args.length > 0 ? args[0] : "fifa_world_cup_2026_player_performance.csv";
        List<PlayerRecord> records = CsvLoader.load(csvPath);
        System.out.println("Loaded " + records.size() + " rows.\n");

        int numThreads = Math.max(2, Runtime.getRuntime().availableProcessors());
        System.out.println("Using " + numThreads + " worker threads (available cores: "
                + Runtime.getRuntime().availableProcessors() + ")\n");

        long start = System.nanoTime(); // ---- timing starts ----

        int n = records.size();
        int chunkSize = (int) Math.ceil(n / (double) numThreads);
        List<Callable<PartialResult>> tasks = new ArrayList<>();

        for (int t = 0; t < numThreads; t++) {
            final int chunkStart = t * chunkSize;
            final int chunkEnd = Math.min(chunkStart + chunkSize, n);
            if (chunkStart >= chunkEnd) continue;

            // Each task processes one independent chunk of rows - DATA DECOMPOSITION
            tasks.add(() -> {
                PartialResult partial = new PartialResult();
                for (int i = chunkStart; i < chunkEnd; i++) {
                    PlayerRecord r = records.get(i);

                    // synthetic per-row analytics workload (identical to sequential version)
                    double acc = r.heightCm + r.weightKg;
                    for (int k = 1; k <= WORKLOAD_ITERATIONS; k++) {
                        acc += Math.sqrt(k) * Math.sin(k) - Math.cos(acc % 360);
                    }
                    partial.workloadSum += acc;

                    if (r.heightCm >= HEIGHT_THRESHOLD_CM) partial.tall.add(r.playerId);
                    if (r.weightKg >= WEIGHT_THRESHOLD_KG) partial.heavy.add(r.playerId);
                    if ("Midfielder".equalsIgnoreCase(r.position) && "Left".equalsIgnoreCase(r.preferredFoot)) {
                        partial.leftyMid.add(r.playerId);
                    }
                }
                return partial;
            });
        }

        ExecutorService pool = Executors.newFixedThreadPool(numThreads);
        Set<String> tall = new LinkedHashSet<>();
        Set<String> heavy = new LinkedHashSet<>();
        Set<String> leftyMid = new LinkedHashSet<>();
        try {
            List<Future<PartialResult>> futures = pool.invokeAll(tasks);
            for (Future<PartialResult> f : futures) {
                PartialResult partial = f.get();
                tall.addAll(partial.tall);       // merge/reduce step
                heavy.addAll(partial.heavy);
                leftyMid.addAll(partial.leftyMid);
            }
        } finally {
            pool.shutdown();
        }

        long end = System.nanoTime(); // ---- timing ends ----
        double millis = (end - start) / 1_000_000.0;

        // Print highlighted players (build a fast lookup once to avoid scanning all records)
        Map<String, PlayerRecord> byId = new java.util.HashMap<>(records.size() * 2);
        for (PlayerRecord r : records) {
            byId.put(r.playerId, r);
        }

        printPlayers(CYAN, "Height >= " + HEIGHT_THRESHOLD_CM + "cm", tall, byId);
        printPlayers(YELLOW, "Weight >= " + WEIGHT_THRESHOLD_KG + "kg", heavy, byId);
        printPlayers(PURPLE, "Left-footed Midfielders", leftyMid, byId);


        System.out.println("==========================================");
        System.out.println("PARALLEL EXECUTION SUMMARY (data decomposition)");
        System.out.println("===============================");
        System.out.println("Threads used                : " + numThreads);
        System.out.println("Tall players found           : " + tall.size());
        System.out.println("Heavy players found           : " + heavy.size());
        System.out.println("Left-footed midfielders        : " + leftyMid.size());
        System.out.printf("Parallel execution time      : %.2f ms%n", millis);
    }

    private static void printPlayers(String color, String label, Set<String> ids, Map<String, PlayerRecord> byId) {
        System.out.println(color + label + " (" + ids.size() + " players)" + RESET);
        for (String id : ids) {
            PlayerRecord r = byId.get(id);
            if (r != null) {
                System.out.println(color + "  * " + r.playerName + " | " + r.team + RESET);
            }
        }
        System.out.println();
    }


    /** Holds one thread's local results before they get merged. */
    static class PartialResult {
        Set<String> tall = new HashSet<>();
        Set<String> heavy = new HashSet<>();
        Set<String> leftyMid = new HashSet<>();
        double workloadSum = 0.0;
    }
}
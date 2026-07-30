import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * MIMD PROGRAM
 * Multiple independent instruction streams run over different data partitions.
 */
public class MIMDAnalyzer {

    static final int HEIGHT_THRESHOLD_CM = 190;
    static final int WEIGHT_THRESHOLD_KG = 80;
    static final String DEFAULT_CSV_PATH = "fifa_world_cup_2026_player_performance.csv";
    static final int WORKLOAD_ITERATIONS = 20;

    public static void main(String[] args) throws Exception {
        String csvPath = args.length > 0 ? args[0] : DEFAULT_CSV_PATH;
        List<PlayerRecord> records = CsvLoader.load(csvPath);
        System.out.println("Loaded " + records.size() + " rows.\n");

        long start = System.nanoTime();

        ExecutorService executor = Executors.newFixedThreadPool(3);
        try {
            // Split the input rows across three worker streams.
            int chunkSize = Math.max(1, (records.size() + 2) / 3);
            Future<Result> first = executor.submit(worker(records, 0, Math.min(chunkSize, records.size()), 0));
            Future<Result> second = executor.submit(worker(records, Math.min(chunkSize, records.size()), Math.min(chunkSize * 2, records.size()), 1));
            Future<Result> third = executor.submit(worker(records, Math.min(chunkSize * 2, records.size()), records.size(), 2));

            Result merged = new Result();
            merged.merge(first.get());
            merged.merge(second.get());
            merged.merge(third.get());

            long end = System.nanoTime();
            double millis = (end - start) / 1_000_000.0;

            Map<String, PlayerRecord> byId = indexById(records);

            printPlayers("Height >= " + HEIGHT_THRESHOLD_CM + "cm", orderedIds(records, merged.tall), byId);
            printPlayers("Weight >= " + WEIGHT_THRESHOLD_KG + "kg", orderedIds(records, merged.heavy), byId);
            printPlayers("Left-footed Midfielders", orderedIds(records, merged.leftyMid), byId);

            System.out.println("=========================================================");
            System.out.println("MIMD EXECUTION SUMMARY");
            System.out.println("=========================================================");
            System.out.println("Tall players found        : " + merged.tall.size());
            System.out.println("Heavy players found       : " + merged.heavy.size());
            System.out.println("Left-footed midfielders   : " + merged.leftyMid.size());
            System.out.printf("MIMD execution time       : %.2f ms%n", millis);
        } finally {
            executor.shutdownNow();
        }
    }

    private static Callable<Result> worker(List<PlayerRecord> records, int startIndex, int endIndex, int workerIndex) {
        return () -> {
            Result result = new Result();
            for (int i = startIndex; i < endIndex; i++) {
                PlayerRecord r = records.get(i);
                double acc = r.heightCm + r.weightKg + workerIndex;
                for (int j = 1; j <= WORKLOAD_ITERATIONS; j++) {
                    acc += Math.sqrt(j) * Math.sin(j + workerIndex) - Math.cos(acc % 360);
                }

                if (workerIndex == 0) {
                    if (r.heightCm >= HEIGHT_THRESHOLD_CM) {
                        result.tall.add(r.playerId);
                    }
                    if (r.weightKg >= WEIGHT_THRESHOLD_KG) {
                        result.heavy.add(r.playerId);
                    }
                    if ("Midfielder".equalsIgnoreCase(r.position) && "Left".equalsIgnoreCase(r.preferredFoot)) {
                        result.leftyMid.add(r.playerId);
                    }
                } else if (workerIndex == 1) {
                    if ("Midfielder".equalsIgnoreCase(r.position) && "Left".equalsIgnoreCase(r.preferredFoot)) {
                        result.leftyMid.add(r.playerId);
                    }
                    if (r.weightKg >= WEIGHT_THRESHOLD_KG) {
                        result.heavy.add(r.playerId);
                    }
                    if (r.heightCm >= HEIGHT_THRESHOLD_CM) {
                        result.tall.add(r.playerId);
                    }
                } else {
                    if (r.weightKg >= WEIGHT_THRESHOLD_KG) {
                        result.heavy.add(r.playerId);
                    }
                    if (r.heightCm >= HEIGHT_THRESHOLD_CM) {
                        result.tall.add(r.playerId);
                    }
                    if ("Midfielder".equalsIgnoreCase(r.position) && "Left".equalsIgnoreCase(r.preferredFoot)) {
                        result.leftyMid.add(r.playerId);
                    }
                }
            }
            return result;
        };
    }

    private static Map<String, PlayerRecord> indexById(List<PlayerRecord> records) {
        Map<String, PlayerRecord> byId = new HashMap<>(records.size() * 2);
        for (PlayerRecord r : records) {
            byId.put(r.playerId, r);
        }
        return byId;
    }

    private static Set<String> orderedIds(List<PlayerRecord> records, Set<String> ids) {
        Set<String> ordered = new LinkedHashSet<>();
        for (PlayerRecord r : records) {
            if (ids.contains(r.playerId)) {
                ordered.add(r.playerId);
            }
        }
        return ordered;
    }

    private static void printPlayers(String label, Set<String> ids, Map<String, PlayerRecord> byId) {
        System.out.println(label + " (" + ids.size() + " players)");
        for (String id : ids) {
            PlayerRecord r = byId.get(id);
            if (r != null) {
                System.out.println("  * " + r.playerName + " | " + r.team);
            }
        }
        System.out.println();
    }

    private static class Result {
        final Set<String> tall = new HashSet<>();
        final Set<String> heavy = new HashSet<>();
        final Set<String> leftyMid = new HashSet<>();

        void merge(Result other) {
            tall.addAll(other.tall);
            heavy.addAll(other.heavy);
            leftyMid.addAll(other.leftyMid);
        }
    }
}
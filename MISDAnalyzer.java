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
 * MISD PROGRAM
 * Multiple independent instruction streams run over the same data set.
 * Each worker scans the full CSV records but evaluates a different rule.
 */
public class MISDAnalyzer {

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
            // Run each task independently over the same record set.
            Future<Set<String>> tallFuture = executor.submit(tallTask(records));
            Future<Set<String>> heavyFuture = executor.submit(heavyTask(records));
            Future<Set<String>> leftyFuture = executor.submit(leftyMidTask(records));

            Set<String> tall = tallFuture.get();
            Set<String> heavy = heavyFuture.get();
            Set<String> leftyMid = leftyFuture.get();

            long end = System.nanoTime();
            double millis = (end - start) / 1_000_000.0;

            Map<String, PlayerRecord> byId = indexById(records);

            printPlayers("Height >= " + HEIGHT_THRESHOLD_CM + "cm", orderedIds(records, tall), byId);
            printPlayers("Weight >= " + WEIGHT_THRESHOLD_KG + "kg", orderedIds(records, heavy), byId);
            printPlayers("Left-footed Midfielders", orderedIds(records, leftyMid), byId);

            System.out.println("=========================================================");
            System.out.println("MISD EXECUTION SUMMARY");
            System.out.println("=========================================================");
            System.out.println("Tall players found        : " + tall.size());
            System.out.println("Heavy players found       : " + heavy.size());
            System.out.println("Left-footed midfielders   : " + leftyMid.size());
            System.out.printf("MISD execution time       : %.2f ms%n", millis);
        } finally {
            executor.shutdownNow();
        }
    }

    private static Callable<Set<String>> tallTask(List<PlayerRecord> records) {
        return () -> {
            Set<String> tall = new HashSet<>();
            for (PlayerRecord r : records) {
                double acc = syntheticWorkload(r);
                if (acc >= 0 && r.heightCm >= HEIGHT_THRESHOLD_CM) {
                    tall.add(r.playerId);
                }
            }
            return tall;
        };
    }

    private static Callable<Set<String>> heavyTask(List<PlayerRecord> records) {
        return () -> {
            Set<String> heavy = new HashSet<>();
            for (PlayerRecord r : records) {
                double acc = syntheticWorkload(r);
                if (acc >= 0 && r.weightKg >= WEIGHT_THRESHOLD_KG) {
                    heavy.add(r.playerId);
                }
            }
            return heavy;
        };
    }

    private static Callable<Set<String>> leftyMidTask(List<PlayerRecord> records) {
        return () -> {
            Set<String> leftyMid = new HashSet<>();
            for (PlayerRecord r : records) {
                double acc = syntheticWorkload(r);
                if (acc >= 0 && "Midfielder".equalsIgnoreCase(r.position) && "Left".equalsIgnoreCase(r.preferredFoot)) {
                    leftyMid.add(r.playerId);
                }
            }
            return leftyMid;
        };
    }

    private static double syntheticWorkload(PlayerRecord r) {
        double acc = r.heightCm + r.weightKg;
        for (int i = 1; i <= WORKLOAD_ITERATIONS; i++) {
            acc += Math.sqrt(i) * Math.sin(i) - Math.cos(acc % 360);
        }
        return acc;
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
}
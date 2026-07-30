import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.DoubleAdder;

/**
 * SIMD PROGRAM
 * The same instruction sequence is applied to many records in parallel.
 */
public class SIMDAnalyzer {

    static final int HEIGHT_THRESHOLD_CM = 190;
    static final int WEIGHT_THRESHOLD_KG = 80;
    static final String DEFAULT_CSV_PATH = "fifa_world_cup_2026_player_performance.csv";
    static final int WORKLOAD_ITERATIONS = 20;

    public static void main(String[] args) throws Exception {
        String csvPath = args.length > 0 ? args[0] : DEFAULT_CSV_PATH;
        List<PlayerRecord> records = CsvLoader.load(csvPath);
        System.out.println("Loaded " + records.size() + " rows.\n");

        long start = System.nanoTime();

        // Use a parallel stream for the SIMD-style loop.
        Set<String> tall = ConcurrentHashMap.newKeySet();
        Set<String> heavy = ConcurrentHashMap.newKeySet();
        Set<String> leftyMid = ConcurrentHashMap.newKeySet();
        DoubleAdder workloadSum = new DoubleAdder();

        records.parallelStream().forEach(r -> {
            double acc = r.heightCm + r.weightKg;
            for (int i = 1; i <= WORKLOAD_ITERATIONS; i++) {
                acc += Math.sqrt(i) * Math.sin(i) - Math.cos(acc % 360);
            }
            workloadSum.add(acc);

            if (r.heightCm >= HEIGHT_THRESHOLD_CM) {
                tall.add(r.playerId);
            }
            if (r.weightKg >= WEIGHT_THRESHOLD_KG) {
                heavy.add(r.playerId);
            }
            if ("Midfielder".equalsIgnoreCase(r.position) && "Left".equalsIgnoreCase(r.preferredFoot)) {
                leftyMid.add(r.playerId);
            }
        });

        long end = System.nanoTime();
        double millis = (end - start) / 1_000_000.0;

        Map<String, PlayerRecord> byId = indexById(records);

        printPlayers("Height >= " + HEIGHT_THRESHOLD_CM + "cm", orderedIds(records, tall), byId);
        printPlayers("Weight >= " + WEIGHT_THRESHOLD_KG + "kg", orderedIds(records, heavy), byId);
        printPlayers("Left-footed Midfielders", orderedIds(records, leftyMid), byId);

        System.out.println("=========================================================");
        System.out.println("SIMD EXECUTION SUMMARY");
        System.out.println("=========================================================");
        System.out.println("Tall players found        : " + tall.size());
        System.out.println("Heavy players found       : " + heavy.size());
        System.out.println("Left-footed midfielders   : " + leftyMid.size());
        System.out.printf("SIMD execution time       : %.2f ms%n", millis);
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
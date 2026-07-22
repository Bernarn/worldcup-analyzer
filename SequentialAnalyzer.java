import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * SEQUENTIAL PROGRAM
 * ------------------
 * Solves all three highlighting tasks in a single thread, one row at a time:
 *   a) Players with height >= 190cm
 *   b) Players with weight >= 80kg
 *   c) Left-footed midfielders
 *
 * Prints the highlighted players and the total execution time.
 */
public class SequentialAnalyzer {

    static final int HEIGHT_THRESHOLD_CM = 190;
    static final int WEIGHT_THRESHOLD_KG = 80;

    // Synthetic per-row workload so the timing is realistic and comparable
    // to the parallel version (represents per-record analytics work).
    static final int WORKLOAD_ITERATIONS = 4000;

    static final String CYAN = "\u001B[36m";
    static final String YELLOW = "\u001B[33m";
    static final String PURPLE = "\u001B[35m";
    static final String RESET = "\u001B[0m";

    public static void main(String[] args) throws Exception {
        String csvPath = args.length > 0 ? args[0] : "fifa_world_cup_2026_player_performance.csv";
        List<PlayerRecord> records = CsvLoader.load(csvPath);
        System.out.println("Loaded " + records.size() + " rows.\n");

        long start = System.nanoTime(); // ---- timing starts ----

        Set<String> tall = new LinkedHashSet<>();
        Set<String> heavy = new LinkedHashSet<>();
        Set<String> leftyMid = new LinkedHashSet<>();
        double workloadSum = 0.0; // prevents JIT from optimizing away the synthetic work

        for (PlayerRecord r : records) {
            // synthetic per-row analytics workload
            double acc = r.heightCm + r.weightKg;
            for (int i = 1; i <= WORKLOAD_ITERATIONS; i++) {
                acc += Math.sqrt(i) * Math.sin(i) - Math.cos(acc % 360);
            }
            workloadSum += acc;

            if (r.heightCm >= HEIGHT_THRESHOLD_CM) tall.add(r.playerId);
            if (r.weightKg >= WEIGHT_THRESHOLD_KG) heavy.add(r.playerId);
            if ("Midfielder".equalsIgnoreCase(r.position) && "Left".equalsIgnoreCase(r.preferredFoot)) {
                leftyMid.add(r.playerId);
            }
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


        System.out.println("=========================================================");
        System.out.println("SEQUENTIAL EXECUTION SUMMARY");
        System.out.println("=========================================================");
        System.out.println("Tall players found        : " + tall.size());
        System.out.println("Heavy players found        : " + heavy.size());
        System.out.println("Left-footed midfielders     : " + leftyMid.size());
        System.out.printf("Sequential execution time   : %.2f ms%n", millis);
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

}
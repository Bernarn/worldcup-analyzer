import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**

 */
public class CsvLoader {

    public static List<PlayerRecord> load(String csvPath) throws IOException {
        // Load the CSV records into memory for the analysis programs.
        List<PlayerRecord> records = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(csvPath))) {
            String line = br.readLine(); // skip header row
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] c = line.split(",", -1);
                if (c.length < 10) continue; // skip malformed rows
                try {
                    records.add(new PlayerRecord(
                            c[0], // player_id
                            c[1], // player_name
                            c[4], // team
                            c[6], // position
                            Integer.parseInt(c[7].trim()), // height_cm
                            Integer.parseInt(c[8].trim()), // weight_kg
                            c[9]                        // preferred_foot
                    ));
                } catch (NumberFormatException ignored) {
                    // skip row if height or weight is not a valid integer
                }
            }
        }
        return records;
    }
}
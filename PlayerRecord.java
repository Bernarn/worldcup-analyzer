/**
 * Simple data holder for one player-match row from the CSV.
 * Shared by all the question programs (a, b, c, d, e).
 */
public class PlayerRecord {
    String playerId;
    String playerName;
    String team;
    String position;
    int heightCm;
    int weightKg;
    String preferredFoot;

    public PlayerRecord(String playerId, String playerName, String team, String position,
                         int heightCm, int weightKg, String preferredFoot) {
        this.playerId = playerId;
        this.playerName = playerName;
        this.team = team;
        this.position = position;
        this.heightCm = heightCm;
        this.weightKg = weightKg;
        this.preferredFoot = preferredFoot;
    }
}
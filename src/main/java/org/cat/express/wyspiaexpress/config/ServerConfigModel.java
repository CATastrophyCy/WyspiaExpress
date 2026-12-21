package org.cat.express.wyspiaexpress.config;

import blue.endless.jankson.Comment;
import net.minecraft.util.Identifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@ConfigModel("ServerConfig")
public class ServerConfigModel {
    @Comment("Number of extra spectator voicechats, minimum 5")
    @ConfigRange(min = 5, max = 30)
    public int extraSpectatorsVoicechat = 5;

    @Comment("Whether to enable random start tp")
    public boolean enableRandomStartTp = true;

    @Comment("The starting positions to tp player to, must be inside the ready area")
    public List<String> randomStartTp = new ArrayList<>(List.of(
            "-1002.5, 2.0, -361.5, -90.0, 0.0"
    ));

    @Comment("Ready area position for Auto Join and the Ready Area option in the TP wheel")
    public TpTargetPosition readyTrainTp = new TpTargetPosition();

    @Comment("TP wheel locations. Format: \"Name\": \"x, y, z[, yaw[, pitch]][, namespace:dimension]\"")
    public Map<String, String> teleportLocations = new LinkedHashMap<>();

    @Comment("Creative operator TP wheel. Same format as teleportLocations")
    public Map<String, String> opTeleportLocations = new LinkedHashMap<>();

    public record TeleportLocation(double x, double y, double z, Float yaw, Float pitch, Identifier dimension) {
        public static TeleportLocation parse(String value) {
            String[] parts = value.strip().split("\\s*,\\s*", -1);
            int count = parts.length;
            Identifier dimension = null;
            if (count > 3 && parts[count - 1].contains(":")) {
                dimension = Identifier.tryParse(parts[--count]);
                if (dimension == null) throw new IllegalArgumentException("invalid dimension");
            }
            if (count < 3 || count > 5) throw new IllegalArgumentException("expected x, y, z with optional yaw, pitch and dimension");
            double x = coordinate(parts[0]);
            double y = coordinate(parts[1]);
            double z = coordinate(parts[2]);
            Float yaw = count >= 4 ? angle(parts[3]) : null;
            Float pitch = count == 5 ? angle(parts[4]) : null;
            return new TeleportLocation(x, y, z, yaw, pitch, dimension);
        }

        private static double coordinate(String part) {
            double value = Double.parseDouble(part);
            if (!Double.isFinite(value)) throw new IllegalArgumentException("coordinates must be finite");
            return value;
        }

        private static float angle(String part) {
            float value = Float.parseFloat(part);
            if (!Float.isFinite(value)) throw new IllegalArgumentException("rotation must be finite");
            return value;
        }
    }

    public static class TpTargetPosition {
        public double x, y, z;



        public float yaw, pitch;


        public TpTargetPosition() {}
        public TpTargetPosition(double x, double y, double z, float yaw, float pitch) {
            this.x = x; this.y = y; this.z = z; this.yaw = yaw; this.pitch = pitch;
        }
    }
}

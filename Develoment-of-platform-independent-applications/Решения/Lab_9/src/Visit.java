public record Visit(String visitId, String time, ZONE_TYPE zone) {
    public enum ZONE_TYPE {SPA, POOL}
}

public class ValveStats {
    private final String valveId;
    private final String sectorName;
    private boolean open;
    private int openMinutes;
    private int totalMinutes;
    private boolean violation;
    private boolean floodRisk;

    public ValveStats(String valveId, String sectorName) {
        this.valveId = valveId;
        this.sectorName = sectorName;
    }

    public String getValveId() { return valveId; }
    public String getSectorName() { return sectorName; }
    public boolean isOpen() { return open; }
    public void setOpen(boolean open) { this.open = open; }
    public int getOpenMinutes() { return openMinutes; }
    public void setOpenMinutes(int openMinutes) { this.openMinutes = openMinutes; }
    public int getTotalMinutes() { return totalMinutes; }
    public void addMinutes(int minutes) { this.totalMinutes += minutes; }
    public boolean hasViolation() { return violation; }
    public void setViolation(boolean violation) { this.violation = violation; }
    public boolean hasFloodRisk() { return floodRisk; }
    public void setFloodRisk(boolean floodRisk) { this.floodRisk = floodRisk; }
}
// ENUM: a fixed list of allowed choices. An order's status can only be WAITING, READY, COMPLETED or CANCELLED, nothing else
enum OrderStatus {
    WAITING("Waiting"),
    READY("Ready for pickup"),
    COMPLETED("Picked up"),
    CANCELLED("Cancelled");

    private final String label;

    OrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}


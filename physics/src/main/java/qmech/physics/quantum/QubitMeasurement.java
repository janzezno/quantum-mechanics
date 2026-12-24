package qmech.physics.quantum;

public record QubitMeasurement(int outcome, BlochVector state) {

    public QubitMeasurement {
        if (outcome != 0 && outcome != 1) {
            throw new IllegalArgumentException("A qubit measurement has outcome 0 or 1, not " + outcome);
        }
    }
}

package fr.kalariel.genssimulator.model;

public record Gen(double spawnRate, double deathRate, double mutationRate, double duplicationRate) {

    public Gen mutate() {
        double variance = 0.1;
        double newDeathRate = mutateValue(deathRate, variance);
        // Ensure death rate never goes below 0.001
        newDeathRate = Math.max(0.001, newDeathRate);

        return new Gen(
                0.0,
                newDeathRate,
                mutateValue(mutationRate, variance),
                mutateValue(duplicationRate, variance)
        );
    }

    private double mutateValue(double value, double variance) {
        double change = (Math.random() - 0.5) * 2 * variance;
        double newValue = value + change;
        return Math.max(0.001, Math.min(0.999, newValue));
    }

    @Override
    public String toString() {
        return String.format("Gen[spawn=%.5f, death=%.5f, mutation=%.5f, duplication=%.5f]",
                spawnRate, deathRate, mutationRate, duplicationRate);
    }
}
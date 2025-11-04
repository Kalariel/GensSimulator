package fr.kalariel;

import fr.kalariel.genssimulator.Compute;
import fr.kalariel.genssimulator.model.Gen;
import fr.kalariel.genssimulator.model.GeneFamily;
import fr.kalariel.genssimulator.Simulator;

import java.util.List;

public class Main {
    public static void main(String[] args) {
        System.out.println("=== Gens Simulator ===\n");

        Simulator simulator = new Simulator();
        Compute compute = new Compute();

        // Create original generation 0 gen with initial rates
        Gen originalGen = new Gen(0.01, 0.02, 0.05, 0.05);

        System.out.println("Original gen: " + originalGen);

        // Start with one family of the base gen (count = 1)
        simulator.addFamily(new GeneFamily(originalGen, 1, 0));

        // Run simulation
        List<GeneFamily> families = simulator.simulate(250, originalGen);

        // Calcul Stat
        compute.addFamilies(families);
        compute.generateStat();
    }
}
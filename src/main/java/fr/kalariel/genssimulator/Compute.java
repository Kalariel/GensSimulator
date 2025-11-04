package fr.kalariel.genssimulator;

import fr.kalariel.genssimulator.model.GeneFamily;
import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor
public class Compute {

    List<GeneFamily> families;

    public void addFamilies(List<GeneFamily> families) {
        this.families = families;
    }

    public void generateStat() {
        // Count mutations per family (count how many families have this family as parent)
        var mutationCount = new java.util.HashMap<Integer, Integer>();

        for (GeneFamily family : families) {
            int parentId = family.getParentFamilyId();
            mutationCount.put(parentId, mutationCount.getOrDefault(parentId, 0) + 1);
        }

        // Find family with most mutations
        int maxMutations = 0;
        int familyWithMostMutations = -1;

        for (var entry : mutationCount.entrySet()) {
            if (entry.getValue() > maxMutations) {
                maxMutations = entry.getValue();
                familyWithMostMutations = entry.getKey();
            }
        }

        // Display results
        System.out.println("\n=== Mutation Statistics ===");
        if (familyWithMostMutations != -1) {
            int finalFamilyWithMostMutations = familyWithMostMutations;
            GeneFamily mostProductive = families.stream()
                    .filter(f -> f.getFamilyId() == finalFamilyWithMostMutations)
                    .findFirst()
                    .orElse(null);

            System.out.printf("Family with most mutations: Family #%d%n", familyWithMostMutations);
            System.out.printf("Number of direct mutations: %d%n", maxMutations);
            if (mostProductive != null) {
                System.out.printf("Current population: %d%n", mostProductive.getCount());
                System.out.println("Characteristics: " + mostProductive.getPrototype());
            }
        } else {
            System.out.println("No mutations detected.");
        }
    }
}

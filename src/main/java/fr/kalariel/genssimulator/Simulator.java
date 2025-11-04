package fr.kalariel.genssimulator;

import fr.kalariel.genssimulator.model.Gen;
import fr.kalariel.genssimulator.model.GeneFamily;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.ThreadLocalRandom;

public class Simulator {

    private List<GeneFamily> families;
    private final Random random;
    private final int threadCount = 5;
    private final AtomicInteger mutationCount = new AtomicInteger(0);
    private final AtomicInteger mergeFamiliesCount = new AtomicInteger(0);
    private final long environmentCapacity = 1_000_000; // 1 million

    public Simulator() {
        this.families = new ArrayList<>();
        this.random = new Random();
    }

    public void addFamily(GeneFamily family) {
        families.add(family);
    }

    private record FamilyResult(
        GeneFamily originalFamily,
        long survivors,
        long duplicates,
        long mutations,
        long deaths
    ) {}

    private FamilyResult processFamily(GeneFamily family, boolean environmentSaturated) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Gen prototype = family.getPrototype();
        long count = family.getCount();

        long survivors = 0;
        long duplicates = 0;
        long mutations = 0;
        long deaths = 0;

        for (long i = 0; i < count; i++) {
            // Check death
            if (random.nextDouble() < prototype.deathRate()) {
                deaths++;
                continue;
            }

            // Gen survives
            survivors++;

            // Check duplication only if environment is not saturated
            if (!environmentSaturated && random.nextDouble() < prototype.duplicationRate()) {
                // Check mutation during duplication
                if (random.nextDouble() < prototype.mutationRate()) {
                    mutations++;
                } else {
                    duplicates++;
                }
            }
        }

        return new FamilyResult(family, survivors, duplicates, mutations, deaths);
    }

    public List<GeneFamily> simulate(int steps, Gen baseGen) {
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        GeneFamily baseFamily = families.getFirst();

        for (int step = 0; step < steps; step++) {
            long totalPop = getPopulationSize();
            boolean environmentSaturated = totalPop >= environmentCapacity;

            System.out.println("\n=== Step " + (step + 1) + " ===");
            System.out.println("Population size: " + totalPop);
            System.out.println("Number of families: " + families.size());
            if (environmentSaturated) {
                System.out.println("⚠️  ENVIRONMENT SATURATED - No growth possible!");
            }

            // Check for spontaneous generation only if environment not saturated
            if (!environmentSaturated && random.nextDouble() < baseGen.spawnRate()) {
                baseFamily.incrementCount(1);
            }

            // Process families in parallel
            List<Future<FamilyResult>> futures = new ArrayList<>();
            for (GeneFamily family : families) {
                if(family.getCount() > 0) {
                    Future<FamilyResult> future = executor.submit(() -> processFamily(family, environmentSaturated));
                    futures.add(future);
                }
            }

            // Collect results and create new family list

            for (Future<FamilyResult> future : futures) {
                try {
                    List<GeneFamily> mutatedFamilies = new ArrayList<>();
                    FamilyResult result = future.get();
                    Gen prototype = result.originalFamily.getPrototype();

                    GeneFamily geneFamily = result.originalFamily;
                    geneFamily.setCount(result.survivors);

                    // Add duplicates to same family
                    geneFamily.incrementCount(result.duplicates);

                    // Add mutations to new mutated family
                    if (result.mutations > 0) {
                        for (int i = 0; i < result.mutations; i++) {
                            Gen mutated = prototype.mutate();
                            GeneFamily mutatedFamily = new GeneFamily(mutated, 1, result.originalFamily.getFamilyId());
                            mutatedFamilies.add(mutatedFamily);
                            mutationCount.incrementAndGet();
                        }
                    }
                    families.addAll(mutatedFamilies);
                } catch (InterruptedException | ExecutionException e) {
                    e.printStackTrace();
                }
            }
            mergeFamilies(families);
        }

        executor.shutdown();
        try {
            executor.awaitTermination(1, TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        printStatistics();
        return families;
    }

    private void mergeFamilies(List<GeneFamily> families) {
        // Group families by their prototype Gen, keeping the first family encountered
        var familyMap = new java.util.HashMap<Gen, GeneFamily>();

        for (GeneFamily family : families) {
            Gen prototype = family.getPrototype();
            if (familyMap.containsKey(prototype)) {
                // Merge into existing family (keep original ID)
                GeneFamily existing = familyMap.get(prototype);
                existing.incrementCount(family.getCount());
                mergeFamiliesCount.incrementAndGet();
            } else {
                // First time seeing this genotype
                familyMap.put(prototype, family);
            }
        }

        // Replace families list with merged families
        families.clear();
        families.addAll(familyMap.values());

    }

    private void printStatistics() {
        long totalPop = getPopulationSize();

        System.out.println("\n=== Final Statistics ===");
        System.out.println("Final population size: " + totalPop);
        System.out.println("Number of families: " + families.size());

        System.out.println("\n--- Family Details ---");
        families.stream()
                .sorted((f1, f2) -> Long.compare(f2.getCount(), f1.getCount()))
                .limit(20)
                .forEach(family -> {
                    Gen gen = family.getPrototype();
                    System.out.printf("Family #%d (count: %d):%n",
                            family.getFamilyId(), family.getCount());
                    System.out.printf("  spawn=%.4f, death=%.4f, mutation=%.4f, duplication=%.4f%n",
                            gen.spawnRate(), gen.deathRate(), gen.mutationRate(), gen.duplicationRate());
                });

        System.out.println("Mutations totales: " + mutationCount.get());
        System.out.println("Merged Families: " + mergeFamiliesCount.get());
        if (families.size() > 20) {
            System.out.printf("\n... and %d more families%n", families.size() - 20);
        }
    }

    public long getPopulationSize() {
        return families.stream().mapToLong(GeneFamily::getCount).sum();
    }
}
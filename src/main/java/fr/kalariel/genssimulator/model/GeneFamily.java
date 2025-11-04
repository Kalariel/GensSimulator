package fr.kalariel.genssimulator.model;

import lombok.Getter;
import java.util.concurrent.atomic.AtomicInteger;

@Getter
public class GeneFamily {

    private final Gen prototype;
    private long count;
    private final int familyId;
    private static final AtomicInteger nextFamilyId = new AtomicInteger(0);
    private final int parentFamilyId;

    public GeneFamily(Gen prototype, long count, int parentFamilyId) {
        this.prototype = prototype;
        this.count = count;
        this.familyId = nextFamilyId.getAndIncrement();
        this.parentFamilyId = parentFamilyId;
    }

    public void setCount(long count) {
        this.count = count;
    }

    public void incrementCount(long amount) {
        this.count += amount;
    }

    @Override
    public String toString() {
        return String.format("Family#%d [count=%d, %s]", familyId, count, prototype);
    }
}
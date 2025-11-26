/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.hosts;

import org.amethyst.allocationpolicies.ComputingMode;

/**
 * The class implements the {@link HostMultiVariant} state entry with the collected historical information
 * 
 * @author Mattia Tibaldi
 */
public record HostMultiVariantHistoryEntry(
    double time, 
    double allocatedMips, 
    double requestedMips, 
    boolean active,
    double powerDemand,
    ComputingMode computingMode) {

    /**
     * @return the time the data in this history entry is related to.
     */
    public double time() {
        return time;
    }

    /**
     * @return the total MIPS allocated from all PEs of the Host, to running VMs, at the recorded time.
     */
    public double allocatedMips() {
        return allocatedMips;
    }

    /**
     * @return the total MIPS requested by running VMs to all PEs of the Host at the recorded time.
     */
    public double requestedMips() {
        return requestedMips;
    }

    /**
     * @return the percentage (in scale from 0 to 1) of allocated MIPS from the total requested.
     */
    public double percentUsage() {
        return requestedMips > 0 ? allocatedMips / requestedMips : 0;
    }

    /**
     * Checks if the Host is/was active at the recorded time.
     *
     * @return true if active, false otherwise
     */
    public boolean active() {
        return active;
    }

    /**
     * @return the host power demand in watt
     */
    public double powerDemand() {
        return powerDemand;
    }

    /**
     * @return the host computing mode
     */
    public ComputingMode computingMode() {
        return computingMode;
    }

    /**
     * @return the entry as a csv line
     */
    public String[] csvLine() {
        return new String[]{
            String.valueOf(time), 
            String.valueOf(requestedMips()),
            String.valueOf(allocatedMips()),
            String.valueOf(percentUsage() * 100),
            String.valueOf(active()),
            String.valueOf(powerDemand()),
            computingMode().name()
        };
    }

    /**
     * @return the entry as a string
     */
    @Override
    public String toString() {
        final var msg = "Time: %6.1f | Requested: %10.0f MIPS | Allocated: %10.0f MIPS | Used: %3.0f%% | Host Active: %s | Power %10.0f | Mode %d%n";
        return msg.formatted(time, requestedMips, allocatedMips, percentUsage() * 100, active, powerDemand, computingMode);
    }
}
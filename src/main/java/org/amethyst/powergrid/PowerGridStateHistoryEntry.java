/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.powergrid;

import java.util.Map;

import org.amethyst.electricalpolicies.ElectricalSolution;
import org.amethyst.electricalpolicies.PowerDestination;

/**
 * The class implements the {@link PowerGrid} state entry with the collected historical information
 * 
 * @author Mattia Tibaldi
 */
public record PowerGridStateHistoryEntry(double time, double powerDemand, Map<PowerDestination, Double> powerSolution, double powerInStorage) {

    /**
     * @return the time the data in this history entry is related to.
     */
    public double time() {
        return time;
    }

    /**
     * @return the power demand in Watt.
     */
    public double powerDemand() {
        return powerDemand;
    }

    /**
     * @return the {@link PowerDestination#GREEN_LINE} of the {@link ElectricalSolution}
     */
    public double powerSolutionGreen() {
        if(powerSolution.containsKey(PowerDestination.GREEN_LINE)) {
            return powerSolution.get(PowerDestination.GREEN_LINE);
        }
        return 0.0;
    }

    /**
     * @return the {@link PowerDestination#FOSSIL_LINE} of the {@link ElectricalSolution}
     */
    public double powerSolutionFossil() {
        if(powerSolution.containsKey(PowerDestination.FOSSIL_LINE)) {
            return powerSolution.get(PowerDestination.FOSSIL_LINE);
        }
        return 0.0;
    }

    /**
     * @return the {@link PowerDestination#MIXED_LINE} of the {@link ElectricalSolution}
     */
    public double powerSolutionMixed() {
        if(powerSolution.containsKey(PowerDestination.MIXED_LINE)) {
            return powerSolution.get(PowerDestination.MIXED_LINE);
        }
        return 0.0;
    }

    /**
     * @return the {@link PowerDestination#STORAGE_INPUT_LINE} of the {@link ElectricalSolution}
     */
    public double powerSolutionStorageInput() {
        if(powerSolution.containsKey(PowerDestination.STORAGE_INPUT_LINE)) {
            return powerSolution.get(PowerDestination.STORAGE_INPUT_LINE);
        }
        return 0.0;
    }

    /**
     * @return the {@link PowerDestination#STORAGE_OUTPUT_LINE} of the {@link ElectricalSolution}
     */
    public double powerSolutionStorageOutput() {
        if(powerSolution.containsKey(PowerDestination.STORAGE_OUTPUT_LINE)) {
            return powerSolution.get(PowerDestination.STORAGE_OUTPUT_LINE);
        }
        return 0.0;
    }

    /**
     * @return the {@link PowerDestination#FREE} of the {@link ElectricalSolution}
     */
    public double powerSolutionFree() {
        if(powerSolution.containsKey(PowerDestination.FREE)) {
            return powerSolution.get(PowerDestination.FREE);
        }
        return 0.0;
    }

    /**
     * @return the power in storage in Wh
     */
    public double powerInStorage() {
        return powerInStorage;
    }

    /**
     * @return the {@link PowerGridStateHistoryEntry} as a csv line
     */
    public String[] csvLine() {
        return new String[]{
            String.valueOf(time), 
            String.valueOf(powerDemand()),
            String.valueOf(powerSolutionGreen()),
            String.valueOf(powerSolutionFossil()),
            String.valueOf(powerSolutionMixed()),
            String.valueOf(powerSolutionStorageInput()),
            String.valueOf(powerSolutionStorageOutput()),
            String.valueOf(powerSolutionFree()),
            String.valueOf(powerInStorage())
        };
    }


    /**
     * @return  the {@link PowerGridStateHistoryEntry} as a string
     */
    @Override
    public String toString() {
        final var msg = "Time: %6.1f | Demand: %10.0f WATT | Green: %10.0f WATT | Fossil: %10.0f WATT | Mixed: %10.0f WATT | Storage: %10.0f WATT | Free: %10.0f WATT%n";
        return msg.formatted(time, powerDemand(), powerSolutionGreen(), powerSolutionFossil(), powerSolutionMixed(), powerSolutionStorageOutput(), powerSolutionFree());
    }
}
/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.electricalpolicies;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Implements the electrical policy fixed green and storages. It first tries to satisfy the power request with GREEN power 
 * for a specific maximum, then fills the remainder with STORAGE power. 
 * The unused power is stored (only if the power grid has an electrical storage system capable of storing 
 * the total power; otherwise, it is given as FREE power).
 * 
 * @author Mattia Tibaldi
 */
public class ElectricalPolicyGridRelief extends ElectricalPolicyAbstract {

    /**
     * The admissible max green 
     */
    private double maxGreen;

    /**
     * Default constructor for the {@link ElectricalPolicyFixedgreen}
     * 
     * @param maxGreen the max admissible green 
     */
    public ElectricalPolicyGridRelief(final double maxGreen) {
        setMaxGreen(maxGreen);
    }

    /**
     * Set the max admissible green 
     * 
     * @param maxGreen max admissible green to set
     */
    public void setMaxGreen(final double maxGreen) {
        this.maxGreen = maxGreen;
    }

    /**
     * {@inheritDoc}
     * 
     * Return a {@link ElectricalSolution} with only GREEN and STORAGE power destination. First it tries
     * to satisfy the power demand with the GREEN power for a max specified {@link #maxGreen} then 
     * fill the rest with GREEN power if available. The unused power is in STORAGE.  
     */
    @Override
    public ElectricalSolution getPowerSolution(double powerDemand, final double time) {
        ElectricalSolution solution = new ElectricalSolution();

        Set<PowerDestination> admissibleDestinations = new HashSet<PowerDestination>(
            Arrays.asList(
                PowerDestination.GREEN_LINE
            )
        );

        ElectricalSolution maxAvailablePower = computeMaxAvailablePowerWithoutStorage(admissibleDestinations);

        double currentPowerDemand = powerDemand;
        double freeEnergy = 0.0;

        if(maxAvailablePower.containsKey(PowerDestination.GREEN_LINE)) {
            double maxAvailable = maxAvailablePower.get(PowerDestination.GREEN_LINE);
            double fixedGreen = maxGreen > maxAvailable ? maxAvailable : maxGreen;
            if(fixedGreen >= currentPowerDemand) {
                solution.put(PowerDestination.GREEN_LINE, currentPowerDemand);
                freeEnergy += fixedGreen - currentPowerDemand;
                currentPowerDemand = 0.0;
            } else {
                solution.put(PowerDestination.GREEN_LINE, fixedGreen);
                currentPowerDemand -= fixedGreen;
            }
            maxAvailablePower.put(PowerDestination.GREEN_LINE, 0.0);
        }

        freeEnergy += computePowerSolutionForPowerType(solution, maxAvailablePower, currentPowerDemand);

        if(freeEnergy > 0.0) {
            solution.put(PowerDestination.STORAGE_INPUT_LINE, freeEnergy);
        }

        return solution;
    }

    
    /**
     * {@inheritDoc}
     */
    @Override
    public ElectricalSolution getMaxAvailablePowerSolution(final double time) {
        Set<PowerDestination> admissibleDestinations = new HashSet<PowerDestination>(
            Arrays.asList(
                PowerDestination.GREEN_LINE
            )
        );

        ElectricalSolution maxAvailablePower = computeMaxAvailablePower(admissibleDestinations);

        if(maxAvailablePower.containsKey(PowerDestination.GREEN_LINE)) {
            double maxAvailable = maxAvailablePower.get(PowerDestination.GREEN_LINE);
            double fixedGreen = maxGreen > maxAvailable ? maxAvailable : maxGreen;
            maxAvailablePower.put(PowerDestination.GREEN_LINE, fixedGreen);
        }

        return maxAvailablePower;
    }
    
}

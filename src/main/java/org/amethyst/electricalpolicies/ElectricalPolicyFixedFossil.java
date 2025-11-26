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
 * Implements the electrical policy fixed fossil. It first tries to satisfy the power request with FOSSIL power 
 * for a specific maximum, then fills the remainder with GREEN power. 
 * The unused power is stored (only if the power grid has an electrical storage system capable of storing 
 * the total power; otherwise, it is given as FREE power).
 * 
 * @author Mattia Tibaldi
 */
public class ElectricalPolicyFixedFossil extends ElectricalPolicyAbstract{

    /**
     * The admissible max fossil 
     */
    private double maxFossil;

    /**
     * Default constructor for the {@link ElectricalPolicyFixedFossil}
     * 
     * @param maxFossil the max admissible fossil
     */
    public ElectricalPolicyFixedFossil(final double maxFossil) {
        setMaxFossil(maxFossil);
    }

    /**
     * Set the max admissible fossil 
     * 
     * @param maxFossil max admissible fossil to set
     */
    public void setMaxFossil(final double maxFossil) {
        this.maxFossil = maxFossil;
    }

    /**
     * {@inheritDoc}
     * 
     * Return a {@link ElectricalSolution} with only GREEN, FOSSIL, STORAGE power destination. First it tries
     * to satisfy the power demand with the FOSSIL power for a max specified {@link #maxFossil} then 
     * fill the rest with GREEN power if available. The unused power is in STORAGE.  
     */
    @Override
    public ElectricalSolution getPowerSolution(double powerDemand, final double time) {
        ElectricalSolution solution = new ElectricalSolution();

        Set<PowerDestination> admissibleDestinations = new HashSet<PowerDestination>(
            Arrays.asList(
                PowerDestination.GREEN_LINE,
                PowerDestination.FOSSIL_LINE
            )
        );

        ElectricalSolution maxAvailablePower = computeMaxAvailablePowerWithoutStorage(admissibleDestinations);

        double currentPowerDemand = powerDemand;
        double freeEnergy = 0.0;

        if(maxAvailablePower.containsKey(PowerDestination.FOSSIL_LINE)) {
            double maxAvailable = maxAvailablePower.get(PowerDestination.FOSSIL_LINE);
            double fixedFossil = maxFossil > maxAvailable ? maxAvailable : maxFossil;
            if(fixedFossil >= currentPowerDemand) {
                solution.put(PowerDestination.FOSSIL_LINE, currentPowerDemand);
                freeEnergy += fixedFossil - currentPowerDemand;
                currentPowerDemand = 0.0;
            } else {
                solution.put(PowerDestination.FOSSIL_LINE, fixedFossil);
                currentPowerDemand -= fixedFossil;
            }
            maxAvailablePower.put(PowerDestination.FOSSIL_LINE, 0.0);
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
                PowerDestination.GREEN_LINE,
                PowerDestination.FOSSIL_LINE
            )
        );

        ElectricalSolution maxAvailablePower = computeMaxAvailablePower(admissibleDestinations);

        if(maxAvailablePower.containsKey(PowerDestination.FOSSIL_LINE)) {
            double maxAvailable = maxAvailablePower.get(PowerDestination.FOSSIL_LINE);
            double fixedFossil = maxFossil > maxAvailable ? maxAvailable : maxFossil;
            maxAvailablePower.put(PowerDestination.FOSSIL_LINE, fixedFossil);
        }

        return maxAvailablePower;
    }
    
}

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
 * Implements the electrical policy max green. It first tries to satisfy the power request with GREEN power, 
 * then fills the remainder with FOSSIL power. The unused power is stored (only if the power grid has an 
 * electrical storage system capable of storing the total power; otherwise, it is given as FREE power).
 * 
 * @author Mattia Tibaldi
 */
public class ElectricalPolicyMaxGreen extends ElectricalPolicyAbstract{

    /**
     * {@inheritDoc}
     * 
     * Return a {@link ElectricalSolution} with only GREEN, FOSSIL, STORAGE power destination. First it tries
     * to satisfy the power demand with the GREEN power if available then fill the rest with FOSSIL power. 
     * The unused power is in STORAGE.  
     */
    @Override
    public ElectricalSolution getPowerSolution(final double powerDemand, final double time) {
        ElectricalSolution solution = new ElectricalSolution();

        Set<PowerDestination> admissibleDestinations = new HashSet<PowerDestination>(
            Arrays.asList(
                PowerDestination.GREEN_LINE,
                PowerDestination.MIXED_LINE,
                PowerDestination.FOSSIL_LINE
            )
        );
        ElectricalSolution maxAvailablePower = computeMaxAvailablePowerWithoutStorage(admissibleDestinations);

        double freeEnergy = computePowerSolutionForPowerType(solution, maxAvailablePower, powerDemand);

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
                PowerDestination.MIXED_LINE,
                PowerDestination.FOSSIL_LINE
            )
        );
        return computeMaxAvailablePower(admissibleDestinations);
    }

}

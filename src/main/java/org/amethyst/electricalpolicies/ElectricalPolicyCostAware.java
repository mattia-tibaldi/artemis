/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.electricalpolicies;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Let's assume we have a variable hourly cost throughout the day according to existing policies, for example, 
 * using green energy in the highest bands, while using the lowest-cost phases to recharge the battery, thus 
 * supplying power to the servers with fossil fuels. The drawback is that the correlation is usually 
 * day -> high price, which is also the phase in which the most renewables are available (at least like solar panels).
 * 
 * 
 * @author Mattia Tibaldi
 */
public class ElectricalPolicyCostAware extends ElectricalPolicyAbstract{

    /**
     * The list of decision policy (PowerDestination and utilization percentage) per hour. The policy uses this information
     * to define each hour the amout of power available from the power grid.
     */
    final List<Map<PowerDestination, Double>> powerPercentages;

    /**
     * The main policy constructor for {@link ElectricalPolicyCostAware}. It implements a cost-aware policy based on the time.
     * 
     * @param powerPercentages a list of decision policy (PowerDestination and utilization percentage) per hour
     * @throws IllegalArgumentException If the list is not well defined
     */
    public ElectricalPolicyCostAware(
        final List<Map<PowerDestination, Double>> powerPercentages
    ) throws IllegalArgumentException {
        this.powerPercentages = powerPercentages;
        checkPolicyConsistency();
    }

    /**
     * {@inheritDoc}
     * 
     * Return a {@link ElectricalSolution} with only GREEN, FOSSIL, STORAGE power destination. First it tries
     * to satisfy the power demand with the FOSSIL power for a max specified {@link #fossilPercentage} then 
     * fill the rest with GREEN power if available. The unused power is in STORAGE.  
     */
    @Override
    public ElectricalSolution getPowerSolution(double powerDemand, final double time) {
        ElectricalSolution solution = new ElectricalSolution();

        final int hour = ((int) Math.round((time) / 3600));

        Map<PowerDestination, Double> rule = this.powerPercentages.get(hour % this.powerPercentages.size());

        Set<PowerDestination> admissibleDestinations = rule.keySet();

        ElectricalSolution maxAvailablePower = computeMaxAvailablePowerWithoutStorage(admissibleDestinations);

        double currentPowerDemand = powerDemand;
        double freeEnergy = 0.0;

        for(PowerDestination dest : rule.keySet()) {
            double percentage = rule.get(dest);
            double maxAvailable = maxAvailablePower.get(dest) * percentage;
            if(maxAvailable >= currentPowerDemand) {
                solution.put(dest, currentPowerDemand);
                freeEnergy += maxAvailable - currentPowerDemand;
                currentPowerDemand = 0.0;
            } else {
                solution.put(dest, maxAvailable);
                currentPowerDemand -= maxAvailable;
            }
            maxAvailablePower.put(dest, 0.0);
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
        final int hour = ((int) Math.round((time) / 3600));

        Map<PowerDestination, Double> rule = this.powerPercentages.get(hour % this.powerPercentages.size());

        Set<PowerDestination> admissibleDestinations = rule.keySet();

        ElectricalSolution maxAvailablePower = computeMaxAvailablePower(admissibleDestinations);

        for(PowerDestination dest : rule.keySet()) {
            double percentage = rule.get(dest);
            double maxAvailable = maxAvailablePower.get(dest) * percentage;
            maxAvailablePower.put(dest, maxAvailable);
        }

        return maxAvailablePower;
    }
    
    /**
     * Check if the setted policy is applicable
     * 
     * 
     * @return true if the policy is well defined
     * @throws IllegalArgumentException id the policy has some percentage not in the range 0 - 1.
     */
    private boolean checkPolicyConsistency() throws IllegalArgumentException {

        if(this.powerPercentages.size() == 0) {
            throw new IllegalArgumentException("Missing power hour percentage definition.");
        }

        for(final Map<PowerDestination, Double> rule : this.powerPercentages) {
            for(double val : rule.values()) {
                if(val < 0 || val > 1.0) {
                    throw new IllegalArgumentException("The power hour percentage must be a positive number less or equal to 1.0.");
                }
            }
        }

        return true;
    }

}

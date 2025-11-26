/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.electricalpolicies;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

import org.amethyst.electricalsystem.ElectricalProducer;
import org.amethyst.electricalsystem.ElectricalStorage;
import org.amethyst.electricalsystem.ElectricalSystem;
import org.amethyst.electricalsystem.ElectricalSystemType;

/**
 * An abstract class for implementig custom electrical policy. Each electrical policy must ovveride the
 * {@link #getPowerSolution(double)} method and defines the admissible {@link PowerDestination}.
 * 
 * @see PowerDestination
 * @author Mattia Tibaldi
 */
public abstract class ElectricalPolicyAbstract implements ElectricalPolicy {

    /**
     * The set of electrical system in the power grid
     */
    private Set<ElectricalSystem> electricalSystems;

    /**
     * {@inheritDoc}
     */
    @Override
    public void setElectricalSystems(Set<ElectricalSystem> electricalSystems) {
        this.electricalSystems = electricalSystems;
    }

    /**
     * {@inheritDoc}
     * 
     * Return a {@link ElectricalSolution} with only GREEN and FOSSIL power destination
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

        computePowerSolutionForPowerType(solution, maxAvailablePower, powerDemand);

        return solution;
    }

    /**
     * Compute the max available power for a specific set of admissible power destination without considering
     * the {@link ElectricalStorage}
     * 
     * @param admissibleDestinations the set of admissible power destination
     * @return a {@link ElectricalSolution} with the max available power for each destination
     */
    protected ElectricalSolution computeMaxAvailablePowerWithoutStorage(final Set<PowerDestination> admissibleDestinations) {
        ElectricalSolution maxAvailablePower = new ElectricalSolution();

        for (ElectricalSystem eSystem : this.electricalSystems) {
            PowerDestination destination = eSystem.getPowerDestination();
            if(eSystem instanceof ElectricalProducer 
            && eSystem.getElectricalSystemType() != ElectricalSystemType.STORAGE
            && admissibleDestinations.contains(destination)) {
                ElectricalProducer producer = ((ElectricalProducer) eSystem);
                if(maxAvailablePower.containsKey(destination)) {
                    double currentPower = maxAvailablePower.get(destination);
                    maxAvailablePower.put(destination, currentPower + producer.getPowerMesure());
                } else {
                    maxAvailablePower.put(destination, producer.getPowerMesure());
                }
            }
        }
        return maxAvailablePower;
    }

    /**
     * Compute the max available power for a specific set of admissible power destination
     * 
     * @param admissibleDestinations the set of admissible power destination
     * @return a {@link ElectricalSolution} with the max available power for each destination
     */
    protected ElectricalSolution computeMaxAvailablePower(final Set<PowerDestination> admissibleDestinations) {
        ElectricalSolution maxAvailablePower = new ElectricalSolution();

        for (ElectricalSystem eSystem : this.electricalSystems) {
            PowerDestination destination = eSystem.getPowerDestination();
            if(eSystem instanceof ElectricalProducer 
            && admissibleDestinations.contains(destination)) {
                ElectricalProducer producer = ((ElectricalProducer) eSystem);
                if(maxAvailablePower.containsKey(destination)) {
                    double currentPower = maxAvailablePower.get(destination);
                    maxAvailablePower.put(destination, currentPower + producer.getPowerMesure());
                } else {
                    maxAvailablePower.put(destination, producer.getPowerMesure());
                }
            }
        }
        return maxAvailablePower;
    }

    /**
     * Compute the {@link ElectricalSolution} for a specific set of admissible {@link PowerDestination} and
     * return the not used power as FREE power.
     * 
     * @param solution where store the electrical solution
     * @param maxAvailable the max available power for each admissible power destination
     * @param powerDemand the data center power demand
     * @return the FREE power (power available but not used)
     */
    protected double computePowerSolutionForPowerType(
        ElectricalSolution solution, 
        ElectricalSolution maxAvailable, 
        double powerDemand) {

        double freePower = 0.0;
        double currentDemand = powerDemand;

        TreeSet<PowerDestination> powerDestinations = new TreeSet<>(maxAvailable.keySet());

        for(PowerDestination destination : powerDestinations) {
            double maxAvailablePower = maxAvailable.get(destination);
            double valueToSet = 0.0;
            if(maxAvailablePower >= currentDemand) {
                valueToSet = currentDemand;
                freePower += maxAvailablePower - currentDemand;
                currentDemand = 0.0; 
            } else {
                valueToSet = maxAvailablePower;
                currentDemand -= maxAvailablePower;
            }
            if(solution.containsKey(destination)) {
                double storedDemand = solution.get(destination);
                solution.put(destination, storedDemand + valueToSet);
            } else {
                solution.put(destination, valueToSet);
            }
        }

        double free_from_storage = 0.0;

        for (ElectricalSystem eSystem : this.electricalSystems) {
            PowerDestination type = eSystem.getPowerDestination();
            if(eSystem.getElectricalSystemType() == ElectricalSystemType.STORAGE
            && maxAvailable.keySet().contains(type)) {
                double power = 0.0;
                ElectricalProducer producer = ((ElectricalProducer) eSystem);
                if(currentDemand > 0.0 ) {
                    power = producer.getPower(currentDemand);
                    currentDemand = currentDemand - power;
                    if(solution.containsKey(PowerDestination.STORAGE_OUTPUT_LINE)) {
                        double solPower = solution.get(PowerDestination.STORAGE_OUTPUT_LINE);
                        solution.put(PowerDestination.STORAGE_OUTPUT_LINE, solPower + power);
                    } else {
                        solution.put(PowerDestination.STORAGE_OUTPUT_LINE, power);
                    }
                }
                double tmp_free = producer.getPowerMesure() - power;
                if(tmp_free >= 0) {
                    free_from_storage += tmp_free;
                }
            }
        }

        if(solution.containsKey(PowerDestination.STORAGE_FREE)) {
            double solPower = solution.get(PowerDestination.STORAGE_FREE);
            solution.put(PowerDestination.STORAGE_FREE, solPower + free_from_storage);
        } else {
            solution.put(PowerDestination.STORAGE_FREE, free_from_storage);
        }

        return freePower;
    }
    
}

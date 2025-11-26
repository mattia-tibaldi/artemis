/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.electricalpolicies;

import java.util.Set;
import org.amethyst.electricalsystem.*;
import org.amethyst.powergrid.PowerGrid;


/**
 * An interface to be implemented by each class that represents an electrical policy.
 * 
 * An electrical policy return a {@link ElectricalSolution} in the format:
 * Map<PowerDestination, Double> where it sets the amount of power for each {@link PowerDestination}.
 * 
 * The available power derives from the electrical systems composing the {@link PowerGrid}
 * 
 * @see PowerDestination
 * @see ElectricalSystem
 * @see ElectricalSolution
 * @author Mattia Tibaldi
 */
public interface ElectricalPolicy {

    /**
     * A property that implements the Null Object Design Pattern for {@link ElectricalPolicy}
     * objects.
     */
    ElectricalPolicy NULL = new ElectricalPolicyNull();

    /**
     * Set the available electrical systems in the electrical policy. From the
     * electrical system, the electrical policy gets the available power.
     * 
     * @see ElectricalSystem
     * 
     * @param electricalSystems the electrical system allocated in the power grid
     */
    void setElectricalSystems(final Set<ElectricalSystem> electricalSystems);
    
    /**
     * Return the {@link ElectricalSolution} for a specific power demand. The {@link ElectricalSolution} 
     * is a map with keys {@link PowerDestination} and double values.
     * 
     * @see PowerDestination
     * @see ElectricalSolution
     * 
     * @param powerDemand the amout of power needed from the data center
     * @return the {@link ElectricalSolution}
     */
    ElectricalSolution getPowerSolution(final double powerDemand, final double time);

    /**
     * @return the max available power in the power grid
     */
    ElectricalSolution getMaxAvailablePowerSolution(final double time);
}

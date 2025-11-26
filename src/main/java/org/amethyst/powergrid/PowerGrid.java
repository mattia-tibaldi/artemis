/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.powergrid;

import java.util.List;

import org.amethyst.electricalpolicies.ElectricalPolicy;
import org.amethyst.electricalpolicies.ElectricalSolution;
import org.amethyst.electricalsystem.ElectricalSystem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * An interface to be implemented by each class that represents a power grid.
 * 
 * @author Mattia Tibaldi
 */
public interface PowerGrid {

    Logger LOGGER = LoggerFactory.getLogger(PowerGrid.class.getName());

    /**
     * A property that implements the Null Object Design Pattern for {@link PowerGrid}
     * objects.
     */
    PowerGrid NULL = new PowerGridNull();

    /**
     * Compute the {@link ElectricalSolution} based on the power grid configuration and the
     * {@link ElectricalPolicy}
     * 
     * @param powerDemand the required power to run the datacenter
     * @return a {@link ElectricalSolution}
     *      
     */
    ElectricalSolution getPower(final double powerDemand);

    /**
     * Add an {@link ElectricalSystem} to the power grid
     * 
     * @see ElectricalSystem
     * 
     * @param system the {@link ElectricalSystem} to add
     */
    void addElectricalSystem(final ElectricalSystem system);

    /**
     * Set the {@link ElectricalPolicy} for the power grid
     * 
     * @param policy the {@link ElectricalPolicy} to set 
     */
    void setElectricalPolicy(final ElectricalPolicy policy);

    /**
     * Returns the state history of the power grid with all the information
     * about historical power request and electrical solution
     * 
     * @return the state history
     */
    List<PowerGridStateHistoryEntry> getStateHistory();

    /**
     * @return the max available power in the power grid
     */
    double getMaxAvailablePower();

    /**
     * @return the evarage power demand from historical data
     */
    double getAvgPowerDemand();
    
}

/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.powergrid;

import java.util.ArrayList;
import java.util.List;

import org.amethyst.electricalpolicies.ElectricalPolicy;
import org.amethyst.electricalpolicies.ElectricalSolution;
import org.amethyst.electricalsystem.ElectricalSystem;

/**
 * A class that implements the Null Object Design Pattern for the {@link PowerGridNull} class.
 *
 * @author Mattia Tibaldi
 * @see PowerGridNull#NULL
 */
public class PowerGridNull implements PowerGrid{

    /**
     * {@inheritDoc}
     */
    @Override
    public ElectricalSolution getPower(double powerDemand) {
        return new ElectricalSolution();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void addElectricalSystem(ElectricalSystem system) {
        
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setElectricalPolicy(ElectricalPolicy policy) {

    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<PowerGridStateHistoryEntry> getStateHistory() {
        return new ArrayList<PowerGridStateHistoryEntry>();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public double getAvgPowerDemand() {
        return 0.0;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public double getMaxAvailablePower() {
        return 0.0;
    }
    
}

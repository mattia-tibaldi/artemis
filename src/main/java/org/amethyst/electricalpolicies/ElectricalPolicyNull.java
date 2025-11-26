/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.electricalpolicies;

import java.util.Set;
import org.amethyst.electricalsystem.ElectricalSystem;

/**
 * A class that implements the Null Object Design Pattern for the {@link ElctricalPolicy} class.
 *
 * @author Mattia Tibaldi
 * @see ElctricalPolicy#NULL
 */
public class ElectricalPolicyNull implements ElectricalPolicy{
    
    /**
     * {@inheritDoc}
     */
    @Override
    public void setElectricalSystems(Set<ElectricalSystem> electricalSystems) {
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ElectricalSolution getPowerSolution(double powerDemand, final double time) {
        return new ElectricalSolution();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ElectricalSolution getMaxAvailablePowerSolution(final double time) {
        return new ElectricalSolution();
    }
    
}

/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.electricalsystem;

import org.amethyst.electricalpolicies.PowerDestination;

/**
 * An abstract class to be implemented by each class that represents an electrical system.
 * 
 * @author Mattia Tibaldi
 */
public abstract class ElectricalSystem {

    /**
     *  The power type of the electrical system
     * 
     * @see PowerDestination
     */
    protected final PowerDestination powerType;

    /**
     * The electrical system type
     * 
     * @see ElectricalSystemType
     */
    protected final ElectricalSystemType electricalSystemType;

    /**
     * Default constructor for the electrical system.
     * 
     * @param electricalSystemType The electrical system type
     * @param powerType the power produced/consumed
     */
    public ElectricalSystem(final ElectricalSystemType electricalSystemType, final PowerDestination powerType) {
        this.electricalSystemType = electricalSystemType;
        this.powerType = powerType;
    }

    /**
     * Return the power destination of the electrical system
     * 
     * @return the {@link PowerDestination}
     */
    public PowerDestination getPowerDestination() {
        return this.powerType;
    }
    
    /**
     * Return the electrical system type
     * 
     * @see ElectricalSystemType
     * 
     * @return the {@link ElectricalSystemType}
     */
    public ElectricalSystemType getElectricalSystemType() {
        return this.electricalSystemType;
    }

    /**
     * Abstract method to update the power model of the electrical system
     * during the simulation
     * 
     * @param time current simulation time
     */
    public abstract void updateState(final double time);

}

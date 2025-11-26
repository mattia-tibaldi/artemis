/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.electricalsystem;

import org.amethyst.electricalpolicies.PowerDestination;

/**
 * Implement a thermal plant model as a constant FOSSIL production.
 * 
 * @see ElectricalProducer
 * 
 * @author Mattia Tibaldi
 */
public class ElectricalThermalPlant extends ElectricalSystem implements ElectricalProducer {

    /**
     * Power plant power production
     */
    private final double powerProduction;

    /**
     * Default constructor for the electrical thermal plant.
     * 
     * @param powerProduction the power produced by the thermal plant
     */
    public ElectricalThermalPlant(final double powerProduction) {
        super(ElectricalSystemType.THERMAL, PowerDestination.FOSSIL_LINE);
        this.powerProduction = powerProduction;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public double getPower(final double powerDemand) {
        return this.powerProduction > powerDemand ? powerDemand : this.powerProduction;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public double getPowerMesure() {
        return this.powerProduction;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void updateState(double time) {
        
    }
    
}

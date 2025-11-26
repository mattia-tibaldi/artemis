/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.electricalsystem;

/**
 * An interface to be implemented by each class that represents an electrical producer.
 * 
 * @author Mattia Tibaldi
 */
public interface ElectricalProducer {
    
    /**
     * Return the power produced from the electrical producer and use it.
     * 
     * @return the power produced
     */
    double getPower(final double powerDemand);

    /**
     * Return the power produced from the electrical producer without use it.
     * 
     * @return the power produced
     */
    double getPowerMesure();

}

/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.electricalsystem;
import org.amethyst.electricalpolicies.PowerDestination;

/**
 * An interface to be implemented by each class that represents an electrical consumer.
 * 
 * @author Mattia Tibaldi
 */
public interface ElectricalConsumer {

    /**
     * Return true if it is possible to postpone the power demand of the electrical consumer.
     * This is typical of somethig that can be switched off for a period.
     * 
     * @return if the power demand of the electrical consumer can be postpone
     */
    boolean isPostponable();
    
    /**
     * Return the power demand of the electrical consumer
     * 
     * @return the power demand 
     */
    double getPowerDemand();

    /**
     * Give a specific power to the electrical consumer
     * 
     * @param powerAmount amout of power to set
     * @param powerType the power type
     */
    void givePower(final double powerAmount, final PowerDestination powerType);

}

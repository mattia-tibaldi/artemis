/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.electricalpolicies;

import java.util.HashMap;

/**
 * An electrical solution is a map of keys {@link PowerDestination} and double values
 * representing the power set for the specific power destination.
 * 
 * @see PowerDestination for the available destination
 * 
 * @author Mattia Tibaldi
 */
public class ElectricalSolution extends HashMap<PowerDestination, Double> {
    
    /**
     * Default constructor for the electrical solution
     */
    public ElectricalSolution() {
        super();
    }

    /**
     * Constructor for the electrical solution that create a copy of the passed
     * electrical solution
     */
    public ElectricalSolution(final ElectricalSolution solution) {
        super(solution);
    }

}

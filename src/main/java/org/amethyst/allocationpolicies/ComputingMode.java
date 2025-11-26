/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.allocationpolicies;

/**
 * An enumeration representing the possible computation modes available in Amethyst.
 * The @see VmAllocationpolicyMigrationAmethyst set the computing mode in the {@link HostMultiVariants}.
 * The possible choises are:
 *  - PERFORMANCE: selects the version with the lowest execution time;
 *  - LOW_POWER: selects the version with the lowest power consumption;
 *  - MAX_QUALITY: selects the version with the highest QoS. This can represent, 
 *    for example, the quality of the result obtained (e.g., accuracy of an ML model,
 *    precision of a scientific calculation, etc.).
 * 
 * @author Mattia Tibaldi
*/
public enum ComputingMode {
    /*
     * selects the version with the lowest execution time
     */
    PERFORMANCE,

    /*
     * selects the version with the lowest power consumption
     */
    LOW_POWER,

    /*
     * selects the version with the highest QoS
     */
    MAX_QUALITY,
    
    NULL
}

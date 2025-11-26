/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.electricalpolicies;

/**
 * Enumeration representig the possible power destination. The available power destination are:
 * GREEN_LINE, MIXED_LINE, FOSSIL_LINE, STORAGE, and FREE.
 * 
 * @author Mattia Tibaldi
 */
public enum PowerDestination {

    /**
     * Power available on the green line (Power from renewable electrical system)
     */
    GREEN_LINE, 

    /**
     * Power available on the mixed line (Power from renewable and thermal electrical system)
     */
    MIXED_LINE,

    /**
     * Power available on the fossil line (Power from thermal electrical system)
     */
    FOSSIL_LINE,

    /**
     * Power to storage (Used by storage electrical system)
     */
    STORAGE_INPUT_LINE,

    /**
     * Power from storage to data center
     */
    STORAGE_OUTPUT_LINE,

    /**
     * Power from storage not used
     */
    STORAGE_FREE,

    /**
     * Unused power
     */
    FREE,

    NULL
}

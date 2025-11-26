/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.electricalsystem;

/**
 * Enumeration for the possible electrical system. The supported electrical system are:
 * SOLAR_PANEL, WIND_TURBIN, THERMAL, and STORAGE.
 * 
 * @author Mattia Tibaldi
 */
public enum ElectricalSystemType {
    
    /**
     * Solar panen type
     */
    SOLAR_PANEL,

    /**
     * Wind turbin type
     */
    WIND_TURBIN,
    
    /**
     * Thermal plant type
     */
    THERMAL,
    
    /**
     * Storage type
     */
    STORAGE,
    
    NULL
}

/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.resources;

/**
 * The hardware variant model.
 * 
 * @author Mattia Tibaldi
 */
public class HardwareVariant {

    /**
     * MIPS capacity of the variant. This represents its computational power
     */
    private final long mipsCapacity;

    /**
     * Static power in watt consumed by the variant
     */
    private final double staticPower;

    /**
     * Max power in watt consumed by the variant
     */
    private final double maxPower;

    /**
     * The QoS of the variant. Greter values represent greater quality.
     */
    private final int qos;

    /**
     * Default constructor for the hardware variant.
     * 
     * @param mipsCapacity MIPS capacity of the variant
     * @param staticPower Static power in watt consumed by the variant
     * @param maxPower Max power in watt consumed by the variant
     * @param qos The QoS of the variant. Greter values represent greater quality.
     */
    public HardwareVariant(
        final long mipsCapacity, 
        final double staticPower, 
        final double maxPower, 
        final int qos) {
        this.mipsCapacity = mipsCapacity;
        this.staticPower = staticPower;
        this.maxPower = maxPower;
        this.qos = qos;
    }

    /**
     * @return the MIPS capacity of the variant
     */
    public long getMipsCapacity() {
        return this.mipsCapacity;
    }

    /**
     * @return the Static power in watt consumed by the variant
     */
    public double getStaticPower() {
        return this.staticPower;
    }

    /**
     * @return the Max power in watt consumed by the variant
     */
    public double getMaxPower() {
        return this.maxPower;
    }

    /**
     * @return the QoS of the variant. Greter values represent greater quality.
     */
    public int getQos() {
        return this.qos;
    }
    
}

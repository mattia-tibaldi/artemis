/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.electricalsystem;

import org.amethyst.electricalpolicies.PowerDestination;

/**
 * Implements the model of a battery where each hour is possible to get power for a specif number of pull.
 * The battery can be recharged and this increments the number of pull.
 * 
 * Marian Tomasov, Martina Kajanova, Peter Bracinik, David Motyka, Overview of Battery Models for Sustainable Power and Transport Applications,
 * Transportation Research Procedia, Volume 40, 2019, Pages 548-555, ISSN 2352-1465, https://doi.org/10.1016/j.trpro.2019.07.079.
 * 
 * @see ElectricalProducer
 * @see ElectricalConsumer
 * @author Mattia Tibaldi
 */
public class ElectricalStorage extends ElectricalSystem implements ElectricalProducer, ElectricalConsumer {

    /**
     * The percentage of charge below which the battery must not go
     */
    private static final double safetyPercetage = 0.15;

    /**
     * Seconds in one hour
     */
    private static final int oneHour = 3600;

    /**
     * The max output power of the storage in Watt
     */
    private final double maxOutputPower;
    
    /**
     * Max power that the storage can accumulate in Watt
     */
    private final double maxPower;

    /**
     * The simulation scheduling interval
     */
    private final long schedulingInterval;

    /**
     * Current power stored in the storage
     */
    private double currentPower;
    
    /**
     * Last power produced
     */
    private double lastGetPower = 0.0;
    
    /**
     * Current time in the simulation
     */
    private long currentTime = 0;
    
    /**
     * Last pull time 
     */
    private long lastPowerGetTime = 0;
    
    /**
     * Last recharge time
     */
    private long lastPowerGiveTime = 0;

    /**
     * Default constructor for the electrical storage (e.g., battery)
     * 
     * @param maxOutputPower the max power output of the storage in watt
     * @param powerType the {@link PowerDestination} storaged in the storage 
     * @param schedulingInterval the simultation scheduling interval
     */
    public ElectricalStorage(
        final double maxOutputPower, 
        final PowerDestination powerType,
        final int schedulingInterval,
        final double chargePercentage) {
        this(maxOutputPower, powerType, schedulingInterval);
        if(chargePercentage >= 0.0 && chargePercentage <= 1.0) {
            this.currentPower = this.currentPower * chargePercentage;
        }
    }

    /**
     * Default constructor for the electrical storage (e.g., battery)
     * 
     * @param maxOutputPower the max power output of the storage in watt
     * @param powerType the {@link PowerDestination} storaged in the storage 
     * @param schedulingInterval the simultation scheduling interval
     */
    public ElectricalStorage(
        final double maxOutputPower, 
        final PowerDestination powerType,
        final int schedulingInterval) {
        super(ElectricalSystemType.STORAGE, powerType);
        this.maxOutputPower = maxOutputPower;
        this.schedulingInterval = schedulingInterval;
        this.maxPower = maxOutputPower * oneHour / schedulingInterval;
        this.currentPower = maxPower;
    }
    
    /**
     * {@inheritDoc}
     */
    @Override
    public double getPower(final double powerDemand) {
        if(this.lastPowerGetTime + this.schedulingInterval <= this.currentTime) {
            this.lastPowerGetTime = this.currentTime;
            this.lastGetPower = 0.0;
            if(this.currentPower - safetyPercetage * this.maxPower > powerDemand) {
                if(powerDemand > this.maxOutputPower) {
                    this.lastGetPower = this.maxOutputPower;
                } else {
                    this.lastGetPower = powerDemand;
                }
            } else {
                this.lastGetPower = this.currentPower - safetyPercetage * this.maxPower;
            }
            this.currentPower -= this.lastGetPower;
        }
        return this.lastGetPower;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public double getPowerMesure() {
        return this.currentPower - safetyPercetage * this.maxPower > this.maxOutputPower ? this.maxOutputPower : this.currentPower - safetyPercetage * this.maxPower;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void givePower(final double powerAmount, final PowerDestination powerType) {
        if(this.lastPowerGiveTime + this.schedulingInterval <= this.currentTime
        && this.currentPower < this.maxPower
        && powerType == this.powerType) {
            if(powerAmount > this.maxOutputPower) {
                this.currentPower += this.maxOutputPower;
            } else {
                this.currentPower += powerAmount;
            }
            this.currentPower = this.currentPower > this.maxPower ? this.maxPower : this.currentPower;
            this.lastPowerGiveTime = this.currentTime;
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public double getPowerDemand() {
        double powerDemand = 0.0;
        if(this.currentPower < this.maxPower) {
            powerDemand = this.maxPower - this.currentPower;
            if(powerDemand > this.maxOutputPower) {
                powerDemand = this.maxOutputPower;
            }
        }
        return powerDemand;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void updateState(final double time) {
        this.currentTime = (long) Math.floor(time);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isPostponable() {
        return true;
    }

    /**
     * 
     * @return the charge percentage of the storage
     */
    public double getChargePercentage() {
        return this.currentPower / this.maxPower;
    }

}

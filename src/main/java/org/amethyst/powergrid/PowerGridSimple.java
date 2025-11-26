/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.powergrid;

import org.amethyst.electricalpolicies.ElectricalPolicy;
import org.amethyst.electricalpolicies.ElectricalPolicyCostAware;
import org.amethyst.electricalpolicies.ElectricalPolicyFixedFossil;
import org.amethyst.electricalpolicies.ElectricalPolicyGridRelief;
import org.amethyst.electricalpolicies.ElectricalPolicyMaxGreen;
import org.amethyst.electricalpolicies.ElectricalPolicyNull;
import org.amethyst.electricalpolicies.ElectricalSolution;
import org.amethyst.electricalpolicies.PowerDestination;
import org.amethyst.electricalsystem.ElectricalConsumer;
import org.amethyst.electricalsystem.ElectricalSolarPanel;
import org.amethyst.electricalsystem.ElectricalStorage;
import org.amethyst.electricalsystem.ElectricalSystem;
import org.amethyst.electricalsystem.ElectricalSystemType;
import org.amethyst.electricalsystem.ElectricalThermalPlant;
import org.amethyst.electricalsystem.ElectricalWindTurbin;
import org.cloudsimplus.core.CloudSimPlus;
import org.cloudsimplus.listeners.EventInfo;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A basic implementation of a {@link PowerGrid}. You can extend this class to implement more
 * sufisticated systems.
 * 
 * @see ElectricalSystem
 * @see ElectricalPolicy
 * 
 * @author Mattia Tibaldi
 */
public class PowerGridSimple implements PowerGrid{

    /**
     * Instance of the simulation for timing events
     */
    private final CloudSimPlus simulation;

    /**
     * A set of {@link ElectricalSystem} available in the power grid
     */
    private Set<ElectricalSystem> electricalSystems;

    /**
     * The set {@link ElectricalPolicy} for the power grid
     */
    private ElectricalPolicy electricalPolicy;

    /**
     * A boolean value to enable the historical data registration
     */
    private boolean stateHystoryEnable = true;

    /**
     * The state history for the power grid
     * 
     * @see PowerGridStateHistoryEntry
     */
    private List<PowerGridStateHistoryEntry> stateHistory;

    /**
     * Default constructor for the power grid simple.
     * 
     * @param simulation the simulation instance
     */
    public PowerGridSimple(final CloudSimPlus simulation) {
        this.simulation = simulation;
        this.simulation.addOnClockTickListener(this::updateInternalState);
        this.electricalSystems = new HashSet<ElectricalSystem>();
        this.electricalPolicy = new ElectricalPolicyNull();
        this.stateHistory = new ArrayList<PowerGridStateHistoryEntry>();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ElectricalSolution getPower(final double powerDemand) {

        ElectricalSolution solution = new ElectricalSolution();
        double realPowerDemand = powerDemand;

        for (ElectricalSystem eSystem : electricalSystems) {
            if(eSystem instanceof ElectricalConsumer) {
                ElectricalConsumer consumer = ((ElectricalConsumer) eSystem);
                if(!consumer.isPostponable()) {
                    realPowerDemand += consumer.getPowerDemand();
                }
            }
        }

        electricalPolicy.setElectricalSystems(electricalSystems);
        solution = electricalPolicy.getPowerSolution(realPowerDemand, this.simulation.clock());
        
        if(solution.containsKey(PowerDestination.STORAGE_INPUT_LINE)) {
            double powerToStorage = solution.get(PowerDestination.STORAGE_INPUT_LINE);
            double powerInStorage = 0.0;
            for (ElectricalSystem eSystem : electricalSystems) {
                if(eSystem instanceof ElectricalConsumer) {
                    ElectricalConsumer consumer = ((ElectricalConsumer) eSystem);
                    double sPowerDemand = consumer.getPowerDemand();
                    if(powerToStorage >= sPowerDemand && consumer.isPostponable()) {
                        consumer.givePower(sPowerDemand, eSystem.getPowerDestination());
                        powerToStorage -= sPowerDemand;
                        powerInStorage += sPowerDemand;
                    } else {
                        consumer.givePower(powerToStorage, eSystem.getPowerDestination());
                        powerInStorage += powerToStorage;
                        powerToStorage = 0.0;
                    }
                }
            }
            
            if(solution.containsKey(PowerDestination.FREE)) {
                double powerFree = solution.get(PowerDestination.FREE);
                solution.put(PowerDestination.FREE, powerFree + powerToStorage);
            } else {
                solution.put(PowerDestination.FREE, powerToStorage);
            }
            
            solution.put(PowerDestination.STORAGE_INPUT_LINE, powerInStorage);
        }

        addStateHistory(this.simulation.clock(), realPowerDemand, new ElectricalSolution(solution));

        return solution;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void addElectricalSystem(final ElectricalSystem system) {
        electricalSystems.add(system);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setElectricalPolicy(final ElectricalPolicy policy) {
        this.electricalPolicy = policy;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<PowerGridStateHistoryEntry> getStateHistory() {
        return Collections.unmodifiableList(this.stateHistory);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public double getAvgPowerDemand() {
        double totalPowerDemand = 0.0;
        if(this.stateHistory.size() > 0) {
            for(final PowerGridStateHistoryEntry entry: this.stateHistory) {
            totalPowerDemand += entry.powerDemand();
        }
            return totalPowerDemand / this.stateHistory.size();
        }
        return totalPowerDemand;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public double getMaxAvailablePower() {
        double maxAvailablePower = 0.0;
        electricalPolicy.setElectricalSystems(electricalSystems);
        for(double value : this.electricalPolicy.getMaxAvailablePowerSolution(this.simulation.clock()).values()) {
            maxAvailablePower += value;
        }
        return maxAvailablePower;
    }

    /**
     * Set the boolean value for the {@link #stateHystoryEnable}. Set it to true to enable
     * the history registration.
     * 
     * @param enable the boolean value to set
     */
    public void setStateHistoryEnabled(boolean enable) {
        this.stateHystoryEnable = enable;
    }

    /**
     * @return the {@link #stateHystoryEnable} current set
     */
    public boolean getStateHistoryEnabled() {
        return this.stateHystoryEnable;
    }

    /**
     * 
     * Return a {@link PowerGridSimple} from a JSON configuration file
     * 
     * @see docs folder
     * 
     * @param sim the current simulation instance
     * @param configuration the JSON configuration content
     * @param weatherTrace the weather dataset
     * @param startingTime the simulation starting time
     * @param schedulingInterval the scheduling interval
     * @return a {@link PowerGridSimple} configured as described in the JSON file
     * @throws IOException
     */
    public static PowerGridSimple getInstance(
        final CloudSimPlus sim, 
        final String configuration, 
        final String weatherTrace,
        final double startingTime,
        final int schedulingInterval
        )  throws IOException {

        JSONObject jsonObject =  new JSONObject(configuration);
        
        PowerGridSimple grid = new PowerGridSimple(sim);

        JSONObject policy = (JSONObject) jsonObject.get("electrical-policy");

        String policyType = (String) policy.get("type");

        switch (policyType) {
            case "cost-aware":
                List<Map<PowerDestination, Double>> powerPercentages = new ArrayList<Map<PowerDestination, Double>>();
                JSONArray ruleList = (JSONArray) policy.get("rule-per-hour");

                for(Object obj : ruleList) {
                    JSONObject ruleObj = (JSONObject) obj;
                    Double fossilPercentage = ((BigDecimal) ruleObj.get("fossil-percentage")).doubleValue();
                    Double greenPercentage = ((BigDecimal) ruleObj.get("green-percentage")).doubleValue();
                    Map<PowerDestination, Double> rule = new HashMap<PowerDestination, Double>();
                    rule.put(PowerDestination.FOSSIL_LINE, fossilPercentage);
                    rule.put(PowerDestination.GREEN_LINE, greenPercentage);
                    powerPercentages.add(rule);
                }

                grid.setElectricalPolicy(new ElectricalPolicyCostAware(powerPercentages));
                break;
            case "grid-relief":
                Double maxGreen = ((BigDecimal) policy.get("max-green")).doubleValue();
                grid.setElectricalPolicy(new ElectricalPolicyGridRelief(maxGreen));
                break;
            case "fixed-fossil":
                Double maxFossil = ((BigDecimal) policy.get("max-fossil")).doubleValue();
                grid.setElectricalPolicy(new ElectricalPolicyFixedFossil(maxFossil));
                break;
            case "max-green":
                grid.setElectricalPolicy(new ElectricalPolicyMaxGreen());
                break;
            default:
                throw new IOException("Unknown policy type " + policyType);
        }
        
        JSONArray systemsList = (JSONArray) jsonObject.get("electrical-systems");
        for(Object obj : systemsList) {
            JSONObject system = (JSONObject) obj;
            String systemType = (String) system.get("type");
            Integer instances = (Integer) system.get("instances");;
            switch (systemType) {
                case "solar-panel":
                    Double area = ((BigDecimal) system.get("area")).doubleValue();
                    for(int i = 0; i < instances; i++) {
                        grid.addElectricalSystem(new ElectricalSolarPanel(area, weatherTrace).setStartingTime(startingTime));
                    }
                    break;
                case "wind-turbine":
                    Double bladeLenght = ((BigDecimal) system.get("blade-lenght")).doubleValue();
                    for(int i = 0; i < instances; i++) {
                        grid.addElectricalSystem(new ElectricalWindTurbin(bladeLenght, weatherTrace).setStartingTime(startingTime));
                    }
                    break;
                case "thermal-plant":
                    Double thermalPowerOutput = ((BigDecimal) system.get("power-output")).doubleValue();
                    for(int i = 0; i < instances; i++) {
                        grid.addElectricalSystem(new ElectricalThermalPlant(thermalPowerOutput));
                    }
                    break;
                case "battery":
                    Double batteryPowerOutput = ((BigDecimal) system.get("power-output")).doubleValue();
                    String powerDestination = (String) system.get("power-destination");
                    for(int i = 0; i < instances; i++) {
                        grid.addElectricalSystem(new ElectricalStorage(
                            batteryPowerOutput, 
                            PowerDestination.valueOf(powerDestination),
                            schedulingInterval)
                        );
                    }
                    break;
                default:
                    throw new IOException("Unknown electrical system type " + systemType);
            }
        }
        
        return grid;
    }

    /**
     * Add a new history entry to the {@link #stateHistory}
     * 
     * @see PowerGridStateHistoryEntry
     * 
     * @param currentTime current simulation time
     * @param powerDemand current data center power demand
     * @param powerSolution the electrical solution generated
     */
    private void addStateHistory(final double currentTime, final double powerDemand, final ElectricalSolution powerSolution) {
        if(stateHystoryEnable) {

            double powerInStoragePercentage = 0.0;
            double storages = 0;

            for (ElectricalSystem eSystem : this.electricalSystems) {
                if(eSystem.getElectricalSystemType() == ElectricalSystemType.STORAGE) {
                    ElectricalStorage producer = ((ElectricalStorage) eSystem);
                    powerInStoragePercentage += producer.getChargePercentage();
                    storages += 1;
                }
            }

            if(storages > 0) {
                powerInStoragePercentage = powerInStoragePercentage / storages;
            }

            final var newState = new PowerGridStateHistoryEntry(currentTime, powerDemand, powerSolution, powerInStoragePercentage);
            if (!stateHistory.isEmpty()) {
                final var previousState = stateHistory.get(stateHistory.size() - 1);
                int prev = (int) Math.floor(previousState.time());
                int now = (int) Math.floor(currentTime);
                if (prev == now) {
                    if(previousState.powerDemand() > powerDemand) {
                        stateHistory.set(stateHistory.size() - 1, newState);
                        return;
                    }
                    return;
                }
            }

            stateHistory.add(newState);
        }
    }

    /**
     * A simulation event that update the power grid state based on the time. This method
     * update the model of the single {@link ElectricalSystem} during the simulation.
     * 
     * @see ElectricalSystem#updateState(double)
     * 
     * @param info the event info
     */
    private void updateInternalState(EventInfo info) {
        for (ElectricalSystem eSystem : electricalSystems) {
            eSystem.updateState(info.getTime());
        }
    }
    
}

/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.allocationpolicies;

import org.cloudsimplus.hosts.Host;
import org.cloudsimplus.listeners.EventInfo;
import org.cloudsimplus.listeners.VmHostEventInfo;
import org.cloudsimplus.selectionpolicies.VmSelectionPolicy;
import org.cloudsimplus.utilizationmodels.UtilizationModel;
import org.amethyst.electricalpolicies.PowerDestination;
import org.amethyst.hosts.HostMultiVariant;
import org.amethyst.powergrid.PowerGrid;
import org.cloudsimplus.allocationpolicies.VmAllocationPolicy;
import org.cloudsimplus.vms.Vm;
import org.cloudsimplus.vms.VmSimple;
import org.cloudsimplus.allocationpolicies.migration.VmAllocationPolicyMigrationAbstract;
import org.cloudsimplus.brokers.DatacenterBroker;
import org.cloudsimplus.cloudlets.Cloudlet;
import org.cloudsimplus.cloudlets.CloudletSimple;
import org.cloudsimplus.cloudlets.Cloudlet.Status;
import org.cloudsimplus.core.CloudSimPlus;

import java.util.*;

import java.util.function.BiFunction;
import java.util.function.Predicate;
import java.util.stream.Collectors;


/**
 * An abstract class that is the base for implementation of VM allocation policies which use
 * a dynamic over utilization threshold based on the available power.
 * 
 * @see M. Tibaldi and C. Pilato, "Amethyst: Reducing Data Center Emissions With Dynamic Autotuning and VM Management," 
 * in IEEE Computer Architecture Letters, vol. 24, no. 1, pp. 153-156, Jan.-June 2025, doi: 10.1109/LCA.2025.3566553. 
 *
 * @author Mattia Tibaldi
 */
public class VmAllocationPolicyMigrationAmethyst extends VmAllocationPolicyMigrationAbstract {

    /**
     * Default CPU over utilization threshold when the {@link Host} 
     * is not a {@link HostMultiVariant}.
     */
    private final double defaultOverUtilizationThreshold = 0.9;

    /**
     * The {@link PowerGrid} instance to get the effective available power 
     * solution from the current power demand.
     */
    private PowerGrid powerGrid;

    /**
     * The Amethyst strategy flag to change from minimum power search to minimum uptime search.
     */
    private boolean strategyFlag = true;

    /**
     * Unstaged power during {@link Vm} migration.
     */
    private double unstagedPower = 0.0;

    /**
     * Restore map to restore the {@link Vm} on a datacenter {@link Host} after some of them is shoutting down for unavailable power.
     * Map<Long, List<Cloudlet>> -> <Vm id, list of allocated cloudlet>
     */
    private Map<Long, List<Cloudlet>> vmRestoreMap;

    /**
     * The data center broker to resubmit {@link VMs} and {@ link Cloudlets} that crashed due to lack of power
     */
    private final DatacenterBroker broker;

    /**
     * Creates a VmAllocationPolicyMigrationAmethyst
     * with a {@link #getSafetyParameter() safety parameter} equals to 0
     * and no {@link #getFallbackVmAllocationPolicy() fallback policy}.
     *
     * @param vmSelectionPolicy the policy that defines how VMs are selected for migration
     */
    public VmAllocationPolicyMigrationAmethyst(
        final VmSelectionPolicy vmSelectionPolicy, 
        final CloudSimPlus simulation,
        final DatacenterBroker broker) {
        this(vmSelectionPolicy, simulation, broker, null);
    }

    /**
     * Creates a VmAllocationPolicyMigrationAmethyst.
     *
     * @param vmSelectionPolicy          the policy that defines how VMs are selected for migration
     * @param safetyParameter            the safety parameter
     * @param fallbackVmAllocationPolicy the fallback VM allocation policy to be used when
     * the over utilization host detection doesn't have data to be computed
     */
    public VmAllocationPolicyMigrationAmethyst(
        final VmSelectionPolicy vmSelectionPolicy,
        final CloudSimPlus simulation,
        final DatacenterBroker broker,
        final BiFunction<VmAllocationPolicy, Vm, Optional<Host>> findHostForVmFunction
        )
    {
        super(vmSelectionPolicy, findHostForVmFunction);
        this.broker = broker;
        this.vmRestoreMap = new HashMap<Long, List<Cloudlet>>();
        simulation.addOnClockTickListener(this::powerMonitor);
    }

    /**
     * Set the {@link PowerGrid}
     * 
     * @param powerGrid the powerGrid to set in the policy
     */
    public void setPowerGrid(final PowerGrid powerGrid) {
        this.powerGrid = powerGrid;
    }

    /**
     * {@inheritDoc}
     * Checks if a host is under-utilized, based on current Power usage.
     *
     * @param host the host to check
     * @return true, if the host is underloaded; false otherwise
     */
    @Override @SuppressWarnings("unused")
    public boolean isUnderloaded(final Host host) {
        Map<PowerDestination, Double> electricalPowerSolution = getCurrentPowerSolution();
        double lowPowerThreshold = getLowPowerThreshold(electricalPowerSolution);
        boolean check = host.getPowerModel().getPower() + this.unstagedPower < lowPowerThreshold;
        /**
         * The cloudSimPlus simulator crash with the error:
         * 
         * @see 
         * 
         * Exception in thread "main" java.lang.UnsupportedOperationException
         * at java.base/java.util.ImmutableCollections.uoe(ImmutableCollections.java:142)
         * at java.base/java.util.ImmutableCollections$AbstractImmutableList.sort(ImmutableCollections.java:261)
         * at org.cloudsimplus.allocationpolicies.migration.VmAllocationPolicyMigrationAbstract.sortByCpuUtilization(VmAllocationPolicyMigrationAbstract.java:483)
         * at org.cloudsimplus.allocationpolicies.migration.VmAllocationPolicyMigrationAbstract.getNewVmPlacementFromUnderloadedHost(VmAllocationPolicyMigrationAbstract.java:459)
         * at org.cloudsimplus.allocationpolicies.migration.VmAllocationPolicyMigrationAbstract.updateMigrationMapFromUnderloadedHosts(VmAllocationPolicyMigrationAbstract.java:214)
         * at org.cloudsimplus.allocationpolicies.migration.VmAllocationPolicyMigrationAbstract.getOptimizedAllocationMap(VmAllocationPolicyMigrationAbstract.java:132)
         * at org.cloudsimplus.datacenters.DatacenterSimple.checkIfVmMigrationsAreNeeded(DatacenterSimple.java:816)
         * at org.cloudsimplus.datacenters.DatacenterSimple.updateCloudletProcessing(DatacenterSimple.java:793)
         * at org.cloudsimplus.datacenters.DatacenterSimple.processVmEvents(DatacenterSimple.java:337)
         * at org.cloudsimplus.datacenters.DatacenterSimple.processEvent(DatacenterSimple.java:243)
         * at org.cloudsimplus.core.CloudSimEntity.run(CloudSimEntity.java:321)
         * at org.cloudsimplus.core.CloudSim.executeRunnableEntities(CloudSim.java:493)
         * at org.cloudsimplus.core.CloudSim.runClockTickAndProcessFutureEvents(CloudSim.java:416)
         * at org.cloudsimplus.core.CloudSim.notifyEndOfSimulationToEntities(CloudSim.java:296)
         * at org.cloudsimplus.core.CloudSim.finish(CloudSim.java:180)
         * at org.cloudsimplus.core.CloudSim.start(CloudSim.java:217)
         * at org.cloudsimplus.core.CloudSimPlus.start(CloudSimPlus.java:38)
         * 
         * To solve the problem you need to not use the simulator as a dependency in the {@link pom.xml} 
         * but compile it with the correct fix. To solve the problem remove the immutable collection by
         * creating a copy.
         */
        return false;
    }

    /**
     * {@inheritDoc}
     * It's based on current power usage and power availability.
     *
     * @param host {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public boolean isOverloaded(final Host host) {
        Map<PowerDestination, Double> electricalPowerSolution = getCurrentPowerSolution();
        double overPowerThreshold = getOverPowerThreshold(host, electricalPowerSolution);
        boolean check = host.getPowerModel().getPower()  + this.unstagedPower > overPowerThreshold;
        if(host instanceof HostMultiVariant) {
            HostMultiVariant hostMulti = ((HostMultiVariant) host);
            if(check) {       
                hostMulti.setMode(ComputingMode.LOW_POWER);
                check = hostMulti.getPowerModel().getPower()  + this.unstagedPower > overPowerThreshold;
            } else {
                hostMulti.setMode(ComputingMode.MAX_QUALITY);
                if(hostMulti.getPowerModel().getPower()  + this.unstagedPower > overPowerThreshold) {
                    hostMulti.setMode(ComputingMode.LOW_POWER);
                }
            }
        }
        return check;
    }

    /**
     * {@inheritDoc}
     * It's based on current power usage and power availability.
     *
     * @param host {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    public double getOverUtilizationThreshold(Host host) {
        if(host instanceof HostMultiVariant) {
            HostMultiVariant hostMulti = ((HostMultiVariant) host);
            double minPower = host.getPowerModel().getPower(0);
            Map<PowerDestination, Double> electricalPowerSolution = getCurrentPowerSolution();
            double maxPower = hostMulti.getMaxPower();
            double overPowerThreshold = getOverPowerThreshold(host, electricalPowerSolution);
            if(overPowerThreshold > minPower) {
                double utilizationThreshold = (overPowerThreshold - minPower) /  (maxPower - minPower);
                return utilizationThreshold > 1.0 ? 1.0 : utilizationThreshold;
            }
            return -1.0;
        }
        return defaultOverUtilizationThreshold;
    }

    /**
     * {@inheritDoc}
     * Amethyst allocation policy.
     *
     * @param vm {@inheritDoc}
     * @param predicate {@inheritDoc}
     * @return {@inheritDoc}
     */
    @Override
    protected Optional<Host> findHostForVmInternal(final Vm vm, final Predicate<Host> predicate){

        List<Host> activeHosts = new ArrayList<Host>();
        List<Host> downHosts = new ArrayList<Host>();

        for (final Host host : getHostList()) {
            this.unstagedPower = getPowerAfterAllocation(host, vm) - host.getPowerModel().getPower();
            if (predicate.test(host)) {
                if (host.isActive()) {
                    activeHosts.add(host);
                } else {
                    downHosts.add(host);
                }
            }
        }

        this.unstagedPower = 0.0;

        if (!activeHosts.isEmpty()) {
            sortHostListByFlag(activeHosts, vm, true);
            return Optional.of(activeHosts.get(0));
        }

        if (!downHosts.isEmpty()) {
            sortHostListByFlag(downHosts, vm, strategyFlag);
            strategyFlag = !strategyFlag;
            return Optional.of(downHosts.get(0));
        }

        return Optional.empty(); 

    }

    /**
     * Gets the max power consumption of a host after placement of a candidate
     * VM. The VM is not in fact placed at the host. We assume that load is
     * balanced between PEs. The only restriction is: VM's max MIPS less than PE's MIPS
     *
     * @param host the host
     * @param vm the vm
     * @return the power after allocation
     */
    @Override
    protected double getMaxUtilizationAfterAllocation(final Host host, final Vm vm) {
        final double requestedTotalMips = vm.getTotalCpuMipsRequested();
        final double hostUtilizationMips = getUtilizationOfCpuMips(host);
        final double hostPotentialMipsUse = hostUtilizationMips + requestedTotalMips;
        final double maxUtilization = hostPotentialMipsUse / host.getTotalMipsCapacity();
        return maxUtilization > 1.0 ? 1.0 : maxUtilization;
    }

    /**
     * Gets the {@link Host} and the electrical power solution and compute the over power threshold for the host
     *
     * @param host the host
     * @param elctricalPowerSolution the current electrical solution from the power grid
     * @return the max power that the host can consume
     */
    private final double getOverPowerThreshold(final Host host, final Map<PowerDestination, Double> electricalPowerSolution) {
        double overPowerThreshold = getLowPowerThreshold(electricalPowerSolution);
        double potentialPowerToUse = 0.0;
        if(electricalPowerSolution.containsKey(PowerDestination.GREEN_LINE)) {
            potentialPowerToUse += electricalPowerSolution.get(PowerDestination.GREEN_LINE);
        }
        if(electricalPowerSolution.containsKey(PowerDestination.FREE)) {
            potentialPowerToUse += electricalPowerSolution.get(PowerDestination.FREE);
        }
        if(electricalPowerSolution.containsKey(PowerDestination.STORAGE_OUTPUT_LINE)) {
            potentialPowerToUse += electricalPowerSolution.get(PowerDestination.STORAGE_OUTPUT_LINE);
        }
        if(potentialPowerToUse > 0.0) {
            double totalDatacenterVms = 0;
            for (final Host dcHost : getHostList()) {
                for(final Vm vm : dcHost.getVmCreatedList()) {
                    if(!vm.isFinished()) {
                        totalDatacenterVms += 1;
                    }
                }
            }
            totalDatacenterVms = totalDatacenterVms > 0.0 ? totalDatacenterVms : 1.0;
            double hostVms = host.getVmList().size() + host.getVmsMigratingIn().size() + host.getVmsMigratingOut().size();
            overPowerThreshold += potentialPowerToUse * (hostVms / totalDatacenterVms);
        }
        return overPowerThreshold;
    }

    /**
     * Gets the electrical power solution and compute the low power threshold for the data center
     *
     * @param elctricalPowerSolution the current electrical solution from the power grid
     * @return the min power that the host can consume
     */
    private final double getLowPowerThreshold(final Map<PowerDestination, Double> electricalPowerSolution) {
        int datacenterSize = 0;
        for(final Host host : getHostList()) {
            if(host.getVmList().size() > 0) {
                datacenterSize += 1;
            }
        }
        double lowPowerThreshold = 0.0;
        if(electricalPowerSolution.containsKey(PowerDestination.FOSSIL_LINE)) {
            lowPowerThreshold = electricalPowerSolution.get(PowerDestination.FOSSIL_LINE) / datacenterSize;
        }
        return lowPowerThreshold;
    }

    /**
     * Gets the a List of {@link Host}, the {@link Vm} to allocate, and the Amethyst flag and
     * return the list ordered based on the power consumption after allocation or on the total host
     * active time. 
     *
     * @param hosts the list of host to order
     * @param vm the vm to allocate
     * @param flag the Amethyst flag for pseudo random decision
     */
    private void sortHostListByFlag(List<Host> hosts, final Vm vm, final boolean flag) {
        if (flag) {
            Collections.sort(hosts, (h1, h2) -> {
	            return (int) powerDiffAfterAllocation(h1, vm) - (int) powerDiffAfterAllocation(h2, vm);
            });
        } else {
            Collections.sort(hosts, (h1, h2) -> {
	            return (int) h1.getTotalUpTime() - (int) h2.getTotalUpTime();
            });
        }
    }

    /**
     * Return the current power solution based on the current data center power demand
     * 
     * @return the current power solution from the {@link PowerGrid}
     */
    private Map<PowerDestination, Double> getCurrentPowerSolution() {
        return this.powerGrid.getPower(getTotalDatacenterPowerDemand());
    }

    /**
     * Return the current data center power demand
     * 
     * @return the data center power demand
     */
    private double getTotalDatacenterPowerDemand() {
        double totalPowerUsed = 0.0;
        for(final Host host : getHostList()) {
            if(host.isActive()) {
                totalPowerUsed += host.getPowerModel().getPower();
            }
        }
        return totalPowerUsed + this.unstagedPower;
    }

    /**
     * The Amethyst power monitor is a rutine to power off {@link Vms} and {@link Hosts} 
     * when no power is available. The rutine start to shoutdown the Vms on the hosts with less
     * active computations. When no more vms are allocated on a host, it is shoutdown. The shoutdown vms and
     * their cloudlets are added to the {@link #vmRestoreMap} (In this case the cloudlets are set in PAUSED state)
     * 
     * @see CloudSimPlus.addOnClockTickListener 
     * 
     * @param info the cloudSim event info
     * 
     */
    private void powerMonitor(EventInfo info) {
        double time = Math.floor(info.getTime());
        if(time % (2 * getDatacenter().getSchedulingInterval()) == 0) {
            LOGGER.info("{}: Check the power consumption of the data center.", 
                info.getTime()
            );
            List<Host> activeHostList = getDatacenter()
                .getActiveHostStream()
                .sorted((o1, o2) -> 
                    o1.getVmList().size() - o2.getVmList().size()
                )
                .collect(Collectors.toList()
            );
            double maxAvailablePower = this.powerGrid.getMaxAvailablePower();
            double totalPowerUsed = getTotalDatacenterPowerDemand();
            while(!activeHostList.isEmpty() && totalPowerUsed > maxAvailablePower) {
                Host workingHost = activeHostList.get(0);
                if(!workingHost.getVmList().isEmpty()) {
                    Vm vm = workingHost.getVmList().get(0);
                    Vm vmToRestore = new VmSimple(vm);

                    LOGGER.warn("{}: The Vm {} on Host {} will be shoutdown for unavailable power.", 
                        info.getTime(),
                        vm.getId(), 
                        workingHost.getId()
                    );

                    List<Cloudlet> cloudlets = vm.getCloudletScheduler().getCloudletList();
                    if(!cloudlets.isEmpty()) {
                        for(Cloudlet cl : cloudlets) {
                            // set the cloudlet as paused
                            cl.setStatus(Status.PAUSED);
                            cl.setFinishTime(time);
                        }
                        vmToRestore.addOnHostAllocationListener(this::restoreCloudlets);
                        this.vmRestoreMap.put(vm.getId(), cloudlets);
                    }
                    
                    vmToRestore.setSubmissionDelay(getDatacenter().getSchedulingInterval());
                    vmToRestore.setId(vm.getId());
                    this.broker.submitVm(vmToRestore);
                    vm.shutdown();
                    workingHost.getVmList().remove(0);
                } else {
                    LOGGER.warn("{}: The Host {} will be shoutdown for unavailable power.", 
                        info.getTime(), 
                        workingHost.getId()
                    );
                    workingHost.shutdown();
                    activeHostList.remove(0);
                }
                totalPowerUsed = getTotalDatacenterPowerDemand();
            }
        }
    }

    /**
     * This is an event listener triggered by {@see Vm.addOnHostAllocationListener}. When the Vm is reallocated
     * on a host the listener restore the paused {@link Cloudlets} on it using the {@link #vmRestoreMap}. 
     * 
     * @param info the vm event info
     */
    private void restoreCloudlets(VmHostEventInfo info) {
        Vm vm = info.getVm();
        if(this.vmRestoreMap.containsKey(vm.getId())) {
            for(Cloudlet cl : this.vmRestoreMap.get(vm.getId())) {
                final UtilizationModel utilizationModel = cl.getUtilizationModelCpu();
                final int cloudletPe = (int) cl.getPesNumber();
                // Compute the remaining cloudlet lenght
                final long cloudletLenght = cl.getLength() - cl.getFinishedLengthSoFar();
                final var cloudlet = new CloudletSimple(cloudletLenght, cloudletPe, utilizationModel);
                cloudlet.setVm(vm);
                cloudlet.setId(cl.getId());
                this.broker.submitCloudlet(cloudlet);
            }

            this.vmRestoreMap.remove(vm.getId());
        }
    }
}

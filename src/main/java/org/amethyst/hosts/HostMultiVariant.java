/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.hosts;

import org.amethyst.allocationpolicies.ComputingMode;
import org.amethyst.resources.Cu;
import org.cloudsimplus.core.ChangeableId;
import org.cloudsimplus.datacenters.Datacenter;
import org.cloudsimplus.hosts.Host;
import org.cloudsimplus.hosts.HostSimple;
import org.cloudsimplus.listeners.HostUpdatesVmsProcessingEventInfo;
import org.cloudsimplus.power.models.PowerModelHostSimple;
import org.cloudsimplus.provisioners.ResourceProvisioner;
import org.cloudsimplus.provisioners.ResourceProvisionerSimple;
import org.cloudsimplus.resources.HarddriveStorage;
import org.cloudsimplus.resources.Pe;
import org.cloudsimplus.schedulers.vm.VmScheduler;
import org.cloudsimplus.schedulers.vm.VmSchedulerSpaceShared;
import org.cloudsimplus.vms.Vm;
import org.cloudsimplus.vms.VmStateHistoryEntry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The HostMultiVariant extend the {@link HostSimple} and implements the possibility to change
 * computing mode of its {@link Cu}. 
 * 
 * @author Mattia Tibaldi
 */
public class HostMultiVariant extends HostSimple {

    /**
     * The current host computing mode
     * 
     * @see ComputingMode
     */
    private ComputingMode computingMode = ComputingMode.NULL;

    /**
     * The max power consumed by the host when the {@link Cu} percentage utilization is 100%
     */
    private double maxPower;

    /**
     * The events data history of the host
     */
    private List<HostMultiVariantHistoryEntry> stateHistory;

    /**
     * Creates and instantaneously powers on a Host without a pre-defined ID.
     * It sets 10 GB of RAM, 1000 Mbps of Bandwidth and 500 GB of Storage.
     * It uses a {@link ResourceProvisionerSimple} for RAM and Bandwidth.
     * Finally, it sets a {@link VmSchedulerSpaceShared} as default.
     * The ID is automatically assigned when a List of Hosts is attached
     * to a {@link Datacenter}.
     *
     * @param peList the host's {@link Pe} list
     *
     * @see ChangeableId#setId(long)
     * @see #setRamProvisioner(ResourceProvisioner)
     * @see #setBwProvisioner(ResourceProvisioner)
     * @see #setVmScheduler(VmScheduler)
     * @see #setDefaultRamCapacity(long)
     * @see #setDefaultBwCapacity(long)
     * @see #setDefaultStorageCapacity(long)
     * @see #setStartupDelay(double)
     */
    public HostMultiVariant(final List<Pe> peList) {
        super(peList);
        this.stateHistory = new ArrayList<HostMultiVariantHistoryEntry>();
        setMode(ComputingMode.MAX_QUALITY);
    }

    /**
     * Creates a Host without a pre-defined ID,
     * 10 GB of RAM, 1000 Mbps of Bandwidth and 500 GB of Storage
     * and enabling the host to be powered on or not.
     *
     * <p>It creates a {@link ResourceProvisionerSimple}
     * for RAM and Bandwidth. Finally, it sets a {@link VmSchedulerSpaceShared} as default.
     * The ID is automatically assigned when a List of Hosts is attached
     * to a {@link Datacenter}.</p>
     *
     * @param peList the host's {@link Pe} list
     * @param activate true to power the Host on, false to power off (see {@link #setStartupDelay(double)})
     *
     * @see ChangeableId#setId(long)
     * @see #setRamProvisioner(ResourceProvisioner)
     * @see #setBwProvisioner(ResourceProvisioner)
     * @see #setVmScheduler(VmScheduler)
     * @see #setDefaultRamCapacity(long)
     * @see #setDefaultBwCapacity(long)
     * @see #setDefaultStorageCapacity(long)
     */
    public HostMultiVariant(final List<Pe> peList, final boolean activate) {
        super(peList, activate);
        this.stateHistory = new ArrayList<HostMultiVariantHistoryEntry>();
        setMode(ComputingMode.MAX_QUALITY);
    }

    /**
     * Creates and instantaneously powers on a Host with the given parameters and a
     * {@link VmSchedulerSpaceShared} as default.
     *
     * @param ramProvisioner the ram provisioner with capacity in Megabytes
     * @param bwProvisioner the bw provisioner with capacity in Megabits/s
     * @param storage the storage capacity in Megabytes
     * @param peList the host's {@link Pe} list
     *
     * @see #setVmScheduler(VmScheduler)
     * @see #setStartupDelay(double)
     */
    public HostMultiVariant(
        final ResourceProvisioner ramProvisioner,
        final ResourceProvisioner bwProvisioner,
        final long storage,
        final List<Pe> peList)
    {
        super(ramProvisioner, bwProvisioner, storage, peList);
        this.stateHistory = new ArrayList<HostMultiVariantHistoryEntry>();
        setMode(ComputingMode.MAX_QUALITY);
    }

    /**
     * Creates and instantaneously powers on a Host without a pre-defined ID.
     * It uses a {@link ResourceProvisionerSimple}
     * for RAM and Bandwidth and also sets a {@link VmSchedulerSpaceShared} as default.
     * The ID is automatically assigned when a List of Hosts is attached
     * to a {@link Datacenter}.
     *
     * @param ram the RAM capacity in Megabytes
     * @param bw the Bandwidth (BW) capacity in Megabits/s
     * @param storage the storage capacity in Megabytes
     * @param peList the host's {@link Pe} list
     *
     * @see HostSimple#HostSimple(long, long, HarddriveStorage, List)
     * @see ChangeableId#setId(long)
     * @see #setRamProvisioner(ResourceProvisioner)
     * @see #setBwProvisioner(ResourceProvisioner)
     * @see #setVmScheduler(VmScheduler)
     * @see #setStartupDelay(double)
     */
    public HostMultiVariant(final long ram, final long bw, final long storage, final List<Pe> peList) {
        super(ram, bw, storage, peList);
        this.stateHistory = new ArrayList<HostMultiVariantHistoryEntry>();
        setMode(ComputingMode.MAX_QUALITY);
    }

    /**
     * Creates a Host without a pre-defined ID. It uses a {@link ResourceProvisionerSimple}
     * for RAM and Bandwidth and also sets a {@link VmSchedulerSpaceShared} as default.
     * The ID is automatically assigned when a List of Hosts is attached
     * to a {@link Datacenter}.
     *
     * @param ram the RAM capacity in Megabytes
     * @param bw the Bandwidth (BW) capacity in Megabits/s
     * @param storage the storage capacity in Megabytes
     * @param peList the host's {@link Pe} list
     * @param activate true to power the Host on, false to power off (see {@link #setStartupDelay(double)})
     *
     * @see ChangeableId#setId(long)
     * @see #setRamProvisioner(ResourceProvisioner)
     * @see #setBwProvisioner(ResourceProvisioner)
     * @see #setVmScheduler(VmScheduler)
     */
    public HostMultiVariant(
        final long ram, final long bw, final long storage,
        final List<Pe> peList, final boolean activate)
    {
        super(ram, bw, storage, peList, activate);
        this.stateHistory = new ArrayList<HostMultiVariantHistoryEntry>();
        setMode(ComputingMode.MAX_QUALITY);
    }

    /**
     * Creates and instantaneously powers on a Host without a pre-defined ID.
     * It uses a {@link ResourceProvisionerSimple}
     * for RAM and Bandwidth and also sets a {@link VmSchedulerSpaceShared} as default.
     * The ID is automatically assigned when a List of Hosts is attached
     * to a {@link Datacenter}.
     *
     * @param ram the RAM capacity in Megabytes
     * @param bw the Bandwidth (BW) capacity in Megabits/s
     * @param storage the storage device for the Host
     * @param peList the host's {@link Pe} list
     *
     * @see HostSimple#HostSimple(long, long, long, List)
     * @see ChangeableId#setId(long)
     * @see #setRamProvisioner(ResourceProvisioner)
     * @see #setBwProvisioner(ResourceProvisioner)
     * @see #setVmScheduler(VmScheduler)
     * @see #setStartupDelay(double)
     */
    public HostMultiVariant(
        final long ram, final long bw,
        final HarddriveStorage storage, final List<Pe> peList)
    {
        super(ram, bw, storage, peList);
        this.stateHistory = new ArrayList<HostMultiVariantHistoryEntry>();
        setMode(ComputingMode.MAX_QUALITY);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public double getTotalUpTime() {
        double totalUp = 0.0;
        double start = 0.0;
        boolean isRunning = false;
        for(HostMultiVariantHistoryEntry entry : this.stateHistory) {
            if(entry.active()) {
                if(!isRunning) {
                    start = entry.time();
                    isRunning = true;
                }
            } else {
                if(isRunning) {
                    totalUp += entry.time() - start;
                    isRunning = false;
                }
            }
        }

        if(isRunning) {
            totalUp += getSimulation().clock() - start;
        }

        return totalUp;
    }

    /**
     * {@inheritDoc}
     * 
     * Return the class info as a string
     * @return class info as a string
     */
    @Override
    public String toString() {
        final char dist = datacenter.getCharacteristics().getDistribution().symbol();
        final String dc =
                datacenter == null || Datacenter.NULL.equals(datacenter) ? "" :
                "/%cDC %d".formatted(dist, datacenter.getId());
        return "Host %d%s".formatted(getId(), dc);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int compareTo(final Host other) {
        if(this.equals(other)) {
            return 0;
        }
        return Long.compare(this.id, other.getId());
    }

    /**
     * {@inheritDoc}
     */
    @Override @SuppressWarnings("ForLoopReplaceableByForEach")
    public double updateProcessing(final double currentTime) {
        final List<Vm> vmList = getVmList();
        if (vmList.isEmpty() && isIdleEnough(idleShutdownDeadline)) {
            setActive(false);
        }

        double nextSimulationDelay = Double.MAX_VALUE;

        /* Uses an indexed loop to avoid ConcurrentModificationException,
         * e.g., in cases when Vm is destroyed during simulation execution.*/
        for (int i = 0; i < vmList.size(); i++) {
            nextSimulationDelay = updateVmProcessing(vmList.get(i), currentTime, nextSimulationDelay);
        }

        notifyOnUpdateProcessingListeners(currentTime);
        cpuUtilizationStats.add(currentTime);
        addStateHistory(currentTime);
        if (!vmList.isEmpty()) {
            setLastBusyTime(currentTime);
        }

        return nextSimulationDelay;
    }

    /**
     * Return the {@link #stateHistory} with the events collected during the execution
     * 
     * @see HostMultiVariantHistoryEntry
     * 
     * @return the {@link #stateHistory}
     */
    public List<HostMultiVariantHistoryEntry> getMultiVariantStateHistory() {
        return Collections.unmodifiableList(stateHistory);
    }

    /**
     * Set the {@link HostMultiVariant} computing mode
     * 
     * @see ComputingMode
     * 
     * @param mode the {@link ComputingMode} to set
     */
    public void setMode(final ComputingMode mode) {
        if(mode != computingMode) {
            double staticPower = 0.0;
            double maxPower = 0.0;
            for(Pe pe : getPeList()) {
                if(pe instanceof Cu) {
                    Cu computingUnit = ((Cu) pe);
                    computingUnit.setMode(mode);
                    staticPower += computingUnit.getCurrentVariant().getStaticPower();
                    maxPower += computingUnit.getCurrentVariant().getMaxPower();
                }
            }
            setPowerModel(new PowerModelHostSimple(maxPower, staticPower));
            this.computingMode = mode;
            this.maxPower = maxPower;
            addStateHistory(getSimulation().clock());
        }
    }

    /**
     * Return the current {@link ComputingMode} of the {@link HostMultiVariant}
     * 
     * @return the current {@link #computingMode}
     */
    public ComputingMode getComputingMode() {
        return this.computingMode;
    }

    /**
     * Return the {@link HostMultiVariant} max power based on the current {@link ComputingMode}
     * 
     * @return the {@link #maxPower}
     */
    public double getMaxPower() {
        return this.maxPower;
    }

    /**
     * Return the number of computing changes during the host life time
     * 
     * @return the number of computing changes
     */
    public long getComputingModeChanges() {
        long computingModeChanges = 0;
        if(!stateHistory.isEmpty()) {
            ComputingMode lastMode = ComputingMode.MAX_QUALITY;
            for(HostMultiVariantHistoryEntry entry : this.stateHistory) {
                if(lastMode != entry.computingMode()) {
                    computingModeChanges += 1;
                    lastMode = entry.computingMode();
                }
            }
        }
        return computingModeChanges;
    }

    /**
     * Notifies all registered listeners about the update on host processing.
     *
     * This method is used just internally and must not be called directly.
     *
     * @param nextSimulationTime the time the event happened
     */
    private void notifyOnUpdateProcessingListeners(final double nextSimulationTime) {
        onUpdateProcessingListeners.forEach(l -> l.update(HostUpdatesVmsProcessingEventInfo.of(l, this, nextSimulationTime)));
    }

    /**
     * Adds a {@link HostMultiVariant} state history entry.
     *
     * @param currentTime the current simulation time
     */
    private void addStateHistory(final double currentTime) {
        if (isStateHistoryEnabled()) {
            double hostTotalRequestedMips = 0;

            for (final Vm vm : getVmList()) {
                final double totalRequestedMips = vm.getTotalCpuMipsRequested();
                addVmResourceUseToHistoryIfNotMigratingIn(vm, currentTime);
                hostTotalRequestedMips += totalRequestedMips;
            }

            final var newState = new HostMultiVariantHistoryEntry(
                currentTime, 
                getCpuMipsUtilization(), 
                hostTotalRequestedMips, 
                isActive(), 
                getPowerModel().getPower(),
                computingMode
            );
            if (!stateHistory.isEmpty()) {
                final var previousState = stateHistory.get(stateHistory.size() - 1);
                if (previousState.time() == currentTime) {
                    stateHistory.set(stateHistory.size() - 1, newState);
                    return;
                }
            }

            stateHistory.add(newState);
        }
    }

    /**
     * Adds the Vm resource usage to the History if the Vm is not migrating into the Host.
     *
     * @param vm          the Vm to add its usage to the history
     * @param currentTime the current simulation time
     * @return the total allocated MIPS for the given Vm
     */
    private double addVmResourceUseToHistoryIfNotMigratingIn(final Vm vm, final double currentTime) {
        double totalAllocatedMips = getVmScheduler().getTotalAllocatedMipsForVm(vm);
        if (getVmsMigratingIn().contains(vm)) {
            LOGGER.info("{}: {}: {} is migrating in", getSimulation().clockStr(), this, vm);
            return totalAllocatedMips;
        }

        final double totalRequestedMips = vm.getTotalCpuMipsRequested();
        if (totalAllocatedMips + 0.1 < totalRequestedMips) {
            final String reason = getVmsMigratingOut().contains(vm) ? "migration overhead" : "capacity unavailability";
            final long notAllocatedMipsByPe = (long) ((totalRequestedMips - totalAllocatedMips) / vm.getPesNumber());
            LOGGER.warn(
                "{}: {}: {} MIPS not allocated for each one of the {} PEs from {} due to {}.",
                getSimulation().clockStr(), this, notAllocatedMipsByPe, vm.getPesNumber(), vm, reason
            );
        }

        final var entry = new VmStateHistoryEntry(
        currentTime, totalAllocatedMips, totalRequestedMips,
        vm.isInMigration() && !getVmsMigratingIn().contains(vm));
    
        vm.addStateHistoryEntry(entry);

        if (vm.isInMigration()) {
            LOGGER.info("{}: {}: {} is migrating out ", getSimulation().clockStr(), this, vm);
            totalAllocatedMips /= getVmScheduler().getMaxCpuUsagePercentDuringOutMigration();
        }

        return totalAllocatedMips;
    }

}

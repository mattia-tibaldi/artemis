/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.metrics;

import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;

import org.cloudsimplus.vms.Vm;
import org.amethyst.allocationpolicies.VmAllocationPolicyMigrationAmethyst;
import org.amethyst.hosts.HostMultiVariantHistoryEntry;
import org.amethyst.powergrid.PowerGrid;
import org.amethyst.resources.Cu;
import org.cloudsimplus.allocationpolicies.VmAllocationPolicy;
import org.cloudsimplus.allocationpolicies.migration.VmAllocationPolicyMigration;
import org.cloudsimplus.brokers.DatacenterBroker;
import org.cloudsimplus.core.CloudSimPlus;
import org.cloudsimplus.datacenters.Datacenter;
import org.cloudsimplus.hosts.Host;
import org.cloudsimplus.listeners.EventListener;
import org.cloudsimplus.listeners.EventInfo;
import org.cloudsimplus.listeners.VmHostEventInfo;
import org.cloudsimplus.vms.VmStateHistoryEntry;
import org.json.JSONObject;

/**
 * The performance monitor monitors the SLA violations and power efficiency of the data center.
 * We consider a SLA violation when the host is overloaded as definided in {@link VmAllocationPolicyMigrationAmethyst}
 * 
 * @todo We can consider to refactor this class into separated SLA metrics and system monitoring, maybe with the utilization
 * of {@link HostMultiVariantHistoryEntry} to register the important info
 * 
 * A. Beloglazov and R. Buyya, “Optimal online deterministic algorithms and adaptive heuristics for energy and performance efficient dynamic
 * consolidation of virtual machines in cloud data centers,” Concurr. Comput.: Pract. Exper., vol. 24, no. 13, p. 1397–1420, 2012. [Online].
 * Available: https://doi.org/10.1002/cpe.1867
 * 
 * @author Mattia Tibaldi
 */
public class PerformanceMonitor {

    /**
     * Host info for SLA metric formulations
     * 
     */
    private class HostStats {
        /**
         * Is the total time during which the host i is overloaded leading to a SLAV
         */
        public double tsi = 0;
        
        /**
         * Is the total time of the host i being in the active state 
         */
        public double tai = 0;
    };

    /**
     * Vm info for SLA metric formulations
     */
    private class VmStats {
        
        /**
         * Is the total number of migration of the VM j
         */
        public int totalMigrations = 0;
        
        /**
         * Is the estimate of the performance degradation of the VM j caused by migrations
         */
        public double cdj = 0;

        /**
         * Is the total {@link Cu} capacity requested by the VM j during its lifetime
         */
        public double crj = 0;
    };

    /**
     * The last instance in witch the host i experience a overload situation
     */
    private List<Double> lastTimeHostIsOver;

    /**
     * The host metrics register
     */
    private Map<Long, HostStats> hostMetricMap;

    /**
     * The vm metrics register
     */
    private Map<Long, VmStats> vmMetricMap;

    /**
     * Total number of VMs submitted to the data center broker
     */
    private final int numberOfVms;

    /**
     * The data center power grid local instance
     */
    private final PowerGrid powerGrid;

    /**
     * The data center local instance
     */
    private final Datacenter datacenter;

    /**
     * The default constructor for the performance monitor
     * 
     * @param simulation the simulation instance
     * @param powerGrid the power grid instance
     * @param datacenter the data center instance
     * @param vmList the VMs submitted to the data center broker
     */
    @SuppressWarnings("unused")
    public PerformanceMonitor(
        final CloudSimPlus simulation,
        final PowerGrid powerGrid, 
        final Datacenter datacenter,
        final List<Vm> vmList
        ) {
        this.powerGrid = powerGrid;
        this.datacenter = datacenter;

        this.hostMetricMap = new HashMap<>();
        this.vmMetricMap = new HashMap<>();
        this.lastTimeHostIsOver = new ArrayList<>();

        for(final Host host : datacenter.getHostList()) {
            lastTimeHostIsOver.add(-1.0);
        }

        this.numberOfVms = vmList.size();
        for(final Vm vm : vmList) {
            vm.addOnMigrationStartListener(this::startMigrationListener);
        }

        simulation.addOnClockTickListener(this::isOverloadedHostListener);
        
    }

    /**
     * Returns the overall performance degradation by VMs due to migrations. The formulation is
     * PDM = 1 / M * SUM_{1, M}{Cdj / Crj} where M is the number of VMs
     * 
     * @return the performance degradation by VMs due to migrations
     */
    public double pdm() {
        double pdmSum = 0.0;

        for(final Host host : this.datacenter.getHostList()) {
            for(final Vm vm : host.getVmCreatedList()) {
                registerVmRequestedResources(vm.getId(), vm.getStateHistory());
            }
        }

        for(final VmStats info : vmMetricMap.values()) {
            if(info.crj > 0.0) {
                pdmSum += info.cdj / info.crj;
            }   
        }

        return vmMetricMap.size() > 0 ? pdmSum / vmMetricMap.size() : pdmSum;
    }

    /**
     * Returns the SLAV Time per Active Host. Its formulation is 
     * SLATAH = 1 / N * SUM_{1, N}{tsi / tai} where N is the number of hosts
     * 
     * @return the SLAV Time per Active Host
     */
    public double slatah() {
        double slatahSum = 0.0;

        for (final Host host : this.datacenter.getHostList()) {
            registerHostTotalActiveTime(host);
        }

        for(final HostStats info : hostMetricMap.values()) {
            if(info.tai > 0) {
                slatahSum += info.tsi / info.tai;
            }
        }
        return slatahSum / this.datacenter.getHostList().size();
    }

    /**
     * Returns the Service level agreement violation metric. The formulation is
     * SLAV = PDM * SLATAH
     * 
     * @return the Service level agreement violation metric
     */
    public double slav() {
        return pdm() * slatah();
    }

    /**
     * Returns the power efficiency of the data center. The formulation is
     * ESV = AVG(P) * SLAV where AVG(P) is the data center average power demand
     * 
     * @todo transform it in energy efficiency
     * 
     * @return the power efficiency
     */
    public double esv() {
        return this.powerGrid.getAvgPowerDemand() * slav();
    }

    /**
     * Returns the total number of migration in the data center
     * 
     * @return the total number of migration
     */
    public int migrations() {
        int totalMigration = 0;
        for(final VmStats info : vmMetricMap.values()) {
            totalMigration += info.totalMigrations;
        }
        return totalMigration;
    }

    /**
     * @return the data center performance metrics as a string
     */
    @Override
    public String toString() {

        final var msg = "%n------------DC SUMMARY------------%n" +
                        "VM CREATED      -> %d%n" +
                        "HOST            -> %d%n" +
                        "-------------SLA INFO-------------%n" + 
                        "PDM                   -> %.3f %% %n" +
                        "SLATAH                -> %.3f %% %n" +
                        "SLAV                  -> %.3f x 10^(-7)%n" +
                        "MIGRATIONS            -> %d%n" +
                        "------------POWER INFO------------%n" + 
                        "AVG POWER DEMAND      -> %.3f KW%n" +
                        "ESV                   -> %.3f x 10^(-7)%n";
        
        return msg.formatted(numberOfVms, 
            this.datacenter.getHostList().size(),
            pdm() * 100,
            slatah() * 100,
            slav() * Math.pow(10, 7),
            migrations(),
            this.powerGrid.getAvgPowerDemand() / 1000,
            esv() * Math.pow(10, 7)
        );
    }

    /**
     * @return the data center performance metrics as a JSONObject
     */
    public JSONObject toJSON() {
        JSONObject jo = new JSONObject();
        jo.put("submitted_vm", numberOfVms);
        jo.put("pdm", pdm() * 100);
        jo.put("slatah", slatah() * 100);
        jo.put("slav", slav() * Math.pow(10, 7));
        jo.put("migration", migrations());
        jo.put("avg_power", this.powerGrid.getAvgPowerDemand() / 1000);
        jo.put("esv", esv() * Math.pow(10, 7));
        return jo;
    }

    /**
     * Event listener which is called every time the simulation clock advances.
     *
     * @param info information about the event happened.
     */
    private void isOverloadedHostListener(final EventInfo info) {
        final double time = Math.floor(info.getTime());
        VmAllocationPolicy policy = this.datacenter.getVmAllocationPolicy();
        if(policy instanceof VmAllocationPolicyMigration) {
            VmAllocationPolicyMigration policyMigration = ((VmAllocationPolicyMigration) policy);
            for(final Host host : this.datacenter.getHostList()) {
                int hostID = (int) host.getId();
                boolean isOver = policyMigration.isOverloaded(host);
                if(isOver && lastTimeHostIsOver.get(hostID) == -1.0) {
                    lastTimeHostIsOver.set(hostID, time);
                } else {
                    if(lastTimeHostIsOver.get(hostID) > -1.0) {
                        registerHostTsi(hostID, time - lastTimeHostIsOver.get(hostID));
                        lastTimeHostIsOver.set(hostID, -1.0);
                    }
                }
            }
        }
    }

    /**
     * Registers the tsi metric for the host i 
     * 
     * @see HostStats#tsi
     * 
     * @param id host id
     * @param tsi the total time during which the host i is overloaded leading to a SLAV
     */
    private void registerHostTsi(long id, double tsi) {
        HostStats info;
        if(!hostMetricMap.containsKey(id)) {
            info = new HostStats();
            info.tsi += tsi;
            hostMetricMap.put(id, info);
        } else {
            info = hostMetricMap.get(id);
            info.tsi += tsi;
        }
    }

    /**
     * A listener method that is called when a VM migration start.
     * @param info information about the happened event
     *
     * @see #createAndSubmitVms(DatacenterBroker)
     * @see Vm#addOnMigrationStartListener(EventListener)
     */
    private void startMigrationListener(final VmHostEventInfo info) {
        Vm vm = info.getVm();
        Host host = vm.getHost();
        final double migrationOverhead = host.getVmScheduler().getVmMigrationCpuOverhead();
        registerVmPerformanceDegradationByMigration(vm.getId(), host.getVmScheduler().getRequestedMips(vm).mips(), migrationOverhead);
    }

    /**
     * Registers the number of migrations and the cdj metric of the VM j
     * 
     * @see VmStats#cdj
     * 
     * @param id the VM id
     * @param overhead the overhead in MIPS due to VM migration
     */
    private void registerVmPerformanceDegradationByMigration(long id, double requested, double overheadPercentage) {
        VmStats info;
        if(!vmMetricMap.containsKey(id)) {
            info = new VmStats();
            info.cdj += requested * overheadPercentage;
            info.totalMigrations += 1;
            vmMetricMap.put(id, info);
        } else {
            info = vmMetricMap.get(id);
            info.cdj  += requested * overheadPercentage;
            info.totalMigrations += 1;
        }
    }

    /**
     * Registers the crj metric for the VM j
     * 
     * @see VmStats#crj
     * 
     * @param id the VM id
     * @param stats the VM list of {@link VmStateHistoryEntry} to compute crj
     */
    private void registerVmRequestedResources(long id, final List<VmStateHistoryEntry> stats) {
        double totalRequested = 0.0;
        VmStats info;

        for(final VmStateHistoryEntry vmEntry : stats) {
            totalRequested += vmEntry.getRequestedMips();
        }

        if(!vmMetricMap.containsKey(id)) {
            info = new VmStats();
            info.crj = totalRequested;
            vmMetricMap.put(id, info);
        } else {
            info = vmMetricMap.get(id);
            info.crj = totalRequested;
        }
    }

    /**
     * Registers the tai metric for the host i
     * 
     * @see HostStats#tai
     * 
     * @param host the host under analysis
     */
    private void registerHostTotalActiveTime(final Host host) {
        long id = host.getId();
        HostStats info;
        if(!hostMetricMap.containsKey(id)) {
            info = new HostStats();
            info.tai = host.getTotalUpTime() > 0 ? host.getTotalUpTime() : host.getUpTime();
            hostMetricMap.put(id, info);
        } else {
            info = hostMetricMap.get(id);
            info.tai = host.getTotalUpTime() > 0 ? host.getTotalUpTime() : host.getUpTime();
        }
    }

    

}
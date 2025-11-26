/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.sceneries;

import org.amethyst.allocationpolicies.VmAllocationPolicyMigrationAmethyst;
import org.amethyst.electricalpolicies.ElectricalPolicy;
import org.amethyst.hosts.HostMultiVariant;
import org.amethyst.metrics.PerformanceMonitor;
import org.amethyst.powergrid.PowerGrid;
import org.amethyst.powergrid.PowerGridNull;
import org.amethyst.powergrid.PowerGridSimple;
import org.amethyst.resources.Cu;
import org.amethyst.resources.HardwareVariant;
import org.cloudsimplus.allocationpolicies.VmAllocationPolicy;
import org.cloudsimplus.brokers.DatacenterBroker;
import org.cloudsimplus.cloudlets.Cloudlet;
import org.cloudsimplus.cloudlets.CloudletSimple;
import org.cloudsimplus.datacenters.Datacenter;
import org.cloudsimplus.datacenters.DatacenterSimple;
import org.cloudsimplus.resources.Pe;
import org.cloudsimplus.schedulers.cloudlet.CloudletScheduler;
import org.cloudsimplus.schedulers.vm.VmSchedulerTimeShared;
import org.cloudsimplus.vms.Vm;
import org.cloudsimplus.vms.VmSimple;
import org.cloudsimplus.hosts.Host;

import ch.qos.logback.classic.Level;

import org.cloudsimplus.listeners.VmHostEventInfo;
import org.cloudsimplus.selectionpolicies.VmSelectionPolicyMinimumUtilization;
import org.cloudsimplus.util.Log;
import org.cloudsimplus.utilizationmodels.UtilizationModelPlanetLab;

import java.util.ArrayList;
import java.util.List;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;

/**
 * The planet lab scenario is a data center composed of 800 heterogeneous servers:
 *  - 400 HP ProLiant ML110 G4 (1 x [Xeon 3040 1860 MHz, 2 cores], 4GB ram) 
 *  - 400 HP ProLiant ML110 G5 (1 x [Xeon 3075 2660 MHz, 2 cores], 4GB ram) 
 * 
 * In this example, 1052 Vms are submitted, divided equally between:
 *  - High-CPU Medium Instance
 *  - Extra Large Instance
 *  - Small Instance
 *  - Micro Instance
 *  
 * This scenario, although dated (2011), is one of the most studied scenarios in the 
 * literature and it is useful to have it as a reference base for comparison.
 * 
 * Original implementation:
 * https://github.com/Cloudslab/cloudsim/tree/master/modules/cloudsim-examples/src/main/java/org/cloudbus/cloudsim/examples/power/planetlab
 * 
 * We extend the implementation with Amethyst allocation and migration algorithm and a power grid for power policy simulation
 * 
 * @see M. Tibaldi and C. Pilato, "Amethyst: Reducing Data Center Emissions With Dynamic Autotuning and VM Management," 
 * in IEEE Computer Architecture Letters, vol. 24, no. 1, pp. 153-156, Jan.-June 2025, doi: 10.1109/LCA.2025.3566553.
 * 
 * @see VmAllocationPolicyMigrationAmethyst
 * @see PowerGrid
 * @see ElectricalPolicy
 * 
 * @author Mattia Tibaldi
 */
public class PlanetLab extends SceneryAbstract{

    /**
     * Planet lab trace windows (a data each 5 minutes)
     */
    public final static int CLOCK_IN_SECOND = 300;

    /**
     * Planet lab number of servers
     */
    private static final int HOSTS = 800;

    /**
     * Vm type High-CPU Medium Instance
     * With MIPS and RAMs
     */
    private static final int T1_VM_MIPS = 2500;
    private static final int T1_VM_RAMS = 870;

    /**
     * Vm type Extra Large Instance
     * With MIPS and RAMs
     */
    private static final int T2_VM_MIPS = 2000;
    private static final int T2_VM_RAMS = 3840;

    /**
     * Vm type Small Instance
     * With MIPS and RAMs
     */
    private static final int T3_VM_MIPS = 1000;
    private static final int T3_VM_RAMS = 1741;

    /**
     * Vm type Micro Instance
     * With MIPS and RAMs
     */
    private static final int T4_VM_MIPS = 500;
    private static final int T4_VM_RAMS = 613;

    /**
     * Number of {@link Cu} per Vms
     */
    private static final int VM_PES = 1;

    /**
     * Vm bandwidth
     */
    private static final int VM_BW = 100000;

    /**
     * Vm disk space
     */
    private static final int VM_STORAGE = 2500;

    /**
     * Number of {@link Cu} per Cloudlet
     */
    private static final int CLOUDLET_PES = 1;
    
    /**
     * Cloudlet duration in MIPS (must be grater than 1 day)
     */
    private static final int CLOUDLET_LENGTH = 2500;

    /**
     * List of submitted Vms
     */
    private List<Vm> vmList;

    /**
     * List of submitted cloudlets
     */
    private List<Cloudlet> cloudletList;

    /**
     * The planet lab constructor scenario. It is based on the original implementation inside cloudSim
     * 
     * https://github.com/Cloudslab/cloudsim/tree/master/modules/cloudsim-examples/src/main/java/org/cloudbus/cloudsim/examples/power/planetlab
     * 
     * @param planetLabTrace the trace id to load for the simulation 
     * @param weatherTrace the weather data set used in the simulation
     * @param gridConfiguration the power grid configuration
     * @param startingTime the simulation starting time for weather simulation
     */
    public PlanetLab(
        final String planetLabTrace, 
        final String weatherTrace,
        final String gridConfiguration,
        final double startingTime,
        final long simulationLimit) {
        super(simulationLimit);

        this.broker.getVmCreation().setRetryDelay(CLOCK_IN_SECOND);

        this.powerGrid = createPowerGrid(gridConfiguration, weatherTrace, startingTime);

        this.datacenter = createDatacenter();

        createAndSubmitWorkload(planetLabTrace);

        this.monitor = createMonitor();

        LOGGER.info("Simulation started at {}", LocalTime.now());

        this.simulation.start();
        
        LOGGER.info("Simulation finished at {}", LocalTime.now());
    }

    @Override
    protected void configureLogs() {
        //Enables just some level of log messages for all entities.
        Log.setLevel(Level.OFF);

        //Enable different log levels for specific classes of objects
        Log.setLevel(PlanetLab.LOGGER, Level.INFO);
        Log.setLevel(DatacenterBroker.LOGGER, Level.ERROR);
        Log.setLevel(Datacenter.LOGGER, Level.WARN);
        Log.setLevel(VmAllocationPolicy.LOGGER, Level.WARN);
        Log.setLevel(CloudletScheduler.LOGGER, Level.WARN);
        Log.setLevel(PowerGrid.LOGGER, Level.WARN);
    }


    private Datacenter createDatacenter() {
        List<Host> hostList = new ArrayList<Host>(HOSTS);
        
        // Create the hetorogeneous servers
        for(int i = 0; i < HOSTS; i = i + 2) {
            hostList.add(createG4HostWithMultiVariant(i));
            hostList.add(createG5HostWithMultiVariant(i + 1));
        }
        
        // Set the amethyst allocation and migration policy
        VmAllocationPolicyMigrationAmethyst allocationPolicy = new VmAllocationPolicyMigrationAmethyst(
            new VmSelectionPolicyMinimumUtilization(), this.simulation, this.broker);
        allocationPolicy.setPowerGrid(powerGrid);

        final Datacenter dc = new DatacenterSimple(this.simulation, hostList, allocationPolicy);
        dc.setSchedulingInterval(CLOCK_IN_SECOND);
        return dc;
    }


    private PowerGrid createPowerGrid(final String gridConfiguration, final String weatherTrace, final double startingTime) {
        try{
            // Create the power grid for the simulation
            String content = Files.readString(Path.of(gridConfiguration));
            return PowerGridSimple.getInstance(this.simulation, content, weatherTrace, startingTime, CLOCK_IN_SECOND);
        } catch (IOException e) {
            return new PowerGridNull();
        }
    }


    private void createAndSubmitWorkload(final String planetLabTrace) {
        this.cloudletList = new ArrayList<Cloudlet>();
        this.vmList = new ArrayList<Vm>();
        File inputFolder = new File(planetLabTrace);
		File[] files = inputFolder.listFiles();
        final int step = files.length / 4;
        for (int i = 0; i < files.length; i++) {
            int type = 0;

            if (i < step) {
                type = 0;
            } else if (i < step * 2) {
                type = 1;
            } else if (i < step * 3) {
                type = 2;
            } else  {
                type = 3;
            }

            final Vm vm = createVm(i, type);
            final var utilizationCpu = UtilizationModelPlanetLab.getInstance(files[i].getAbsolutePath(), CLOCK_IN_SECOND);
            Cloudlet cloudlet = new CloudletSimple(i, CLOUDLET_LENGTH * this.simulationLimit, CLOUDLET_PES);
            cloudlet.setUtilizationModelCpu(utilizationCpu);
            cloudlet.setVm(vm);
            cloudletList.add(cloudlet);
            vmList.add(vm);
        }

        this.broker.submitVmList(vmList);
    }


    private PerformanceMonitor createMonitor() {
        return new PerformanceMonitor(this.simulation, this.powerGrid, this.datacenter, this.vmList);
    }

    /**
     * HP ProLiant ML110 G4 (1 x [Xeon 3040 1860 MHz, 2 cores], 4GB ram)
     * 
     * @param id host id
     * @return the {@link HostMultiVariant} instance
     */
    private HostMultiVariant createG4HostWithMultiVariant(final int id) {
        final int hostPe = 2;
        final int peMips = 1860;
        final long hostRam = 4096;
        final long hostBw = 1000000;
        final long hostStorage = 1000000;

        final List<HardwareVariant> variants = new ArrayList<HardwareVariant>();
        variants.add(new HardwareVariant(peMips, 86.0 / hostPe, 117.0 / hostPe, 100));
        variants.add(new HardwareVariant(peMips, 77.4 / hostPe, 105.3 / hostPe, 95));

        final List<Pe> peList = new ArrayList<Pe>();

        for (int i = 0; i < hostPe; i++) {
            peList.add(new Cu(variants));
        }

        final HostMultiVariant host = new HostMultiVariant(hostRam, hostBw, hostStorage, peList, false);
        host.setVmScheduler(new VmSchedulerTimeShared());
        host.setId(id);
        host.setStateHistoryEnabled(true);
        host.setIdleShutdownDeadline(CLOCK_IN_SECOND);
        return host;
    }

    /**
     * HP ProLiant ML110 G5 (1 x [Xeon 3075 2660 MHz, 2 cores], 4GB ram) 
     * 
     * @param id host id
     * @return the {@link HostMultiVariant} instance
     */
    private HostMultiVariant createG5HostWithMultiVariant(final int id) {
        final int hostPe = 2;
        final int peMips = 2660;
        final long hostRam = 4096;
        final long hostBw = 1000000;
        final long hostStorage = 1000000;

        final List<HardwareVariant> variants = new ArrayList<HardwareVariant>();
        variants.add(new HardwareVariant(peMips, 94.0 / hostPe, 135.0 / hostPe, 100));
        variants.add(new HardwareVariant(peMips, 84.6 / hostPe, 121.5 / hostPe, 95));

        final List<Pe> peList = new ArrayList<Pe>();

        for (int i = 0; i < hostPe; i++) {
            peList.add(new Cu(variants));
        }

        final HostMultiVariant host = new HostMultiVariant(hostRam, hostBw, hostStorage, peList, false);
        host.setVmScheduler(new VmSchedulerTimeShared());
        host.setId(id);
        host.setStateHistoryEnabled(true);
        host.setIdleShutdownDeadline(CLOCK_IN_SECOND);
        return host;
    }

    /**
     * Creates a PlanetLab {@link Vm}. Four types are possible:
     *  - High-CPU Medium Instance (0)
     *  - Extra Large Instance (1)
     *  - Small Instance (2)
     *  - Micro Instance (3)
     * 
     * @param id the vm id
     * @param type the vm type
     * @return a {@link Vm} instance
     */
    private Vm createVm(int id, int type) {
        final Vm vm;
        switch (type) {
            case 0:
                // High-CPU Medium Instance
                vm = new VmSimple(id, T1_VM_MIPS, VM_PES);
                vm.setRam(T1_VM_RAMS);
                break;
            case 1:
                // Extra Large Instance
                vm = new VmSimple(id, T2_VM_MIPS, VM_PES);
                vm.setRam(T2_VM_RAMS);
                break;
            case 2:
                // Small Instance
                vm = new VmSimple(id, T3_VM_MIPS, VM_PES);
                vm.setRam(T3_VM_RAMS);
                break;
            case 3:
                // Micro Instance
                vm = new VmSimple(id, T4_VM_MIPS, VM_PES);
                vm.setRam(T4_VM_RAMS);
                break;
            default:
                vm = new VmSimple(id, T1_VM_MIPS, VM_PES);
                vm.setRam(T1_VM_RAMS);
                break;
        }

        vm.setBw(VM_BW);
        vm.setSize(VM_STORAGE);
        vm.setSubmissionDelay(CLOCK_IN_SECOND);
        vm.addOnHostAllocationListener(this::createCloudlet);
        return vm;
    }

    /**
     * Creates a Cloudlet when the Vm is allocated in the Host.
     * @param info the Host event info on the Vm allocation
     */
    private void createCloudlet(VmHostEventInfo info) {
        final Vm vm = info.getVm();
        int cloudletId = (int) vm.getId();
        broker.submitCloudlet(this.cloudletList.get(cloudletId));
    }
}

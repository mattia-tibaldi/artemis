/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.sceneries;

import org.amethyst.allocationpolicies.VmAllocationPolicyMigrationAmethyst;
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
import org.cloudsimplus.listeners.VmHostEventInfo;
import org.cloudsimplus.resources.Pe;
import org.cloudsimplus.schedulers.cloudlet.CloudletScheduler;
import org.cloudsimplus.schedulers.vm.VmSchedulerTimeShared;
import org.cloudsimplus.selectionpolicies.VmSelectionPolicyMinimumUtilization;
import org.cloudsimplus.util.Log;
import org.cloudsimplus.utilizationmodels.UtilizationModelPlanetLab;
import org.cloudsimplus.vms.Vm;
import org.cloudsimplus.vms.VmSimple;

import ch.qos.logback.classic.Level;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * @author Mattia Tibaldi
 */
public class GuisenYe extends SceneryAbstract{

    public final static int CLOCK_IN_SECOND = 300;

    private static final int  HOSTS = 10;
    private static final int  HOST_PES = 2;
    private static final int  HOST_MIPS = 1000; // Milion Instructions per Second (MIPS)
    private static final int  HOST_RAM = 2048; //in Megabytes
    private static final long HOST_BW = 10_000; //in Megabits/s
    private static final long HOST_STORAGE = 1_000_000; //in Megabytes

    private static final int VM_PES = 1;

    private static final int CLOUDLET_PES = 1;


    private List<HostMultiVariant> hostList;
    private List<Vm> vmList;
    private List<Cloudlet> cloudletList;


    public GuisenYe(
        final String guisenTrace, 
        final String weatherTrace,
        final String gridConfiguration,
        final double startingTime,
        final long simulationLimit) {
        super(simulationLimit);

        this.broker.getVmCreation().setRetryDelay(CLOCK_IN_SECOND);

        this.powerGrid = createPowerGrid(gridConfiguration, weatherTrace, startingTime);

        this.datacenter = createDatacenter();

        createAndSubmitWorkload(guisenTrace);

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
        Log.setLevel(GuisenYe.LOGGER, Level.INFO);
        Log.setLevel(DatacenterBroker.LOGGER, Level.ERROR);
        Log.setLevel(Datacenter.LOGGER, Level.WARN);
        Log.setLevel(VmAllocationPolicy.LOGGER, Level.INFO);
        Log.setLevel(CloudletScheduler.LOGGER, Level.WARN);
        Log.setLevel(PowerGrid.LOGGER, Level.INFO);
    }

    /**
     * Creates a Datacenter and its Hosts.
     */
    private Datacenter createDatacenter() {
        hostList = new ArrayList<HostMultiVariant>(HOSTS);
        for(int i = 0; i < HOSTS; i++) {
            final HostMultiVariant host = createHost();
            host.setStateHistoryEnabled(true);
            hostList.add(host);
        }

        // Set the amethyst allocation and migration policy
        VmAllocationPolicyMigrationAmethyst allocationPolicy = new VmAllocationPolicyMigrationAmethyst(
            new VmSelectionPolicyMinimumUtilization(), this.simulation, this.broker);
        allocationPolicy.setPowerGrid(this.powerGrid);
        
        return new DatacenterSimple(simulation, hostList, allocationPolicy)
            .setSchedulingInterval(CLOCK_IN_SECOND);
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

    private HostMultiVariant createHost() {
        final var peList = new ArrayList<Pe>(HOST_PES);
        //List of Host's CPUs (Processing Elements, PEs)

        final List<HardwareVariant> variants = new ArrayList<HardwareVariant>();
        variants.add(new HardwareVariant(HOST_MIPS, 218.0 / HOST_PES, 350.0 / HOST_PES, 100));
        variants.add(new HardwareVariant(HOST_MIPS, 196.2 / HOST_PES, 315.0 / HOST_PES, 80));

        for (int i = 0; i < HOST_PES; i++) {
            //Uses a PeProvisionerSimple by default to provision PEs for VMs
            peList.add(new Cu(variants));
        }

        /*
        Uses ResourceProvisionerSimple by default for RAM and BW provisioning.
        */
        HostMultiVariant hostMulti = new HostMultiVariant(HOST_RAM, HOST_BW, HOST_STORAGE, peList, false);
        hostMulti.setVmScheduler(new VmSchedulerTimeShared());
        hostMulti.setIdleShutdownDeadline(CLOCK_IN_SECOND);
        return hostMulti;
    }

    /**
     * Creates a list of VMs.
     */
    private void createAndSubmitWorkload(final String trace) {
        this.vmList = new ArrayList<Vm>();
        this.cloudletList = new ArrayList<Cloudlet>();

        File inputFolder = new File(trace);
		File[] files = inputFolder.listFiles();
        for (int i = 0; i < files.length; i++) {
            final var vm = new VmSimple(HOST_MIPS, VM_PES);
            vm.setRam(512).setBw(1000).setSize(10_000);
            vm.setSubmissionDelay(300);
            vm.addOnHostAllocationListener(this::createCloudlet);
            
            final var utilizationCpu = UtilizationModelPlanetLab.getInstance(files[i].getAbsolutePath(), CLOCK_IN_SECOND);
            Cloudlet cloudlet = new CloudletSimple(i, Long.MAX_VALUE, CLOUDLET_PES);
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
     * Creates a Cloudlet when the Vm is allocated in the Host.
     */
    private void createCloudlet(VmHostEventInfo info) {
        final Vm vm = info.getVm();
        int cloudletId = (int) vm.getId();
        broker.submitCloudlet(this.cloudletList.get(cloudletId));
    }

}
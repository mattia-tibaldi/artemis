package org.amethyst.sceneries;

import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.amethyst.builders.HostMultiVariantHistoryTableBuilder;
import org.amethyst.builders.HostMultiVariantsTableBuilder;
import org.amethyst.builders.PowerGridHistoryTableBuilder;
import org.amethyst.hosts.HostMultiVariant;
import org.amethyst.metrics.PerformanceMonitor;
import org.amethyst.powergrid.PowerGrid;
import org.cloudsimplus.brokers.DatacenterBroker;
import org.cloudsimplus.brokers.DatacenterBrokerSimple;
import org.cloudsimplus.builders.tables.CloudletsTableBuilder;
import org.cloudsimplus.builders.tables.CsvTable;
import org.cloudsimplus.core.CloudSimPlus;
import org.cloudsimplus.datacenters.Datacenter;
import org.cloudsimplus.hosts.Host;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class SceneryAbstract {

    /**
     * The current simulation instance
     */
    protected final CloudSimPlus simulation;

    /**
     * The current data center broker instance
     */
    protected DatacenterBroker broker;

    /**
     * The current data center instance
     */
    protected Datacenter datacenter;

    /**
     * The current power grid instance
     */
    protected PowerGrid powerGrid;

    /**
     * The performance monitor of the simulation
     */
    protected PerformanceMonitor monitor;

    protected final long simulationLimit;

    protected final static Logger LOGGER = LoggerFactory.getLogger(SceneryAbstract.class.getName());

    public SceneryAbstract(final long simulationLimit) {
        configureLogs();

        this.simulationLimit = simulationLimit;

        this.simulation = new CloudSimPlus();
        this.simulation.terminateAt(simulationLimit);
        
        //Creates a broker that is a software acting on behalf of a cloud customer to manage his/her VMs and Cloudlets
        this.broker = new DatacenterBrokerSimple(simulation);
        this.broker.getVmCreation().setMaxRetries(Integer.MAX_VALUE);

    }

    public JSONObject getJSONSummary(final String outDir, final String tag) {

        try {
            CsvTable cloudletCSV = new CsvTable();
            String cloudletCSVTitle = outDir + "/cloudlets_" + tag + ".csv";
            cloudletCSV.setPrintStream(new PrintStream(new File(cloudletCSVTitle)));
            new CloudletsTableBuilder(broker.getCloudletSubmittedList(), cloudletCSV).build();

            CsvTable hostCSV = new CsvTable();
            String hostCSVTitle = outDir + "/hosts_" + tag + ".csv";
            hostCSV.setPrintStream(new PrintStream(new File(hostCSVTitle)));
            new HostMultiVariantsTableBuilder(this.datacenter.getHostList(), hostCSV).build();

            CsvTable powerCSV = new CsvTable();
            String powerGridCSVTitle = outDir + "/power_" + tag + ".csv";
            powerCSV.setPrintStream(new PrintStream(new File(powerGridCSVTitle)));
            new PowerGridHistoryTableBuilder(this.powerGrid, powerCSV).build();

            List<String> hostHistoryFiles = new ArrayList<String>();
            for(final Host h : this.datacenter.getHostList()){
                if(h instanceof HostMultiVariant) {
                    HostMultiVariant hostMulti = ((HostMultiVariant) h);
                    CsvTable hostHistory = new CsvTable();
                    String hostHistoryCSVTitle = outDir + "/host_" + h.getId() + "_history_" + tag + ".csv";
                    hostHistory.setPrintStream(new PrintStream(new File(hostHistoryCSVTitle)));
                    new HostMultiVariantHistoryTableBuilder(hostMulti, hostHistory).build();
                    hostHistoryFiles.add(hostHistoryCSVTitle);
                }
            }
            
            JSONObject summary = new JSONObject();

            JSONObject outputFiles = new JSONObject();
            outputFiles.put("cl-file", cloudletCSVTitle);
            outputFiles.put("host-file", hostCSVTitle);
            outputFiles.put("power-file", powerGridCSVTitle);
            outputFiles.put("host-history-files", hostHistoryFiles);

            summary.put("sim-time", LocalDateTime.now());
            summary.put("sim-outputs", outputFiles);
            summary.put("sim-metrics", monitor.toJSON());

            return summary;

        } catch (IOException e) {
            return new JSONObject();
        }
    }

    protected abstract void configureLogs();
    
}

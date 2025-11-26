/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.builders;

import org.amethyst.powergrid.PowerGrid;
import org.amethyst.powergrid.PowerGridStateHistoryEntry;
import org.cloudsimplus.builders.tables.Table;
import org.cloudsimplus.builders.tables.TableBuilderAbstract;
import org.cloudsimplus.builders.tables.TextTable;

/**
 * Implements a table bulder fot the new {@link PowerGrid}. The table shows the data center power demand
 * and the relative power solution
 * 
 * @see PowerGrid
 * @author Mattia Tibaldi
 */
public class PowerGridHistoryTableBuilder extends TableBuilderAbstract<PowerGridStateHistoryEntry> {
    
    /**
     * The power metric
     */
    private static final String WATT = "WATT";
    
    /**
     * The power grid under analysis
     */
    private final PowerGrid powerGrid;  

    /**
     * Instantiates a builder to print the history of a Host using the default {@link TextTable}.
     * To use a different {@link Table}, check the alternative constructors.
     *
     * @param powerGrid the powerGrid to get the history to print
     */
    public PowerGridHistoryTableBuilder(final PowerGrid powerGrid) {
        super(powerGrid.getStateHistory());
        this.powerGrid = powerGrid;
        setTitle("POWER GRID SIMULATION RESULTS");
    }

    /**
     * Instantiates a builder to print the history of a Host using the default {@link TextTable}.
     * To use a different {@link Table}, check the alternative constructors.
     *
     * @param powerGrid the powerGrid to get the history to print
     * @param table the {@link Table} used to build the table with the powerGrid data
     */
    public PowerGridHistoryTableBuilder(final PowerGrid powerGrid, final Table table) {
        super(powerGrid.getStateHistory(), table);
        this.powerGrid = powerGrid;
        setTitle("POWER GRID SIMULATION RESULTS");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void createTableColumns() {
        final var col1 = getTable().newColumn("Time", "Secs", "%5.0f");
        addColumn(col1, PowerGridStateHistoryEntry::time);

        final String format = "%10.0f";
        final var col2 = getTable().newColumn("DC Power Demand", WATT, format);
        addColumn(col2, PowerGridStateHistoryEntry::powerDemand);

        final var col3 = getTable().newColumn("Green Line", WATT, format);
        addColumn(col3, PowerGridStateHistoryEntry::powerSolutionGreen);

        final var col4 = getTable().newColumn("Fossil Line", WATT, format);
        addColumn(col4, PowerGridStateHistoryEntry::powerSolutionFossil);

        final var col5 = getTable().newColumn("Mixed Line", WATT, format);
        addColumn(col5, PowerGridStateHistoryEntry::powerSolutionMixed);

        final var col6 = getTable().newColumn("Storage Input Line", WATT, format);
        addColumn(col6, PowerGridStateHistoryEntry::powerSolutionStorageInput);

        final var col7 = getTable().newColumn("Storage Output Line", WATT, format);
        addColumn(col7, PowerGridStateHistoryEntry::powerSolutionStorageOutput);

        final var col8 = getTable().newColumn("Free", WATT, format);
        addColumn(col8, PowerGridStateHistoryEntry::powerSolutionFree);

        final var col9 = getTable().newColumn("AVG charge percentage", WATT, "%1.3f");
        addColumn(col9, PowerGridStateHistoryEntry::powerInStorage);
    }
}

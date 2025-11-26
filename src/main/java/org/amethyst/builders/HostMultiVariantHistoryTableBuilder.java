/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.builders;

import org.amethyst.allocationpolicies.ComputingMode;
import org.amethyst.hosts.HostMultiVariant;
import org.amethyst.hosts.HostMultiVariantHistoryEntry;
import org.cloudsimplus.builders.tables.Table;
import org.cloudsimplus.builders.tables.TableBuilderAbstract;
import org.cloudsimplus.builders.tables.TextTable;

/**
 * Implements a table bulder fot the new {@link HostMultiVariant}. The table shows in addition to the standard 
 * the power consumption in Watt and the active computing mode 
 * 
 * @see ComputingMode
 * @see HostMultiVariant
 * @author Mattia Tibaldi
 */
public class HostMultiVariantHistoryTableBuilder extends TableBuilderAbstract<HostMultiVariantHistoryEntry> {
    /**
     * The resource CPU metric
     */
    private static final String MIPS = "MIPS";
    
    /**
     * The host under evaluation
     */
    private final HostMultiVariant host;

    /**
     * Instantiates a builder to print the history of a Host using the default {@link TextTable}.
     * To use a different {@link Table}, check the alternative constructors.
     *
     * @param host the Host to get the history to print
     */
    public HostMultiVariantHistoryTableBuilder(final HostMultiVariant host) {
        super(host.getMultiVariantStateHistory());
        this.host = host;
        String title = "HOST %d SIMULATION RESULTS".formatted(host.getId());
        setTitle(title);
    }

    /**
     * Instantiates a builder to print the history of a Host using the default {@link TextTable}.
     * To use a different {@link Table}, check the alternative constructors.
     *
     * @param host the Host to get the history to print
     * @param table the {@link Table} used to build the table with the host data
     */
    public HostMultiVariantHistoryTableBuilder(final HostMultiVariant host, final Table table) {
        super(host.getMultiVariantStateHistory(), table);
        this.host = host;
        String title = "HOST %d SIMULATION RESULTS".formatted(host.getId());
        setTitle(title);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void createTableColumns() {
        final var col1 = getTable().newColumn("Time", "Secs", "%5.0f");
        addColumn(col1, HostMultiVariantHistoryEntry::time);

        final String format = "%9.0f";
        final var col2 = getTable().newColumn("Total Requested", MIPS, format);
        addColumn(col2, HostMultiVariantHistoryEntry::requestedMips);

        final var col3 = getTable().newColumn("Total Allocated", MIPS, format);
        addColumn(col3, HostMultiVariantHistoryEntry::allocatedMips);

        final var col4 = getTable().newColumn("Used", "", "%3.0f%%");
        addColumn(col4, history -> history.percentUsage()*100);

        addColumn(getTable().newColumn("Host Active"), HostMultiVariantHistoryEntry::active);

        final var col5 = getTable().newColumn("Host Total MIPS", MIPS, format);
        addColumn(col5, history -> host.getTotalMipsCapacity());

        final var col6 = getTable().newColumn("Host Total Usage", "", "%5.1f%%");
        addColumn(col6, history -> history.allocatedMips() / host.getTotalMipsCapacity() * 100);

        final var col7 = getTable().newColumn("Host Power", "WATT", "%5.1f");
        addColumn(col7, HostMultiVariantHistoryEntry::powerDemand);

        final var col8 = getTable().newColumn("Host Mode", "", "%s");
        addColumn(col8, history -> history.computingMode().name());
    }
}

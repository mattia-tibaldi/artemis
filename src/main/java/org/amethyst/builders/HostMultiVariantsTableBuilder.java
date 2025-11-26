/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.builders;

import java.util.List;

import org.amethyst.hosts.HostMultiVariant;
import org.cloudsimplus.builders.tables.Table;
import org.cloudsimplus.builders.tables.TableBuilderAbstract;
import org.cloudsimplus.builders.tables.TextTable;
import org.cloudsimplus.core.Identifiable;

/**
 * Implements a table bulder fot the new {@link HostMultiVariant}. The table shows in addition to the standard 
 * the number of mode changes and the total up time
 * 
 * @see HostMultiVariant
 * @author Mattia Tibaldi
 */
public class HostMultiVariantsTableBuilder extends TableBuilderAbstract<HostMultiVariant>{

    /**
     * Instantiates a builder to print the history of a Host using the default {@link TextTable}.
     * To use a different {@link Table}, check the alternative constructors.
     *
     * @param list the list of host to print
     */
    public HostMultiVariantsTableBuilder(List<? extends HostMultiVariant> list) {
        super(list);
        setTitle("HOST MULTI VARIANTS SIMULATION RESULTS");
    }

    /**
     * Instantiates a builder to print the history of a Host using the default {@link TextTable}.
     * To use a different {@link Table}, check the alternative constructors.
     *
     * @param list the list of host to print
     * @param table the {@link Table} used to build the table with the host data
     */
    public HostMultiVariantsTableBuilder(List<? extends HostMultiVariant> list, final Table table) {
        super(list, table);
        setTitle("HOST MULTI VARIANTS SIMULATION RESULTS");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected void createTableColumns() {
        addColumn(getTable().newColumn("Host", "ID"), Identifiable::getId);
        addColumn(getTable().newColumn("Mode Change", ""), HostMultiVariant::getComputingModeChanges);
        addColumn(getTable().newColumn("Total Up Time", "", "%5.1f"), HostMultiVariant::getTotalUpTime);
    }
    
}

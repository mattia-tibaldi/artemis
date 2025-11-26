/**
 *  Title:          Amethyst Toolkit
 *  Description:    
 *  License:        
 */
package org.amethyst.resources;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.amethyst.allocationpolicies.ComputingMode;
import org.cloudsimplus.core.ChangeableId;
import org.cloudsimplus.provisioners.PeProvisioner;
import org.cloudsimplus.provisioners.PeProvisionerSimple;
import org.cloudsimplus.resources.Pe;
import org.cloudsimplus.resources.ResourceManageableAbstract;

/**
 * The computing unit is an abstraction of the processing element that can rapresent a single computing element or a set of 
 * computing elements with a total computing power (configured in MIPS capacity) and different {@link HardwareVariant}. 
 * Unlike the PE, the CU can be reconfigured and versioned at runtime. This allows the host implementing it to be more 
 * responsive to changes in the operating environment (e.g., power availability, user requests, 
 * or data center broker overload) and adapt.
 * 
 * @author Mattia Tibaldi
 */
public class Cu extends ResourceManageableAbstract implements Pe {

    /**
     * Default Cu MIPS capacity
     */
    private static long defaultMips = 1000;

    /**
     * Cu identification number
     */
    private long id;

    /**
     * The Cu status
     * 
     * @see Status
     */
    private Status status;

    /**
     * The Cu provisioner
     */
    private PeProvisioner peProvisioner;

    /**
     * The Cu hardware variants available in the simulation.
     * 
     * @see HardwareVariant
     */
    private List<HardwareVariant> variants;

    /**
     * The current {@link HardwareVariant} running in the Cu
     */
    private HardwareVariant currentVariant;

    /**
     * Creates a Cu object with the [default MIPS capacity][#getDefaultMips()] and using a [PeProvisionerSimple].
     * The id of the Cu is just set when a List of Cus is assigned to a Host.
     */
    public Cu() {
        this(new ArrayList<HardwareVariant>());
    }

    /**
     * Creates a Cu object using a [PeProvisionerSimple].
     * The id of the Cu is just set when a List of Cus is assigned to a Host.
     * 
     * @param variants
     */
    public Cu(final List<HardwareVariant> variants) {
        this(variants, new PeProvisionerSimple());
    }

    /**
     * Creates a Cu object.
     * The id of the Cu is just set when a List of Cus is assigned to a Host.
     *
     * @param mipsCapacity the capacity of the Cu in MIPS (Million Instructions per Second)
     * @param peProvisioner the provisioner that will manage the allocation of this physical Cu for VMs
     */
    public Cu( final List<HardwareVariant> variants, final PeProvisioner peProvisioner) {
        super(defaultMips, "Unit");
        this.variants = variants;
        setId(-1);
        setPeProvisioner(peProvisioner);
        setStatus(Status.FREE);
        setMode(ComputingMode.MAX_QUALITY);
    }

    /**
     * Creates a Cu object defining a given id.
     * The id of the Cu is just set when a List of Cus is assigned to a Host.
     *
     * @param id the Cu id
     * @param mipsCapacity the capacity of the Cu in MIPS (Million Instructions per Second)
     * @param peProvisioner the provisioner that will manage the allocation of this physical Cu for VMs
     */
    public Cu(final int id, final List<HardwareVariant> variants, final PeProvisioner peProvisioner) {
        this(variants, peProvisioner);
        this.setId(id);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public ChangeableId setId(long id) {
        this.id = id;
        return this;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public long getId() {
        return this.id;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean setCapacity(double mipsCapacity) {
        return setCapacity((long) mipsCapacity);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Pe setPeProvisioner(PeProvisioner peProvisioner) {
        this.peProvisioner = peProvisioner;
        this.peProvisioner.setPe(this);
        return this;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PeProvisioner getPeProvisioner() {
        return this.peProvisioner;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Status getStatus() {
        return this.status;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Pe setStatus(Status status) {
        this.status = status;
        return this;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isWorking() {
        return !isFailed();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isFailed() {
        return Status.FAILED.equals(status);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isFree() {
        return Status.FREE.equals(status);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isBusy() {
        return Status.BUSY.equals(status);
    }

    /**
     * Selects the corret {@link HardwareVariant} for the {@link Cu} based 
     * on a specific {@link ComputingMode}.
     * 
     * @see ComputingMode
     * 
     * @param mode the {@link ComputingMode} to set
     */
    public void setMode(final ComputingMode mode) {
        if(!variants.isEmpty()) {
            switch (mode) {
                case PERFORMANCE:
                    Collections.sort(variants, (v1, v2) -> {
                        return (int) v2.getMipsCapacity() - (int) v1.getMipsCapacity();
                    });
                    break;
                case LOW_POWER:
                    Collections.sort(variants, (v1, v2) -> {
                        return ((int) (v1.getStaticPower() + v1.getMaxPower())) - ((int) (v2.getStaticPower() + v2.getMaxPower()));
                    });
                    break;
                case MAX_QUALITY:
                    Collections.sort(variants, (v1, v2) -> {
                        return v2.getQos() - v1.getQos();
                    });
                    break;
                default:
                    break;
            }
            this.currentVariant = variants.get(0);
        } else {
            this.currentVariant = new HardwareVariant(defaultMips, 50.0, 100.0, 100);
        }
        setCapacity(currentVariant.getMipsCapacity());
    }

    /**
     * @return the current running {@link HardwareVariant}
     */
    public HardwareVariant getCurrentVariant() {
        return this.currentVariant;
    }
}
